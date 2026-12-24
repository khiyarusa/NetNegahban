# Stage 39 — Ship verification and handover

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Close the build: verify the whole delivery against AGENTS.md golden rules and docs/10 promise,
complete PROGRESS evidence for stages 00-39, handover summary for Amin (what shipped, links, owner
items, known limitations, v2 menu), and archive state cleanly.

## User value
Amin receives a finished, verifiable product with an honest map of what is done, what is owner-only,
and what is next — no inflated claims, no loose ends hidden.

## Scope
- Delivery checklist: every stage row done/partial with SHA+CI evidence, Release 1.0.0
  assets/checksums verified, budgets/audits (37-38) verdicts, privacy inventory current, help/README
  current.
- Handover doc: product summary fa/en, architecture map, how to build/release, owner items (signing
  key, store accounts/submission, endpoint hosting if applicable), known limitations, v2 backlog top
  priorities, maintenance cadence.
- Repo cleanliness: no secrets, no dead branches/stubs, docs index accurate, skills updated with
  lessons learned.
- Final verification run: full CI matrix green on handover commit; release asset re-verification.

## Non-scope (explicitly not this stage)
- No new features/fixes except handover-blocking defects (then version bump procedure).
- No v2 start without Amin decision.

## Prerequisites
Stages 00-38 complete or explicitly partial with reasons.

## Skills and tools to read/use
- `skills/release-packaging/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/screenshot-qa/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: gh (CI/release verification), docs completeness checks, checksum verification.

## Implementation tasks (in order, small steps)
1. Audit PROGRESS completeness; fill evidence gaps honestly (partial stays partial with reason).
2. Write handover doc; update README/docs index; skills lessons-learned sweep.
3. Final full CI + release asset verification; record run/SHA.
4. Present summary to Amin via PROGRESS + handover doc links; list owner decisions needed.

## Files/modules likely touched
- docs/handover.md, PROGRESS.md final, README.md, skills/*/SKILL.md lessons

## UX details
- Handover Persian summary first for Amin, detail below; links to release, QA/audit reports,
  backlog.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Incomplete item discovered: labelled partial with follow-up, never papered over.

## Tests to add
- Docs completeness + full matrix green; release checksums re-verify.

## CI gates
- Release job produces APK + AAB + SHA256SUMS from the tagged commit only; checksums verified in-job
  after generation.
- Bundle/APK size gate green (base APK <15MB) and versionName/versionCode monotonic vs previous
  release.
- Handover checklist complete; CI green on final commit.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
Handover doc + final CI run + release verification in PROGRESS stage 39 row.

## PROGRESS.md entry
Update the stage 39 row to: `| 39 Ship verification and handover | done | <short SHA> | green <run URL or id> | Ship verified + handover complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Claiming beyond evidence: every handover claim links to CI/release/audit evidence.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
