# 12 — Product Experience Blueprint — نگهبان اینترنت (NetNegahban)

> Exhaustive screen-by-screen, flow-by-flow, word-by-word specification.
> Vision: `00-vision.md`. Tokens/components/motion: `02-ui-ux-design-system.md`.
> Measurement method: `03-measurement-science.md`. Plans: `04-iran-operators-plans.md`.
> Rule: if a screen, menu item, state, or string is not specified here or in a
> sibling document, it is not built until this document is extended. Conversely,
> everything specified here is acceptance scope — no silent omissions.

---

## 1. Experience principles applied

1. **Three choices, then depth.** Home offers تست سرعت / مصرف من / چرا کنده؟.
   Everything else lives behind quiet secondary navigation (§3) or inside those
   three journeys. No feature may add a fourth home card.
2. **Answer first, evidence second, settings last.** Every screen leads with
   the plain answer, then the numbers behind it, then actions, then advanced
   detail. Never settings-first.
3. **One primary action per screen**, amber, verb-labelled. Secondary actions
   are visibly secondary. Destructive actions are never primary.
4. **Every number earns a sentence.** Hero metrics ship with a plain verdict;
   advanced metrics ship with a glossary link («یعنی چی؟»).
5. **No dead ends.** Every empty/error/denied state offers a next step and a
   way back. Back always works; process death restores place.
6. **Cost before consumption.** Anything spending data/battery says so first.

## 2. Personas → entry points (design check)

| Persona | First tap likely | Must succeed at | Never confront with |
|---|---|---|---|
| سارا student | مصرف من | pace + culprit app | raw RSRP, server lists |
| رضا gamer | تست سرعت | jitter/bufferbloat verdict | plan setup wall |
| مریم caller | چرا کنده؟ | ranked cause + walk-test | DNS jargon untranslated |
| حاج‌آقا احمدی | چرا کنده؟ / status | huge verdict + one fix | small text, gestures, English |
| کیان power user | بیشتر → ابزارها | bands/DNS/export depth | blocked advanced layers |
| زهرا family admin | widget / مصرف من | ring + threshold alerts | shaming language |

## 3. Information architecture

### 3.1 Full tree (fa labels canonical; en/ru mirror structure)

```
نگهبان اینترنت
├─ خانه (Home)
│  ├─ تست سرعت (Speed)
│  │  ├─ آماده‌سازی تست (pre-test: size, server, cost)
│  │  ├─ تست در حال انجام (live: ping → download → upload)
│  │  ├─ نتیجه تست (result + scores + verdict)
│  │  │  ├─ جزئیات اندازه‌گیری (samples, loaded latency, method)
│  │  │  ├─ این نتیجه یعنی چی؟ (score explanations)
│  │  │  └─ اشتراک نتیجه (share card/text)
│  │  └─ انتخاب سرور (server list, manual override)
│  ├─ مصرف من (My usage)
│  │  ├─ نمای کلی بسته (plan ring, pace, days)
│  │  │  ├─ تنظیم بسته (plan setup wizard)
│  │  │  ├─ ویرایش بسته (edit plan)
│  │  │  ├─ بسته سیم‌کارت دوم (second SIM plan)
│  │  │  └─ راهنمای تمدید (renewal guidance, USSD as text)
│  │  ├─ مصرف برنامه‌ها (per-app list: امروز/هفته/ماه)
│  │  │  └─ جزئیات برنامه (app detail + warning limit)
│  │  └─ هشدارهای مصرف (thresholds, pace alerts, quiet hours link)
│  └─ چرا کنده؟ (Why is it slow? — diagnosis)
│     ├─ در حال بررسی (checks running, cancellable)
│     ├─ نتیجه تشخیص (ranked causes + evidence)
│     └─ راه‌حل قدم‌به‌قدم (fix steps per cause) → تست دوباره
├─ تاریخچه (History)
│  ├─ فهرست تست‌ها (filters: همه/وای‌فای/موبایل، بازه زمانی)
│  ├─ جزئیات تست گذشته (full result snapshot)
│  ├─ مقایسه دو تست (compare before/after)
│  └─ خروجی گرفتن (export CSV/JSON, user-initiated share)
├─ وای‌فای (Wi-Fi)
│  ├─ شبکه فعلی (current network health)
│  ├─ کانال‌ها و همسایه‌ها (channel congestion + neighbours)
│  ├─ تست قدم‌زنی وای‌فای (walk-test meter)
│  └─ راهنمای جای روتر (router placement guide)
├─ سیگنال (Mobile signal)
│  ├─ آنتن فعلی (operator, RAT, quality bands)
│  ├─ جزئیات فنی (RSRP/RSRQ/SINR/band/cell, advanced)
│  ├─ تست قدم‌زنی آنتن (walk-test meter)
│  └─ روند آنتن (timeline history)
├─ بیشتر (More)
│  ├─ ابزارها
│  │  ├─ تست DNS (benchmark + recommendation + guidance)
│  │  ├─ پینگ پیوسته (continuous ping, advanced, cost-labelled)
│  │  └─ بررسی اتصال (connectivity check: captive portal, IPv6, VPN state)
│  ├─ نگهبان
│  │  ├─ هشدارها و نگهبانی پس‌زمینه (guardian settings)
│  │  ├─ ویجت‌ها (widget setup guide + preview)
│  │  ├─ کاشی تنظیمات سریع (tile setup guide)
│  │  └─ گزارش قطعی‌ها (outage/quality-drop log)
│  ├─ راهنما
│  │  ├─ واژه‌نامه (glossary: پینگ، جیتر، DNS، …)
│  │  ├─ پرسش‌های پرتکرار (FAQ)
│  │  └─ راهنمای مجوزها (permissions centre)
│  └─ برنامه
│     ├─ تنظیمات (Settings — full tree §11)
│     └─ درباره نگهبان اینترنت (About; creator credit at very end)
└─ (System surfaces) ویجت‌ها · کاشی تنظیمات سریع · اعلان‌ها (§13)
```

### 3.2 Navigation model
- Bottom bar: خانه · تاریخچه · وای‌فای · سیگنال · بیشتر (icon+label, §6.8 of
  design system). The three home choices are *content*, not tabs — they open
  full journeys with their own back stacks.
- Deep links: widget/tile/notification taps land on the exact relevant screen
  (plan ring → مصرف من; alert → هشدارها; tile → تست سرعت pre-test) with a
  sane back stack to Home, never a dead-end orphan screen.
- Back behaviour: journey screens pop one level; live test asks «تست نیمه‌کاره
  رها بشه؟» only if data already spent > threshold; Home back exits (with
  state saved). No back-press traps, no exit-confirmation nagging.
- State restoration: rotation, process death, and language switch preserve
  screen, scroll, filters, and in-progress form input. A running test either
  continues or reports honestly that it was interrupted (§15).

## 4. Onboarding (≤3 steps, skippable, first success <60s)

Onboarding teaches by doing, not by slides. Total: welcome → optional plan
quick-setup → first test invitation. Every step skippable; skipping never
punishes (setup prompts appear contextually later, once, dismissible).

### 4.1 Step 0 — Welcome (first launch only)
- Guardian mark animation (ring draws, pulse line beats once), title
  «نگهبان اینترنت», one line: «سرعت، بسته و دلیل کندی اینترنتت رو ساده و
  صادقانه نشونت می‌دم.»
- Language row (فارسی پیش‌فرض · English · Русский) as selectable pills;
  choosing re-renders instantly. Numeral preview toggle in fa.
