# 01 — Architecture — NetNegahban (نگهبان اینترنت)

> Status: **normative**. The building agent MUST follow this document. Deviations require a written
> decision record (§16) in the same commit, never a silent shortcut.
> Companion docs: `02-ui-ux-design-system.md` (look/feel), `03-measurement-science.md` (what numbers mean),
> `05-privacy-security.md`, `06-performance-budgets.md`, `07-testing-qa.md`, `08-release.md`,
> `10-deep-specification.md` (product), `11-rust-max-speed-and-tools.md`, `14-engineering-excellence-playbook.md`.
> Product law inherited from `AGENTS.md`: beginner brain never hangs (home = 3 choices), lively animated
> spacious Persian-first RTL UI, weak phones first-class, honest numbers only, offline/private, no tracking.

---

## 1. Architectural principles (ranked; higher wins in a conflict)

| # | Principle | Consequence in code |
|---|-----------|---------------------|
| P1 | **Honesty over impressiveness** | Every displayed number is measured, labelled estimate, or "نمی‌دانم". No fake booster, no invented score. |
| P2 | **Rust owns truth, Kotlin owns Android** | All measurement, statistics, diagnosis, plan math, aggregation in Rust. Kotlin: UI + platform APIs only. No measurement logic duplicated in Kotlin. |
| P3 | **Narrow, typed, versioned FFI** | One UniFFI boundary, batched calls, no per-sample crossings, explicit errors, explicit cancellation. |
| P4 | **Offline-first, private by construction** | No account, no analytics, no cloud. Network only for user-started, clearly labelled tests. |
| P5 | **Weak phone is the reference device** | Budgets in `06` are CI gates. If it is slow on 2 GB RAM / old SoC, it is broken. |
| P6 | **Beginner path first, depth on demand** | Progressive disclosure in UI *and* in APIs: simple facade, advanced options behind explicit config structs. |
| P7 | **Deterministic core** | Pure functions wherever possible; time, randomness, sockets injected. Same inputs → same outputs → property-testable. |
| P8 | **Fail designed, never crash** | Every failure mode (§13) has a typed error + plain-Persian UI state. No blank screen, no raw exception text. |
| P9 | **Small stages, verified** | Stage done = pushed commit + green CI + `PROGRESS.md` evidence (see `14`). |
| P10 | **Delete-ability** | Any feature can be removed without breaking others: feature flags at module level, no god-object. |

Anti-goals: no VPN, no circumvention, no traffic interception, no ads/tracking, no operator credential
handling, no scraping operator accounts, no silent DNS/settings changes. Architecture must make these
*impossible to add accidentally* (e.g. no `VpnService` permission, no generic HTTP client for arbitrary
user data, no analytics abstraction layer waiting to be filled).

---

## 2. System overview

```
┌──────────────────────────── Android app (Kotlin / Jetpack Compose) ───────────────────────────┐
│  UI layer            feature screens, design system, navigation, fa/en/ru, RTL, animations     │
│  Presentation        ViewModels, UiState (immutable), one-shot effects, saved-state            │
│  Platform adapters   NetworkStatsManager · TelephonyManager · WifiManager · Connectivity-     │
│                      Manager · WorkManager · ForegroundService · Widgets · Tile · Notifications│
│  Data layer          Room (history/plans/settings mirror) · DataStore (prefs) · export/import  │
│  FFI facade          generated UniFFI Kotlin bindings + hand-written thin wrapper (mapping,    │
│                      cancellation bridging, error → UiError)                                    │
└───────────────────────────────────────┬───────────────────────────────────────────────────────┘
                                        │  UniFFI (typed, batched, versioned) — §6
┌───────────────────────────────────────┴───────────────────────────────────────────────────────┐
│  Rust core (single cdylib per ABI: libnetnegahban_core.so)                                    │
│  ffi crate           UniFFI exports only; no logic                                             │
│  engine crates       throughput · latency · dns · stats · diagnosis · plans · aggregate        │
│  domain crate        pure types, units, error taxonomy, Jalali math                            │
│  platform-traits     Clock, Rng, SocketFactory, Resolver — injected, faked in tests            │
└───────────────────────────────────────────────────────────────────────────────────────────────┘
        │ user-started tests only (labelled in UI)
        ▼
  Test servers / DNS resolvers / echo endpoints   (no other network egress exists — §5.4)
```

Rules that follow from the diagram:

1. Arrows point one way. Rust never calls Android APIs; Kotlin never re-implements Rust logic.
2. The only network egress in the whole app is inside Rust probe engines, started by an explicit user
   action (or an explicitly enabled, clearly explained background guardian with its own opt-in).
3. Persistence is owned by Kotlin/Room; Rust receives plain data, returns plain data. Rust holds **no**
   database, **no** files, **no** global mutable state except the runtime + cancellation registry (§7).
   This makes the core trivially testable on the host and immune to Android storage quirks.
   *Exception:* none. If a future feature seems to need Rust-side storage, write an ADR first.
4. UI state is derived, never stored twice: Room/DataStore = source of truth for persisted data;
   `StateFlow<UiState>` = source of truth for screen state; Rust results are values, not state.

---

## 3. Repository layout (target)

```
NetNegahban/
├── AGENTS.md  PROGRESS.md  README.md
├── docs/                      # this documentation set (normative)
│   └── stages/                # stage-00 … stage-39 briefs
├── skills/                    # per-domain SKILL.md the agent reads before a stage
├── core/                      # Rust workspace
│   ├── Cargo.toml             # workspace + profiles (see 11)
│   ├── Cargo.lock             # committed, always
│   ├── rust-toolchain.toml    # pinned toolchain (§11.2)
│   ├── crates/
│   │   ├── nn-domain/         # pure types, units, errors, Jalali, plan math primitives
│   │   ├── nn-stats/          # percentiles, jitter, MAD, ring buffers, downsampling
│   │   ├── nn-probe/          # latency/jitter/loss probes (UDP/TCP/ICMP-where-possible)
│   │   ├── nn-throughput/     # download/upload engine, ramp/steady logic, bufferbloat
│   │   ├── nn-dns/            # DNS wire format + benchmark
│   │   ├── nn-diagnosis/      # rule engine, evidence, confidence, recommendations
│   │   ├── nn-plans/          # operator presets, pace prediction, thresholds
│   │   ├── nn-aggregate/      # history aggregation, charts data, export shaping
│   │   └── nn-ffi/            # UniFFI exports ONLY (cdylib) — thin, no logic
│   ├── benches/               # criterion (per crate or workspace-level)
│   └── fuzz/                  # cargo-fuzz targets (dns parser, import parser, jalali)
├── android/
│   ├── settings.gradle.kts  build.gradle.kts  gradle/libs.versions.toml
│   ├── app/                   # application module (thin: DI wiring, manifest, MainActivity)
│   ├── core-ui/               # design system: tokens, components, animation primitives
│   ├── core-platform/         # Android API adapters (usage stats, telephony, wifi, connectivity)
│   ├── core-data/             # Room, DataStore, repositories, export/import
│   ├── core-ffi/              # generated UniFFI bindings + facade wrapper
│   ├── feature-home/  feature-speed/  feature-usage/  feature-diagnosis/
│   ├── feature-wifi/  feature-signal/ feature-dns/    feature-history/
│   ├── feature-settings/ feature-onboarding/
│   ├── baselineprofile/       # Baseline Profile generator + macrobenchmark (see 06/07)
│   └── macrobenchmark/
└── .github/workflows/         # ci.yml, release.yml, nightly.yml (see 07/08/14)
```

