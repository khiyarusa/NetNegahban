# 03 — Measurement science (علم اندازه‌گیری نگهبان اینترنت)

> Normative specification for every number NetNegahban shows.
> Companion: `docs/13-android-platform-and-measurement-research.md`
> (what Android exposes) and `docs/04-iran-operators-plans.md`
> (operators/plans). Implementation: Rust core engines
> (`docs/11-rust-max-speed-and-tools.md`); Kotlin only supplies
> platform snapshots and bound sockets. If code and this doc
> disagree, code is wrong until this doc is amended deliberately.
>
> Product promise: a beginner understands the result in 3 seconds
> (spacious Persian UI, max 3 main choices on home), and an expert
> can open "جزئیات" and audit method, samples, server, network,
> and uncertainty. Both layers show the *same* underlying truth.

---

## 1. What we measure — and what we refuse to fake

### 1.1 Metric inventory

| Metric | Unit | Method label (fa) | Primary use |
|---|---|---|---|
| Download throughput | Mbps | «سرعت دانلود» | Plan/app fitness, diagnosis |
| Upload throughput | Mbps | «سرعت آپلود» | Calls, sending, backup |
| Idle latency | ms | «پینگ (بدون بار)» + method suffix | Gaming/call baseline |
| Loaded latency DL/UL | ms | «پینگ زیر بار دانلود/آپلود» | Bufferbloat |
| Responsiveness | RPM + grade | «پاسخ‌گویی زیر بار» | Plain-language bufferbloat |
| Jitter | ms | «نوسان پینگ» | Call/game stability |
| Packet loss | % (n/N shown) | «از دست رفتن بسته» | Stability; only when truly measured (§6) |
| DNS latency per resolver | ms median/p95 | «سرعت DNS» | Resolver choice guidance |
| Wi-Fi RSSI / link rate / channel | dBm / Mbps / ch | «قدرت وای‌فای» etc. | Local bottleneck diagnosis |
| Mobile RSRP/RSRQ/SINR/RAT/band | dBm/dB | «قدرت سیگنال موبایل» | Coverage diagnosis |
| Data usage (device/app) | MB/GB | «مصرف» | Plan accounting (doc 04) |

### 1.2 Refusals (non-goals, enforced in review)

- No "booster", "optimizer", RAM cleaner, or magic fix button.
- No single fake "internet score 0–100" hiding method. A summary
  verdict sentence is allowed («برای فیلم و تماس خوبه؛ برای بازی
  رقابتی پینگش بالاست») only if derived transparently from shown
  metrics by rules in §11 and expandable to evidence.
- No estimated speed presented as measured. System bandwidth
  estimates, link rates, and predictions are labelled «تخمین».
- No ICMP claim for TCP/UDP probes. Method suffix always.
- No loss % from TCP retransmits alone presented as packet loss
  (retransmit rate may be shown in advanced as its own metric).
- No background/scheduled speed tests. User starts, user sees cost.
- No server-side result storage, no account, no sharing by default.
  Share = user-tapped, redacted preview first (§12).

---

## 2. Anti-fake rules (hard gates)

1. **Provenance tuple** stored with every result:
   `{metric, value, unit, method, endpointHost, networkKind,
   networkLabel, vpn: bool, roaming: bool, metered: bool,
   ipFamily, startedAtUtc, durationMs, sampleCount, confidence,
   appVersion, engineVersion}`. UI advanced view renders it;
   export includes it. Missing field ⇒ confidence = low, labelled.
2. **Bound sockets**: every probe socket bound to the labelled
   `Network` (doc 13 §8). Network lost/switched mid-test ⇒ abort
   with «شبکه وسط تست عوض شد؛ نتیجه قابل اعتماد نیست» and discard
   or mark invalid — never silently continue on another network.
3. **No cherry-picking**: headline statistic is pre-declared per
   metric (§4–§8); best-sample ("max speed!") is never headline.
   Samples are not discarded except by pre-declared rules
   (warm-up exclusion, invalid sentinel filtering), and discard
   counts are stored/shown in advanced view.
4. **Uncertainty shown**: every headline has confidence (§9) and,
   where meaningful, a range («حدود ۱۸ تا ۲۲ مگابیت») instead of
   false precision. Rounding rules §9.4.
5. **Cost before consumption**: estimated MB range + metered/
   roaming/VPN chips before start; actual bytes counted and shown
   after («این تست حدود ۴۲ مگابایت مصرف کرد»).
6. **Failure is a result**: timeouts, captive portal, DNS failure,
   server unreachable each produce a designed fa state with next
   action — never 0 Mbps, never infinite spinner, never crash.
7. **Repeatability**: same conditions ⇒ similar result within
   stated uncertainty; engine changes bump `engineVersion` and
   history marks the boundary («روش تست عوض شده؛ مقایسه با
   قبلش دقیق نیست»).
8. **No dark patterns**: no pre-ticked share, no "test again to
   unlock", no ads, no upsell. Cancel button always visible
   during tests; cancelling keeps partial data labelled partial.

---

## 3. Test orchestration (the standard run)

### 3.1 Pre-flight checklist (automatic, <1 s, no traffic)

1. Snapshot default + candidate networks (doc 13 §2.4 state).
2. Blockers: airplane / no network / captive / unvalidated
   (warn, allow override only for ping/DNS diagnostics with
   label) / roaming (explicit confirm) / Data Saver irrelevant
   foreground.
3. Modifiers: VPN chip, metered chip, IPv6 availability,
   Private DNS mode, RAT/signal snapshot, Wi-Fi snapshot,
   battery saver on (may throttle CPU/radio — warn «حالت
   صرفه‌جویی باتری ممکنه نتیجه رو کمتر نشون بده»), thermal
   state if available (`PowerManager.getThermalHeadroom` API 30+;
   hot device ⇒ warn).
4. Server selection (§4.3) with reachability pre-check limited
   to DNS + TCP connect to chosen endpoint (counts in cost).