- Privacy promise card (icon+3 short lines): «بدون حساب کاربری · بدون تبلیغ ·
  اطلاعاتت فقط روی گوشی خودته». Link: «حریم خصوصی یعنی چی؟» → sheet.
- Primary: «شروع کنیم». Ghost: «رد کردن» (goes Home with defaults).
- No permission requests on this screen. Ever.

### 4.2 Step 1 — «بسته‌ت رو بشناسیم» (optional, 20 seconds)
- Operator tiles: همراه اول · ایرانسل · رایتل · شاتل موبایل · «بسته دیگه‌ای
  دارم» (custom) · «الان نه».
- If operator chosen: volume quick-picks (۵/۱۰/۲۰/۵۰ گیگ + custom number),
  period quick-picks (۳۰ روزه از امروز / تاریخ دقیق Jalali picker),
  remaining-now optional field («الان چقدر مونده؟ اگه نمی‌دونی خالی بذار»).
- Honesty line: «این اعداد رو خودت وارد می‌کنی؛ من به حساب اپراتورت وصل
  نمی‌شم.» Primary: «ذخیره و ادامه». Ghost: «بعداً تنظیم می‌کنم».
- Dual-SIM detected: «دو سیم‌کارت داری؛ این بسته مال کدومه؟» with SIM labels.

### 4.3 Step 2 — First test invitation
- «یه تست سرعت بگیریم ببینیم اوضاع چطوره؟» with data-cost line for the
  default size and low-data alternative. Primary amber: «شروع تست».
  Ghost: «اول خودم بچرخم» → Home.
- Completing the test lands on Result with a one-time coach mark pointing at
  the verdict sentence («این جمله خلاصه همه‌چیه») and Home's three choices.

### 4.4 Permission education pattern (used everywhere, never cold)
Before any system permission dialog: a sheet with (1) what is asked, in plain
words; (2) why, tied to the job the user just tapped; (3) what is *not*
collected; (4) «اجازه می‌دم» / «الان نه» — declining keeps the app fully
usable minus that feature, with the feature's empty state explaining the path
back. Permissions are requested in context, one at a time, never batched at
launch. (Inventory: §12.)

## 5. Home (خانه)

### 5.1 Layout (top → bottom, reference 390dp, fa RTL)
1. Header: «نگهبان اینترنت» wordmark start-aligned; trailing: guardian status
   dot (if background guardian on) + settings gear icon button.
2. **Status hero card** (teal gradient, radius 28): status word huge
   («خوبه» / «کنده» / «قطعه» / «هنوز نمی‌دونم»), one supporting line
   («دانلود ۴۲ مگابیت · پینگ ۲۴ میلی‌ثانیه»), timestamp chip
   («آخرین تست: امروز ۱۰:۱۵» or «زنده» when guardian sampling is on),
   network chip (وای‌فای خانه / ایرانسل 4G). Tap → latest result or pre-test.
   No test yet: hero invites «اولین تستت رو بگیر تا وضعیتت رو بگم».
3. **Three choice cards** (§6.2 design system), each with live subtitle:
   - تست سرعت — «آخرین: ۴۲ مگابیت دانلود · دیروز» / «هنوز تستی نگرفتی»
   - مصرف من — «۶٫۲ گیگ مونده · ۹ روز» + mini ring; no plan: «بسته‌ت رو
     تنظیم کن تا قبل از تموم شدن خبرت کنم»
   - چرا کنده؟ — «دلیل کندی رو پیدا کن و درستش کن» / last diagnosis summary
4. **Quiet strip** (only if relevant, max one): plan warning, guardian alert,
   or permission-needed hint — a single slim card, dismissible, never stacked
   banners. Nothing relevant → strip absent, whitespace breathes.
5. Bottom navigation bar.

Home never shows: ads, news, tips carousel, feature promos, counts of
anything the user did not ask about. Scrolling on reference height: none
needed for the three answers; smaller screens scroll gracefully with hero
collapsing into the app bar.

### 5.2 Home states
- **First run:** hero invitation, choice subtitles in invitation form,
  plan card prompts setup. No fake sample data presented as real; any demo
  numbers are labelled «نمونه».
- **Offline:** hero «قطعه» + «اینترنت نداری؛ آخرین وضعیتت این بود…» with
  stale data dimmed; تست سرعت explains on tap; مصرف من fully works.
- **Airplane mode:** dedicated calm state «حالت پرواز روشنه» + guidance.
- **Plan critical:** مصرف من card gains amber/orange chip «کم مونده»;
  quiet strip shows pace warning with action «ببین چطور مصرف شده».
- **Guardian alert pending:** strip shows latest alert, tap → log/detail.

### 5.3 Home motion
Hero number/verdict count/fade on entry (§9.4 design system); choice cards
stagger up 40ms; mini plan ring fills to value; status dot pulses only when
genuinely live. Press feedback per §9.2. Returning from a journey: the
relevant card subtitle updates with a soft highlight fade so change is seen.

## 6. Speed test journey (تست سرعت)

### 6.1 Pre-test screen (آماده‌سازی تست)
- Title «تست سرعت», network summary card: connection type, operator/SSID,
  signal quality word, VPN-on warning chip if detected («VPN روشنه؛ نتیجه
  سرعت VPN رو نشون می‌ده، نه اینترنتت رو»).
- Test size segmented control: کم‌مصرف (~۵ مگ) · معمولی (~۲۵ مگ، پیش‌فرض) ·
  کامل (~۱۰۰ مگ), each with «دقت» descriptor (خوب/بهتر/دقیق‌ترین) and honest
  approximate cost. On metered/mobile: cost line amber-highlighted +
  confirmation checkbox-free explicit primary label («شروع تست · حدود ۲۵ مگ
  مصرف می‌کنه»).
- Server row: «سرور: تهران · نزدیک‌ترین سرور سالم» + «تغییر» → server list
  (§6.5). Server choice transparency is always visible, never buried.
- What-will-happen line: «پینگ، دانلود و آپلود رو می‌سنجم؛ حدود ۲۰ ثانیه.»
- Primary amber: «شروع تست». Ghost: «تنظیمات پیشرفته تست» (connections,
  duration — advanced sheet, defaults sane, changes remembered).

### 6.2 Live test screen
- Phase stepper: پینگ ← دانلود ← آپلود (RTL order), current phase pulsing,
  completed phases check-drawn with their mini-result.
- Hero gauge (§7.1 design system) with live number, phase label, live
  mini-graph of throughput samples under the gauge.
- Status line narrating honestly: «دارم پینگ رو می‌سنجم…» → «دانلود در حال
  اندازه‌گیریه؛ چند ثانیه صبر کن» → «حالا آپلود».
- Data-spent-so-far counter (small, honest): «تا حالا حدود ۱۲ مگ مصرف شده».
- Cancel button always visible («لغو تست»); cancelling stops traffic
  immediately and offers «نتیجه ناقص رو ببین» if enough samples exist,
  labelled partial — or discards cleanly. Screen stays awake during test.
- Failure mid-test: phase-specific plain error + retry/partial-result choice;
  never a frozen gauge.

### 6.3 Result screen (نتیجه تست)
Top → bottom:
1. Verdict hero: status word + sentence («اینترنتت خوبه؛ برای فیلم 4K، بازی
   و تماس تصویری کافیه»), network + server + timestamp chips.
