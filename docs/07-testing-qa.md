# 07 — Testing & QA — NetNegahban (نگهبان اینترنت)

> Status: **normative**. "Done" means verified in the real artifact (actual UI, actual APK, actual
> flow), never the agent's claim, a document, or green CI alone. Heavy jobs run on GitHub Actions;
> the 2 GB build server never runs Android/Rust release builds or emulator suites.
> Companions: `01` §13 failure catalogue, `06` budgets, `14` stage discipline.

---

## 1. Test strategy (pyramid, shaped for this app)

```
        Manual device QA (weak phone, fa-RTL, real operators)     ← release gate
      Macrobenchmark + Baseline Profile + Perfetto                ← nightly/release
    Instrumented UI journeys (emulator) + screenshot matrix       ← CI
  Compose UI tests · Room migration tests · FFI contract tests    ← CI
Kotlin unit tests · Rust unit + property + fuzz (nightly)         ← every PR
```

Principles:

- Test behaviour and contracts, not implementation trivia. A test that breaks on every refactor
  without catching bugs gets rewritten or deleted (with reason).
- Deterministic core = exhaustive host tests. Android surface = fakes + journeys. Network = local
  fake servers, never the public internet in CI (flaky, slow, dishonest).
- Every bug fix lands with a regression test that fails before the fix. Every stage lands with tests
  for its acceptance criteria — "tested manually" is not evidence.
- Coverage targets (guidance, not vanity): Rust domain/stats/diagnosis/plans ≥ 90 % line;
  Kotlin ViewModels/repositories ≥ 80 %; UI via screenshot + journey coverage of every screen/state.
  Coverage drop > 2 % in a stage needs explanation in `PROGRESS.md`.

## 2. Rust testing

### 2.1 Unit tests (every PR, host)
- Per crate: `nn-domain` (Jalali conversion incl. leap years/month boundaries, unit arithmetic,
  overflow), `nn-stats` (percentile definitions, jitter, loss, ring buffer wrap, downsampling),
  `nn-diagnosis` (each rule fires/doesn't fire, ordering, confidence), `nn-plans` (pace, thresholds,
  night quota, rollover, multi-SIM), `nn-dns` (encode/decode golden packets, malformed inputs),
  `nn-throughput`/`nn-probe` logic against fake sockets/clock.
- Time and randomness injected (`Clock`, seeded RNG) — no `sleep`-based tests, no wall-clock flakes.
  Async tests on Tokio test runtime with paused time where possible.
- Table-driven tests for diagnosis/plans: inputs → expected ranked causes/status, readable by Amin.

### 2.2 Property tests (`proptest`, every PR for pure crates)
- Jalali ↔ epoch round-trip over 1300–1500 SH range; monotonicity.
- Statistics: percentile within [min,max], median of shuffled = median, jitter ≥ 0, loss ∈ [0,100 %].
- Plan math: used+remaining = volume (with rollover rules), predicted end monotonic in usage rate,
  thresholds fire once in order.
- Aggregation: bucket sums = total, no record lost/duplicated, ordering stable.
- Import/export round-trip: shape → parse = identity for valid records; arbitrary bytes never panic.
- Diagnosis: output causes always sorted, confidences valid, evidence codes known.

### 2.3 Fuzzing (nightly + on parser change)
Targets: DNS packet parser, import parser, Jalali parser (if text input), FFI record validation.
`cargo-fuzz` (libFuzzer) on CI nightly, corpus committed under `core/fuzz/corpus`, crashes become
regression tests + fix-first. Minimum nightly budget 10 min/target or OSS-Fuzz-style rotation;
document actual run time honestly.

### 2.4 Benchmarks (criterion)
Tracked benches per `06` §2.6: stats, diagnosis, plans, aggregation, DNS parse, export shaping.
CI bench job stores baseline, fails > 10 % regression (median, re-run once for noise). Benches use
realistic data sizes (10 k samples, 50 k records), `black_box`, no I/O.

