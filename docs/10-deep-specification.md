# Deep specification — NetNegahban نگهبان اینترنت

This is the product specification the stage docs (`docs/stages/stage-00.md` ..
`stage-39.md`) implement. Where a stage doc is more specific, it wins for that stage;
where this document states a product law (honesty, privacy, performance, UI taste),
nothing overrides it except `AGENTS.md`. Companion depth: `docs/12-product-experience-blueprint.md`
(screen/flow/copy detail), `docs/13-android-platform-and-measurement-research.md` (platform and
measurement research), `docs/14-engineering-excellence-playbook.md` (working method).

## 1. Product promise

In 3 seconds the user knows: **is my internet good right now, how much data is
left, and what to do if it is slow.** Plain Persian, no jargon without explanation,
honest numbers, on a weak phone, offline-first, with no account and no tracking.
First success (a finished, understood speed test or plan view) in under 60 seconds
without help.

Users: everyday phone users in Iran on همراه اول (Hamrah-e Aval), ایرانسل
(Irancell), رایتل (Rightel), شاتل موبایل (Shatel Mobile), and home ADSL/fiber/Wi-Fi;
gamers who care about ping stability; families who care about video calls, classes,
and streaming; owners of weak/old phones as first-class citizens.

Non-goals, permanently: VPN or circumvention, traffic interception, fake
"booster" magic, ads, tracking/analytics SDKs, account/cloud, operator-account
scraping or credential asks, port scanning/flooding, silent settings changes.
Recommendations are honest guidance with undo paths only.

## 2. Home screen (max 3 main choices)

1. **تست سرعت** — one big animated button; live gauge; result cards: download,
   upload, ping (idle + under load), jitter, loss, bufferbloat grade, plain
   per-use verdicts.
2. **مصرف من** — plan ring (remaining GB, days left, predicted end date in
   Jalali), per-app top consumers, threshold/pace warnings.
3. **چرا کنده؟** — diagnosis wizard: signal, Wi-Fi channel, DNS, congestion
   pattern, VPN, background consumers; ranked causes with evidence and fix steps.

Above the choices, a live connection hero: operator + RAT (4G/5G) or Wi-Fi,
animated signal bars, one plain quality word (عالی/خوب/متوسط/ضعیف/بدون اتصال).
Secondary destinations quiet at the bottom: تاریخچه، وای‌فای، سیگنال، DNS،
تنظیمات (history, Wi-Fi, signal, DNS, settings), plus gaming/readiness reachable
from speed results and history. No screen ever presents more than 3 main choices;
advanced detail is progressive disclosure behind جزئیات.

## 3. Measurement details

### 3.1 Speed test
- Pre-test sheet discloses approximate data use by mode — کم‌مصرف ~۵ مگابایت,
  معمولی ~۲۵ مگابایت, کامل ~۱۰۰ مگابایت — with extra confirmation on metered
  connections. Actual bytes counted and shown after; low-data mode is a real
  shorter test labelled with lower confidence.
- Server selection: curated endpoints, nearest healthy by latency pre-check, name
  and city shown, manual override in advanced, fallover labelled never silent.
  Endpoint terms respected; self rate-limiting; owner-hosted fallback documented.
- Download: 4-8 adaptive connections, ramp-up excluded, steady-window median,
  confidence from variance, live animated gauge + graph, cancel anytime (<200ms
  socket stop), partial results labelled ناتمام.
- Upload: same discipline, separate phase, payload from preallocated buffer.
- Loaded latency probed during both phases; bufferbloat grade A-F from
  idle-vs-loaded delta, thresholds published in `docs/03-measurement-science.md`,
  explained as «وقتی دانلود می‌کنی بقیه کارها چقدر منتظر می‌مونن؟».
- VPN active, captive portal, DNS hijack suspicion, and mid-test drops each have
  designed, labelled outcomes; a failed phase never fakes zero.

### 3.2 Ping / jitter / loss
- Targets: gateway, operator DNS, 1.1.1.1, 8.8.8.8, custom host/IP (validated,
  single-target, rate-capped — never a scanner).
