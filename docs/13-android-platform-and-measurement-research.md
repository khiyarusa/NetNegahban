# 13 — Android platform & measurement research (نگهبان اینترنت / NetNegahban)

> Status: research baseline for the building agent. Read together with
> `docs/03-measurement-science.md` (algorithms) and
> `docs/04-iran-operators-plans.md` (Iran operators/plans/Jalali).
> This document answers: *what can a normal (non-privileged) Android app
> actually know, on which Android version, with which permission, and
> where does the platform lie, redact, throttle, or go silent?*
> Every feature in NetNegahban must be designed from these facts, not
> from wishful thinking. Honest/offline/private is a product rule
> (`AGENTS.md` rules 6 and 11); this doc is how that rule survives
> contact with the real Android platform.
>
> Language note: product UI is Persian-first (fa, RTL), English and
> Russian complete. This research doc is in English for precision, with
> the exact Persian user-facing strings specified where wording matters.
> Persian strings here are normative: the building agent copies them,
> it does not improvise translations for measurement honesty states.

---

## 0. Executive summary — the ten platform truths

1. **There is no single "internet state".** Android models many
   `Network` objects (Wi-Fi, cellular per SIM, VPN, Ethernet, Bluetooth
   tether…), each with its own `NetworkCapabilities` and
   `LinkProperties`. The "default network" is merely the one the system
   prefers for this app right now. NetNegahban must always say *which*
   network a number belongs to.
2. **Validated ≠ fast, connected ≠ validated.** `NET_CAPABILITY_INTERNET`
   means "configured to reach the internet"; `NET_CAPABILITY_VALIDATED`
   means the system actually probed and succeeded last time it checked;
   `NET_CAPABILITY_CAPTIVE_PORTAL` means a sign-in wall was detected.
   A phone can be "connected to Wi-Fi" with zero usable internet.
3. **Usage stats are gated behind a Settings toggle, not a runtime
   permission.** `PACKAGE_USAGE_STATS` is never granted by a dialog;
   the user must enable "Usage access" in Settings. Without it the app
   can only see its *own* usage (API 24+). Design the whole plan
   feature to degrade gracefully without it.
4. **Wi-Fi scan results are location data in Android's eyes.**
   `startScan()`/`getScanResults()` need `ACCESS_FINE_LOCATION` even
   when targeting Android 13+, plus location services switched on, and
   scans are throttled (foreground ≈ 4 scans / 2 min; background
   combined ≈ 1 / 30 min). `NEARBY_WIFI_DEVICES` (Android 13+) does
   **not** replace the location requirement for scanning.
5. **Cell identity/signal is permission- and OEM-dependent.**
   `allCellInfo` needs fine location; many fields return
   `CellInfo.UNAVAILABLE` / `Integer.MAX_VALUE` sentinels; some OEMs
   return empty lists. RSRP/RSRQ/SINR are readable on LTE/NR when the
   modem reports them — never invent them when absent.
6. **Dual SIM means two subscriptions, one default data path (usually).**
   `SubscriptionManager` + `TelephonyManager.createForSubscriptionId()`
   identify each SIM; but ordinary sockets follow the default network.
   The app cannot casually "test SIM 2" while SIM 1 is the data SIM
   without requesting that specific network — and even then the system
   may refuse or the radio may be standby-only (DSDS).
7. **VPN changes everything and must be detected, not fought.**
   A VPN network has `TRANSPORT_VPN` and lacks `NET_CAPABILITY_NOT_VPN`.
   Measurements through a VPN measure the VPN path. Label them; never
   present VPN-path speed as operator speed; never try to bypass it.
8. **Private DNS (DoT) is a user setting the app can read but not set.**
   `LinkProperties.isPrivateDnsActive()` / `getPrivateDnsServerName()`
   (API 28+) tell the mode. When Private DNS is active, the app must
   not send cleartext DNS probes that leak queries the user chose to
   encrypt — benchmark design must respect this (see §9, doc 03 §8).
9. **Background work is rationed.** Foreground service types are
   mandatory from Android 14; `dataSync` is time-capped from Android
   15; exact alarms are denied by default for new installs targeting
   Android 13+; WorkManager periodic minimum is 15 min; widget
   `updatePeriodMillis` floor is 30 min. A "live guardian" that polls
   every second in background is impossible and would be dishonest to
   promise. Design for event-driven + periodic, with visible staleness.
10. **Every number needs provenance.** Source API, network identity,
    timestamp (monotonic + wall), permission state, and confidence.
    If provenance is missing, the UI shows "نمی‌دانم" honestly instead
    of a plausible-looking fake. This is the anti-fake rule (doc 03 §2).

---

## 1. Supported Android versions — decision and rationale

### 1.1 Recommendation

| Item | Value | Why |
|---|---|---|
| `minSdk` | **26 (Android 8.0)** | First version with notification channels, background execution limits in modern form, `NetworkCallback` maturity, and a sane `JobScheduler`. Below 26 the permission and background models differ enough to double QA cost for a tiny, shrinking user share. Weak-phone users in Iran are disproportionately on old devices, so going lower than 26 was considered — but Android 7 devices cannot do reliable per-network callbacks or modern TLS defaults; the honest choice is 26 with excellent weak-device performance, revisited only with real user data. |
| `targetSdk` | **latest stable at build time (35/36)** | Store policy and FGS-type enforcement assume it. All version-gated behaviour below is written as "if SDK ≥ X" so target bumps don't break logic. |
| `compileSdk` | latest stable | Access to newest APIs behind `Build.VERSION` checks. |
| ABIs | `arm64-v8a` primary, `armeabi-v7a` (weak/old phones — first-class per vision), `x86_64` emulator only | Rust core built per ABI; AAB splits so a weak phone never downloads other ABIs. |

### 1.2 What changes by version (only what NetNegahban touches)

| API | Android | Change that matters here |
|---|---|---|
| 23 | 6.0 | Runtime (dangerous) permissions. Baseline mental model. |
| 24 | 7.0 | `NetworkStatsManager` own-UID queries without usage access; multi-window (ignore). |
| 26 | 8.0 | **minSdk.** Notification channels mandatory; background service start restrictions; `WifiManager.startScan` throttling begins; `getNetworkCapabilities` reliable. |
| 27 | 8.1 | Minor; `NetworkCallback` improvements. |
| 28 | 9 | Private DNS (DoT) + `isPrivateDnsActive()`; `startScan()` deprecated; scan throttling formalised (fg 4/2min, bg 1/30min); `SignalStrength.getCellSignalStrengths()`; foreground service permission `FOREGROUND_SERVICE` required in manifest. |
| 29 | 10 | Dark theme; gesture nav; `setWifiEnabled()` no-op for apps targeting 29+; MAC randomisation default; `NetworkCapabilities` transport info groundwork; scoped storage (export via SAF only); `TelephonyManager.getDataNetworkType()` permission tightening. |
| 30 | 11 | `NetworkStatsManager` bucket refinements; `SubscriptionManager` opportunistic subs; one-time permissions; package visibility (deep-links to operator apps need `<queries>`); `WifiNetworkSuggestion` maturity. |
| 31 | 12 | `WifiManager.getConnectionInfo()` deprecated → `NetworkCapabilities.getTransportInfo()`; SSID/BSSID redaction unless callback registered with `FLAG_INCLUDE_LOCATION_INFO` + fine location; approximate location; splash screen API; exact-alarm permission `SCHEDULE_EXACT_ALARM` introduced; FGS background-start restrictions tightened. |
| 32 | 12L | Large-screen; ignore except layout. |
| 33 | 13 | `POST_NOTIFICATIONS` runtime permission; `NEARBY_WIFI_DEVICES` runtime permission; per-app language; photo picker (n/a); exact alarms no longer pre-granted to most new installs targeting 33+. |
| 34 | 14 | FGS types mandatory + type permissions (`FOREGROUND_SERVICE_DATA_SYNC`, `..._SPECIAL_USE`, …); partial media access (n/a); `NetworkStatsManager` / telephony permission refinements; credential manager (n/a — no accounts). |
| 35 | 15 | `dataSync` FGS 6-hour cap + `onTimeout()`; edge-to-edge enforced; 16 KB page size for native libs (Rust `.so` must be 16 KB-aligned — CI gate); `mediaProcessing` FGS type. |
| 36 | 16 | Assume: further background tightening. Keep all background behaviour behind WorkManager/FGS abstractions so policy changes are one-place fixes. Verify against release notes at target-bump time; do not hard-code assumptions from this doc. |

Rule: **never branch on `targetSdk`; branch on `Build.VERSION.SDK_INT`
for behaviour, and declare manifest permissions with `maxSdkVersion`
where a permission is only needed on old versions** (e.g. location for
Wi-Fi on old APIs is still needed on new APIs for scans — see §6 — so
that one is *not* capped; `WRITE_EXTERNAL_STORAGE` is never declared).

---

## 2. Connectivity core: ConnectivityManager

Source: Android Developers, "Read network state" and
`ConnectivityManager` / `NetworkCapabilities` references [S1][S2][S3].

### 2.1 The model

- `ConnectivityManager.activeNetwork` — the default network for this
  app/process, or `null`. A snapshot; can go stale immediately. Use
  for one-shot reads (e.g. "what am I on right now?" when user taps),
  never as a cached truth.
- `registerNetworkCallback(request, callback)` — continuous truth.
  Callbacks: `onAvailable`, `onLost`, `onCapabilitiesChanged`,
  `onLinkPropertiesChanged`, `onUnavailable` (for `requestNetwork`).
  **This is the primary mechanism.** Register once in a lifecycle-aware
  component; unregister deterministically; callbacks arrive on a
  binder thread — hop to the measurement executor, never block.
