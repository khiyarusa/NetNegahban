# Handover — NetNegahban 1.0.0 (stage 39)

## خلاصه فارسی برای امین

**نگهبان اینترنت نسخه ۱٫۰٫۰** ساخته، تست و روی GitHub منتشر شده است. این برنامه سه سؤال اصلی
را با فارسی راست‌به‌چپ، انگلیسی و روسی کامل جواب می‌دهد: تست سرعت صادقانه، مصرف بسته با تاریخ
جلالی، و تشخیص دلیل کندی با شواهد. همه داده‌ها روی گوشی می‌ماند؛ بدون حساب، تبلیغ، ردیابی یا
SDK تحلیل. هسته اندازه‌گیری با Rust نوشته شده و UI با Kotlin/Jetpack Compose است.

- **نسخه منتشرشده:** `v1.0.0` — صفحه انتشار: https://github.com/khiyarusa/NetNegahban/releases/tag/v1.0.0
- **دارایی‌ها:** APK برای arm64 (پیشنهادی)، armeabi-v7a، x86_64، universal، فایل AAB،
  `SHA256SUMS.txt`، `SBOM-rust.txt`، `SBOM-gradle.txt`، `RELEASE_NOTES.md`، `SIGNING.txt`.
  (اندازه‌ها، چک‌سام‌ها و نتیجه smoke در `PROGRESS.md` ردیف ۳۵ ثبت شده است.)
- **وضعیت امضا:** کلید مالک تنظیم نشده بود، بنابراین نسخه با کلید دیباگ و برچسب صریح
  `debug-signed — NOT owner-signed` منتشر شده است. برای نصب ممکن است اجازه «نصب از
  مرورگر/فایل‌ها» لازم باشد. پس از افزودن Secretهای مالک (`KEYSTORE_BASE64`,
  `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`)، همان خط لوله انتشار نسخه امضاشده مالک
  می‌سازد.
- **چه چیزی داخل است:** تست سرعت کامل (دانلود/آپلود/پینگ/پینگ زیر بار/جیتر/افت بسته و نمره‌های
  بازی/تماس/پخش)، بسته و هشدارها و نگهبان اختیاری، تشخیص با شواهد، وای‌فای/سیگنال/DNS/پینگ،
  تاریخچه و قطعی‌ها، ویجت و کاشی سریع، خروجی/ورودی و کارت اشتراک، حریم خصوصی و پاک‌سازی کامل،
  راهنمای آفلاین ۲۷ مقاله‌ای سه‌زبانه، درباره با نسخه و اعتبار خالق کوتاه در انتها.
- **توجه ارتقا:** چون کلید امضا مالک تنظیم نشده و کلید دیباگ CI در هر اجرا عوض می‌شود، نسخه‌های
  منتشرشده beta.1 و ۱٫۰٫۰ نمی‌توانند روی هم نصب ارتقایی شوند؛ حفظ داده در ارتقا با یک کلید
  آزمایشی مشترک و تست‌های مهاجرت تأیید شد (run 51709923943). با تنظیم Secretهای مالک، نسخه‌های
  بعدی روی هم ارتقا می‌شوند.
- **آزمون‌ها:** Rust (unit/property/audit/deny/bench)، Kotlin/Robolectric (تست‌ها + ۱۸۴+
  اسکرین‌شات)، شبیه‌ساز API 26/30/34 + پروفایل ضعیف ۱۵۳۶MB، دروازه‌های امنیت/حریم خصوصی/اندازه/
  i18n/راهنما/فروشگاه. همه سبز روی کامیت‌های ثبت‌شده در `PROGRESS.md`.
- **موارد باز مالک (غیرمسدودکننده):** کلید امضا و Secrets، حساب‌های فروشگاه Play/بازار/مایکت و
  ارسال، میزبانی URL صفحه سیاست حریم خصوصی، تصمیم مجوز مخزن، اجرای چک‌لیست گوشی واقعی ضعیف
  (زمان راه‌اندازی/فریم/باتری و TalkBack گفتاری/OEM).
- **محدودیت‌های صادقانه:** اعداد شبیه‌ساز (debug instrumentation) ادعای گوشی واقعی نیستند؛
  اعداد نسخه release در smoke منتشرشده ثبت شده‌اند؛ حالت ضعیف دستی هنوز به سیاست Rust نگهبان
  وصل نیست (B1 در backlog)؛ اسکرین‌شات‌ها pixel-diff طلایی ندارند (B5).
- **نسخه ۲:** `docs/v2-backlog.md` با ۱۰ مورد اولویت‌دار و ۵ اولویت پیشنهادی + سیاست نگهداری
  `docs/maintenance.md`. تا تصمیم امین کاری برای نسخه ۲ شروع نمی‌شود.

## What shipped (English detail)

### Product and architecture map