- Methods in preference order ICMP -> UDP echo -> TCP connect, **always labelled**
  (e.g. روش: TCP — چون ICMP روی این شبکه بسته است). TCP time is never presented
  as ICMP ping.
- 20+ samples default; min/median/mean/p95/max; jitter = mean absolute deviation
  of successive RTTs (definition published); loss % with sequence accounting;
  spike highlighting on the live graph; sample counts shown.

### 3.3 Scores (per use, never one fake total)
- Gaming stability: median ping + jitter + loss + spike rate/magnitude, formula
  published, component breakdown always beside the 0-100 score, verdict by game
  sensitivity.
- Video call, streaming SD/HD/4K, browsing readiness: thresholds published with
  rationale (bitrates, headroom, jitter/loss limits), limiting factor named,
  source-test age/transport staleness labelled.

### 3.4 Honesty rules for all measurement
Estimates labelled estimates; unavailable labelled unavailable; partial labelled
partial; method/server/VPN labelled; confidence shown where samples are few;
rounding never implies false precision; fixture-shaped accuracy verified in CI
with no external network.

## 4. Per-app usage

NetworkStatsManager behind usage-access education (why / what we see / what we
never do / how to revoke; deep-link to system settings; re-check on resume;
denied state still useful). Today/week/month (Jalali display, Asia/Tehran day
boundaries), Wi-Fi vs mobile split, foreground/background, ranked list with icons
and animated share bars, per-app detail with daily mini-chart, spike flags vs
trailing median. Totals reconcile: sum of apps + سایر/سیستم = device total,
difference row shown. Figures labelled phone-measured estimates; operator
counting may differ; manual offset reconciles. Per-app limit warnings are
notifications only — blocking is impossible without VPN and is never faked.
Dual-SIM per-SIM split only where Android truly reports it; otherwise labelled.

## 5. Iran plans

Operators: همراه اول، ایرانسل، رایتل، شاتل موبایل + fully custom plan. Presets are
editable templates (dated, never claimed as live offers or prices). Fields: volume
(GB/MB toggle with live preview), Jalali start/end with in-house Jalali picker,
night/free quota window + volume, rollover cap, shared/multi-SIM, multiple plans
with active selection. Jalali conversion exact in Rust (leap years, Esfand),
property-tested 1300-1500 SH. Pace prediction: trailing + whole-period rates,
predicted exhaustion Jalali date labelled تقریبی, required-slowdown hint. Plan
ring hero: remaining biggest, days left, predicted-end sentence. Warnings at
50/80/90/100% (once per threshold per period, combined on big jumps) + pace early
warning + end-of-plan reminder; quiet hours; per-plan controls; in-app banners
when notification permission denied. USSD/app guidance as text only; never ask
operator credentials, never scrape, never auto-dial or auto-renew.

## 6. Wi-Fi

Current connection hero (SSID/BSSID/signal/link speed/band, permission-aware),
neighbour scan respecting Android throttling with last-scan age label, channel
congestion graph (2.4GHz overlap-aware 1/6/11, 5GHz width-aware), best
channel/band recommendation with reasoning and re-test loop, neighbour list
grouped (dual-band same SSID, hidden SSID labelled), security labels plain
(WPA3/WPA2/open calm warning), 2.4 vs 5GHz plain explanation, router placement
and channel-change generic steps (no router login, no credentials), walk-test
live meter (huge number, word+colour, optional sound/vibration, screen-awake,
peak marker). Neighbour SSID/BSSID stays on device, excluded from history/export.

## 7. Mobile signal

Operator (normalized Persian names, raw fallback), RAT (2G/3G/4G/5G, NSA/SA as
reported), band where permitted, RSRP/RSRQ/SINR with published per-RAT quality
bands and plain analogies reviewed for accuracy (قدرت صدای دکل vs شلوغی و نویز),
combined verdict first (e.g. سیگنال قویه ولی شبکه شلوغه), congestion hint when
RSRP good but RSRQ/SINR bad, cell info where permitted, dual-SIM tabs with
default-data marked, best-spot walk test with user-labelled peak note (no GPS
stored by default), signal timeline with handover markers. Unavailable metrics
are calm grey cards with the reason — never zero, blank, or invented. Out-of-range
OEM values treated as unavailable.

