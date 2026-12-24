# Stage 38 — Performance audit final

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Final performance audit of released build: budgets re-measured (startup, size, RAM, frames, benches,
guardian policy), regression comparison vs stage 28 baselines, fixes or documented headroom for
1.0.1.

## User value
Proves the weak-phone promise on the shipped artifact and catches late-stage bloat (help content,
assets, hardening) before users on old phones do.

## Scope
- Re-measure all docs/06 budgets on release build; compare stage 28 numbers; investigate regressions
  >10%.
- APK composition final audit; Rust bench suite vs baselines; frame timing key flows; guardian
  sampling policy simulation re-run.
- Fix regressions within scope (trim, lazy-load, profile refresh) with gates re-green; else document
  with severity.

## Non-scope (explicitly not this stage)
- No feature changes; performance fixes only.
- No budget weakening to pass; breaches reported plainly.

## Prerequisites
Stage 35 released; stage 28 baselines recorded.

## Skills and tools to read/use
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: CI perf/size/bench jobs, APK analyzer, Macrobenchmark/baseline profile refresh.

## Implementation tasks (in order, small steps)
1. Run full budget suite on release commit; tabulate measured vs budget vs stage-28 baseline.
2. Fix regressions; refresh baseline profile if UI changed; re-verify.
3. Audit report doc + PROGRESS verdict with numbers.

## Files/modules likely touched
- docs/qa/performance-audit.md, perf fixes, budgets.env unchanged unless justified

## UX details
- Weak-phone mode re-verified visually after any trim; no beauty regression.

## Edge cases (each needs a designed state, never a crash or blank screen)
- CI perf noise: median runs, compare trends not single samples.

## Tests to add
- Budget/bench/frame gates green on final numbers.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- All budgets green or breach explicitly reported with fix plan; no silent threshold change.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
Audit table numbers + CI run in PROGRESS.

## PROGRESS.md entry
Update the stage 38 row to: `| 38 Performance audit final | done | <short SHA> | green <run URL or id> | Final performance audit complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Emulator proxy limits stated; device numbers added if available, labelled by device.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
