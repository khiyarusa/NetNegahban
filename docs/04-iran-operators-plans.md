# 04 — Iran operators, plans, Jalali (اپراتورها و بسته‌های ایران)

> Normative spec for operator presets, plan modelling, quota
> accounting, Jalali calendar, alerts, and operator-app/USSD
> guidance. Companions: `docs/13-android-platform-and-measurement-research.md`
> (usage-stats limits, dual SIM) and `docs/03-measurement-science.md`
> (honesty rules). Core promise: «هیچ‌وقت یهو بسته‌ات تموم نشه و
> غافلگیر نشی» — without ever pretending the phone's number is the
> operator's number.

---

## 1. Principles

1. **Operator is source of truth; phone is estimator.** Every plan
   screen shows estimate + last user calibration + one-tap path to
   operator app/USSD guidance. Copy: «عدد قطعی دست اپراتوره؛ من از
   روی مصرف گوشی حدس می‌زنم و هشدار می‌دم.»
2. **No credentials, no scraping, no SMS reading.** Never ask for
   operator account password, never automate USSD, never read SMS
   balance messages. User may manually type remaining volume from
   operator app/SMS — that's calibration (§7).
3. **Plans are user-modelled, presets are shortcuts.** Operator
   catalogues change constantly (prices/volumes/windows); hard-coding
   a price list guarantees staleness and dishonesty. Presets provide
   operator identity, typical plan *shapes*, guidance links/codes
   (verified, dated), and defaults — user enters/confirms volume,
   dates, windows. Any bundled example plan is labelled
   «نمونه؛ حجم و تاریخ رو با بسته خودت چک کن».
4. **Jalali-first in fa UI**, Gregorian stored as UTC instants.
   Asia/Tehran is default plan timezone. Persian numerals optional.
5. **Multi-SIM, multi-plan, shared/family, night/morning windows,
   rollover, domestic/international splits** are first-class model
   concepts, not afterthoughts — they are how Iran plans actually work.
6. **Warnings early, calm, actionable.** No panic red at 50%;
   escalating clarity at 80/90/100% and predicted-exhaustion date.

---

## 2. Operator landscape (context, dated)

Iran mobile market is dominated by two MNOs with a third smaller
MNO and MVNOs. Regulator-based reporting for spring 2025 put active
mobile subscribers at ~164M, with Hamrah-e Aval (MCI) ~54%,
Irancell ~42%, Rightel ~3.5% [S1]; summer 2024 reporting showed a
similar split and ~93% of mobile internet on 4G, 5G still small
(~3%) [S2]. Figures are context for prioritisation (test both big
operators first, 4G-first optimisation), **not** UI content —
market share does not belong in the app.

| Operator (fa) | Brand/en | Type | MCC-MNC (verify at build) | Notes for app |
|---|---|---|---|---|
| همراه اول | Hamrah-e Aval / MCI | MNO | 432-11 | Largest; prepaid (اعتباری) + postpaid (دائمی); myHamrah app (همراه من) |
| ایرانسل | Irancell (MTN Irancell) | MNO | 432-35 | Second; prepaid/postpaid; Irancell app (ایرانسل من); TD-LTE fixed also |
| رایتل | Rightel | MNO | 432-20 | Third; data-focused positioning; Rightel app |
| شاتل موبایل | Shatel Mobile | MVNO (host network) | SIM MCC-MNC may reflect host/own range — verify; brand from carrier name | SIM brand ≠ serving network possible; Shatel app |
| سایر / مجازی | Other MVNOs (e.g. Aptel, LotusTel, etc. — verify current list at build) | MVNO | varies | Custom preset must cover gracefully |
| اینترنت ثابت | Fixed: مخابرات ADSL/VDSL/FTTH, Shatel, آسیاتک, پارس‌آنلاین, مبین‌نت (TD-LTE/WiMAX legacy), Irancell TD-LTE, etc. | Fixed/Wi-Fi | n/a | Wi-Fi plan model (§3.4) |

MCC for Iran = 432. MCC-MNC detection is a *hint* for preset
suggestion («به نظر میاد سیم‌کارتت ایرانسله؛ درسته؟»), never silent
assignment: MVNO/national-roaming/ported numbers can mislead.
Carrier name from `SubscriptionInfo.carrierName` /
`getSimOperatorName()` may be Latin, fa, or empty by OEM/SIM —
normalise with alias table (MCI / Hamrah Aval / همراه اول;
MTN Irancell / Irancell / ایرانسل; RighTel / Rightel / رایتل;
Shatel / شاتل) and always let user correct.

