package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = Firebase.auth.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudModelPreference(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modelId: String = "",
    val disabled: Boolean = false,
    val removed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudServerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val host: String = "",
    val gatewayPort: Long = 3425L,
    val webUiPort: Long = 3430L,
    val groupsListPath: String = "/api/groups",
    val groupsSavePath: String = "/api/groups/save",
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRoutingGroup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val groupId: String = "",
    val mode: String = "smart",
    val members: List<String> = emptyList(),
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBenchmarkRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modelId: String = "",
    val provider: String = "",
    val presetName: String = "",
    val promptText: String = "",
    val ttftMs: Long = 0L,
    val tps: Double = 0.0,
    val totalTimeMs: Long = 0L,
    val tokenCount: Long = 0L,
    val outputSnippet: String = "",
    val success: Boolean = true,
    val recordedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudHealthCheckRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modelId: String = "",
    val provider: String = "",
    val status: String = HealthStatus.UNTESTED.name,
    val httpCode: Long = 0L,
    val latencyMs: Long = 0L,
    val recordedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    companion object {
        fun toSafeDocId(prefix: String, key: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            val hex = digest.take(12).joinToString("") { "%02x".format(it) }
            val cleanPrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "").take(8).ifEmpty { "doc" }
            return "${cleanPrefix}_$hex"
        }
    }

    suspend fun upsertUserSyncProfile(email: String?, displayName: String?): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            val safeEmail = email?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val safeName = displayName?.trim()?.take(120)?.takeIf { it.isNotEmpty() }

            if (exists) {
                val updateMap = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail != null) updateMap["email"] = safeEmail
                if (safeName != null) updateMap["displayName"] = safeName
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail != null) createMap["email"] = safeEmail
                if (safeName != null) createMap["displayName"] = safeName
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeModelPreferences(userId: String): Flow<List<CloudModelPreference>> = flow {
        val path = "users/$userId/model_prefs"
        emitAll(
            db.collection("users").document(userId).collection("model_prefs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudModelPreference::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertModelPreference(pref: ModelPreferenceEntity): Result<Unit> {
        var docPath = "users/unauthenticated/model_prefs"
        return try {
            val uid = requireUserId()
            val safeModelId = pref.modelId.trim().take(200)
            require(safeModelId.isNotEmpty()) { "modelId must not be empty" }
            val docId = toSafeDocId("mp", safeModelId)
            val docRef = db.collection("users").document(uid).collection("model_prefs").document(docId)
            docPath = docRef.path

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "disabled" to pref.disabled,
                        "removed" to pref.removed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "modelId" to safeModelId,
                        "disabled" to pref.disabled,
                        "removed" to pref.removed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteModelPreference(modelId: String): Result<Unit> {
        var docPath = "users/unauthenticated/model_prefs"
        return try {
            val uid = requireUserId()
            val docId = toSafeDocId("mp", modelId.trim().take(200))
            val docRef = db.collection("users").document(uid).collection("model_prefs").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeServerProfiles(userId: String): Flow<List<CloudServerProfile>> = flow {
        val path = "users/$userId/server_profiles"
        emitAll(
            db.collection("users").document(userId).collection("server_profiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudServerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertServerProfile(profile: ServerProfileEntity): Result<Unit> {
        var docPath = "users/unauthenticated/server_profiles"
        return try {
            val uid = requireUserId()
            val safeHost = profile.host.trim().take(200)
            require(safeHost.isNotEmpty()) { "Host must not be empty" }
            val safeName = profile.name.trim().ifEmpty { safeHost }.take(120)
            val safeGwPort = profile.gatewayPort.coerceIn(1, 65535)
            val safeWebPort = profile.webUiPort.coerceIn(1, 65535)
            val safeListPath = profile.groupsListPath.trim().ifEmpty { "/api/groups" }.take(200)
            val safeSavePath = profile.groupsSavePath.trim().ifEmpty { "/api/groups/save" }.take(200)
            val docId = toSafeDocId("sp", "$safeHost:$safeGwPort:$safeWebPort")
            val docRef = db.collection("users").document(uid).collection("server_profiles").document(docId)
            docPath = docRef.path

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "name" to safeName,
                        "host" to safeHost,
                        "gatewayPort" to safeGwPort,
                        "webUiPort" to safeWebPort,
                        "groupsListPath" to safeListPath,
                        "groupsSavePath" to safeSavePath,
                        "active" to profile.isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "host" to safeHost,
                        "gatewayPort" to safeGwPort,
                        "webUiPort" to safeWebPort,
                        "groupsListPath" to safeListPath,
                        "groupsSavePath" to safeSavePath,
                        "active" to profile.isActive,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeRoutingGroups(userId: String): Flow<List<CloudRoutingGroup>> = flow {
        val path = "users/$userId/routing_groups"
        emitAll(
            db.collection("users").document(userId).collection("routing_groups")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudRoutingGroup::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertRoutingGroup(group: RoutingGroupEntity): Result<Unit> {
        var docPath = "users/unauthenticated/routing_groups"
        return try {
            val uid = requireUserId()
            val safeGroupId = group.groupId.trim().take(150)
            require(safeGroupId.isNotEmpty()) { "groupId must not be empty" }
            val safeMode = group.routingMode.cliName
            val safeMembers = group.members.take(50)
            val safeDesc = group.description.trim().take(300)
            val docId = toSafeDocId("rg", safeGroupId)
            val docRef = db.collection("users").document(uid).collection("routing_groups").document(docId)
            docPath = docRef.path

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "mode" to safeMode,
                        "members" to safeMembers,
                        "description" to safeDesc,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "groupId" to safeGroupId,
                        "mode" to safeMode,
                        "members" to safeMembers,
                        "description" to safeDesc,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutingGroup(groupId: String): Result<Unit> {
        var docPath = "users/unauthenticated/routing_groups"
        return try {
            val uid = requireUserId()
            val docId = toSafeDocId("rg", groupId.trim().take(150))
            val docRef = db.collection("users").document(uid).collection("routing_groups").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeBenchmarkHistory(userId: String): Flow<List<CloudBenchmarkRun>> = flow {
        val path = "users/$userId/benchmark_history"
        emitAll(
            db.collection("users").document(userId).collection("benchmark_history")
                .orderBy("recordedAtMs", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudBenchmarkRun::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addBenchmarkRun(record: BenchmarkRecordEntity): Result<Unit> {
        var docPath = "users/unauthenticated/benchmark_history"
        return try {
            val uid = requireUserId()
            val safeModelId = record.modelId.trim().ifEmpty { "unknown/model" }.take(200)
            val safeProvider = record.provider.trim().ifEmpty { "custom" }.take(80)
            val safePreset = record.presetName.trim().ifEmpty { "Custom" }.take(100)
            val safePrompt = record.promptText.trim().ifEmpty { "Benchmark" }.take(4000)
            val safeSnippet = record.outputText.trim().take(2000)
            val docId = toSafeDocId("bm", "${safeModelId}_${record.timestamp}")
            val docRef = db.collection("users").document(uid).collection("benchmark_history").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                return Result.success(Unit)
            }

            val payload = mapOf(
                "userId" to uid,
                "modelId" to safeModelId,
                "provider" to safeProvider,
                "presetName" to safePreset,
                "promptText" to safePrompt,
                "ttftMs" to record.ttftMs.coerceIn(0L, 600_000L),
                "tps" to record.tps.coerceIn(0.0, 10_000.0),
                "totalTimeMs" to record.totalTimeMs.coerceIn(0L, 600_000L),
                "tokenCount" to record.tokenCount.coerceIn(0, 100_000),
                "outputSnippet" to safeSnippet,
                "success" to record.success,
                "recordedAtMs" to record.timestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBenchmarkRun(modelId: String, timestamp: Long): Result<Unit> {
        var docPath = "users/unauthenticated/benchmark_history"
        return try {
            val uid = requireUserId()
            val docId = toSafeDocId("bm", "${modelId.trim().take(200)}_$timestamp")
            val docRef = db.collection("users").document(uid).collection("benchmark_history").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeHealthHistory(userId: String): Flow<List<CloudHealthCheckRun>> = flow {
        val path = "users/$userId/health_history"
        emitAll(
            db.collection("users").document(userId).collection("health_history")
                .orderBy("recordedAtMs", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudHealthCheckRun::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addHealthCheckRun(record: HealthCheckRecordEntity): Result<Unit> {
        var docPath = "users/unauthenticated/health_history"
        return try {
            val uid = requireUserId()
            val safeModelId = record.modelId.trim().ifEmpty { "unknown/model" }.take(200)
            val safeProvider = record.provider.trim().ifEmpty { "custom" }.take(80)
            val safeStatus = HealthStatus.entries.firstOrNull { it.name == record.status }?.name
                ?: HealthStatus.UNTESTED.name
            val docId = toSafeDocId("hc", "${safeModelId}_${record.timestamp}")
            val docRef = db.collection("users").document(uid).collection("health_history").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                return Result.success(Unit)
            }

            val payload = mapOf(
                "userId" to uid,
                "modelId" to safeModelId,
                "provider" to safeProvider,
                "status" to safeStatus,
                "httpCode" to record.httpCode.coerceIn(0, 999),
                "latencyMs" to record.latencyMs.coerceIn(0L, 600_000L),
                "recordedAtMs" to record.timestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHealthCheckRun(modelId: String, timestamp: Long): Result<Unit> {
        var docPath = "users/unauthenticated/health_history"
        return try {
            val uid = requireUserId()
            val docId = toSafeDocId("hc", "${modelId.trim().take(200)}_$timestamp")
            val docRef = db.collection("users").document(uid).collection("health_history").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
