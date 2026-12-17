---
schema: design-md/v1
name: Magpie Pulse
platform: android-mobile
framework: jetpack-compose-material3
viewport:
  width_dp: 412
  height_dp: 915
  safe_area: edge-to-edge
aesthetic:
  direction: precision-telemetry-studio
  theme_mode: dark-primary
  mood:
    - high-contrast
    - matte-carbon
    - tactical-instrument
    - progressive-disclosure
tokens:
  colors:
    background: "#09090B"
    surface: "#121216"
    surface_raised: "#1A1A20"
    surface_modal: "#15151A"
    border_hairline: "#26262E"
    border_strong: "#363642"
    primary: "#BEF264"
    primary_bright: "#D9F99D"
    primary_container: "#1E2812"
    on_primary: "#09090B"
    semantic:
      healthy_mint: "#34D399"
      healthy_container: "#0D2820"
      quota_amber: "#FBBF24"
      quota_container: "#2B210B"
      pool_sky: "#38BDF8"
      pool_container: "#0C2231"
      error_coral: "#FB7185"
      error_container: "#2D1219"
      reasoning_violet: "#C084FC"
      reasoning_container: "#221530"
    ink:
      primary: "#FAFAFA"
      secondary: "#A1A1AA"
      muted: "#71717A"
      faint: "#52525B"
  typography:
    display:
      family: "Space Grotesk"
      weights: [500, 600, 700]
      sizes_sp:
        display_small: 32
        headline_medium: 24
        title_large: 19
    body:
      family: "Plus Jakarta Sans"
      weights: [400, 500, 600, 700]
      sizes_sp:
        title_medium: 15
        body_large: 15
        body_medium: 13
        label_large: 13
    mono:
      family: "JetBrains Mono"
      weights: [400, 500, 600, 700]
      sizes_sp:
        title_small: 13
        body_small: 12
        label_medium: 11
        label_small: 10
  spacing:
    grid_base_dp: 8
    screen_horizontal_dp: 16
    card_padding_dp: 14
    card_gap_dp: 10
    chip_gap_dp: 6
  radii:
    chip_dp: 9
    input_dp: 12
    segmented_dp: 14
    card_dp: 18
    floating_dock_dp: 22
    sheet_top_dp: 28
  strokes:
    hairline_dp: 1
    active_dp: 1.5
  accessibility:
    min_touch_target_dp: 48
    contrast_target: "WCAG AA (>= 4.5:1 body, >= 3:1 large/UI)"
  motion:
    tab_crossfade_ms: 180
    accordion_expand_ms: 200
    accordion_spring_damping: 0.78
---

# DESIGN.md — Magpie Pulse Design System

