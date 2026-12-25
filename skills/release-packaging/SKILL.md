# Skill: release-packaging

Release engineering: semver/versionCode, APK splits + AAB, R8/baseline profile, SHA256SUMS, fa/en
changelog, signing owner runbook, store assets/declarations, verified install of published files.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Release/pre-release tags, version bumps, signing/store preparation.
- Changelog, README download, or asset changes.

## Inputs to read first
- docs/08-release.md, stage 31/34/35 docs, skills/ci-github-actions, skills/privacy-offline (data-
  safety).

## Workflow
1. Pre-tag checklist: stages evidence complete, P0/P1 zero, budgets/audits green, version monotonic,
   changelog fa/en final with known limitations.
2. Tag vX.Y.Z on green-CI commit only; pipeline builds splits+AAB, checksums generated+verified,
   release created with install guidance (which APK: arm64 most phones).
3. Signing secrets only in release job; absent key = clearly labelled unsigned release, never fake-
   signed; owner runbook for keystore backup + Play/Cafe Bazaar/Myket.
4. Post-publish verification: download assets, verify SHA256SUMS, install exact files on emulator,
   smoke (launch/home/ffi), upgrade-with-data test.
5. Never replace published assets silently; hotfix = new patch version through same pipeline.

## Checklist (before claiming done)
- [ ] Tag == green commit; checksums verify post-download.
- [ ] Asset sizes within budget; mapping archived; baseline profile included.
- [ ] Changelog claims match capability; limitations honest; signing status labelled.
- [ ] Store assets/descriptions/data-safety from privacy inventory, fa primary.
- [ ] PROGRESS cites release URL, SHA, run, asset sizes, smoke results.

## Pitfalls (known traps in this domain)
- Moving tag/replacing assets after publish without version bump.
- versionCode non-monotonic blocking upgrades.
- R8 breaking UniFFI/reflection untested in release build; smoke release APK, not debug.
- Store declarations inconsistent with actual permissions/data (rejection + trust).

## Verification
- Published-asset install/upgrade smoke green; apksigner verify output recorded.
- Release page fa/en readable; checksum one-liner works.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 31): Release workflow verifies tag semver/versionCode formula, changelog fa+en+known limitations, main ancestry and an existing green CI run on the exact commit via API; builds per-ABI/universal APKs + AAB, converts unsigned pace to debug-signed `-PnnDebugSignRelease=true` when owner secrets absent (labelled debug-signed), generates checksums+SBOM, enforces size/secret gates and smoke-installs exact x86_64 asset on API34 emulator.

2026-12-24 (stage 34): Store listings fa/en/ru + data_safety.md derive from docs/05 inventory and manifest snapshot; banned-hype regex in check-store-assets prevents exaggerated claims; store accounts/submission and hosted privacy URL remain owner-only items.

2026-12-24 (stage 39): Ship verification confirmed published v1.0.0 assets/checksums/SBOM/smoke and documented that ephemeral CI debug signing keys block cross-release upgrades between debug-signed assets; shared-test-key upgrade smoke verifies data migration while owner signing secrets remain the production upgrade path.