5. Cost estimate (§3.5) + mode choice: «تست سریع (کم‌حجم)» /
   «تست کامل» / advanced custom. Default: full on unmetered,
   quick on metered, quick+confirm on roaming.

### 3.2 Sequence (full test)

```
pre-flight → idle latency (≥20 probes) → download (with loaded-latency
probes interleaved) → pause 1s (queue drain) → upload (loaded probes)
→ DNS quick check (optional, separate consent if cleartext rules apply)
→ verdict + evidence + cost actual
```
Quick test: idle latency (10 probes) + download only, shorter
window, capped bytes. Upload-only / ping-only / DNS-only are
separate user choices from test screen (progressive disclosure;
home keeps 3 choices: «تست سرعت», «چرا کنده؟», «بسته‌ام چقدر
مونده؟»).

Order rationale: idle before load (clean baseline); download
before upload (user priority + many links asymmetric; upload
saturation can poison subsequent download via ACK queueing);
drain pause so upload baseline isn't download queue residue.
Loaded-latency probes run *during* each direction separately —
DL-loaded and UL-loaded are different queues and different grades.

### 3.3 Durations and adaptivity

| Mode | DL window | UL window | Byte cap (metered default) | Streams |
|---|---|---|---|---|
| Quick | 4 s steady max | — (or 3 s if chosen) | 25 MB total | 2 |
| Full | 8 s steady max | 8 s steady max | 150 MB total, warn >50 | adaptive 2–6 (§4.2) |
| Advanced | user 3–30 s | user 3–30 s | user cap | user 1–8 |

Early stop: if steady-state variance <5% over trailing 3 s and
≥4 s elapsed, may stop early (saves data/battery) — record
`earlyStop: true`. Slow links (<2 Mbps): extend window up to cap
to gather samples, reduce streams to 1–2, shrink chunks. Very
fast links (>300 Mbps): byte cap may end test before window;
report with confidence note; weak-phone CPU cap detection §4.7.
All caps are hard: engine stops at cap even mid-chunk, counts
actual bytes.

### 3.4 Cancellation and interruption

Cancel tap, network loss, app backgrounded (without FGS session),
incoming call suspending data, thermal critical: stop probes,
close sockets, save partial result labelled «ناتمام» with reason,
never merge partial into history statistics as if complete.
FGS session (doc 13 §10.2) only when user explicitly chose
«ادامه در پس‌زمینه» for a long session.

### 3.5 Data-cost estimation (shown before start)

Estimate = f(mode, streams, window, expected rate unknown ⇒ range).
Honest range presentation:
- Quick: «حدود ۵ تا ۲۵ مگابایت»
- Full unmetered: «معمولاً ۳۰ تا ۱۵۰ مگابایت؛ روی وای‌فای
  حجم‌دار نیست» (only claim unmetered if capability says so)
- Full metered: «ممکنه تا ۱۵۰ مگابایت از بسته‌ات کم کنه» +
  remaining-plan context if plan known («بسته‌ات ۱٫۲ گیگ مونده»)
  + low-data alternative button.
- Roaming: red warning + type-to-confirm? No — single explicit
  confirm with cost, each run. No remember-my-choice on roaming.
Actual bytes: count application payload + estimate overhead
(TLS/TCP/IP ~3–6%) and cross-check `TrafficStats` UID delta;
display «حدود X مگابایت» rounded up. If plan accounting active,
test bytes are inside device usage already — do not double
subtract; merely annotate history entry.

---

## 4. Throughput methodology

### 4.1 Definitions

- **Goodput**: application payload bytes / steady-window seconds.
  Headline is goodput (what user apps experience), labelled
  Mbps = megabits/s, 1 byte = 8 bits, decimal mega (10^6) —
  state in advanced view; plan volumes use operator GB
  conventions separately (doc 04 §4.3) — do not conflate.
- Steady window excludes ramp-up: first max(1 s, time to reach
  80% of eventual median rate) excluded, capped exclusion 3 s;
  exclusion duration stored. Tail: last 250 ms excluded
  (teardown). If window too short after exclusions (<2 s),
  confidence = low.
- Sampling: byte counters per stream read every 100 ms into
  preallocated ring buffer (Rust, no alloc in loop); aggregate
  rate series at 10 Hz; UI gauge updates ≤10 Hz with animation
  interpolation (lively but not lying: gauge shows trailing
  500 ms rate, labelled live; final number is steady median).

### 4.2 Streams and congestion control reality

Single TCP stream under-measures high-BDP paths (rate ≤
window/RTT; loss-sensitive). Many streams overstate what one
app flow gets and can bully shared links. NetNegahban adaptive:
start 2 streams; if aggregate still rising and per-stream rate
limited by RTT/loss pattern, add streams up to 6 (full) with
stagger 300 ms; if link <10 Mbps, stay ≤2. Record stream count
in provenance; advanced view explains: «با ۴ اتصال هم‌زمان؛
دانلود تک‌فایل ممکنه کمتر باشه». Also offer advanced
single-stream mode labelled «تک‌اتصال (شبیه دانلود یک فایل)»
for honest comparison — the M-Lab NDT7 philosophy (single
stream, bulk-transport capacity) is the reference for that mode
[S1][S2].

Congestion control is the endpoints' (server BBR/CUBIC, phone
kernel). We don't control it; server choice (§4.3) therefore
matters and is disclosed. Receive window / socket buffers:
set generous `SO_RCVBUF`/`SO_SNDBUF` where permitted; disable
Nagle for probe sockets (`TCP_NODELAY`) for latency probes,
leave default for throughput. Chunk size: 64–256 KiB reads,
preallocated buffers, zero-copy counting (count, don't copy
payload beyond read buffer; payload is discarded, never stored).

Upload: generate incompressible-ish payload once (random buffer
reused; compressible zeros would flatter middlebox compression
and mislead). Count bytes *acknowledged* where possible? Client
cannot see ACKs directly; use bytes written minus socket send
buffer occupancy estimate + final drain wait (wait for write
completion / server byte-count response if protocol supports).
Headline upload must not count bytes still sitting in phone
buffers — the classic upload overstatement. Protocol (§4.4)
requires server-reported received bytes for final figure when
available; otherwise drain-corrected client figure with lower
confidence.