Layout rules:

- **Feature modules never depend on each other.** Shared needs go down into `core-*`, never sideways.
  Navigation between features goes through the `app` module's nav graph with typed routes.
- `core-ffi` is the *only* Kotlin module that knows UniFFI generated types exist. Features depend on
  hand-written domain interfaces in `core-data`/`core-platform`, so generated-code churn never ripples.
- Rust crates depend downward only: `nn-ffi → engines → nn-stats/nn-domain`. `nn-domain` depends on
  nothing (no tokio, no serde-heavy deps; see dependency policy §11 / `05` §9).
- No `utils`/`common`/`misc` dumping grounds, in either language. A helper lives with its domain or
  it does not exist.
- Generated code (UniFFI bindings, Room, Compose compiler output) is never hand-edited and never
  committed except UniFFI Kotlin bindings *if* CI generation proves flaky — decide in stage 01, record
  in ADR, then be consistent. Default: generate in CI/build, do not commit.

### 3.1 Module boundary table

| Module | Owns | Must never |
|---|---|---|
| `nn-domain` | Units (`Bytes`, `BitsPerSecond`, `Millis`), ids, error taxonomy, Jalali conversion, value types | I/O, threads, Android, UI strings |
| `nn-stats` | Percentiles, jitter, loss, ring buffer, reservoir, downsample-for-chart | Sockets, allocation in hot loop |
| `nn-probe` | Ping/jitter/loss sampling, timeout/retry policy | UI, persistence, throughput logic |
| `nn-throughput` | Multi-connection transfer, ramp exclusion, steady-state median, loaded latency | Server-list policy UI, persistence |
| `nn-dns` | DNS packet encode/decode, resolver benchmark, hijack heuristics | Changing system DNS (guidance only, Kotlin side) |
| `nn-diagnosis` | Rules, evidence scoring, ranked causes, fix-step ids | Persian strings (returns ids + params; Kotlin localizes) |
| `nn-plans` | Presets, pace math, threshold crossing, night-quota logic | Operator account access of any kind |
| `nn-aggregate` | Bucketing history, chart series, export record shaping | File I/O (returns bytes/records) |
| `nn-ffi` | UniFFI surface, runtime ownership, cancellation registry, panic containment | Business logic |
| `core-ui` | Tokens, components, motion, gauges, charts primitives | Business logic, repositories |
| `core-platform` | Android API adapters behind interfaces + fakes | Measurement math |
| `core-data` | Room/DataStore, repositories, mappers, export/import files | UI, direct FFI calls (via facade interface) |
| `core-ffi` (Kotlin) | Bindings, facade, error/cancellation bridging | UI state |
| `feature-*` | Screen + ViewModel + UiState + navigation entry | Direct Room/FFI/Android-API access |
| `app` | DI graph, manifest, activity, nav host, tile/widget/service registration | Logic |

### 3.2 Dependency direction (enforced, not aspirational)

- Gradle: module dependencies declared explicitly; a CI check (e.g. a simple script over
  `build.gradle.kts` files, or Konsist/dependency-analysis plugin) fails on feature→feature edges.
- Cargo: `cargo-deny` + workspace lints; `nn-domain`/`nn-stats` must build with
  `--no-default-features` and for host target with zero Android deps.
- Circular dependency = build failure by construction in both systems; do not "fix" it with a
  shared god module — extract the true shared concept downward.

---

## 4. Domain model (canonical data)

All quantities crossing FFI or persisted use these shapes. Units are in the name or the type; raw
`Double`/`f64` without a unit is a review rejection.

### 4.1 Core value types

| Type | Representation | Notes |
|---|---|---|
| `Bytes` | `u64` / Kotlin `Long` | Never negative; checked arithmetic in Rust |
| `BitsPerSecond` | `u64` (integer bps) | UI formats to Mbps/Kbps; no float drift in storage |
| `Millis` / `Micros` | `u64` duration | Latency stored as micros, displayed as ms with 0–1 decimals |
| `Percent` | `u16` basis points (0–10 000) | Loss, plan usage; avoids float equality traps |
| `TimestampMs` | `i64` epoch ms UTC | Jalali is a *display* conversion only; storage always UTC epoch |
| `JalaliDate` | (year, month, day) validated | Conversion in `nn-domain`, property-tested round-trip |
| `OperatorId` | enum: `HamrahAval, Irancell, Rightel, ShatelMobile, Custom` | Presets in `nn-plans`; custom = user numbers |
| `NetworkKind` | enum: `Wifi, Mobile4G, Mobile5G, Mobile3G, Ethernet, VpnOverWifi, VpnOverMobile, None, Unknown` | VPN is a *flag on* underlying transport where detectable, else `Unknown` — never guessed |
| `Confidence` | enum: `High, Medium, Low` + sample count | Every measurement carries it; UI shows it in plain Persian |

### 4.2 Entities (persisted in Room; mirrored as Rust records over FFI)