- `registerDefaultNetworkCallback` — convenience for default-network
  changes only. Insufficient alone: NetNegahban also needs non-default
  networks (e.g. cellular while on Wi-Fi, to show "mobile data is
  ready / SIM 2 signal") — use a broad `NetworkRequest` with
  `NET_CAPABILITY_INTERNET` + `NET_CAPABILITY_NOT_RESTRICTED` and
  filter in code.
- `requestNetwork(request, callback, timeoutMs)` — asks the system to
  bring up a network matching the request (e.g. cellular while on
  Wi-Fi, or a specific subscription via `NetworkSpecifier` /
  `TelephonyNetworkSpecifier` API 30+). This can wake the radio, cost
  battery and possibly data, and may be refused. Use only on explicit
  user action ("تست سیم‌کارت دوم"), with timeout, and always
  `unregisterNetworkCallback` afterwards. Never hold a requested
  network open in background.
- `bindProcessToNetwork(network)` — routes this process's sockets via
  a network. Powerful and dangerous: forgetting to unbind breaks
  everything else. Prefer per-socket binding: `Network.socketFactory`,
  `Network.openConnection(url)`, `Network.bindSocket(socket)` for the
  Rust core's sockets (pass the bound fd / use `bindSocket` before
  connect). Process binding only inside a short, try/finally-guarded
  measurement if per-socket is impossible, and restore `null` after.
- `getNetworkCapabilities(network)` / `getLinkProperties(network)` —
  snapshots; the callback versions are preferred for live UI.
- `isActiveNetworkMetered` — quick metered check; prefer capability
  `NET_CAPABILITY_NOT_METERED` absence on the specific network.
- `getRestrictBackgroundStatus()` — Data Saver state
  (`RESTRICT_BACKGROUND_STATUS_ENABLED` etc.). If Data Saver is on and
  app not whitelisted, background network is blocked: surface this in
  diagnosis instead of "mysterious failure".

### 2.2 NetworkCapabilities — the fields NetNegahban uses

Transports (`hasTransport`): `TRANSPORT_WIFI`, `TRANSPORT_CELLULAR`,
`TRANSPORT_VPN`, `TRANSPORT_ETHERNET`, `TRANSPORT_BLUETOOTH`,
`TRANSPORT_WIFI_AWARE`, `TRANSPORT_LOWPAN`, `TRANSPORT_USB`,
`TRANSPORT_THREAD` (newer). A network can report multiple transports
(VPN over Wi-Fi reports VPN + underlying is a *different* Network
object; the VPN network itself typically shows only `TRANSPORT_VPN`).

Capabilities (`hasCapability`) that matter:

| Capability | Meaning | NetNegahban use |
|---|---|---|
| `NET_CAPABILITY_INTERNET` | Configured to reach general internet | Candidate for tests |
| `NET_CAPABILITY_VALIDATED` | System probe succeeded (last check) | "اینترنت واقعاً وصله" vs merely associated |
| `NET_CAPABILITY_CAPTIVE_PORTAL` | Portal detected on last probe | Show sign-in guidance; block speed test with explanation |
| `NET_CAPABILITY_NOT_METERED` | Not billed per byte | Absence ⇒ metered ⇒ data-cost warnings mandatory |
| `NET_CAPABILITY_TEMPORARILY_NOT_METERED` (API 30+) | Metered generally, free right now | Treat as unmetered but label temporary; still warn on huge tests |
| `NET_CAPABILITY_NOT_ROAMING` | Absence ⇒ roaming | Roaming warning before any test; plan math exclusion |
| `NET_CAPABILITY_NOT_VPN` | Absence ⇒ VPN | VPN labelling of all results |
| `NET_CAPABILITY_NOT_RESTRICTED` | Available for general use | Filter out restricted/carrier-internal networks |
| `NET_CAPABILITY_TRUSTED` | User implicitly trusts it | Minor; diagnostics only |
| `NET_CAPABILITY_FOREGROUND` (API 28+) | App is foreground on this network / unrestricted | Diagnostics |
| `NET_CAPABILITY_NOT_CONGESTED` (API 28+) | Absence ⇒ system thinks congested | Diagnosis evidence (weak signal — one input, never sole cause) |
| `NET_CAPABILITY_NOT_SUSPENDED` (API 28+) | Absence ⇒ suspended (e.g. data disabled mid-call on some RATs) | Explain stalls |
| `NET_CAPABILITY_PARTIAL_CONNECTIVITY` (API 35+) | Some connectivity, not full | If present, say exactly that |
| `NET_CAPABILITY_MMS/SUPL/DUN/IMS/...` | Carrier service networks | Exclude from user-facing "internet" choices |

Bandwidth estimates: `getLinkDownstreamBandwidthKbps()` /
`getLinkUpstreamBandwidthKbps()` are **system estimates**, often
static per RAT/Wi-Fi generation, sometimes wildly wrong. Rules:
never display as measured speed; may be used internally to size a
test (e.g. choose initial chunk size) and in advanced diagnostics
labelled «تخمین سیستم، نه اندازه‌گیری». `getSignalStrength()` on
capabilities (API 29+) returns dBm-ish value for the transport or
`SIGNAL_STRENGTH_UNSPECIFIED`; usable as a cross-check, not primary.

`getTransportInfo()` (API 29+, populated meaningfully 31+): for Wi-Fi
returns `WifiInfo`; for cellular returns `TelephonyNetworkSpecifier`
-related info on some versions. This is the modern path to current
Wi-Fi RSSI/link speed (see §6.3).

`getNetworkSpecifier()` / owner UID (API 29+/30+): helps attribute a
network to a subscription or app (VPN owner). Owner UID of VPN is
sensitive-ish: show "VPN فعال است", not which app, unless user opens
advanced diagnostics — and even then prefer not naming third-party
apps. Privacy rule: we diagnose the user's connection, we don't
inventory their apps.

### 2.3 LinkProperties — the fields NetNegahban uses

- `dnsServers: List<InetAddress>` — resolvers for *this* network.
  Display in advanced view; feed DNS benchmark "current resolver"
  entry. Note: with Private DNS strict mode these may not be the
  effective resolvers (see §9).
- `isPrivateDnsActive`, `privateDnsServerName` (API 28+) — §9.
- `interfaceName` (e.g. `wlan0`, `rmnet_data0`, `tun0`) — diagnostics;
  `tun*` corroborates VPN. Never parse interface names for logic
  decisions that capabilities already answer; OEM names vary.
- `linkAddresses` — IPv4/IPv6 addresses + prefix. Use to determine
  IPv6 availability (global vs link-local `fe80::`), NAT64/DNS64
  hints (`64:ff9b::/96`), and dual-stack state. **Never display full
  addresses in shareable reports by default** — they are identifiers;
  mask in export (doc 03 §12, doc 05).
- `routes` — default route presence per family; gateway. Diagnosis:
  "Wi-Fi وصله ولی مسیر اینترنت نداره" when no default route.
- `domains` (search domains), `mtu` (API 29+ `getMtu()`), `httpProxy`
  — advanced diagnostics. A set HTTP proxy changes measurement
  meaning: label results "از طریق پروکسی".
- `dhcpServerAddress` (API 30+), `nat64Prefix` (API 30+) — diagnostics.

### 2.4 The state machine the UI must render

Every network snapshot maps to exactly one user-facing state
(Persian-first; en/ru equivalents in string resources):

| # | Condition (in priority order) | fa headline | Meaning / next action |
|---|---|---|---|
| 1 | Airplane mode on (`Settings.Global.AIRPLANE_MODE_ON`) | «حالت پرواز روشنه» | No tests; guide to turn off |
| 2 | No network at all | «به هیچ شبکه‌ای وصل نیستی» | Wi-Fi/mobile guidance |
| 3 | Network, no `INTERNET` capability | «وصل هستی ولی این شبکه اینترنت نداره» | e.g. local-only hotspot/printer |
| 4 | `CAPTIVE_PORTAL` | «این وای‌فای صفحه ورود داره» | Open portal sign-in; tests blocked with reason |
| 5 | `INTERNET` but not `VALIDATED` | «وصل شدی، ولی اینترنت هنوز تأیید نشده» | Wait/retry; possible filtering, DNS failure, no credit, portal not yet detected |
| 6 | `VALIDATED` + VPN | «اینترنت وصله (از مسیر VPN)» | Results labelled VPN-path |
| 7 | `VALIDATED` + roaming | «اینترنت وصله — رومینگی!» | Cost warning before tests |
| 8 | `VALIDATED` + metered | «اینترنت وصله (حجم‌دار)» | Normal mobile state; data-cost hints |
| 9 | `VALIDATED` + not metered | «اینترنت وصله» | Normal Wi-Fi state |
| 10 | `NOT_SUSPENDED` absent | «اتصال موقتاً معلقه» | e.g. call/data conflict; retry guidance |

Priority order matters: captive beats validated-absent; VPN and
roaming are modifiers shown as chips alongside the headline, not
hidden. The home screen shows headline + at most two chips
(spacious UI rule); full table lives in diagnostics.

### 2.5 Permission for connectivity

`ACCESS_NETWORK_STATE` (normal, install-time) is required for
callbacks/capabilities. `CHANGE_NETWORK_STATE` is **not** needed
(we don't request networks for connectivity changes beyond
`requestNetwork`, which needs no extra permission for internet
capability; specific-subscription requests may need
`READ_PHONE_STATE` — see §5). `INTERNET` permission is required for
sockets (speed/ping/DNS probes). Both are normal permissions; explain
in About/privacy screen anyway in plain Persian:
«اجازه اینترنت فقط برای تست‌هایی هست که خودت شروع می‌کنی».

---

## 3. Usage statistics: NetworkStatsManager

Source: `NetworkStatsManager` reference [S4].

### 3.1 API surface

