# 11 — Rust Maximum Speed, Languages & Tools — NetNegahban

> Status: **mandatory**. Amin's instruction: fastest languages where it matters, best result, skills
> and tools used in stages, lively spacious Persian UI, weak phones, offline/private.
> This doc says exactly where Rust/Kotlin/each tool is used, how speed is achieved *and proven*,
> and what is forbidden. Companions: `01` architecture, `06` budgets, `07` testing, `14` playbook.

---

## 1. Language strategy (fastest where it matters, honest everywhere)

| Layer | Language | Why |
|---|---|---|
| Measurement engines, statistics, diagnosis, plan math, aggregation, export shaping, DNS wire format | **Rust** | Native speed, no GC pauses, memory safety, deterministic, host-testable, small `.so` |
| Android UI, platform APIs, services/widgets/tile, Room/DataStore | **Kotlin + Compose** | Only sane Android UI path; platform APIs are Kotlin/Java; Compose is the modern toolkit |
| Build/CI glue | Gradle Kotlin DSL, GitHub Actions YAML, small shell/Python scripts | Standard, auditable; scripts never contain product logic |
| Docs/specs | Markdown (fa user text + en technical) | Reviewable, diffable |

Forbidden: measurement logic in Kotlin "temporarily"; JS/WebView UI; Flutter/React-Native rewrite
suggestions; C/C++ hand-written code (Rust covers it safely) except transitive deps; Python in the
shipped app. A second native language needs an ADR proving Rust cannot do it — it can.

Speed honesty: Rust does not magically make a slow algorithm fast or a bad server near. Speed comes
from architecture (§3–5), allocation discipline (§4), concurrency bounds (§5), and measurement
(§8). Claims without criterion/macrobenchmark numbers are adjectives, not engineering.

## 2. Toolchain (pinned, reproducible)

| Tool | Role | Pinning |
|---|---|---|
| rustc/cargo (stable) | Core build/test/bench | `core/rust-toolchain.toml` exact version + components (clippy, rustfmt) |
| cargo-ndk | Cross-compile per ABI into `jniLibs` | Exact version in CI; NDK version pinned alongside |
| Android NDK r28+ | Linker, 16 KB alignment defaults | Exact `ndkVersion` in Gradle + CI setup |
| UniFFI (runtime + bindgen) | Kotlin bindings generation | Same exact version both sides; CI asserts equality |
| Tokio | Async runtime in core | Version locked; features minimal (`rt-multi-thread`, `net`, `time`, `sync`, `macros` only as needed) |
| criterion | Rust benchmarks | Dev-dependency only, never shipped |
| proptest / cargo-fuzz | Property/fuzz tests | Dev/nightly only |
| cargo-audit / cargo-deny | Advisories, licenses, bans | CI gate |
| Gradle + AGP + Kotlin + Compose BOM | Android build | Wrapper + `libs.versions.toml`; configuration/build cache in CI |
| ktlint / detekt / Android lint | Kotlin quality | CI gate; rules in repo |
| Paparazzi/Roborazzi | Screenshot tests | One tool, decided stage 02/30 |
| Macrobenchmark / Baseline Profile | Startup/frame truth | `:macrobenchmark`, `:baselineprofile` modules |
| GitHub Actions + `gh` | Heavy builds/tests, CI verification | Actions pinned by SHA; server never heavy-builds |
| LeakCanary / StrictMode | QA builds only | Never in release |

Upgrade policy: toolchain bumps are their own stage/commit with full CI + size/perf comparison;
never bundled silently into a feature stage. Nightly may test next Rust/AGP to see breakage early
(non-blocking, reported).

## 3. Rust core design for speed

### 3.1 Crate graph (from `01` §3)
Pure crates (`nn-domain`, `nn-stats`) have zero I/O deps and compile for host instantly — most tests
run there in seconds. Engine crates depend on traits (`Clock`, `SocketFactory`, `Resolver`) so logic
tests never touch real sockets. `nn-ffi` is the only `cdylib`, the only crate with UniFFI/tokio
runtime ownership. Feature flags: `default = []`; optional engines behind features only if binary
size proves it necessary (measure first).

### 3.2 Data-oriented hot paths
- Throughput read loop: preallocated `Vec<u8>` buffer per connection (64–256 KB), `read()` into it,
  atomic byte counter add, discard. No parsing, no copying, no allocation after setup.
