# v2 backlog (frozen after 1.0.0 — stage 36)

> خلاصه فارسی برای امین (بالا) · Detailed backlog below (English). No v2 work starts without
> Amin's decision. Every item states problem, user value, scope sketch, dependencies, risks,
> rough size and priority rationale. Inputs: stage 34 P2/known-limitations list, beta feedback
> template (no volume yet — honestly noted), help/QA gaps, deferred stage non-scopes.

## خلاصه فارسی برای امین

در نسخه ۱٫۰٫۰ عمداً چیزهایی را شروع نکردیم تا پایدار بماند. پنج اولویت پیشنهادی برای نسخه ۲:

1. **همگام‌سازی حالت گوشی ضعیف با نگهبان**: وقتی کاربر حالت سبک را دستی روشن/خاموش می‌کند،
   فاصله نمونه‌برداری نگهبان هم از همان تنظیم پیروی کند (الان سیاست Rust بودجه‌بندی دارد ولی
   سوییچ دستی به آن وصل نیست).
2. **اندازه‌گیری روی گوشی ضعیف واقعی**: ابزار QA داخلی برای ثبت زمان راه‌اندازی/فریم/باتری روی
   گوشی واقعی و مقایسه با اعداد شبیه‌ساز.
3. **راهنمای باند و آنتن دقیق‌تر**: پیشنهاد باند/حالت شبکه فقط به‌صورت راهنمای محافظه‌کارانه و
   با توضیح محدودیت‌های اندروید (بدون تغییر خودکار شبکه).
4. **تاریخچه غنی‌تر و مقایسه دوره‌ای**: نمودار هفتگی/ماهانه بهتر و مقایسه دو بازه دلخواه با حفظ
   سقف ۱۲۰ نقطه برای گوشی ضعیف.
5. **تست‌های تصویری طلایی (pixel-diff)**: قفل کردن اسکرین‌شات‌های اصلی در CI برای جلوگیری از
   افت بصری خاموش، همراه با روند بازبینی انسانی.

موارد ردشده (دوباره پیشنهاد نشوند): VPN/دور زدن فیلترینگ، «تقویت‌کننده اینترنت»، تغییر مخفی DNS،
ردیابی/تحلیل، حساب ابری، مسدود کردن ترافیک اپ‌ها بدون سازوکار واقعی پلتفرم.

## Inputs and feedback window

- Public beta pre-release `v1.0.0-beta.1` published via the stage 31 pipeline
  (https://github.com/khiyarusa/NetNegahban/releases/tag/v1.0.0-beta.1); feedback template in
  `docs/qa/beta-feedback.md`.
- Feedback volume at freeze time: **0 issues received yet** (honest note). Priorities come from
  audited known limitations and deferred non-scopes, not invented user demand.

## Prioritized backlog

| # | Priority | Item | Problem / user value | Scope sketch | Deps | Risks | Size |
|---|---|---|---|---|---|---|---|
| B1 | P1 | Wire weak-phone override into guardian policy | Manual weak-mode ON/OFF only changes UI/probe caps; guardian Rust hint still follows platform state, so user intent is only partially honored | Pass effective weak mode into guardian state/policy call; add policy test and settings copy note | stage 21 policy, stage 28 mode | Low; keep sampling cap unchanged | S |
| B2 | P1 | Real weak-device measurement harness | Emulator debug proxies cannot replace real weak-phone TTID/frames/battery | In-app QA-only screen or adb script collecting launch/frame/PSS/guardian self-report; owner records device/Android/SHA in PROGRESS/handover | stage 28/38, release build | Medium; device availability owner-dependent; never ship QA screen in release | M |
| B3 | P2 | Conservative band/mode guidance | Users ask which band/LTE mode helps; Android limits and operator behavior make aggressive advice dishonest | Show current band/RAT and explain tradeoffs; deep-link to settings only, no silent change; explain risks of forcing modes | stage 15 signal data | Medium; risk of misleading claims; require docs/13 review | M |
| B4 | P2 | Richer history comparisons | Users want to compare this week vs last month and spot trends | Add two-period picker in History using existing Rust aggregation; cap chart points 120/60 weak | stage 13 aggregation | Low; keep empty state and TalkBack summary | S |
| B5 | P2 | Screenshot golden pixel-diff gate | Screenshots are artifact-reviewed only; silent visual regressions possible | Store curated golden PNGs with tolerance and human diff review workflow; pin fonts/SDK | stage 30 screenshot infra | Medium; font drift; needs review discipline | M |
| B6 | P2 | TalkBack & OEM device QA automation assist | Manual speech/OEM battery rows remain unverified in CI | Provide adb-driven accessibility scanner (espresso accessibility checks) and OEM checklist script; still keep manual device sign-off | stage 37 audit | Medium; emulator limitations | M |
| B7 | P2 | Fuzz targets in nightly CI | Property tests cover parsers; long fuzz runs (libFuzzer) would deepen parser confidence | Add `cargo-fuzz` targets for DNS/import/Jalali with committed corpus, time-boxed nightly job | stage 07/29 | Low; CI time budget | S |
| B8 | P2 | Help content expansion from real beta questions | Add FAQ entries only when real recurring questions appear | Track questions in beta issues; add articles fa/en/ru with check-help gate | stage 33 | Low | S |
| B9 | P3 | Share card lower-resolution option | Weak mode might render large 1080px cards; option to choose smaller share image | Add setting/toggle on weak mode and render smaller bitmap | stage 23 share cards | Low | S |
| B10 | P3 | Widget refresh after plan edit deep-link polish | Minor UX: returning from plan edit should refresh widget immediately | Hook repository save to coalesced widget refresh already partly present; verify with test | stage 22 | Low | XS |

## Deferred / rejected ideas (do not re-pitch)

- VPN, proxy, tunnel or circumvention features — permanently out of scope (`AGENTS.md` #10).
- "Internet booster" speed-up buttons or DNS auto-switching — fake magic / silent change, banned.
- Traffic interception, per-app blocking without a real platform mechanism, port scanning — banned.
- Analytics, crash upload SDKs, accounts, cloud sync, ads — violates privacy/offline law.
- Store submission automation with owner accounts/keys — owner-only manual step.