Fixed internet matters: many users' "internet" at home is
ADSL/VDSL/fiber/TD-LTE via Wi-Fi, with monthly volume caps and
night free traffic. NetNegahban's Wi-Fi plan + LAN test + channel
analysis serves them; do not make the app mobile-only.

---

## 3. Plan model (data schema)

### 3.1 Entities

```
OperatorPreset { id, nameFa, nameEn, nameRu, kind: MNO|MVNO|FIXED|CUSTOM,
                 mccMncHints[], guidance: GuidanceRef, colorToken, iconToken }
LocalSim       { localId, userLabel, slotIndex?, carrierNameSnapshot?,
                 mccMnc?, presetId? }            // doc 13 §5.3
Plan {
  id, simLocalId? | wifiNetworkKey?, presetId, userLabel,
  kind: MOBILE_DATA | FIXED_WIFI | SHARED_GROUP_MEMBER,
  volumeBytes: Long?,              // null = unlimited (fair-use note)
  volumeKind: TOTAL | DOMESTIC_INTL_SPLIT,
  domesticBytes?, internationalBytes?,   // if split; ratio note
  startAtUtc, endAtUtc,            // instants; Jalali display
  timezone: "Asia/Tehran" default,
  windows: QuotaWindow[],          // night/morning/free windows
  rollover: NONE | TO_NEXT_SAME_PLAN | USER_CONFIRMS,
  autoRenew: Boolean (user-stated; reminder only),
  throttleAfterExhaustion: UNKNOWN | STOP | SLOWED(userNote),
  priceToman: Long?,               // optional, user-entered; value stats
  calibration: Calibration?,       // §7
  alertThresholds: [50,80,90,100] default, user-editable,
  createdAt, updatedAt, archivedAt?
}
QuotaWindow {
  id, labelFa,                     // «شبانه», «صبحگاهی», «رایگان»
  startLocalTime, endLocalTime,    // may cross midnight
  daysOfWeek?: set,                // null = every day
  volumeBytes?: Long,              // separate bucket if capped
  kind: SEPARATE_BUCKET | FREE_UNLIMITED | DISCOUNTED,
  appliesTo: ALL | DOMESTIC_ONLY | INTL_ONLY
}
UsageLedgerEntry { planId, windowStartUtc, windowEndUtc,
                   rxBytes, txBytes, source: DEVICE_STATS|MANUAL|CALIBRATION,
                   attribution: EXACT_DEVICE|SIM_ATTRIBUTED|ESTIMATED,
                   simLocalId? }
Calibration { atUtc, operatorRemainingBytes, operatorUsedBytes?,
              source: USER_TYPED, note? }
```

### 3.2 Plan shapes seen in Iran (preset templates)

Templates prefill shape, user fills numbers:
- Monthly volume (۳۰ روزه): e.g. 1–50+ GB shapes.
- Weekly / daily / hourly short plans.
- Night bundle (شبانه, commonly ~02:00–07:00 window shapes;
  exact hours vary by operator/offer — user confirms) [S3].
- Morning bundle (صبحگاهی, e.g. 06:00–12:00 shapes) [S3].
- Combined: main volume + separate night volume.
- Unlimited-with-fair-use / speed-capped after threshold
  (user note; app tracks usage anyway, warns at user threshold).
- Postpaid monthly bill cycle (دائمی): volume + bill date;
  overage cost warning instead of hard stop.
- Prepaid balance (اعتباری): plan + credit balance manual
  tracking (user-typed balance + low-balance reminder;
  app cannot read balance — say so).
- Fixed: monthly volume + night free window + speed tier
  (user-entered Mbps for comparison, labelled user-entered).
- TD-LTE fixed-wireless: large volume / night-heavy shapes.

Price context (dated, not UI): late-2025 comparisons showed
30-day 50 GB mobile bundles roughly in the mid-hundreds of
thousands of toman with per-GB cost falling sharply at larger
volumes, and night/morning bundles far cheaper per GB but
time-restricted [S3][S4]. App must not embed prices as facts;
optional user-entered price enables «هر گیگ برات چقدر افتاد»
and «ارزش حجم باقی‌مونده» stats — computed from user data.

### 3.3 Volume units — the GB trap

