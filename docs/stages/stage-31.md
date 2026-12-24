# Stage 31 — Release pipeline: APK/AAB, checksums, signing notes

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
A reproducible release pipeline: tag-triggered GitHub Release with signed-or-clearly-unsigned APK +
AAB, SHA256SUMS, fa/en changelog, version discipline, and owner-only signing/store steps documented
so they never block an unsigned GitHub release.

## User value
Users in Iran often install via direct APK; a trustworthy release page with checksums and Persian
changelog is distribution and credibility in one.

## Scope
- Release workflow: on v* tag (tag must equal green-CI commit), build release APK (per-ABI splits +
  universal if size allows) and AAB, R8, baseline profile included, SHA256SUMS generated + verified,
  GitHub Release created with assets + changelog.
- Versioning: semver, versionCode scheme documented/monotonic, in-app version display, upgrade
  migration smoke (install previous, upgrade, data intact) in CI where feasible.
- Signing: unsigned/debug-signed clearly labelled if owner key absent; signing config reads secrets
  only in release job; owner runbook (keystore generation, backup, Play/Cafe Bazaar/Myket notes)
  documented, secrets never in repo.
- Changelog fa/en from PROGRESS/stage notes, user-facing language, known-limitations section honest.

## Non-scope (explicitly not this stage)
- No store submission (owner accounts); no auto-update mechanism in app.
- No release yet — pipeline proven with a dry-run/pre-release tag; 1.0.0 is stage 35.

## Prerequisites
Stage 30 green. Owner items listed: signing key, store accounts (optional, non-blocking).

## Skills and tools to read/use
- `skills/release-packaging/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: GitHub Actions release job, apksigner/aab tooling, SHA256SUMS, gh release.

## Implementation tasks (in order, small steps)
1. Release workflow with least-privilege write permission only there; tag/commit/CI-green
   verification step fails release if tag != green commit.
2. Build variants: release APK splits + AAB, size report, mapping file archived as artifact (not
   public asset unless decided).
3. Checksum generation + in-job verification + install smoke test of release APK on emulator
   (launch, home, ffi_version).
4. Changelog template fa/en + known limitations; release notes generation from template, human-
   edited.
5. Owner runbook docs/08 expansion: signing, stores (Play, Cafe Bazaar, Myket), data-safety
   declarations from stage 24 inventory.

## Files/modules likely touched
- .github/workflows/release.yml, docs/08-release.md expansion
- android signing config (secrets-gated), CHANGELOG.md

## UX details
- Release page readable by users: Persian first, what is new in plain words, which APK to download
  explained (most phones: arm64), checksum verification one-liner.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Tag on non-green commit: release refuses with clear message.
- Signing secret absent: unsigned release proceeds labelled, never fails silently or fakes signed.
- Upgrade over previous version with data: migration smoke protects users.

## Tests to add
- Dry-run pre-release tag produces assets + checksums verified + install smoke green.
- Version monotonic check test; changelog completeness check.

## CI gates
- Release job produces APK + AAB + SHA256SUMS from the tagged commit only; checksums verified in-job
  after generation.
- Bundle/APK size gate green (base APK <15MB) and versionName/versionCode monotonic vs previous
  release.
- Release dry-run green; checksums verify; size gate on release APK.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
Pre-release URL + asset list + checksum verification in PROGRESS; owner items listed.

## PROGRESS.md entry
Update the stage 31 row to: `| 31 Release pipeline: APK/AAB, checksums, signing notes | done | <short SHA> | green <run URL or id> | Release pipeline dry-run verified |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Signing key loss (owner): runbook stresses backup; unsigned path always available.
- Store policy (FGS, usage access declarations): prepared from privacy inventory, owner submits.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
