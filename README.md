# Magpie Pulse

**Magpie Pulse** is a local-first, open-source Android companion and telemetry console for [`yetone/magpie`](https://github.com/yetone/magpie) — the multi-provider LLM API gateway.

Monitor live provider quota windows, token spend & cache-hit analytics, run concurrent health sweeps, verify multi-protocol translation across OpenAI/Anthropic/Gemini endpoints, race models head-to-head with live SSE TTFT/TPS telemetry, and manage smart failover routing pools right from your Android device.

## Highlights

- **Local-First, Zero Login Wall**: Works immediately out of the box over LAN, Tailscale, Termux (`127.0.0.1:3425`), or HTTPS reverse proxies (`MAGPIE_PUBLIC_URL`). Optional Google Sign-In enables private multi-device Firestore sync.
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

## QR Pairing Payload Format

Generate a QR code containing any of the following URI formats to pair a node in one tap:

```text
magpie://192.168.1.42:3425?webUiPort=3430&name=OfficeNode&key=YOUR_KEY
https://magpie.example.com?name=CloudProxy&key=YOUR_KEY
http://100.84.12.5:3425
```

> **Transport Security**: Magpie Pulse enforces HTTPS/TLS before transmitting bearer tokens to public internet hosts. Cleartext HTTP is restricted to private LAN, Tailscale (`100.64.0.0/10`), and loopback addresses.

## Building From Source (Open-Source Contributors)

Magpie Pulse builds and runs completely in **Local-First Mode** without Firebase credentials:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

If you want to enable optional Google Sign-In + Firestore Cloud Sync in your own build, add your Firebase project's `app/google-services.json` and deploy `firestore.rules`.

## Privacy & Permissions

- **Zero Ads & Zero Trackers**
- **No `CAMERA` permission** (uses Google Play Services Code Scanner)
- **No `LOCATION` permission** (uses `NsdManager` + local subnet probing)
- **Optional `POST_NOTIFICATIONS`** (requested at runtime on Android 13+ only when enabling Watchdog alerts)

## License

Licensed under the [Apache License 2.0](LICENSE).