- `querySummaryForDevice(networkType, subscriberId, start, end)` →
  single `Bucket` (rx/tx bytes) for whole device. **Requires usage
  access** (`PACKAGE_USAGE_STATS` via Settings). `networkType` is the
  legacy `ConnectivityManager.TYPE_WIFI` / `TYPE_MOBILE` (deprecated
  constants, still the required vocabulary here). `subscriberId`:
  historically IMSI — **do not read IMSI** (permission + privacy);
  pass `null` for all subscribers, or use the API 28+
  `querySummaryForDevice` overloads / `NetworkTemplate` variants where
  available. Per-SIM split via subscriberId is therefore *not*
  available to us honestly — see §3.4.
- `querySummary(networkType, subscriberId, start, end)` → per-UID
  buckets iterator. Other apps' data requires usage access; own UID
  works without (API 24+).
- `queryDetailsForUid(...)`, `queryDetails(...)` → time-bucketed
  history (bucket granularity is system-chosen, typically ~2h bins
  for recent, coarser for old; exact binning is not contractual).
- `registerUsageCallback(networkType, subscriberId, thresholdBytes,
  callback, handler)` — callback when usage crosses a threshold since
  registration. Minimum threshold `MIN_THRESHOLD_BYTES` = 2 MiB.
  Useful for plan alerts without polling — but callback delivery is
  best-effort and process must be alive or callback re-registered;
  combine with WorkManager periodic checks (§10). Requires usage
  access for device-wide; own-UID variant exists.