## 8. DNS

Benchmark: operator DNS, 1.1.1.1, 8.8.8.8, 9.9.9.9, Shecan and 403.online with
honest purpose/privacy labels, dated catalogue. Real A/AAAA queries, UDP with TCP
fallback, DoT/DoH labelled separately, .ir + global domain mix, unique-subdomain
cache defeat documented, median/p95/worst + success rate, correctness canaries
(wrong/filtered answers marked, excluded from recommendation), conservative
hijack detection with evidence and «به نظر می‌رسد» wording. Current system DNS
shown. Recommendation explains itself. Guidance: Private DNS deep-link + steps
per Android version + undo; explanation sheet «DNS چه کار می‌کند و چه کار
نمی‌کند» (does not speed downloads; does not by itself bypass filtering except
labelled resolvers). No silent DNS changes, no VPN DNS forcing.

## 9. Diagnosis and recommendations

Rule-based, explainable engine in Rust. Inputs: connection state, signal metrics,
Wi-Fi congestion summary, DNS mini-benchmark, ping/jitter/loss burst, top
background consumers, VPN/captive/data-saver/roaming flags, plan state,
time-of-day congestion pattern from history. Rules v1: airplane/no-service,
captive portal, weak signal, far-from-router, congested channel, bad/slow DNS,
DNS hijack suspicion, peak-hour congestion, background download hog, VPN
overhead, data saver, roaming hint, plan exhausted/throttled hint. Trivial causes
short-circuit; ranking confidence x impact; each cause carries evidence values,
confidence word (احتمال زیاد/متوسط/کم), and fix steps. Healthy result is
first-class and celebrated with the good numbers. Wizard: animated check tick-ins
with plain labels, parallel local checks + sequential mini-probes, per-check
timeout, partial labelling, data use disclosed, cancellable, under 30 seconds.
Recommendations: max 3 primary, why + expected effect honestly worded + effort
chips, step sheets with checkboxes, deep-link + manual fallback, undo always,
dismiss/snooze respected, «انجام دادم، دوباره تست بگیر» before/after comparison
that admits no-change without blame. APN guidance view-first with explicit
caution. No automatic fixing, no root tricks, no purchase recommendations.

## 10. Background guardian, widgets, tile

Optional foreground service, off by default, opt-in with education (what it
watches, battery cost, persistent notification why, how to stop). Battery-safe
sampling policy in Rust: event-driven first, adaptive intervals by screen/charging/
transport, probe budgets property-tested, quiet hours, Doze/App-Standby compliant,
Android 14+ FGS type correct, WorkManager fallback with honest copy. Powers outage
log (measured 24/7), timely plan warnings, optional quality-drop alerts and daily
summary. OEM autostart/battery guidance (Xiaomi/Samsung/Huawei) with deep-links
and manual fallbacks; kill detection with kind explanation on next open; self
battery accounting shown in settings. Widgets: plan ring, status, quick test —
glanceable, cached data with staleness label, event-driven coalesced updates,
RTL/numerals/dark correct, empty state invites setup. QS tile: status/remaining,
tap deep-links to speed test, long-press settings.

## 11. History, outage log, export

Room/SQLite local only: test results with full context (transport, operator, RAT,
signal, server, method), daily usage snapshots (backfill labelled, gaps shown as
gaps not zeros), plan events, diagnoses, outage episodes. Charts custom Compose
Canvas: Jalali day/week (Saturday start)/month buckets, animated bars/line, scrub
tooltip, trend sentence, TalkBack summary, downsampling preserving peaks, retention
setting with prune, storage size shown. Compare two tests with difference arrows +
words. Outage log: debounce/merge/classify episodes (قطعی کامل / اتصال بدون
اینترنت / کیفیت خیلی بد / حالت پرواز excluded from stats), measured vs inferred
labels, Jalali-day timeline, weekly summary, pattern hints — evidence users can
show an operator/ISP. Export/import: versioned JSON + CSV, SAF user-chosen
destination, strict import validation with transactional merge/dedupe, round-trip
property tests, privacy scrub (no neighbour identifiers), share cards rendered
on-device (speed/plan/outage, fa/en, discreet NetNegahban mark, no creator credit
on cards), plain-Persian report. No cloud sync ever.

