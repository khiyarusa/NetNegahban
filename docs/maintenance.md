# Maintenance policy — NetNegahban 1.0.x

## Hotfix criteria

- **P0** (privacy/security/data-loss/crash-on-launch): fix immediately on `main`, bump PATCH
  (`1.0.1` etc), same release pipeline, disclose honestly in `CHANGELOG.md`.
- **P1** (wrong measurement, broken core flow): fix in a PATCH; add a failing test first when
  feasible; never weaken a gate to release.
- **P2/P3**: batch into the next minor/major or leave in `docs/v2-backlog.md`; no surprise scope.

A published release is never silently replaced: fix forward with a higher versionCode or withdraw
the release page with a public reason and keep the checksum record. Pre-release tags that have not
published assets may be deleted/re-created only before publish and that event must be recorded.

## Dependency and data maintenance cadence

- **Monthly**: review Dependabot/update report for Rust (Cargo.lock) and Gradle; run `cargo audit`,
  `cargo deny`, OSV gate and full CI on a branch before merging version bumps.
- **Quarterly**: re-check bundled test endpoint `https://speed.cloudflare.com` availability/terms
  and DNS resolver catalogue (`Shecan`/`403`/public resolvers) for reachability and honest labels;
  refresh operator plan templates (validity dates in plan presets) without silently changing user
  saved plans; re-check Android targetSdk requirements for Play/owner stores.
- **On Android platform change**: re-verify foreground-service dataSync limits, notification
  permission behavior, NetworkStats permission flow and widget/tile APIs on a new API level before
  raising targetSdk.
- **Baseline profile**: regenerate/verify `baseline.prof` presence in release APK whenever the
  cold-start navigation or startup classes change; stage 31/38 gates keep the check.
- **CI budget**: target wall time <= 20 min on main; emulator matrix and screenshots are the main
  cost. Review timings each stage; if exceeded, cache/shard first, never drop gates silently.
- **Owner secret rotation**: if a signing key or token leaks, rotate/secrets-update immediately,
  publish a new PATCH, and document the incident honestly (no secret values in docs/issues).

## Verification cadence for patches

Every PATCH must pass: docs/security/privacy/i18n/help/store gates, Rust fmt/clippy/test/audit/
deny/bench, Android lint/unit/screenshot/assemble + size/secret/APK composition gates, emulator
smoke matrix, and the release workflow checksums + published-asset smoke. Update `PROGRESS.md` with
the new SHA/run and release URL; update skills lessons if a new trap was found.
