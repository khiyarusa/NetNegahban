# 00 — Vision — نگهبان اینترنت (NetNegahban)

> Status: authoritative product vision. Every feature, screen, string, and animation
> in this repository must trace back to a line in this document. If a proposed
> feature cannot name the user job it serves here, it does not get built.
> Companion documents: `02-ui-ux-design-system.md` (how it looks and moves),
> `12-product-experience-blueprint.md` (every screen, flow, and word).

---

## 1. One-sentence product

**نگهبان اینترنت** is a Persian-first Android guardian that tells a person in Iran,
in three seconds and in plain Persian, three things: *is my internet good right
now, how much of my data plan is left, and what exactly should I do if it is slow*
— honestly, offline-first, privately, and beautifully, even on a weak old phone.

English gloss for store listings and the English UI: *NetNegahban — your internet
guardian: speed, data plan, and plain-language diagnosis for Iran.*

## 2. The three-second promise

The home screen answers, without scrolling, tapping, or thinking:

1. **الان اینترنتم چطوره؟** — one honest status word + one number that matters
   (e.g. «خوبه · دانلود ۴۲ مگابیت» or «کنده · پینگ ۱۸۰ میلی‌ثانیه»).
2. **چقدر از بسته‌م مونده؟** — remaining volume + days, as a ring a child can read
   (e.g. «۶٫۲ گیگ از ۱۰ گیگ · ۹ روز مونده»).
3. **اگه کنده، چرا؟** — one tap starts a diagnosis that ends in a ranked,
   evidence-backed cause and a concrete fix, never a shrug.

If any release makes one of these three answers slower, noisier, or less honest,
that release is a regression regardless of what else it adds.

## 3. Why this product exists (the real pain in Iran)

- Data plans are finite, metered, and expensive relative to income. Running out
  mid-month — or discovering an app silently ate 3 GB overnight — is a real,
  recurring, money-shaped pain. Operator apps report balances but rarely explain
  *pace* ("at this speed you run out on the ۲۳rd") or *culprits* per app.
- "Internet is slow" has at least nine different causes (weak signal, congested
  Wi-Fi channel, bad DNS, peak-hour cell congestion, background downloads, VPN
  overhead, captive portal, data-saver throttling, exhausted fair-use quota).
  Existing speed-test apps print numbers and stop. The user still does not know
  what to *do*.
- Most speed/usage tools are English-first, ad-heavy, account-hungry, visually
  dated, and heavy on exactly the phones their users own: 2–3 GB RAM devices,
  old Android versions, full storage, cracked screens, bright sunlight.
- Persian users deserve a tool that speaks their language first — correct RTL,
  Jalali dates, Persian numerals when wanted, Iranian operators by name — not a
  translated afterthought with mirrored bugs.
- Trust is scarce. "Booster" and "optimizer" apps lie. A guardian that never
  fakes a number, never asks for an account, and works offline earns the right
  to stay installed.

## 4. Product principles (non-negotiable, in priority order)

### P1. Beginner brain never hangs
A first-time user, a grandparent, a tired person at 1 a.m. — each must succeed
without instructions. Home has **at most three main choices**. One hero metric
per screen. Advanced detail is one deliberate tap deeper, never on the surface.
Every technical term is either replaced by plain Persian or explained inline the
first time it appears («پینگ یعنی سرعت واکنش اینترنتت»).

### P2. Honest numbers, always
- A measurement is labelled a measurement; an estimate is labelled «تخمینی».
- Sample counts, server name/city, and confidence are shown for every test.
- If the device cannot measure something (no permission, no sensor, OEM block),
  the UI says so in plain Persian and explains what would unlock it. It never
  invents, interpolates silently, or shows a stale number as if it were live.
- No fake "boost", no fake blocking of apps, no inflated counts, no dark patterns.

### P3. Spacious, tidy, lively
Generous breathing room, one clear focal point, and purposeful animation on
every button, panel, transition, and state change. The app must feel alive and
modern — never dead, dry, grey, or cluttered. Delight is a feature; clutter is
a bug. (Full rules: `02-ui-ux-design-system.md`.)

### P4. Weak phones are first-class citizens
Cold start, RAM, battery, APK size, and frame rate budgets are acceptance gates
(`06-performance-budgets.md`), tested on a low-end profile, not on a flagship.
A beautiful animation that drops frames on a 2 GB phone is a failed animation.