```
SpeedTestResult {
  id: Uuid, startedAtMs, finishedAtMs, networkKind, operatorId?, serverId, serverCity,
  downloadBps, uploadBps, idlePingMicros{p50,p95,min}, jitterMicros, lossBasisPoints,
  loadedPingDownMicros, loadedPingUpMicros, bufferbloatGrade{A..F,Unknown},
  samples: {download: u32, upload: u32, ping: u32}, dataUsedBytes (measured, labelled approx),
  confidence, appVersion, coreVersion, schemaVersion
}
PingSession { id, startedAtMs, targetLabel, samples[], p50/p95/min/max, jitter, loss, networkKind }
DnsBenchmarkResult { id, startedAtMs, perResolver[{resolverId, medianMicros, worstMicros, failures, hijackSuspected}] }
Plan { id, operatorId, simSlot?, volumeBytes, nightVolumeBytes?, startJalali, endJalali,
       rolloverBytes, warnThresholdsBp[50,80,90,100], createdAtMs, archivedAtMs? }
UsageSnapshot { dayEpoch (local), simSlot?, wifiBytes, mobileBytes, perAppTop[{packageName, bytes, fgBytes, bgBytes}] }
SignalSample { atMs, networkKind, rat, band?, rsrpDbm?, rsrqDb?, sinrDb?, wifiRssiDbm?, wifiChannel?, ssidHash? }
OutageEvent { startedAtMs, endedAtMs?, kind{NoInternet, CaptivePortal, DnsFailure, HighLoss}, evidenceCode }
DiagnosisReport { atMs, causes[{causeId, confidence, evidence[{code, value}], fixStepIds[]}], inputsHash }
Settings { language{fa,en,ru,system}, numerals{persian,latin}, theme, reducedMotion{system,on,off},
           weakPhoneMode{auto,on,off}, dataSaverTestMode, guardianEnabled, quietHours, ... }
```

Rules:

- `ssidHash` not raw SSID in history by default (privacy, `05` §4); raw SSID shown live only.
- `packageName` is stored (needed for per-app history) but never leaves the device; export warns.
- Every entity has `schemaVersion`; migrations are explicit (§9), never destructive by default.
- Scores (gaming/call/streaming) are **derived at read time** by `nn-diagnosis` from stored raw
  numbers, never persisted as truth — so improving the formula improves old results too, and the UI
  can always show "چرا این نمره؟" from the inputs.
- No entity contains a user identifier, device id, advertising id, phone number, IMEI, IMSI, or
  precise location. If a field like that appears in a PR, the PR is wrong.

### 4.3 Identifiers

UUIDv4 generated in Kotlin for persisted entities; Rust treats ids as opaque strings/bytes.
Server/resolver/cause/fix ids are stable string constants (`"dns.shecan"`, `"cause.weak_signal"`)
versioned in `nn-domain`; renaming an id is a breaking change requiring migration of stored history.

---

## 5. Kotlin / Compose architecture

### 5.1 Layering inside a feature

```
Route (nav entry, collects state, handles effects)
  └─ Screen (stateless composables; previewable; screenshot-tested)
       └─ ViewModel (StateFlow<UiState>, intents in, effects out)
            └─ UseCase / Repository interface (core-data / core-platform / core-ffi facade)
```

- **Unidirectional data flow, no exceptions.** Composables receive immutable `UiState` + lambdas.
  No repository, no `Context` (except via `LocalContext` for unavoidable platform calls in Route),
  no business logic in composables beyond formatting.
- `UiState` is a sealed/immutable data class per screen with explicit variants:
  `Loading`, `Empty(reason)`, `Content(...)`, `Error(UiError)`, `PermissionNeeded(kind)`.
  A screen that cannot render one of these states is unfinished (see `02` states law).
- One-shot effects (navigate, snackbar, haptic, share sheet) via `Channel`/`SharedFlow` consumed once;
  never encode effects as state booleans that re-fire on rotation.
- ViewModels survive rotation; process death restores via `SavedStateHandle` for *inputs* (selected
  tab, form fields), never for measurement results (re-measure or read from Room).
- Coroutines: structured concurrency only. No `GlobalScope`. Every long job is a child of
  `viewModelScope` or a service scope with a defined owner and cancellation path (§7).

### 5.2 Compose performance architecture (detail in `06`/`11`)

- State hoisting + stable types: `@Immutable` UiState, `ImmutableList` (kotlinx-collections-immutable)
  or plain `List` with stable element types; lambdas remembered or method references.
- Read state as late as possible: pass `() -> Float` / `State<T>` into gauge/canvas leaves so a
  60 fps gauge does not recompose the screen. Animation values live in `Animatable`/graphics layer,
  not in recomposition.
- Lists: `LazyColumn` with stable `key`s, `contentType`, no heavy work in item composition,
  precomputed row models from ViewModel.
- No allocation in draw/measure hot paths; `Canvas` drawing uses preallocated `Path`/`Paint` via
  `remember`. Charts receive downsampled series from Rust (`nn-aggregate`), max ~120 points.
- Strong skipping mode on (Kotlin 2.x default); verify with compose compiler metrics in CI (`07`).
- Every screen has `@Preview`s: fa-RTL + en-LTR, light + dark, large font, empty/error. Previews are
  the screenshot-test corpus (`07` §6).

### 5.3 Navigation

Single-activity, Navigation-Compose, typed routes (serializable route objects). Home = 3 hero choices
(تست سرعت / مصرف من / چرا کنده؟) + quiet secondary row (تاریخچه، وای‌فای، سیگنال، DNS، تنظیمات).
Deep links: only from own widgets/tile/notifications (`netnegahban://speed`, `.../plan`, …);
no exported deep link accepts parameters that trigger a test or a setting change (security, `05` §7).
Back behaviour: cancelling a running test requires confirm only if data already spent > threshold;
otherwise back = cancel silently and show partial result labelled as partial.

### 5.4 Platform adapters (`core-platform`)

Each Android API hides behind an interface with a fake for tests:

| Adapter | Android API | Permission | Degraded behaviour |
|---|---|---|---|
| `UsageStatsAdapter` | `NetworkStatsManager` + `UsageStatsManager` | Usage access (special) | Education screen; totals-only fallback labelled |
| `TelephonyAdapter` | `TelephonyManager`, `CellInfo`, `SignalStrength` | `READ_PHONE_STATE` (subset), location on old APIs for cell info | Show RAT/operator only; "این گوشی این عدد را نمی‌دهد" |
| `WifiAdapter` | `WifiManager`, scan results | Location (≤ Android 12 for SSID/scan), `NEARBY_WIFI_DEVICES` (13+) | Channel advice without SSID; explain |
| `ConnectivityAdapter` | `ConnectivityManager`, `NetworkCapabilities` | `ACCESS_NETWORK_STATE` (normal) | — |
| `NotificationAdapter` | `NotificationManager` | `POST_NOTIFICATIONS` (13+) | In-app banners only |
| `GuardianService` | Foreground service (dataSync/specialUse type as appropriate) | `FOREGROUND_SERVICE` + type permission | WorkManager periodic fallback, labelled less timely |
| `Widget/Tile` | Glance/AppWidget, `TileService` | — | — |

