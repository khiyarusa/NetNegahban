# Stage 36 — Post-release v2 backlog freeze

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Freeze a prioritized, honest v2 backlog from beta/user feedback, known limitations, and deferred
ideas (traceroute, deeper band guidance, etc.), each with user value, effort, risk, and acceptance
sketch — without starting v2 work.

## User value
A disciplined backlog protects 1.0 stability and gives Amin a clear menu for the next huge update
decision, instead of scattered wishes.

## Scope
- Collect inputs: beta feedback, P2 defects, known limitations, help/FAQ gaps, performance headroom
  ideas, deferred features from stage non-scopes.
- Backlog doc: each item problem, user value, scope sketch, dependencies, risks, rough size,
  priority rationale; explicitly rejected ideas listed with reasons (VPN, booster magic, tracking)
  to prevent re-pitching.
- Maintenance policy: hotfix criteria, dependency update cadence, resolver/preset catalogue refresh
  schedule, CI budget review.

## Non-scope (explicitly not this stage)
- No v2 implementation, no branch creation for features.
- No roadmap promises to users beyond backlog existence.

## Prerequisites
Stage 35 released; feedback window noted honestly (even if small).

## Skills and tools to read/use
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Docs only; feedback template outputs from stage 32.

## Implementation tasks (in order, small steps)
1. Triage all inputs into backlog items with evidence links; deduplicate; size honestly.
2. Write docs/v2-backlog.md + maintenance policy; rejected-ideas section with reasons.
3. Update PROGRESS stage 36 with backlog count + top priorities for Amin decision.

## Files/modules likely touched
- docs/v2-backlog.md, docs/maintenance.md, PROGRESS.md

## UX details
- No user UI; backlog readable by Amin in Persian summary at top, detail below.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Feedback absent/small: backlog says so, priorities from limitations/audits, no invented user
  demand.

## Tests to add
- Docs completeness check; every P2/limitation from stage 34 appears in backlog or fixed.

## CI gates
- Docs-completeness job passes (stage files 00-39 present, PROGRESS.md and AGENTS.md present).
- Workflow YAML lints clean (actionlint or equivalent) and every job has a timeout and least-
  privilege permissions.
- Backlog traceability check green (manual checklist in PROGRESS).
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
Backlog doc + top-5 priorities in PROGRESS for Amin.

## PROGRESS.md entry
Update the stage 36 row to: `| 36 Post-release v2 backlog freeze | done | <short SHA> | green <run URL or id> | v2 backlog frozen + maintenance policy |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Backlog becoming a wish dump: value/effort/risk required per item.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