Operators market "گیگابایت" with their own byte definition
(10^9 vs 2^30) and rounding. App stores bytes; user entry in
GB/MB with selector «گیگابایت اپراتور (معمولاً ۱۰۰۰ مگابایت)»
default decimal (1000 MB = 1 GB, 1 MB = 10^6 bytes) and advanced
toggle for 1024. Display consistent with entry convention;
advanced view shows exact bytes. Mismatch here is a top cause
of "app says X, operator says Y" — calibration absorbs it,
and help text explains in one fa sentence.

### 3.4 Wi-Fi / fixed plans

Bind to SSID label (user-named «خونه», «محل کار») rather than
BSSID (privacy + router replacement). Usage from Wi-Fi-type
device stats — **only this phone's usage**, not whole household.
Copy must be explicit: «من فقط مصرف همین گوشی رو می‌بینم، نه
بقیه خونه رو؛ برای عدد کل خونه، پنل شرکت اینترنت رو ببین.»
Still useful: phone share, night-window usage, alerts for
phone-heavy users. Never present as household total.

### 3.5 Shared / family plans

Group plan: total volume shared across SIMs/devices user lists.
Phone can only measure itself (+ attributed SIMs in same phone).
Model: group volume, member labels, user-entered other-members
usage via calibration. Prediction uses total known pace with
uncertainty widened; copy explains unknown members.

---

## 4. Accounting engine

### 4.1 Inputs

- Device mobile/Wi-Fi totals + detail buckets from
  `NetworkStatsManager` (doc 13 §3), queried for plan window
  slices split by: quota-window boundaries, SIM-switch moments,
  roaming segments, calibration points.
- Attribution per doc 13 §3.4 (default-data-SIM timeline).
- Manual adjustments (user adds/removes MB with reason note).

### 4.2 Computation (Rust, deterministic, fixture-tested)

```
used(plan, now) =
  calibratedUsedAt(calibration) + deviceUsage(calibration.at .. now)
  // without calibration: deviceUsage(plan.start .. now)
  // split into buckets: main / each quota window / roaming-excluded
remaining = volume − usedMain   (per bucket similarly)
pace = used / elapsedActiveDays (robust: median daily, last 7d + overall)
predictedExhaustion = now + remaining / pace   (range via pace p25/p75)
dailyBudgetToSurvive = remaining / daysLeft
```
Rules: pace ignores first partial day <6 h; spikes flagged not
deleted; prediction suppressed if <24 h data or remaining
unknown; range always with prediction («بین ۱۲ تا ۱۵ آذر»);
if pace = 0, «با این روند تموم نمی‌شه». Night bucket pace only
over window hours. Domestic/intl split: phone cannot classify
traffic destination reliably — **do not fake split accounting**;
track total, let user calibrate split remaining manually,
warn that split plans need operator check. (Destination
classification would need traffic inspection — forbidden.)

### 4.3 Reconciliation display

Plan screen shows, spaciously:
- Big remaining («۳٫۴ گیگ مونده») + ring/bar + days left Jalali
  («تا ۲۸ آذر، ۹ روز دیگه»).
- Used today / this period, pace, predicted end range,
  daily budget («روزی حدود ۳۸۰ مگابایت می‌تونی مصرف کنی تا
  آخر دوره برسه»).
- Bucket rows: main / night / morning each with own bar.
- Source line: «بر اساس مصرف گوشی؛ آخرین عدد اپراتور: ۲ روز
  پیش خودت وارد کردی» + button «عدد اپراتور رو وارد کن».
- Per-app top consumers (usage access) + today timeline.

### 4.4 Edge cases

Plan start before app install/usage grant (partial history
label), clock/timezone change, SIM swap mid-plan, plan edited
retroactively (recompute + note), overlapping plans same SIM
(user chooses active; others archived/queued «بسته بعدی»),
expired plan with rollover prompt, unlimited plan (usage +
fair-use threshold only), exhausted but throttled (speed test
context note), data off / airplane periods (zero usage is
real), hotspot tethering usage included note, VPN overhead
note, roaming exclusion, dual-SIM attribution uncertainty
widening prediction range.

---

## 5. Jalali calendar & time

### 5.1 Conversion

Implement Jalali⇄Gregorian in Rust core (arithmetic calendar,
33-year cycle / Birashk algorithm) with exhaustive tests:
known anchors (e.g. 1403-01-01 = 2024-03-20; 1404-01-01 =
2025-03-21; verify anchors in tests from authoritative
calendar), leap years (Esfand 30), month lengths
(31×6, 30×5, 29/30), round-trip property tests over
1300–1500 SH. No external calendar service; ICU
`PersianCalendar` may cross-check in Android tests but Rust
is source of truth for plan math. fa month names:
فروردین…اسفند; weekday names شنبه…جمعه; week starts شنبه
in fa pickers.