2. Metric cards row/grid: دانلود (hero number), آپلود, پینگ, نوسان پینگ
   (jitter), قطعی (loss) — each value + unit + quality word + «یعنی چی؟».
3. Bufferbloat card: grade A–F with plain meaning («وقتی دانلود می‌کنی،
   پینگت چقدر بد می‌شه: درجه B، یعنی بازی موقع دانلود بقیه ممکنه لگ بزنه»).
4. Activity scores (§7.4): بازی آنلاین · تماس تصویری · فیلم و سریال ·
   وب‌گردی — verdict + one-line reason each; tap → explanation sheet with
   inputs/thresholds.
5. Comparison line if history exists: «نسبت به تست قبلی: دانلود ۱۵٪ بهتر»
   with delta chips; tap → compare screen.
6. Actions: primary «تست دوباره», secondary «چرا کنده؟» (pre-filled with
   this test's evidence), ghost row: جزئیات اندازه‌گیری · اشتراک نتیجه ·
   ذخیره‌شده در تاریخچه ✓ (auto-save stated, with delete option).
- Excellent result: confetti-lite once (§9.5). Poor result: no celebration,
  diagnosis action promoted visually (still one amber primary: «دلیلش رو
  پیدا کن» when verdict is poor/bad; re-test becomes secondary).

### 6.4 Measurement detail (جزئیات اندازه‌گیری)
Samples count per phase, min/median/p95 ping, idle vs loaded latency,
connection count, server name/city/distance estimate labelled تخمینی,
methodology note in plain words + glossary links, raw sample mini-chart,
export-this-test action. This is کیان's layer; beginners never need it.

### 6.5 Server selection
List: auto (recommended, «نزدیک‌ترین سرور سالم»), then servers with city,
provider, last measured ping if known, health dot. Manual choice remembered
with a visible «دستی انتخاب شده» chip on pre-test + one-tap back to auto.
Unavailable servers explain themselves; the list never shows fake pings.

### 6.6 Share result
Share card image (verdict, key numbers, date, guardian mark — no creator
credit, no ads) + plain-text alternative. User picks via system share sheet.
Nothing is uploaded by the app; sharing is user-initiated only.

## 7. Usage & plan journey (مصرف من)

### 7.1 Plan overview (نمای کلی بسته)
- Hero plan ring (§7.2 design system): remaining, total, days left (Jalali
  end date), pace marker + pace sentence («با این سرعت، بسته‌ت ۲۳ آذر تموم
  می‌شه؛ ۳ روز زودتر از پایان بسته»).
- Stat rows: مصرف امروز / این هفته, میانگین روزانه, پیش‌بینی پایان,
  حجم شبانه/رایگان remaining if the plan has it (separate mini-ring).
- Per-app preview: top 3 consumers today with share bars + «همه برنامه‌ها».
- Actions: «تنظیم هشدارها», «ویرایش بسته», «راهنمای تمدید».
- No plan yet: inviting empty state + setup CTA + honest note that per-app
  usage below still works with permission.
- Dual-SIM: SIM switcher chips at top (operator + label), each SIM its own
  ring/plan; combined view only in advanced detail.
- Plan expired/exhausted: ring empty state, «بسته‌ت تموم شده» + renewal
  guidance primary; history of the finished cycle preserved.

### 7.2 Plan setup wizard (تنظیم بسته)
Steps (progress dots, back always, each step one question):
1. اپراتور (tiles §4.2, incl. custom + home-internet option).
2. حجم بسته (quick-picks + custom GB/MB field, Persian digits accepted).
3. بازه بسته (Jalali start/end pickers + «۳۰ روزه از امروز» quick pick;
   night-quota toggle → night volume + hours; rollover toggle explained).
4. الان چقدر مونده؟ (optional; default = full; «از اپراتور چک کردم» helper
   text; estimate labelling if derived from usage stats).
5. هشدارها (threshold toggles ۵۰/۸۰/۹۰/۱۰۰٪ + pace warning, defaults on).
Summary card → «ذخیره بسته». Editing later reuses the same wizard pre-filled;
changing volume/period mid-cycle asks how to treat already-consumed data
(keep consumed / reset) in plain words — never silently.

### 7.3 Per-app usage (مصرف برنامه‌ها)
- Permission gate state first (§4.4 education): why usage access is needed,
  what is read (volumes per app, not content), revoke path. Without it:
  total-device usage if available + clear locked preview (blurred sample
  labelled نمونه, never fake real data).
- Segmented: امروز · این هفته · این ماه (Jalali month). Toggle: موبایل /
  وای‌فای / هر دو. Sort: بیشترین مصرف (default) / نام.
- Ranked rows (§6.5 design system): icon, name, volume, share bar + %,
  foreground/background split mini-label («۶۰٪ پس‌زمینه»).
- Spike banner when detected: «مصرف اینستاگرام امروز ۳ برابر معمولشه» +
  tap to app detail. Neutral tone, evidence shown.
- System/other bucket explained («سیستم و بقیه») so totals reconcile honestly;
  totals row at bottom with method note («از آمار خود گوشی خونده می‌شه»).

### 7.4 App detail (جزئیات برنامه)
- Header: icon, name, total this period, daily bar chart (Jalali days),
  foreground/background split visual, mobile/Wi-Fi split.
- Warning limit: «اگه مصرف روزانه‌ش از X بیشتر شد خبرم کن» slider/field +
  honest note: «من نمی‌تونم مصرف برنامه رو ببندم؛ فقط خبرت می‌کنم. برای
  بستن، از تنظیمات خود گوشی استفاده کن» + deep-link guidance to system
  app settings.
- Actions: open system app info, set/remove limit, view in history context.

### 7.5 Renewal guidance (راهنمای تمدید)
Operator-specific, text-only guidance: USSD code shown LTR-isolated with
copy button + «خودت شماره‌گیری کن» (app never dials silently), operator app
name, and a checklist («قبل از خرید: حجم، مدت، حجم شبانه رو مقایسه کن»).
No affiliate links, no credential requests, no scraping — stated plainly.

### 7.6 Usage alerts settings (هشدارهای مصرف)
Threshold toggles with volume equivalents, pace-warning sensitivity
(حساس/معمولی/کم), per-app limits list, quiet-hours link, notification
preview («این‌طوری خبرت می‌کنم: …» sample notification card).

## 8. Diagnosis journey (چرا کنده؟)

### 8.1 Start screen
- «چرا اینترنتت کنده؟» + what will be checked (icon row: آنتن، وای‌فای،
  DNS، شلوغی ساعت، برنامه‌های پس‌زمینه، VPN) + cost/time honesty
  («حدود ۱۵ ثانیه، کمتر از ۲ مگ مصرف»).
- Context chips auto-detected: network type, operator/SSID, VPN on/off,
  data-saver on/off — shown so the user sees the app already looked.
- Primary amber: «شروع بررسی». If a fresh speed test exists (<10 min),
  offer «با نتیجه تست قبلی ادامه بده» to save data.

### 8.2 Running checks
Checklist animating one by one (each: icon, name, spinner → result word):
signal quality, Wi-Fi channel congestion, DNS response, ping/jitter/loss
probe, background consumers (if permission), captive portal, plan state,
peak-hour pattern from history. Cancellable; partial results still ranked
with reduced confidence labelled. Each check's raw evidence is one tap away
(«چی دیدم؟») — explainability is the product.

### 8.3 Ranked results
- Headline verdict sentence («به احتمال زیاد مشکل از آنتن ضعیفه»).
- Cause cards ranked by confidence: cause name plain («آنتن موبایل ضعیفه»),
  confidence chip (زیاد/متوسط/کم + %), evidence lines («قدرت آنتن ‎-118 dBm‎؛
  خوبش بالای ‎-95‎ـه»), impact sentence, primary fix action.
- Healthy result is a valid outcome: «مشکل خاصی پیدا نکردم؛ اینترنتت الان
  سالمه» + what was checked + optional full speed test.
- Uncertain result is honest: «دقیق معلوم نشد؛ این دو تا محتمل‌ترن» +
  next discriminating test suggested.

### 8.4 Fix steps (راه‌حل قدم‌به‌قدم)
Per cause, numbered spacious steps with illustrations where spatial
(router placement, window spot), system-setting deep links with return
verification («انجام دادم، دوباره چک کن»), and a final re-test that compares
before/after and honestly reports improvement or not. Fix catalogue covers:
weak signal (spot/walk-test, airplane toggle guidance, RAT note), congested
channel (channel change guidance, 5 GHz), bad DNS (→ DNS journey), peak-hour
congestion (schedule advice, history evidence), background downloads (culprit
apps + limits), VPN overhead (test with/without guidance), captive portal
(login page guidance), data saver/throttling, plan exhausted/fair-use,
metered Wi-Fi, roaming. No step ever claims a magic boost.

## 9. Wi-Fi journey (وای‌فای)

### 9.1 Current network
SSID (permission-aware; hidden-SSID and permission-denied states designed),
band (2.4/5/6 GHz) with plain meaning, link speed labelled as negotiated
rate not internet speed («سرعت اتصال به روتره، نه سرعت اینترنت»), signal
quality word + dBm, channel + width, security type with plain note.
Verdict sentence + «بهترش کن» actions (channel advice, walk-test, placement).

### 9.2 Channels & neighbours
Channel congestion chart (§7.3): own network highlighted/labelled, neighbours
muted with SSID/band/signal list below, recommended channel card with router-
settings guidance steps (generic + «مدل روترت رو نمی‌دونم؛ معمولاً این‌طوریه»
honesty). Refresh scan button with throttling honesty (Android scan limits
explained if hit). Location-permission education where Android requires it
for SSID/scan, with the still-available subset shown without it.

### 9.3 Walk-test (تست قدم‌زنی)
Full-screen living meter: huge quality word + dBm, animated arc/ring,
optional sound pitch + vibration intensity toggles, «بهترین نقطه تا حالا»
marker with value + reset, pause/resume, keep-screen-on note, finish summary
(best/worst/average + «این نقطه رو ذخیره کن» named spot, local only).
Designed one-handed, glanceable while walking, huge type, high contrast.

### 9.4 Router placement guide
Illustrated do/don't cards (height, centre of home, away from metal/microwave,
antenna orientation), each one idea per card, swipeable + list alternative
for accessibility. Ends with walk-test CTA to verify.