### 2.5 Static checks
`cargo fmt --check`, `clippy --all-targets -- -D warnings` (pedantic subset agreed in workspace
lints: no `unwrap`/`expect`/`panic` in library code, no unchecked indexing in parsers),
`cargo-audit`, `cargo-deny`, `cargo test --locked`, doc tests. `unsafe` forbidden except FFI glue
with `// SAFETY:` justification + review; `#![forbid(unsafe_code)]` in pure crates.

## 3. Kotlin unit tests (every PR)

- ViewModels: state transitions for loading/empty/content/error/permission, intent handling,
  cancellation, one-shot effects not re-firing. Turbine for Flow assertions.
- Repositories/mappers: Room entity ↔ domain ↔ FFI record mapping, error mapping to `UiError`
  (every `CoreError` variant has Persian title/action — test enumerates variants).
- Formatters: Persian numerals, byte/bps/ms formatting, Jalali display, bidi isolation for
  LTR islands (USSD, URLs), large-font-safe truncation.
- Platform adapters behind fakes: permission denied/revoked, empty scan, dual-SIM, VPN flag.
- Guardian/notification logic: threshold crossing fires once, quiet hours, dedupe after reboot.
- Report builder: forbidden fields absent (`05` §10); export preview counts match.
- Test doubles: hand-written fakes preferred; mocking library only where fakes are impractical.
  No test may touch real network, real clock (inject), or real filesystem outside temp dirs.

## 4. FFI contract tests (every PR; the boundary is guilty until proven innocent)

- Host-side: Rust tests over the exact record/enum shapes exported; schema-version constant asserted.
- Android instrumented (emulator): load `.so`, `init_core`, call every pure function with golden
  inputs, run ping/DNS against local fake server, start + cancel speed test asserting `Cancelled`
  ≤ 300 ms and sockets closed, double-cancel/cancel-after-complete no-ops, progress callback rate
  ≤ 15 Hz and monotonic phases, invalid inputs → typed errors (never crash), concurrent-start
  rejection, callback throwing in Kotlin does not crash Rust.
- ABI matrix: arm64 + x86_64 emulator in CI; armv7 compile + size check (emulator optional).
  16 KB alignment verified by `llvm-readelf` on 64-bit `.so` (`11` §6).
- UniFFI version skew test: bindgen version == runtime version asserted in CI script.

## 5. Android instrumented & UI tests (CI emulator)

Journeys (Compose testing, semantics-based, fa locale default + en spot-check):

1. First launch → onboarding (≤ 3 steps) → home with 3 choices → speed screen (no test run).
2. Speed test against fake/local server: start, progress animates, cancel mid-test, partial labelled;
   complete run → result cards + scores + history entry.
3. Permission flows: usage access education → deny → degraded mode; notifications deny → banners;
   Wi-Fi location deny → reduced Wi-Fi screen. No dead ends, back always works.
4. Plan creation (each operator preset + custom, Jalali dates) → status ring → threshold notification
   logic (fake clock/usage).
5. Diagnosis wizard with seeded inputs → ranked causes → fix steps expand.
6. History: seed 100 results → scroll, filter, compare, export preview, delete, wipe → onboarding.
7. Rotation + process-death recreation mid-flow (speed screen, plan form) without duplicate test.
8. Airplane mode / no-network state; VPN-flag state (fake adapter); captive-portal state.
9. Accessibility: TalkBack semantics present (content descriptions fa), touch targets ≥ 48 dp
   (assert via semantics bounds where feasible), large font (1.3×) no clipped hero metrics,
   reduced-motion setting disables springs.
10. Widgets/tile: render snapshot, tap opens correct screen, no test auto-starts.

Flake policy: quarantine is forbidden as a permanent state. Flaky test = bug: fix, or disable with
issue + owner-visible note + expiry stage. CI retries: max 1 automatic retry for emulator infra
failures, reported transparently; test-logic failures never auto-retried into green.