### 11.1 Export schema v1 (stage 23, normative)

`schema = "netnegahban.export"`, `version = 1`, JSON UTF-8, hard 10 MB import cap
(`MAX_IMPORT_BYTES`), validated in Rust before any store is touched. Sections:
`speed_tests` (id, timestamp_ms, server_id, server_city, download_bps, upload_bps,
samples, bytes_used, duration_ms, confidence, connections_peak, ping/loaded ping,
grade), `usage_days` (epoch_day, mobile_bytes, wifi_bytes, backfilled), `plans`
(operator_id, volume/rollover/used/offset, period_days, elapsed_days, night hours),
`outages` (id, kind, start_ms, end_ms?, inferred), `diagnoses` (timestamp_ms,
healthy, cause_ids), `settings` (language, numerals — never guardian opt-in).
Merge is additive and never deletes: tests dedupe by id, usage days merge by
epoch_day keeping max bytes/wifi and conservative backfilled flag, outages dedupe
by id or kind+start, diagnoses dedupe by timestamp+claim set, imported plan
replaces current plan, settings replace language/numerals; bundles are sorted and
deterministic. CSV exports (tests/usage) are RFC4180-escaped, Persian safe, and
formula-prefixed cells are quoted after an apostrophe. Error codes are append-only:
1011 not a NetNegahban bundle, 1012 newer schema, 1013 corrupt, 1014 too large,
each with fa/en/ru plain-language copy. Report output is text + HTML (not PDF) so
the APK stays light; the HTML file prints/saves to PDF from a browser.

## 12. UI/UX law (Amin's taste)

Spacious, tidy, lively, modern, professional — never dead, dry, old, or cluttered.
8dp grid, generous padding (>=20dp margins), one hero per screen, max 3 main
choices, progressive disclosure. Spring animations and micro-interactions on every
button/panel/chip/toggle/tab/dialog/sheet/transition/press/focus/loading/state
change; animated gauges, count-up numbers, shimmer skeletons matched to final
layout, delightful empty states, gentle success moments. Motion tokens cap
durations (micro <=200ms, transitions <=350ms); reduced-motion (system + in-app)
degrades everything to fades/instant; weak-phone mode trims decoration, never
capability. Deep teal + warm amber, dark/light equally beautiful, AA+ contrast,
colour-blind safe (icon+text, never colour alone). Vazirmatn for fa, Inter for
en/ru, large readable type, Persian numerals toggle, Jalali dates in fa. Every
screen: loading, empty, error, permission-denied, offline designs in plain
Persian. Onboarding max 3 steps, skippable, permission education before every ask.
TalkBack-complete, focus order RTL-correct, targets >=48dp, large text to 2x.

## 13. Architecture and Rust maximum speed

Rust core (`core/`) owns every hot path: throughput, ping/jitter/loss, DNS,
statistics, diagnosis/recommendation rules, plan/Jalali math, usage/history
aggregation, export serialization, monitor policy. Crates: nn-core, nn-stats,
nn-measure, nn-diagnosis, nn-plan, nn-ffi. Pure, deterministic, injected
clock/RNG/transport, unit + property tested, no Android dependencies. Kotlin/
Compose (`android/`) owns UI and platform APIs only (NetworkStatsManager,
TelephonyManager, WifiManager, ConnectivityManager, foreground service, widgets,
notifications, Room). No measurement logic in Kotlin.

Performance discipline: zero-copy/preallocated buffers, no allocation in probe
loops, tokio bounded concurrency, batched UniFFI calls (callbacks <=30/s, never
per-sample JNI), narrow versioned typed FFI with append-only error codes mapped to
localized plain messages, catch_unwind at the boundary (panic becomes Internal,
never crashes the app), release profile opt-level=3 / LTO fat / codegen-units=1 /
panic=abort in core / stripped, criterion benches with >10% regression gate,
per-ABI size budgets (arm64 primary, armv7, x86_64 emulator), split APKs/AAB.
Tools: cargo + clippy + rustfmt + cargo-audit + criterion; Gradle + ktlint/detekt;
Compose screenshot tests; GitHub Actions for all heavy builds/tests; gh for CI
verification. The 18 skills in `skills/` are mandatory reading per stage and are
updated with lessons learned.