### 5.2 Display & input

- fa UI: Jalali dates everywhere (plan start/end, history,
  alerts, widget), format «۲۸ آذر ۱۴۰۴», relative
  «امروز/فردا/۳ روز دیگه» where helpful. en UI: Gregorian
  with Jalali secondary for plan dates (Iran context);
  ru likewise. User setting can force Gregorian in fa.
- Date picker: Jalali wheel/calendar in fa (custom Compose,
  RTL, spacious, accessible) — platform picker is Gregorian;
  building agent implements Jalali picker with tests +
  screenshot QA. Quick choices: «امروز», «۳۰ روز دیگه»,
  «آخر ماه شمسی», duration presets (۱/۷/۳۰/۹۰ روز).
- Times: 24 h fa («۰۲:۰۰ تا ۰۷:۰۰») with شب/صبح label;
  quota windows crossing midnight handled as one window
  belonging to start date (operator convention may differ —
  user-adjustable note).
- Timezone: plan boundaries in Asia/Tehran wall time
  converted to UTC instants; travel abroad keeps Tehran
  plan logic (operator billing is Tehran-based) with note
  if device timezone differs. Iran DST: abolished since
  2023 (verify at build; use tz database via platform for
  historical conversions, fixed +03:30 assumption only if
  tzdata confirms).
- Numerals: fa digits ۰۱۲۳۴۵۶۷۸۹ option (default on in fa),
  decimal separator «٫», thousands «٬»; Latin digits option;
  bidi-safe formatting tests.

### 5.3 Renewal cycles

Monthly plan ≠ Jalali month necessarily (30-day bundles).
Model duration explicitly; «ماهانه شمسی» cycle option
renews on same Jalali day (clamp Esfand). Reminder before
expiry («بسته‌ات فردا تموم می‌شه؛ تمدیدش کردی؟») with
actions: تمدید شد (new period, rollover prompt) / بعداً /
بسته جدید.

---

## 6. Night / morning / free windows

- Window state live chip on home/plan: «الان تو بازه شبانه‌ای
  (تا ۰۷:۰۰)» / «شبانه از ۰۲:۰۰ شروع می‌شه». Countdown
  computed locally; widget shows window state.
- Accounting split by window (§4.2); separate bucket bars;
  prediction per bucket.
