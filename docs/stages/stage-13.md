# Stage 13 — Usage history, charts, daily/weekly/monthly

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
History that tells a story: every speed/ping/DNS test and daily usage snapshot stored locally
(Room), beautiful animated charts (daily/weekly/monthly usage, test history with network context),
compare views, and retention controls — all offline, all fast.

## User value
Patterns beat single numbers: 'پنجشنبه‌ها شب اینترنت کند می‌شه' or 'مصرفم این ماه دو برابر شده' only
appear in history. This turns NetNegahban from a tester into a guardian with memory.

## Scope
- Room schema: test results (speed/ping/DNS with context: transport, operator, RAT, signal, server,
  method labels), daily usage snapshots, plan events; migrations tested; indices for range queries;
  retention setting (keep 3/6/12 months/forever) with prune job.
- Rust aggregation for chart series: bucketing (day/week/Jalali month), smoothing options,
  min/max/median bands, downsampling for weak phones (max points cap) — pure + property-tested.
- Charts UI (custom Compose Canvas, no heavy chart lib): animated bars/line, touch scrub with
  tooltip (value + Jalali date), RTL-aware axis decision documented, empty states that teach.
- History screens: tests list with filter chips (همه/سرعت/پینگ/DNS), detail view, compare two tests
  side by side, usage chart screen linked from مصرف من.

## Non-scope (explicitly not this stage)
- Export/share cards (23), outage log (16) — schema leaves room, features later.
- No cloud sync ever; local only.

## Prerequisites
Stages 06-12 green (results + usage + plan exist to record).

## Skills and tools to read/use
- `skills/usage-stats/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Room + migration tests, Compose Canvas charts, Rust bucketing + proptest, screenshot fixtures with seeded history.

## Implementation tasks (in order, small steps)
1. Design schema + DAOs with range queries; write migration tests from each prior version (stage
   06/07/11 tables).
2. Daily snapshot job (WorkManager) recording usage totals per transport; backfill from
   NetworkStatsManager where possible, labelled as backfilled.
3. Rust series aggregation: Jalali month buckets, week definition (Saturday start for fa,
   documented), downsampling preserving peaks.
4. Chart components: animated entry (bars grow, line draws), scrub tooltip, reduced-motion instant
   render, TalkBack summary of chart (min/max/trend sentence).
5. History list/detail/compare UI; retention setting + prune; storage size shown in settings
   (honest, small).

## Files/modules likely touched
- data/history/{Entities,Dao,Database,Migrations}.kt
- core/crates/nn-stats/src/series.rs, ui/history/{HistoryScreen,Charts,Compare}.kt, strings fa/en/ru

## UX details
- Charts spacious, one series per chart, big touch targets for scrubbing, Jalali dates on axis in
  fa; trend sentence above chart ('مصرفت این هفته ۲۰٪ بیشتر از هفته پیشه').
- Empty history is encouraging, not blank: illustration + 'اولین تست سرعتت رو بگیر' button.
- Compare view highlights differences with arrows + words, not colour alone.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Huge history (years): queries paged, charts downsampled, scroll smooth on weak phone (perf test).
- Jalali month boundaries + leap Esfand buckets exact.
- Clock set backwards: snapshots keyed safely, no duplicate-day corruption.
- Database corruption: fallback to recreate with user-visible honest message, never crash loop
  (backup before migration).

## Tests to add
- Rust: bucketing/downsampling properties (totals preserved, peaks kept).
- Room migration tests all versions; DAO range-query tests.
- Screenshots: charts (seeded), list, compare, empty fa/en light/dark; TalkBack chart summary test.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Migration tests green; chart screenshot matrix green; DB size for seeded year reported in
  PROGRESS.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + chart/history screenshots + migration evidence in PROGRESS.

## PROGRESS.md entry
Update the stage 13 row to: `| 13 Usage history, charts, daily/weekly/monthly | done | <short SHA> | green <run URL or id> | History + Jalali charts + compare complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Custom charts accessibility: summary sentence + data table alternative in detail; test with
  TalkBack semantics.
- Snapshot job reliability vs OEM killers: backfill path + honest gaps in chart (missing day shown
  as gap, not zero).
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
