# Beta feedback template and triage — NetNegahban 1.0.0-beta

> Channel: GitHub pre-release (`v1.0.0-beta.*`) issues + Telegram `@mozrd` (owner).
> Privacy law: no Firebase/Crashlytics/analytics SDK, no automatic upload. Reports are local and
> only leave the phone when the user shares them from the crash prompt or export screen.

## قالب بازخورد (فارسی)

```
مدل گوشی: (مثلاً Galaxy A03 / Redmi 9A)
نسخه اندروید: (مثلاً 12)
اپراتور / نوع اینترنت: (مثلاً ایرانسل 4G یا وای‌فای خانه)
نسخه برنامه: (از تنظیمات ← پایین صفحه «نسخه برنامه»)
چه کاری می‌کردی؟ (مرحله به مرحله)
چه انتظاری داشتی؟
چه اتفاقی افتاد؟ (عکس یا گزارش خطای داخل برنامه را اگر دوست داشتی پیوست کن)
آیا مشکل تکرار شد؟ چند بار؟
```

## English feedback template

```
Phone model: (e.g. Galaxy A03 / Redmi 9A)
Android version: (e.g. 12)
Operator / connection: (e.g. Irancell 4G or home Wi-Fi)
App version: (Settings -> bottom "App version")
What were you doing? (step by step)
What did you expect?
What happened? (attach a screenshot or the in-app crash report if you like)
Did it repeat? How many times?
```

## Triage procedure

| Step | Action | Output |
|---|---|---|
| 1. Receive | Copy issue text into triage table (no hidden tracking) | Ticket with device/Android/operator/app version |
| 2. Reproduce | Try emulator (API 24/30/34 + weak 1536 MB profile) and/or Robolectric fixture; ask only for missing steps | Reproduced / not reproduced |
| 3. Classify | P0 privacy/security/data loss/crash loop; P1 measurement wrong/feature unusable; P2 cosmetic/edge | Severity + affected stage owner |
| 4. Fix | Add failing test first when feasible, fix root cause, run full CI | Commit `fix(...)` with regression test |
| 5. Disclose | Update CHANGELOG known limitations / fix note; never silence a privacy issue | Release notes / v2 backlog item |
| 6. Close | Reply with what changed or honest "not planned" reason | Closed or backlog entry (`docs/v2-backlog.md`) |

P0 hotfix path: patch release (PATCH version bump), same release pipeline, no silent asset
replacement. P2 items go to `docs/v2-backlog.md` (stage 36) with value/effort/risk.