Adapter rules: never throw across the interface — return `Result<T, PlatformError>`; never cache
permission state (re-check every use; user can revoke mid-session); register/unregister callbacks in
lifecycle-aware pairs; all callbacks marshalled to a defined dispatcher.

### 5.5 Dependency injection

Manual DI or Hilt — decide stage 02 by size/complexity; default recommendation: **manual constructor
DI** with a small `AppGraph` in `app` module (fewer deps, faster build, no annotation processing on
weak CI, full control of startup cost). If Hilt is chosen, it must not inflate cold start beyond
budget (`06`) and KSP (not kapt) is mandatory. Service locators / singletons with mutable state are
forbidden either way. Every dependency is constructor-injected; `object` singletons only for pure
constants/formatters.

### 5.6 Theming, i18n, RTL

- All strings in resources: `values-fa` (primary), `values-en`, `values-ru`; no hard-coded user text
  in Kotlin or Rust (Rust returns ids/codes; Kotlin localizes). CI lint fails on missing translation
  keys and on hard-coded strings in composables.
- RTL: `CompositionLocalProvider(LocalLayoutDirection)`, start/end padding everywhere, mirrored icons
  where semantic (arrows), non-mirrored where physical (gauge sweep, charts time axis — decide per
  component, document in `02`). Numbers: Persian numerals toggle applies to *display* formatting in
  one formatter module; stored/FFI values always ASCII/integer.
- Fonts: Vazirmatn (fa) subsetted, Inter (en/ru) subsetted; font files count against size budget.
  Variable font preferred if subsetting keeps size down; `fontFamily` fallback chain tested with
  mixed fa/en/ru strings (operator names, URLs, USSD codes are LTR islands with bidi isolation).

---

## 6. FFI contract (UniFFI) — the most important boundary in the app

### 6.1 Choice and shape

- **UniFFI** (proc-macro mode, no UDL) generates Kotlin bindings over JNA. Rationale: typed records/
  enums/errors, async `suspend fun` mapping, memory safety, far less hand-written JNI bug surface.
  Hand-written JNI is allowed only as a measured optimization for a proven hot path (ADR + benchmark),
  never as a preference.
- The FFI surface is **small**: target ≤ 25 exported functions/objects. If it grows past that, the
  boundary is leaking; batch or redesign.
- Versioning: `coreVersion(): String` + `ffiSchemaVersion(): UInt`. Kotlin checks schema version at
  startup; mismatch = designed error screen ("نسخه ناسازگار"), never undefined behaviour. Additive
  changes bump minor; breaking changes bump major and require migration notes.
- Generated bindings + runtime are one ABI: bindgen version == runtime crate version, pinned in
  `libs.versions.toml`/`Cargo.toml` and asserted in CI. Generate bindings from an **unstripped host
  library** (stripping removes UniFFI metadata — known pitfall, see `11` §6).

### 6.2 Exported surface (canonical; extend only by ADR)

```rust
// lifecycle
fn core_version() -> String
fn ffi_schema_version() -> u32
fn init_core(config: CoreConfig) -> Result<(), CoreError>   // idempotent; sets log sink, threads

// measurement (async; progress via callback object; cancellable via token)
async fn run_speed_test(cfg: SpeedTestConfig, progress: Box<dyn ProgressSink>,
                        cancel: CancelToken) -> Result<SpeedTestResult, CoreError>
async fn run_ping_session(cfg: PingConfig, progress: Box<dyn ProgressSink>,
                          cancel: CancelToken) -> Result<PingSession, CoreError>
async fn run_dns_benchmark(cfg: DnsConfig, progress: Box<dyn ProgressSink>,
                           cancel: CancelToken) -> Result<DnsBenchmarkResult, CoreError>

// pure computation (sync, fast, no I/O — safe on any thread, still call off main)
fn diagnose(inputs: DiagnosisInputs) -> DiagnosisReport
fn plan_status(plan: Plan, usage: UsageWindow, now_ms: i64) -> PlanStatus
fn score_readiness(result: SpeedTestResult) -> ReadinessScores
fn aggregate_history(records: Vec<HistoryRecord>, bucket: Bucket) -> Vec<ChartSeries>
fn jalali_from_epoch(ms: i64, tz_offset_min: i32) -> JalaliDateTime
fn epoch_from_jalali(d: JalaliDateTime, tz_offset_min: i32) -> Result<i64, CoreError>

// export shaping
fn shape_export(records: Vec<HistoryRecord>, format: ExportFormat) -> Result<Vec<u8>, CoreError>
fn parse_import(bytes: Vec<u8>) -> Result<Vec<HistoryRecord>, CoreError>  // strict, size-capped

// cancellation
fn cancel(token: CancelToken)   // idempotent, thread-safe, never blocks
```

`ProgressSink` is a UniFFI callback interface implemented in Kotlin. Contract:

- Rust calls it **at most ~15×/second** per operation (batched, coalesced in Rust), with a complete
  progress snapshot record (phase, instant bps, elapsed, bytes so far, ping so far) — never deltas
  Kotlin must accumulate, never per-packet/per-sample calls.
- Callback must be cheap and non-blocking on the Kotlin side: write into a `MutableStateFlow`,
  return. No I/O, no allocation storms, no calling back into Rust from inside the callback.
- Callback exceptions/panics must not cross back: Kotlin wrapper catches everything; Rust treats a
  failed callback as "consumer gone" and continues to completion or cancellation, never crashes.

### 6.3 Data rules across FFI

- Only UniFFI-safe types: records, enums (with data where needed), `Vec`, `Option`, primitives,
  `String`, `Vec<u8>` for bulk bytes. No `HashMap` with non-string keys, no trait objects except
  callback interfaces, no references/lifetimes, no `f64` NaN/∞ (validate before crossing; NaN is a bug).