### 4.3 Server strategy — no backend assumptions

NetNegahban ships **without assuming Amin operates servers**.
Strategy layers, user-visible in server picker:

1. **User-configured endpoint** (advanced): HTTPS URL of a
   known-size file / echo service user trusts (e.g. their own
   server, operator speed-test file). Validate TLS, size,
   range support. Label «سرور خودت».
2. **Bundled public endpoints list** (curated, versioned in
   app, updatable only via app update — no remote config):
   each entry {host, operator/org, city/country, protocol,
   maxBytes, notes, privacyNote}. Candidates must be: HTTPS,
   stable, permissive of measurement traffic (public speed-test
   infrastructure or explicit permission), geographically
   relevant (Iran/domestic first for operator-path realism,
   then regional, then global). **Building agent must verify
   each endpoint's terms before bundling; scraping a random
   CDN file as "speed server" is forbidden.** If no domestic
   endpoint can be verified, ship with regional/global +
   user-configured and say so honestly in About:
   «سرور داخلی رسمی نداریم؛ نزدیک‌ترین سرور عمومی انتخاب
   می‌شه و اسمش رو می‌بینی.»
3. **M-Lab NDT7 as opt-in endpoint**: open protocol, Locate API
   finds nearby server, single-stream WebSocket, server TCP
   stats [S1][S2]. Privacy: M-Lab publishes data incl. client
   IP — explicit opt-in with fa disclosure, never default
   (doc 13 §12.3). Availability from Iran may vary; failure is
   a designed state, not a bug to hide.
4. **LAN test** (advanced, zero internet cost): measure to a
   user-specified local device/IP (e.g. router/NAS HTTP file)
   to separate Wi-Fi bottleneck from internet bottleneck.
   Label «تست داخل خانه (وای‌فای)». This is high-value
   diagnosis for Iran homes and costs no quota.

Selection algorithm: among bundled endpoints, pre-check DNS +
TCP connect RTT (1 probe each, ≤6 candidates, parallel,
timeout 2 s), pick lowest RTT that also passes TLS + small
range GET sanity; show chosen server name/city before start;
user can pin/override. Never silently switch server mid-test;
if chosen fails at start, offer next with explanation.
Anycast endpoints: city label is approximate — «سرور: …
(نزدیک‌ترین نقطه شبکه)».

Domestic vs international path: in Iran, domestic traffic may
be faster/cheaper/zero-rated differently from international.
If both endpoint classes available, advanced test can run
«داخلی» vs «خارجی» separately and diagnosis compares —
never average them into one number.

### 4.4 Wire protocol (our endpoints / user endpoints)

Preferred: HTTPS GET with `Range` requests of known-size
incompressible object (or generated stream endpoint), HEAD/
range sanity first; upload via HTTPS POST/PUT to echo/count
endpoint returning received byte count JSON. Requirements for
bundled endpoints: HTTP/1.1 keep-alive, no compression
(`Accept-Encoding: identity`, verify no `Content-Encoding`),
no caching (`Cache-Control: no-store`, cache-buster query —
note: cache-buster must not leak identifiers; random nonce
only), CORS irrelevant (native), TLS 1.2+.
Fallback plain HTTP only for LAN test or user endpoint with
explicit warning label «بدون رمزنگاری».
WebSocket protocol (NDT7-style) only for M-Lab mode.

### 4.5 Statistics

Headline = **median** of 100 ms aggregate rate samples in
steady window. Also store p10/p90 (variability), mean, max
(advanced only), total bytes, window duration. Variability
display: if p90/p10 > 1.5, verdict mentions instability:
«سرعتت نوسان داره». Confidence §9 from sample count,
variance, stream behaviour, CPU headroom, server RTT.
History comparison uses medians + confidence; overlapping
uncertainty ⇒ «تقریباً مثل قبل» not fake ±0.1 deltas.

### 4.6 What throughput is not

Not plan speed guarantee, not Wi-Fi link rate, not operator
advertised rate. Verdict copy compares to *tasks* (§11.3),
not advertisements. If user entered plan advertised speed,
comparison labelled «نسبت به سرعت اسمی بسته‌ای که خودت وارد
کردی».

### 4.7 Device-limited detection

Weak phone + fast link: TLS + copies + UI can cap result.
Signals: CPU utilisation of engine threads near saturation,
read-loop unable to drain sockets (receive buffer full,
window-limited pattern), thermal throttling. If suspected:
confidence lowered + fa note «ممکنه گوشی‌ات محدودکننده باشه،
نه اینترنتت؛ نتیجه سقف گوشی رو نشون می‌ده». Rust zero-copy
counting, bounded streams, gauge throttling minimise this;
perf CI on weak device quantifies ceiling (doc 06/07).

---

## 5. Latency, jitter, loss

### 5.1 Probe methods (labelled, never conflated)

| Method | What it measures | When used | fa label |
|---|---|---|---|
| UDP echo (our protocol, sequenced, timestamped) | True packet RTT + loss + jitter | Endpoint supports it | «پینگ (UDP)» |
| TCP connect (SYN→SYN-ACK, fresh socket each or SYN on established? fresh) | Handshake RTT incl. server accept | Default fallback | «پینگ (TCP)» |
| TLS handshake / HTTPS request RTT | App-layer RTT incl. server processing | Last fallback | «زمان پاسخ HTTPS» — not called ping |
| ICMP echo | Classic ping | Advanced only if OS permits | «پینگ (ICMP)» |
| DNS query RTT | Resolver path | DNS test §8 | «زمان پاسخ DNS» |

Default endpoint for latency = same server as throughput
(consistency) + optional second target (e.g. domestic vs
international) in advanced. Gateway ping (router 192.168.x.1)
as separate diagnostic «پینگ تا مودم» — separates home Wi-Fi
latency from internet latency; gateway address from
LinkProperties routes; UDP/TCP to gateway may be refused —
failure labelled, not zero.