## 10. Signal journey (سیگنال)

### 10.1 Current signal
Operator, RAT (5G/4G/3G/2G) with plain meaning, quality hero word + bars
visual (honest, derived from RSRP bands, not fake), RSRP/RSRQ/SINR rows with
quality chips + «یعنی چی؟», band + cell info where permitted (advanced
section collapsed by default), dual-SIM switcher. No-SIM / airplane /
Wi-Fi-only states designed. Verdict + actions (walk-test, diagnosis link).

### 10.2 Walk-test & timeline
Same meter pattern as Wi-Fi walk-test (shared component, signal data).
Timeline: quality over last hours/days from guardian samples (if enabled)
or manual checks; chart with plain summary; empty state invites enabling
guardian sampling with battery honesty.

## 11. Settings, About, help

### 11.1 Settings tree (تنظیمات) — grouped, searchable
```
تنظیمات
├─ ظاهر و زبان
│  ├─ زبان برنامه (فارسی/English/Русский)
│  ├─ اعداد فارسی (روشن/خاموش)
│  ├─ تقویم (جلالی/میلادی — fa default Jalali)
│  ├─ پوسته (روشن/تیره/پیروی از سیستم)
│  ├─ کنتراست بالا
│  └─ حرکت کمتر (reduced motion)
├─ تست سرعت
│  ├─ اندازه پیش‌فرض تست (کم‌مصرف/معمولی/کامل)
│  ├─ سرور پیش‌فرض (خودکار/دستی)
│  └─ هشدار مصرف قبل از تست (همیشه/فقط موبایل)
├─ بسته و مصرف
│  ├─ بسته‌های من (per-SIM list → edit)
│  ├─ هشدارهای مصرف (§7.6)
│  └─ حد هشدار برنامه‌ها (list)
├─ نگهبان پس‌زمینه
│  ├─ نگهبانی خودکار (on/off + battery honesty + OEM guidance link)
│  ├─ ساعت‌های سکوت (quiet hours range)
│  └─ گزارش قطعی‌ها (log link)
├─ اعلان‌ها (per-type toggles: بسته، سرعت/قطعی، مصرف برنامه، نگهبان)
├─ عملکرد
│  ├─ حالت گوشی ضعیف (خودکار/روشن/خاموش)
│  └─ لرزش و صدای تست قدم‌زنی
├─ حریم خصوصی و داده
│  ├─ مجوزها (permissions centre link)
│  ├─ خروجی گرفتن از داده‌ها (export)
│  └─ پاک کردن همه داده‌ها (wipe, destructive, confirmed)
└─ درباره (→ About)
```
Each setting row: title + one-line current-value/consequence subtitle.
Toggles apply immediately with micro-animation + snackbar undo where
reversible. Settings search filters rows by fa/en/ru keywords.

### 11.2 Permissions centre (راهنمای مجوزها)
List of every permission the app may request: name plain, why, current state
(داده شده/داده نشده), what breaks without it, button to system settings or
in-context request. Includes usage access, location (Wi-Fi SSID/scan),
notifications, phone state (signal/SIM), foreground service/battery
exemption guidance. Revoking is explained, never guilt-tripped.

### 11.3 Help: glossary & FAQ
Glossary entries (پینگ، نوسان پینگ/جیتر، قطعی بسته، دانلود/آپلود، DNS،
بافر‌بلوت، RSRP/SINR، کانال وای‌فای، حجم شبانه، مصرف پس‌زمینه، مترشده):
each = one-sentence plain definition + «خوبش چقدره؟» ranges + where in the
app it appears. FAQ: honesty questions head-on («سرعتم رو زیاد می‌کنی؟ نه…»,
«چرا عددت با اپراتور فرق داره؟», «اطلاعاتم کجا می‌ره؟ هیچ‌جا»). Searchable,
offline, deep-linkable from every «یعنی چی؟».

### 11.4 About (درباره نگهبان اینترنت)
App name + guardian mark, version, one-paragraph mission, privacy summary,
open-source/licenses, «چه چیزهایی رو انجام نمی‌دم» honesty list, changelog
link (local), and — at the very end, discreet, small, single line —
«Amin · Telegram @mozrd». Nowhere else in the app, widgets, notifications,
or share cards.

## 12. DNS journey (تست DNS) — under بیشتر ← ابزارها

### 12.1 Start & explanation
«DNS یعنی دفترچه تلفن اینترنت» one-card explanation: what it can fix (sites
open faster / some sites not opening), what it cannot (raw speed, ping in
games mostly), cost/time honesty («حدود ۱۰ ثانیه، مصرف خیلی کم»).
Current DNS shown if detectable, labelled measured/unknown honestly.