- Strings are UTF-8, length-capped (ids ≤ 128 B, labels ≤ 256 B); Kotlin truncates user labels before
  sending, Rust validates and errors (`InvalidInput`) rather than panicking.
- Bulk data (history aggregation, import) crosses **once** as one `Vec`/bytes payload, never in a
  loop of FFI calls. Payload caps: import ≤ 10 MB, history batch ≤ 50 000 records; over cap = typed error.
- All numeric ranges validated on both sides (defense in depth): counts, durations, byte sizes,
  thresholds. Rust uses checked arithmetic; overflow = `InvalidInput`/`Internal`, never wrap/panic.

### 6.4 Error taxonomy (single source: `nn-domain`)

```rust
enum CoreError {
    Cancelled,                                   // user/system cancelled; not a failure UI
    InvalidInput { field: String, code: String },
    NoNetwork,                                   // no route / airplane mode detected by probe
    DnsFailure { resolver: String },
    Timeout { phase: Phase },
    ServerUnreachable { server: String },
    ServerRefused { server: String, status: u16 },
    CaptivePortalSuspected,
    PermissionMissing { kind: PermissionKind },  // only where Rust can know; usually Kotlin-side
    Unsupported { feature: String },             // e.g. ICMP unavailable on this device
    RateLimitedLocal,                            // our own guard: tests too frequent / data cap hit
    Internal { code: String },                   // bug; code is stable, message is NOT user text
}
```

- Kotlin maps each variant to: plain-Persian title + explanation + next action (retry / open settings /
  change server / wait) in one mapper (`core-ffi`). Raw Rust messages never reach UI or logs with PII.
- Errors are values, not exceptions, inside Rust (`Result<T, CoreError>`); UniFFI turns them into a
  Kotlin sealed exception type; the facade converts back to `Result` for ViewModels. No `unwrap`/
  `expect`/`panic!` in library code paths reachable from FFI (clippy-enforced, §11).
- `panic = "unwind"` is **mandatory** (UniFFI catches panics at the boundary and converts them to
  errors). `panic = "abort"` across FFI = process death = forbidden. This corrects any earlier draft
  that suggested abort. A caught panic is still a P1 bug: log code, fail the stage's QA, add a
  regression test.

### 6.5 Cancellation contract (explicit, because UniFFI does not provide it)

UniFFI async maps Rust futures to Kotlin `suspend fun`, but cancellation is **not** automatic or
complete: dropping/cancelling the Kotlin coroutine does not guarantee Rust sockets close promptly.
Therefore cancellation is an explicit, library-level channel:

1. Kotlin creates a `CancelToken` (opaque id) per operation, passes it in, keeps a handle.
2. UI cancel / ViewModel clear / service stop → facade calls `cancel(token)` **and** cancels the
   coroutine. Either alone is insufficient; both together are the contract.
3. Rust checks the token: in every probe loop iteration, at every `.await` via `tokio::select!` on a
   `CancellationToken`/`Notify`, and before/after each connection attempt. Target: sockets closed
   and operation returned as `Cancelled` within **300 ms** of `cancel()` (tested, `07`).
4. Cancellation is idempotent and race-safe: cancel-after-complete, double-cancel, cancel-unknown-token
   are all no-ops. Registry entries are removed on completion (no leak; asserted in tests).
5. Partial results: speed test cancelled after ≥ 1 steady window returns `Cancelled` **with** partial
   snapshot in progress stream; Kotlin may show it labelled «نیمه‌کاره». Never present partial as final.
6. Timeouts are internal cancellation with a different error: every probe/phase has a deadline
   (connect 5 s, DNS query 3 s, phase caps per `03`); no operation can hang forever. Watchdog in
   Kotlin facade: if Rust exceeds hard cap (e.g. 120 s speed test), cancel + report `Internal`.

### 6.6 Threading across FFI

- Rust owns one Tokio runtime (multi-thread, worker count = clamp(cores, 2, 4) — weak phones must
  not spawn 8 threads; see `11`). Created lazily on first async call / `init_core`, never at app
  startup (cold-start budget). Never created/destroyed per operation.
- Sync pure functions (`diagnose`, `plan_status`, …) run on the calling thread; Kotlin calls them
  from `Dispatchers.Default`, never main. They must complete in < 5 ms for typical inputs
  (benchmarked); anything slower becomes async.
- Kotlin dispatchers: `Main` UI only; `Default` CPU/mapping; `IO` Room/file/platform blocking calls.
  No `runBlocking` except in tests and the widget/tile `goAsync` bridges with timeout.
- Callback sink invocations arrive on Rust threads; Kotlin sink only touches thread-safe state
  (`StateFlow`), Compose collects on main. Document this on the interface; test with a strict fake.

---

## 7. Concurrency model

| Concern | Rule |
|---|---|
| Measurement exclusivity | At most **one** throughput test at a time app-wide (mutex in facade + Rust guard). Ping/DNS may not run during throughput (they would pollute results) — queue or reject with plain message. |
| Bounded concurrency | Download/upload connections 4–8 adaptive (weak-phone/data-saver caps lower); DNS resolvers ≤ 8 parallel; probe sockets bounded; every `JoinSet`/semaphore has a numeric cap in config. Unbounded spawn = review rejection. |
| Backpressure | Progress coalescing (latest-wins, ~15 Hz); chart series downsampled in Rust; history writes batched in one Room transaction. |
| Shared state | Rust: `Arc<AtomicBool>`/token registry with `Mutex` held only for map ops, never across `.await`. Kotlin: `StateFlow`/`Mutex` similarly; no lock across suspension. |
| Clock | Monotonic (`Instant`/`SystemClock.elapsedRealtime`) for all durations/intervals; wall clock only for timestamps/display. Clock changes (user/NTP) must not corrupt a running test or plan math (plan uses dates, tested at boundaries). |
| Process death | Running test dies with process: on relaunch, history shows no phantom result; guardian restarts via `START_STICKY`/WorkManager rules (§10); settings/plans intact in Room/DataStore. |
| Rotation/config change | ViewModel + Rust operation continue; UI re-collects state; no duplicate test start (idempotency key per operation in facade). |

Race catalogue to test explicitly (`07`): cancel vs complete, double-tap start, permission revoked
mid-test, network switch Wi-Fi→mobile mid-test (result flagged `networkChanged`, confidence Low or
restart prompt — never silently mixed), VPN toggled mid-test, Doze during guardian sampling,
dual-SIM default-data switch, clock jump ±1 day, Jalali month boundary at midnight.

