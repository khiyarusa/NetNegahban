# Stage 28 — Performance budgets, weak-phone mode

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Enforce the performance law with measurements: cold start, APK size, idle RAM, background battery,
frame rate, measurement CPU — budgets as CI gates, plus auto weak-phone mode that trades decoration
for smoothness without losing function.

## User value
Weak/old phones are first-class in Iran. An app that stutters on a Galaxy A-series or old Xiaomi
will be uninstalled regardless of features; budgets proven in CI keep every future stage honest.

## Scope
- Budget enforcement: cold start <1.5s (emulator proxy + method documented), base APK <15MB, idle
  RAM <80MB, background <0.5% battery/day (policy + proxy metrics), 60fps key flows, Rust bench
  regressions >10% fail.
- Weak-phone detection (RAM, CPU cores, API level, measured frame times) + mode: reduced
  stagger/blur/shadows, lower gauge graph points, capped probe connections, skeleton simplification;
  manual override in settings.
- Startup optimization: lazy init, defer Rust load/analytics-free path, baseline profile generation,
  R8 full mode verification, resource shrinking, font subsetting audit.
- Memory/CPU audit: leak checks (LeakCanary debug), allocation hotspots in measurement/UI, bitmap
  caps.

## Non-scope (explicitly not this stage)
- No feature removal in weak mode; decoration scales, capability does not.
- No micro-optimizing Rust beyond bench evidence.

## Prerequisites
Stages 21, 26-27 green (service + animation + polish to measure).

## Skills and tools to read/use
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Macrobenchmark/baseline profiles, APK analyzer, criterion, CI size/perf jobs, LeakCanary debug.

## Implementation tasks (in order, small steps)
1. Wire budget gates into CI with budgets.env single source; fail on breach with clear message +
   numbers.
2. Baseline profile + startup trace; fix top startup costs (class loading, font, Rust .so load
   timing).
3. Weak-phone mode implementation + settings override + screenshot set in weak mode.
4. Frame-timing runs home/speed/diagnosis/usage scroll; fix jank (recomposition, overdraw,
   allocations).
5. APK composition audit: per-ABI sizes, largest deps, font/asset trimming; record numbers.

## Files/modules likely touched
- scripts/ci/budgets.env + CI perf/size jobs, baseline profile
- ui/perf/WeakPhoneMode.kt, settings toggle, docs/06 update with measured numbers

## UX details
- Weak mode still beautiful and alive: core micro-interactions kept, expensive decoration trimmed;
  user can override either way.
- Settings explains mode in one plain sentence; auto-detection never nags.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Budget proxy (emulator) vs real weak device gap: document method, leave headroom, manual device
  numbers recorded when available.
- Baseline profile stale after UI changes: regeneration step in release checklist (31).
- Weak detection false positive on strong phone: override + conservative thresholds.

## Tests to add
- CI budget gates green with numbers; bench regression gate armed.
- Weak-mode screenshots + UI tests; startup test (cold/warm) in CI.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- All budgets enforcing (not reporting) and green; numbers in PROGRESS.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + budget table (measured vs limit) in PROGRESS + weak-mode screenshots.

## PROGRESS.md entry
Update the stage 28 row to: `| 28 Performance budgets, weak-phone mode | done | <short SHA> | green <run URL or id> | Budgets enforcing + weak-phone mode complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- CI perf noise causing false reds: median-of-runs, headroom thresholds, quarantine procedure
  documented (never silent weakening).
- R8 full mode breaking reflection/UniFFI: keep rules tested by release build smoke test.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