### P5. Persian first, genuinely multilingual
Persian (fa, RTL) is the design language; layouts are designed RTL-first and
mirrored for LTR, not the reverse. English and Russian are complete, first-class
translations — every string, every state, every error — not partial fallbacks.

### P6. Offline and private by architecture
No account, no cloud, no ads, no analytics/tracking SDKs, no traffic interception.
All history and usage data stay on the device. The network is touched only for
tests the user explicitly starts, and the expected data cost is shown *before*
the test starts. One-tap wipe deletes everything.

### P7. Guidance, not magic
The app explains and guides; it does not silently change system settings, DNS,
or operator plans. Where Android requires the user to act (Private DNS screen,
usage-access permission, OEM autostart), the app walks them there step by step
and verifies the result when they return.

### P8. Respect attention and battery
Background guardianship is opt-in, battery-budgeted, quiet-hours aware, and
honest about what OEM battery killers may do to it. Notifications are rare,
useful, and actionable — a guardian that nags gets uninstalled.

## 5. Personas

Personas are design tools, not marketing fiction. Each names a device class, a
plan reality, a literacy level, and the moment the app must win.

### 5.1 سارا — the everyday student (primary persona)
- 21, university student in Mashhad, mid-range Samsung (3 GB RAM), Irancell
  prepaid, buys 10–20 GB monthly packs, heavy Instagram/Telegram/WhatsApp use,
  dorm Wi-Fi in the evening.
- Pain: pack ends five days early every month; does not know which app ate it.
- Win moment: opens the app, sees «با این سرعت، بسته‌ت ۴ روز زودتر تموم می‌شه»,
  taps, sees the top culprit app and a per-app warning she can set in 10 seconds.
- Design implications: pace prediction and per-app usage are home-adjacent;
  Jalali dates; warnings before, not after, exhaustion.

### 5.2 رضا — the gamer (ping persona)
- 26, Tehran, Hamrah-e Aval + home fiber, plays online shooters/football,
  cares about ping stability more than raw download.
- Pain: "speed is 80 Mbps but the game lags" — jitter and bufferbloat, unnamed.
- Win moment: gaming score explains «پینگت خوبه ولی نوسانش بالاست؛ موقع دانلود
  بقیه، بازی لگ می‌زنه» with loaded-latency evidence.
- Design implications: jitter/loss/bufferbloat are first-class results with
  plain verdicts; history comparison before/after a fix.

### 5.3 مریم — the remote worker / caller (reliability persona)
- 34, Isfahan, home ADSL/fiber Wi-Fi, daily video calls, weak signal in her
  work room.
- Pain: calls freeze; router is in another room; does not know if it is Wi-Fi,
  DNS, or the ISP.
- Win moment: diagnosis ranks «وای‌فای ضعیفه توی این اتاق» first, walk-test
  meter guides her to the good spot, 5 GHz advice is concrete.
- Design implications: Wi-Fi analysis and walk-test must be delightful and
  usable one-handed while walking; diagnosis evidence must be readable.

### 5.4 حاج‌آقا احمدی — the low-literacy elder (simplicity persona)
- 63, small city, old 2 GB phone, large font enabled, uses WhatsApp video calls
  with grandchildren, son buys his pack.
- Pain: "internet doesn't work" could be anything; English apps are unusable;
  small grey text is invisible.
- Win moment: three big choices, huge readable status, one tap on «چرا کنده؟»
  ends with «آنتن ضعیفه؛ نزدیک پنجره بهتره» and a big «فهمیدم» button.
- Design implications: 48dp+ targets, large-text survival, TalkBack, no jargon,
  no gesture-only actions, Persian numerals default-on option respected.

### 5.5 کیان — the power user / tinkerer (depth persona)
- 29, developer, dual-SIM, VPN sometimes on, wants bands, RSRP/SINR, DNS
  medians, CSV export, per-SIM plans.
- Pain: consumer apps hide everything; pro tools are ugly, English, ad-ridden.
- Win moment: advanced layers exist, are accurate, exportable — and never leak
  onto the beginner surface.
- Design implications: progressive disclosure must be real depth, not a teaser;
  every advanced number carries units, samples, and methodology notes.