### 5.2 Idle latency algorithm

- ≥20 probes (full) / 10 (quick), interval 100–200 ms
  randomised ±30% (avoid synchronising with periodic
  interference), timeout 2 s (counted as loss for UDP;
  timeout for TCP labelled separately), warm-up probe
  discarded (ARP/ND, radio wake: first probe after idle
  includes radio RRC promotion on mobile — record it
  separately as «اولین پاسخ (بیدار شدن رادیو)» in advanced;
  headline excludes it, disclosed).
- Headline = median; store min, p95, max, mean, stddev,
  count, timeouts. Min ≈ path floor; median ≈ typical;
  p95 ≈ bad moments. Verdict uses median + p95.
- Radio state note: mobile idle→connected promotion can add
  100s of ms to first packets in real apps too — advanced
  explanation, not hidden.

### 5.3 Jitter

Definition (normative): mean absolute difference between
consecutive RTTs, `mean(|rtt[i] − rtt[i−1]|)`, over idle
probes; also store RFC 3550-style smoothed jitter in advanced.
Do not use stddev and call it jitter (different quantity;
label if shown). Jitter from <10 samples = low confidence.
Loaded jitter reported separately from idle.

### 5.4 Packet loss

Only UDP echo (or ICMP) with sequence numbers yields honest
loss: `lost = sent − received(within timeout+late window)`,
late arrivals counted separately, duplicates counted.
Minimum 50 packets for a % headline (100 preferred);
below that show counts only («۱ از ۲۰ گم شد») without %.
TCP timeouts ≠ packet loss; HTTPS failures ≠ loss. Loss
during throughput load vs idle reported separately.
Interpretation bands (guidance): 0% «بدون گم‌شدن», <1%
«کم», 1–3% «محسوس برای تماس/بازی», >3% «زیاد». Always with
n/N: «۲٪ (۲ از ۱۰۰)».

### 5.5 Loaded latency & bufferbloat / responsiveness

Method aligned with IETF responsiveness-under-working-
conditions work: measure RTT while link is saturated in each
direction, express also as RPM = 60000 / RTT_ms [S3][S4].
- During DL steady window: latency probes every 100 ms
  (max 4 outstanding) to same endpoint (separate socket/
  connection so probe isn't queued behind bulk data in our
  own buffers; network queueing is what we want to observe).
- Same during UL. Also optional both-directions phase
  (advanced).
- Report per direction: loaded median, p95, delta vs idle
  median, RPM (from trimmed mean per IETF draft approach:
  discard slowest decile? — implement: RPM from mean of
  samples after discarding top 10% slowest, document in
  advanced; store raw samples for audit).
- Grade (delta-based, plain fa):
  A+ delta <5 ms «عالی», A <30 «خوب», B <60 «قابل قبول»,
  C <200 «ضعیف — زیر بار کند می‌شه», D <400 «بد», F ≥400
  «خیلی بد — وقتی دانلود می‌کنی همه‌چیز می‌خوابه».
  Grade from worse direction; both shown. RPM bands
  cross-reference: >6000 excellent, 1000–6000 good,
  300–1000 fair, ≤300 poor [S3] — show RPM in advanced,
  grade+sentence for beginners.
- Caveats in UI when relevant: Wi-Fi weak signal inflates
  loaded latency (local queue/retry) — diagnosis §11
  separates; VPN path queueing labelled; single test at
  busy hour ≠ permanent grade — history trend matters.

### 5.6 Latency targets interpretation (task fitness)

Guidance bands for idle median to a *nearby* server
(far server = higher floor; always show server city):
<20 ms «عالی برای بازی», 20–50 «خوب», 50–100 «برای تماس و
فیلم خوب، بازی رقابتی سخت», 100–200 «محسوس», >200 «زیاد».
International server from Iran commonly 80–200 ms — verdict
must contextualise server distance, never shame user for
geography: «سرور خارجیه؛ پینگ داخلی‌ات کمتره» when domestic
measurement exists.

---

## 6. Stability / long watch (user-started session)

Optional 1–5 min session: UDP/TCP probes 2/s + signal/Wi-Fi
snapshots 1/s + optional light throughput pulses (advanced).
Outputs: RTT timeline chart (spacious, RTL-aware time axis),
loss events, RAT/signal changes, verdict «قطعی‌های کوتاه
داری» patterns. FGS only if user backgrounds it (doc 13
§10.2). Data cost tiny for probes (~KB/min) — stated.
This serves gamers/callers diagnosing intermittent drops
that a 10 s test misses. Storage: downsampled series,
bounded size, auto-prune.

---

## 7. DNS measurement

### 7.1 Resolver set

Default list (each labelled with operator + protocol +
privacy note; user can add custom, remove, reorder):
- Current network resolver(s) («DNS فعلی شبکه‌ات») — from
  LinkProperties; if Private DNS strict, effective resolver
  is that hostname (DoT).
