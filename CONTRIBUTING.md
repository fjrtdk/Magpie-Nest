# Contributing to Magpie Pulse

Thank you for helping improve Magpie Pulse!

## Development Setup

1. Install Android Studio (Ladybug or newer) and JDK 17.
2. Clone the repository and open it in Android Studio.
3. No Firebase `google-services.json` is required for local development — the app automatically runs in **Local-First Mode**.

## Running Checks Before Opening a PR

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

## Architecture Overview

- `com.example.data` — Room database, `MagpieModels`, `MagpieProtocolParsers`, `MagpieNetworkClient`, `MagpieRepository`, and optional `FirestoreSyncRepository`.
- `com.example.security` — Hardware-backed `KeystoreSecretVault` (AES-256-GCM) and `NetworkSecurityValidator`.
- `com.example.discovery` — Zero-permission QR Code Scanner and mDNS/LAN gateway discovery.
- `com.example.watchdog` — DataStore `WatchdogPreferencesStore` and WorkManager `MagpieWatchdogWorker`.
- `com.example.domain` — Pure domain calculators (`ScoreboardCalculator`) and state coordinators (`CloudSyncCoordinator`, `AgentCoordinator`, `QuotaProtocolCoordinator`).
- `com.example.ui` — Jetpack Compose Material 3 screens, modals, and Matte Carbon + Signal Volt theme.

## Security & Privacy Rules for PRs

- Never store bearer keys or Web UI tokens in Room SQLite, DataStore, or Firestore. Always use `SecretVault`.
- Do not add `CAMERA`, `ACCESS_FINE_LOCATION`, or broad storage permissions.
- Keep unit tests passing for all protocol parsers, security validators, and domain calculations.