### 5.6 زهرا — the shopkeeper / family admin (guardian persona)
- 40, runs a small shop, family of four on one home connection + her mobile
  pack, pays for everyone.
- Pain: children streaming 4K on mobile data; surprise exhaustion; nobody
  admits anything.
- Win moment: plan ring on the home-screen widget, threshold notifications,
  per-app truth without accusing anyone.
- Design implications: widgets and notifications are core surfaces, not extras;
  language stays neutral, never shaming («مصرف بالاست», never «زیاده‌روی کردی»).

### Anti-personas (explicitly not served)
- Anyone wanting VPN/circumvention, traffic interception, or per-app blocking
  via VPN tricks. The app will say plainly that it does not do this.
- Anyone wanting operator-account scraping or credential-based balance checks.
  Never ask for operator passwords; never scrape.
- Benchmark-chasers wanting inflated peak numbers. We report steady medians.

## 6. Jobs to be done

| # | Job (user's words) | Surface that owns it | Done when |
|---|---|---|---|
| J1 | «ببینم الان اینترنتم خوبه یا نه» | Home status + Speed | Verdict in ≤3 s, one tap to full test |
| J2 | «بسته‌م کی تموم می‌شه؟» | Usage / plan ring | Remaining + predicted end date, Jalali |
| J3 | «کی داره حجممو می‌خوره؟» | Per-app usage | Ranked culprits, today/week/month |
| J4 | «چرا کنده؟ درستش کن» | Diagnosis | Ranked cause + fix steps + re-test |
| J5 | «برای بازی/تماس/فیلم کافیه؟» | Scores on result | Per-activity verdict, explained |
| J6 | «کجای خونه آنتن/وای‌فای بهتره؟» | Walk-tests | Live meter, best-spot memory |
| J7 | «DNS عوض کنم بهتر می‌شه؟» | DNS benchmark | Honest median/worst + guidance |
| J8 | «قبلاً بهتر بود؟ ثابت کن» | History/compare | Trend + before/after, export |
| J9 | «قبل از تموم شدن بسته خبرم کن» | Guardian/alerts | Threshold + pace warnings |
| J10 | «بدون اینترنت هم کار کنه، اطلاعاتم پیش خودم بمونه» | Whole app | Offline states, wipe, no account |

Every screen in `12-product-experience-blueprint.md` declares which job(s) it
serves. A screen serving no job is deleted, not decorated.

## 7. Signature moments (what users will describe to friends)

1. **The three-second home.** Open → status word, plan ring, three big choices.
   Nothing to learn. This is the screenshot people share.
2. **The honest verdict.** Not "42.7 Mbps" alone, but «برای فیلم 4K و بازی خوبه؛
   برای تماس تصویری هم اوکیه» — numbers translated into life.
3. **The culprit reveal.** «اینستاگرام این هفته ۳٫۴ گیگ خورده؛ ۶۰٪ش پس‌زمینه بوده»
   with a gentle, one-tap warning limit.
4. **The diagnosis that ends in action.** Ranked causes, evidence, fix steps,
   and a «دوباره تست کن» button that proves the fix worked (or honestly says
   it did not).
5. **The walk-test.** A living meter with optional sound/vibration that turns
   finding the good corner of the house into a 30-second game.
6. **The early warning.** «با این سرعت مصرف، بسته‌ت پنجشنبه تموم می‌شه، نه
   یکشنبه» — days before the surprise, with the pace shown.

## 8. Scope

### 8.1 In scope (the guardian's territory)
- Speed test: download, upload, idle ping, jitter, packet loss, loaded latency
  (bufferbloat grade), per-activity scores, server transparency, data-cost
  warning, low-data mode, cancel anytime, history + comparison + export.
- Data-plan guardianship: Iranian operator presets (همراه اول، ایرانسل، رایتل،
  شاتل موبایل) + fully custom plans, Jalali periods, night/free quotas,
  rollover, multi-SIM, pace prediction, threshold warnings, renewal guidance
  (USSD/app shown as text/deep-link guidance only).
- Per-app usage: today/week/month, Wi-Fi vs mobile, foreground/background,
  spike detection, per-app warning limits (notification only — honest about
  not blocking).
- Diagnosis engine: explainable rules over signal, Wi-Fi channel congestion,
  DNS health, peak-hour congestion, background consumers, VPN overhead,
  captive portal, data-saver, roaming, plan exhaustion.
