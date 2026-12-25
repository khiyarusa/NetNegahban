# Skill: compose-ui

Build the Kotlin/Jetpack Compose UI: spacious tidy screens, max 3 main choices, design tokens,
navigation, state handling, and component library discipline. Persian-first, lively, weak-phone
smooth.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Any new screen, component, navigation change, or visual fix under android/.
- Design-token, theme, typography, or icon changes.
- Screenshot test failures or UI jank reports.

## Inputs to read first
- AGENTS.md golden rules, docs/02-ui-ux-design-system.md, docs/10-deep-specification.md section 11.
- skills/animation-system, skills/accessibility-rtl, skills/error-states.
- Existing token/component library — reuse before creating.

## Workflow
1. Start from tokens (color/type/space/shape/motion) and library components; new component only if
   pattern repeats or is genuinely new, then add it to the library with previews.
2. Layout spacious: >=20dp screen margins, 8dp grid, one hero element, max 3 main choices, advanced
   detail collapsed (progressive disclosure).
3. State: hoist state, unidirectional flow, StateFlow from repositories/Rust; UI never blocks;
   loading/empty/error/permission/offline states designed for every screen.
4. Strings only from resources fa/en/ru; numerals via formatter; bidi-isolate IPs/SSIDs/hostnames.
5. Animation via Motion tokens and library micro-interactions; reduced-motion and weak-phone
   variants included from the start.
6. Accessibility semantics with the layout, not after: descriptions, roles, focus order RTL, >=48dp
   targets, status icon+text.
7. Screenshot tests fa/en (+ru for text-heavy) light/dark, 1.3x font; review artifacts visually
   before claiming done.

## Checklist (before claiming done)
- [ ] Max 3 main choices; screen understandable in 3 seconds; nothing crowded.
- [ ] Tokens/components reused; no hardcoded colors/durations/strings.
- [ ] All states designed: loading skeleton, empty, error, permission, offline.
- [ ] RTL layout correct; icons mirror only where they should; charts/gauges deliberate.
- [ ] Touch targets >=48dp; contrast AA; status never colour-alone.
- [ ] Screenshot artifacts reviewed (fa RTL + en, light/dark).
- [ ] No measurement logic in Kotlin; Rust results rendered, not recomputed.

## Pitfalls (known traps in this domain)
- Crowded wall of detail because data exists — hide advanced detail until tap.
- Hardcoded English string or Latin numerals bypassing formatter (CI lint should catch; do not
  silence it).
- Recomposition storms from unstable state/lambdas causing jank on weak phones.
- Using colour alone for good/bad status; colour-blind users get nothing.
- Dialogs/sheets that trap TalkBack focus or break RTL back behaviour.

## Verification
- Screenshot matrix green and artifacts eyeballed, not just passed.
- Compose UI tests for main flow + states green; lint/detekt/ktlint green.
- Frame timing acceptable on key flows (stage 28 budgets).

## Lessons learned

2026-12-24 (stage 02): Robolectric Compose `captureToImage()` times out on host; use `createAndroidComposeRule<ComponentActivity>()` and draw `activity.window.decorView` into a software Bitmap. JNA AAR ships only Android dispatch; extract `linux-x86-64/libjnidispatch.so` from desktop JNA jar for host unit tests via `jna.boot.library.path`.

## Lessons learned

2026-12-24 (stage 04): off-screen permission actions in Compose tests need `performScrollTo()` before `performClick()`; wrap standalone card tests in a full-size Surface or Robolectric reports the text as not displayed.

2026-12-24 (stage 06): Speed gauge/result screens keep one hero number, plain verdict first, technical details collapsed; frozen-frame screenshots via motionEnabled=false and no real network in tests.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

## Lessons learned

2026-12-24 (stage 02): Compose screenshots under Robolectric hung on captureToImage() forceRedraw; drawing `activity.window.decorView` into a Bitmap with `@GraphicsMode(NATIVE)` produced real 822x1782 PNGs. Host JNA tests need the desktop `jnidispatch.so`: Android JNA AAR has only Android .so, so extract linux-x86-64 lib from the plain JNA jar via Gradle and set `jna.boot.library.path`. Keep `uniffi` CLI feature out of the default cdylib dependencies (added as feature later) to avoid compiling bindgen into every Android ABI.

