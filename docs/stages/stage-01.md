# Stage 01 — Rust core workspace, FFI boundary, error model

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Create the Rust core workspace that will own every hot path (measurement, statistics, diagnosis,
plan math) with a narrow, versioned, panic-safe UniFFI boundary to Kotlin, and a typed error model
whose every variant maps to a plain-Persian user message.

## User value
Speed and honesty are decided here: if measurement logic lives in fast, deterministic, heavily
tested Rust from the start, later stages add features without rewriting foundations, and weak phones
stay smooth.

## Scope
- Cargo workspace under core/: crates nn-core (types/errors), nn-stats (statistics), nn-measure
  (probes/throughput, skeleton traits), nn-diagnosis (rules skeleton), nn-plan (plan math skeleton),
  nn-ffi (UniFFI surface). Keep crate count small; split only where compile-time or ownership
  boundaries pay.
- Release profile per docs/11: opt-level=3, lto='fat', codegen-units=1, panic='abort' in core crates
  with catch_unwind at the FFI edge, strip symbols; dev profile fast for CI tests.
- Error model: single CoreError enum (Network, Timeout, Permission, Unsupported, InvalidInput,
  Internal) with stable numeric codes, retryable flag, and i18n key; Kotlin maps code+key to
  localized text, never shows raw Rust strings to users.
- FFI contract: versioned (ffi_version() function), batched calls only (no per-sample crossings),
  callback batches capped at UI frame rate, all inputs validated at the boundary (lengths, ranges,
  UTF-8).
- Determinism: core takes clock/RNG as injected traits so tests are reproducible; no direct
  SystemTime/Instant reads inside pure logic.

## Non-scope (explicitly not this stage)
- No real network probes yet (stages 06-09); traits and fakes only.
- No Android UI beyond a smoke call proving the .so loads (stage 02 owns the shell).
- No persistence; Room/SQLite is Kotlin-side (stage 13/23).

## Prerequisites
Stage 00 CI green. Rust toolchain pinned in CI (rust-toolchain.toml) so local and CI agree.

## Skills and tools to read/use
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: cargo, clippy, rustfmt, cargo-audit, UniFFI (uniffi-bindgen), criterion (bench harness wired, first bench on stats).

## Implementation tasks (in order, small steps)
1. Create workspace + crates with lib.rs docs stating each crate's ownership boundary and what must
   never go in it (e.g. no Android/JNI types outside nn-ffi).
2. Define CoreError + ErrorCode with #[repr] stable codes, Display for logs (English, no user data),
   and a mapping table doc the Kotlin side will mirror; add a test that codes never change value
   (snapshot).
3. Define shared value types: Bytes, BitsPerSecond, Millis, Percent as newtypes with checked
   constructors so unit mix-ups (MB vs Mb, ms vs s) fail to compile.
4. Wire UniFFI: UDL or proc-macro interface, generate Kotlin bindings in CI, commit generated
   bindings only if the build requires it (prefer generating in Gradle/CI to avoid drift; document
   the choice).
5. Panic safety: every FFI entry wraps catch_unwind, converts panic to CoreError::Internal with a
   correlation id, and a test deliberately panics in a test-only function to prove the boundary
   holds.
6. Input validation helpers (bounded vec lengths, finite f64 checks, non-empty host strings) with
   property tests (proptest) for parsers/validators.
7. Criterion bench skeleton for nn-stats median/percentile over preallocated buffers; store baseline
   artifact in CI.
8. cargo audit + deny-list for tracking/analytics crates (privacy law) in CI.

## Files/modules likely touched
- core/Cargo.toml (workspace + profiles), core/rust-toolchain.toml
- core/crates/nn-core/src/{lib,error,types,clock}.rs
- core/crates/nn-stats/src/lib.rs, core/crates/nn-ffi/src/lib.rs (+ uniffi config)
- .github/workflows/ci.yml (rust job now real), PROGRESS.md

## UX details
- No screens. The UX contract set here: every error the user will ever see has a stable code and a
  plain-language key from day one, so no stage later invents a raw exception toast.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Panic in Rust must never crash the app process across FFI (catch_unwind + abort profile
  interaction tested, not assumed).
- NaN/infinity or negative values crossing FFI are rejected as InvalidInput, never propagated into
  statistics.
- Huge inputs (10^9 samples) rejected by bounds before allocation; no allocation in probe loops
  later depends on this discipline.
- FFI version mismatch (old Kotlin, new .so) returns a clear Unsupported error instead of undefined
  behaviour.

## Tests to add
- Unit: error code snapshot, newtype conversions (MB<->Mb exactness), validation bounds.
- Property: validators never panic on arbitrary bytes/strings; statistics on random vecs match a
  naive reference implementation.
- FFI smoke: generated Kotlin bindings compile and call ffi_version() in an instrumented/unit test
  in CI.
- Panic-boundary test proves Internal error, process alive.

## CI gates
- `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, `cargo test --workspace` green
  on GitHub Actions.
- Criterion bench for any hot path touched; >10% regression vs stored baseline fails the job (see
  skills/performance-budgets).
- `cargo audit` clean or every advisory documented with expiry date in PROGRESS.md.
- Bench baseline artifact uploaded; audit clean; generated bindings diff-checked so hand-edits to
  generated code fail CI.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green with cargo test/clippy/audit + bench artifact; PROGRESS row cites SHA/run and the FFI
version number introduced.

## PROGRESS.md entry
Update the stage 01 row to: `| 01 Rust core workspace, FFI boundary, error model | done | <short SHA> | green <run URL or id> | Rust workspace + UniFFI v1 + error model; tests/audit/bench green |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- UniFFI version churn breaking codegen: pin exact version, upgrade deliberately in its own commit.
- Over-splitting crates slows builds on weak server: CI builds, local cargo check only; keep crate
  graph shallow.
- panic=abort + catch_unwind interaction: verify empirically in CI test; if abort defeats unwinding
  on target, adjust profile for nn-ffi and document why.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