- Wi-Fi analysis: current network, channel congestion graph, neighbours,
  2.4 vs 5 GHz advice, walk-test, router placement guidance.
- Mobile signal: operator, RAT (3G/4G/5G), band, RSRP/RSRQ/SINR with plain
  quality bands, cell info where permitted, walk-test, timeline history.
- DNS benchmark: honest resolver list, median + worst case, recommendation,
  Private DNS guidance, plain explanation of what DNS can and cannot fix.
- Guardian layer: opt-in background checks, outage/quality-drop log, plan
  alerts, quiet hours, home-screen widgets, Quick Settings tile, notifications.
- Help layer: in-app glossary («پینگ یعنی چی؟»), contextual explanations,
  permission education, OEM autostart guidance.

### 8.2 Out of scope (never, and say so plainly in-app where relevant)
- VPN, circumvention, proxying, traffic interception or filtering.
- Per-app traffic blocking (impossible honestly without VPN; never fake it).
- Operator account login, credential collection, balance scraping.
- Ads, analytics/tracking SDKs, accounts, cloud sync, social features.
- "Booster/cleaner/RAM optimizer" magic of any kind.
- Selling or sharing any user data — there is no server to sell it from.

### 8.3 Later, only if the core is excellent
- Wear OS companion tile, Android Auto summary, tablet-optimised two-pane
  layouts, scheduled automatic speed tests (battery/data-cost guarded),
  shareable result image cards, family plan sharing via exported file.
  Each must re-pass P1–P8 before entering scope.

## 9. Differentiation (why not just use a famous speed-test app)

| Dimension | Typical speed/usage app | NetNegahban |
|---|---|---|
| Language | English-first, RTL bugs | Persian-first, Jalali, Iranian operators |
| Answer | Raw numbers | Plain verdict + what to do |
| Plan | Absent or generic | Pace prediction, culprits, early warning |
| Diagnosis | None | Ranked, evidence-backed causes + fixes |
| Honesty | Peak numbers, ads, upsells | Steady medians, samples, no ads |
| Privacy | Accounts, trackers | Offline, on-device, wipe in one tap |
| Weak phones | Heavy, janky | Budgeted, tested low-end first |
| Feel | Dated utility | Spacious, animated, delightful |

## 10. Iran-specific realities the product must respect

- **Operators by name, correctly:** همراه اول (Hamrah-e Aval), ایرانسل (Irancell),
  رایتل (Rightel), شاتل موبایل (Shatel Mobile), plus home ISPs for Wi-Fi context
  (ADSL/fiber) and a fully custom plan for everyone else. Presets are starting
  points the user can edit — never a locked assumption about their pack.
- **Jalali calendar everywhere in fa:** plan start/end, predicted exhaustion,
  history grouping, renewal reminders. Gregorian only in en/ru or on request.
- **Metered everything:** every network-touching action shows its approximate
  data cost first; low-data test mode exists; nothing auto-runs on mobile data
  without explicit opt-in.
- **Dual-SIM is normal:** per-SIM plans, per-SIM usage, clear SIM labelling
  (operator + last digits the user provides), graceful no-SIM behaviour.
- **Night quotas and fair-use:** plans may include night/free volume and
  throttling after a threshold; the model supports both and the UI explains
  them in plain words instead of hiding them in footnotes.
- **Peak-hour congestion is real:** diagnosis and history understand time-of-day
  patterns and say «ساعت شلوغیه» with evidence, instead of blaming the phone.
- **DNS choices people actually use:** operator DNS, public resolvers, and
  Iranian services people ask about (e.g. Shecan / 403.online) are benchmarked
  and labelled honestly — what they do, what they do not do, no silent changes.
- **OEM reality:** Xiaomi/Samsung/Huawei battery killers, autostart settings,
  and permission differences get guided, illustrated, per-brand help.
- **Sunlight, cheap screens, big fonts:** contrast, target size, and large-text
  layouts are tested, not assumed.

## 11. Voice and language character

- Warm, direct, plain Persian — like a knowledgeable friend, never a manual,
  never a salesperson, never shaming. Short sentences. Concrete nouns.
- Numbers are translated into consequences («برای تماس تصویری کافیه»).
- Uncertainty is spoken aloud («تخمینی», «دقیق نمی‌شه گفت، ولی…»).
- Humour is gentle and rare, only in empty/success states, never in errors,
  warnings, or anything about money/data loss.