---

## 8. Measurement engines (architecture view; science in `03`)

- **Throughput**: N parallel HTTP(S) streams to chosen test server, preallocated buffers reused
  across reads (zero allocation in read loop), byte counters atomic per connection, sampler task
  ticks 10 Hz computing instant rate into ring buffer, ramp-up excluded by rule (time + stability),
  steady window median reported with sample count + confidence. Loaded-latency probe runs concurrently
  on its own socket/task. Data-used counter is exact bytes transferred, shown live and in result.
- **Latency/jitter/loss**: UDP echo preferred, TCP connect/handshake fallback **labelled as such**,
  ICMP only where platform permits without root (usually unavailable → `Unsupported`, honest UI).
  Fixed cadence, monotonic timestamps, loss = sent−received within deadline, jitter = mean absolute
  successive difference (definition shown in help). Sample counts always displayed.
- **DNS**: hand-rolled wire-format encoder/decoder in `nn-dns` (no heavy resolver dep), strict
  bounds-checked parsing (fuzzed), per-resolver median/worst/failures, hijack heuristics labelled
  "مشکوک" never certain. No silent system-DNS change; guidance + Private DNS deep link only.
- **Diagnosis**: pure rule engine over an inputs snapshot (signal, wifi congestion, dns, hour,
  background usage, vpn, captive, data-saver, roaming). Each rule: id, predicate, evidence emitted,
  confidence, fix-step ids. Deterministic ordering (score desc, id asc tie-break). Fully unit/property
  tested; new rule = new tests + Persian strings for cause/evidence/fixes in all 3 languages.
- **Plans**: pure math over (plan, usage window, now). Pace = used/elapsed vs volume/total;
  predicted end date; threshold crossings computed, notification scheduling is Kotlin's job.
  Night-quota windows, rollover, multi-SIM are data, not special-case code paths.
- **Server selection**: bundled server list (id, city, host, protocols) versioned in repo, shown to
  user, manual override; health = last success/latency stored locally. No remote config fetch
  (offline/private law) — list updates ship with app updates. Pre-test data-use warning
  (low ~5 MB / normal ~25 MB / full ~100 MB) + metered-network confirm are mandatory UX gates.

---

## 9. Storage, migrations, backup

### 9.1 Stores

| Store | Tech | Contents | Notes |
|---|---|---|---|
| `netnegahban.db` | Room/SQLite | History, plans, usage snapshots, signal/outage log, diagnosis reports | WAL mode, indices on time columns, foreign keys on |
| `settings` | DataStore (Proto or Preferences) | Language, numerals, theme, guardian, thresholds, onboarding done | Single writer via repository; Flow-observed |
| Cache dir | Files | Export staging, share cards, screenshot QA (debug) | Purgeable; never source of truth |
| Keystore | Android Keystore | Optional DB encryption key (if SQLCipher adopted) | Decision + threat model in `05`; default: rely on app sandbox + device encryption, document honestly |

- No SharedPreferences for new code. No storing secrets (there are none by design — no account/token).
- DB size guard: history retention setting (default keep all; auto-prune signal samples > 90 days,
  usage snapshots > 13 months, with user-visible setting). Pruning is a WorkManager job, batched,
  never on startup path.
- All DB access off main thread; Room `Flow` queries for UI; writes in transactions; no N+1 in
  history screen (single aggregated query + Rust aggregation for charts).

### 9.2 Migrations

- Every schema change: Room `Migration` + exported schema JSON committed + migration test with a
  fixture DB from previous version (data preserved, counts asserted). `fallbackToDestructiveMigration`
  is **forbidden** in release (allowed only in debug builds, clearly flagged).
- FFI/record schema version independent from DB version; mappers translate. Import accepts current +
  previous major export format; older = plain error with guidance.
- Downgrade (older APK over newer DB): Room must fail safe → designed screen + export-before-wipe
  offer, never crash loop.

### 9.3 Export / import / wipe

- Export: user-initiated only, via Storage Access Framework / share sheet; JSON (full) + CSV
  (history) formats, versioned header, no identifiers beyond what's in entities (§4.2 warning for
  package names). Rust shapes bytes; Kotlin writes file.
- Import: strict parser in Rust (size cap, schema validation, fuzzed), preview screen (counts, date
  range) before merge, merge = insert-ignore by id, never overwrite silently.
- Wipe: one-tap "پاک کردن همه داده‌ها" → clears DB tables, DataStore, cache, widgets state;
  confirmation with exact scope in plain Persian; app returns to onboarding. Tested end-to-end.

---

## 10. Background work, guardian, battery

- Default state: **no background work at all.** Guardian is opt-in with a plain-Persian explanation
  of what it samples, how often, battery cost, and how to stop it. Honesty: if OEM kills it, UI says
  so and offers autostart guidance (Xiaomi/Samsung/Huawei/…), never pretends monitoring is active.
- Two mechanisms, chosen by need: WorkManager periodic (plan thresholds, daily usage snapshot,
  pruning) — deferrable, Doze-friendly; foreground service (only while guardian live-monitoring is
  on) with persistent notification + stop action. Never both for the same job.
- Sampling budget: signal/connectivity check ≤ 1/min idle, backoff when screen off / battery saver /
  low battery; no wakelock held beyond a single sample (< 1 s); no network probe in background except
  explicitly enabled outage check with strict data cap (labelled, counted).
- Notifications: plan thresholds 50/80/90/100 %, predicted-end warning, outage start/end (optional),
  spike alert (optional). Quiet hours respected; each type individually toggleable; notification
  permission asked in context, never at first launch.
- Widgets (plan ring, last ping, quick test) + Quick Settings tile read from Room/DataStore snapshots;
  update via WorkManager/Glance state, not polling. Quick-test from widget opens app to speed screen
  (tests never run invisibly from widget without data-use warning state remembered).
- Battery budget gate: guardian < 0.5 %/day on reference device, measured per `06`/`07`; regression
  = release blocker.

---

## 11. Dependency & toolchain policy (summary; detail `05` §9, `11`, `14`)

- Pin everything: Rust toolchain (`rust-toolchain.toml`), Gradle wrapper, AGP/Kotlin/Compose BOM,
  NDK version, UniFFI version, cargo-ndk version. Lockfiles committed (`Cargo.lock`,
  `gradle.lockfile` where feasible). CI uses `--locked`/`--frozen`.
