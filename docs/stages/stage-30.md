# Stage 30 — Testing: unit, property, UI, screenshot CI

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Consolidate the test pyramid into a trustworthy gate: coverage map per module, flaky-test quarantine
procedure, screenshot matrix rationalized, instrumented tests on emulator matrix, and CI time budget
so gates stay fast enough to never be bypassed.

## User value
Amin's lesson from past projects: green CI must mean the real product works. This stage makes the
safety net complete, fast, and honest about what it does not cover.

## Scope
- Coverage map: Rust crates, Kotlin units, Compose UI, screenshots, instrumented (permissions,
  service, widgets, FFI load) — gaps listed with owner stage or accepted risk.
- Emulator matrix in CI: API levels (min, mid, latest), fa locale default run, one weak-device
  profile (low RAM) run for startup/perf smoke.
- Flaky policy: detection (rerun stats), quarantine with issue + expiry, never delete-to-green;
  screenshot diff threshold + review workflow.
- CI time budget: parallel jobs, caching verified, total wall time target documented; test sharding
  if needed.

## Non-scope (explicitly not this stage)
- No new product features; test infrastructure + gap-filling tests only.
- No coverage-percentage vanity gate; meaningful-module coverage instead.

## Prerequisites
Stages 00-29 green; test suites exist per stage to consolidate.

## Skills and tools to read/use
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/screenshot-qa/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: GitHub Actions matrix, emulator runner, coverage tools (llvm-cov/JaCoCo) reporting, screenshot test framework from stage 02.

## Implementation tasks (in order, small steps)
1. Inventory suites + runtimes; publish coverage map in docs/07 update with gaps and decisions.
2. Add missing critical tests found (permission revocation, process death restore, FFI load per ABI,
   guardian lifecycle).
3. Emulator matrix jobs with fa locale; weak-profile smoke (install, cold start, home render, speed-
   test fixture).
4. Flaky detection/quarantine procedure + first quarantine review (ideally empty).
5. CI timing report; parallelize/cache until wall-time target met without dropping gates.

## Files/modules likely touched
- .github/workflows/ci.yml (matrix/sharding), docs/07-testing-qa.md expansion
- test gap-fill files across core/android, scripts/ci timing report

## UX details
- Developer UX: failure output names scenario + screenshot diff artifact; a red run is diagnosable
  without rerunning locally.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Emulator flakiness vs real failures: retry policy distinguishes infra (emulator boot) from
  assertion failures; assertions never auto-retried to green.
- Screenshot diffs from font rendering drift: pinned emulator image/fonts.

## Tests to add
- This stage is tests: matrix green, gap tests added listed in PROGRESS, CI wall time reported.

## CI gates
- Docs-completeness job passes (stage files 00-39 present, PROGRESS.md and AGENTS.md present).
- Workflow YAML lints clean (actionlint or equivalent) and every job has a timeout and least-
  privilege permissions.
- Matrix + weak-profile smoke green; quarantine list empty or expiry-dated.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green across matrix + coverage map + wall-time numbers in PROGRESS.

## PROGRESS.md entry
Update the stage 30 row to: `| 30 Testing: unit, property, UI, screenshot CI | done | <short SHA> | green <run URL or id> | Test pyramid consolidated; matrix green |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- CI cost/time ballooning: path filters + sharding + curated matrix.
- Coverage theatre: map ties tests to user risks, not percentages.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