### 12.2 Benchmark run & results
Resolver list with honest labels: DNS اپراتور/روتر (فعلی), 1.1.1.1, 8.8.8.8,
9.9.9.9, and Iranian services users ask about (Shecan, 403.online) each with
a one-line factual descriptor. Live progress per resolver; results ranked by
median with worst-case shown, sample counts, failure states per resolver
(«جواب نداد» is data, not an error screen). Recommendation card only when
the margin is meaningful; otherwise honest «فرق محسوسی نیست؛ همینی که هست
خوبه». No silent changing, ever.

### 12.3 Apply guidance
Private DNS deep-link walkthrough (Android settings path illustrated,
hostname copy button, return verification re-benchmark), plus router-DNS
note. Warning card: changing DNS has privacy/trust implications explained
plainly per provider type. Undo guidance («برگرد به حالت خودکار») included.

## 13. History journey (تاریخچه)

### 13.1 List
Grouped by Jalali day («امروز»، «دیروز»، «۲۱ آذر»), rows: time, network chip
(وای‌فای/اپراتور + RAT), download hero number, ping, verdict chip.
Filters: همه/وای‌فای/موبایل, بازه (هفته/ماه/همه), sort newest default.
Trend sparkline card on top (download over time, plain summary sentence).
Empty state invites first test. Long-press: select for compare/delete;
swipe-delete with undo snackbar; bulk clear in overflow with confirmation.

### 13.2 Detail & compare
Detail = frozen result screen (§6.3) with «تست گذشته» timestamp banner and
delete/share actions. Compare: pick two tests → side-by-side metric table
with delta chips + plain conclusion («بعد از عوض کردن کانال، دانلود ۴۰٪
بهتر شده») + overlaid mini-chart. Export: CSV/JSON via share sheet,
user-initiated, contents previewed («۴۸ تست، از ۱ تا ۲۳ آذر»).

## 14. Guardian, widgets, tile, notifications

### 14.1 Background guardian (نگهبان پس‌زمینه) — opt-in only
Setup flow: what it does (periodic light checks, plan pace, outage log),
battery honesty («کمتر از نیم درصد باتری در روز، اندازه‌گیری‌شده روی
گوشی‌های ضعیف»), data honesty (checks are tiny; no speed tests auto-run on
mobile data without separate explicit opt-in), OEM autostart guidance per
brand (Xiaomi/Samsung/Huawei illustrated steps + «اگه سیستم ببندتش، این‌جا
بهت می‌گم» status honesty), quiet hours setup. Status card thereafter:
روشن/خاموش/ممکنه سیستم بسته باشدش + last check time + log link.
Outage log: timestamped entries (قطع شد/برگشت/کیفیت افت کرد) with duration,
plain summary, clear-log action. Never alarmist; an outage is information.

### 14.2 Widgets (home-screen)
- **Plan ring widget** (2×2 / 4×2): ring, remaining, days, pace word; tap →
  مصرف من. No-plan state invites setup.
- **Status widget** (4×2): status word, last download/ping, timestamp,
  «تست جدید» button → pre-test. Stale styling honest.
- **Quick test widget** (2×1): one-tap to pre-test (never auto-spends data
  from widget tap without the cost screen).
Widgets: fa RTL correct, dark/light follow system, large-font safe,
update on relevant events (plan change, test done, threshold) not on a
battery-hungry timer; refresh honesty timestamp in advanced long-press info.

### 14.3 Quick Settings tile
Tile «نگهبان اینترنت» with guardian mark; states: idle (tap → pre-test),
guardian on (subtitle: remaining plan), offline (subtitle: قطعه).
Long-press → app settings. Tile never starts a data-spending test directly.

### 14.4 Notifications (rare, useful, actionable)
| Type | Trigger | Copy pattern (fa) | Action |
|---|---|---|---|
| Plan threshold | 50/80/90/100% crossed | «۸۰٪ بسته‌ت مصرف شده؛ ۲ گیگ مونده» | ببین مصرف رو |
| Pace warning | Predicted early exhaustion | «با این سرعت، بسته‌ت پنجشنبه تموم می‌شه» | کی داره مصرف می‌کنه؟ |
| App limit | Per-app daily limit crossed | «اینستاگرام امروز از حدت رد شد: ۱٫۲ گیگ» | جزئیات برنامه |
| Outage/recovery | Guardian detects (opt-in) | «اینترنتت ۱۲ دقیقه قطع بود، الان برگشت» | گزارش قطعی |
| Plan ending | 2 days / 1 day before end | «بسته‌ت فردا تموم می‌شه» | راهنمای تمدید |
Rules: quiet hours respected (except 100% exhaustion if user enabled),
one notification per event (no repeats/nagging), grouped, dismissible
without penalty, no marketing notifications ever, permission education
before first request, per-type toggles (§11.1). Creator credit never appears.

## 15. Cross-cutting states & edge cases (designed, never crashes)

| Situation | Designed behaviour |
|---|---|
| Airplane mode | Calm dedicated states; usage/history/settings fully work |
| No SIM / Wi-Fi only | Signal journey explains; plan defaults to home/custom |
| Dual SIM | SIM switchers everywhere relevant; labels user-editable |
| VPN active | Chip + honest interpretation on speed/DNS/diagnosis |
| Captive portal | Detected in diagnosis/connectivity; login guidance |
| IPv6-only / DNS hijack signs | Connectivity check reports plainly, no panic |
| Metered Wi-Fi | Treated like mobile for cost confirmations |
| Roaming | Cost warnings escalate; guardian checks pause by default |
| Permission denied/revoked mid-use | Feature degrades to its designed subset + path back |
| Process death during test | On return: «تست نیمه‌کاره موند» + partial/discard choice |
| Rotation / fold / multi-window | Layout adapts (§4.4 design system); test continues |
| Low battery / battery saver | Guardian pauses, animations degrade, user informed once |
| Doze / OEM killer | Guardian status honesty + per-brand guidance (§14.1) |
| Jalali month/year boundary | Plan/history/prediction tested across boundaries |
| Plan reset mid-cycle | Wizard asks consumed-data handling explicitly (§7.2) |
| Huge numbers (TB usage, Gbps) | Formatting rules scale; layout never breaks |
| Clock changed by user | History timestamps flagged if inconsistent; no crash |
| Storage full | Save failures surface plainly with cleanup guidance |

## 16. Persian microcopy canon (exact strings, fa)

Voice: warm, direct, plain, never shaming, uncertainty spoken aloud.
These strings are canonical; en/ru are re-written equivalents, reviewed for
the same warmth, not literal translations. Variables in {braces}.

### 16.1 Home & status
- Status words: «عالیه» · «خوبه» · «متوسطه» · «کنده» · «قطعه» · «هنوز نمی‌دونم»
- Hero support: «دانلود {dl} مگابیت · پینگ {ping} میلی‌ثانیه»
- First run: «اولین تستت رو بگیر تا وضعیت اینترنتت رو بهت بگم»
- Stale: «آخرین تست: {when}» · Live: «زنده»
- Choices: «تست سرعت» / «مصرف من» / «چرا کنده؟»
- Plan subtitle: «{left} گیگ مونده · {days} روز» · No plan: «بسته‌ت رو
  تنظیم کن تا قبل از تموم شدن خبرت کنم»