- Sampler: fixed tick (10 Hz measurement, coalesced 15 Hz max progress to Kotlin), ring buffer of
  (timestamp, cumulative bytes) with power-of-two capacity, index masking instead of modulo.
- Statistics: single pass where possible; percentiles via selection (`select_nth_unstable`) or sorted
  copy only when n small; avoid sorting 50 k records to get one median. f64 only at final presentation
  conversion; integer bps/micros/basis-points internally (`01` §4.1).
- Diagnosis/plans: pure functions over small structs; no HashMap in hot path (match on enums);
  evidence vec pre-sized (`Vec::with_capacity`).
- Aggregation: one pass bucketing into pre-sized vec; chart downsample min/max-preserving
  (LTTB or min-max bucket) capped ~120 points so Kotlin Canvas stays cheap.
- DNS: stack buffers for packets (≤ 512 B classic, EDNS size explicit), zero-alloc parse returning
  borrowed views internally, owned records only at FFI boundary.

### 3.3 Algorithm choices that matter more than micro-opts
- Ramp exclusion + steady median (science in `03`) beats clever averaging of garbage samples.
- Adaptive connections (4→8) beats fixed 32 connections cooking a weak phone and distorting results.
- Loaded-latency probe on separate socket/task beats deriving bufferbloat from throughput samples.
- Bounded everything: connections, resolvers, samples, records, payload caps (`01` §6–7).

## 4. Allocation & memory discipline

- **Zero allocation in probe/read/sample loops** after setup. Verified by code review + criterion
  alloc-sensitive benches + optional `dhat`/allocation counter in tests for pure crates.
- Reuse buffers via pools owned by the operation struct; drop = free; no global pools leaking across
  operations. `Bytes`/`BytesMut` (bytes crate) only if it measurably helps — justify dependency.
- Avoid `format!`/`to_string`/`clone` in hot paths; error paths may allocate (cold). `Cow` where
  ownership is genuinely conditional. `Arc` for shared config/token; `Rc` never across threads.
- String handling: ids are `&'static str` internally, owned `String` only at FFI/persistence edges.
- Collections pre-sized; `HashMap` with `FxHash`/`ahash` only if profiling shows SipHash cost
  (justify dep; DoS resistance irrelevant for local keys, state reasoning).
- Stack vs heap: small fixed arrays for samples windows; `Box` large futures (`Box::pin`) to keep
  task stack frames small; watch future size warnings.
- Memory budget: native steady ≤ 16 MB (`06` §2.3); peak during test dominated by connection buffers
  (8 × 256 KB = 2 MB) — if native heap grows beyond, find the leak, don't raise budget silently.

## 5. Concurrency & Tokio tuning

- One runtime, lazily created, worker threads = `clamp(available_parallelism, 2, 4)`. Weak phones:
  fewer threads = less contention/battery. Blocking work: none expected; if unavoidable,
  `spawn_blocking` with bounded pool and justification (never block async workers).
- `tokio::select!` with cancellation token + deadline on every await point in probes; `JoinSet` for
  connection tasks with structured abort on cancel/error; semaphore caps for DNS resolvers.
- Timers: `tokio::time` with monotonic clock; interval ticks `MissedTickBehavior::Skip` for samplers
  (never burst-catch-up). No busy-wait, no spin loops; backoff with jitter for retries (bounded).
- Channels: `watch` for latest progress (latest-wins), `mpsc` bounded for sample batches; unbounded
  channels forbidden. Progress coalescing in Rust before FFI callback (`01` §6.2).
- Locks: never held across `.await`; prefer atomics for counters/flags, `Mutex` only for registry
  maps with tiny critical sections. Deadlock = design bug; tests include cancel-vs-complete races.
- Socket options: `TCP_NODELAY` latency probes; throughput sockets default Nagle fine, buffer sizes
  tuned + documented; `SO_REUSEADDR` irrelevant client-side; connect timeouts explicit per phase.

## 6. FFI, ABI & binary size

### 6.1 UniFFI discipline
- Proc-macro mode; records/enums/errors as in `01` §6; async exports → Kotlin `suspend fun`;
  **explicit CancelToken** because UniFFI cancellation alone does not close Rust sockets promptly.
- Generate Kotlin bindings in build/CI from an **unstripped host library** (stripping removes UniFFI
  metadata symbols and breaks `uniffi-bindgen --library` — known pitfall). Ship stripped `.so`.
- JNA dependency cost counted in size budget; keep generated code in `core-ffi` module only.
- Callback interface (`ProgressSink`) batched ≤ 15 Hz, snapshot records, Kotlin side non-blocking.

