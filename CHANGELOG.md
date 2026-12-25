# تغییرات / Changelog — نگهبان اینترنت (NetNegahban)

> Format: newest first. Persian first, English complete. Honest known limitations are mandatory.
> Version scheme: SemVer `MAJOR.MINOR.PATCH`; `versionCode = MAJOR*10000 + MINOR*100 + PATCH`.

## 1.0.0-beta.1 — 2026-12-24

### فارسی

- نسخه آزمایشی اول برای تست روی گوشی‌های واقعی.
- تست سرعت (دانلود، آپلود، پینگ، پینگ زیر بار، جیتر، افت بسته و کیفیت بازی/تماس/پخش) با اعداد صادقانه از هسته Rust.
- مصرف من: بسته، پیش‌بینی روز پایان به تاریخ جلالی، هشدارهای آستانه و نگهبان اختیاری باتری‌محور.
- چرا کنده؟: تشخیص با دلیل و شواهد و پیشنهادهای قابل انجام؛ وای‌فای، سیگنال، پینگ، DNS، تاریخچه، قطعی‌ها.
- حالت گوشی ضعیف (خودکار/روشن/خاموش)، حرکت کمتر، متن بزرگ، فارسی اصلی با راست‌به‌چپ، انگلیسی و روسی کامل.
- حریم خصوصی: بدون حساب، بدون تبلیغ، بدون ردیابی؛ همه داده‌ها روی گوشی و قابل پاک‌سازی کامل.
- خروجی/ورودی فایل، کارت اشتراک و گزارش متنی؛ بدون ارسال خودکار.
### شناخته‌شده‌ها / Known limitations

- امضای نسخه با کلید مالک هنوز تنظیم نشده؛ نسخه‌های پیش‌انتشار با کلید دیباگ امضا و صریح «debug-signed» برچسب خورده‌اند.
- اندازه‌گیری زمان راه‌اندازی و فریم روی گوشی ضعیف واقعی هنوز کامل نیست؛ اعداد شبیه‌ساز صریحاً به‌عنوان شبیه‌ساز ثبت می‌شوند.
- راهنمای کامل درون‌برنامه‌ای و دارایی‌های فروشگاه در مراحل بعدی همین نسخه ۱.۰.۰ اضافه می‌شوند.

### English

- First beta for testing on real phones.
- Speed test (download, upload, ping, loaded ping, jitter, packet loss and gaming/call/streaming readiness) with honest numbers from the Rust core.
- My usage: plan setup, Jalali predicted end date, threshold warnings and optional battery-safe guardian.
- Why is it slow?: evidence-based diagnosis with concrete fix steps, plus Wi-Fi, signal, ping, DNS, history and outage log.
- Weak-phone mode (auto/on/off), reduced motion, large text, Persian-first RTL with complete English and Russian.
- Privacy by architecture: no account, no ads, no tracking; all data stays on the phone and can be wiped in one tap.
- Export/import files, share cards and text report; nothing is sent automatically.
### Known limitations

- Owner release signing key is not configured yet; pre-release builds are signed with the debug key and clearly labelled «debug-signed».
- Full cold-start and frame measurements on a real weak phone are still pending; emulator proxies are labelled honestly as emulator numbers.
- Full in-app help and store listing assets land later in the 1.0.0 stages.

## 1.0.0 — 2026-12-25

### فارسی

- **نسخه پایدار ۱٫۰٫۰ نگهبان اینترنت** برای گوشی‌های ضعیف و قوی، فارسی اصلی با راست‌به‌چپ، انگلیسی و روسی کامل.
- **تست سرعت صادقانه**: دانلود، آپلود، پینگ، پینگ زیر بار، جیتر و افت بسته با هسته Rust؛ نمره‌های جدا برای بازی، تماس تصویری و پخش ویدئو با عامل محدودکننده؛ برچسب صریح اندازه‌گیری/تخمین.
- **مصرف من**: بسته با تاریخ جلالی، باقی‌مانده، پیش‌بینی روز پایان، هشدارهای ۵۰/۸۰/۹۰ درصد، ساعات ساکت و نگهبان اختیاری باتری‌محور بدون تست شبکه پس‌زمینه.
- **چرا کنده؟**: تشخیص با شواهد و پیشنهادهای عملی، وای‌فای (کانال و شلوغی)، سیگنال و باند، پینگ، مقایسه DNS، تاریخچه و گزارش قطعی‌ها.
- **راهنمای کامل درون‌برنامه‌ای**: ۲۷ مقاله در ۶ دسته به فارسی، انگلیسی و روسی، کاملاً آفلاین، با جست‌وجوی فارسی‌پسند (ی/ك عربی و نیم‌فاصله) و صفحه «درباره».
- **حریم خصوصی و پایداری**: بدون حساب، تبلیغ، ردیابی یا SDK تحلیل؛ گزارش خطای محلی پاک‌سازی‌شده با انتخاب کاربر و حالت ایمن؛ پاک‌سازی کامل داده‌ها با یک دکمه؛ خروجی/ورودی و کارت اشتراک با اجازه خودت.
- **دسترس‌پذیری و سبک**: حالت گوشی ضعیف (خودکار/روشن/خاموش)، حرکت کمتر، متن تا دو برابر، تضاد AA، اهداف لمسی ۴۸dp؛ هسته Rust و APK سبک (حدود ۵ مگابایت arm64 مقابل سقف ۱۵ مگابایت).
- **زیرساخت تحویل**: CI با تست‌های Rust/Kotlin/اسکرین‌شات/شبیه‌ساز API 26، 30، 34 و پروفایل ضعیف ۱۵۳۶ مگابایت، دروازه‌های امنیت/حریم خصوصی/اندازه/چرخش، خط لوله انتشار با SHA256SUMS و SBOM.
### شناخته‌شده‌ها / Known limitations

