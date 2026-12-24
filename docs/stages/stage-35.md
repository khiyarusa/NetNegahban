# Stage 35 — Release 1.0.0 verification pack

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Ship Release 1.0.0 verifiably: tag v1.0.0 on the green-CI commit, release assets
(APK/AAB/SHA256SUMS) published, install/upgrade verified from the actual release assets, changelog
fa/en, and PROGRESS evidence pack complete.

## User value
The moment Amin's idea becomes a real product users can install — with proof, not claims: checksums,
green CI, verified install of the exact published files.

## Scope
- Pre-tag checklist: stages 00-34 done in PROGRESS with evidence, budgets green, P0/P1 zero, version
  1.0.0 set, changelog final.
- Tag + release via stage 31 pipeline; assets verified post-publish (download, checksum, install on
  emulator, launch, home, ffi_version, one fixture speed test if feasible).
- Release notes fa/en: features, install guidance (which APK), privacy summary, known limitations,
  owner signing status labelled honestly.
- Post-release smoke: fresh install + upgrade from beta, data intact, guardian/widgets functional.

## Non-scope (explicitly not this stage)
- No post-tag code changes without new version; hotfix = 1.0.1 through same pipeline.
- Store submission remains owner step with stage 34 assets.

## Prerequisites
Stage 34 go decision. Signing status decided (owner key or labelled unsigned).

## Skills and tools to read/use
- `skills/release-packaging/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/screenshot-qa/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: gh release, apksigner verify, checksum tools, emulator install smoke.

## Implementation tasks (in order, small steps)
1. Run pre-tag checklist; bump version; final full CI on release commit.
2. Tag v1.0.0, trigger release pipeline, monitor to completion, fix pipeline failures without moving
   tag silently (retag procedure documented if needed before publish).
3. Download published assets, verify SHA256SUMS, install + smoke test exact files.
4. Publish notes; update PROGRESS stage 35 with tag, SHA, run, asset sizes, verification results;
   README download links updated.

## Files/modules likely touched
- CHANGELOG.md 1.0.0, README download section, PROGRESS.md
- release assets via pipeline (no binaries in repo)

## UX details
- Release page Persian-first, install guidance foolproof for non-technical users, limitations
  honest.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Pipeline failure after tag: fix forward with documented retag-before-publish or 1.0.1; never
  replace published assets silently.
- Checksum mismatch: halt announcement, investigate, republish correctly.

## Tests to add
- Asset verification + install/upgrade smoke on published files; full CI green on tagged commit.

## CI gates
- Release job produces APK + AAB + SHA256SUMS from the tagged commit only; checksums verified in-job
  after generation.
- Bundle/APK size gate green (base APK <15MB) and versionName/versionCode monotonic vs previous
  release.
- Tag == green commit; checksums verify; smoke green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
Release URL, tag SHA, CI run, asset sizes/checksums, smoke results in PROGRESS.

## PROGRESS.md entry
Update the stage 35 row to: `| 35 Release 1.0.0 verification pack | done | <short SHA> | green <run URL or id> | Release 1.0.0 published + verified |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Unsigned APK install warnings for users: guidance explains, signing runbook ready for owner.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