- `getDataUsage` / carrier-config based APIs are privileged; ignore.
- `TrafficStats` (`getTotalRxBytes`, `getUidRxBytes`, since boot) —
  no permission, but resets on reboot, includes everything since
  boot, and per-UID for other apps is restricted on newer versions.
  Use only as a live-session delta source (e.g. "this speed test
  used X MB" cross-check) and as fallback "since boot" figure
  clearly labelled. Never as plan accounting.

All `query*` calls can take seconds: worker thread only, cancellable
wrapper, cache results with timestamp, never on UI thread, never in
widget receiver directly (precompute into local DB; widget reads DB).

### 3.2 The usage-access gate (most important UX flow in the app)

- Declare `<uses-permission android:name="android.permission.PACKAGE_USAGE_STATS" tools:ignore="ProtectedPermissions"/>`.
  This does **not** grant anything; it makes the app appear in
  Settings → Apps → Special access → Usage access (path varies by
  OEM/Android version; fa labels vary too — show a screenshot-free,
  step-by-step guide with both fa and en Settings terms).
- Check grant via `AppOpsManager.checkOpNoThrow(OPSTR_GET_USAGE_STATS,
  uid, package)` == `MODE_ALLOWED`. Re-check on every resume of the
  relevant screen (user may revoke anytime).
- Deep-link: `Settings.ACTION_USAGE_ACCESS_SETTINGS`. On some OEMs
  this lands on a list; user must find NetNegahban and toggle. Provide
  «باز کردن تنظیمات دسترسی» button + numbered fa steps + "برگشتی؟
  دوباره بررسی می‌کنم" auto-recheck on resume. Never loop-nag: ask
  once in context (when user opens plan/usage), remember dismissal,
  offer again only from the feature screen itself.
- Explain *why* before sending to Settings, in plain Persian:
  «برای اینکه بفهمم چقدر از بسته‌ات مصرف شده، اندروید باید اجازه
  "دسترسی به میزان استفاده" رو بدی. این اطلاعات فقط روی گوشی خودت
  می‌مونه و هیچ‌جا ارسال نمی‌شه.» Also state what happens without it:
  «بدون این اجازه، فقط مصرف خودِ این برنامه رو می‌بینم و حساب بسته
  دقیق نمی‌شه.»
- Play-policy note (if ever distributed via Play): usage access is a
  sensitive permission requiring declaration; sideload/Cafe Bazaar
  distribution still needs the same honest explanation. Do not use
  usage access for anything beyond data-usage accounting.

### 3.3 Accuracy limits — say them in the UI

- Android counts bytes at the network interface accounting layer;
  operators count at their gateway with their own rounding, session
  aggregation, zero-rated services, and sometimes different
  definitions (e.g. domestic vs international traffic multipliers,
  free night traffic). **Therefore app figure ≠ operator figure,
  always.** UI copy: «این عدد از گوشی توئه؛ عدد اپراتور ممکنه کمی
  فرق کنه. برای عدد قطعی، اپ اپراتور رو ببین.» Show a user-entered
  "operator remaining" calibration field (doc 04 §7) instead of
  pretending exactness.
- Buckets are time-binned; a query for "today 00:00–now" interpolates
  partial bins — small errors at boundaries, bigger for short
  windows. Plan math must tolerate ±few-MB boundary noise; alerts
  use hysteresis (doc 04 §8).
- Removed apps/users, tethering, and system usage are included for
  privileged callers; for usage-access callers results are close to
  device totals but OEM variance exists. Tethering (hotspot) usage:
  may appear under a tethering UID or the device total depending on
  version/OEM — label hotspot consumption separately when detectable,
  otherwise note «مصرف هات‌اسپات هم داخل این عدده».
- VPN usage double-counting: traffic through VPN is counted on both
  the underlying network and (as app traffic) — device totals by
  network type can overstate if naively summed across types. Rule:
  plan accounting uses **mobile-type totals only** for mobile plans
  and **Wi-Fi-type totals only** for Wi-Fi plans; never sum types.
  When VPN was active during a period, totals may include VPN
  overhead (encapsulation) — another reason operator ≠ device.
- Roaming buckets: `Bucket.getRoaming()` separates roaming usage in
  detail queries; summary-for-device aggregates it. For plan math,
  exclude roaming via detail queries when roaming detected, or warn.
- Metered flag per bucket (`getMetered()`) similarly available in
  details; useful to exclude "free" temporarily-unmetered periods
  only if user confirms operator treats them free — default: count
  everything, let user adjust. Honesty > cleverness.
- Clock changes: buckets keyed by wall time; user changing clock /
  timezone travel can shift attribution. Store query windows in UTC
  epoch + local offset snapshot; plan day boundaries computed in
  Asia/Tehran unless user overrides (doc 04 §5).
- Data before app install / before usage-access grant: history exists
  in the system for some retention window (typically weeks), but
  completeness varies. On first grant, backfill what's available and
  label «از وقتی اجازه دادی دقیق‌تره؛ قبلش ممکنه ناقص باشه» if the
  returned history starts after plan start.

### 3.4 Per-SIM attribution — the honest limitation

There is **no public, permission-light API** that cleanly splits
device mobile usage by SIM for a normal app:
`querySummaryForDevice(TYPE_MOBILE, subscriberId, …)` wants the IMSI
as subscriberId; reading IMSI needs `READ_PHONE_STATE` and is
additionally restricted (API 29+ non-resettable identifiers policy —
IMSI access effectively privileged). `NetworkTemplate` with
subscriberId has the same issue. Newer APIs
(`NetworkStatsManager.querySummaryForDevice` with template,
carrier-privileged paths) don't change this for third-party apps.

Therefore NetNegahban's per-SIM plan accounting strategy is:
1. Track **which subscription was the default data subscription**
   over time (via `SubscriptionManager` callbacks / periodic
   snapshots stored locally with timestamps).
2. Attribute mobile usage in a time window to the subscription that
   was default-data during that window; split windows at switch
   moments using detail buckets.
3. If user switches data SIM mid-day, attribution is approximate at
   bucket granularity — label per-SIM figures «تقریبی» with the
   reason, and always show the combined mobile total as the exact
   device figure.
4. Offer manual correction: user can move X MB between SIMs or enter
   operator-reported remaining per SIM (calibration wins over
   attribution).
5. Never read/store IMSI, ICCID, phone number for this. Subscription
   identity inside the app is an opaque local ID mapped from
   `subscriptionId` + slot + carrier name snapshot (see §5.3);
   `subscriptionId` itself is not exported.

This limitation must be in the UI where per-SIM numbers appear, in
one short fa sentence, not buried in help.

### 3.5 Per-app usage

With usage access, `querySummary` gives per-UID rx/tx. Mapping UID →
app label/icon via `PackageManager.getNameForUid` /
`getPackagesForUid`. Rules:
- Show top consumers for the plan period / today, with fa copy
  «این‌ها بیشترین مصرف رو داشتن» — factual, no shaming, no
  "kill this app" fake booster buttons.
- System/removed UIDs grouped as «سیستم و بقیه».
- Shared UIDs and multi-process apps: aggregate by package where
  possible; note approximation.
- Icons: load lazily, cache small bitmaps, weak-phone budget —
  list must scroll at 60fps with 100 rows (doc 06 gates).
- Privacy: per-app usage is sensitive behavioural data. It stays
  on-device, excluded from exports by default (opt-in checkbox with
  warning), never in logs, wiped by one-tap wipe.

---

## 4. Telephony: signal, cell, RAT

Sources: `TelephonyManager` reference [S5]; signal classes
`CellSignalStrength*`, `CellInfo*`, `SignalStrength`.

### 4.1 Entry points

- `TelephonyManager` system service; per-subscription instance via
  `createForSubscriptionId(subId)`. Default instance follows default
  subscription — **always pin explicitly** in dual-SIM code; "default"
  changing under you is a classic bug.
- `getSignalStrength()` (API 28+) → `SignalStrength` with
  `getCellSignalStrengths()` list (LTE/NR/GSM/WCDMA/CDMA/TDSCDMA
  objects), `getLevel()` 0–4. No location permission needed for
  `getSignalStrength()` itself on most versions (it is the
  privacy-safe summary), but OEM variance exists; handle
  `SecurityException` gracefully. This is the **primary live signal
  source** because it avoids the location permission for the basic
  "how's my signal" home indicator.
- `TelephonyCallback` (API 31+) / `PhoneStateListener` (deprecated
  31+, still works) with `LISTEN_SIGNAL_STRENGTHS`,
  `LISTEN_CELL_INFO`, `LISTEN_SERVICE_STATE`,
  `LISTEN_DATA_CONNECTION_STATE`. Register per subscription; unregister
  on stop; callbacks can be chatty — throttle UI updates to ≤2/s,
  aggregate in Rust.
- `getAllCellInfo()` — serving + neighbour cells with identity
  (PCI, TAC, EARFCN/NRARFCN, band) and per-cell signal. **Requires
  `ACCESS_FINE_LOCATION`** (and location services on, on many
  versions); returns `null`/empty without it or on some OEMs even
  with it. Advanced diagnostics only; never gate core features on it.
  `requestCellInfoUpdate(executor, callback)` (API 29+) forces fresh
  scan — radio-expensive; user-tap only.
- `getServiceState()` → registration state, roaming flag, operator
  name (alpha long/short), duplex/bandwidths (API 30+ cell bandwidths).
  Permission: `READ_PHONE_STATE` on some versions for full detail;
  basic state often available without. Handle both.
- `getDataNetworkType()` / `getVoiceNetworkType()` — RAT
  (LTE, NR, HSPA, EDGE…). `getDataNetworkType` requires
  `READ_PHONE_STATE` (API 30+ enforcement; earlier looser). Fallback
  without permission: infer "mobile" only, RAT unknown — say so.
  `getNetworkType()` deprecated; don't use.
- `getNetworkOperatorName()`, `getSimOperatorName()`,
  `getNetworkOperator()` (MCC+MNC string — e.g. 43211 / 43235 /
  43220 for Iran; see doc 04 §2). MCC/MNC is operator identity, not
  personal; safe to store/display. It identifies the *serving*
  network, which under national roaming / MVNO (Shatel Mobile rides
  on a host MNO) may differ from the SIM's brand — doc 04 §3.
- `isDataEnabled()`, `getDataState()`, `getSimState()` per sub.
- `getCallState()` — needs `READ_PHONE_STATE`; only to explain
  "data suspended during call" on 2G/3G fallback. Optional; skip
  permission if not needed for a shipped feature.

### 4.2 Signal metrics — definitions and sane ranges

| RAT | Metrics (API) | Unit | Typical range | Notes |
|---|---|---|---|---|
| LTE | `CellSignalStrengthLte.getRsrp()` | dBm | −140…−44 | Reference signal received power; primary strength |
| LTE | `getRsrq()` | dB | −20…−3 | Quality; worsens with load/interference |
| LTE | `getRssnr()` | dB×10 on some OEMs! | −20…30 dB | SINR; **unit trap**: AOSP returns tenths of dB; some OEMs return dB. Detect implausible >40 ⇒ divide by 10; document per-device quirk in diagnostics. Never silently present wrong scale. |
| LTE | `getRssi()` (API 29+) | dBm | −113…−51 | Total received power |
| LTE | `getCqi()`, `getTimingAdvance()` | index / steps | 0…15 / 0…1282 | Advanced only; TA ≈ distance hint — do not convert to metres for users (multipath makes it a lie); advanced view may show raw with caveat |
| NR (5G) | `CellSignalStrengthNr.getSsRsrp()/getSsRsrq()/getSsSinr()`, CSI variants | dBm/dB | −140…−44 etc. | NSA vs SA: in NSA, LTE anchor + NR leg; show both, label «5G (با لنگر 4G)» when NSA detected via service state / cell info combo |
| WCDMA | `CellSignalStrengthWcdma.getDbm()`, `getEcNo()` (API 30+) | dBm/dB | −120…−24 | 3G fallback explanation |
| GSM | `CellSignalStrengthGsm.getDbm()`, `getTimingAdvance()` | dBm | −113…−51 | EDGE: explain speed ceiling honestly |
| All | `getLevel()` 0–4, `getAsuLevel()` | — | — | Level thresholds are OEM/RAT-specific; use for icon only, never as diagnosis evidence alone |
| All | `CellInfo.UNAVAILABLE` = `Integer.MAX_VALUE` sentinel | — | — | **Must filter**: any value ≥ 1_000_000 or == `Integer.MAX_VALUE` is "not reported", displayed as «گزارش نشده», excluded from stats |

Quality bands for Persian UI (LTE RSRP example; full tables per RAT
in doc 03 §10): ≥−80 «عالی», −80…−90 «خوب», −90…−100 «متوسط»,
−100…−110 «ضعیف», <−110 «خیلی ضعیف». Bands are guidance, not physics:
a −95 dBm cell with clean SINR can beat −80 dBm congested cell.
Diagnosis rules must combine RSRP+RSRQ+SINR+RAT+measured throughput
(doc 03 §11), never RSRP alone.

Band/frequency: `CellIdentityLte.getEarfcn()` → band via lookup
table (Iran-relevant: B3 1800, B7 2600, B8 900, B20 800, B28 700?,
B40 2300 TDD, B42/43 3500 for 5G n78; verify per operator in doc 04).
`getBands()` (API 30+) on identity objects simplifies. Show band in
advanced view as «باند ۳ (۱۸۰۰ مگاهرتز)» — helps users understand
indoor vs capacity behaviour; do not promise band-locking features
(not possible for normal apps; never suggest hidden-code hacks).

### 4.3 What telephony cannot tell you

- Tower location/direction: not available; PCI/TAC/CID are
  identifiers, not coordinates. **Never** map cells, never send cell
  IDs anywhere, store only if user enables diagnostics history, and
  treat as location-sensitive in export/wipe. A "find better signal"
  feature can only be live A/B guidance («همین‌جا که هستی عدد رو
  ببین، چند قدم جابه‌جا شو، دوباره ببین») — honest and useful.
- Why the operator throttled you: not exposed. Diagnosis can say
  «سرعت کمه ولی سیگنال خوبه؛ ممکنه شلوغی شبکه یا محدودیت بسته
  باشه» as *possibilities ranked by evidence*, never certainty.
- True radio bandwidth/carrier aggregation state: partially via
  `ServiceState.getCellBandwidths()` (API 30+) and physical channel
  config callbacks (privileged for full detail). Show what's given,
  label the rest unknown.
- Other SIM's data performance while it's standby: radio may not
  even be camped for data. See §5.

---

## 5. Dual SIM / subscriptions

Source: `SubscriptionManager`, `TelephonyManager.createForSubscriptionId` [S5].

### 5.1 APIs

- `SubscriptionManager.activeSubscriptionInfoList` — needs
  `READ_PHONE_STATE` (API 30+; earlier `READ_PHONE_STATE` or carrier
  privileges; some fields redacted without). Each `SubscriptionInfo`:
  `subscriptionId`, `simSlotIndex`, `carrierName`, `displayName`,
  `mccString/mncString` (API 29+), `isEmbedded` (eSIM),
  `isOpportunistic`, `dataRoaming`, `subscriptionType`.
  **Do not read** `number`, `iccId` (restricted + personal).
- `getDefaultDataSubscriptionId()`, `getDefaultVoiceSubscriptionId()`,
  `getDefaultSmsSubscriptionId()` — static helpers; `INVALID_SUBSCRIPTION_ID`
  possible. `getActiveDataSubscriptionId()` (API 30+) — the sub
  actually carrying data now (may differ during opportunistic
  switching).
- `addOnSubscriptionsChangedListener` — SIM insert/remove/switch
  events; re-snapshot and re-attribute plan windows (§3.4).
- `TelephonyManager.createForSubscriptionId(subId)` for per-SIM
  signal/service state.
- `TelephonyNetworkSpecifier.Builder().setSubscriptionId(subId)`
  (API 30+) + `NetworkRequest` + `requestNetwork` to bring up a
  specific SIM's data for a user-initiated test. Needs
  `READ_PHONE_STATE` in practice; system may still refuse (standby
  radio, DSDS limits, user data-off for that SIM). Handle
  `onUnavailable` with fa explanation:
  «نتونستم دیتای سیم‌کارت دوم رو برای تست بیارم بالا؛ شاید دیتاش
  خاموشه یا گوشی هم‌زمان دو دیتا رو نگه نمی‌داره. دیتای پیش‌فرض رو
  عوض کن و دوباره تست کن.»
- `SubscriptionManager.getPhoneId(subId)` / slot mapping for UI
  labels «سیم‌کارت ۱ / ۲» — slot index is user-meaningful; raw
  subscriptionId is not. Never display subscriptionId.

### 5.2 Permission posture

`READ_PHONE_STATE` is a dangerous permission with scary fa/en system
wording ("make and manage phone calls" group). Asking it on first
launch would destroy trust. Strategy:
- **Core app works without it**: connectivity state, Wi-Fi, speed/
  ping/DNS on default network, own-usage, manual plan entry.
- Ask in context only when user opens dual-SIM / signal-detail /
  operator-auto-detect features, with pre-explanation:
  «برای تشخیص سیم‌کارت‌ها و اپراتور هرکدوم، اجازه "وضعیت تلفن"
  لازمه. شماره‌ات رو نمی‌خونم و تماس نمی‌گیرم؛ فقط اسم اپراتور و
  وضعیت سیگنال رو می‌بینم.» (Verify the claim in code: no number/
  IMEI/IMSI reads anywhere — CI grep gate, §12.4.)
- If denied: features degrade to manual SIM labels («سیم‌کارت ۱ —
  خودت اسم بذار») and single-plan mode. Never re-ask in a loop;
  settings deep-link offered from the feature screen only.

### 5.3 Local SIM identity model

```
LocalSim {
  localId: UUID (app-generated)
  slotIndex: Int?            // 0/1, may change if user swaps slots
  carrierNameSnapshot: String?
  mccMnc: String?            // e.g. "43235"
  userLabel: String          // «ایرانسل من», editable
  firstSeenAt, lastSeenAt
  subscriptionIdHash: String // salted hash for re-matching, not raw id in export
}
```
Matching on reappearance: slot + carrier + MCC/MNC; if ambiguous
(two SIMs same operator, swapped slots), ask user once:
«سیم‌کارت‌ها جابه‌جا شدن؟» with clear choices. Plans bind to
`localId`, never to slot alone. SIM removed ⇒ plan paused, history
kept, banner «این سیم‌کارت الان تو گوشی نیست».

---

## 6. Wi-Fi: WifiManager, scans, current connection

Sources: Wi-Fi RTT / Android 13 behaviour changes [S6][S7]; STA/STA
concurrency note on `getConnectionInfo` deprecation [S8].

### 6.1 Permissions — the messy truth

| Action | API <29 | 29–32 | 33+ (targeting 33+) |
|---|---|---|---|
| Read current Wi-Fi info (RSSI/link speed via transportInfo) | `ACCESS_WIFI_STATE` | same; SSID/BSSID may be redacted w/o location | same; redaction rules apply |
| SSID/BSSID of connected AP | location (coarse/fine by version) + location services on | `ACCESS_FINE_LOCATION` + services on; callback `FLAG_INCLUDE_LOCATION_INFO` (31+) | same — `NEARBY_WIFI_DEVICES` does **not** unlock SSID/BSSID for scans/connection in general |
| `startScan()` + `getScanResults()` | `ACCESS_WIFI_STATE` + `CHANGE_WIFI_STATE` + location (coarse ok pre-29 in practice) + services on | `ACCESS_FINE_LOCATION` + services on | `ACCESS_FINE_LOCATION` + services on, **even targeting 33+**; also declare `NEARBY_WIFI_DEVICES` with `neverForLocation` only if truly never deriving location — but scanning still needs fine location, so the flag alone doesn't remove the location ask |
| Connect/suggest networks | legacy APIs | `WifiNetworkSpecifier/Suggestion` | + `NEARBY_WIFI_DEVICES` for connection-management use cases |

NetNegahban decision: **we are a guardian/diagnostic, not a Wi-Fi
manager.** We do not connect users to networks, do not suggest
networks, do not toggle Wi-Fi (impossible for target 29+ anyway —
`setWifiEnabled` returns false; use `Settings.Panel.ACTION_WIFI`
deep-link if guidance needs it). Therefore:
- Declare `ACCESS_WIFI_STATE` (normal) always.
- Declare `ACCESS_FINE_LOCATION` as **optional, in-context** only for
  (a) nearby-AP scan analysis (channel congestion) and (b) cell info
  (§4.1) and (c) SSID display. Pre-explanation fa:
  «اندروید لیست وای‌فای‌های اطراف رو جزو اطلاعات مکانی حساب می‌کنه؛
  برای همین اجازه مکان می‌خواد. من مکان تو رو نمی‌خونم، ذخیره
  نمی‌کنم و هیچ‌جا نمی‌فرستم؛ فقط اسم و قدرت شبکه‌های اطراف رو
  برای تحلیل کانال می‌بینم.» This must be literally true: no
  `LocationManager`/`FusedLocation` usage in the app at all — CI
  grep gate. If we never touch location APIs, the promise is
  auditable in open source.
- Declare `NEARBY_WIFI_DEVICES` (33+) with
  `android:usesPermissionFlags="neverForLocation"` **only** if a
  shipped feature needs it; otherwise omit — fewer permissions,
  more trust. Re-evaluate if Wi-Fi Aware/RTT ever ships (it should
  not in v1; RTT ranging is location by another name).
- `CHANGE_WIFI_STATE`: needed for `startScan()` on older APIs;
  declare it (normal permission) — harmless, enables scan trigger.
  Verify on each target bump whether still required; remove if not.

Location services toggle: even with permission granted, scans return
empty / `SCAN_RESULTS_AVAILABLE_ACTION` with failure when device
location is off (most versions/OEMs). Detect via
`LocationManager.isLocationEnabled` (API 28+) — reading the toggle is
not reading location — and guide: «مکان‌یابی گوشی خاموشه؛ اندروید
بدون اون لیست وای‌فای‌ها رو نمی‌ده. لازم نیست روشنش نگه داری؛
فقط برای این تحلیل روشنش کن.» Never shame; offer the no-scan
fallback (current-connection analysis only).

### 6.2 Scan throttling and freshness

- Foreground app: ~4 scans per 2 minutes. Background (all apps
  combined): ~1 scan per 30 minutes. `startScan()` returns `false`
  when throttled (no exception); results broadcast
  `SCAN_RESULTS_AVAILABLE_ACTION` with `EXTRA_RESULTS_UPDATED`.
  Deprecated since API 28 but still the only scan trigger; treat as
  best-effort.
- `getScanResults()` may return cached results from other apps'
  scans / system scans. Each `ScanResult.timestamp` (µs since boot)
  gives age — **always compute and display age**:
  «لیست شبکه‌ها مال ۴۰ ثانیه پیشه». Stale >2 min ⇒ label «قدیمی»
  and offer rescan (respecting throttle countdown UI: «اسکن بعدی
  حدود ۱ دقیقه دیگه ممکنه» — estimate, labelled as estimate).
- Developer option "Wi-Fi scan throttling" can disable limits on
  test devices; never instruct users to enable developer options.
- ScanResult fields: `SSID` (may be empty/hidden or redacted),
  `BSSID` (AP MAC — location-sensitive; display masked, never export
  raw, hash for "same AP" comparisons), `level` (RSSI dBm),
  `frequency` MHz → band/channel, `capabilities` string (security:
  WPA2/WPA3/WEP/open — parse carefully, OEM variance),
  `channelWidth`/`centerFreq0/1` (API 23+), `is80211mcResponder`,
  Wi-Fi 6/7 indicators via `wifiStandard` (API 30+ on WifiInfo;
  scan-side `getWifiStandard()` API 33+ where available).
- Channel congestion analysis (doc 03 §10): count APs per channel
  weighted by RSSI, overlap model for 2.4 GHz (channels 1/6/11
  non-overlapping at 20 MHz; 40 MHz width in 2.4 GHz = bad neighbour),
  5 GHz wider choice. Recommendation is guidance only:
  «کانال ۶ شلوغ‌تره؛ اگه به تنظیمات مودم دسترسی داری، کانال ۱ یا
  ۱۱ رو امتحان کن.» Never auto-change router settings (no credentials
  ever asked).

### 6.3 Current connection info

Modern path (API 31+): register `NetworkCallback` with
`NetworkRequest` + `FLAG_INCLUDE_LOCATION_INFO` (needs fine location
for SSID/BSSID; RSSI/link-speed available without on most builds)
and read `WifiInfo` from `onCapabilitiesChanged` →
`capabilities.transportInfo`. Fallback (API 26–30):
`WifiManager.connectionInfo`. Unify behind one `WifiSnapshot`
producer with provenance field (`source: TRANSPORT_INFO | LEGACY`).

`WifiInfo` fields: `rssi` dBm, `linkSpeed` Mbps (negotiated PHY
rate — **not throughput**; label «سرعت لینک وای‌فای (سقف نظری
اتصال به مودم)، نه سرعت اینترنت»), `txLinkSpeedMbps`/
`rxLinkSpeedMbps` (API 29+), `frequency` MHz → band/channel,
`ssid` (quoted string; `<unknown ssid>` when redacted — handle),
`bssid` (may be `02:00:00:00:00:00` redaction placeholder — detect
and treat as unknown), `networkId`, `wifiStandard` (API 30+:
legacy/a/b/g/n/ac/ax/be), `currentSecurityType` (API 31+),
`maxSupportedTx/RxLinkSpeedMbps` (API 29+).
Invalid sentinels: RSSI −127, linkSpeed −1/0 ⇒ unknown, not zero.

RSSI bands fa: ≥−50 «عالی (نزدیک مودمی)», −50…−60 «خوب»,
−60…−70 «متوسط», −70…−80 «ضعیف», <−80 «خیلی ضعیف — احتمال قطعی».
Combine with link speed + measured throughput in diagnosis: e.g.
RSSI −78 + link 24 Mbps + speed test 18 Mbps ⇒ Wi-Fi is the
bottleneck, not the operator — a flagship honest-diagnosis case.

STA/STA concurrency (API 31+, some devices): two Wi-Fi networks at
once (e.g. internet + local device). Our broad callback sees both
Network objects; UI focuses on the validated/internet one, lists the
other in diagnostics. Legacy `getConnectionInfo` would have hidden
this — another reason for the callback path [S8].

### 6.4 Wi-Fi vs mobile simultaneously

Common Iran scenario: home Wi-Fi weak, mobile data on, phone clings
to Wi-Fi. Android may use "Wi-Fi + mobile data" smart switching
(OEM feature) or validate-and-fallback. NetNegahban shows both
networks' states side by side («وای‌فای: وصله ولی اینترنتش تأیید
نشده / دیتای موبایل: آماده‌ست») and guides, but never toggles
radios for the user. Speed test binds to the chosen network
explicitly (§2.1) and labels it; default = default network.