- Operator resolver if identifiable from network (same as
  current usually; don't duplicate).
- Cloudflare 1.1.1.1 / one.one.one.one (DoT/DoH available)
- Google 8.8.8.8 / dns.google
- Quad9 9.9.9.9 / dns.quad9.net (malware-filtering — label)
- Shecan / 403.online-type domestic resolvers: include only
  with accurate neutral labelling («سرویس DNS داخلی؛
  کارکردش رو خودشون توضیح دادن») and verified current
  addresses at build time; never present as circumvention
  instruction; user can delete. If verification impossible,
  omit from defaults, allow custom entry. (Doc 04 §9.)
- Custom: IP/hostname + protocol (UDP/TCP/DoT/DoH).

### 7.2 Protocol honesty

Compare like with like: UDP vs UDP, DoT vs DoT, DoH vs DoH
separate tables or protocol column per row. Connection
setup for DoT/DoH measured separately from query RTT;
connection reuse across queries (handshake once) — a
benchmark opening fresh TLS per query measures handshakes,
not DNS [S5]. Private DNS active ⇒ cleartext rules
doc 13 §9. VPN active ⇒ label path.

### 7.3 Query corpus & caching fairness

- Cached-name set: popular stable names (bundled list,
  e.g. well-known global + Iranian services' domains —
  names only, no user browsing history ever used).
- Uncached set: unique random subdomain under a controlled
  domain we have rights to query (or NXDOMAIN-style unique
  names under a public test domain if available) so each
  resolver does real recursion; unique per resolver so one
  resolver's cache doesn't warm another's [S5][S6].
  If no controlled domain available, uncached measurement
  is omitted and labelled — do not hammer random real
  domains.
- A and AAAA separately; record answer family, TTL,
  rcode, truncated (TC→TCP retry) events.
- Per resolver: warm-up query (unscored), then ≥30 cached +
  ≥20 uncached queries interleaved round-robin across
  resolvers (time fairness), timeout 3 s, randomised order.
  Quick mode: 10+10, confidence labelled lower.
- Stats: median + p95 + failure % per class; headline
  ranking by cached median with p95/failure as tie-break
  and reliability gate (failure >10% ⇒ «نامطمئن» regardless
  of speed). No single composite score hiding failures.

### 7.4 Correctness & policy checks (neutral language)

- NXDOMAIN handling: random nonexistent name must return
  NXDOMAIN; if it returns an address ⇒ «این DNS برای
  اسم‌های ناموجود هم جواب ساختگی می‌ده» (hijack/redirect
  behaviour) with evidence.
- Answer divergence: same name, different resolvers,
  materially different answers ⇒ list, neutral wording
  (CDN localisation and filtering both cause this).
- DNSSEC validation: only if test names under controlled
  domain exist (valid vs bogus signature); otherwise omit,
  don't claim.
- Filtering disclosure: resolvers known to filter
  (Quad9 malware, family filters) labelled from their own
  documentation; we don't probe blocked-content lists.

### 7.5 Guidance, not silent changing

App never changes system DNS. Output: ranked table +
sentence («DNS فعلی‌ات از همه سریع‌تره؛ عوضش نکن» is a
valid, common verdict) + optional Private DNS guidance
flow (doc 13 §9) with hostname copy button for DoT-capable
choice. Warn: fastest ≠ most private; foreign resolver
sees query names; domestic resolver subject to domestic
rules; encrypted ≠ anonymous. Balanced fa copy, no fear
marketing.

---

## 8. Signal & Wi-Fi measurement detail

(Full platform detail doc 13 §4/§6; here: interpretation.)

### 8.1 Mobile

- Live snapshot 1 Hz max UI, median of last 5 samples for
  headline (signal fluctuates; single sample is noise).
- Bands per RAT (RSRP LTE / SS-RSRP NR / RSCP WCDMA /
  RxLev GSM) + quality modifiers: RSRQ <−15 or SINR <0 dB
  downgrades verdict one step with explanation «قدرت
  هست ولی کیفیت/تداخل بده» (congested/interfered cell).
- RAT ceiling honesty: EDGE/HSPA fallback ⇒ expected
  speed ceiling stated; 5G NSA labelled; band shown
  advanced. Signal history chart in stability session.
- «جای بهتر پیدا کن» live mode: big number + trend arrow +
  sound/haptic optional (accessibility), user walks;
  no location recording. This is genuinely useful and
  honest — promote it.

### 8.2 Wi-Fi

- Current: RSSI median-of-5, link tx/rx rates, band/
  channel/width, standard (Wi-Fi 4/5/6/7 naming fa:
  «وای‌فای ۶»), security type warning if open/WEP
  («این شبکه رمز نداره/ضعیفه») factual, no panic.
- Scan analysis: per-channel congestion score =
  Σ over APs of weight(RSSI) × overlap(channel distance,
  width); recommend 1/6/11 (2.4 GHz) or emptier 5 GHz
  channel; show age of scan; throttle countdown.
- Bottleneck logic: if link rate < measured internet
  need or RSSI <−70 and LAN test ≈ internet test ⇒
  Wi-Fi-limited verdict. If 2.4 GHz crowded and AP
  supports 5 GHz (seen in scan same SSID/BSSID family —
  careful: same SSID on both bands is hint, not proof)
  suggest trying 5 GHz near router / 2.4 far.

---

## 9. Confidence, uncertainty, rounding

### 9.1 Confidence levels

`high | medium | low` per metric, computed from:
sample count, variance (IQR/median), duration, network
stability during test (capability changes), CPU headroom,
server RTT vs throughput plausibility (BDP), method
fallbacks used, sentinel/missing platform data.
UI: small chip «اطمینان: بالا/متوسط/کم» + tap explains
why in fa («چون سرعت خیلی نوسان داشت»). Low confidence
headline shown with range and «دوباره تست کن» suggestion,
never hidden.

### 9.2 Uncertainty range

Throughput: [p25, p75] of steady samples or median ±
1.4826·MAD, whichever wider; display if width >15% of
median. Latency: median with p95. DNS: median with p95.
Usage/plan: doc 04 ranges. Ranges in fa numerals per
setting, RTL-safe formatting (bidi isolation for numbers/
units — test with Persian text + Latin units).

### 9.3 Comparability

History entries comparable only if same network kind,
same server class (domestic/international/LAN), same
method/engine major version, VPN state same. UI warns on
incomparable comparison instead of drawing misleading
trend line. Trend uses rolling median of comparable runs.

### 9.4 Rounding (no false precision)

Throughput: <10 Mbps 1 decimal; 10–100 integer; >100
nearest 5. Latency: integer ms (<10 ms: 1 decimal
advanced only). Loss: integer % + counts. Usage: MB
integer <1 GB, GB 2 decimals plan view / 1 decimal home.
Signal: integer dBm/dB. Persian numerals option converts
digits, not values; thousands separator fa style.

---

## 10. Diagnosis evidence rules («چرا کنده؟»)

### 10.1 Principle

Diagnosis = ranked hypotheses, each with evidence for,
evidence against, confidence, and a user action. Never
single-cause certainty from one metric. Beginner sees
top hypothesis + one action; advanced sees full table.

### 10.2 Hypothesis catalogue (evidence rules)

| Hypothesis (fa) | Evidence for | Evidence against / check |
|---|---|---|
| «وای‌فای ضعیفه» | RSSI <−70, link rate low, gateway ping high/lossy, LAN test slow | RSSI good + LAN fast ⇒ not Wi-Fi |
| «کانال وای‌فای شلوغه» | Scan congestion score high on current channel, jitter high, neighbours strong | 5 GHz clean channel |
| «سیگنال موبایل ضعیفه» | RSRP <−105, SINR <0, RAT fallback | RSRP/SINR good |
| «سلول شلوغه / کیفیت سیگنال بده» | RSRP ok but RSRQ <−15, SINR low, speed varies by hour (history) | Consistent all hours |
| «مودم/صف‌بندی (بافربلوت)» | Idle ping ok, loaded delta grade C–F | Loaded delta small |
| «DNS کنده» | DNS median >100 ms or failures, throughput ok once connected | DNS fast |
| «سرور مقصد دوره/کنده» | Domestic test fast, international slow; idle ping floor high to that server only | All servers slow |
| «VPN مسیر رو کند کرده» | VPN on; (user-run comparison without VPN faster — we never toggle VPN) | — |
| «بسته تموم/محدود شده» | Plan remaining ~0 or speed ≈ known throttle plateau + plan state; user calibration | Remaining plenty |
| «شبکه تأیید نشده/پورتال» | Captive/unvalidated state | Validated |
| «گوشی محدودکننده‌ست» | CPU saturation §4.7, thermal, battery saver | Headroom ok |
| «مصرف هم‌زمان بقیه» | Per-app usage spike during test, other devices unknown (say unknown) | — |
| «اختلال/فیلترینگ مسیر خاص» | Specific endpoints fail while others work, DNS divergence | Everything fails equally (more basic cause) |

Language: possibilities ranked («محتمل‌ترین دلیل…»),
evidence bullets in fa, action per hypothesis (move
closer, try 5 GHz, test at another hour, check plan in
operator app, restart modem guidance, SQM mention for
advanced home users without router-credential asks).
Forbidden: blaming operator with certainty, promising
fix, suggesting circumvention, hidden codes, band-lock
hacks, or root.

### 10.3 Task fitness verdicts

From measured DL/UL/idle+loaded latency/jitter/loss:
- «وب‌گردی و پیام‌رسان» needs ~1 Mbps, latency tolerant
- «فیلم HD» ~5 Mbps sustained, «فیلم 4K» ~25 Mbps
- «تماس تصویری» UL+DL ≥2 Mbps, jitter <30 ms, loss <2%
- «بازی آنلاین» idle <80 ms (near server), jitter <20,
  loss <1%, loaded grade B or better
- «کلاس/جلسه آنلاین» like call + stability
Each: «خوب / مرزی / سخت» with the limiting metric named.
Thresholds are guidance constants in Rust with tests;
cite as rules of thumb in advanced view, not guarantees.

---

## 11. Rust engine design constraints

- Pure core: statistics, diagnosis, plan math, DNS packet
  build/parse, probe scheduling logic testable without
  Android/network via injected clock + transport traits.
- Async I/O (tokio) bounded concurrency; no allocation in
  probe/sample loops (preallocated buffers/ring); batched
  FFI callbacks ≤10 Hz to UI; cancellation token everywhere;
  timeouts on every await; panic=abort in core with FFI
  catch (doc 11).
- Deterministic given recorded samples: diagnosis/stats
  replay from fixture JSON in tests (§13).
- Criterion benches: stats over 10k samples, DNS parse,
  diagnosis eval; regression gate doc 11.
- No unsafe except audited FFI/socket shim with comments
  + tests. `cargo-audit` in CI. rustls for TLS; no OpenSSL.

---

## 12. History, share, export

- History: local DB, per run provenance + headline +
  samples summary (raw samples optional, bounded, prune
  >90 days default user-configurable). Charts: comparable
  series only (§9.3), Jalali axis in fa (doc 04 §5).
- Share card: user-tapped, preview, redacted (no SSID/
  BSSID/IP/cell IDs/per-app data; server city + network
  kind + metrics + date Jalali). Image or text; fa layout
  RTL correct.
- Export JSON: schema-versioned, redaction options,
  provenance included. Import restores history/plans.

---

## 13. Test fixtures (measurement)

1. Synthetic sample series: ramp-up shapes, steady,
   collapsing mid-test, spiky, slow-link, CPU-capped
   pattern ⇒ assert median/range/confidence/early-stop.
2. Latency traces: clean, jittery, loss bursts, late
   packets, radio-wake first probe, loaded-queue ramps
   ⇒ grade/RPM assertions.
3. DNS fake resolver: cached/uncached timing, NXDOMAIN
   hijack, divergence, truncation, DoT handshake costs,
   failures ⇒ ranking + labels.
4. Diagnosis scenarios: each §10.2 hypothesis with
   evidence sets, plus conflicting-evidence cases ⇒
   ranking + fa string keys.
5. Local loopback/LAN integration: throttled local server
   (tc/netem in CI where available, else token-bucket
   fake) at 1/10/100 Mbps, RTT 5/50/150 ms, loss 0/2%
   ⇒ engine accuracy within stated uncertainty.
6. Cost-cap tests: byte caps never exceeded >2%;
   cancel leaves no sockets/threads; network-switch
   abort path.

---

## 14. Sources

- [S1] M-Lab NDT overview (single-stream bulk transport,
  ndt7 WebSocket, TCP stats): https://jduckles.github.io/m-lab-kb/test-ndt/
- [S2] NDT7 methodology summary (Locate, ~10 s/direction,
  median steady-state): https://hanoilug.org/speed-test/methodology/
- [S3] IETF draft — Responsiveness under Working
  Conditions (RPM): https://www.ietf.org/archive/id/draft-ietf-ippm-responsiveness-04.html
- [S4] IETF datatracker — draft-cpaasch-ippm-responsiveness:
  https://datatracker.ietf.org/doc/html/draft-cpaasch-ippm-responsiveness
- [S5] DNS benchmark fair method (cached vs uncached,
  median/p95, connection reuse): https://www.dnsium.com/blog/how-to-benchmark-dns-servers
- [S6] RIPE Labs — costs/benefits of DNS, DoT, DoH
  (connection reuse methodology): https://labs.ripe.net/author/austin_hounsel/analysing-the-costs-and-benefits-of-dns-dot-and-doh-for-the-modern-web/
- Platform sources: doc 13 §15.

Research date: 2026-12-24. Endpoint list and resolver
addresses must be re-verified at build/release time.

---

## Appendix A — Worked examples (normative behaviour)

### A.1 Weak Wi-Fi blamed on operator — corrected

Inputs: Wi-Fi RSSI −79 dBm, link rx 26 Mbps, gateway ping
median 38 ms jitter 25 ms, internet DL median 17 Mbps,
idle ping (domestic server) 64 ms, loaded DL delta +180 ms.
Verdict beginner: «مشکل اصلی وای‌فایه، نه اینترنتت. از مودم
دوری؛ نزدیک‌تر شو یا باند ۵ گیگاهرتز رو امتحان کن.»
Evidence: RSSI weak, link ceiling near measured DL,
gateway latency already high before internet. Confidence
high. Action: retest near router (one-tap «دوباره تست کن»).

### A.2 Good signal, congested cell, evening

Inputs: LTE RSRP −84, RSRQ −17, SINR 1 dB, DL 6 Mbps at
21:00, history DL 38 Mbps at 03:00 same cell/band, idle
ping 58 ms, loaded delta +40 ms. Verdict: «سیگنالت خوبه
ولی سلول شلوغه؛ شب‌ها سرعتت می‌افته. دانلود سنگین رو
بنداز شبانه/صبح زود.» Not: «اپراتور داره محدودت می‌کنه»
(no evidence of throttling vs congestion).

### A.3 Bufferbloat on home line

Inputs: DL 72 Mbps, UL 9 Mbps, idle 14 ms, loaded UL
median 640 ms grade F, loaded DL +55 ms grade B.
Verdict: «سرعتت خوبه ولی وقتی آپلود می‌کنی، بقیه کارها
می‌خوابن (بافربلوت). موقع تماس، آپلود سنگین رو نگه دار.»
Advanced: SQM/fq_codel guidance for router owners,
no credential ask, no router login automation.

### A.4 DNS is the problem

Inputs: DL 45 Mbps, idle 22 ms, current DNS median
310 ms p95 900 ms failures 8%, Cloudflare DoT median
28 ms, operator UDP median 35 ms. Verdict: «اینترنتت
سریعه؛ باز شدن سایت‌ها به خاطر DNS کنده.» Guidance:
Private DNS flow with hostname copy; warn privacy
trade-off; «عوض نکردن» also presented.

### A.5 VPN path

Inputs: VPN on, DL 12 Mbps via VPN, idle 145 ms to
foreign server. Verdict labels VPN path, compares only
to prior VPN runs, suggests user-run comparison with
VPN off if they wish — app never toggles VPN.

### A.6 Plan exhausted plateau

Inputs: remaining calibrated 0, DL steady 0.5 Mbps,
signal excellent, history DL 40 Mbps yesterday.
Verdict: «حجمت تموم شده و سرعتت روی سقف محدودیت
نشسته؛ اپ اپراتور رو چک کن.» Hypothesis ranked first
because plan state + plateau + signal evidence align;
still phrased as محتمل, with operator check action.

## Appendix B — Engine pseudocode (Rust core contract)

```
run_throughput(cfg, transport, clock, cancel) -> Result<ThroughputResult>
  streams = adaptive_initial(cfg, link_estimate_hint)
  spawn stream tasks (bounded), each: bound socket, TLS, range GET/POST
  sampler task: every 100ms read atomic byte counters -> ring buffer
  loaded-latency task: probe every 100ms, max 4 outstanding
  stop conditions: window elapsed | byte cap | cancel | network lost
                    | early-stop variance rule
  steady = samples[exclude_ramp .. len-exclude_tail]
  headline = median(steady); range = percentiles; confidence = score(...)
  assert bytes_counted <= cap * 1.02
```

All thresholds/constants live in one `MeasurementConfig`
struct versioned with `engineVersion`; changing a constant
that affects comparability bumps engine major version.

---

## Stage 06 throughput implementation (download)

- Transport: HTTP/1.1 over tokio + rustls (webpki roots); TLS certificates are verified and
  never bypassed. Only the bundled server allowlist (`cloudflare` public speed endpoint) is
  accepted by the FFI config; fixture endpoints are test-only.
- Connections: start `min(max_connections, 4)` parallel streams; if `max_connections >= 8`
  and the first 1.5 s has not consumed the data cap, four additional streams are added once
  (bounded by config 1..8). Weak-phone/data-saver callers pass `max_connections = 4`.
- Buffers: one preallocated 64 KiB buffer per connection; reads reuse it. Total bytes are
  reserved atomically from the configured cap before each read, so measured bytes never
  exceed Low 5 MB / Normal 25 MB / Full 100 MB and allocations stay out of the read loop.
- Sampling: a 100 ms tick computes instantaneous bits/s from cumulative bytes into a
  preallocated sample vec (10 Hz ≤ 15 Hz progress coalescing ceiling). Progress callbacks
  carry only complete snapshots (elapsed, instant bps, bytes, active connections, cap).
- Ramp/steady statistics: the first 20% of samples are excluded from the steady window
  (`nn-stats::summarize_throughput`); reported download speed is the steady-window median
  with sample count and confidence (High ≥8 samples and CV ≤0.25; Medium CV ≤0.5; else Low).
- Cancellation: checked every 100 ms and at every read/connect with a 50 ms poll; socket
  tasks are aborted and dropped, returning `Cancelled`; a last progress snapshot carries
  `partial_bps` when a steady window exists. Partial results are never saved as final.
- Timeouts: connect/TLS 5 s, phase deadline from config (5–60 s). No operation hangs.
- Fixture accuracy: shaped local TCP server at 4 × (16 KiB / 25 ms ≈ 0.655 MB/s per stream ≈ 5.24 Mbps)
  measured 20.89 Mbps vs expected 20.97 Mbps (ratio 1.00, 18 samples) in CI; cancellation
  returned in <350 ms with partial snapshot; bytes used 5,000,000 exactly (cap respected).

---

## Stage 07 upload, loaded latency and bufferbloat

- Upload engine mirrors download: bounded parallel POST streams (1–8, start 4, one-time
  expansion to 8 if configured and cap not consumed at 1.5 s), preallocated 64 KiB
  deterministic payload buffer generated once per connection, atomic cap reservation before
  each write so Low/Normal/Full caps are never exceeded, 10 Hz sampler, same ramp exclusion
  and steady-window median/confidence.
- Upload failure is isolated: if the upload endpoint rejects or stalls, the download number
  is still returned with `upload_failed = true` and the UI labels upload «اندازه‌گیری نشد»;
  no zero value is faked.
- Idle latency baseline: 5 TCP-connect handshake probes spaced 80 ms (method labelled TCP
  connect, not ICMP), median reported in microseconds.
- Loaded latency: background TCP-connect probes every 250 ms (2 s timeout) run concurrently
  during download and during upload; median of each phase is stored; progress snapshots carry
  the latest probe for the live chip.
- Bufferbloat grade: delta = max(0, max(loaded_down, loaded_up) − idle) in ms; bands:
  A ≤ 30, B ≤ 60, C ≤ 100, D ≤ 150, E ≤ 250, F > 250 ms. This is an interpretation of the raw
  numbers (raw ms always shown; explanation sheet states thresholds and that it is not a
  separate measurement). When idle or loaded samples are missing, grade is `None` (UI:
  «نامشخص»), never guessed.
- Orchestrator: idle ping → download → upload → result; cancellation during upload keeps the
  download result in the partial progress snapshot and returns `Cancelled`; partial results
  are not saved as final.
- Fixture evidence: download shaped fixture 20.9 Mbps vs 21.0 Mbps expected (ratio 1.00,
  18 samples, exact 5,000,000-byte cap); upload fixture verifies protocol completion and cap
  accounting (loopback kernel buffers make shaped upload rate infeasible in local fixture);
  grade boundaries unit-tested at every band edge and invalid inputs rejected.

---

## Stage 08 ping, jitter and loss (honest method labels)

- Methods: UDP probe (DNS-wire query to port 53 or echo payload for fixtures) preferred; if
  no reply, TCP-connect handshake fallback is used and labelled «روش: TCP — چون ICMP روی این
  شبکه بسته است»; ICMP is never claimed on Android because raw sockets are not permitted
  (explicit request returns typed `Unsupported{feature:"icmp_not_permitted_on_android"}`).
- Targets: home gateway (detected via default route when available, TCP port 80), global DNS
  1.1.1.1 / 8.8.8.8 (UDP/TCP port 53), custom single host/address (TCP port 443). Custom input
  rejects schemes, spaces, paths, commas/multiple targets; private IP allowed only as single
  target with the same rate caps.
- Rate limits: interval 200–5000 ms (default 500 ms), count 1–120 (default 10), per-probe
  timeout 200–5000 ms (default 1000 ms); no port scan/flood features exist.
- Statistics: sent/received/loss basis points; min, P50, P95, max (linear interpolation over
  sorted real samples); jitter = mean absolute successive-difference of RTTs (docs/03 );
  sample count always shown.
- Cancellation: checked between probes and inside 50 ms sleeps; cancel returns promptly and
  never blocks UI. Timeouts are typed `Timeout{phase:Ping}`.
- Fixture evidence: local UDP echo dropping every 4th probe (25% loss, +20 ms delay) measured
  sent=12, received=9, loss_bp=2500, p50≈21.5 ms, jitter≈0.5 ms; TCP-only fixture verified
  fallback method is reported as TcpConnect (3/3 replies, 0 loss).

---

## Stage 09 DNS wire format and benchmark

- Hand-rolled wire encoder/decoder in nn-measure::dns with strict bounds (labels <=63,
  name <=253, compression pointer bounds + hop limit 16, truncated packet errors). Property/fixture
  malformed corpus never panics; borrowed-slice parser returns owned answers only at the edge.
- Query set: example.com, dns.google, nic.ir; rounds 1–5 (default 3); timeout 300–5000 ms
  (default 1200). UDP first; truncated or failed UDP falls back to TCP (2-byte length prefix)
  and result method is labelled UDP or TCP fallback. No system DNS change ever; guidance
  deep-links to Android Private DNS settings only.
- Hijack heuristic is conservative: flags only known sinkhole/block-page answers (0.0.0.0,
  loopback, 10.10.34.34/35/36) as «مشکوک»; suspicious resolvers are excluded from the
  recommendation, never accused as certain. Catalogue labels Shecan/403 as Iran sanctions
  resolvers whose third party sees queries; Cloudflare/Google/Quad9 labelled global.

---

## Stage 11 plan model, Jalali calendar and pace prediction

- Jalali conversion uses the Borkowski/jalaali break-year table (supported SH 1300–1500) in
  nn-plan, with known vectors (1403-01-01 = 2024-03-20, leap Esfand 1403-12-30 = 2025-03-20,
  1404-01-01 = 2025-03-21, 1400-01-01 = 2021-03-21) and proptest round-trips against JDN.
- Plan math: effective volume = volume + min(rollover, rollover cap); effective used = max(0,
  used + manual operator offset); remaining = effective volume − effective used (saturating).
  Daily pace = effective used / max(1, elapsed days); predicted days to empty = remaining / pace
  clamped to days left (0 if exhausted); required daily = remaining / max(1, days left).
  Night-quota windows use [start, end) and support midnight-crossing windows; presets are
  editable templates dated 2026-12-24, never live offers or prices.