> **Google Stitch & AI Coding Agent Contract**
> Upload this file alongside the reference screenshots in `docs/screenshots/` into [Google Stitch](https://stitch.withgoogle.com/) to explore UI/UX redesigns while preserving Magpie Pulse's brand precision, real telemetry data slots, and mobile ergonomics.

---

## 1. Visual Philosophy & Creative Direction

**Magpie Pulse** is a native Android telemetry console and control plane for [`yetone/magpie`](https://github.com/yetone/magpie) (a multi-provider LLM API gateway).

Its visual language—**Precision Telemetry Studio**—takes inspiration from broadcast oscilloscopes, audio synthesizers, and developer command consoles:

- **Matte Carbon Canvas, Never Muddy Gray**: True deep zinc-carbon (`#09090B`) with subtle layered matte surfaces (`#121216` -> `#1A1A20`) separated by crisp `1dp` hairlines (`#26262E`), avoiding generic flat gray cards or heavy blurry drop shadows.
- **High-Voltage Accent Discipline**: **Signal Volt (`#BEF264`)** is reserved strictly for active navigation pills, primary CTAs (`Compare Live`, `+ New Pool`), top-ranked winners, and live throughput peaks. Do not flood secondary elements with lime.
- **Color Means Telemetry**: Every semantic accent encodes a specific operational meaning across all 5 screens:
  - **Mint (`#34D399`)**: `200 OK` healthy models, fast latency, cache hits, remaining quota > 30%.
  - **Amber (`#FBBF24`)**: `429 Quota` rate limits, Contender B in 1v1 comparisons, expiring quota alerts.
  - **Sky (`#38BDF8`)**: Routing pools (`group/*`), Web UI management port (`:3430`), mode filters.
  - **Coral (`#FB7185`)**: `401/504` errors, unreachable gateway, destructive actions, active filter `Reset` pill.
  - **Violet (`#C084FC`)**: Collapsible `<think>` reasoning traces during live SSE streaming.
- **Tabular Monospace Precision**: All latency (`122ms`), throughput (`94.6 t/s`), token counts (`412.5K`), costs (`$3.842`), ports (`:3425`), and model IDs (`openai/gpt-4.1`) MUST use `JetBrains Mono` for vertical alignment and instant visual scanning.

---

## 2. Shell Architecture & Anti-Scroll Layout Rules

Magpie Pulse must never force users to scroll endlessly past long lists to reach downstream sections. Every screen follows a strict 3-tier vertical layout:

1. **Persistent Minimal Top Header**:
   - Left: Animated live pulse dot (`7dp`) + `MAGPIE PULSE` title + tappable live status subtitle (`ONLINE • 192.168.1.42:3425` or `TLS ONLINE`).
   - Right: 4 compact circular/pill action buttons (`AI Assistant`, `Account / Watchdog`, `Export / Share`, `Node Switcher`).
2. **Pinned Top Controls (Above Scroll Region)**:
   - **Segmented Section Switcher**: Instant 1-tap toggle between major peer sections on each tab (e.g., `Endpoints` vs `Telemetry & Quotas`, `Leaderboard` vs `24h Trends`, `1v1 Compare` vs `Multi Race` vs `4-API Lab`, `Pools` vs `Quick Builder`, `Benchmarks` vs `Health Probes`).
   - **Pinned Fast Filter Bar** (on list-heavy tabs like Ranks, Health, Groups, History): Compact 1-row search field + always-visible horizontal 1-tap Status/Mode/Provider filter chips + prominent coral `Reset` chip at index 0 when any filter is active.
3. **Scrollable Accordion Body + Floating Bottom Dock**:
   - Heavy secondary cards (`Top Performers`, `Gateway Pulse`, `Live Throughput`, `Quotas & Usage`, `One-Tap Provider Grouping`, `Dual-Port Schematic`) use **Collapsible Accordions** (`StudioAccordionCard`) with live inline KPI summaries in their collapsed headers.
   - A translucent floating pill dock (`22dp` radius, `CarbonHairlineStrong` border, edge-to-edge `navigationBarsPadding`) anchors the 5 top-level destinations: **Health**, **Bench**, **Ranks**, **Groups**, **History**.

---

## 3. Core Component Specifications

### A. Collapsible Accordion Card (`StudioAccordionCard`)
- **Shape**: `18dp` rounded corners, `CarbonSurface` (`#121216`), `1dp` border (`#26262E` collapsed, accent @ 38% expanded).
- **Header**: Minimum `56dp` height, `34dp` tinted icon badge, uppercase mono eyebrow (`10sp`), bold title (`15sp`), live inline telemetry subtitle (`11sp` mono), optional status badge pill, rotating `180°` chevron.
- **Animation**: `expandVertically(spring(damping = 0.78))` + `fadeIn(160ms)`.

### B. Pinned Fast Filter Bar (`Ranks`, `Health`, `Groups`, `History`)
- **Row 1**: `44dp` search input (`JetBrains Mono`, clear icon when non-empty) + `Filter` drawer toggle button with active filter badge count.
- **Row 2**: Horizontal `LazyRow` of 1-tap Status / Mode chips (`9dp` radius, `5dp` vertical / `9dp` horizontal padding). When any filter is active, a coral `Reset` chip appears first.
- **Row 3 (Ranks)**: Always-visible 1-tap Provider strip (`All Providers`, `OPENAI`, `ANTHROPIC`, `GOOGLE`, `DEEPSEEK`, `GROUP`).
- **Expandable Drawer**: Sort chips + `Group by Provider` accordion mode toggle.

### C. Ranked Model Card (`Ranks -> Leaderboard`)
- **Collapsed State**: Independent selection checkbox (`48dp` target), 2-digit rank number (`01`), model ID, status pill + inline `TTFT • TPS`, circular radial **Composite Score Arc Badge** (`0–100`), expand chevron.
- **Expanded State**: 3-column metric strip (`START (TTFT)`, `SPEED (TPS)`, `UPTIME`) + 5-bar mini latency sparkline. Ranks `#1–#2` open expanded by default; ranks `#3+` start compact to maximize viewport density.

### D. Live Streaming Arena (`Bench`)
- **1v1 Compare**: Dual model selector pill with center swap button (`A <-> B`), collapsible single-line Prompt & Preset drawer (auto-collapses during live races), prominent full-width Signal Volt CTA (`COMPARE A vs B LIVE`), live lead delta bar (`A leads TTFT by 28ms`), side-by-side live stream cards with `<think>` violet trace accordion.
- **4-API Protocol Lab**: Target model picker + `Verify All 4 Protocols` CTA + 4 endpoint verification cards (`/v1/chat/completions`, `/v1/responses`, `/v1/messages`, `/v1beta/models/{model}:generateContent`) with HTTP code, latency pill, and single-protocol re-probe button.

### E. Real-Time Telemetry & Quotas (`Health -> Telemetry & Quotas`)
- **Live Throughput & Connections**: Radial active-socket arc gauge (`CAP 6`), live `tok/s` headline, session token counter, and Vico smooth-gradient area chart (`Throughput` / `Active Sockets` segmented toggle).
- **Quotas & Usage Analytics**: Nested collapsible `Provider Quota Windows` (colored progress bars + `Resets in Xh Ym` countdown badges) and `Token Spend & Cache Hit` (USD/CNY toggle, Est. Spend, Cache Hit %, Input/Output tokens, per-model breakdown).

---

## 4. UX Redesign Opportunities to Explore in Google Stitch

When feeding `DESIGN.md` and `docs/screenshots/*.png` into Google Stitch, focus redesign iterations on these high-impact improvements:

1. **Top Header Breathing Room**: On `412dp` phones, the host subtitle (`ONLINE • 192.168.1.42...`) currently truncates slightly next to the 4 right-hand action buttons. Explore merging `Export` + `Account` into a cleaner overflow/profile menu or tightening top chrome to a 2-action bar (`AI` + `Node/Profile`) so the live gateway host is never clipped.
2. **Search Placeholder Clarity**: Several search inputs (`Search provider/model or`, `Fast search ranked models,`) truncate on narrow widths—shorten placeholders (`Search models...`, `Search pools...`, `Search history...`).
3. **Health Endpoint Row Action Hierarchy**: Each endpoint row currently shows 3 trailing icon buttons (`Bench`, `Probe`, `More`) next to the model name, causing long model IDs (`anthropic/claude-son...`) to ellipsize early. Explore moving the action strip cleanly below the model ID or into an expandable row footer so full model names stay readable.
4. **Richer Visual Data Contrast in 24h Trends**: The dual Vico area fills in `06_ranks_trends_24h.png` overlap in opacity when 3 models are plotted together—explore crisp stroke-only lines with subtle top-line gradient or interactive crosshair tooltips.
5. **Beginner vs. Power-User Progressive Disclosure**: Keep plain-English micro-hints (`Lower is faster`, `72% left`) prominent while tucking raw CLI commands and HTTP JSON payloads neatly inside expandable drawers.

---

## 5. Non-Negotiable Engineering & Policy Guardrails

Any redesign exported from Google Stitch back into Jetpack Compose MUST preserve:

- **Zero Fake/Mock Data**: All runtime metrics come strictly from live `yetone/magpie` HTTP/SSE responses, Room SQLite history, or optional Firestore sync.
- **Minimum `48dp x 48dp` Touch Targets** on every interactive control (`IconButton`, filter chips, accordion headers, checkboxes).
- **Edge-to-Edge Safe Areas**: `statusBarsPadding()` on top bars and `navigationBarsPadding()` on floating docks and modal sheets.
- **Local-First, Zero Login Wall**: No mandatory sign-in screen blocking launch; Google Sign-In remains optional inside Account & Sync.
- **Google Play Creator Compliance**: Zero ads, zero `CAMERA` or `LOCATION` permissions (uses Play Services Code Scanner and `NsdManager`).