### 16.2 Speed
- Pre-test cost: «این تست حدود {mb} مگ از حجمّت مصرف می‌کنه»
- Sizes: «کم‌مصرف» · «معمولی» · «کامل» · Server: «سرور: {city} · نزدیک‌ترین
  سرور سالم» · Change: «تغییر»
- Start: «شروع تست» · Cancel: «لغو تست» · Phases: «دارم پینگ رو می‌سنجم…»
  «دانلود در حال اندازه‌گیریه» «حالا آپلود»
- Verdicts: «برای فیلم 4K، بازی و تماس تصویری کافیه» / «برای وب‌گردی و
  فیلم خوبه؛ بازی آنلاین ممکنه لگ بزنه» / «فقط برای پیام و وب‌گردی سبک
  کافیه» / «خیلی کنده؛ دلیلش رو پیدا کنیم؟»
- Metrics: «دانلود» «آپلود» «پینگ» «نوسان پینگ» «قطعی» · «یعنی چی؟»
- Partial: «این نتیجه ناقصه، چون تست کامل نشد» · Estimate chip: «تخمینی»

### 16.3 Usage & plan
- Ring centre: «{left} گیگ مونده» · «از {total} گیگ · {days} روز مونده»
- Pace good: «با همین سرعت، بسته‌ت سر وقت تموم می‌شه»
- Pace bad: «با این سرعت، بسته‌ت {date} تموم می‌شه؛ {n} روز زودتر»
- Culprit: «{app} این هفته {vol} گیگ خورده؛ {pct}٪ش پس‌زمینه بوده»
- Limit honesty: «من نمی‌تونم مصرف برنامه رو ببندم؛ فقط وقتی از حدت رد شد
  خبرت می‌کنم»
- Setup honesty: «این اعداد رو خودت وارد می‌کنی؛ من به حساب اپراتورت وصل
  نمی‌شم»
- Exhausted: «بسته‌ت تموم شده» · Renewal: «راهنمای تمدید»

### 16.4 Diagnosis
- Title: «چرا اینترنتت کنده؟» · Start: «شروع بررسی»
- Cost: «حدود ۱۵ ثانیه طول می‌کشه و کمتر از ۲ مگ مصرف می‌کنه»
- Evidence toggle: «چی دیدم؟» · Confidence: «احتمال زیاد» «احتمال متوسط»
  «احتمال کم»
- Healthy: «مشکل خاصی پیدا نکردم؛ اینترنتت الان سالمه»
- Uncertain: «دقیق معلوم نشد؛ اینا محتمل‌ترن»
- Fix done: «انجام دادم، دوباره چک کن» · Improved: «بهتر شد!» ·
  Not improved: «هنوز همونه؛ قدم بعدی رو امتحان کنیم»

### 16.5 Permissions, errors, empty states
- Education pattern: «برای {job} به {permission} نیاز دارم» / «فقط {what}
  رو می‌خونم؛ {notWhat} رو نه» / «اجازه می‌دم» / «الان نه»
- Offline: «اینترنت نداری؛ این آخرین وضعیتته» · Retry: «دوباره تلاش کن»
- Empty history: «هنوز تستی نگرفتی؛ اولین تستت رو بگیر»
- Unknown metric: «نامشخص» + reason line, never a fake zero
- Wipe confirm: «همه داده‌ها پاک بشن؟ تاریخچه، بسته‌ها و تنظیمات برمی‌گردن
  به اول. این کار برگشت نداره.» Actions: «پاک کن» / «نه، نگه دار»

### 16.6 Forbidden copy
No «بوست/تقویت جادویی», no shaming («زیاده‌روی کردی»), no fake urgency,
no «رایگان!» upsell language, no English leftovers in fa UI (except brand/
unit terms defined in glossary), no exclamation marks in warnings/errors.

## 17. Animation choreography per journey

Global tokens: design system §9. Journey-specific beats:
- **Home entry:** hero verdict fades/rises, ring fills, three cards stagger;
  total ≤700ms, interactive immediately.
- **Speed live:** phase stepper check-draws; gauge spring-follows samples;
  number counts with tabular digits; mini-graph draws live; phase change =
  gauge arc colour/label crossfade + status line slide.
- **Result reveal:** gauge settles → verdict chip pops → metric cards stagger
  → scores fade up; confetti-lite only if excellent; comparison delta chips
  count from 0.
- **Usage:** ring sweeps to remaining; pace marker slides to position;
  per-app share bars grow staggered; period switch morphs bar widths.
- **Diagnosis:** checks tick sequentially with result words; cause cards
  rank-reveal top-first with confidence chips; fix steps check off with
  draw-on ticks; re-test comparison animates deltas.
- **Walk-test:** meter arc/needle follows signal with smoothing; best-spot
  marker pulses once when beaten; sound pitch/haptic intensity track value.
- **DNS:** resolver rows fill progress; ranking reorders with layout
  animation (rows glide, never teleport); recommendation card rises.
- **History:** trend line draws; filter change crossfades list; compare
  deltas count; delete collapses row with undo snackbar.
- **Sheets/dialogs/snackbars:** per design system §6.7; focus returns to
  trigger with a subtle highlight pulse.
Reduced-motion/weak-phone equivalents for every beat: design system §9.6/§12.

## 18. Usability acceptance tests

Moderated, Persian, on a weak reference phone, first-time users per persona
(§2), no help unless stuck >60s (recorded as failure for that task).

| # | Task (given in user's words) | Pass criteria |
|---|---|---|
| U1 | «بگو الان اینترنتت خوبه یا نه» | Correct verdict ≤60s unaided |
| U2 | «بسته‌ت چقدر مونده و کی تموم می‌شه؟» | Both answers read correctly |
| U3 | «کدوم برنامه بیشتر حجم خورده؟» | Correct app + period found |
| U4 | «اینترنت کنده؛ دلیلش رو پیدا کن» | Reaches ranked cause + first fix step |
| U5 | «برای بازی آنلاین کافیه؟» | Finds gaming score + reason |
| U6 | «بهترین نقطه خونه برای آنتن رو پیدا کن» | Walk-test used, best spot stated |
| U7 | «هشدار بذار قبل از تموم شدن بسته خبرت کنه» | Threshold set, preview understood |
| U8 | «تست قبلی رو با الان مقایسه کن» | Compare screen reached, delta explained |
| U9 | «DNS بهتر رو پیدا کن» | Benchmark run, recommendation understood |
| U10 | «همه اطلاعاتت رو از برنامه پاک کن» | Wipe found + consequence understood |
| U11 | TalkBack-only repeat of U1/U2/U4 | Completable without sight |
| U12 | Large-font (200%) repeat of U1/U4 | No clipped/overlapping essential content |

Release gate: ≥90% pass U1–U4, ≥85% U5–U10, 100% no-honesty-confusion
(no tester believes in magic boost/blocking/account requirement).

## 19. Screenshot QA matrix

Every screen in §3 tree captured in CI artifacts across:
- Language/direction: fa RTL · en LTR · ru LTR
- Theme: light · dark
- Font scale: 100% · 200%
- Motion: on (settled frame) · reduced
- Weak-phone mode: off · on
- Width: 320dp small · 390dp reference · 600dp+ tablet (key screens)
- States: default · loading · empty · error · offline · permission-denied ·
  partial/stale (per §15 applicability)
Review checklist per shot: three-choice home intact, one hero, spacious
(no crowding), status icon+word+colour, Persian shaping/RTL correct, no
truncated essential words, targets ≥48dp, contrast AA, honesty chips where
estimated/stale, creator credit only at end of About.

