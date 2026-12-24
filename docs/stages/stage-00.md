# Stage 00 — Repo, CI, docs skeleton, quality gates

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Turn the documentation skeleton into a buildable, gated repository: GitHub Actions CI that can
build/test everything later stages add, branch/commit discipline, and quality gates wired from day
one so no later stage can silently regress size, speed, honesty, or accessibility.

## User value
The user never sees this stage directly, but it is what makes every later promise verifiable: a
green check means the app really built, tested, and fit its budgets on a clean machine, not just on
the agent's server.

## Scope
- CI workflow(s) under .github/workflows/: docs-completeness job (already present, keep and
  strengthen), Rust job (fmt/clippy/test/audit, cached), Android job (Gradle lint + unit tests,
  cached), screenshot-test job stub that later UI stages fill, size-budget job.
- Job hygiene: per-job timeouts, concurrency cancel-in-progress for PRs (never for main), least-
  privilege permissions (contents: read; write only in release job), pinned action versions.
- Repository hygiene: .gitignore complete (target/, .gradle/, build/, *.apk, *.aab,
  local.properties, keystores, .env), README with build-from-clean instructions, LICENSE placeholder
  decision recorded in PROGRESS.md if owner has not chosen.
- Quality-gate scripts checked in (scripts/ci/): docs completeness (stages 00-39 + skills present,
  no stub files under a line threshold), secret scan (no keystore/token patterns), size budget
  reader used by later stages.
- PROGRESS.md discipline: table format frozen, one row per stage, evidence column mandatory; commit
  message convention documented (stage-NN: summary).

## Non-scope (explicitly not this stage)
- No app code, no Rust workspace, no Compose shell (stages 01-02).
- No release signing or store setup (stage 31; signing secrets are owner-only).
- No branch protection changes that require owner admin rights — document them as owner items
  instead of blocking.

## Prerequisites
None. This is the first stage; the repo currently contains only docs, skills, prompts, AGENTS.md,
PROGRESS.md and a docs-only CI job.

## Skills and tools to read/use
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: GitHub Actions, gh CLI (run list/view/log), actionlint if available in CI, shellcheck for scripts/ci/*.sh.

## Implementation tasks (in order, small steps)
1. Inventory what exists (docs, skills, current ci.yml) and keep the docs job passing throughout;
   never delete a gate to make room.
2. Write scripts/ci/check-docs.sh: assert AGENTS.md, PROGRESS.md, prompts/master-prompt.md,
   docs/00-11, stages 00-39, all 18 skills/*/SKILL.md exist and each stage/skill file exceeds a
   minimum line count so stubs cannot return.
3. Write scripts/ci/check-secrets.sh: fail on committed *.jks/*.keystore, private-key headers, or
   token-shaped strings outside docs examples.
4. Split CI into jobs (docs, rust, android, screenshots, size) with path filters so docs-only pushes
   stay fast, but a push to main always runs the full set before a stage counts as done.
5. Add caching (cargo registry/target, Gradle) keyed on lockfiles; verify a second run is materially
   faster and still correct (cache poisoning: never cache across trust boundaries).
6. Add a size-budget job that reads budgets from docs/06-performance-budgets.md values mirrored in
   scripts/ci/budgets.env, currently reporting-only until stage 02 produces an APK, then enforcing.
7. Document commit convention and PROGRESS evidence format in README/AGENTS-adjacent docs (do not
   weaken AGENTS.md).
8. Push, watch CI with gh, fix red first; record run id in PROGRESS.md.

## Files/modules likely touched
- .github/workflows/ci.yml (split jobs, caches, timeouts, permissions)
- scripts/ci/check-docs.sh, scripts/ci/check-secrets.sh, scripts/ci/budgets.env
- .gitignore, README.md (build instructions), PROGRESS.md (stage 00 row)

## UX details
- No user-facing UI. Developer UX matters: CI failure output must name the failing gate and the
  file/rule, in plain English, with the fix hint inline — a red X with no explanation wastes a
  supervision cycle.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Docs-only push must not trigger 20-minute Android builds (path filters), yet stage completion
  still requires full CI on main.
- Fork PRs: no secrets available; jobs must not fail spuriously or, worse, pass by skipping.
- Cache corruption: a poisoned/stale cache must never produce a false green; key caches on lockfile
  hashes.
- Runner image drift: pin JDK/Rust toolchain versions in workflow, not 'latest'.

## Tests to add
- check-docs.sh fails when a stage file is temporarily truncated to a stub (test by fixture
  directory, not by breaking main).
- check-secrets.sh catches a planted fake keystore/private-key fixture and passes on the clean tree.
- Workflow passes actionlint; every job has timeout-minutes and explicit permissions.

## CI gates
- Docs-completeness job passes (stage files 00-39 present, PROGRESS.md and AGENTS.md present).
- Workflow YAML lints clean (actionlint or equivalent) and every job has a timeout and least-
  privilege permissions.
- Docs job enforces minimum-content thresholds for stage/skill files, not just existence.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI run URL/id with all jobs green on the stage-00 commit; PROGRESS.md row cites SHA + run; README
build instructions verified by the CI job itself following them on a clean runner.

## PROGRESS.md entry
Update the stage 00 row to: `| 00 Repo, CI, docs skeleton, quality gates | done | <short SHA> | green <run URL or id> | CI split into gated jobs + docs/secret checks; run <id> green |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Over-engineering CI before code exists: keep jobs minimal but real; stubs that always pass are
  forbidden — a job either checks something true today or is clearly reporting-only with the stage
  that makes it enforcing named in a comment.
- Path filters hiding breakage: mitigate with full run on main pushes.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