- English and Russian mirror the same character; they are re-written, not
  machine-literal. (Exact microcopy: blueprint §14.)

## 12. Success criteria (how we know the vision is real)

Because there is no tracking, success is proven by usability testing, CI
budgets, and store/user feedback — never by silent telemetry.

### 12.1 First-run success
- ≥90% of first-time testers (including elder persona) complete a speed test
  and correctly say whether their internet is "good" within 60 seconds,
  unaided, in Persian.
- ≥90% can state remaining plan volume and predicted end after plan setup.
- Zero testers ask "where do I tap?" on the home screen.

### 12.2 Comprehension
- After a result screen, ≥85% can explain in their own words why it is slow
  (or that it is fine) and name the suggested next action.
- No tester believes the app can block apps, boost speed magically, or needs
  an account — honesty copy works.

### 12.3 Guardianship
- Plan warnings fire at 50/80/90/100% and on pace-predicted early exhaustion
  in automated tests across Jalali boundaries, dual-SIM, and rollover.
- Background guardian stays within battery budget on the low-end profile;
  quiet hours are never violated.

### 12.4 Craft
- Every screen passes the screenshot matrix (blueprint §17): fa/en/ru ×
  light/dark × normal/large font × motion on/reduced × weak-phone mode.
- 60 fps on the reference weak device for all core animations; budgets in
  `06-performance-budgets.md` green in CI.
- TalkBack walkthrough of all three home jobs completable without sight.

### 12.5 Trust
- Permission requests: each preceded by education, each deniable without
  breaking the core, each revocable with a visible consequence note.
- Wipe/export verified: after wipe, no history/usage/plan data remains.

## 13. Risks and honest trade-offs

| Risk | Mitigation written into the product |
|---|---|
| Usage-access permission scares users | Education screen first, exact what/why/revoke, core works without it |
| Speed test eats scarce data | Cost shown before start, low-data mode, metered confirmation |
| OEM kills background guardian | Per-brand guidance, honest status («ممکنه سیستم ببندتش»), widget fallback |
| Numbers differ from operator app | Explain measurement windows/methods; label estimates; never claim operator truth |
| Diagnosis wrong → trust loss | Confidence + evidence shown; "not sure" is a valid result; re-test loop |
| Feature creep → clutter | P1 gate: three home choices forever; new features enter via depth, not surface |
| Animation cost on weak phones | Motion tokens with weak-phone degradation; frame budgets in CI |
| Translation drift fa/en/ru | String completeness checks; screenshot matrix in all three languages |

## 14. Decision rules for future arguments

When two good options conflict, decide in this order:
1. Beginner comprehension beats power-user convenience.
2. Honesty beats impressiveness (median beats peak; "unknown" beats a guess).
3. Battery/data cost beats background cleverness.
4. Spacious and calm beats dense and complete-on-one-screen.
5. Persian correctness beats English convenience; then en/ru completeness
   beats shipping a half-translated string.
6. A feature that cannot be explained in one plain Persian sentence is not
   ready to ship.

## 15. Naming and identity notes

- Product name: **نگهبان اینترنت** (fa) · **NetNegahban** (en/ru transliteration
  kept as brand). Never shorten to a meaningless acronym in UI.
- The guardian metaphor is protective, not policing: shield/ring/heartbeat
  imagery, calm teal + warm amber, never alarm-red as a brand colour.
- Creator credit is discreet and singular: «Amin · Telegram @mozrd» at the very
  end of About, nowhere else, never showy (see blueprint §11.9).

## 16. What "done" means for the vision

A release embodies this vision when a first-time Persian user on a weak phone,
in bright light, with a finite data pack, opens the app and within seconds
knows: *how my internet is, how much plan I have left, and what to do next* —
and smiles a little at how alive and calm it feels while telling the truth.

---

## 17. Day-in-the-life scenarios (the product in real moments)

### 17.1 سارا, 23rd of the month, 22:40, dorm Wi-Fi
Her pack usually dies around now. Tonight the widget ring is amber:
«۲٫۱ گیگ مونده · با این سرعت ۲۶ آذر تموم می‌شه». She taps through, sees
Instagram background usage is 41% of the week, sets a 300 MB/day warning
limit in two taps, and turns on «دانلود خودکار ویدیو فقط با وای‌فای» inside
Instagram via the guided deep link. The pack survives to renewal. The app
never accused her; it showed her the culprit and the lever.

