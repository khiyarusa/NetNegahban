# Skill: rust-core

Own the Rust core: workspace/crate boundaries, UniFFI FFI, error model, hot-path performance (zero-
alloc probe loops, preallocated buffers, tokio bounded concurrency), and deterministic testability.
Kotlin is UI/platform only; all measurement/statistics/diagnosis/plan math lives here.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Any change under core/ or to the FFI surface.
- New measurement, statistics, diagnosis, plan, export, or aggregation logic.
- Performance regression, panic, or error-mapping issue crossing FFI.
- Dependency addition to Rust workspace (size/audit review).

## Inputs to read first
- AGENTS.md, docs/01-architecture.md, docs/11-rust-max-speed-and-tools.md.
- Current crate docs (lib.rs ownership boundaries) and error-code snapshot.
- Stage doc for the work; skills/performance-budgets and skills/privacy-offline.

## Workflow
1. Place logic in the owning crate (nn-core types/errors, nn-stats, nn-measure, nn-diagnosis, nn-
   plan, nn-ffi only for boundary). If placement is unclear, extend crate docs first.
2. Design pure functions with injected clock/RNG/transport traits; no SystemTime, no Android types,
   no I/O in pure logic.
3. Use newtypes for units (Bytes, BitsPerSecond, Millis, Percent); checked constructors; reject
   NaN/inf/negative at boundaries.
4. Hot paths: preallocate buffers/ring buffers, no allocation in probe loops, bounded tokio
   concurrency, batch FFI callbacks (<=30/s to UI), never per-sample JNI crossings.
5. Errors: add CoreError variant/code only append-only; map to i18n key; catch_unwind at every FFI
   entry; panic becomes Internal with correlation id.
6. Tests first where feasible: unit + proptest vs naive reference, boundary values, malformed inputs
   never panic.
7. Bench hot paths with criterion; compare baseline; >10% regression blocks.
8. Run fmt/clippy -D warnings/test/audit in CI; check .so size per ABI impact.

## Checklist (before claiming done)
- [ ] Crate boundary respected; no measurement logic leaked into Kotlin.
- [ ] FFI version bumped if surface changed; generated bindings regenerated, not hand-edited.
- [ ] Error codes append-only; snapshot test updated deliberately.
- [ ] No allocation in probe loop; buffers preallocated; concurrency bounded.
- [ ] Property tests cover parsers/validators/statistics touched.
- [ ] cargo audit clean; new deps size/licence justified in PROGRESS.
- [ ] Bench baseline compared; regression explained or fixed.

## Pitfalls (known traps in this domain)
- panic=abort + catch_unwind interaction assumed instead of tested on target.
- Unit mix-ups MB vs Mb, ms vs s — newtypes exist; bypassing them with raw f64 reintroduces the bug
  class.
- Allocating Vec/String per sample in probe loops: invisible in tests, fatal on weak phones.
- Returning raw Rust error strings to UI instead of code+i18n key (breaks fa/en/ru and leaks
  internals).
- Adding a heavy crate for a small need: check APK/.so size and audit surface first.
- Blocking tokio runtime with CPU work or unbounded task spawning per connection.

## Verification
- CI rust job green: fmt, clippy, test, audit, bench artifact.
- FFI smoke test loads .so and calls ffi_version; panic-boundary test passes.
- PROGRESS cites bench/size deltas when hot path or deps changed.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned

2026-12-24 (stage 01): Derived `uniffi::Error`/`Enum` in pure crates requires UniFFI
scaffolding metadata in that crate (`UniFfiTag`), so keep `nn-core`/`nn-stats` free of UniFFI
and mirror the error enum once in `nn-ffi` with an exhaustive `From` mapping test for code
parity. Also `panic = "unwind"` (docs/01 §6.4) overrides the contradictory `panic = "abort"`
line in stage-01 brief; verified panic→`Internal{code:"panic.ffi"}` at the FFI wrapper.` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 06): Keep tokio+rustls out of nn-core/nn-domain (only nn-measure uses it), share one lazily created runtime, and reuse 64KiB buffers. UniFFI callback interfaces are regular Kotlin interfaces (`object : ProgressSink`), not fun interfaces. Keep uniffi CLI behind a cargo feature so Android cdylibs do not compile bindgen.

2026-12-24 (stage 07): Upload payload is generated once per connection into a preallocated 64KiB buffer; upload failures are isolated so download result survives with upload_failed flag; avoid tautological assertions and document loopback limitations honestly.

2026-12-24 (stage 08): Probe methods are labelled honestly (UDP echo vs TCP connect, never claim ICMP on Android); validators reject schemes/paths/multi-targets; rate/timeout caps enforced in Rust.

2026-12-24 (stage 09): DNS parser is borrowing/bounded with no panic paths; catalogue/purpose labels are data returned to Kotlin, all localization stays in resources.

2026-12-24 (stage 11): Pure Jalali + plan math lives in nn-plan with proptest JDN round-trips; FFI additive minor bumped and version snapshot updated in same commit.

2026-12-24 (stage 23): Export/import models, CSV escaping (RFC4180 + formula-injection guard), merge/dedupe and schema/version validation stay in nn-core with proptest round-trips/malformed corpus; FFI only converts records and maps typed CoreError codes (1011-1014) so Kotlin never parses raw exceptions.

2026-12-24 (stage 28): criterion gate already enforces hard stats budgets + 10% regression; startup deferral keeps Rust/service/widget work off the main thread until after first frame. Keep baseline-prof.txt updated when cold-start classes change.

2026-12-24 (stage 29): Boundary hardening belongs in property tests next to each parser/validator (arbitrary DNS packets, arbitrary ping hosts/limits, malicious import shapes, extreme plan math); never panic, always typed CoreError. `proptest::prelude::*` is needed for `any()` + `proptest!` inside tests.

2026-12-24 (stage 30): Stress/soak coverage stays fast and deterministic in host tests (guardian policy 30-day fast-forward, history store bounds, export/import loops); no sleeps or real network in CI.

2026-12-24 (stage 38): Final criterion median-of-3: median_10k 94,880 ns, summarize_1k 15,113 ns vs baseline 94,929/15,187 ns; CI bench step now retries the same 3 runs once on host noise only, then fails if still over gate — never raise baseline silently.
