const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across all user subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("model_prefs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("benchmark_history").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("health_history").doc("hc_1").set({
      userId: ALICE_UID,
      modelId: "provider/model",
      provider: "provider",
      status: "HEALTHY",
      httpCode: 200,
      latencyMs: 120,
      recordedAtMs: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("UserSyncProfile: owner create/update succeeds; cross-user & ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Dev",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("ModelPreference: owner create, partial update, list & delete succeed; immutable modelId protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const prefRef = aliceDb.collection("users").doc(ALICE_UID).collection("model_prefs").doc("mp_abc123");

  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      modelId: "provider/model-a",
      disabled: true,
      removed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    prefRef.update({
      disabled: false,
      removed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("model_prefs").get());

  // Cross-user list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("model_prefs").get());

  // Cannot mutate immutable modelId or createdAt
  await assertFails(
    prefRef.update({
      modelId: "other/model",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    prefRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(prefRef.delete());
});

test("ServerProfile & RoutingGroup: Kotlin-mirrored writes succeed; invalid ports/modes rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("server_profiles").doc("sp_local");
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      name: "Local Gateway",
      host: "127.0.0.1",
      gatewayPort: 3425,
      webUiPort: 3430,
      groupsListPath: "/api/groups",
      groupsSavePath: "/api/groups/save",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid port rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("server_profiles").doc("sp_bad").set({
      userId: ALICE_UID,
      name: "Bad Port",
      host: "127.0.0.1",
      gatewayPort: 99999,
      webUiPort: 3430,
      groupsListPath: "/api/groups",
      groupsSavePath: "/api/groups/save",
      active: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  const groupRef = aliceDb.collection("users").doc(ALICE_UID).collection("routing_groups").doc("rg_coding");
  await assertSucceeds(
    groupRef.set({
      userId: ALICE_UID,
      groupId: "group/daily-coding",
      mode: "smart",
      members: ["provider/model-1", "provider/model-2"],
      description: "Primary coding pool",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    groupRef.update({
      mode: "rotate",
      members: ["provider/model-2"],
      description: "Updated pool",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid routing mode rejected
  await assertFails(
    groupRef.update({
      mode: "invalid_mode",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("BenchmarkRun & HealthCheckRun: owner create/list/delete succeed; cross-user & bad status rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const benchRef = aliceDb.collection("users").doc(ALICE_UID).collection("benchmark_history").doc("bm_1");
  await assertSucceeds(
    benchRef.set({
      userId: ALICE_UID,
      modelId: "provider/model-a",
      provider: "provider",
      presetName: "Speed Test",
      promptText: "Explain balanced trees concisely.",
      ttftMs: 145,
      tps: 52.4,
      totalTimeMs: 1420,
      tokenCount: 68,
      outputSnippet: "A balanced BST maintains O(log n) height...",
      success: true,
      recordedAtMs: Date.now() - 4000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject `@DocumentId` 'id' field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("benchmark_history").doc("bm_2").set({
      id: "bm_2",
      userId: ALICE_UID,
      modelId: "provider/model-a",
      provider: "provider",
      presetName: "Speed Test",
      promptText: "Prompt",
      ttftMs: 100,
      tps: 40.0,
      totalTimeMs: 1000,
      tokenCount: 40,
      success: true,
      recordedAtMs: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  const healthRef = aliceDb.collection("users").doc(ALICE_UID).collection("health_history").doc("hc_1");
  await assertSucceeds(
    healthRef.set({
      userId: ALICE_UID,
      modelId: "provider/model-a",
      provider: "provider",
      status: "HEALTHY",
      httpCode: 200,
      latencyMs: 188,
      recordedAtMs: Date.now() - 2000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Health history is append-only (updates denied)
  await assertFails(healthRef.update({ status: "DOWN_TIMEOUT" }));

  // Owner queries succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("benchmark_history").orderBy("recordedAtMs", "desc").limit(100).get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_history").orderBy("recordedAtMs", "desc").limit(100).get()
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("benchmark_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("health_history").get());

  // Owner delete succeeds
  await assertSucceeds(benchRef.delete());
  await assertSucceeds(healthRef.delete());
});
