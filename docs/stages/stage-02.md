# Stage 02 — Kotlin Compose shell, design system tokens

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Build the Android app shell: single-activity Jetpack Compose app with the NetNegahban design system
(tokens for color, type, spacing, shape, motion), navigation skeleton with the three home choices,
dark/light themes, and the Rust core loaded and smoke-tested on device/emulator in CI.

## User value
First impression is the product: a spacious, modern, lively Persian-first shell proves to Amin and
users that this is not another dry utility; every later screen inherits tokens instead of
improvising.

## Scope
- Gradle project under android/: app module, Kotlin + Compose BOM pinned, minSdk chosen for weak/old
  phones (justify in PROGRESS; target arm64 primary, armv7 + x86_64 emulator), R8/resource shrinking
  configured but not yet aggressive.
- Design tokens: deep teal + warm amber palette (light/dark, AA contrast pairs documented), 8dp
  spacing scale, corner radii, elevation, typography scale (Vazirmatn fa, Inter en/ru — font
  licensing checked and recorded), motion tokens (durations/easings/springs) consumed by stage 26.
- Navigation skeleton: home with exactly three main choices (تست سرعت / مصرف من / چرا کنده؟) as
  large animated cards, quiet secondary row (تاریخچه، وای‌فای، سیگنال، DNS، تنظیمات) as placeholder
  destinations with designed empty states, bottom/back behaviour correct in RTL.
- Theme + locale plumbing hooks (full i18n stage 03): CompositionLocal for tokens, status/nav bar
  styling, edge-to-edge with insets handled.
- Rust .so packaging per ABI via cargo-ndk in CI, loaded at startup off the main thread, ffi_version
  shown in a debug/about placeholder; load failure shows a designed error state, never a crash.

## Non-scope (explicitly not this stage)
- No real measurements, usage stats, or plan logic (later stages); cards navigate to honest 'coming
  in stage NN' empty states only if needed for navigation testing — better: destinations exist with
  empty-state design, no fake data anywhere.
- No onboarding (stage 04), no widgets/service (21-22).

## Prerequisites
Stages 00-01 green; FFI v1 available. Font files and licences verified before bundling (Vazirmatn
OFL, Inter OFL).

## Skills and tools to read/use
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Gradle wrapper, ktlint/detekt, Compose screenshot tests (Paparazzi or Roborazzi — pick one, record why), cargo-ndk in CI.

## Implementation tasks (in order, small steps)
1. Scaffold Gradle with version catalog (libs.versions.toml); pin every dependency; enable
   configuration cache; CI builds assembleDebug + unit tests.
2. Implement token objects (Color, Type, Space, Shape, Motion) + NetNegahbanTheme; add a token
   gallery debug screen (debug builds only) for screenshot QA.
3. Build home screen: hero area, three large choice cards with press animation (scale/spring) and
   icon+label, secondary destinations quiet at bottom; max 3 main choices is a hard rule, tested by
   screenshot review.
4. Navigation graph with type-safe routes; back stack behaviour and RTL mirroring verified;
   placeholder destinations share one EmptyState component.
5. Package Rust libs per ABI in CI (cargo-ndk), load async, surface ffi_version; measure cold start
   on emulator and record baseline (budget <1.5s weak phone, stage 28 enforces).
6. Screenshot tests: home fa/en, light/dark, 1.3x font; upload artifacts; ktlint/detekt gates on.
7. APK size report in CI (base APK budget <15MB) — enforcing from this stage since an APK now
   exists.

## Files/modules likely touched
- android/settings.gradle.kts, android/build.gradle.kts, android/gradle/libs.versions.toml
- android/app/src/main/java/.../ui/theme/{Tokens,Theme,Type}.kt, ui/home/HomeScreen.kt,
  ui/navigation/NavGraph.kt, ui/components/EmptyState.kt
- android/app/src/main/AndroidManifest.xml, .github/workflows/ci.yml (android + screenshot + size
  jobs real)

## UX details
- Spacious: generous padding (min 20dp screen margins), one hero element, cards big enough for
  thumbs (>=72dp tall), nothing crowded; if a screen needs scrolling to understand, it is wrong.
- Lively from the first pixel: card press springs, screen transitions slide/fade with shared easing,
  count-up-ready hero; reduced-motion setting already honoured via Motion tokens (stage 25
  completes).
- Persian labels first-class: home choices in Persian by default locale fa, correct RTL order (first
  choice at start/right), numerals placeholder ready for stage 03 toggle.
- Status never by color alone: icon + text on every state chip.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Font missing/fails to load: fall back to system font, never crash or tofu boxes in screenshots.
- Dark mode + RTL + large font combined must not clip card labels (screenshot matrix covers it).
- Rust .so missing for an ABI: designed error screen with plain Persian explanation and retry, app
  still opens settings/about.
- Rotation/process death on home: navigation state restored, no duplicate destinations.

## Tests to add
- Screenshot matrix fa/en x light/dark x font scale; token contrast unit test (AA pairs computed,
  not eyeballed).
- Compose UI test: three main choices visible and clickable, secondary destinations reachable, back
  returns home.
- Unit: token scales monotonic, motion durations within budget caps.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- APK size gate enforcing (<15MB base); screenshot artifacts uploaded; lint/detekt/ktlint green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + screenshot artifacts (home fa RTL light/dark) + APK size number + cold-start baseline in
PROGRESS.md.

## PROGRESS.md entry
Update the stage 02 row to: `| 02 Kotlin Compose shell, design system tokens | done | <short SHA> | green <run URL or id> | Compose shell + design tokens + 3-choice home; screenshots/size green |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Compose BOM/AGP version mismatch churn: pin via version catalog, upgrade in dedicated commits.
- Font bundling inflates APK: subset Vazirmatn weights actually used; measure in size gate.
- Screenshot test flakiness (animation frames): freeze animations in tests via Motion token
  override.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
