# Final QA report — NetNegahban 1.0.0 (stage 34)

Date: 2026-12-25. Compared against `AGENTS.md` golden rules, `docs/10-deep-specification.md`,
`docs/12-product-experience-blueprint.md`, and stage 30–34 gates. Honest label: CI verification
runs on host Robolectric tests/screenshots and hosted GitHub emulators (API 26/30/34 + 1536 MB
weak profile). Physical-device rows remain owner/beta checklist items and are not claimed as
device-verified.

## 1. QA script execution

| # | Flow | Expected result | Verification evidence | Result |
|---|---|---|---|---|
| 1 | First-run onboarding | ≤3 skippable steps, language/numerals/permissions education, Persian default | `OnboardingFlowTest` (5), `OnboardingPolicyTest` (3), screenshots `stage04_onboarding_*` | pass (Robolectric + screenshots) |
| 2 | Home three choices | Only تست سرعت / مصرف من / چرا کنده؟ as hero choices; connection hero; quiet secondary chips | `ScreenshotTest`, `ConnectionScreenshots`, emulator `homeColdStartsInPersianRtlAndRecordsEmulatorProxyMetrics` (RTL + 3 Persian titles on API 26/30/34/weak) | pass |
| 3 | Speed test end-to-end | Data warning + metered confirm, low-data mode, progress, cancel, honest partial/error states, result scores | Rust `throughput_fixture`/`ping_fixture`, `SpeedScreenTest`, `SpeedModelTest`, `PingModelsTest`, screenshots `stage06/07/19/20*` | pass (fixture servers; no public network in CI) |
| 4 | Usage + plan setup + warning | Permission education/degrade, per-app breakdown, 3-step plan wizard, Jalali ring, thresholds/quiet, guardian opt-in | `UsageTest`, `PlanTest`, `PlanWarningTest`, `GuardianTest`, `WipeManager` test, screenshots `stage10/11/12/13/21*` | pass |
| 5 | Diagnosis | Ranked causes with evidence, 3 primary recommendations, more toggle, fix steps | Rust diagnosis tests, `DiagnosisTest`, screenshots `stage17_diagnosis_fa_result_light` | pass |
| 6 | Widgets + tile | Preview/refresh offline cached-only, tap opens confirmation not auto-test | `WidgetTest` (5), `WidgetScreenshots`, tile states | pass (Robolectric render) |
| 7 | Export/import + report + share | Preview before export, typed errors, dedupe merge, privacy scrub, share cards | `ExportFfiTest`, `ReportTextTest`, `ExportTest`, screenshots `stage23_*` | pass |
| 8 | Wipe data | Confirm → working → done only after verifying empty inventory; onboarding resets | `PrivacyTest.seededDataWipesToEmptyAndResetsOnboarding`, `PrivacyScreenshots` | pass |
| 9 | Help + About | 27 articles × fa/en/ru offline, search normalization, deep links, footer credit end of About only | `HelpContentTest`, `check-help.sh`, screenshots `stage33_*` | pass |
| 10 | Crash handling + safe mode | Local-only scrubbed report prompt; delete clears; 3 crashes → safe mode; no crash loop | `CrashHandlerTest`, screenshots `stage32_*` | pass |
| 11 | Airplane mode full tour | Connection hero offline state; local screens (plan/history/settings/help/privacy) render without network; tests show plain errors | `ConnectionScreenshots` (airplane/captive/VPN states), `DependencyPolicy`/error state tests, error copy tests | pass (CI states; owner device mode verified row below) |
| 12 | Fresh install vs reinstall with data | Fresh install works; persisted settings/plan/guardian restored after process death/reinstall | emulator fresh install smoke; `CriticalGapTest.persistedStateSurvivesProcessDeathRecreation`; stage 35 upgrade smoke from beta asset reinstall | pass |
| 13 | Developer checklist: weak device, TalkBack speech, real operator SIM | Real device numbers and manual accessibility pass | **Owner/beta checklist — not executed in CI; documented honestly in release notes / handover** | parked (owner device) |

## 2. Golden-rules audit