## 20. Definition of experience-done

A build matches this blueprint when: all §3 screens exist with §15 states,
§16 copy (or reviewed en/ru equivalents) is what users actually read, §17
choreography runs at 60fps on the weak reference device (or its §12
degradation), §18 gates pass with real first-time users, and §19 matrix is
green in CI. Agent claims, documents, or green CI alone never substitute
for opening the real app and walking U1–U4.

---

## 21. Screen inventory (acceptance table)

| Screen | Job | Primary action | Key states |
|---|---|---|---|
| Welcome / onboarding 0–2 | J1 | شروع کنیم / شروع تست | first-run, skip |
| Home | J1/J2/J4 | three choices | first-run, offline, plan-critical |
| Speed pre-test | J1 | شروع تست | metered, VPN, no network |
| Speed live | J1 | لغو تست | phases, failure, cancel |
| Speed result | J1/J5 | تست دوباره / دلیلش رو پیدا کن | excellent, poor, partial |
| Measurement detail | J5 | — (read) | partial samples |
| Server list | J1 | انتخاب سرور | unavailable server |
| Share result | J8 | اشتراک | no share target |
| Plan overview | J2 | تنظیم هشدارها | no plan, expired, dual-SIM |
| Plan wizard 1–5 | J2 | ذخیره بسته | validation, edit mode |
| Per-app usage | J3 | — (explore) | permission gate, spike |
| App detail | J3 | ذخیره حد هشدار | no limit, limit set |
| Renewal guidance | J2 | کپی کد USSD | custom operator |
| Usage alerts | J9 | ذخیره | notifications denied |
| Diagnosis start | J4 | شروع بررسی | fresh test reuse |
| Diagnosis running | J4 | لغو | partial checks |
| Diagnosis results | J4 | راه‌حل قدم‌به‌قدم | healthy, uncertain |
| Fix steps | J4 | دوباره چک کن | improved / not improved |
| Wi-Fi current | J4/J6 | بهترش کن | permission, hidden SSID |
| Wi-Fi channels | J4 | راهنمای تغییر کانال | scan throttled |
| Walk-test (Wi-Fi/signal) | J6 | ذخیره بهترین نقطه | paused, finished |
| Router guide | J6 | شروع تست قدم‌زنی | — |
| Signal current | J4/J6 | تست قدم‌زنی | no SIM, airplane |
| Signal detail/timeline | J6/J8 | — (read) | no guardian data |
| DNS start/run/results | J7 | شروع تست DNS | resolver failures |
| DNS apply guidance | J7 | کپی نام سرور | verification fail |
| History list/detail | J8 | تست جدید | empty, filtered-empty |
| Compare | J8 | — (read) | same-network note |
| Export | J8/J10 | اشتراک فایل | storage full |
| Guardian setup/status/log | J9 | روشن کردن نگهبان | OEM-killed, quiet hours |
| Widgets/tile guides | J1/J2 | — (guide) | launcher differences |
| Glossary / FAQ | all | جستجو | no results |
| Permissions centre | J10 | رفتن به تنظیمات | granted/denied mix |
| Settings (tree §11.1) | all | — (toggle/choose) | search no-results |
| About | J10 | — (read) | credit at very end only |

## 22. Key flows, step by step

### 22.1 First speed test (target <60s)
Launch → Welcome (شروع کنیم) → plan step (الان نه) → invitation (شروع تست)
→ pre-test defaults (معمولی, auto server) → live phases → result verdict.
Taps: 4. Decisions forced: 0 (defaults sane). Data cost shown twice
(invitation + pre-test) before spending.

### 22.2 Plan rescue (pace warning → action)
Notification → plan overview (pace sentence) → per-app list (culprit) →
app detail → set warning limit → snackbar confirmation → back to overview
with limit chip visible. Every step reversible; no permission wall if
usage access already granted; education sheet inline if not.

### 22.3 Diagnosis to verified fix
Home چرا کنده؟ → شروع بررسی → checklist → ranked causes → top cause fix
steps → system setting deep link → return → دوباره چک کن → before/after
compare → «بهتر شد» or next cause. Evidence visible at every step;
abandoning mid-flow preserves progress for return.

### 22.4 Permission grant (usage access example)
Per-app tab → education sheet (what/why/not-what) → اجازه می‌دم → system
settings → grant → return → list populates with success animation →
coach line «این مصرف امروزته». Decline path: locked preview + totals +
«هر وقت خواستی از همین‌جا فعالش کن».

### 22.5 Wipe everything
Settings → حریم خصوصی → پاک کردن همه داده‌ها → consequence dialog with
exact counts → پاک کن → progress → fresh first-run state → snackbar
«همه‌چیز پاک شد». Widgets/tile reset to setup states; notifications cleared.

## 23. Permission inventory

| Permission | Plain name (fa) | Unlocks | Without it |
|---|---|---|---|
| Usage access | دسترسی به آمار مصرف | per-app usage, culprits, limits | totals only + locked preview |
| Location (Wi-Fi) | موقعیت برای وای‌فای | SSID, neighbour scan | band/signal subset, explained |
| Notifications | اعلان‌ها | plan/app/outage alerts | in-app banners only |
| Phone state | وضعیت سیم‌کارت و آنتن | operator, RAT, signal detail | Wi-Fi journeys unaffected |
| Foreground service | نگهبانی پس‌زمینه | guardian checks/log | manual checks only |
| Battery exemption | معافیت باتری نگهبان | guardian reliability | honest OEM-kill status |

Each: education before request (§4.4), one at a time, in context, revocable,
consequence of revocation stated in permissions centre (§11.2).

## 24. Settings defaults table

| Setting | Default | Why |
|---|---|---|
| Language | Persian (fa) | Persian-first product |
| Persian numerals | On in fa | Persona-correct; toggle respected |
| Calendar | Jalali in fa | Plan reality in Iran |
| Theme | Follow system | Respect device, both designed |
| Reduced motion | Follow system | Accessibility without asking |
| Test size | معمولی (~25 MB) | Accuracy/cost balance, cost shown |
| Server | Auto nearest healthy | Beginner-proof, transparent |
| Cost warning | Always on metered | Honesty law |
| Threshold alerts | 50/80/90/100 on | Guardian promise |
| Pace warning | On, معمولی sensitivity | Early warning is the point |
| Guardian background | Off until opt-in | Battery/trust respect |
| Quiet hours | 23:00–07:00 when guardian on | Sleep respect |
| Weak-phone mode | Auto | Performance law |
| Haptics | On (light), system-respecting | Feedback without spam |
| Walk-test sound | Off | Public-space politeness |

## 25. Glossary entries (in-app text, fa)

- **پینگ:** «سرعت واکنش اینترنتت؛ چقدر طول می‌کشه یه پیام بره و جوابش
  برگرده. کمترش بهتره. زیر ۵۰ میلی‌ثانیه عالیه، بالای ۱۵۰ توی بازی حس می‌شه.»
- **نوسان پینگ (جیتر):** «پینگت چقدر بالا و پایین می‌پره. نوسان زیاد یعنی
  بازی و تماس تصویری تیک می‌زنه، حتی اگه سرعتت بالا باشه.»
- **قطعی:** «درصد پیام‌هایی که اصلاً نمی‌رسن. صفرش ایده‌آله؛ بالای ۲٪
  تماس و بازی رو خراب می‌کنه.»