## 6. Screenshot tests (visual QA law)

- Tool: Paparazzi or Roborazzi (host-side, fast) for component/screen states; emulator screenshots
  for full journeys as CI artifacts. Decide stage 02/30; one tool, consistently.
- Matrix per screen: fa-RTL (primary), en-LTR, ru-LTR spot; light + dark; font scale 1.0 + 1.3;
  states: loading (skeleton), empty, content, error, permission-denied, weak-phone mode.
  Home/speed/usage/diagnosis get the full matrix; secondary screens fa+en light/dark minimum.
- Golden images committed; CI diff fails on change; updating goldens requires human/agent visual
  review of the diff artifact — blind `record` to make CI green is a golden-rule violation.
- Every UI stage uploads screenshot artifacts; `PROGRESS.md` links them. Amin judges beauty from
  real screenshots, not descriptions. Crowded/dry/cluttered = fail even if tests pass.
- Animation QA: screenshot at rest + short screen-record/GIF artifact for new animations in stage
  evidence (emulator recording), reduced-motion variant included.

## 7. Performance & size QA (gates in `06`)

- Macrobenchmark: cold/warm startup, home→speed journey frame timing, history scroll; Baseline
  Profile Require mode; results JSON artifact + summary table in `PROGRESS.md`.
- Microbenchmark (AndroidX) only where Kotlin hot code exists (formatters, row mapping) — Rust
  criterion is primary.
- Perfetto trace capture for startup + speed-test journeys per release; main-thread blocks reviewed.
- Size script: APK/AAB/`.so`/DEX/font sizes vs budgets, delta vs previous stage, posted in CI summary.
- LeakCanary in QA build journeys; StrictMode in debug (disk/network on main = fail in tests).

## 8. Device & environment matrix

| Dimension | Values to cover |
|---|---|
| Android | minSdk (decide stage 00; recommend 26/27 for weak-phone reach vs API cost — ADR), 29, 31, 33, 34, 35, latest |
| ABI | arm64-v8a (primary), armeabi-v7a, x86_64 (emulator) |
| RAM | 2 GB weak, 4 GB, 8 GB |
| OEM skins | Samsung One UI, Xiaomi MIUI/HyperOS, Huawei (no GMS variant awareness), stock Pixel |
| Network | Wi-Fi 2.4/5 GHz, 4G, 5G, 3G fallback, airplane, captive portal, VPN on, IPv6-only, metered, roaming |
| SIM | none, single, dual (each operator preset), default-data switch |
| Locale | fa-RTL primary, en, ru; Persian numerals on/off; Jalali boundaries |
| Accessibility | TalkBack, large font, reduced motion, dark/light, high contrast check |
| Battery | saver on, low battery, Doze, OEM autostart off |

CI covers emulator subset every PR; nightly rotates API levels; release checklist covers real-device
rows. Uncovered rows are listed honestly in release notes/`PROGRESS.md`, never implied covered.

## 9. CI pipeline (GitHub Actions; detail `14`)

```
PR / push:
  lint-format (rustfmt, clippy, ktlint, detekt, Android lint)
  rust-host (unit+property, audit, deny) ─┐
  bindgen + cargo-ndk (arm64, armv7, x86_64) + alignment/size checks
  kotlin-unit + screenshot (host)
  assemble debug + release-unsigned, size gates
  instrumented journeys (emulator API 34) + FFI contract
  criterion benches (regression gate)
Nightly:
  fuzz targets, macrobenchmark + baseline profile verify, API-level rotation,
  dependency update report, full screenshot matrix
Release (tag):
  all above + signed/unsigned artifacts per 08, checksums, SBOM, changelog, release notes
```