- Prefer: std > small audited crate > big framework. Every new dependency needs a one-paragraph
  justification in the PR/stage notes: what, why not std/existing, size impact, license, maintenance,
  transitive count. Reject deps that pull analytics/ads/trackers transitively — verify, don't trust.
- Licenses: MIT/Apache-2.0/BSD/ISC only for shipped code; copyleft requires owner decision (ADR).
  `cargo-deny` (licenses + advisories + bans) and Gradle dependency verification in CI.
- Update cadence: monthly dependency review stage/nightly job opens issues; security advisories
  (RustSec, GHSA) triaged within the current stage, fix-first like red CI.
- No dependency may phone home, require an account, or break offline build after first fetch.
  CI caches are an optimization, never a correctness requirement.

---

## 12. Observability without tracking

- **No analytics, no crash-reporting SDK, no remote logging. Ever.** (Product law; architecture has
  no slot for it.)
- Local diagnostics screen (Settings → عیب‌یابی): app/core/FFI versions, device model/Android/ABI,
  permission states, last errors (codes + timestamps), DB size, guardian state, "copy report" button
  that the **user** may paste/share. Report contains no identifiers, no SSID, no package list,
  no history values — asserted by test on the report builder.
- Logging: Rust `log`/`tracing` facade → Kotlin sink → logcat in debug; release builds log warnings+
  with codes only, no PII, no payloads. Log level not remotely changeable (no remote config).
- Crash handling: uncaught exception handler writes a local crash record (stack, versions, last
  screen id) shown next launch with "copy / delete" choices. ANR watchdog in debug/QA builds only.
- Performance self-check: optional in-app "سلامت برنامه" showing cold-start time, frame stats of last
  session, DB size — measured locally, shown locally, never sent.

---

## 13. Failure-mode catalogue (each row = designed state + test)

| Failure | Detection | User sees (fa, plain) | System does |
|---|---|---|---|
| Airplane mode / no network | Connectivity adapter + probe `NoNetwork` | «اینترنت قطع است» + check steps | No retry loop; re-check on connectivity callback |
| Permission denied/revoked | Adapter re-check | Why needed, what still works, settings button | Degraded mode, no nag loop |
| VPN active | `NetworkCapabilities.TRANSPORT_VPN` | «VPN روشن است؛ نتیجه ممکن است فرق کند» | Flag result, continue |
| Captive portal | `NET_CAPABILITY_CAPTIVE_PORTAL` + probe heuristic | «این وای‌فای اول ورود می‌خواهد» | Offer open browser guidance |
| Dual-SIM / SIM switch | Telephony subscription ids (slot only) | Per-SIM plan labels | Rebind plan/usage to slot |
| IPv6-only / NAT64 | Probe connect families | Nothing special (works) or honest error | Happy-eyeballs style fallback |
| DNS hijack suspected | Known-answer checks in `nn-dns` | «پاسخ DNS مشکوک است» + evidence | Label, never accuse certainty |
| Metered Wi-Fi / roaming | Capabilities + telephony | Data-use confirm before test | Default low-data mode |
| Server down/slow | Connect/timeout errors | «سرور تست جواب نمی‌دهد» + switch server | Auto-suggest next server, no silent switch mid-test |
| OEM kills guardian | Heartbeat timestamp stale | «نگهبان پس‌زمینه متوقف شده» + autostart help | WorkManager fallback |
| Low storage | DB write failure | «حافظه گوشی پر است» + wipe/export options | Stop writes, keep reading |
| Clock/Jalali boundary | Date math tests | Correct dates | UTC storage, local display |
| Corrupt DB/import | Integrity check, parser errors | Recovery screen, export-first | No crash loop; quarantine file |
| Native lib load failure | `UnsatisfiedLinkError` catch | «این نسخه با گوشی شما سازگار نیست» + ABI info | Designed screen, diagnostics copy |
| FFI schema mismatch | Version check at init | Update guidance | Refuse measurement, allow history view |

---

## 14. Security architecture (summary; full threat model in `05`)

- Exported components minimized: only launcher activity, tile, widget receivers, notification actions;
  each validates inputs; no exported provider; `android:exported` explicit everywhere.
- No `INTERNET` permission surprises: it is required for tests and explained; `ACCESS_NETWORK_STATE`,
  wifi/telephony/notification/usage permissions each mapped to a feature + education screen (§5.4).
  No location permission unless a feature truly needs it on that Android version, asked in context.
- TLS for throughput servers where available with system trust store; certificate errors = honest
  failure, never trust-all. Cleartext only to explicitly labelled test endpoints if unavoidable,
  scoped in network security config to those hosts, documented in `05`.
- Input validation at every boundary: FFI (§6.3), import parser, deep links, widget intents,
  plan form fields (volume/date ranges), server/resolver ids against allowlist.
- Release hardening: R8 full mode, resource shrinking, no debug flags, `allowBackup` decision
  documented (default: backup of settings only, history excluded or encrypted — decide in `05`,
  test restore), signing per `08`.

---

## 15. Build architecture (summary; detail `08`/`11`/`14`)

- Heavy builds/tests on **GitHub Actions only**; the 2 GB build server never compiles Android/Rust
  release artifacts. Local/server work = docs, prompts, supervision.
- CI pipeline: lint/format → Rust host tests + clippy + audit/deny → UniFFI bindgen → cargo-ndk
  per-ABI `.so` (arm64-v8a primary, armeabi-v7a, x86_64 emulator; x86 only if size allows) →
  Kotlin unit + Compose/screenshot tests → assemble debug + release (unsigned) APK/AAB →
  size/perf budget gates → artifacts (APK, AAB, screenshots, reports, SHA256SUMS).
- 16 KB page-size alignment for 64-bit `.so` (NDK r28+ defaults + explicit linker flag + readelf
  verification in CI) — Play requirement for Android 15+ targets; gate it, don't discover it at upload.
- Reproducibility: pinned toolchain/NDK, locked deps, deterministic flags; release checksums published;
  build provenance notes in release body (commit SHA, toolchain versions).

---

## 16. Decision records & change control

- ADRs in `docs/adr/NNNN-title.md`: context, decision, alternatives, consequences. Required for:
  FFI surface change, new dependency > trivial, storage schema major change, permission addition,
  background-work change, any exception to this document.