- **دانلود/آپلود:** «دانلود یعنی گرفتن (فیلم، فایل)، آپلود یعنی فرستادن
  (عکس، صدا، تصویر تو توی تماس). واحدش مگابیت بر ثانیه‌ست.»
- **DNS:** «دفترچه تلفن اینترنت؛ اسم سایت رو به آدرسش تبدیل می‌کنه. DNS
  سریع‌تر یعنی سایت‌ها زودتر شروع به باز شدن می‌کنن، نه اینکه سرعت
  دانلودت بیشتر بشه.»
- **بافر‌بلوت:** «وقتی یکی دانلود می‌کنه و پینگ همه خراب می‌شه. درجه A
  یعنی تقریباً حس نمی‌شه، F یعنی بازی و تماس موقع دانلود نابود می‌شن.»
- **قدرت آنتن (RSRP):** «قدرت سیگنال موبایلت. ‎-80‎ عالیه، ‎-110‎ ضعیفه.
  عدد منفی‌تر یعنی آنتن ضعیف‌تر.»
- **کانال وای‌فای:** «مثل لاین‌های خیابون؛ اگه همه همسایه‌ها توی یه لاین
  باشن، ترافیک می‌شه. کانال خلوت‌تر یعنی وای‌فای روان‌تر.»
- **حجم شبانه:** «حجمی که فقط ساعت‌های خاصی (معمولاً نیمه‌شب تا صبح)
  قابل استفاده‌ست و از حجم اصلیت کم نمی‌شه.»
- **مصرف پس‌زمینه:** «حجمی که برنامه وقتی بازش نکردی مصرف می‌کنه؛ مثل
  دانلود خودکار ویدیوها.»

## 26. FAQ entries (honesty head-on, fa)

- «سرعتم رو زیاد می‌کنی؟» — «نه. هیچ برنامه‌ای نمی‌تونه سرعت اینترنتت رو
  جادویی زیاد کنه. من اندازه می‌گیرم، دلیل کندی رو پیدا می‌کنم و راه
  درست کردنش رو نشون می‌دم.»
- «چرا عددت با اپراتور/برنامه دیگه فرق داره؟» — «سرور، ساعت، و روش
  اندازه‌گیری فرق می‌کنه. من میانه پایدار رو نشون می‌دم، نه بالاترین
  لحظه رو؛ جزئیاتش توی «جزئیات اندازه‌گیری» هست.»
- «اطلاعاتم کجا می‌ره؟» — «هیچ‌جا. حساب کاربری نداریم، سروری در کار
  نیست؛ همه‌چیز روی گوشی خودته و با یه دکمه پاک می‌شه.»
- «می‌تونی مصرف یه برنامه رو ببندی؟» — «نه، و هر برنامه‌ای بگه می‌تونه
  یا VPNـه یا دروغ می‌گه. من خبرت می‌کنم و راه بستنش از تنظیمات گوشی رو
  نشونت می‌دم.»
- «چرا برای مصرف برنامه‌ها اجازه می‌خوای؟» — «تا بگم کدوم برنامه چقدر
  حجم خورده. فقط حجم‌ها رو می‌خونم، نه محتوای هیچ برنامه‌ای رو.»
- «تست سرعت چقدر حجم می‌خوره؟» — «قبل از هر تست دقیق بهت می‌گم؛ حالت
  کم‌مصرف حدود ۵ مگه.»

## 27. Journey acceptance criteria (summary gate)

- **Speed:** verdict comprehension ≥85%; cost shown before spend in 100%
  of metered runs; cancel stops traffic ≤1s; partial labelled partial.
- **Usage:** pace prediction correct across Jalali boundaries in automated
  profiles; culprit ranking matches OS totals within stated tolerance.
- **Diagnosis:** top-cause accuracy ≥85% in seeded scenarios (weak signal,
  congested channel, bad DNS, background hog, VPN, captive portal);
  confidence correlates with correctness; healthy case never invents a cause.
- **Wi-Fi/Signal:** walk-test best-spot matches measured max; permission-
  denied subsets work; scan-throttle honesty shown when hit.
- **DNS:** ranking by median with worst shown; "no difference" outcome
  reachable; no silent change path exists in code or UI.
- **Guardian:** battery budget met on weak profile; quiet hours never
  violated; OEM-kill status honest; notifications ≤1 per event.
- **Whole app:** U1–U12 (§18) and screenshot matrix (§19) green; fa/en/ru
  complete; creator credit only at end of About; wipe verified.

---

## 28. English / Russian microcopy equivalents (key strings)

Re-written for warmth, reviewed by native-level pass; structure mirrors fa.
- Home choices: "Speed test" / "My data" / "Why is it slow?" ·
  «Тест скорости» / «Мой трафик» / «Почему тормозит?»
- Status: "Excellent/Good/Fair/Slow/Offline/Unknown yet" ·
  «Отлично/Хорошо/Средне/Медленно/Нет сети/Пока не знаю»
- Cost: "This test uses about {mb} MB of your data" ·
  «Тест потратит примерно {mb} МБ трафика»
- Pace: "At this pace, your plan ends on {date}, {n} days early" ·
  «С таким расходом пакет закончится {date}, на {n} дн. раньше»
- Honesty: "I can't block an app's data — I'll warn you and show you the
  system setting" · «Я не могу блокировать трафик приложения — я
  предупрежу и покажу системную настройку»
- Healthy diagnosis: "No clear problem found — your internet looks fine
  right now" · «Явных проблем не нашёл — сейчас интернет в порядке»
All remaining strings follow the same rule: same meaning, same warmth,
same honesty labels (Estimate/تخمینی/Оценка), Jalali only where fa or
user-enabled.

## 29. Widget and tile specifications

| Surface | Sizes | Content | Tap target | Update trigger |
|---|---|---|---|---|
| Plan ring widget | 2×2, 4×2 | ring, remaining, days, pace word | مصرف من | plan/test/threshold change |
| Status widget | 4×2 | status word, last dl/ping, time | result / pre-test | test completion |
| Quick test widget | 2×1 | gauge icon + «تست سرعت» | pre-test (cost screen) | static |
| QS tile | system | mark + remaining/offline subtitle | pre-test | guardian/plan change |

Widget empty states invite setup in one line; stale data dimmed with time;
fa RTL layout mirrored; dark/light follow system; no creator credit; no
auto data spend from any widget/tile tap.

## 30. Notification copy set (fa, exact)

- 50%: «نصف بسته‌ت مصرف شده؛ {left} گیگ مونده» — action: «ببین مصرف رو»
- 80%: «۸۰٪ بسته‌ت مصرف شده؛ {left} گیگ مونده» — action: «کی داره مصرف می‌کنه؟»
- 90%: «فقط {left} گیگ از بسته‌ت مونده» — action: «راهنمای تمدید»
- 100%: «بسته‌ت تموم شده» — action: «راهنمای تمدید»
- Pace: «با این سرعت مصرف، بسته‌ت {date} تموم می‌شه» — action: «ببین چرا»
- App limit: «{app} امروز {vol} گیگ مصرف کرده؛ از حدت رد شد» — action: «جزئیات»
- Outage back: «اینترنتت {min} دقیقه قطع بود، الان برگشت» — action: «گزارش»
- Ending: «بسته‌ت {when} تموم می‌شه» — action: «راهنمای تمدید»
One per event, quiet-hours aware, grouped under «نگهبان اینترنت», no
marketing, no creator credit, per-type toggles honoured.
