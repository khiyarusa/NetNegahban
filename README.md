# NetNegahban — نگهبان اینترنت

> Persian-first Android internet guardian for people in Iran. Offline-first, private by
> architecture, honest numbers only, weak-phone first. No account, ads, tracking or cloud.

## فارسی

**نگهبان اینترنت** سه سؤال را در چند ثانیه با زبان ساده جواب می‌دهد:

1. **سرعت اینترنتم خوبه؟** — تست سرعت واقعی (دانلود، آپلود، پینگ، پینگ زیر بار، جیتر، افت بسته)
   و نمره‌های جدا برای بازی، تماس تصویری و پخش ویدئو.
2. **چقدر از بسته‌ام مونده؟** — حلقه باقی‌مانده بسته، روزهای باقی‌مانده، پیش‌بینی روز پایان با
   تاریخ جلالی، هشدارهای آستانه و نگهبان اختیاری باتری‌محور.
3. **چرا کنده؟** — تشخیص با دلیل و شواهد و قدم‌های واقعی، به‌همراه وای‌فای، سیگنال، پینگ، DNS،
   تاریخچه و گزارش قطعی‌ها.

### چرا نگهبان اینترنت؟

- **ساده برای همه:** صفحه اصلی فقط سه انتخاب اصلی دارد؛ جزئیات پیشرفته پشت دکمه «جزئیات» است.
  راهنمای کامل فارسی داخل برنامه (۲۷ مقاله در ۶ دسته) با جست‌وجوی فارسی‌پسند و بدون اینترنت.
- **صادق:** هر عدد اندازه‌گیری‌شده یا تخمینی برچسب خودش را دارد؛ هیچ «تقویت‌کننده اینترنت»،
  VPN، تغییر مخفی DNS یا ادعای بی‌پایه ندارد.
- **محرمانه:** بدون حساب، تبلیغ، ردیابی یا SDK تحلیل؛ همه داده‌ها روی گوشی می‌مانند و با یک
  دکمه پاک می‌شوند. اینترنت فقط برای تست‌هایی که خودت شروع می‌کنی استفاده می‌شود.
- **سبک روی گوشی‌های ضعیف:** حالت گوشی ضعیف (خودکار/روشن/خاموش)، حرکت کمتر، متن بزرگ تا دو
  برابر، و هسته اندازه‌گیری نوشته‌شده با Rust برای سرعت و مصرف کم.
- **فارسی اصلی، انگلیسی و روسی کامل:** راست‌به‌چپ، اعداد فارسی اختیاری، تاریخ جلالی.

### نصب