### 17.2 رضا, match night, 21:05, home fiber
Speed test says 92 Mbps down — and gaming score says «متوسط» because loaded
latency spikes when his brother streams. Bufferbloat card explains it in one
sentence. Diagnosis ranks «دانلود بقیه روی شبکه» above raw speed, suggests
router QoS guidance and a wired/5 GHz check. He re-tests after moving to
5 GHz; compare screen shows jitter down 60%. He screenshots the compare,
not the raw number — the story is the shareable artifact.

### 17.3 مریم, work call in 10 minutes, weak room
«چرا کنده؟» ranks Wi-Fi signal first with evidence (-79 dBm in this room),
channel congestion second. Walk-test meter, sound on, guides her two metres
toward the door where signal jumps a band. She takes the call there, later
follows the placement guide. The app turned a vague dread into a location.

### 17.4 حاج‌آقا احمدی, Friday video call with grandchildren
The call stutters. His son taught him one thing: tap «چرا کنده؟». Big words:
«آنتن ضعیفه». One fix step: «نزدیک پنجره بشین». He does; re-check says
«بهتر شد». He never saw a dBm value, a setting, or an English word.

### 17.5 کیان, new apartment, dual-SIM
He benchmarks DNS (operator vs 1.1.1.1 vs Shecan), reads medians and worst
cases, applies Private DNS via guidance, exports a month of history to CSV,
checks band/RSRQ in the advanced layer. The beginner surface never slowed
him; the depth was real when he asked for it.

### 17.6 زهرا, shop counter, family pack
Threshold notification at 80% arrives during quiet hours — held until
morning, by design. Pace warning names Thursday, not Sunday. Per-app list
settles the family debate with evidence instead of suspicion. Renewal
guidance shows the USSD code; she dials it herself. No credentials ever
left her phone.

## 18. Feature value matrix (why each feature earns its place)

| Feature | Job | Failure it prevents | Honesty guardrail |
|---|---|---|---|
| Speed test | J1/J5 | Guessing, ISP arguments without evidence | Median, samples, server, cost first |
| Scores per activity | J5 | "Fast but lags" confusion | Inputs/thresholds visible |
| Plan ring + pace | J2/J9 | Surprise exhaustion | User-entered data labelled; estimates chipped |
| Per-app usage | J3 | Silent background drain | OS statistics; method note; no blocking claim |
| Diagnosis | J4 | Random fix attempts, blame | Confidence + evidence + re-test |
| Wi-Fi channels | J4/J6 | Congested channel forever | Scan limits stated; guidance not silent change |
| Walk-tests | J6 | Dead corners, dropped calls | Live measured values; best-spot is measured |
| Signal detail | J4/J6 | "Antenna is fine" myths | Quality bands explained; unknown labelled |
| DNS benchmark | J7 | Cargo-cult DNS changes | Median+worst; "no difference" is an answer |
| History/compare | J8 | "It was better before" unprovable | Frozen snapshots; export user-initiated |
| Guardian/alerts | J9 | Late warnings, silent outages | Opt-in, battery budget, quiet hours |
| Widgets/tile | J1/J2 | Opening app for one number | Stale styling; tap never auto-spends data |
| Glossary/FAQ | all | Jargon fear, distrust | Plain definitions; honesty questions head-on |

Any future feature must add a row here with a job, a prevented failure, and
a guardrail — or it is decoration and gets cut.

## 19. Release tiers (scope sequencing)

### Tier 1 — Guardian core (first public release)
Home three choices, speed test with scores, plan setup + ring + pace,
per-app usage, diagnosis v1 (signal/Wi-Fi/DNS/background/VPN/captive/plan),
history, settings, fa/en/ru, light/dark, widgets (plan + status), tile,
threshold notifications, glossary. Weak-phone and accessibility gates apply
from day one — they are not Tier 2 polish.

### Tier 2 — Depth and guardianship
Background guardian + outage log, walk-tests (Wi-Fi + signal), channel
graph, DNS benchmark + guidance, compare/export, per-app limits + spike
alerts, continuous ping, connectivity check, OEM guidance library.

