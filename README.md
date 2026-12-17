# Magpie Pulse

**Magpie Pulse** is a local-first, open-source Android companion and telemetry console for [`yetone/magpie`](https://github.com/yetone/magpie) — the multi-provider LLM API gateway.

Monitor live provider quota windows, token spend & cache-hit analytics, run concurrent health sweeps, verify multi-protocol translation across OpenAI/Anthropic/Gemini endpoints, race models head-to-head with live SSE TTFT/TPS telemetry, and manage smart failover routing pools right from your Android device.

---

## Screenshots

| Health Endpoints | Live Telemetry & Vico Charts | Quotas & Token Spend | Live 1v1 Bench Arena |
| :---: | :---: | :---: | :---: |
| ![Health Endpoints](docs/screenshots/01_health_endpoints.png) | ![Health Telemetry](docs/screenshots/02_health_telemetry_quotas.png) | ![Quotas & Usage](docs/screenshots/11_health_quotas_usage.png) | ![Bench Arena](docs/screenshots/03_bench_live_arena.png) |

| Fast-Filtered Ranks | 24h Telemetry Trends | Routing Pools | Magpie AI Assistant |
| :---: | :---: | :---: | :---: |
| ![Ranks Leaderboard](docs/screenshots/05_ranks_leaderboard.png) | ![Ranks 24h Trends](docs/screenshots/06_ranks_trends_24h.png) | ![Groups Pools](docs/screenshots/07_groups_pools.png) | ![Magpie AI Assistant](docs/screenshots/10_magpie_ai_assistant.png) |

> See all 11 screens and detailed feature walkthroughs in **[Full App Documentation](docs/APP_DOCUMENTATION.md)**.

---

## Documentation & Google Stitch UI/UX Redesign Kit

- **[Full App Documentation (`docs/APP_DOCUMENTATION.md`)](docs/APP_DOCUMENTATION.md)** — Screen-by-screen walkthrough, Magpie dual-port protocol contract, security & persistence architecture.
- **[Design System Contract (`DESIGN.md`)](DESIGN.md)** — Google Stitch open-standard YAML tokens, typography scales, component specs, and accessibility rules.
- **[Google Stitch Redesign Kit (`docs/STITCH_REDESIGN_KIT.md`)](docs/STITCH_REDESIGN_KIT.md)** — Copy-paste multi-screen & per-screen prompts for [`stitch.withgoogle.com`](https://stitch.withgoogle.com/), 3 swappable theme modifiers, and a Stitch-to-Jetpack Compose handoff checklist.
- **[Screenshot Gallery (`docs/screenshots/`)](docs/screenshots/)** — 11 high-resolution PNG captures rendered directly from the live Jetpack Compose screens (uploadable straight into Google Stitch as visual references).

---

## Highlights

- **Local-First, Zero Login Wall**: Works immediately out of the box over LAN, Tailscale, Termux (`127.0.0.1:3425`), or HTTPS reverse proxies (`MAGPIE_PUBLIC_URL`). Optional Google Sign-In enables private multi-device Firestore sync.
- **Anti-Scroll Accordion UX & Fast Filtering**: Pinned section switchers, fast search + always-visible Status/Provider filter strips on Ranks, and collapsible accordions across all 5 tabs keep every section one tap away.
- **Live Quota Windows & Renewal Alerts**: Polls `/v1/magpie/quotas` for remaining allowance bars and reset countdowns, plus battery-friendly WorkManager background watchdog notifications for gateway outages or expiring unused quotas.
- **Usage, Cost & Cache-Hit Analytics**: Polls `/api/usage` for input/output/cached tokens, cache-hit percentage, per-model breakdowns, and USD/CNY spend toggle.
- **Multi-Protocol Translation Lab**: Tests any model or `group/*` pool across all 4 `yetone/magpie` API protocols:
  - OpenAI Chat Completions (`/v1/chat/completions`)
  - OpenAI Responses API (`/v1/responses`)
  - Anthropic Messages API (`/v1/messages`)
  - Google Gemini API (`/v1beta/models/{model}:generateContent`)
- **Zero-Permission QR Pairing & LAN Discovery**: Pair nodes via Google Play Services Code Scanner (zero `CAMERA` permission) or discover local gateways via `NsdManager` mDNS + `/api/hello` LAN probing (zero `LOCATION` permission).
- **Hardware-Backed Secret Encryption**: Gateway bearer keys and Web UI management tokens are AES-256-GCM encrypted in Android Keystore, excluded from Room SQLite, Android Auto Backup, and Firestore Cloud Sync.
- **Magpie AI Assistant**: Built-in beginner-friendly AI guide powered directly through your own Magpie gateway to build routing groups, explain TTFT/TPS in plain English, and pick head-to-head benchmark matchups.

---

## QR Pairing Payload Format

Generate a QR code containing any of the following URI formats to pair a node in one tap:

```text
magpie://192.168.1.42:3425?webUiPort=3430&name=OfficeNode&key=YOUR_KEY
https://magpie.example.com?name=CloudProxy&key=YOUR_KEY
http://100.84.12.5:3425
```

> **Transport Security**: Magpie Pulse enforces HTTPS/TLS before transmitting bearer tokens to public internet hosts. Cleartext HTTP is restricted to private LAN, Tailscale (`100.64.0.0/10`), and loopback addresses.

---

## Building From Source & Regenerating Screenshots

Magpie Pulse builds and runs completely in **Local-First Mode** without Firebase credentials:

```bash
# Run all unit, Compose UI, and screenshot capture tests
./gradlew :app:testDebugUnitTest

# Regenerate all 11 app screen PNGs into docs/screenshots/
./gradlew :app:testDebugUnitTest --tests com.example.AppScreenshotCaptureTest

# Build debug APK
./gradlew :app:assembleDebug
```

If you want to enable optional Google Sign-In + Firestore Cloud Sync in your own build, add your Firebase project's `app/google-services.json` and deploy `firestore.rules`.

---

## Privacy & Permissions

- **Zero Ads & Zero Trackers**
- **No `CAMERA` permission** (uses Google Play Services Code Scanner)
- **No `LOCATION` permission** (uses `NsdManager` + local subnet probing)
- **Optional `POST_NOTIFICATIONS`** (requested at runtime on Android 13+ only when enabling Watchdog alerts)

---

## License

Licensed under the [Apache License 2.0](LICENSE).
