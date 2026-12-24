# Third-party notices — NetNegahban

The project source itself has no license chosen by the owner yet (see `PROGRESS.md`
owner items); it is not licensed for redistribution until the owner records a decision.
This file lists the licenses of bundled third-party dependencies, audited in stage 29
and enforced by `cargo deny check bans licenses sources` (Rust) and the Gradle
dependency graph (Android). No runtime font files are bundled (system fonts only).

## Rust crates (core/)

Verified by `cargo deny` against `deny.toml`; every crate in `Cargo.lock` resolves to a
permissive license (MIT, Apache-2.0, MIT/Apache-2.0 dual, BSD-2/3-Clause, Zlib, ISC,
Unicode-3.0, MPL-2.0 where allowed by policy). Direct runtime crates include:

- `uniffi` — MPL-2.0 (Mozilla Public License 2.0)
- `tokio` — MIT
- `tokio-rustls` / `rustls` / `webpki-roots` — MIT / Apache-2.0 / ISC / MPL-2.0
- `serde` / `serde_json` — MIT or Apache-2.0
- `thiserror` — MIT or Apache-2.0
- `proptest` (tests only), `tempfile` (tests only), `socket2` (tests only) — MIT / Apache-2.0

## Android libraries (android/)

All declared runtime and test libraries are Apache-2.0 or compatible permissive
licenses, except JNA which is dual LGPL-2.1/Apache-2.0 (used under Apache-2.0):

- AndroidX (Core, Activity, Lifecycle, Navigation, Compose BOM — UI, Foundation,
  Material3, Material icons core, DataStore, WorkManager, ProfileInstaller) — Apache-2.0
- Kotlin standard library and coroutines — Apache-2.0
- JNA (`net.java.dev.jna:jna`) — LGPL-2.1 or Apache-2.0 (Apache-2.0 elected)

Banned tracking/analytics/ads SDKs are rejected by `scripts/ci/check-privacy.sh`.
Vulnerability status of pinned direct dependencies is checked by
`scripts/ci/check-gradle-vulns.py` (OSV) and `cargo audit`/`cargo deny` in CI.
