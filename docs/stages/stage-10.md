# Stage 10 — Per-app data usage (NetworkStatsManager)

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Per-app data usage users can trust: today/week/month, Wi-Fi vs mobile split, foreground/background,
top consumers with app icons, unusual-spike detection inputs, all via NetworkStatsManager behind the
usage-access education flow, aggregated fast in Rust.

## User value
'کدوم برنامه اینترنتم رو خورد؟' is the most-asked question in Iranian mobile life. A clear ranked
list with icons and plain numbers ends guesswork and plan anxiety.

## Scope
- Kotlin data layer: NetworkStatsManager queries (querySummaryForDevice, queryDetails per UID) for
  day/week/month/custom ranges, Wi-Fi/mobile split, roaming flag where available; app label/icon
  resolution with caching; uninstalled/removed-app buckets labelled honestly.
- Rust aggregation (nn-stats): ranking, shares, daily series, spike detection (vs trailing median),
  formatting inputs; pure and property-tested so totals reconcile (sum of apps + system/other =
  device total, difference shown as 'سایر/سیستم' never hidden).
- UI: مصرف من screen v1 — period chips (امروز/این هفته/این ماه), mobile/Wi-Fi toggle, ranked list
  with animated share bars, total hero number, tap app for detail (daily mini-chart, fg/bg split).
- Permission flow: education card (stage 04 component) -> system usage-access settings deep-link ->
  re-check on resume; denied state still shows device totals if available with honest limits.

## Non-scope (explicitly not this stage)
- No blocking/limiting apps (impossible without VPN — never fake it; stage 12 warns only).
- No plan model yet (11), no charts history beyond per-app daily mini-chart (13).

## Prerequisites
Stages 02-05 green; permission education component ready. Android API behaviour verified: usage
access is special app-op, not runtime permission.

## Skills and tools to read/use
- `skills/usage-stats/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: NetworkStatsManager, PackageManager (labels/icons), Rust aggregation + proptest, fake stats fixtures for screenshots.

## Implementation tasks (in order, small steps)
1. Implement stats queries with correct bucket alignment (day boundaries in Asia/Tehran, Jalali
   display via formatters), handling API-level differences and empty buckets.
2. Aggregation in Rust: totals reconciliation, ranking stability (ties), share computation, spike
   flags; property tests (sum invariants, no negative, monotonic ranges).
3. Icon/label cache with memory cap (weak phones); placeholder icon for removed apps.
4. UI list with animated bars, period/transport switching with content crossfade, detail sheet;
   loading skeleton, empty state (هنوز مصرفی ثبت نشده), denied state with education.
5. Reconciliation display: device total vs sum-of-apps difference row labelled, explained in one
   line.

## Files/modules likely touched
- android/.../platform/UsageStatsRepository.kt, ui/usage/{UsageScreen,AppDetailSheet}.kt
- core/crates/nn-stats/src/usage.rs, strings fa/en/ru

## UX details
- Top consumer obvious in one second: big icon, name, GB/MB in Persian numerals option, share bar
  animated; total hero at top with period label.
- Numbers human: ۱٫۲ گیگابایت not 1234567890 bytes; detail shows exact bytes for those who tap.
- Denied permission is not a dead end: explains exactly what is missing and offers the settings
  path, app remains useful.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Usage access granted then revoked: screen degrades gracefully on resume.
- Dual-SIM: mobile usage is device-level on many APIs; label honestly if per-SIM split unavailable,
  never invent split.
- Clock/timezone travel: buckets by local day, travel note in detail if range spans offset change.
- Huge numbers (100+ GB): formatting scales, bars remain proportional, no overflow/clipping at 1.3x
  font.
- Work profile / cloned apps: separate UIDs shown distinctly where Android reports them.

## Tests to add
- Rust property: reconciliation invariants, ranking, spike detection on synthetic series.
- Kotlin unit: bucket range computation (day/week/month boundaries, Jalali month display),
  label/icon fallback.
- Screenshots: list, detail, denied, empty fa/en light/dark with fixture data.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Reconciliation invariant tests green; screenshot matrix with fixtures green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + usage screenshots + reconciliation test evidence in PROGRESS.

## PROGRESS.md entry
Update the stage 10 row to: `| 10 Per-app data usage (NetworkStatsManager) | done | <short SHA> | green <run URL or id> | Per-app usage with reconciled totals complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- NetworkStatsManager inaccuracies vs operator billing: UI states figures are phone-measured
  estimates, operator count may differ (honesty line, stage 11 plan math uses same caveat).
- Query cost on long ranges: cache aggregates, query off main thread, cap range.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