- Reminders (opt-in): window start («شبانه شروع شد؛ دانلود
  سنگین رو بنداز الان»), 15 min before end. Inexact alarms/
  WorkManager (doc 13 §10.5); quiet-hours interaction:
  night reminder at 02:00 only if user explicitly enabled
  that reminder (default off — don't wake people).
- Guidance: suggest scheduling big downloads/updates in
  window; app does not download anything itself.
- Operator window definitions vary and change; templates
  labelled نمونه, user confirms hours from operator app.
  If usage pattern suggests window mismatch (heavy usage
  just outside window draining main bucket), gentle hint:
  «مصرفت ساعت ۱ تا ۲ شب از حجم اصلی کم شده؛ ساعت شبانه‌ات
  رو چک کن» — evidence-based, once.

---

## 7. Calibration flow (trust builder)

Trigger: plan screen button + after alerts + weekly gentle
prompt (max). Steps (spacious, 3 taps):
1. «تو اپ اپراتور چقدر مونده؟» numeric entry GB/MB +
   bucket selector if split/night.
2. Show delta vs estimate: «من ۳٫۱ گیگ حدس زده بودم؛
   اپراتور می‌گه ۲٫۸ گیگ. از این به بعد با عدد اپراتور
   جلو می‌رم.» Delta stored; systematic bias learned
   (operator rounding/definition) as correction factor
   bounded ±20%, shown in advanced, resettable.
3. Future estimates anchor at calibration (§4.2).
Never shame discrepancy; explain causes briefly
(گرد کردن اپراتور، مصرف بقیه دستگاه‌ها، تعریف گیگ).
Calibration history chart = honesty evidence.

---

## 8. Alerts

Thresholds default 50/80/90/100% of main bucket + predicted
exhaustion before period end + expiry tomorrow + night
bucket 90% + roaming detected with plan active.
Each: once per period per threshold (persisted), hysteresis
2% on recalibration re-arm, quiet hours (doc 13 §10.3),
fa copy with remaining + days + action:
- 80%: «۸۰٪ بسته‌ات مصرف شده؛ ۱٫۲ گیگ مونده برای ۹ روز.
  روزی حدود ۱۳۰ مگابایت جا داری.»
- Predicted: «با روند فعلی، بسته‌ات حدود ۲۵ آذر تموم
  می‌شه، ۳ روز قبل از پایان دوره.»
- 100%: «حجم اصلی تموم شد. ممکنه اینترنت قطع یا کند بشه
  یا از شارژت کم بشه؛ اپ اپراتور رو چک کن.» (postpaid
  variant: هزینه اضافه)
Delivery: notification if permitted else in-app banner +
widget state. Alert log in app (what fired when) for trust.
Background check cadence doc 13 §10.1; staleness disclosed
if OEM killed workers («آخرین بررسی ۶ ساعت پیش بود»).

---

## 9. Operator guidance: apps, USSD, support

### 9.1 Guidance content model

Per preset, bundled + dated + verified at release:
```
Guidance { appPackageCandidates[], appNameFa, ussdCodes[{code, purposeFa}],
           supportPhone?, websiteHost?, verifiedAtJalali, sourceNote }
```
Rules:
- Deep-link operator app if installed (`<queries>` package
  visibility, API 30+); else show name + store search guidance
  (Cafe Bazaar / Myket / Play — user choice, no forced store).
- USSD: display code with copy button and «شماره‌گیری»
  using `ACTION_DIAL` with `tel:` URI prefilled — user
  presses call themselves. Never `ACTION_CALL`, never
  auto-execute, never read response. Encode `#` as `%23`
  in URI. Warn: «کد رو خودت شماره‌گیری کن؛ من نمی‌تونم
  جوابش رو بخونم، عددش رو اینجا وارد کن.»
- Codes change; each shown with «آخرین بررسی: …» date and
  «اگه کار نکرد، اپ اپراتور مطمئن‌تره». Building agent
  verifies codes from operator official sources at build
  time and records source in repo docs; **do not copy codes
  from memory/blogs into release**. (This spec intentionally
  does not list codes — unverified codes in spec become
  stale facts in product.)
- Support numbers / complaint path (e.g. regulator 195
  سامانه — verify at build) in help, neutral factual.
- DNS resolvers Shecan/403.online guidance: doc 03 §7.1;
  neutral labelling, no circumvention instructions.

### 9.2 What guidance never does

No login forms, no credential fields, no WebView of operator
account, no SMS permission, no accessibility automation,
no "check balance for you" claim.

---

## 10. Multi-SIM plan UX

- Home: active data SIM plan card primary; second SIM plan
  compact row; swipe/segment to switch (spacious, not tabs
  crammed). Labels user-editable («ایرانسل کاری»).
- Data-SIM switch detected ⇒ toast/banner «دیتا رفت رو
  سیم‌کارت ۲؛ حساب بسته‌ها رو جدا نگه می‌دارم» + attribution
  split (§4).
- Compare SIMs (advanced): last comparable speed tests per
  SIM (only if user tested each as data SIM), signal,
  remaining — helps «کدوم سیم‌کارت اینجا بهتره؟» honestly
  with timestamps, no fake live both-SIM speed.
- eSIM + physical, SIM absent, PIN-locked states designed.

---

## 11. Onboarding (first success <60 s)

1. Welcome fa, one sentence promise, «شروع کنیم».
2. Auto-detect: network state + operator hint (no permission
   yet beyond normal) → «الان با وای‌فای/ایرانسل وصلی».
3. Choice cards (max 3): «تست سرعت بگیرم», «بسته‌ام رو
   تنظیم کنم», «فقط وضعیت رو ببینم».
4. Plan setup: preset tap → volume → duration → start
   (defaults today/30d) → usage-access explanation+Settings
   flow (skippable: «بعداً؛ دستی وارد می‌کنم»).
5. Done state with remaining ring (estimated) + alert
   opt-in (notification permission in context).
Skip everywhere; no account; fa default with language
picker visible (fa/en/ru).

---

## 12. Test fixtures (Iran/plans)

1. Jalali conversion anchors + leap + round-trip property.
2. Plan scenarios: 30d main+night, morning bucket, split
   domestic/intl calibration-only, shared group, postpaid
   cycle, fixed Wi-Fi, unlimited fair-use, rollover,
   expiry during quiet hours, SIM switch mid-period,
   roaming exclusion, calibration bias learning bounds.
3. Pace/prediction: steady, weekend-heavy, spike, zero,
   exhausted-early, night-only usage.
4. Alert firing: thresholds once-only, hysteresis,
   recalibration re-arm, quiet hours, permission denied.
5. Guidance: app installed/not, USSD dial intent encoding,
   stale-date display.
6. fa formatting: numerals, bidi, Jalali dates, RTL
   screenshot tests for plan/home/widget.

---

## 13. Sources

- [S1] Digiato — Iran telecom report spring 2025 (CRA data:
  MCI ~54%, Irancell ~42%, Rightel ~3.5%): https://digiato.global/report/iran-telecom-report-2025-spring/
- [S2] Idea Agency — Iran internet access summer 2024
  (operator shares, 4G dominance): https://ideaagency.net/iran-internet-access-2024-summer/
- [S3] Nabz-e Gheymat — mobile/fixed tariffs incl. night
  (02:00–07:00) and morning (06:00–12:00) bundle shapes,
  Azar 1405 sample: https://nabzgheymat.ir/%d8%aa%d8%b9%d8%b1%d9%81%d9%87-%d8%a7%db%8c%d9%86%d8%aa%d8%b1%d9%86%d8%aa-%d9%87%d9%85%d8%b1%d8%a7%d9%87-%d9%88-%d8%ab%d8%a7%d8%a8%d8%aa-%d8%ac%d8%af%d9%88%d9%84-%d9%82%db%8c%d9%85%d8%aa-%d8%a7/
- [S4] 9PC — mobile bundle price comparison Azar 1405
  (night/morning separated from all-day): https://9pc.ir/%d8%a7%d8%b1%d8%b2%d8%a7%d9%86%d8%aa%d8%b1%db%8c%d9%86-%d8%a7%db%8c%d9%86%d8%aa%d8%b1%d9%86%d8%aa-%d8%b3%db%8c%d9%85%da%a9%d8%a7%d8%b1%d8%aa%db%8c-%d8%b2%d9%85%d8%b3%d8%aa%d8%a7%d9%86-%db%b1/
- [S5] Irancell official — bundle announcement (historical
  shapes/windows; verify current at build): https://irancell.ir/b/8572/%d8%a7%db%8c%d8%b1%d8%a7%d9%86%d8%b3%d9%84-%d8%a8%d8%b3%d8%aa%d9%87%d9%87%d8%a7%db%8c-%d8%a7%db%8c%d9%86%d8%aa%d8%b1%d9%86%d8%aa-%d8%a7%d8%b1%d8%b2%d8%a7%d9%86-%d9%85%d8%b9%d8%b1
- Platform/usage sources: doc 13 §15.

Research date: 2026-12-24. Operator codes, app packages,
MCC-MNC, window hours, and plan shapes must be re-verified
from official operator sources at each release; bundled
guidance carries its verification date in-app.

---

## Appendix A — Release verification checklist (operators)

Before every release, building agent/owner verifies and
dates in-repo (source URL + Jalali date):
- [ ] Operator app names/packages (همراه من، ایرانسل من،
      رایتل من، شاتل) on Bazaar/Myket/Play.
- [ ] USSD codes per preset from official operator pages
      only; remove any unverifiable code.
- [ ] MCC-MNC hints incl. Shatel Mobile/MVNO behaviour on
      real SIMs if available.
- [ ] Night/morning template hours labelled نمونه still
      plausible; adjust templates, never promise.
- [ ] Support/complaint numbers (operator + regulator).
- [ ] Shecan/403.online resolver addresses/labelling if
      bundled; otherwise custom-entry only.
- [ ] Jalali anchors for current/next year vs official
      calendar; DST/tzdata status.
- [ ] fa strings review by native speaker for plan/alert/
      guidance copy; en/ru completeness.

## Appendix B — Example plan setups (fixtures)

1. Irancell prepaid: 10 GB / 30 d main + 20 GB night
   02:00–07:00 separate bucket; alerts 80/90/100;
   calibration weekly.
2. Hamrah-e Aval postpaid: 20 GB Jalali-month cycle,
   overage warning, bill-day reminder.
3. Rightel morning: 15 GB 06:00–12:00 + 2 GB all-day.
4. Shatel Mobile dual-SIM second SIM: 5 GB / 30 d,
   attribution approximate label, manual calibration.
5. Home fixed Wi-Fi: 200 GB/month + night free
   02:00–08:00, phone-only usage disclaimer, LAN test.
6. Shared family: 50 GB group, 3 members, other-member
   usage by calibration, widened prediction.
