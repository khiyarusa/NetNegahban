# 06 — Performance Budgets — NetNegahban (نگهبان اینترنت)

> Status: **normative gates, not wishes**. A budget breach fails CI / blocks release exactly like a
> failing test. Raising a budget requires an ADR + owner-visible note in `PROGRESS.md`; silently
> weakening a threshold is a golden-rule violation (`AGENTS.md` #8).
> Companions: `01` §5.2/§10, `07` (how measured), `11` (Rust/Compose optimization playbook).

---

## 1. Reference devices & conditions

Budgets are meaningless without a device. Define and keep stable:

| Tier | Example class | RAM | SoC class | Android | Role |
|---|---|---|---|---|---|
| **Weak (gate)** | Galaxy A03/A10s, Redmi 9A class | 2–3 GB | Helio G25 / SD450 class | 11–13 | All budgets must pass here |
| Mid | Galaxy A34, Redmi Note 12 class | 6 GB | SD695 / Dimensity 1080 class | 13–14 | Should feel instant |
| Emulator (CI) | x86_64, 2 vCPU, 2 GB | 2 GB | — | API 34/35 | Regression trends, not absolute truth |

- CI emulator numbers are **relative** (regression detection); release sign-off needs one real weak
  device run recorded in `PROGRESS.md` (device model, Android, build SHA, numbers). If no weak device
  is available that week, say so honestly — do not present emulator numbers as device truth.
- Measurement conditions: release build (R8 on, profileable for macrobenchmark), battery > 50 %,
  thermal state nominal, animations on, fa-RTL, dark + light spot-check, airplane-mode for startup
  (no network variance), 3 runs median unless stated.
- Weak-phone mode (auto-detected: RAM ≤ 3 GB or low-RAM flag or user toggle) reduces: animation
  complexity (fewer simultaneous springs/particles), chart points, blur/shadow layers, concurrent
  test connections, guardian sampling rate. It must still look alive and beautiful — simpler, not dead.

## 2. Budget table (hard gates)

### 2.1 Startup & responsiveness

| Metric | Budget (weak tier) | Measured by |
|---|---|---|
| Cold start TTID (first frame) | ≤ 900 ms median | Macrobenchmark `StartupTimingMetric`, COLD |
| Cold start TTFD (home interactive, data shown) | ≤ 1 500 ms median | `ReportDrawnWhen` + macrobenchmark |
| Warm start | ≤ 400 ms | Macrobenchmark WARM |
| Home → speed screen transition | ≤ 300 ms to interactive, 60 fps throughout | FrameTimingMetric journey |
| Tap → visual response (press state) | ≤ 100 ms (next frame ideally) | Manual + frame metrics |
| ANR / frozen frame (> 700 ms) | **Zero** in journeys | Macrobenchmark + StrictMode debug |
| Main-thread block > 16 ms in steady UI | Zero tolerance in profiled journeys | Perfetto trace review |

Startup rules: no Rust runtime init, no DB open, no font loading beyond first-screen subset, no DI
graph explosion on the cold path. Defer: guardian check, pruning, history aggregation, server health,
widget update — all after first frame, on background dispatchers. Splash = window background matching
theme (no artificial delay, no logo animation blocking content).

### 2.2 Frame performance (Compose)

| Metric | Budget |
|---|---|
| Frame time p50 / p95 / p99 (60 Hz) | ≤ 8 / ≤ 16 / ≤ 32 ms in scroll + gauge journeys |
| Janky frames (> 16 ms) in journeys | ≤ 5 % weak tier, ≤ 2 % mid |
| Recompositions | Gauge tick recomposes gauge leaf only; verified by compiler metrics + Layout Inspector spot-check; screen-level recomposition per tick = bug |
| Allocations in draw/measure hot path | ~Zero steady-state (Perfetto / allocation tracking in QA) |

120 Hz devices: same ms budgets (frames simply have more headroom); do not cap animation to 60 fps.

### 2.3 Memory

| Metric | Budget (weak tier) |
|---|---|
| Idle PSS after cold start + home settled | ≤ 80 MB |
| During speed test peak PSS | ≤ 140 MB |
| History screen with 1 000 results | ≤ 120 MB, scroll jank within §2.2 |
| LeakCanary (debug/QA) | Zero retained leaks in journeys |
| Native heap (Rust) steady | ≤ 16 MB; probe buffers preallocated + reused |

Rules: no bitmap larger than displayed size; share cards rendered at exact size and recycled;
chart series ≤ 120 points; per-app list row models precomputed; image assets vector-first.

### 2.4 Size

| Artifact | Budget |
|---|---|
| Base APK (arm64, release, R8 + shrink) | **< 15 MB** (product law) |
| AAB download size (arm64, fa) | ≤ 12 MB target |
| Rust `.so` per ABI (stripped) | arm64 ≤ 2.5 MB, armv7 ≤ 2 MB, x86_64 ≤ 3 MB |
| DEX total (release) | ≤ 4 MB |
| Fonts (subsetted, all) | ≤ 600 KB |
| Per-stage size delta | Reported in PR/`PROGRESS.md`; +500 KB needs justification |

Split by ABI + density + language via AAB; GitHub release ships per-ABI APKs + universal APK labelled
larger. No bundled videos, no large Lottie JSON (prefer Compose animation), no uncompressed assets.

### 2.5 Battery, data, thermals

| Metric | Budget |
|---|---|
| Guardian background | < 0.5 % battery/day (weak tier, default sampling) |
| Idle (guardian off) | No wakelocks, no periodic work except plan-threshold WorkManager (≤ 4 runs/day) |
| Speed test data | Low ≈ 5 MB / Normal ≈ 25 MB / Full ≈ 100 MB caps enforced in Rust, shown before + during |
| Guardian probe data (if enabled) | ≤ 1 MB/day default, counted + displayed |
| CPU during speed test | ≤ 60 % of one core sustained on weak tier (measurement must not cook the phone) |
| Thermal | No thermal-throttling warning during one normal test on weak tier |

### 2.6 Rust core micro-budgets (host criterion + on-device sanity)

| Operation | Budget |
|---|---|
| `diagnose` typical inputs | < 1 ms |
| `plan_status` | < 100 µs |
| Statistics over 10 k samples (percentiles/jitter) | < 2 ms |
| Aggregate 50 k history records → chart | < 50 ms |
| DNS packet parse | < 5 µs/packet, zero alloc |
| Progress callback rate | ≤ 15 Hz coalesced |
| Cancel → sockets closed + return | ≤ 300 ms |
| FFI pure-call overhead | Batched design; per-call cost irrelevant if §6 of `01` obeyed |

Criterion regression gate: > 10 % slowdown on tracked benches = CI failure (`11` §8), with noise
handling (re-run once, compare medians, dedicated bench job not shared with heavy builds).

## 3. Baseline Profiles & startup optimization (mandatory)

- Ship a **Baseline Profile** covering: cold start → home, home → speed, speed test start/cancel,
  usage screen, diagnosis screen. Generated via `BaselineProfileRule` journey in `:baselineprofile`
  module on emulator/device in CI/nightly; profile committed or generated in release workflow —
  decide stage 28, then automate; stale profile = silent loss, so macrobenchmark in CI uses
  `CompilationMode.Partial(BaselineProfileMode.Require)` to fail if profile missing/stale.
- **Startup Profile** enabled (`includeInStartupProfile`) for DEX layout optimization with R8 full mode.
- Profile generation build: non-obfuscated variant (plugin handles); release build: R8 minify +
  shrink resources + obfuscate. Verify `assets/dexopt/baseline.prof` present in release AAB/APK.
- Expected gain ~30 % startup/first-scroll (Android docs); measure ours, record before/after in
  `PROGRESS.md`, never claim the textbook number as our number.
- `ProfileInstaller` included for sideload/GitHub APK installs (Play handles AAB delivery).

## 4. R8 & build optimization

- Release: `isMinifyEnabled=true`, `isShrinkResources=true`, R8 full mode (AGP default), optimized
  resource shrinking where AGP supports. Keep rules minimal + commented: UniFFI/JNA entry points,
  Room, serialization models, widget/tile receivers. Every keep rule has a reason + a test that
  fails without it (release-variant smoke test in CI).
- No `-dontobfuscate`/`-dontoptimize` in release; mapping file archived per release (private artifact,
  needed for crash deobfuscation — owner item in `08`).
- Kotlin: strong skipping, `nonTransitiveRClass`, build cache + configuration cache in CI,
  KSP over kapt if annotation processing unavoidable, no reflection-heavy libraries.
- Native: profile in `11` (opt-level, LTO fat, codegen-units=1, strip symbols, gc-sections/icf,
  16 KB alignment). `.so` compressed in APK (`useLegacyPackaging=false` default extract-less) —
  verify install size vs download size tradeoff on weak tier.

## 5. Animation performance law (lively ≠ janky)

Amin's UI law: every button/panel/transition animated, spacious, alive. Performance translation:

- Animate **transform/alpha/color** (graphics layer), not layout size/position where avoidable;
  springs with tuned stiffness/damping per component class (tokens in `02`), interruptible always.
- Gauge needle/arc: single `Canvas` + `Animatable`, read state in draw phase; count-up numbers via
  derived state throttled to frame rate; shimmer skeletons cheap (one shared brush animation).
- No infinite animations off-screen or when app backgrounded; pause on `ON_PAUSE`; reduced-motion
  setting replaces springs with fades/instant (accessibility + battery).
- Blur/glass effects: only where GPU-cheap on weak tier; fallback solid surface in weak-phone mode.
  No real-time blur over scrolling content on weak tier.
- Confetti-lite success moment: capped particle count (≤ 60 weak / ≤ 120 mid), ≤ 1.2 s, skippable,
  reduced-motion safe, zero allocation after spawn (pooled).
- Every animation added in a stage is frame-checked in that stage's journey/screenshot QA (`07`).

## 6. Network measurement efficiency

- Buffers: 64–256 KB per connection preallocated, reused; no per-read allocation; byte counting
  atomic, sampler coalesced; connections adaptive (start 4, scale to 8 only if link + device allow,
  weak/data-saver cap 4).
- Sockets: TCP_NODELAY for latency probes, sensible socket buffers, connect timeouts short,
  happy-eyeballs for dual-stack, reuse connections within a test phase, close promptly on cancel.
- CPU per Gbps minimized: avoid copies (read into buffer, count, discard — throughput payload is
  never stored/parsed), avoid TLS record overhead surprises by measuring honestly (label protocol).
- Radio wakeups: batch guardian checks, align with WorkManager windows, no ping loops in background.

## 7. Storage & I/O performance

- Room: indices on `(startedAtMs)`, `(dayEpoch)`, plan foreign keys; queries paged (`LIMIT/OFFSET`
  or Paging) for history; aggregation in SQL or Rust, never loading 50 k rows into Kotlin lists.
- Writes batched in transactions; usage snapshot write once per sampling window, not per app row loop
  without transaction. WAL + `synchronous=NORMAL` (document durability tradeoff; history is not banking).
- DataStore: single instance, no read on main thread, settings cached in StateFlow at startup after
  first frame where possible (theme/language needed pre-frame: keep that read tiny + fast path).
- Export/import streaming where size warrants; never hold DB + JSON + bytes copies simultaneously
  beyond caps in `01` §6.3.

## 8. How budgets are enforced (CI gates summary; detail `07`)

| Gate | Job | Failure action |
|---|---|---|
| APK/AAB/`.so` size | CI assemble + size script vs §2.4 | Fail; report delta table |
| Criterion benches | Rust bench job vs baseline (median-of-3, one automatic noise rerun per §8 then fail) | Fail > 10 % regression |
| Macrobenchmark startup/frames | Emulator (API 34/35) nightly + release; PR job smoke | Fail on budget breach / profile missing |
| Compose compiler metrics | CI report diff (skippable/restartable) | Warn → fail for new unstable params in hot components |
| Lint/detekt/ktlint/clippy | Every PR | Fail |
| LeakCanary journeys | Instrumented QA build | Fail on retained leak |
| Battery/data caps | Unit tests on caps + guardian sampling logic; device run per release | Fail / release block |

Flaky perf job protocol: re-run once automatically; second failure = real until proven otherwise;
never raise threshold to make it pass — investigate, fix, or ADR with owner visibility. Stage 38
CI now encodes this one-time rerun for the benchmark step (same 3 runs, same gate, no threshold
change).

## 9. Weak-phone mode specification

Detection: `ActivityManager.isLowRamDevice` OR total RAM ≤ 3 GB OR user toggle (auto/on/off in
settings, explained in Persian). Effects (all reversible live):

- Animation: springs retained, particle counts halved, blur off, shimmer simplified, page transitions
  fade+slide instead of shared-element where heavy.
- Charts: ≤ 60 points, no gradient fills, grid minimal.
- Speed test: max 4 connections, sampler 5 Hz UI updates (measurement accuracy unchanged — display
  rate ≠ sample rate, label honestly if asked).
- Guardian: sampling interval ×2, no live signal walk-test sound+vibration simultaneously.
- Images/share cards: lower render resolution option.

Weak mode must be screenshot-tested too (it is a first-class UI, not a punishment).

## 9.1 Stage 28 measured budget table (CI run 51681785382, commit 427cb7f)

| Metric | Measured | Limit | Verdict / method |
|---|---|---|---|
| arm64 release APK | 4.71 MB | 15 MB | pass (size-budget job, artifact `apk-composition`) |
| Rust `.so` arm64 / armv7 / x86_64 | 2458 / 1604 / 2861 KB | 2560 / 2048 / 3072 KB | pass (APK listing, `check-apk-budget.sh`) |
| DEX total | 3.36 MB | 4 MB | pass (APK listing) |
| Bundled fonts | 0 KB | 600 KB | pass (system fonts only) |
| Baseline profile in release APK | present | required | pass (`assets/dexopt/baseline.prof` in APK) |
| Criterion stats `median_10k` / `summarize_1k` | gate green vs baseline | <=2 ms hard + <=10% regression | pass (`check-bench.sh`, median of 3 runs) |
| Emulator launch proxy (ActivityScenario debug + instrumentation) | API26 1348 ms · API30 2542 ms · API34 4804 ms · weak-1536MB 2082 ms | TTID 900 / TTFD 1500 ms (weak device) | **emulator debug proxy only**, not device truth; CI `NN_PERF` in stage 30 run 51690771292. Release APK launch/PSS recorded by release-smoke job in stage 35/38 audit. |
| Emulator PSS proxy (debug + instrumentation process) | API26 ~48 MB · API30 ~110 MB · API34 ~100 MB · weak-1536MB ~112 MB | idle PSS 80 MB / speed-test 140 MB | debug test process includes instrumentation overhead; **not** idle release truth. Release idle PSS measured by release smoke (stage 35/38); real weak-device run unavailable (owner/beta checklist). |
| Frame time / jank journeys | headless emulator frame metrics not available in CI; Robolectric/motion tests + visual review only | p50 8 / p95 16 / p99 32 ms | honest gap: owner/beta physical-device run required; no 60fps claim made |
| Real weak-device cold start / FPS / battery | not available on owner week | weak tier budgets in §2 | stated honestly in release notes; owner/beta device checklist (no emulator number presented as device truth) |
| Guardian battery | policy simulation only (stage 21/30): 720h fast-forward, probe budget 0, daily caps bounded | 0.5%/day | on-device measurement is owner device QA; no claim |

Release 1.0.0 verification (tag v1.0.0, commit a0e0754, Release run 51706783574, asset
`netnegahban-1.0.0-arm64-v8a.apk` 4,998,792 B sha256 fd4cadc3…22827): arm64 APK 4.77 MB,
armeabi-v7a 3.89 MB, x86_64 5.11 MB, universal 9.99 MB, AAB 11.91 MB (<=12 MB target); Rust `.so`
arm64 2458.0 KB; DEX 3.39 MB; fonts 0 KB; baseline profile present; release-smoke API34 x86_64
emulator `am start -W TotalTime` 2431 ms (emulator proxy, not weak-device truth) and idle
`TOTAL PSS` 31.2 MB (<=80 MB budget); criterion bench gate green after one documented noise rerun
(no threshold changed).

Weak-phone mode: auto/on/off setting persisted; AUTO uses `isLowRamDevice`, RAM <= 3 GB, or <=4 cores
on API <= 30 (conservative; user override always wins). It trims graph points 120→60, drops graph
fill, simplifies skeleton shimmer/lines, caps speed-test probe connections 8→4 and progress UI updates
10→5 Hz, while all features and press feedback stay.

## 10. Performance acceptance checklist (per stage)

- [ ] Budgets §2 checked for touched areas; size delta reported.
- [ ] No main-thread I/O, no per-sample FFI, no allocation in hot loops introduced.
- [ ] New animation frame-checked; reduced-motion + weak-mode variants exist.
- [ ] Baseline Profile journey updated if navigation/startup path changed.
- [ ] Criterion bench added/updated for new Rust hot code; regression gate green.
- [ ] `PROGRESS.md` records numbers (device/emulator labelled honestly), not adjectives.