- فایل APK را از [انتشار نسخه ۱٫۰٫۰](https://github.com/khiyarusa/NetNegahban/releases/tag/v1.0.0)
  دانلود کن (برای بیشتر گوشی‌ها `arm64-v8a`، برای گوشی‌های قدیمی‌تر ۳۲بیتی `armeabi-v7a`، برای
  شبیه‌ساز `x86_64`).
- فایل `SHA256SUMS.txt` را بگیر و با `sha256sum -c SHA256SUMS.txt` بررسی کن.
- اگر نسخه با کلید مالک امضا نشده باشد، در یادداشت انتشار صریحاً «debug-signed» نوشته می‌شود؛
  برای نصب ممکن است لازم باشد «نصب از مرورگر/فایل‌ها» را در گوشی مجاز کنی.
- حداقل اندروید ۷٫۰ (API 24). تمام داده‌ها روی گوشی است و با حذف برنامه یا «پاک کردن همه
  داده‌ها» از بین می‌رود.

### اسکرین‌شات‌ها از CI

اسکرین‌شات‌های واقعی ساخته‌شده در CI (فارسی راست‌به‌چپ و انگلیسی، روشن و تیره، فونت ۱٫۳ و ۲
برابر، حالت گوشی ضعیف، حالت‌های خالی/خطا) در artifact با نام `android-screenshots` هر اجرای CI
قرار می‌گیرند. دارایی‌های فروشگاه در پوشه `store/` نگهداری می‌شوند.

## English

**NetNegahban** answers three questions in seconds in plain language:

1. **Is my internet good right now?** — real speed test (download, upload, ping, loaded ping,
   jitter, packet loss) and separate readiness scores for gaming, video calls and streaming.
2. **How much of my data plan is left?** — remaining-data ring, days left, predicted end date in
   Jalali, threshold warnings and an optional battery-safe background guardian.
3. **Why is it slow?** — evidence-based diagnosis with concrete fix steps, plus Wi-Fi analysis,
   mobile signal, ping, DNS benchmark, history and outage log.

### Principles

- **Beginner first:** home has only three main choices; advanced detail is behind «details».
  Complete offline in-app help (27 articles in 6 categories) with forgiving Persian search.
- **Honest numbers only:** measured vs estimated is always labelled; no "booster" magic, no VPN
  or circumvention, no silent DNS changes.
- **Private by architecture:** no account, ads, tracking or analytics SDK; data stays on device
  and can be wiped in one tap; network is used only for tests you start.
- **Weak phones first:** weak-phone mode (auto/on/off), reduced motion, 2x text support, Rust
  measurement core for speed and low memory use.
- **Persian first, complete en/ru:** RTL layout, optional Persian numerals, first-class Jalali dates.

### Install

- Download an APK from [the v1.0.0 release](https://github.com/khiyarusa/NetNegahban/releases/tag/v1.0.0)
  (`arm64-v8a` for most phones, `armeabi-v7a` for older 32-bit phones, `x86_64` for emulators).
- Verify with `sha256sum -c SHA256SUMS.txt`.
- When the owner signing key is not configured, releases are clearly labelled `debug-signed`; you
  may need to allow install from browser/files. Minimum Android 7.0 (API 24).
- Everything stays on the device and disappears on uninstall or «erase all data».

### Store assets

Store listing assets (icon, feature graphic, fa/en screenshots, descriptions, data-safety answers)
live in `store/` and are validated by `scripts/ci/check-store-assets.sh`.

## Technology

- **Rust core** (`core/`, 6 crates) for every hot path: throughput, latency/jitter/loss probes, DNS
  benchmark, statistics, diagnosis rules, plan math, history aggregation, export serialization.
- **Kotlin + Jetpack Compose** for Android UI and platform APIs only; no measurement logic in Kotlin.
- **Narrow typed FFI** (UniFFI v1 schema, versioned, panic-contained, cancellation everywhere).
- **GitHub Actions** for all heavy builds, tests, screenshot artifacts, emulator matrix and releases.
- **Signing state:** owner keystore/secrets are owner-only items (see `docs/08-release.md` §7.1);
  absent secrets never block an unsigned/debug-signed labelled build.

## Building from clean

Heavy builds run on GitHub Actions (the build server is ~2 GB RAM; never run full Android/Rust
release builds there). The commands below are exactly what CI runs.

Prerequisites: Rust stable/pinned toolchain (`core/rust-toolchain.toml`), JDK 17, Android SDK
(platform 35, build-tools 35), NDK 27+, `cargo-ndk` for Android targets.

```bash
# 1. Docs, secrets, workflow, security, privacy, help gates
bash scripts/ci/check-docs.sh
bash scripts/ci/check-secrets.sh
bash scripts/ci/check-workflows.sh
bash scripts/ci/check-security.sh
bash scripts/ci/check-privacy.sh
bash scripts/ci/check-i18n.sh
bash scripts/ci/check-help.sh
bash scripts/ci/check-quarantine.sh

# 2. Rust core (host tests, lint, benches)
cd core
cargo fmt --all --check
cargo clippy --workspace --all-targets -- -D warnings
cargo test --workspace --locked

# 3. Android (bindings + native libs are generated by CI first; see scripts/ci/build-android.sh)
cd ../android
./gradlew --no-daemon lintDebug testDebugUnitTest assembleDebug
```

Commit convention: `stage-NN: <summary>` for each stage, `fix(...): ...` for red-CI fixes, and an
immediate evidence commit updating `PROGRESS.md` with the green commit SHA and CI run URL.

## Documentation map

| Document | Purpose |
|---|---|
| `AGENTS.md` | Mandatory building rules and definition of done |
| `PROGRESS.md` | Stage evidence ledger (00–39): commit, CI run, concrete proof |
| `CHANGELOG.md` | User-facing fa/en changelog and honest known limitations per release |
| `docs/00-vision.md` … `docs/14-engineering-excellence-playbook.md` | Product, architecture, design, measurement, privacy, budgets, QA, release, playbooks |
| `docs/stages/stage-00.md` … `stage-39.md` | Ordered stage briefs with acceptance evidence |
| `docs/qa/` | Beta feedback template, hardening audit, final QA, accessibility and performance audits |
| `docs/handover.md` | Final handover summary for Amin |
| `docs/v2-backlog.md` / `docs/maintenance.md` | Frozen post-1.0 backlog and maintenance policy |
| `skills/*/SKILL.md` | Agent playbooks with lessons learned |
| `store/` | Store listing assets and descriptions (fa/en/ru), validated in CI |
| `THIRD_PARTY_NOTICES.md` | License notices for bundled dependencies |

## License

No license has been chosen by the owner yet; see `PROGRESS.md` owner-items note. Do not treat the
repository as licensed for redistribution until the owner records a decision.

## Creator credit

Discreet, at the very end of About only: **Amin · Telegram @mozrd**