- Cache Gradle/Cargo/NDK sensibly; cache miss must still pass (correctness ≠ cache).
- Concurrency: cancel superseded PR runs; never cancel release runs. Timeouts on every job.
- Artifacts retained: APK/AAB, screenshots, test reports, bench JSON, size report (retention set
  explicitly; release artifacts permanent via GitHub Release).
- Red CI protocol: read real log, fix first in same run/stage, never weaken tests/thresholds
  silently, never merge/push next stage over red (`AGENTS.md` #7–8).

## 10. Manual QA (release + UI stages)

Checklist on real weak device, fa-RTL, real SIM/Wi-Fi:
first-success < 60 s without help (watch a non-technical user if possible); speed test vs known-good
reference (label differences honestly); plan warning timing; guardian overnight battery; OEM kill
behaviour; TalkBack pass on home/speed/usage; large-font pass; dark/light; rotation; incoming call
during test; network switch mid-test; low-storage behaviour. Record device/Android/SHA/results in
`PROGRESS.md`. Bugs found manually become automated tests where feasible.

## 11. Test data & fake servers

- Local fake throughput/ping/DNS servers in test code (Rust/Kotlin) with controllable rate, latency,
  loss, failure modes; deterministic seeds. No CI dependence on public speed-test servers.
- Fixture DBs for migration tests per schema version; golden export/import files (valid + corrupt).
- Seeded history generator for 1 k/50 k record performance tests; Persian text fixtures incl.
  ZWNJ, mixed bidi, long operator names, huge numbers.

## 12. QA acceptance checklist (per stage)

- [ ] Acceptance criteria each mapped to a test or screenshot artifact.
- [ ] New failure modes have designed-state tests (`01` §13).
- [ ] Screenshot matrix updated + diffs visually reviewed.
- [ ] Perf/size gates green; numbers in `PROGRESS.md`.
- [ ] No flaky/quarantined test added; coverage not silently dropped.
- [ ] CI green on the pushed commit; evidence linked. Claim without artifact = not done.

---

## 13. Stage 30 test pyramid map and gap decisions

| Layer | Location | What it protects | CI job |
|---|---|---|---|
| Rust unit + property | `core/crates/*` (`cargo test --workspace`) | Jalali/plan math, stats, diagnosis rules, DNS codec, export/import bounds, FFI panic boundary | `rust` |
| Rust fixture probes | `core/crates/nn-measure/tests/*` | throughput/ping against local fake servers only, real caps/cancel | `rust` |
| Rust micro-budgets | `core/benches-baseline.json` + `check-bench.sh` | `median_10k` <=2ms hard + <=10% regression median-of-3 | `rust` |
| Kotlin unit/repository/FFI host | `android/app/src/test/**` | policies, stores, codecs, FFI host smoke, fabricated failures, gap tests | `android` |
| Screenshot matrix | Robolectric software PNGs in `build/screenshots` | fa RTL/en/ru, light/dark, 1.3x/2x font, weak mode, empty/error/loading, crash/help/about | `android` artifact `android-screenshots` |
| Security gates | `scripts/ci/check-security.sh`, OSV script, APK secret scan | TLS bypass, exported allowlist, backup rules, dependency advisories, packaged secrets | `security`, `size-budget` |
| Instrumented smoke | `android/app/src/androidTest/**` on API 26/30/34 + weak 1536 MB profile (API 24 emulator image failed to boot on hosted runner; minSdk 24 remains compile/unit-tested and is a physical-device QA row) | real `.so` load per ABI, Persian RTL cold start, home 3 choices, emulator proxy launch/PSS log | `emulator` matrix |
| Manual/device QA | stage 34/35 checklists | real weak phone, TalkBack, operator SIM/Wi-Fi, OEM battery, guardian overnight | owner/release checklist (not CI) |

**Gaps listed honestly (not implied covered):** real weak-device frame timing, TalkBack speech
quality in Persian and OEM battery killers require physical device QA; CI emulator numbers are
relative proxies, labelled as emulator in `PROGRESS.md`. Coverage-percentage gates are not used;
module risk coverage above is the acceptance bar.

**Flaky policy:** `scripts/ci/quarantine.json` starts empty and is checked by
`scripts/ci/check-quarantine.sh`; any quarantine entry must name the test, issue link, reason and
an expiry date, and expired entries fail CI. Assertions are never auto-retried; emulator infra
boot retries are handled by the emulator action and reported in logs.

**CI time budget (target wall time <= 20 min on main):** observed on stage-30 green run
51690771292 (commit 6381ee2): docs/secrets/workflows/security ~10 s, Rust job 1m25s, Android
lint/unit/screenshots/build 3m18s, size-budget ~10 s, emulator matrix (4 jobs in parallel, API
26/30/34 + weak 1536 MB) ~2m30s incl. ~35-40 s boot each; total wall time ~6m from workflow start
to last emulator. Assertions never auto-retried; emulator boot retries are handled by the action
and visible in logs.

## Appendix A — CI job specifications (implement exactly; tune only with evidence)

| Job | Runner | Steps (summary) | Artifacts | Timeout |
|---|---|---|---|---|
| `lint` | ubuntu | rustfmt/clippy, ktlint, detekt, Android lint | lint reports | 15 min |
| `rust-host` | ubuntu | `cargo test --locked`, property tests, audit, deny | test log | 20 min |
| `native` | ubuntu | bindgen (unstripped host lib), cargo-ndk arm64/armv7/x86_64, readelf alignment, symbol allowlist, `.so` sizes | jniLibs, size report | 30 min |
| `kotlin-unit-screenshot` | ubuntu | unit tests, Paparazzi/Roborazzi verify | reports, diff images on fail | 25 min |
| `assemble` | ubuntu | debug + release-unsigned APK/AAB, R8, size gates vs `06` | APK/AAB, mapping (private), size table | 30 min |
| `instrumented` | ubuntu + emulator API 34 | journeys §5, FFI contract §4, migration tests | test report, screenshots, logcat on fail | 45 min |
| `bench` | ubuntu | criterion vs baseline, >10 % gate | bench JSON + summary | 25 min |
| `nightly-fuzz` | ubuntu (schedule) | cargo-fuzz targets, corpus update PR if new inputs | crash inputs if any | 60 min |
| `nightly-perf` | ubuntu + emulator | macrobenchmark, baseline-profile Require, API rotation | perf JSON, traces | 60 min |
| `release` | ubuntu (tag) | `08` §3 pipeline | GitHub Release assets | 90 min |

Job rules: `permissions` minimal per job; actions pinned by SHA; caches keyed on lockfiles;
`concurrency` cancels superseded PR runs only; every job uploads logs on failure; a job that
cannot run (infra) is reported as not-run, never green-by-absence.

## Appendix B — Screenshot matrix (minimum per screen)

Screens: onboarding, home, speed (idle/running/result/error), usage, plan-create, plan-status,
diagnosis (input/result), wifi, signal, dns, history, settings, privacy, diagnostics, about,
widgets. Variants: fa light, fa dark, en light, ru light (spot), fa font-1.3, fa weak-mode,
empty, error, permission-denied where applicable. Naming:
`<screen>_<state>_<locale>_<theme>_<fontscale>.png`. Golden update requires viewing diff artifact;
`PROGRESS.md` for UI stages links the artifact set, Amin judges from real images.

## Appendix C — Fake server specification (test infrastructure)

Throughput fake: configurable rate limit, ramp profile, stall/drop injection, byte counting
assertable, HTTP + HTTPS (test CA) modes. Ping fake: UDP echo with delay/loss/jitter injection,
TCP accept delay. DNS fake: correct answers, NXDOMAIN, timeout, malformed, hijack-style wrong
answer. All deterministic with seed; all localhost/emulator-host only; contract tests assert
client behaviour against each fault mode. Real public servers are manual-QA only, labelled.
