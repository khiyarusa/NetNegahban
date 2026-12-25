# Skill: ci-github-actions

GitHub Actions as the only heavy builder: gated jobs
(docs/rust/android/screenshots/size/perf/security/privacy), caching, matrix, release pipeline, red-
CI fix-first discipline on the weak 2GB build server.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Workflow changes, new gates, flaky/red CI, release pipeline work.
- Any stage completion claim (CI evidence required).

## Inputs to read first
- AGENTS.md rules 7/8/10, docs/07-testing-qa.md, docs/08-release.md, scripts/ci/*.

## Workflow
1. Jobs least-privilege permissions, timeouts, pinned actions/toolchains (JDK/Rust), concurrency
   cancel for PRs never main.
2. Path filters for speed, full run on main before stage counts done; caches keyed on lockfiles,
   never across trust boundaries.
3. Gates real or labelled reporting-only with enforcing stage named; stub always-pass jobs
   forbidden.
4. Red CI: read real log (gh run view --log-failed), fix first before new stage, never weaken
   tests/thresholds silently, fix is its own commit, PROGRESS cites green SHA.
5. Artifacts: screenshots, benches, size reports, mapping files; failure output names gate + fix
   hint.
6. Release job only place with write permission; tag must equal green commit; checksums verified in-
   job.

## Checklist (before claiming done)
- [ ] Workflow actionlint clean; every job timeout + permissions set.
- [ ] Secrets only in release job; fork PRs safe without secrets.
- [ ] CI wall time within budget; caching effective and correct.
- [ ] Flaky quarantine expiry-dated with issue; assertions never auto-retried to green.
- [ ] PROGRESS cites run id/URL + SHA for stage completion.

## Pitfalls (known traps in this domain)
- Heavy local builds on 2GB server instead of CI (OOM, false results).
- Cache poisoning/stale cache false green; key on lockfile hashes.
- Path filters hiding breakage on main; full main run required.
- Deleting/quarantining failing test to get green without expiry/issue.

## Verification
- gh run list/view shows green on exact stage commit.
- Artifacts present (screenshots/bench/size) for UI/perf stages.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

## Lessons learned

2026-12-24: Stage 00 split CI into real gated jobs (docs, secrets, workflows, size-budget) with
least-privilege permissions, per-job timeouts and self-tests for the gate scripts; kept the
existing docs rules and moved them into `scripts/ci/check-docs.sh` (no gate removed). Lesson:
verify YAML job parsing over the actual `jobs:` block, not the whole file, because `on.push:`
also matches a naive 2-space key pattern.

2026-12-24 (stage 24): docs job now runs check-privacy.sh on every push; size-budget self-test plants banned SDK and endpoint fixtures to prove the privacy gate fails closed. Gate script accepts a root argument like check-docs/check-secrets so temp fixtures work.

2026-12-24 (stage 28): Added APK composition artifact job step with per-ABI/DEX/font/baseline gates; remember android lint treats values-fa as a separate locale from default values, so Persian strings live in both files and check-i18n now verifies values-fa key parity.

2026-12-24 (stage 29): Dedicated least-privilege `security` job runs self-tested security gates and OSV querybatch for pinned Gradle deps; release APK secret scan added to size-budget job after APK composition gate.

2026-12-24 (stage 30): Emulator matrix reuses x86_64 debug + androidTest APKs built once in the android job via `assembleDebugAndroidTest`; matrix runs API 24/30/34 plus a 1536 MB weak-profile row with instrumentation arg `weakProfile`; quarantine JSON gate keeps flaky policy expiry-dated and empty.

2026-12-24 (stage 31): Release workflow is the only write-permission workflow on tag push only; tag verification uses actions/workflows/ci.yml runs API filtered by head_sha+status=success; private R8 mapping uploaded as separate artifact never public release asset; actionlint validated release.yml locally and in workflows job.

2026-12-24 (stage 32): Stress suites run inside existing android/rust jobs (no extra runner cost); beta feedback triage documented offline; pre-release channel uses the stage 31 tag pipeline.

2026-12-24 (stage 36): v2 backlog freeze after 1.0.0 includes maintenance hotfix criteria/CI budget review cadence; traceability from stage-34 P2/known-limitations to backlog or owner items is recorded in PROGRESS.

2026-12-24 (stage 38): Encoded docs/06 noise protocol in CI bench step (one automatic rerun of median-of-3 then fail); added verify-release workflow_dispatch for published-asset checksum + shared-key upgrade smoke; verified tag/commit/release/checksums end to end.

2026-12-24 (stage 39): Final verification pack green: full CI matrix, tag v1.0.0 Release smoke, Verify Release upgrade smoke run 51709923943, published checksums re-verified after download; handover records owner-only items and honest device gaps.