## 14. Performance law (budgets are gates)

Cold start <1.5s on weak phone (emulator proxy method documented, headroom kept),
base APK <15MB, idle RAM <80MB, background guardian <0.5% battery/day, 60fps UI
animations with frame budgets on key flows, measurement CPU capped, wake-locks
minimal and released, auto weak-phone mode with manual override. Budgets live in
one source (`scripts/ci/budgets.env` mirroring `docs/06-performance-budgets.md`)
and fail CI on breach; weakening a budget requires written justification visible
to Amin. Measured numbers recorded in `PROGRESS.md` at stages 28 and 38.

## 15. Privacy and security law

Offline-first; no account, no tracking, no analytics, no ads; local storage only;
one-tap wipe (transactional, verified empty, guardian/widgets cleared); export
user-initiated only with preview of exactly what leaves; minimal permissions each
explained before asking and revocable; network only for user-started, clearly
labelled tests to allowlisted endpoints shown by name/city; cleartext off except
documented test needs; TLS validation never disabled; no raw identifiers
(IMEI/IMSI/SSID/BSSID/IP) in logs, history, export, or crash reports; crash/ANR
capture local-only and user-shared; dependency/SDK audit and banned-list gates in
CI; input validation/fuzzing at FFI, DNS parser, import, custom targets, deep
links; probe abuse caps in Rust; exported-component and backup-rule audit;
reproducible-ish builds with SHA256SUMS; signing secrets owner-only, documented,
never blocking unsigned GitHub release. In-app privacy screen in plain Persian
mirrors the data inventory.

## 16. Edge cases (all designed, never crash or blank)

Airplane mode, no SIM, SIM locked, dual-SIM ambiguity, emergency-only, VPN on,
captive portal, IPv6-only, DNS hijack/filtering, metered Wi-Fi, roaming,
permission denied/revoked mid-flow, OEM settings/deep-link differences, scan
throttling, location off, hidden SSID, 5GHz-less device, bogus OEM signal values,
5G NSA/SA reporting, transport flapping/handover, mid-test disconnect, very slow
links, asymmetric ADSL, upload endpoint failure, all-probes-lost, clock/timezone
travel, Jalali leap/Esfand/new-year boundaries, night-quota midnight crossing,
plan expired/future/edited/renewed, huge usage numbers, work-profile apps,
process death, rotation, low battery, Doze, OEM battery killers, force-stop,
database corruption/migration failure, corrupted/newer-version import files,
huge history/export, RTL/LTR mixing and bidi, long Russian strings, 2x fonts,
reduced motion, TalkBack, weak-phone mode, guardian killed, widget without plan.
Each has a designed state with plain-Persian cause and next step; partial,
inferred, estimated, and unavailable are always labelled as such.

## 17. Testing, release, and done

Rust unit + property + fixture-integration tests; Kotlin unit; Compose UI and
semantics tests; screenshot matrix fa/en/ru light/dark font scales and states;
permission-denied, airplane/VPN/dual-SIM simulations; emulator API matrix with fa
locale and weak-device profile; perf/size/privacy/security gates; migration tests
every schema version; flaky quarantine with expiry, never delete-to-green. Heavy
jobs on GitHub Actions. Release: semver, tag equals green-CI commit, GitHub
Release with APK splits + AAB + SHA256SUMS verified after download, install/
upgrade smoke from published files, fa/en changelog with known limitations,
signing/store steps owner-only runbook (Play, Cafe Bazaar, Myket) with data-safety
answers from the privacy inventory. A stage is done only with pushed commit +
green CI on that commit + `PROGRESS.md` evidence. Final delivery: Release 1.0.0
verified (stage 35), v2 backlog frozen (36), final accessibility (37) and
performance (38) audits, ship verification and handover (39).

## 18. Creator credit

Discreet only: `Amin · Telegram @mozrd` at the very end of About. Nowhere else —
not on share cards, widgets, notifications, or release assets — and never showy.
A CI grep gate enforces placement.