### Tier 3 — Delight and reach (only after Tier 1/2 excellence)
Share cards, scheduled tests (guarded), tablet two-pane, Wear tile,
family plan file sharing. Each re-enters through §18's matrix.

Sequencing rule: a Tier 2/3 feature never delays a Tier 1 honesty,
performance, or comprehension fix.

## 20. Metrics definitions (no telemetry — measured by testing)

- **Time to verdict:** first launch → user correctly states internet status.
  Target median <60s, p90 <120s in moderated tests.
- **Comprehension rate:** after result, user explains cause/next step in own
  words. Target ≥85%.
- **Warning lead time:** pace warning fires ≥48h before predicted exhaustion
  in simulated usage profiles (automated tests, Jalali boundaries included).
- **False-alarm rate:** diagnosis top cause confirmed wrong on re-test in
  test scenarios; target <15%, and confidence labels must correlate.
- **Budget adherence:** cold start, RAM, battery, APK, frame time vs
  `06-performance-budgets.md` on the weak reference profile, CI-gated.
- **String completeness:** 100% fa/en/ru keys present and screenshot-reviewed;
  zero untranslated fallbacks in release builds.

## 21. Worked decision examples (principles in action)

1. *Add a fourth home card for DNS?* No — P1. DNS lives in بیشتر ← ابزارها
   and inside diagnosis where context makes it relevant.
2. *Show peak download because competitors do?* No — P2. Steady median;
   peak may appear in advanced detail labelled as peak.
3. *Auto-run nightly speed tests for a prettier graph?* No — P6/P8.
   Opt-in only, Wi-Fi only by default, cost stated.
4. *Block Instagram background data from inside the app?* Cannot honestly —
   P2/P7. Warn + guide to system settings; say so plainly.
5. *Cute mascot animations on every screen?* No — P3 balance. Delight at
   signature moments; calm elsewhere; weak-phone ladder applies.
6. *English-first store screenshots because they convert?* No — P5.
   Persian screenshots lead; en/ru sets follow.

## 22. Glossary of product terms (canonical, fa)

| Term | Canonical fa | Never say |
|---|---|---|
| Speed test | تست سرعت | اسپید تست (in UI copy) |
| Download / Upload | دانلود / آپلود | دریافت/ارسال alone for speed |
| Ping | پینگ (explained first use) | تأخیر alone without پینگ |
| Jitter | نوسان پینگ | جیتر alone for beginners |
| Packet loss | قطعی (درصد قطعی) | لاس |
| Data plan | بسته | پکیج |
| Remaining volume | حجم مونده | باقیمانده alone |
| Background usage | مصرف پس‌زمینه | مصرف مخفی |
| Diagnosis | تشخیص / چرا کنده؟ | عیب‌یابی alone on home |
| Guardian (background) | نگهبان پس‌زمینه | سرویس مانیتورینگ |
| Estimate | تخمینی | تقریباً (as a label substitute) |
| Metered | حجم‌مصرف‌کن (explained) | مترشده alone |

The in-app glossary (blueprint §11.3) expands each with ranges and examples;
this table governs naming consistency across code, docs, and store text.

---

## 23. Store and first-impression positioning

- Store title (fa): «نگهبان اینترنت | سرعت، بسته و دلیل کندی». First
  screenshot: Home with three choices and plan ring. Second: result verdict.
  Third: diagnosis ranked cause. Fourth: per-app culprit. Fifth: walk-test.
  No screenshot shows a settings screen, a raw table, or English UI in the
  fa listing; en/ru listings mirror with their own screenshots.
- Short description leads with the three-second promise and honesty
  («بدون تبلیغ، بدون حساب کاربری، آفلاین و خصوصی»), never with feature
  count inflation. Numbers in store text follow the same honesty law.
- The first 10 seconds after install are part of the product: welcome →
  optional plan → first test invitation (§4 blueprint). No permission
  walls, no account, no rating prompt before first success — rating prompts,
  if ever, only after a verified fix or saved plan moment, once, dismissible
  forever.

## 24. What excellence looks like (final vision check)

Amin opens the app on a weak phone: three choices, breathing room, alive
motion, Persian that reads like a friend, numbers that tell the truth, a
diagnosis that ends in action, a plan ring that warns before the surprise —
and nothing, anywhere, that makes a beginner's brain hang. That is the
release bar; everything in this repository exists to clear it.