---

## 7. VPN, proxy, captive portal, IPv6, metered, roaming

### 7.1 VPN detection (and its limits)

Signals, in reliability order:
1. Default network has `TRANSPORT_VPN` / lacks `NOT_VPN` ⇒ VPN is
   carrying this app's traffic. Definitive for measurement labelling.
2. A non-default VPN network exists but default is Wi-Fi/cellular ⇒
   VPN active but split-tunnel/bypass for us; label diagnostics only.
3. Interface name `tun*`/`ppp*` in LinkProperties ⇒ corroboration.
4. DNS servers in private ranges / Private DNS name unexpected ⇒ hint only.

Limits: per-app VPN (work profile, split tunnel excluding us) means
"VPN on device" ≠ "our test went through VPN". Always phrase from
evidence: «تست تو از مسیر VPN رفت» only when (1); «یه VPN روی گوشی
فعاله ولی تست تو مستقیم رفت» when (2). Never identify VPN app,
never judge VPN use, never provide circumvention guidance
(vision non-goal). Measurement through VPN is still useful (that's
the user's real experience) — labelled, with note that operator
speed may differ.

Work profile: app in personal profile cannot see work-profile VPN/
usage and vice versa. If `UserManager` indicates managed profile
context, note scope in diagnostics. Usage stats are per-user;
device totals from personal profile exclude work profile on many
builds — another operator≠device reason, mention only if relevant.

### 7.2 Captive portal

Detection: `NET_CAPABILITY_CAPTIVE_PORTAL` on the network (system
probe). Also `ConnectivityManager.ACTION_CAPTIVE_PORTAL_SIGN_IN`
broadcast / `CaptivePortal` object for sign-in flow. Behaviour:
- Block speed/ping/DNS tests on that network with fa explanation +
  button «باز کردن صفحه ورود وای‌فای» (system sign-in intent /
  guidance to tap the system notification).
- Do not run our own HTTP probe to "double-check" the portal by
  default (extra traffic, filtering false-positives in Iran where
  some endpoints are unreachable for unrelated reasons). If validated
  is absent but captive flag also absent, state is "تأیید نشده"
  (§2.4 #5) with possible causes listed — including filtering/
  no-credit/DNS — without claiming which.
- After sign-in, callback delivers `VALIDATED`; UI updates live,
  offers «حالا تست کن».

### 7.3 IPv6

- Determine per network: global IPv6 address present? default route
  v6? DNS returns AAAA? Happy Eyeballs behaviour of our probes.
- Iran mobile networks: IPv6 deployment varies by operator/APN;
  many users are behind CGNAT IPv4 (100.64.0.0/10) — detect CGNAT
  address range and explain plainly if relevant to gaming/port
  issues: «آی‌پی تو اشتراکیه (CGNAT)؛ برای بعضی بازی‌ها و اتصال
  مستقیم ممکنه محدودیت بسازه.» Never display public IP by default;
  we don't need to fetch it (no backend; fetching from a third-party
  "what is my IP" service would leak + depend on external service —
  forbidden by offline/private rule unless user explicitly taps an
  advanced check with destination disclosed; v1: don't ship it).
- Probes must be dual-stack correct: resolve both families, race
  with Happy Eyeballs (RFC 8305) style fallback, report family used
  per result («این تست با IPv6 رفت»). DNS benchmark tests A and
  AAAA separately (doc 03 §8). IPv6-only + DNS64/NAT64: detect
  `nat64Prefix`, ensure probes use hostnames not literal IPv4.
- Literal-IP probes (ping 1.1.1.1) fail on IPv6-only networks;
  hostname-based probes are the default; literal targets only as
  labelled advanced diagnostics with family noted.

### 7.4 Metered / roaming / Data Saver

- Metered (no `NOT_METERED`): every test shows estimated data cost
  before starting (doc 03 §3.5); low-data mode default ON for
  metered; background checks never run speed tests.
- Roaming (no `NOT_ROAMING`): stronger warning, tests require
  explicit confirm each time, plan accounting excludes/warns,
  background usage checks continue (they're local queries, no
  traffic) but notifications mention roaming.
- Temporarily-not-metered: treat as metered for warnings unless user
  marked the plan "free in this window" (night quota interaction,
  doc 04 §6) — system flag and operator billing are different truths.
- Data Saver (`getRestrictBackgroundStatus`): if enabled and app not
  whitelisted, background probes fail; our design runs no background
  probes anyway; foreground tests unaffected. Surface in diagnosis
  when user reports "alerts late": WorkManager may be deferred.

---

## 8. Sockets from Rust: binding, families, TLS

Architecture (doc 01/11): Rust core does measurement; Kotlin owns
Android APIs. The seam for networking:

- Kotlin resolves *which Network* to test, obtains it, and either
  (a) creates sockets via `network.socketFactory` and passes fds to
  Rust, or (b) passes `network` handle via JNI callback so Rust
  sockets get `network.bindSocket(fd)` before connect. Option (b)
  with a narrow JNI shim is cleaner for many-connection tests;
  option (a) is simpler to audit. Decide in stage doc; either way
  **every probe socket is bound to the labelled network** — an
  unbound socket silently following a network switch mid-test is a
  measurement-integrity bug (anti-fake rule).
- DNS resolution for probe hostnames must also use that network:
  `network.getAllByName(host)` (API 23+) from Kotlin, pass resolved
  addresses to Rust; or Rust resolver with bound UDP sockets.
  System resolver cache effects: document that hostname resolution
  time is excluded from throughput timing but included in
  "time to first byte" diagnostics separately.
- TLS: use rustls (pure Rust, no OpenSSL) for HTTPS probes; SNI +
  cert validation always on; never `danger_accept_invalid_certs`
  outside test fixtures. TLS handshake time measured separately
  from throughput. HTTP/1.1 range requests for throughput (simplest,
  predictable); HTTP/2/QUIC throughput is a different measurement —
  if ever added, label protocol per result. Weak-phone CPU: TLS
  record processing at high Mbps can CPU-cap the test; measure and
  report «ممکنه گوشی محدودکننده باشه» when CPU saturates (doc 03
  §4.7). Plain-HTTP endpoints avoid TLS CPU but are increasingly
  unavailable/filtered and integrity-free; HTTPS default.
- Timeouts everywhere; cancellation token checked in every loop;
  sockets closed deterministically (RAII); no thread leaks across
  tests. Monotonic clock (`Instant` / `clock_gettime(MONOTONIC)`)
  for all durations; wall clock only for display/history keys.
- ICMP ping: unprivileged ICMP datagram sockets (`SOCK_DGRAM` +
  `IPPROTO_ICMP`) work on many Android builds but are OEM/kernel
  dependent and often blocked by networks. Therefore latency probes
  are primarily UDP echo (to our protocol endpoints, doc 03 §5) or
  TCP connect / TLS handshake RTT, each **labelled by method**:
  «پینگ (TCP)» is not ICMP ping and must not be sold as such.
  Attempt ICMP only as advanced diagnostic with failure = normal.

---

## 9. Private DNS and resolver visibility

Sources: LinkProperties reference; Google Security Blog on DoT in
Android P [S9][S10].

- Modes: Off / Automatic (opportunistic) / hostname (strict).
  Reading: `isPrivateDnsActive()` true + `privateDnsServerName`
  non-null ⇒ strict to that hostname; active + name null ⇒
  opportunistic to network resolvers; inactive ⇒ cleartext to
  `dnsServers` (or VPN resolver).
- The app **cannot set** Private DNS (no API; Settings only).
  Guidance flow: explain, deep-link `Settings.ACTION_WIRELESS_SETTINGS`
  / network settings (exact Private DNS screen has no public intent;
  OEM paths differ — provide fa step guide: «تنظیمات ← شبکه و
  اینترنت ← DNS خصوصی» + en terms), user pastes hostname themselves.
  Provide copy-button for hostname. Never write `Settings.Global`
  private_dns keys (needs privileged permission; attempting is a
  trust violation).
- **Probe ethics rule (normative):** if Private DNS is active
  (strict or opportunistic), NetNegahban must not send cleartext
  UDP/53 queries to arbitrary resolvers as part of default DNS
  benchmark, because that leaks query names the user chose to
  encrypt and contradicts platform guidance that apps doing their
  own DNS must respect Private DNS. Options, in order:
  1. Benchmark over DoT/DoH to resolvers that support it (encrypted,
     labelled protocol per resolver).
  2. Ask explicit per-run consent for cleartext comparison with fa
     warning: «DNS خصوصی روشنه؛ تست معمولی اسم سایت‌های تستی رو
     بدون رمزنگاری می‌فرسته. ادامه بدم؟» Default button = encrypted
     only.
  3. Measure only the *effective* system resolver path via
     `network.getAllByName` timing (includes cache; label as such).
- Similarly VPN active ⇒ DNS probes go through VPN resolver path;
  cleartext probes to public resolvers still traverse VPN tunnel
  (encrypted to VPN endpoint) but reveal queries to resolver choice;
  label accordingly.
- DNS hijack/filtering detection: compare answers across resolvers
  for control names; NXDOMAIN hijack check with random nonexistent
  name under a controlled domain; but in Iran, differing answers may
  reflect lawful filtering / CDN localisation, not "hijack" —
  language must be neutral: «جواب این DNS با بقیه فرق داره» +
  evidence, never accusation. Shecan/403.online-style resolvers are
  labelled for what they are (doc 03 §8.6, doc 04 §9) without
  endorsement or circumvention instructions.

---

## 10. Background work, foreground service, notifications, widgets

Sources: FGS types [S11]; exact alarms [S12][S13]; Glance/widgets
[S14][S15].

### 10.1 What runs in background — and what never does

| Work | Mechanism | Cadence | Network traffic |
|---|---|---|---|
| Plan usage check + threshold alerts | WorkManager periodic + `registerUsageCallback` while process alive | 15 min min periodic (flex window); effectively hourly is enough; user-configurable 15m/1h/6h/off | None (local query) |
| Widget refresh | `updatePeriodMillis=1800000` (30 min floor) + immediate update after app-side changes + WorkManager | ≤30 min system; immediate when app awake | None (reads local DB) |
| Night-quota window reminders | WorkManager one-time / inexact alarm window | At window start/end ±10 min window | None |
| Speed/ping/DNS tests | **Foreground only, user-started** | Never scheduled | User-consented test traffic |
| Signal logging | Foreground only (live screen); optional user-started FGS session (§10.2) | Session-bound | None |
| History aggregation/pruning | WorkManager (charging/idle constraints optional) | Daily | None |

No silent background speed tests, ever — data cost + battery +
consent. This is a marketing-honesty point too: «بدون اجازه‌ات هیچ
تستی نمی‌گیره و هیچ حجمی مصرف نمی‌کنه».

### 10.2 Foreground service — only for user-started long sessions

Use cases: (a) long measurement session user explicitly started and
may background (e.g. 5-minute stability watch), (b) signal-walk
logging session. Not for plan monitoring (WorkManager suffices;
FGS for that would be battery-hostile and Play-policy risky).

- Android 14+: declare type + permission. Candidate types:
  `dataSync` (data transfer — fits active speed test; permission
  `FOREGROUND_SERVICE_DATA_SYNC`; Android 15 cap 6h/day, call
  `stopSelf` before `onTimeout`) and `specialUse` (permission
  `FOREGROUND_SERVICE_SPECIAL_USE` + `<property>` justification;
  heavier review). Prefer `dataSync` for transfer sessions;
  signal-logging-only session is arguably `specialUse` — or avoid
  FGS entirely by keeping logging foreground-only in v1. Decision:
  v1 FGS = `dataSync` only, for user-started measurement sessions;
  revisit specialUse only with a shipped need.
- Also declare base `FOREGROUND_SERVICE` (API 28+). Start only from
  foreground (Android 12+ background-start restrictions; exemptions
  don't apply to us). `startForeground(id, notification, type)`
  promptly (within ~5–10 s) or ANR/crash. Notification: fa, live
  progress, «توقف» action, tap returns to session screen.
  `POST_NOTIFICATIONS` denied ⇒ FGS notification may be hidden in
  drawer on 13+ but service still runs; still show in-app state;
  explain once.
- Wake locks: avoid; if a session truly needs CPU awake with screen
  off, `PARTIAL_WAKE_LOCK` with timeout + release in finally, and
  battery copy in UI. Default: screen-off pauses non-essential
  probing (radio behaviour changes anyway — measurements with screen
  off are a different regime; label if collected).
- **Stage 21 guardian decision:** the opt-in background guardian uses
  `foregroundServiceType="dataSync"` with `FOREGROUND_SERVICE_DATA_SYNC` because the
  stage brief names dataSync/connectedDevice and `connectedDevice` is for external
  hardware. It performs no background network traffic (Rust policy keeps
  `network_probe_budget_bytes == 0`); it reads local connectivity/plan state only.
  Android 15's 6-hour dataSync timeout is handled in `onTimeout()` by switching to
  WorkManager fallback and telling the user honestly; boot on Android 15+ also uses
  WorkManager because dataSync cannot start from `BOOT_COMPLETED`. The service is
  off by default, started only from the in-app settings opt-in.
- OEM battery killers (Xiaomi/Huawei/Samsung etc.): WorkManager +
  FGS still get killed on aggressive OEMs. Provide fa guidance
  screen «اگه هشدارها دیر می‌رسن» with per-OEM autostart/battery
  steps, and detect "alerts missed" by comparing expected vs actual
  worker runs, surfacing staleness honestly instead of pretending
  real-time. Never request `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`
  by default; offer deep-link only from that guidance screen with
  explanation (Play policy + trust).

### 10.3 Notifications

- Channels (API 26+): `plan_alerts` (default importance),
  `measurement_session` (low, FGS), `reminders` (low),
  `diagnosis_tips` (low, opt-in). Fa channel names/descriptions.
- `POST_NOTIFICATIONS` (API 33+): ask in context when user enables
  first alert, with pre-explanation. Denied ⇒ alerts become in-app
  banners + widget state; re-offer from settings screen only.
- Alert content: plan % + remaining + predicted end (doc 04 §8),
  Jalali date, fa numerals per setting, no sensitive detail on
  lock screen beyond what user chose (`VISIBILITY_PRIVATE` default
  for plan alerts? Remaining data is low-sensitivity; still let
  user choose. Default: show summary, it's the point of the alert).
- No notification spam: threshold alerts fire once per threshold per
  plan period (state persisted), hysteresis on re-arm, quiet hours
  respect (user setting; default no alerts 00:00–07:00 except 100%
  exhausted — configurable).

### 10.4 Widgets (Glance)

- Jetpack Glance (Compose-style → RemoteViews). Stateless widget
  reading precomputed local state (plan remaining %, today's usage,
  last test summary + age, current network state chip).
- Update: `updatePeriodMillis` 30 min floor [S14][S15]; immediate
  `updateAll` after tests/plan changes while app awake; WorkManager
  periodic (≥15 min) for fresher plan data if user enables.
  **Widget never runs network tests, never queries
  NetworkStatsManager in receiver** (10 s broadcast budget; precompute).
- Staleness is displayed: «به‌روزرسانی: ۲۰ دقیقه پیش». A widget
  showing old numbers as live is a fake measurement.
- Sizes: 2×2 (remaining ring + %), 4×2 (plan + today + last speed),
  4×1 strip. RTL layout, fa numerals option, dark/light, tap →
  relevant screen; button «تست سرعت» opens app to test screen
  (does not run test from widget — consent + cost warning live in app).
- Weak-phone: no bitmap-heavy rendering; vector/text; update cost
  measured in perf CI.

- **Stage 22 implementation notes:** widgets use platform `RemoteViews` rather than
  Jetpack Glance to keep the APK under the 15 MB budget and avoid a new dependency
  on weak phones. Update path = system `updatePeriodMillis` 30 min floor + a
  30-minute WorkManager periodic worker + event coalescing (at most one in-app
  refresh per 60 s). Widgets never run network tests or query `NetworkStatsManager`;
  they read local precomputed plan/guardian/speed/connection cache, show the data
  timestamp + stale label, and draw the small ring bitmap in software (RTL sweep
  direction respected). Receivers are not exported; missing plan shows a setup
  invitation, never a fake ring. QS tile tap opens the speed pre-test screen only
  (never starts traffic); Android owns the long-press gesture (there is no app
  callback for tile long-press), so settings stay reachable inside the app.

### 10.5 Alarms

Exact alarms are **not needed**: night-window reminders tolerate
±10 min (`setWindow` inexact, min window 10 min [S13]); plan alerts
are threshold-driven, not clock-exact. Do not declare
`SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM`. This avoids the Android
13+/14 denied-by-default flow [S12] and Play review. If a future
feature truly needs exactness, revisit with justification.

---

## 11. Permission matrix (normative)

| Permission | Type | When asked | If denied / absent | fa pre-explanation (short) |
|---|---|---|---|---|
| `INTERNET` | normal | install | n/a (no tests possible) | «فقط برای تست‌هایی که خودت شروع می‌کنی» |
| `ACCESS_NETWORK_STATE` | normal | install | n/a | «برای فهمیدن وصل بودن و نوع شبکه» |
| `ACCESS_WIFI_STATE` | normal | install | n/a | «برای دیدن وضعیت وای‌فای» |
| `CHANGE_WIFI_STATE` | normal | install | scan trigger may fail on old APIs | (About screen only) |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_DATA_SYNC` | normal | install | FGS session unavailable | «برای ادامه تست طولانی وقتی از برنامه میای بیرون» |
| `POST_NOTIFICATIONS` (33+) | dangerous | enabling first alert | in-app banners only | «برای هشدار تموم شدن بسته» |
| `PACKAGE_USAGE_STATS` | special (Settings) | opening plan/usage feature | own-usage only; manual plan tracking | §3.2 copy |
| `ACCESS_FINE_LOCATION` | dangerous | opening Wi-Fi scan / cell detail / SSID display | no scan list, no cell identity, SSID hidden; core intact | §6.1 copy |
| `READ_PHONE_STATE` | dangerous | opening dual-SIM / operator detect / RAT detail | manual SIM labels; RAT unknown | §5.2 copy |
| `NEARBY_WIFI_DEVICES` (33+) | dangerous | only if shipped feature needs | feature off | per-feature copy |
| `RECEIVE_BOOT_COMPLETED` | normal | install (WorkManager reschedule handles most; declare only if custom boot work exists — prefer not) | workers rescheduled by WorkManager itself | — |
| `WAKE_LOCK` | normal | only if FGS session needs it | screen-off pause | session copy |

Explicitly **never** declare: `ACCESS_BACKGROUND_LOCATION`,
`READ_PHONE_NUMBERS`, `READ_SMS`/`RECEIVE_SMS` (no USSD/SMS reading —
doc 04 §10), `CALL_PHONE` (USSD dialling is user-tapped `ACTION_DIAL`
only, never auto-call), `QUERY_ALL_PACKAGES` (per-app usage uses UID
mapping, not package enumeration), `MANAGE_EXTERNAL_STORAGE`,
`SYSTEM_ALERT_WINDOW`, `REQUEST_INSTALL_PACKAGES`, accessibility
service, VPN service (`BIND_VPN_SERVICE` — we are not a VPN),
`READ_EXTERNAL_STORAGE`/`WRITE_EXTERNAL_STORAGE`.

Runtime-permission UX rules: explain → ask → handle denial with
feature-level fallback + one settings deep-link → never ask twice in
a row → remember dismissal → re-ask only from the feature screen.
Approximate location (API 31+): if user grants coarse only, scans/
cell info still fail; explain difference without pressuring:
«مکان تقریبی برای لیست وای‌فای کافی نیست؛ اندروید دقیق می‌خواد.
اگه دوست نداری، بدون اون هم بقیه برنامه کار می‌کنه.»

---

## 12. Privacy & security implications of platform data

### 12.1 Sensitivity classification

| Data | Sensitivity | Handling |
|---|---|---|
| SSID/BSSID, cell IDs (CID/PCI/TAC), scan lists | Location-equivalent | On-device only; masked in UI by default (SSID shown only if user enabled; BSSID last 2 octets max); excluded from export default; hashed for change detection; wipe deletes |
| Per-app usage | Behavioural | On-device; export opt-in with warning; never logged |
| IP addresses, DNS servers, Private DNS hostname | Network identity | Advanced view only; masked in shared reports; hostname is user config — show to user, exclude from export default |
| Operator, MCC/MNC, RAT, signal metrics | Low | Display/store freely |
| Plan volumes/dates, test results | User data | Local DB; export user-initiated JSON; encrypted-at-rest option (doc 05) |
| subscriptionId, slot, carrier name | Medium | Local only; export uses user labels only |
| IMEI/IMSI/ICCID/phone number | **Never read** | CI grep gate (§12.4) |

### 12.2 Storage & export

Room/SQLite on device; no account/cloud/analytics/ads (vision).
Export = user-initiated JSON via SAF/share sheet with redaction
preview screen listing exactly what's included. Import validates
schema/version, never executes anything. One-tap wipe deletes DB,
preferences, widget state, caches; verify by test.

### 12.3 Network egress inventory (complete list — anything else is a bug)

1. User-started speed test → chosen test endpoint(s), disclosed
   before start (hostname shown in advanced + server picker).
2. User-started ping/jitter/loss → chosen probe endpoint(s).
3. User-started DNS benchmark → chosen resolvers, protocol labelled,
   Private-DNS rule §9.
4. **Nothing else.** No analytics, no crash reporting upload (local
   crash log + user-initiated share only), no update check phoning
   home (store/bazaar handles updates; sideload build shows version
   only), no remote config, no font/CDN fetches (bundle fonts).

Each egress shows destination + estimated bytes before/at start.
Test endpoints see user IP by necessity — disclose:
«سرور تست آی‌پی تو رو می‌بینه، مثل هر سایتی که باز می‌کنی؛ ما
چیزی ذخیره یا ارسال نمی‌کنیم.» If M-Lab NDT7 is ever offered as an
endpoint option, disclose additionally that M-Lab publishes
measurement data including IP (doc 03 §4.3) — opt-in only, never
default, given Iran user risk profile.

### 12.4 CI gates enforcing honesty/privacy

- Grep gates: no `getImei|getSubscriberId|getSimSerialNumber|
  getLine1Number|LocationManager|FusedLocation|getLastKnownLocation`
  in source; no analytics SDK dependencies (allowlist in
  `libs.versions.toml` review); no `danger_accept_invalid_certs`
  outside tests.
- Manifest audit test: declared permissions == §11 allowlist.
- Network egress test: instrumentation with local fake endpoints;
  assert no traffic when idle / in background.
- Redaction unit tests for export/share/report builders.

---

## 13. OEM & device variance — field guide

| Area | Variance | Mitigation |
|---|---|---|
| Signal values | RSSNR scale (dB vs dB×10), level thresholds, update rate | Sanity ranges + scale detection (§4.2); show raw in diagnostics |
| `allCellInfo` | Empty/null despite permission (some Xiaomi/Huawei builds), neighbour cells missing | Treat as unavailable; primary path is `getSignalStrength` |
| Usage stats | Bucket granularity, tethering attribution, retention | Tolerance + calibration (doc 04 §7); never promise exactness |
| Background killing | MIUI/HyperOS, EMUI, ColorOS, One UI battery policies | WorkManager + staleness display + fa guidance (§10.2) |
| Settings paths/labels | Usage access / Private DNS / battery screens differ, fa translations differ | Step guides with fa+en terms; deep-link + fallback instructions; screenshot-free (screenshots rot) |
| Wi-Fi scan | Throttling stricter, location toggle coupling, SSID redaction quirks | Age display, throttle countdown, graceful no-scan mode |
| Dual SIM | DSDS vs DSDA, eSIM+physical, opportunistic switching | §5 flows; test matrix doc 07 |
| Time | Clock skew, timezone travel, Jalali vs Gregorian system calendar | UTC storage + Asia/Tehran plan logic (doc 04 §5); monotonic durations |
| Weak hardware | 1–2 GB RAM, eMMC, 32-bit, slow TLS | Rust core, bounded concurrency, low-data mode, CPU-cap detection (doc 03 §4.7), perf budgets doc 06 |
| Android forks / no GMS | Some Iran devices lack Google services | No GMS dependency anywhere (no FCM, no Play services location/maps); WorkManager works without GMS |

Device lab minimum (doc 07): one weak device (≤2 GB RAM, Android
10–12), one Samsung, one Xiaomi, one Pixel-class (reference
behaviour), dual-SIM device with two Iranian SIMs, Wi-Fi 2.4-only
router + dual-band router, captive-portal test AP.

---

## 14. Test fixtures for platform behaviour

Building agent must create deterministic fakes; CI never depends on
real radios/operators.

1. **Fake ConnectivityManager layer**: scripted network sets
   (Wi-Fi validated / captive / unvalidated / VPN-over-Wi-Fi /
   cellular roaming metered / IPv6-only / no network / airplane)
   driving UI state machine §2.4 — screenshot + unit tests per state.
2. **Fake NetworkStatsManager**: bucket series for plan scenarios
   (steady use, spike, night window, SIM switch mid-period, roaming
   buckets, missing history, boundary partial bins).
3. **Fake Telephony**: signal traces (good RSRP bad SINR; weak RSRP
   clean; RAT fallback LTE→HSPA→EDGE; sentinel values; RSSNR scale
   variants; empty cell info).
4. **Fake Wifi**: scan lists (congested ch6, clean ch1, 5 GHz rich,
   hidden SSIDs, stale timestamps, throttled false return),
   connection snapshots (weak RSSI, redacted SSID/BSSID).
5. **Permission matrix tests**: each dangerous/special permission
   granted/denied/revoked-mid-flow; assert fallback UI + no crash +
   no re-ask loop.
6. **Background tests**: worker constraints, FGS start/stop/timeout,
   notification denial, widget staleness rendering, boot reschedule.
7. **Egress tests**: idle/background zero-traffic assertion (§12.4).

Fixtures live beside Rust core tests where logic is in Rust
(diagnosis/plan math) and in Android unit tests where logic is
platform glue. Shared scenario JSON so both sides test the same
worlds.

---

## 15. Sources

- [S1] Android Developers — Read network state:
  https://developer.android.com/develop/connectivity/network-ops/reading-network-state
- [S2] Android Developers — ConnectivityManager reference:
  https://developer.android.com/reference/android/net/ConnectivityManager
- [S3] Android Developers — NetworkCapabilities (via search result):
  https://android-dot-devsite-v2-prod.appspot.com/reference/android/net/NetworkCapabilities
- [S4] Android Developers — NetworkStatsManager reference:
  https://developer.android.com/reference/android/app/usage/NetworkStatsManager
- [S5] Android Developers — TelephonyManager reference:
  https://developer.android.com/reference/kotlin/android/telephony/TelephonyManager
- [S6] Android Developers — Wi-Fi location: ranging with RTT
  (NEARBY_WIFI_DEVICES vs location):
  https://developer.android.com/develop/connectivity/wifi/wifi-rtt
- [S7] Android Developers — Behavior changes: Android 13
  (NEARBY_WIFI_DEVICES):
  https://developer.android.com/about/versions/13/behavior-changes-13
- [S8] AOSP — Wi-Fi STA/STA concurrency (getConnectionInfo
  deprecation, transportInfo):
  https://source.android.com/docs/core/connect/wifi-sta-sta-concurrency
- [S9] Android Developers — LinkProperties (Private DNS APIs):
  https://android-dot-devsite-v2-prod.appspot.com/reference/kotlin/android/net/LinkProperties.html
- [S10] Google Security Blog — DNS over TLS support in Android P:
  https://security.googleblog.com/2018/04/dns-over-tls-support-in-android-p.html?m=1
- [S11] Android Developers — Foreground service types:
  https://developer.android.com/develop/background-work/services/fgs/service-types
- [S12] Android Developers — Schedule exact alarms are denied by
  default: https://developer.android.com/about/versions/14/changes/schedule-exact-alarms
- [S13] Android Developers — Schedule alarms:
  https://developer.android.com/develop/background-work/services/alarms
- [S14] Android Developers — Manage and update GlanceAppWidget:
  https://developer.android.com/develop/ui/compose/glance/glance-app-widget
- [S15] Android Developers — Create an advanced widget:
  https://developer.android.com/develop/ui/views/appwidgets/advanced

Research date: 2026-12-24. Platform behaviour must be re-verified at
each targetSdk bump; this doc is a baseline, not a substitute for
release notes.

---

## Appendix A — API-by-version quick matrix

| Capability | 26–27 | 28 | 29 | 30 | 31–32 | 33 | 34 | 35+ |
|---|---|---|---|---|---|---|---|---|
| NetworkCallback caps/link | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Private DNS read | — | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| SignalStrength list | —* | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| WifiInfo transportInfo | — | — | partial | partial | ✓ | ✓ | ✓ | ✓ |
| SSID/BSSID location flag | — | — | — | — | ✓ | ✓ | ✓ | ✓ |
| TelephonyNetworkSpecifier | — | — | — | ✓ | ✓ | ✓ | ✓ | ✓ |
| TelephonyCallback | — | — | — | — | ✓ | ✓ | ✓ | ✓ |
| POST_NOTIFICATIONS | — | — | — | — | — | ✓ | ✓ | ✓ |
| NEARBY_WIFI_DEVICES | — | — | — | — | — | ✓ | ✓ | ✓ |
| FGS type mandatory | — | — | — | — | — | — | ✓ | ✓ |
| dataSync 6h cap | — | — | — | — | — | — | — | ✓ |
| Widget update floor 30m | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| WorkManager periodic ≥15m | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |

\* 26–27 fallback: `PhoneStateListener` signal + legacy
WifiInfo; signal detail reduced, labelled. Every "—"
cell needs a designed fallback state, not a crash or
blank. Building agent adds SDK-gated unit tests per row.

## Appendix B — Implementation order (platform layer)

1. Connectivity snapshot + callback + state machine (§2.4)
   with fakes — home screen truth first.
2. Usage-access flow + NetworkStats queries + plan
   accounting glue (doc 04) — highest user value.
3. Signal (getSignalStrength path) + Wi-Fi current
   snapshot — no dangerous permission yet.
4. Rust probe engines on bound sockets (doc 03) —
   quick test end-to-end.
5. Notifications/WorkManager/widget — alerts loop closed.
6. Optional permissions: location (scan/cell), phone
   state (dual SIM) — in-context only.
7. FGS long session, stability watch, advanced
   diagnostics, export/share redaction.
Each step: tests + fa strings + screenshot QA + PROGRESS
evidence per AGENTS.md definition of done.