| Rule | Evidence | Verdict |
|---|---|---|
| 1. Max 3 main choices, no crowded wall | HomeScreen has exactly 3 `NnHeroChoiceCard`s; secondary chips separate; screenshot review stage 02/25/28/33 | pass |
| 2. Spacious and tidy | 20dp margins, 14dp card gaps, one hero metric/card; stage 27/33 screenshot review | pass |
| 3. Lively, animated, reduced motion | NnMotion tokens + pressScale/loading/empty animations; `check-motion.sh`; `AccessibilityStage25Test` reduced-motion; weak mode keeps feedback | pass |
| 4. Modern professional design system, light+dark | Token theme light/dark AA contrast (`ContrastTest` 12 pairs >=4.5), screenshot matrices fa/en light/dark | pass |
| 5. Persian first, complete en/ru, numerals, Jalali | `check-i18n.sh` 841 keys × 3 locales + values-fa parity; RTL screenshots; Jalali proptest; emulator Persian RTL assert | pass |
| 6. Plain language, honest numbers | Plain verdict/explanation states in UI; estimates labelled; `ErrorMessages` mapping test covers all CoreError codes | pass |
| 7. Guided first success ≤60s, ≤3 steps | 3-step skippable onboarding; home → speed result in one tap + confirm; no time claim measured on device | pass (design), device timing owner row |
| 8. Creator credit discreet at end of About only | `check-help.sh`: exactly one `about_credit` string per locale, zero hardcoded in sources, last element of About | pass |
| 9. Honest numbers | Measured vs estimated labels, sample counts/confidence; fixture accuracy recorded stage 06; no fake booster | pass |
| 10. No fake magic / no VPN / no silent DNS / no interception | No VPN/booster features; DNS only deep-links to settings; `check-privacy.sh` endpoint allowlist; `check-security.sh` | pass |
| 11. Unavailable metric honest state | `SignalTest.unavailable`, `WifiTest.denied`, `UsageTest.denied`, CoreError mapping, labelless fallbacks | pass |
| 12. Data-use warning before speed tests | Pre-test data estimate + metered confirmation (`SpeedScreenTest`, Rust caps) | pass |
| 13. Rust hot paths / Kotlin UI only | 6-crate Rust core; `check-architecture.sh` prevents UI direct FFI except facade | pass |
| 14. Zero waste probe loops | Preallocated buffers, bounded concurrency, coalesced progress (stage 06/07/08/28); weak mode 5 Hz UI updates | pass |
| 15. Narrow typed FFI, panic-safe, cancellation | UniFFI v1 schema check, `FfiSmokeTest`, emulator native load per API, `panic_boundary_converts_to_internal`, cancel fixture <350 ms | pass |
| 16. Weak phones first-class budgets | APK/so/binary/DEX/font/baseline gates + weak mode; emulator debug proxy numbers recorded in `docs/06`/PROGRESS; real weak-device numbers parked honestly | pass for CI gates; device row parked (owner) |
| 17. Offline/private, minimal permissions | `PrivacyTest` manifest snapshot 10 declared + documented transitive; no tracking SDK; `check-privacy.sh`; local-only crash reports | pass |
| 18. Heavy work on Actions only | All builds/tests/emulators/benches in CI; server used only light scripts/docs | pass |
| 19–24. Stage discipline, fix-first, PROGRESS, no silent weakening | Stages 00–34 rows with SHA/CI evidence; red CI fixed with recorded commits; no threshold weakened | pass |
| 25–26. Verify real artifacts | CI artifacts (APKs, screenshots, bench, composition report, release assets at stage 35); screenshots reviewed during stages | pass |

## 3. Store listing assets (stage 34)

- `store/icon_512.png` 512×512 PNG; `store/feature_graphic_1024x500.png` 1024×500 PNG.
- `store/screenshots/fa/*.png` (6+) and `store/screenshots/en/*.png` (4+) 1080×1920 PNG from real CI
  screenshot artifacts (seed/demo data only in tests, never shipped).
- `store/listing_fa.md`, `listing_en.md`, `listing_ru.md` (short + full descriptions, keywords,
  honest claims); `store/data_safety.md` mirrors `docs/05` inventory and manifest snapshot.
- `scripts/ci/check-store-assets.sh` enforces dimensions, locale completeness, minimum screenshots,
  banned exaggerated claims and data-safety disclosure sections.

## 4. Defect burn-down

| Severity | Open | Notes |
|---|---|---|
| P0 (privacy/security/data-loss/crash-on-launch) | 0 | Security gates, panic boundary, crash-safe stores verified |
| P1 (wrong measurement / broken core flow) | 0 | Fixture tests + FFI contract + emulator smoke green |
| P2 / known limitations | 7 | Listed in `CHANGELOG.md` and carried to `docs/v2-backlog.md`: (1) owner signing key not configured (debug-signed labelled releases), (2) real weak-device cold-start/frame/battery numbers not device-verified (emulator proxies only), (3) hosted privacy-policy URL is owner item, (4) store accounts/submission owner step, (5) manual TalkBack speech and OEM battery-killer pass owner/beta device row, (6) weak-phone override not yet wired into guardian Rust `weakPhone` hint (guardian uses platform state; sampling still policy-bounded), (7) screenshot goldens are artifact-reviewed rather than pixel-diff gated. |

Go/no-go recommendation: **GO** for Release 1.0.0 verification (stage 35), with signing state
labelled honestly and owner-only items documented, provided tag CI, release pipeline, checksums,
published-asset smoke and upgrade smoke go green in stage 35. No P0/P1 open.