| Area | Location | Notes |
|---|---|---|
| Rust core (6 crates) | `core/crates/{nn-core,nn-stats,nn-measure,nn-diagnosis,nn-plan,nn-ffi}` | All measurement, stats, diagnosis, plan/Jalali math, export/import; UniFFI v1 schema panic-contained boundary |
| Android app (single module, ADR 0001) | `android/app/src/main/java/com/netnegahban/app/` | Compose UI + Android platform APIs only; `core/ffi/CoreFacade` is the sole FFI boundary |
| UI features | `ui/{home,speed,usage,plan,diagnosis,ping,dns,wifi,signal,history,outage,export,privacy,settings,help,about,crash}` | Shared tokens/components in `ui/theme`, `ui/components`; architecture gate prevents sideways feature imports |
| Data/platform | `core/data`, `core/platform`, `service`, `notify`, `widget`, `tile` | DataStore/SharedPrefs local-only; GuardianService opt-in, WorkManager fallback; widget/tile cached-only |
| Help/About/crash | `ui/help`, `ui/about`, `crash`, `res/raw/help_*.json` | 27 articles × fa/en/ru offline; scrubbed local crash prompt + safe mode + ANR watchdog |
| Store assets | `store/` | Icon 512, feature 1024×500, fa/en screenshots 1080×1920, listings fa/en/ru, data safety |
| CI/CD | `.github/workflows/ci.yml`, `release.yml`, `scripts/ci/*` | Gates: docs, secrets, workflows, security/OSV, Rust, Android screenshot/unit, emulator matrix API26/30/34+weak1536, size/APK composition/secret scan, release verify/build/checksums/SBOM/smoke |
| Docs & evidence | `docs/`, `docs/qa/`, `skills/`, `PROGRESS.md`, `CHANGELOG.md` | Single source of truth; stage rows with SHA + green CI run + artifacts |

### How to build and release

- Heavy work only on GitHub Actions. Local light checks: `bash scripts/ci/check-*.sh`, `cargo fmt/test`
  in `core/` (see README "Building from clean").
- Release: bump `versionName`/`versionCode` (formula documented in docs/08 §2 and
  `scripts/ci/check-version.sh`), update `CHANGELOG.md` fa/en + known limitations, ensure CI green
  on the commit, tag `vX.Y.Z` and push. Release workflow refuses tags not on main, version/changelog
  mismatches, missing green CI, checksum/size/secret failures, and publishes only after in-job
  verification. `scripts/ci/package-release.sh` + `release-smoke.sh` label signing state truthfully.
- Owner runbook (signing keystore, GitHub Secrets, local signing alternative, store accounts,
  mapping archive, retag-before-publish rule): `docs/08-release.md` §7.1.

### Verification evidence map

| Claim | Evidence |
|---|---|
| Stages 00–39 done | `PROGRESS.md` rows with commit SHA + green CI run URL + artifacts/numbers |
| Release 1.0.0 | `PROGRESS.md` row 35: tag SHA, Release workflow run, asset names/sizes/sha256, `sha256sum -c` 9/9 verified after download, published x86_64 APK smoke install/launch |
| Final QA / store assets | `docs/qa/final-qa-report.md`, `store/`, `scripts/ci/check-store-assets.sh` |
| Accessibility audit | `docs/qa/accessibility-audit.md`, `AccessibilityAuditTest`, `ContrastTest`, screenshot matrices |
| Performance audit | `docs/qa/performance-audit.md`, `docs/06` §9.1, `apk-composition`, `rust-bench-stage01`, release smoke `RELEASE_PERF` |
| Beta hardening | `docs/qa/beta-hardening.md`, `docs/qa/beta-feedback.md`, `CrashHandlerTest` |
| Privacy/security | `docs/05`, `PrivacyTest`, `SecurityHardeningTest`, `check-privacy.sh`, `check-security.sh`, OSV audit, APK secret scan |
| Backlog / maintenance | `docs/v2-backlog.md`, `docs/maintenance.md` |

### Known limitations and owner items (honest)

1. Owner signing key/keystore not configured — published 1.0.0 is clearly labelled `debug-signed`.
   CI debug keys are ephemeral per runner, so the exact published beta.1 and 1.0.0 APKs cannot
   upgrade over each other; cross-version data preservation was verified with a shared test key
   (Verify Release run 51709923943) and app-level migration tests. Configure GitHub Secrets or sign
   locally per docs/08 §7.1 so future public releases upgrade in place.
2. Physical weak-device cold-start/frame-timing/guardian battery run not available; emulator
   proxies are labelled as emulator numbers, never device truth. Record a real run when available.
3. Hosted privacy-policy URL, store accounts/listing submission (Play / Cafe Bazaar / Myket),
   licence decision and R8 mapping archive location are owner-only items.
4. Manual Persian TalkBack speech and OEM battery-killer pass remain owner/beta device checks.
5. Manual weak-phone override not wired into Rust guardian `weakPhone` hint (caps still enforced);
   v2 backlog B1.
6. Screenshot goldens are artifact-reviewed, not pixel-diff gated; v2 backlog B5.

### Next: v2 menu for Amin (frozen, no work started)

Top priorities: B1 weak-mode→guardian wiring, B2 real weak-device measurement harness, B3
conservative band/mode guidance, B4 richer history comparisons, B5 golden screenshot gate. Full
value/effort/risk table, lower-priority items and permanently rejected ideas (VPN, booster magic,
tracking, silent DNS changes) are in `docs/v2-backlog.md`. Maintenance cadence and hotfix criteria
are in `docs/maintenance.md`. Release 1.0.0 is frozen; v2 starts only on Amin's decision.