- This document changes only with: rationale + affected stages + migration impact, in the same commit
  as the code change it describes. Docs lagging code = stage not done.
- Stage briefs (`docs/stages/`) reference section numbers here; if a brief conflicts with this doc,
  this doc wins and the brief is fixed.

## 17. Architecture acceptance checklist (per stage)

- [ ] New code sits in the correct module (§3.1); no feature→feature, no Kotlin measurement logic.
- [ ] FFI unchanged or ADR + schema version bump + contract tests updated (§6).
- [ ] Errors typed end-to-end; Persian UI state for every new failure (§13).
- [ ] Cancellation + timeout on every new async operation (§6.5).
- [ ] No new permission/dependency/network egress without `05` review.
- [ ] Budgets (`06`) still green; screenshot + unit/property tests added (`07`).
- [ ] `PROGRESS.md` evidence with commit SHA + CI link; docs updated in same commit.

---

## Appendix A — FFI record definitions (field-level contract)

Field rules for every record below: `Option` only where absence is real and UI-designed;
ranges validated in Rust; strings capped (§6.3); enums exhaustive with `Unknown` variant where
future values must not crash old builds; adding a field = minor schema bump + default handling
in Kotlin mapper; removing/renaming = major bump + ADR.

### A.1 `CoreConfig`
| Field | Type | Range / notes |
|---|---|---|
| `logLevel` | enum `Off, Warn, Info, Debug` | Release max `Warn` enforced Kotlin-side |
| `workerThreads` | `u32` | 0 = auto clamp(2,4); else 1–4 |
| `weakPhoneMode` | `bool` | Caps connections/sampler (§10, `06` §9) |
| `dataSaver` | `bool` | Default test mode low-data |

### A.2 `SpeedTestConfig`
| Field | Type | Range / notes |
|---|---|---|
| `serverId` | `String` | Must exist in bundled allowlist |
| `mode` | enum `LowData, Normal, Full` | Byte caps ≈5/25/100 MB enforced in Rust |
| `maxConnections` | `u32` | 1–8; weak/data-saver cap 4 applied in Rust too |
| `phases` | record `{download: bool, upload: bool, loadedLatency: bool}` | At least one true |
| `phaseTimeoutMs` | `u64` | 5 000–60 000 per phase |
| `meteredConfirmed` | `bool` | Kotlin UX gate result; Rust logs code only |

### A.3 `ProgressSnapshot` (callback payload, ≤15 Hz)
`operationId`, `phase` (`SelectingServer, Ping, Download, Upload, Finishing`),
`elapsedMs`, `instantBps`, `bytesSoFar`, `pingMicros?`, `connectionsActive`,
`dataCapBytes`, `partialResult?` (present on cancel-ready steady window).
Kotlin renders gauge/graph from snapshot only; no accumulation logic in UI.

### A.4 `DiagnosisInputs` (snapshot assembled by Kotlin adapters)
`networkKind`, `rsrpDbm?`, `rsrqDb?`, `sinrDb?`, `wifiRssiDbm?`, `wifiChannelCongestionBp?`,
`dnsMedianMicros?`, `dnsHijackSuspected`, `vpnActive`, `captivePortal`, `dataSaverOn`,
`roaming`, `backgroundTopAppBytesLastHour?`, `hourLocal`, `lastSpeedTest?` (summary record),
`pingP50Micros?`, `jitterMicros?`, `lossBp?`. Every `?` absence has a rule-level behaviour:
rule skipped + evidence note «این داده در دسترس نیست», never treated as zero.

### A.5 `PlanStatus` (returned)
`usedBytes`, `remainingBytes`, `usedBp`, `daysElapsed`, `daysRemaining`, `paceBp`
(100 % = exactly on pace), `predictedEndJalali?`, `willRunOutEarly: bool`,
`thresholdsCrossedBp[]`, `nightUsedBytes?`, `confidence` (based on usage-data completeness).
Kotlin schedules notifications from `thresholdsCrossedBp`; Rust never notifies.

## Appendix B — State machines

### B.1 Speed test operation
`Idle → Preparing → Ping → Download → Upload → Finishing → Done`
Any state `→ Cancelling → Cancelled(partial?)`; any state `→ Failed(CoreError)`.
Illegal transitions are bugs: guard in facade (single-operation mutex) + Rust operation struct;
UI buttons enabled/disabled derive from state, never local booleans. Network-kind change during
Download/Upload sets `networkChanged=true`, confidence Low, UI offers re-test; result still saved
flagged, never silently presented as clean.

### B.2 Guardian
`Off → Enabling(permission+education) → Active ⇄ Paused(quietHours|batterySaver|lowBattery)
→ StoppedByOem(detected stale heartbeat) → Active(manual/autostart fix)`.
UI always shows true state + last-sample time; `Active` claim without fresh heartbeat is forbidden.

### B.3 Permission-gated feature
`Unknown → Education → SystemPrompt → Granted | Denied(degraded UI) → SettingsDeepLink → Granted`.
Re-checked on resume; revocation moves Granted → Denied without crash or nag loop (education shown
once per explicit user entry to the feature, not on every app launch).

## Appendix C — Error → UI mapping (canonical; fa strings live in resources)

| CoreError | Title intent (fa) | Primary action |
|---|---|---|
| `Cancelled` | لغو شد (partial labelled) | شروع دوباره |
| `NoNetwork` | اینترنت قطع است | بررسی اتصال / تلاش دوباره |
| `DnsFailure` | پاسخ DNS نیامد | تست DNS / تلاش دوباره |
| `Timeout` | سرور دیر جواب داد | سرور دیگر |
| `ServerUnreachable/Refused` | سرور تست در دسترس نیست | سرور دیگر |
| `CaptivePortalSuspected` | این وای‌فای اول ورود می‌خواهد | راهنمای ورود |
| `Unsupported` | این گوشی این اندازه‌گیری را نمی‌دهد | روش جایگزین با برچسب |
| `RateLimitedLocal` | کمی صبر کنید (حفاظت از حجم) | صبر / حالت کم‌حجم |
| `InvalidInput` | ورودی درست نیست (field-specific) | اصلاح ورودی |
| `Internal` | مشکلی پیش آمد (code shown small) | تلاش دوباره / گزارش محلی |

Every row: en + ru equivalents, TalkBack announcement, retry does not duplicate side effects,
error screen never blocks navigation to other features.