### 6.2 ABI matrix
| ABI | Target triple | Priority |
|---|---|---|
| arm64-v8a | `aarch64-linux-android` | Primary; most phones; 16 KB alignment required |
| armeabi-v7a | `armv7-linux-androideabi` | Weak/old phones — first-class, not an afterthought |
| x86_64 | `x86_64-linux-android` | Emulator CI + rare devices; 16 KB alignment required |
| x86 | `i686-linux-android` | Only if size/CI cost justified by ADR |

minSdk decision (stage 00 ADR) sets NDK API level for cargo-ndk (`--platform`); lower minSdk = more
weak phones reached, fewer platform APIs — choose deliberately, test on min API emulator.

### 6.3 Release profile (starting point; tune with measurements, record changes)
```toml
[profile.release]
opt-level = 3          # speed; compare "s"/"z" per-crate only with bench+size data
lto = "fat"
codegen-units = 1
panic = "unwind"       # MANDATORY for UniFFI panic containment; abort across FFI = process death
strip = "symbols"      # shipped .so only; bindgen uses unstripped host lib
debug = false
overflow-checks = false # checked arithmetic explicit in code where it matters
```
Plus linker flags via `.cargo/config.toml` per Android target:
`-Wl,-z,max-page-size=16384` (64-bit ABIs), `-Wl,--gc-sections`, `-Wl,--icf=all`,
`-Wl,--exclude-libs,ALL` — each verified to not break UniFFI exports; CI checks exported symbols
allowlist + `llvm-readelf -l` LOAD alignment `0x4000` on arm64/x86_64.

Size levers in order of value: fewer/smaller dependencies (one TLS stack max; prefer rustls over
vendored OpenSSL if TLS in Rust at all — or terminate TLS in Kotlin? No: measurement honesty needs
Rust-side; decide ADR stage 06) → LTO/codegen-units → strip → opt-level s/z comparison → panic
message trimming (`panic` handler minimal) → feature-flagging unused engines. Target `.so` budgets
in `06` §2.4. `cargo-bloat`/`twiggy` analysis when budget threatened; report top contributors.

### 6.4 Kotlin/Compose speed (summary; budgets `06`)
Stable/immutable UiState, strong skipping, state read late (draw phase for gauges), `LazyColumn`
keys/contentType, precomputed row models, downsampled charts, no allocation in draw, R8 full mode,
Baseline + Startup Profiles, ProfileInstaller, deferred startup work, manual DI (default) to keep
cold path lean. Compose compiler metrics in CI; new unstable parameters in hot components fail review.

## 7. Skills & tools per stage (agent must read before coding)

Skills live in `skills/<name>/SKILL.md`. Reading the relevant skill is part of the stage, updating
it with lessons learned is part of done. Mapping (stage ranges indicative; brief wins):

| Stages | Skills to read | Primary tools |
|---|---|---|
| 00–01 | rust-core, ci-github-actions, privacy-offline | cargo, clippy, cargo-deny, Actions |
| 02–04 | compose-ui, animation-system, accessibility-rtl, error-states | Compose, screenshot tests, lint |
| 05, 14–15 | signal-analysis, wifi-analysis, error-states | Telephony/Wifi adapters, fakes |
| 06–09 | measurement-engines, dns-benchmark, rust-core, performance-budgets | tokio, criterion, fake servers |
| 10–13 | usage-stats, iran-plans-jalali, notifications-widgets | NetworkStatsManager, WorkManager |
| 16–20 | diagnosis-rules, measurement-engines, compose-ui | proptest, table tests |
| 21–22 | notifications-widgets, performance-budgets, privacy-offline | FGS, Glance, TileService |
| 23–24 | privacy-offline, error-states | SAF, fuzz import parser |
| 25–27 | accessibility-rtl, animation-system, screenshot-qa, compose-ui | TalkBack checks, screenshot matrix |
| 28, 38 | performance-budgets, ci-github-actions | Macrobenchmark, Baseline Profile, Perfetto |
| 29 | privacy-offline, rust-core | cargo-audit/deny, fuzz |
| 30, 37 | screenshot-qa, accessibility-rtl, ci-github-actions | Paparazzi/Roborazzi, journeys |
| 31, 34–35, 39 | release-packaging, ci-github-actions | apksigner, bundletool, SHA256 |
| 32–33, 36 | error-states, compose-ui | crash records, docs/help |

