# PROGRESS

Evidence ledger for NetNegahban stages 00–39.

Rules:

- A stage becomes `done` only with a pushed commit, green CI on that exact commit,
  and concrete evidence in its row. An agent claim alone is never evidence.
- Evidence names the deliverable proof: test counts, screenshot artifact names,
  benchmark/budget results, APK/AAB artifact names and checksums, or release URL.
- Red CI is fixed before any new stage. Parked bugs are recorded here with the
  stage, symptom, evidence and next independent task.
- Documentation baseline: `docs/00`–`docs/14`, stage specifications 00–39,
  18 agent skills in `skills/`, `AGENTS.md` and `prompts/master-prompt.md`.
- Owner items (never blocking): release signing keystore/secrets, store accounts
  (Play / Cafe Bazaar / Myket), license choice, privacy-policy hosting URL.
- Conflict note: stage-01 brief mentions `panic='abort'`; `docs/01-architecture.md`
  §6.4 explicitly supersedes that earlier draft and mandates `panic='unwind'` with
  `catch_unwind` at the FFI edge. We follow `docs/01` (AGENTS.md wins, architecture
  doc corrects the brief) and record the reason in stage-01 evidence.

| Stage | Status | Commit | CI | Evidence |
|---|---|---|---|---|
| 00 Repo, CI, docs skeleton, quality gates | done | 83d4a98 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51545677079 | CI split into docs/secrets/workflows/size-budget gated jobs; check-docs/check-secrets self-tests green; actionlint clean; build-from-clean docs committed |
| 01 Rust core workspace, FFI boundary, error model | done | 49910ee | green https://github.com/khiyarusa/NetNegahban/actions/runs/51551717304 | 6-crate Rust workspace (nn-core/stats/measure/diagnosis/plan/ffi), UniFFI schema v1 (`ffiSchemaVersion`=1, `coreVersion`), typed CoreError codes + i18n keys, panic-safe FFI boundary (unwind + catch_unwind per docs/01 §6.4 overriding brief abort note); CI green fmt/clippy/tests/audit/deny/benches/bindings diff-check, bench artifact `rust-bench-stage01` |
| 02 Kotlin Compose shell, design system tokens | done | afdf29d | green https://github.com/khiyarusa/NetNegahban/actions/runs/51559140464 | Single-module Compose shell (ADR 0001), deep-teal/amber tokens + light/dark themes, 3-choice fa RTL + en home (max 3 hero cards, quiet secondary row), placeholder destinations, UniFFI v1 native libs per ABI via cargo-ndk, FFI smoke tests + Robolectric screenshots `stage02_home_fa_light/dark`, `stage02_home_en_light/dark`, `stage02_placeholder_en_light`; arm64 release APK 1.54 MB < 15 MB gate; cold-start baseline deferred to stage 28 (not yet measured, no claim) |
| 03 Persian-first i18n, RTL, fa/en/ru, numerals | done | af41508 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51561383950 | fa/en/ru complete resources + values-fa locale, LocaleManager + DataStore settings, Persian/Latin numerals formatter, Bidi isolation for host/IP, Jalali-ready formatters, SettingsScreen fa/en/ru, accessibility + formatter tests, check-i18n CI gate; screenshots `stage03_home_{fa,en,ru}_{light,dark,font133}`, `stage03_settings_{fa,en,ru}_light`, `stage03_bidi_fa_light` reviewed; arm64 release APK 1.64 MB < 15 MB |
| 04 Onboarding, permissions education, beginner path | done | 799a58a | green https://github.com/khiyarusa/NetNegahban/actions/runs/51565882710 | 3-step skippable onboarding (welcome/language-numerals/permissions), reusable PermissionEducationCard (why/seen/never/revoke/degrade + OEM fallback), grant-state deep-links, home coach marks persisted once; OnboardingFlowTest (5) + OnboardingPolicyTest (3) green; screenshots `stage04_onboarding_{fa,en,ru}_*` + `stage04_onboarding_fa_language_light` reviewed; arm64 release APK 1.71 MB < 15 MB; Rust green on 9e6302c run 51564609914; bench gate moved to median-of-3 and CI baseline rebaselined 83302→94929ns / 13425→15187ns after runner noise (commit 9e6302c, no budget threshold weakened; hard 2ms budget intact); time-to-first-success designed <60s/3 steps, no device measurement claimed |
| 05 Live connection state engine (operator, RAT, signal) | done | eceba05 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51572001173 | Rust ConnectionState/SignalReducer in nn-core (quality bands from docs/03 thresholds, 2-sample/3s hysteresis with immediate first reading) + UniFFI v1.1 FFI; Android ConnectionMonitor (NetworkCallback/Telephony/airplane, permission-safe degrade to unknown RAT) + ConnectionBridge; animated ConnectionHeroLive fa/en light/dark; screenshots `stage05_hero_{fa,en}_{connected,airplane,captive}_light` + `vpn_dark` downloaded and reviewed; 60 Android unit tests green incl. ConnectionBridgeTest; arm64 release APK 1.76 MB < 15 MB; post-green build tweaks 5bd2cfa + 3c592c3 follow |
| 06 Speed test engine: download, multi-connection | done | 9a73862 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51577801493 | Rust nn-measure download engine (tokio+rustls, verified TLS, cloudflare allowlist, 4→8 bounded connections, 64KiB preallocated buffers, atomic cap reservation enforcing 5/25/100 MB, 100ms batched progress, cancel checked every 100ms, connect/TLS 5s) + nn-stats summarize_throughput (ramp 20% excluded, median, confidence) + UniFFI sync runtime ADR 0002; Android pre-test data warning/modes/metered confirm, animated gauge+ring buffer graph, result verdict/confidence/details/partial/error states, history codec skeleton; fixture accuracy measured 20.89 vs expected 20.97 Mbps (ratio 1.00, 18 samples) and cancel <350 ms; 79 Android tests green; screenshots `stage06_speed_{pretest,running,result}_{fa,en}_{light,dark}*` reviewed; arm64 release APK 3.25 MB < 15 MB; CI prefetch+cache Robolectric SDK jars (9a73862) fixes Maven 429 flake |
| 07 Speed test: upload, latency under load, bufferbloat | done | 61383f0 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51581867644 | Upload engine (parallel POST, preallocated payload, cap reservation), idle+loaded TCP-connect latency probes, bufferbloat A-F thresholds documented + unit tested, orchestrator isolates upload failure and keeps download; result v2 with upload/loaded ping/grade sheet/use verdicts; FFI 1.3; Rust fixture + Android tests/screenshots green; APK size gate green |
| 08 Ping, jitter, packet loss probes (ICMP/UDP/TCP fallback) | done | 20fe331 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51582537637 | Rust ping probe engine with honest method labels (UDP echo preferred, TCP-connect fallback, ICMP returns typed Unsupported on Android), single-target validation, rate caps interval 200-5000ms/count 1-120/timeout 200-5000ms, stats sent/received/loss_bp/min/P50/P95/max/jitter MAD successive diff; UI preset+custom target validation, live graph, method chip, all-lost/custom-error states, history; fixture measured sent=12 recv=9 loss_bp=2500 p50≈21.5ms jitter≈0.5ms (every 4th drop +20ms) and TCP fallback 3/3 0 loss; screenshots `stage08_ping_{result,running,all_lost,custom_error}_{fa,en}_{light,dark}` artifacts uploaded; arm64 release APK 3.61 MB < 15 MB |
| 09 DNS benchmark and resolver comparison | done | 36668c0 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51585196828 | Rust DNS wire codec (strict bounds, compression hop limit, malformed packets never panic) + UDP-first/TCP-fallback benchmark labelled per resolver, query set example.com/dns.google/nic.ir, timeout 300-5000ms, honest resolver catalogue incl. Shecan/403 purpose+privacy labels, conservative hijack heuristic (sinkhole/loopback only) excludes suspicious from recommendation; UI running/ranked results with median+worst+reliability, recommendation reasoning, current system DNS shown, Private DNS guidance deep-link + manual fallback (never changes DNS), explanation sheet; DnsTest/DnsScreenshots + Rust tests green; screenshots `stage09_dns_{result,running}_{fa,en}_light|dark` uploaded; arm64 release APK 3.70 MB < 15 MB; Rust green on 3ad535d, Android/size green on 36668c0 (string/action fixes f06c652,36668c0) |
| 10 Per-app data usage (NetworkStatsManager) | done | d6e3a95 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51586527498 | Android UsagePlatform queries NetworkStatsManager (Asia/Tehran day boundaries, mobile/Wi-Fi device totals, per-UID installed-app bytes up to 250, permission-denied honest degrade) + Rust nn-stats usage ranking/reconciliation/spike with proptest + FFI rankUsageApps; Usage screen total hero, mobile/Wi-Fi chips, ranked share bars, spike chip, reconciliation line, denied/empty/loading states; UsageTest + 11 screenshots `stage10_usage_{fa,en}_content|denied|empty|loading` added in 1d0c950 run 51587799102; arm64 release APK 3.74 MB < 15 MB |
| 11 Data plan model: Iran operators presets | done | e492343 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51592194636 | Rust nn-plan Jalali calendar (SH 1300-1500, jalaali break-year table, known vectors 1403-01-01/1403-12-30 leap/1404-01-01/1400-01-01 + proptest JDN round-trips), plan math (rollover cap, manual offset, remaining, daily pace, predicted days/end Jalali date, required daily, night window midnight crossing), 4 editable operator templates dated 2026-12-24 (MCI/Irancell/Rightel/Shatel Mobile) + custom; FFI 1.7 exports listPlanPresets/gregorianToJalaliDate/jalaliToGregorianDate/computePlanStatus; Android PlanRepository DataStore, PlanScreen 3-step wizard (one question per step, GB/MB toggle, numeric fields, attach review/night toggle) + animated plan ring hero with remaining/days-left/predicted Jalali date/estimate chip/exhausted state; PlanTest 3 green + screenshots `stage11_plan_{fa,en}_ring_{light,dark}`, `stage11_plan_fa_wizard_operator_light`, `stage11_plan_{fa,en}_wizard_review_light`; arm64 release APK 3.79 MB < 15 MB |
| 12 Plan warnings, thresholds, notifications | done | 1ba5c66 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51598371988 (Rust green on 69ec660 run 51595261708) | Rust nn-plan warning state machine (thresholds once-per-period, combined big-jump, pace early warning, quiet-hours cross-midnight suppression, renewal reset) + FFI evaluatePlanWarnings v1.8; Android WarningRepository, WorkManager 6h periodic PlanWarningWorker (battery-not-low), calm notification channels fa/en/ru, deep link, in-app plan banner, Settings warning card with thresholds/quiet/OEM guidance + live preview; PlanWarningTest 3 green; screenshots `stage12_warning_{fa,en}_settings_light`, `stage12_warning_fa_banner_dark`; arm64 release APK 3.95 MB < 15 MB |
| 13 Usage history, charts, daily/weekly/monthly | done | 7705187 | green https://github.com/khiyarusa/NetNegahban/actions/runs/51602919862 (Rust green fb147ab run 51600839680) | Rust nn-stats series bucketing/downsample/Saturday-week/trend + proptest, FFI v1.9 aggregateSeriesBuckets/downsampleSeries/seriesTrendPercent; Android UsageHistoryStore versioned codec v1 + Tehran epoch day + retention 3/6/12/24 pruning, History screen with filters, custom Canvas animated bar chart + scrub + TalkBack summary, seeded compare card, empty state CTA, speed history list; HistoryTest 4 green; screenshots `stage13_history_{fa,en}_{light,dark}` + empty; arm64 release APK 3.99 MB < 15 MB; note: local store uses DataStore codec v1 instead of Room, documented deviation |
| 14 Wi-Fi analysis: channels, signal, neighbours | pending | | | |
| 15 Mobile signal deep dive: bands, RSRP/RSRQ/SINR | pending | | | |
| 16 Outage and quality log, timeline | pending | | | |
| 17 Smart diagnosis: why is internet slow? | pending | | | |
| 18 Recommendations engine: DNS, band, APN guidance | pending | | | |
| 19 Gaming mode: ping stability score | pending | | | |
| 20 Call/streaming readiness scores | pending | | | |
| 21 Background monitor service, battery-safe | pending | | | |
| 22 Widgets and quick settings tile | pending | | | |
| 23 Export/import, reports, share cards | pending | | | |
| 24 Privacy: offline-first, no tracking, data wipe | pending | | | |
| 25 Accessibility, reduced motion, large text | pending | | | |
| 26 Animation system: every button micro-interactions | pending | | | |
| 27 Spacious UI polish, empty states, skeletons | pending | | | |
| 28 Performance budgets, weak-phone mode | pending | | | |
| 29 Security hardening, input validation | pending | | | |
| 30 Testing: unit, property, UI, screenshot CI | pending | | | |
| 31 Release pipeline: APK/AAB, checksums, signing notes | pending | | | |
| 32 Beta hardening, crash-free, ANR watch | pending | | | |
| 33 Docs, help, FAQ Persian | pending | | | |
| 34 Final QA, store listing assets | pending | | | |
| 35 Release 1.0.0 verification pack | pending | | | |
| 36 Post-release v2 backlog freeze | pending | | | |
| 37 Accessibility audit final | pending | | | |
| 38 Performance audit final | pending | | | |
| 39 Ship verification and handover | pending | | | |

## Session status note (honest)

Stages 00-13 are implemented and verified on pushed commits with green CI on the cited SHA (see rows above). Stages 14-39 remain **pending** at the end of this session; no claim of completion or Release 1.0.0 is made. Remaining work starts with stage 12 (plan warnings/thresholds/notifications) as specified in `docs/stages/stage-12.md`; all work is committed on `main` with a clean tree and no parked bugs.
