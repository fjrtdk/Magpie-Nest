# Google Stitch UI/UX Redesign Kit — Magpie Pulse

Everything you need to redesign **Magpie Pulse** on [Google Stitch (`stitch.withgoogle.com`)](https://stitch.withgoogle.com/) using real screenshots of the current Android app, the root [`DESIGN.md`](../DESIGN.md) token specification, and copy-paste prompts.

---

## Quickstart Workflow (5 Minutes)

1. **Open [stitch.withgoogle.com](https://stitch.withgoogle.com/)** and create a new **Mobile App** project (`412 × 915 dp` Android canvas).
2. **Attach Visual References**: Upload the real screenshots from [`docs/screenshots/`](screenshots/) for the screens you want to redesign (e.g., `01_health_endpoints.png`, `03_bench_live_arena.png`, `05_ranks_leaderboard.png`, `07_groups_pools.png`, `09_history_archive.png`).
3. **Supply Design System Context**: Paste or import the root [`DESIGN.md`](../DESIGN.md) file so Stitch locks onto Magpie Pulse's exact semantic color tokens, typography pairing, and anti-scroll accordion structure.
4. **Paste a Prompt Below**: Start with the **Master 5-Screen Prompt** to generate a cohesive full-app redesign canvas, then iterate on individual screens with the **Per-Screen Prompts** or test alternate looks with the **Theme Modifiers**.
5. **Export & Hand Back to Code**: In Google Stitch, export the updated **`DESIGN.md`** (and optionally screenshots or HTML/CSS layout specs), replace `/DESIGN.md` in this repo, and prompt your coding agent to apply the updated design directly to Jetpack Compose Material 3.

---

## 1. Master Multi-Screen Redesign Prompt (Copy & Paste into Stitch)

> **Best used with**: `DESIGN.md` + `01_health_endpoints.png`, `03_bench_live_arena.png`, `05_ranks_leaderboard.png`, `07_groups_pools.png`, `09_history_archive.png` attached.

```text
Redesign the mobile UI/UX for "Magpie Pulse" — an Android telemetry console and LLM API gateway controller for yetone/magpie (412x915dp Android Material 3 mobile layout, edge-to-edge safe areas).

Follow the color tokens, typography (Space Grotesk display, Plus Jakarta Sans body, JetBrains Mono telemetry), and semantic status rules defined in DESIGN.md, and use the attached current app screenshots as functional ground truth so no real capabilities are lost.

Generate a cohesive 5-screen mobile redesign sharing a clean persistent Top Header (live connection dot, gateway host without truncation, compact AI + Node actions) and a 5-tab Floating Bottom Dock (Health, Bench, Ranks, Groups, History):

1. Health Screen: Pinned "Endpoints | Telemetry & Quotas" switcher, compact search + 1-tap status pills (All, Healthy, Issues, Untested, Disabled), a slim gateway status strip, and crisp endpoint cards where long model IDs (like anthropic/claude-sonnet-4) never truncate awkwardly next to action buttons.
2. Bench Screen: Pinned "1v1 Compare | Multi Race | 4-API Lab" switcher, compact dual model picker (A vs B) with swap button, single-line collapsible prompt bar, high-contrast Signal Volt primary CTA ("Compare A vs B Live"), live speed delta bar, and side-by-side streaming response cards with TTFT (ms), TPS (tok/s), and collapsible violet <think> reasoning trace badges.
3. Ranks Screen: Pinned "Leaderboard | 24h Trends" switcher, pinned fast search + always-visible Status filter strip + always-visible Provider filter strip + Reset chip, collapsible "Top Performers & Actions" summary accordion, and scannable ranked model cards with circular Composite Score ring (0-100), selection checkbox for pool building, inline TTFT/TPS, and expandable sparkline details.
4. Groups Screen: Pinned "Pools | Quick Builder" switcher, search + mode filter chips (ALL, SMART, ORDER, ROTATE, USAGE, PACE), "+ New Pool" and "AI" buttons, and collapsible routing pool cards displaying ordered member pills, copyable magpie CLI command, and "Test Failover" / "Edit" actions.
5. History Screen: Pinned "Benchmarks | Health Probes" switcher, compact search & filter bar, local-first / optional Cloud Sync status strip, and chronological expandable telemetry run cards showing TTFT, TPS, token count, and total duration.

UX priorities:
- Zero endless scrolling: keep major sections tabbed or collapsed into accordions with live inline summaries.
- Beginner + pro clarity: pair numeric telemetry (ms, tok/s, 429) with calm, readable hierarchy and plain-English cues.
- Strict 48dp minimum touch targets and generous breathing room between dense metrics.
```

---

## 2. Per-Screen Refinement Prompts

Use these focused prompts inside Google Stitch when polishing one screen or sheet at a time.

### Health — Endpoints & Telemetry (`01_health_endpoints.png`, `02_health_telemetry_quotas.png`, `11_health_quotas_usage.png`)
```text
Refine the Magpie Pulse "Health" screen in two linked mobile views (412x915dp):
- View A (Endpoints): Redesign the endpoint list rows so full model IDs like "anthropic/claude-sonnet-4" and "deepseek/deepseek-r1" display cleanly on one line with latency aligned right, status badge below (200 OK in Mint #34D399, 429 QUOTA in Amber #FBBF24, 504 ERR in Coral #FB7185), and compact Bench / Probe / Overflow actions aligned without crowding the model name. Include a collapsible "Inspect Raw Error Payload" drawer on failed rows.
- View B (Telemetry & Quotas): Redesign three collapsible accordion cards stacked cleanly:
  1. Gateway Pulse (ping latency, healthy endpoint ratio 4/6, oscilloscope waveform, mean TTFT).
  2. Live Throughput & Connections (radial active-socket gauge, live tok/s KPI, session tokens, smooth area chart toggling Throughput vs Active Sockets).
  3. Quotas & Usage Analytics (provider quota countdown progress bars like "Claude Pro 5h Window — 72% left — Resets in 2h 24m", plus Token Spend & Cache Hit with USD/CNY pill toggle).
```

### Bench — Live Arena & 4-API Protocol Lab (`03_bench_live_arena.png`, `04_bench_protocol_lab.png`)
```text
Refine the Magpie Pulse "Bench" screen in two linked mobile views (412x915dp):
- View A (1v1 Live Compare): Maximize vertical space for the two side-by-side live streaming response cards so users can read model outputs comfortably while racing. Keep model A/B pickers, swap button, collapsible prompt preset row, and the primary Volt CTA compact at the top. Make the winner badge, TTFT/TPS delta bar, and collapsible violet <think> reasoning chip feel like a sleek motorsport telemetry split screen.
- View B (4-API Protocol Translation Lab): Showcase testing a single target model across all 4 Magpie translation endpoints (/v1/chat/completions, /v1/responses, /v1/messages, /v1beta/models/{model}:generateContent) with instant 200 OK / latency pills, expandable raw payload inspection, and a prominent "Verify All 4 Protocols" CTA.
```

### Ranks — Fast-Filtered Leaderboard & 24h Trends (`05_ranks_leaderboard.png`, `06_ranks_trends_24h.png`)
```text
Refine the Magpie Pulse "Ranks" screen in two linked mobile views (412x915dp):
- View A (Leaderboard): Keep the pinned fast search + 1-tap Status strip + 1-tap Provider strip ultra-compact so at least 3-4 ranked model cards appear immediately above the fold. Put the coral Reset chip at the front when filtered. Show the "Top Performers & Actions" podium as a single sleek collapsible bar by default. Give each ranked card a crisp circular Composite Score arc (0-100), selection checkbox, and clean expand/collapse metrics + mini bar sparkline.
- View B (24h Trends): Redesign the 24-hour multi-model TTFT and TPS charts so 3 overlapping model curves (gpt-4.1, claude-sonnet-4, gemini-2.5-pro) remain razor-sharp and distinct using clean line strokes, subtle top gradients, tappable legend filter pills, and a collapsible 24h delta summary table.
```

### Groups — Routing Pools & Quick Builder (`07_groups_pools.png`, `08_groups_quick_builder.png`)
```text
Refine the Magpie Pulse "Groups" screen in two linked mobile views (412x915dp):
- View A (Pools): Show a clean pinned search + routing mode chip strip (All, SMART, ORDER, ROTATE, USAGE, PACE) and collapsible routing pool cards. Expanded cards show numbered member chips, a monospace copyable "magpie group add ..." CLI snippet, live failover status (200 OK • 131ms), and clear Test Failover / Edit / Delete actions.
- View B (Quick Builder): Show two clean collapsible cards: "One-Tap Group by Provider" (pill chips like OPENAI (2), ANTHROPIC (1), GOOGLE (1), DEEPSEEK (1) + "Group All" CTA + "Ask Magpie AI" banner) and "Dual-Port Architecture" visualizing Inference (:3425) and Web UI Management (:3430) with a "Configure Gateway Node" button.
```

### Magpie AI Assistant Sheet (`10_magpie_ai_assistant.png`)
```text
Redesign the "Magpie AI Assistant" modal bottom sheet (412x915dp overlay with 28dp top corners and drag handle) so a user with zero knowledge of gateways, TTFT, or TPS feels immediately guided:
- Clean header with powered-by model selector pill ("openai/gpt-4.1") and close button.
- 3-way segmented tabs: "AI Chat | Group Builder | Suggestions".
- Collapsible "Plain-English Metrics & Routing Guide" card.
- Crisp starter prompt pills, distinct user vs assistant chat bubbles, and rich inline "Suggested Routing Pool" action cards with one-tap "Apply Group" and "Customize" buttons.
```

---

## 3. Swappable Visual Direction Modifiers

Append **one** of these optional blocks to any Stitch prompt above to rapidly compare alternative aesthetics:

### Option A — Refined Precision Telemetry Dark *(Default — Evolve Current Identity)*
```text
Visual Direction: Evolve the Matte Carbon (#09090B) and Signal Volt (#BEF264) dark instrument aesthetic. Increase card whitespace, tighten top app bar chrome so the gateway IP never clips, use ultra-crisp 1dp borders (#26262E) with subtle radial ambient glow behind active charts, and sharpen typographic hierarchy between Space Grotesk headings and JetBrains Mono telemetry numbers.
```

### Option B — Material 3 Expressive Adaptive (Light & Dark Pair)
```text
Visual Direction: Reimagine Magpie Pulse in Google's Material 3 Expressive design language with both a daylight Ceramic/Limestone light mode (#F6F7F4 surface, #111315 deep ink, deep moss-lime #4D7C0F primary) and matching OLED dark mode. Use expressive pill shapes, tonal surface elevation instead of heavy borders, soft springy segmented controls, and bold display numerals for TTFT and TPS.
```

### Option C — Swiss Editorial / Monochrome Minimalist Cockpit
```text
Visual Direction: Strip back visual chrome into a Swiss-grid monochrome developer cockpit: near-black canvas (#0A0A0C), crisp typographic rules, muted hairline dividers, restrained single-accent highlighting (Electric Lime #BEF264 only on live winning metrics and primary CTAs), and hairline sparklines inspired by Braun hardware and Linear/Raycast UI density.
```

---

## 4. Stitch-to-Jetpack Compose Handoff Checklist

Once you are happy with your redesigned screens in Google Stitch:

1. **Export `DESIGN.md`** from Stitch settings and replace `/DESIGN.md` at the root of this repository.
2. **Export Reference Images** of your approved Stitch screens (save them in `docs/stitch-target/` or upload them directly in chat).
3. **Map Tokens to Compose Theme**:
   - Update `app/src/main/java/com/example/ui/theme/Color.kt`, `Type.kt`, and `Theme.kt` from the new `DESIGN.md` YAML tokens (use `font-util` if switching bundled Google Fonts).
4. **Preserve All Interactive & Test Contracts**:
   - Keep all existing ViewModel StateFlows and event callbacks unchanged (`MagpiePulseViewModel.kt`).
   - Keep existing `Modifier.testTag(...)` identifiers so all 28 Robolectric unit, UI, and screenshot tests continue to pass.
   - Maintain `48.dp` minimum touch targets, `statusBarsPadding()` / `navigationBarsPadding()`, and zero fake/mock data.
5. **Regenerate Real Screenshots**:
   ```bash
   ./gradlew :app:testDebugUnitTest --tests com.example.AppScreenshotCaptureTest
   ```
   This automatically refreshes every PNG in `docs/screenshots/` to match your redesigned Jetpack Compose UI.
