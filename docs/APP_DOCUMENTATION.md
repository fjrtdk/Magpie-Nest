# Magpie Pulse — Complete App Documentation

**Magpie Pulse** is a local-first, open-source Android telemetry console and control plane for [`yetone/magpie`](https://github.com/yetone/magpie). This handbook documents every screen (with real Jetpack Compose screenshots), user workflow, Magpie gateway protocol integration, persistence layer, and security architecture.

> **Looking to redesign the UI/UX in Google Stitch?**
> Pair the screenshots below with [`DESIGN.md`](../DESIGN.md) and the copy-paste prompts in [`STITCH_REDESIGN_KIT.md`](STITCH_REDESIGN_KIT.md).

---

## 1. Navigation & App Shell Architecture

Magpie Pulse uses a persistent **Minimal Top Header** and a **5-Tab Floating Bottom Dock** over an edge-to-edge Matte Carbon canvas (`#09090B`):

```text
┌─────────────────────────────────────────────────────────────────────────┐
│ TOP HEADER: [● MAGPIE PULSE / ONLINE 192.168.1.42:3425]                 │
│             [✨ AI Guide] [👤 Sync/Watchdog] [↗ Export] [🖥 Node]        │
├─────────────────────────────────────────────────────────────────────────┤
│ PINNED SECTION SWITCHER  (1-tap toggle between peer views on each tab)  │
│ PINNED FAST FILTER BAR   (Search + always-visible Status/Provider pills)│
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│   SCROLLABLE ACCORDION CONTENT AREA                                     │
│   • Collapsible summary cards (live metrics visible when collapsed)     │
│   • Provider-grouped accordions & compact expandable detail cards       │
│   • Floating "Top" jump chip once scrolled past item #3                 │
│                                                                         │
├─────────────────────────────────────────────────────────────────────────┤
│ FLOATING DOCK: [ Health ] [ Bench ] [ Ranks ] [ Groups ] [ History ]    │
└─────────────────────────────────────────────────────────────────────────┘
```

### Persistent Header Controls
- **Live Pulse Dot & Gateway Status**: Animated Mint (`ONLINE` / `TLS ONLINE`), Amber (`CONNECTING`), or Coral (`OFFLINE`) indicator; tapping opens the Gateway Node switcher.
- **Magpie AI Assistant (`✨`)**: Opens the plain-English AI chat, task-based routing group builder, and smart suggestions sheet powered directly through your Magpie gateway.
- **Account, Cloud Sync & Watchdog (`👤` / `☁`)**: Shows Local-Only Mode vs Google Sign-In Firestore sync status plus background WorkManager outage and quota-renewal alert controls.
- **Export & Share (`↗`)**: Generates copyable/shareable Markdown, JSON, or CSV telemetry reports.
- **Node Switcher (`Node`)**: Manages multiple Magpie gateway profiles, zero-permission QR pairing, mDNS LAN discovery, HTTPS enforcement, and custom endpoint paths.

---

## 2. Screen-by-Screen Visual Walkthrough

All screenshots below are rendered directly from the live Jetpack Compose screens at `412 × 915 dp` (`xhdpi`) using Robolectric Native Graphics.

### 2.1 Health Tab — Endpoints & Live Telemetry

| Endpoints Sweep & Management | Live Throughput & Connections | Provider Quotas & Token Spend |
| :---: | :---: | :---: |
| ![Health Endpoints](screenshots/01_health_endpoints.png) | ![Health Telemetry](screenshots/02_health_telemetry_quotas.png) | ![Health Quotas & Usage](screenshots/11_health_quotas_usage.png) |

**What It Does**:
- **Endpoints Sub-Tab**:
  - Pinned search bar, instant 1-tap Status chips (`All`, `Healthy`, `Issues`, `Untested`, `Disabled`), and expandable Provider/Sort/`Group by Provider` accordion mode.
  - Compact Gateway Status Strip summarizing healthy count, errors, mean latency, and live `tok/s`; tapping jumps straight to `Telemetry & Quotas`.
  - Per-model instrument rows with live status pills (`200 OK`, `429 QUOTA`, `504 ERR`), single-model re-probe, 1-tap send to Bench, disable/remove controls, and expandable raw HTTP error payload inspection.
  - **Manage Models Sheet**: View and restore individually disabled or removed models in one tap.
- **Telemetry & Quotas Sub-Tab**:
  - **Gateway Pulse Telemetry Accordion**: `/api/hello` handshake version & ping latency, healthy ratio, animated oscilloscope waveform, mean TTFT, and 429/error counters.
  - **Real-Time Gateway Load Accordion**: Radial active-connections arc gauge, live throughput (`tok/s`), session token counter, peak sockets, and Vico area chart toggling between `Throughput (tok/s)` and `Active Sockets`.
  - **Quotas & Usage Analytics Accordion**: Polls `/v1/magpie/quotas` for color-coded remaining quota bars and live reset countdowns (`Resets in 2h 24m`), plus `/api/usage` for USD/CNY estimated spend, prompt cache-hit percentage, input/output token totals, and top per-model token breakdowns.

---

### 2.2 Bench Tab — Live Streaming Arena & 4-API Protocol Lab

| 1v1 Live Streaming Arena | 4-API Protocol Translation Lab |
| :---: | :---: |
| ![Bench Live Arena](screenshots/03_bench_live_arena.png) | ![Bench 4-API Protocol Lab](screenshots/04_bench_protocol_lab.png) |

**What It Does**:
- **1v1 Compare & Multi Race Sub-Tabs**:
  - Compare 2 models head-to-head side-by-side or race up to N models simultaneously in collapsible multi-stack cards.
  - Collapsible Prompt & Preset drawer (`Speed Test`, `Kotlin Coroutines`, `JSON / Reasoning`, `SQL Query Tuning`, `Distributed Rate Limiter`, `Custom Prompt`) that automatically collapses during an active race to maximize output reading area.
  - Real-time Server-Sent Events (SSE) parser tracks **TTFT** (Time to First Token in `ms`), live **TPS** (Tokens Per Second), token count, total duration, and separates `<think>` / `reasoning_content` traces into a collapsible violet drawer.
  - **AI Bench Coach**: One-tap plain-English winner analysis (`Re-Analyze Results with AI`) and task-driven matchup picker.
- **4-API Lab Sub-Tab**:
  - Verifies cross-protocol translation on any single model or `group/*` pool against all 4 `yetone/magpie` API surfaces:
    1. OpenAI Chat Completions (`POST /v1/chat/completions`)
    2. OpenAI Responses API (`POST /v1/responses`)
    3. Anthropic Messages API (`POST /v1/messages`)
    4. Google Gemini API (`POST /v1beta/models/{model}:generateContent`)

---

### 2.3 Ranks Tab — Fast-Filtered Leaderboard & 24h Trends

| Fast-Filtered Leaderboard | 24-Hour Vico Telemetry Trends |
| :---: | :---: |
| ![Ranks Leaderboard](screenshots/05_ranks_leaderboard.png) | ![Ranks 24h Trends](screenshots/06_ranks_trends_24h.png) |

**What It Does**:
- **Leaderboard Sub-Tab**:
  - **Pinned Fast Search & Filtering Bar**: Always anchored above the list—instant text search, always-visible 1-tap Status filter chips (`All Status`, `200 OK`, `429 Quota`, `Errors`, `Idle`), always-visible 1-tap Provider strip (`All Providers`, `OPENAI`, `ANTHROPIC`, `GOOGLE`, `GROUP`, `DEEPSEEK`), and a prominent coral `Reset` chip whenever filters are active.
  - Expandable sort drawer (`Composite Score`, `Fastest TTFT`, `Highest TPS`, `Uptime %`) plus a 1-tap **`Group by Provider`** toggle that organizes models into collapsible provider accordions.
  - **Collapsible Top Performers & Actions**: Compact summary header showing `#1` overall model, fastest TTFT, and peak TPS; expands to reveal the 3-tile podium, `Top -> Pool` builder, `AI` explainer, and `Export` triggers.
  - **Compact Expandable Ranked Cards**: Circular radial Composite Score arc (`0–100`), independent selection checkbox to bundle models into a new routing group, and expandable TTFT/TPS/Uptime + 5-bar latency sparkline.
- **24h Trends Sub-Tab**:
  - Interactive Vico multi-series charts over recorded 24-hour benchmark history with `TTFT (ms)`, `TPS (t/s)`, and `Dual View` modes, tappable model visibility pills, and a collapsible 24h delta summary table.

---

### 2.4 Groups Tab — Routing Pools & Quick Builder

| Routing Pools & Failover Testing | One-Tap Provider Grouping & Dual-Port Node |
| :---: | :---: |
| ![Groups Routing Pools](screenshots/07_groups_pools.png) | ![Groups Quick Builder](screenshots/08_groups_quick_builder.png) |

**What It Does**:
- **Pools Sub-Tab**:
  - Pinned search + 1-tap routing mode filter pills (`All Modes`, `SMART`, `ORDER`, `ROTATE`, `USAGE`, `PACE`).
  - Collapsible routing pool cards showing ordered member pills, auto-generated copyable `magpie group add ...` CLI command, live failover status, and `Test Failover` / `Edit` / `Delete` actions.
  - Full Group Editor bottom sheet to reorder members, choose a routing mode with plain-English explanations, and save directly to the Magpie Web UI management port (`:3430`).
- **Quick Builder Sub-Tab**:
  - **One-Tap Group by Provider**: Auto-discovers provider prefixes from `/v1/models` and lets you bundle any provider (or tap `Group All`) into a `smart` failover pool in one tap.
  - **Dual-Port Architecture Card**: Displays active Inference (`:3425`) and Web UI Management (`:3430`) bindings with quick access to node configuration.

---

### 2.5 History Tab & Magpie AI Assistant

| Telemetry History Archive | Magpie AI Assistant Sheet |
| :---: | :---: |
| ![History Archive](screenshots/09_history_archive.png) | ![Magpie AI Assistant](screenshots/10_magpie_ai_assistant.png) |

**What It Does**:
- **History Tab**:
  - Pinned `Benchmarks | Health Probes` switcher, pinned search & provider/sort filter bar, and compact Local-First / Cloud Sync bar.
  - Chronological Benchmark cards showing TTFT, TPS, token count, total duration, expandable prompt/output/reasoning preview, 1-tap Re-run in Bench, and Delete.
  - Collapsible Health Probe audit cards with HTTP status code, latency, and expandable raw diagnostic payload.
- **Magpie AI Assistant Sheet**:
  - Powered directly by any healthy model on your own Magpie gateway (no separate API key needed).
  - **AI Chat**: Plain-English explanations of TTFT, TPS, Composite Score, and routing modes with interactive inline group cards (`Apply Group` / `Customize`).
  - **Group Builder**: Describe any task ("Daily coding & debugging", "Reliable zero-downtime backup") and receive a tailored routing pool.
  - **Suggestions**: Proactive gateway optimization tips based on your live health and benchmark telemetry.

---

## 3. Magpie Gateway API & Protocol Contract

| Capability | Port | Default Endpoint | Transport / Notes |
| :--- | :---: | :--- | :--- |
| Handshake & Ping | `:3425` | `GET /api/hello` | Verifies node name, version, and RTT latency |
| Live Model Catalog | `:3425` | `GET /v1/models` | Discovers individual models and `group/*` pools |
| SSE Streaming Bench | `:3425` | `POST /v1/chat/completions` | `stream: true`; tracks TTFT, TPS, and `<think>` blocks |
| OpenAI Responses Probe | `:3425` | `POST /v1/responses` | Verifies OpenAI Responses translation |
| Anthropic Messages Probe | `:3425` | `POST /v1/messages` | Verifies Claude / Anthropic SDK translation |
| Gemini Protocol Probe | `:3425` | `POST /v1beta/models/{m}:generateContent` | Verifies Google Gemini SDK translation |
| Live Provider Quotas | `:3425` | `GET /v1/magpie/quotas` | Customizable path; polls remaining % & reset windows |
| Usage & Cost Analytics | `:3430` | `GET /api/usage` | Customizable path; parses input/output/cached tokens & spend |
| Routing Pool Sync | `:3430` | `GET /api/groups`, `POST /api/groups/save` | Dual-port Web UI management API with optional token |

---

## 4. Data Persistence, Security & Privacy Architecture

- **Local-First Storage (Room SQLite + DataStore)**:
  - Stores server profiles, model disable/remove preferences, routing groups, benchmark run records, and health sweep audits locally on device with zero login required.
- **Hardware-Backed Secret Encryption (`KeystoreSecretVault`)**:
  - Gateway bearer keys and Web UI management tokens are encrypted with **AES-256-GCM** backed by **Android Keystore** (`EncryptedSharedPreferences`-equivalent key wrapping) and referenced only by opaque `secretRef` IDs inside Room.
  - Secrets are strictly excluded from Room tables, Android Auto Backup, and Firestore cloud sync.
- **Transport Guardrails (`NetworkSecurityValidator`)**:
  - Enforces HTTPS/TLS whenever bearer tokens are configured for public internet hosts. Cleartext HTTP is allowed only for loopback (`127.0.0.1`), RFC1918 LAN subnets, and Tailscale CGNAT (`100.64.0.0/10`).
- **Optional Google Sign-In & Private Firestore Sync**:
  - Uses Jetpack Credential Manager (`GetSignInWithGoogleOption`) + Firebase Auth + per-user Firestore security rules (`users/{uid}/...`). Open-source builds compile and run cleanly in Local-First Mode even without `google-services.json`.
- **Zero-Permission Discovery & Watchdog Alerts**:
  - QR pairing via Google Play Services Code Scanner (no `CAMERA` permission).
  - LAN gateway discovery via `NsdManager` mDNS + `/api/hello` subnet probing (no `LOCATION` permission).
  - Battery-friendly `WorkManager` periodic watchdog checks for gateway outages and expiring unused quotas (runtime `POST_NOTIFICATIONS` requested only when toggled on).

---

## 5. Regenerating Screenshots Automatically

Whenever you modify the Jetpack Compose UI (such as applying a Google Stitch redesign), regenerate all 11 screenshots in one command—no emulator required:

```bash
./gradlew :app:testDebugUnitTest --tests com.example.AppScreenshotCaptureTest
```

Outputs are written directly to `docs/screenshots/01_*.png` through `docs/screenshots/11_*.png`.