Tool rules: heavy builds/tests on GitHub Actions only; `gh` to verify CI on the exact commit;
never claim a tool result not actually seen; if a tool is unavailable, say so in `PROGRESS.md`
and use the documented fallback — never fake its output.

## 8. Proving speed (benchmarks & gates)

- Criterion benches: stats, diagnosis, plans, aggregation, DNS parse, export shaping (`06` §2.6);
  baseline stored, > 10 % regression fails CI (median, one re-run for noise).
- Macrobenchmark: startup TTID/TTFD, frame timing journeys, Baseline Profile Require mode.
- Size gates: APK/AAB/`.so`/DEX vs `06` §2.4 every PR; delta reported.
- On-device weak-tier run per release recorded with device/Android/SHA (`07` §10).
- Profiling when budget threatened: Perfetto (Android), `cargo flamegraph`/samply (host logic),
  allocation tracking; fix the top hotspot, re-measure, record before/after. No speculative
  micro-optimization without a profile showing the hotspot.

## 9. Forbidden "optimizations"

- `panic = "abort"`, `unsafe` without SAFETY proof, unchecked indexing in parsers, trust-all TLS.
- Disabling R8/minify to "fix" a keep-rule bug; raising budgets to pass CI; deleting tests to go green.
- Per-sample FFI calls, unbounded tasks/connections, busy-wait loops, wakelock holding.
- Fake speed: inflating results, hiding ramp, single-connection cherry-pick, caching old results as
  new measurements. Honesty (`03`) outranks every number in this doc.
- Premature SIMD/hand-rolled crypto/custom allocator without benchmark + ADR. Std first.

## 10. Rust acceptance checklist (per stage touching core)

- [ ] Pure logic in correct crate; traits injected; host tests + property tests added.
- [ ] No allocation in hot loops; buffers preallocated; concurrency bounded; cancel ≤ 300 ms tested.
- [ ] FFI surface unchanged or ADR + schema bump + contract tests (`01` §6).
- [ ] clippy/fmt/audit/deny green; no new dep without justification + size delta.
- [ ] Criterion bench added/updated; regression gate green; `.so` size within budget.
- [ ] 16 KB alignment + exported symbols verified in CI for 64-bit ABIs.

---

## Appendix A — Dependency shortlist (allowed starting set; additions need justification)

| Crate | Use | Notes |
|---|---|---|
| `tokio` | async runtime, net, time, sync | minimal features only |
| `uniffi` | FFI bindings | version == bindgen |
| `thiserror` (or hand-rolled) | error types in pure crates | FFI errors are `CoreError` regardless |
| `serde` (+ `serde_json`) | export/import shaping only | not in hot paths; strict limits on parse |
| `proptest`, `criterion` | dev only | never shipped |
| `cargo-fuzz` targets | nightly | parsers only |
| TLS: `rustls` + `webpki-roots` **or** platform-verifier | throughput HTTPS | one stack max; ADR stage 06; no vendored OpenSSL |
| `log` | logging facade | sink = Kotlin; release Warn+ codes only |

Banned by default: `reqwest`/heavy HTTP clients for throughput (hand-rolled minimal HTTP over
tokio sockets gives byte-exact counting + cap enforcement; if adopted, ADR must prove counting/
cancel/cap semantics), analytics/crash SDKs in any language, `openssl` vendored, GUI crates,
ORMs in Rust (Room owns storage).

## Appendix B — Kotlin dependency shortlist

Compose BOM (ui, material3, animation, foundation), Navigation-Compose, Lifecycle/ViewModel,
Room, DataStore, WorkManager, Glance (widgets), kotlinx-coroutines, kotlinx-collections-immutable,
JNA (UniFFI runtime), ProfileInstaller, LeakCanary (debug only), Paparazzi/Roborazzi (test),
Turbine (test). Banned: analytics/ads/crash/A-B/push SDKs, image-loading giants for local assets,
reflection DI frameworks unless ADR + startup budget proof. Every addition: size delta measured
in assemble job, license checked, transitive tree reviewed for banned categories (`05` §9).

## Appendix C — Optimization decision log template

```
### OPT-NNN title (date, stage)
Hotspot evidence: profile/bench link, numbers before
Change: what and why this lever (11 §6.3 order)
Result: numbers after (bench/size/startup), device/emulator labelled
Tradeoff/risk: what got worse or more complex; revert condition
```
No optimization merges without before/after numbers. Reverted optimizations stay in log so they
are not retried blindly.
