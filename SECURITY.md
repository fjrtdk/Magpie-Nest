# Security Policy

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security vulnerabilities.
Instead, use GitHub Private Vulnerability Reporting (Security Advisories) in this repository with:

1. A description of the vulnerability and affected component.
2. Steps to reproduce or proof-of-concept.
3. Potential impact (credential exposure, transport downgrade, etc.).

## Security Architecture

- **Credential Storage**: Gateway Bearer Keys and Web UI Management Tokens are encrypted using **Android Keystore (AES-256-GCM)** via `KeystoreSecretVault` and stored in a dedicated private preferences file (`magpie_secret_vault.xml`) explicitly excluded from Android Auto Backup (`backup_rules.xml`) and device-to-device transfer (`data_extraction_rules.xml`).
- **Cloud Sync Isolation**: Optional Firestore sync (`FirestoreSyncRepository`) only mirrors non-sensitive metadata (server host/ports, routing group definitions, model preferences, and telemetry history) strictly scoped to the authenticated Google user (`users/{uid}/...`). Secrets are never uploaded.
- **Transport Guard**: `NetworkSecurityValidator` prevents transmitting bearer credentials over cleartext HTTP to public internet hosts; cleartext HTTP is only allowed for private LAN (RFC1918), Tailscale (`100.64.0.0/10`), and loopback (`127.0.0.1`) addresses.