2026-12-24 (stage 03): Locale override uses DataStore read in `attachBaseContext` + Activity recreate; onboarding step must persist separately so recreate does not reset flow. Numerals map only in `Formatters.digits`, keeping stored/FFI values ASCII; bidi isolation via U+2066/U+2069 verified in screenshot fixture.

2026-12-24 (stage 05): Hero state lives behind `LocalConnectionOverride` in shared `ui/connection` so screenshots/tests render every state (airplane/captive/VPN/no-net) without radio APIs, while features import shared package instead of each other (architecture gate).

2026-12-24 (stage 06): Speed gauge/result screens keep one hero number, plain verdict first, technical details collapsed; frozen-frame screenshots via motionEnabled=false and no real network in tests.

2026-12-24 (stage 07): Phase change morphs label+icon+gauge colour (download teal → upload amber); full result v2 keeps download/upload hero numbers, loaded-ping chip and plain-language bufferbloat grade with collapsed details.

2026-12-24 (stage 08): Ping screen keeps median + jitter/loss chips and visible method label; custom target errors are plain Persian; graph highlights spikes with icon+text, never colour alone.

2026-12-24 (stage 09): DNS screen shows ranked rows with recommendation reasoning, hijack chip with icon+text, and explanation/guidance collapsed until requested; system DNS is shown but never edited.

2026-12-24 (stage 11): Plan wizard asks one big question per step with GB/MB toggle; ring hero shows one dominant remaining number, days-left chip, predicted Jalali date labelled estimate and exhausted state.

2026-12-24 (stage 22): RemoteViews preview screenshots work under Robolectric by creating locale+night+fontScale Configuration contexts, applying RemoteViews to a measured FrameLayout, and drawing the view into a Bitmap; software ring bitmap needs RTL negative sweep. Widget layouts keep one stable id set across all variants to avoid RemoteViews ActionExceptions.

2026-12-24 (stage 23): Share card preview and 1080px bitmap use the same Compose content; export screens expose preview before SAF action, plain-language import summaries and error cards; report decision documented as text+HTML (no WebView/PDF dependency). Hardcoded contentDescription in new composables is caught by check-i18n; use stringResource.

2026-12-24 (stage 25): Accessibility settings card keeps native chips/buttons; 2.0x font screenshots for home/settings/speed/plan verified scrollable without clipped primary actions; NnChip labels allow 2 lines instead of ellipsis.

2026-12-24 (stage 26): Added NnGhostButton and NnLoadingButton to shared library; component gallery screenshots fa/en light/dark + 1.3x font; all screens continue to use library components and NnMotion tokens; weak-phone mode skips stagger/pulse/ring animations without removing core feedback.

2026-12-24 (stage 27): Added shared NnEmptyState, NnErrorState and NnSkeleton (shimmer only when motion enabled, static otherwise); replaced custom empty/loading cards in History, Usage, Outage, Wi-Fi and Report loading with shared components; check-ui-states.sh blocks bare CircularProgressIndicator() in feature UI.

2026-12-24 (stage 28): Weak-phone mode keeps visual life while scaling decoration (graph 60 pts no fill, skeleton static, stagger skipped); settings auto/on/off override is plain language; values-fa must include every default Persian string for lint.

2026-12-24 (stage 30): Robolectric unit tests read the source manifest path `src/main/AndroidManifest.xml` because debug merged manifest includes test-only activities; exported-component audit targets our own manifest plus CI source-manifest gate.

2026-12-24 (stage 33): Help/About combine bundled raw JSON (fa/en/ru) with forgiving Persian search normalization (ي/ك, ZWNJ, diacritics), deep-link article ids, numbered spacious paragraphs, and a discreet creator credit only in About via string resource; check-help.sh enforces content parity and credit placement.

2026-12-24 (stage 34): Final QA froze feature/string changes except P0/P1 fixes; golden-rules audit maps each UI law to screenshots/tests; physical-device rows (TalkBack speech, weak-device numbers) stay explicitly parked instead of claimed.