- کلید امضای مالک هنوز تنظیم نشده؛ نسخه‌های این انتشار صریحاً `debug-signed` برچسب خورده‌اند و برای نصب نیاز به اجازه نصب از مرورگر/فایل‌ها دارند. پس از افزودن Secrets مالک، همین خط لوله نسخه امضاشده می‌سازد.
- اندازه‌گیری زمان راه‌اندازی/فریم/باتری روی گوشی ضعیف واقعی هنوز توسط مالک/بتا انجام نشده؛ اعداد شبیه‌ساز (API 26/30/34 و پروفایل ۱۵۳۶MB) در گزارش‌ها صریحاً «شبیه‌ساز» برچسب خورده‌اند و ادعای گوشی واقعی نمی‌شوند.
- میزبانی صفحه سیاست حریم خصوصی، حساب‌های فروشگاه (Play/Bazaar/Myket) و ارسال به فروشگاه از کارهای مالک است.
- تست گفتار واقعی TalkBack با صدای فارسی و رفتار باتری OEM روی گوشی‌های واقعی در چک‌لیست مالک/بتا باقی مانده است.
- حالت گوشی ضعیف دستی هنوز به سیاست نمونه‌برداری نگهبان در Rust وصل نشده (بودجه‌بندی نگهبان مستقل و محدود است)؛ در فهرست نسخه ۲ (B1) ثبت شده است.
- اسکرین‌شات‌ها به‌صورت Artifact بازبینی انسانی می‌شوند و دروازه pixel-diff طلایی در نسخه ۲ (B5) برنامه‌ریزی شده است.

### English

- **NetNegahban 1.0.0 stable** for weak and strong phones: Persian-first RTL with complete English and Russian.
- **Honest speed test**: download, upload, ping, loaded ping, jitter and packet loss from the Rust core; separate gaming, video-call and streaming readiness scores with limiting factors; measured vs estimated labels.
- **My usage**: Jalali plan setup, remaining data, predicted end date, 50/80/90% thresholds, quiet hours and an optional battery-safe guardian with zero background network probes.
- **Why is it slow?**: evidence-based diagnosis with practical recommendations, Wi-Fi channel analysis, mobile signal, ping, DNS benchmark, history and outage log.
- **Complete offline help**: 27 articles in 6 categories in fa/en/ru with forgiving Persian search (Arabic yeh/kaf, ZWNJ) and an About screen with discreet credit at the end.
- **Privacy and stability**: no account, ads, tracking or analytics SDK; local scrubbed crash prompt with user choice plus safe mode; one-tap data wipe; user-initiated export/import and share cards.
- **Accessible and light**: weak-phone mode (auto/on/off), reduced motion, text up to 2x, AA contrast, 48dp targets; Rust core and a ~5 MB arm64 APK against the 15 MB budget.
- **Delivery**: CI with Rust/Kotlin/screenshot tests, emulator matrix API 26/30/34 plus 1536 MB weak profile, security/privacy/size/motion gates, and a release pipeline with SHA256SUMS and SBOM.
### Known limitations

- Owner release signing key is not configured yet; this release's assets are clearly labelled `debug-signed` and need “install from browser/files” permission. The same pipeline signs with the owner key once GitHub Secrets are configured.
- Real weak-phone cold-start/frame/battery measurements are not device-verified yet (owner/beta device checklist); emulator numbers (API 26/30/34 + 1536 MB profile) are labelled as emulator proxies, not device truth.
- Hosted privacy-policy URL and store accounts/submission (Play/Bazaar/Myket) remain owner steps.
- Real-device Persian TalkBack speech and OEM battery-killer behavior remain on the owner/beta device checklist.
- Manual weak-phone override is not yet wired into the Rust guardian sampling hint (guardian caps are still enforced); tracked as v2 backlog B1.
- Screenshot review is artifact-reviewed rather than pixel-diff golden gated; planned as v2 backlog B5.
