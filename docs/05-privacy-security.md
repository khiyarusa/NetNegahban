# 05 — Privacy & Security — NetNegahban (نگهبان اینترنت)

> Status: **normative**. Privacy is a product feature users can verify, not a policy page.
> If a feature cannot be built inside these rules, the feature changes — the rules do not.
> Companions: `01-architecture.md` §13–14, `10-deep-specification.md` §13, `08-release.md` (signing).

---

## 1. Privacy promise (exact, user-facing, fa primary)

«نگهبان اینترنت هیچ حسابی نمی‌خواهد، هیچ اطلاعاتی از گوشی شما بیرون نمی‌فرستد، تبلیغ و ردیابی ندارد.
همه تاریخچه و تنظیمات فقط روی همین گوشی می‌ماند. اینترنت فقط وقتی استفاده می‌شود که خودتان تست
سرعت/پینگ/DNS را شروع کنید و همان‌جا واضح نوشته شده است. هر وقت خواستید، با یک دکمه همه داده‌ها
پاک می‌شود.»

Every clause must be literally true in the shipped build, verified by the checks in §11. Marketing
copy may not promise more than the code does; code may not do more than the copy says.

## 2. Data inventory (complete; anything not listed must not be collected)

| Data | Where stored | Leaves device? | Retention | User control |
|---|---|---|---|---|
| Speed/ping/DNS results | Room DB | Only inside test traffic itself | Until wipe/prune setting | Delete single/all, export |
| Per-app usage (package names + bytes) | Room DB | Never | Snapshots ≤ 13 months default | Permission revoke, wipe, export warning |
| Plans (operator, volume, Jalali dates, SIM slot) | Room DB | Never | Until archived/deleted | Edit/delete |
| Signal/outage samples | Room DB | Never | ≤ 90 days default | Guardian off, wipe |
| SSID/BSSID | **Live display only**; history stores salted hash | Never | Hash with sample retention | — |
| Settings (language, theme, thresholds…) | DataStore | Never | Until wipe | Reset |
| Guardian opt-in, quiet hours, daily local-check counters, heartbeat | DataStore | Never | Until wipe | Guardian off, wipe |
| Last foreground connection snapshot (transport/operator/RAT/quality) + widget refresh timestamps | App-private SharedPreferences | Never | Overwritten / until wipe | Guardian off, wipe |
| Saved diagnosis summaries, imported outage archive | DataStore | Never | ≤100 diagnoses / ≤2000 outages, until wipe | Import replace / wipe |
| Crash records (stack, versions, screen id) | App-private file | Only if user copies/shares | Last 5 | View/delete |
| Diagnostics report | Generated on demand | Only if user shares | Not stored | Copy button |

**Never collected, in any form:** name, phone number, email, account credentials (especially operator
credentials — never ask, never scrape), IMEI/IMSI/serial, advertising ID, Android ID, precise or
approximate location history, contacts, SMS, files, browsing history, traffic content, keystrokes,
clipboard. No fingerprinting. No "anonymous usage statistics" — anonymous telemetry is still telemetry
and is banned.

## 3. Threat model

### 3.1 Assets
History (reveals habits/operator/usage), per-app usage (reveals installed apps + behaviour), plans,
live SSID/cell info, integrity of measurements (fake results harm trust), availability (battery/data
drain by abuse), signing key (owner-held, see `08`).

### 3.2 Actors & threats

| Actor | Threat | Mitigation (section) |
|---|---|---|
| Network attacker (rogue Wi-Fi, ISP path) | Spoof test server/DNS, inject results, observe test traffic | TLS where available, cert validation strict, DNS hijack heuristics labelled, test traffic contains no user data (§6) |
| Malicious app on device | Read our data via exported components, trigger tests/data drain via intents | Exported-surface minimization + input validation (§7), tests require in-app confirmation state |
| Malicious file/import | Parser exploit, huge payload DoS, schema confusion | Strict Rust parser, caps, fuzzing, preview-before-merge (§8) |
| Malicious/compromised dependency | Tracker SDK, backdoor, exfiltration | Dependency policy, audit, allowlist, egress test (§9, §11) |
| Shoulder-surfer / device thief | Read history/usage in UI or backup | App lock option (biometric/PIN via system), backup scoping, wipe (§4) |
| Curious operator/authority | Pressure to add monitoring | Architecture has no account/cloud/remote config to abuse; open docs; no silent-update channel beyond store/GitHub release |
| Our own bugs | PII in logs, crash report leakage, over-collection | Log rules, report-builder tests, code review checklist (§10–11) |
| Supply-chain (CI) | Tampered artifact, leaked signing key | Pinned actions by SHA, least-privilege tokens, owner-only secrets, checksums (`08`) |

Out of scope (state honestly): a compromised OS/rooted device, physical extraction from unlocked
phone, operator-side metadata (the operator inherently sees connection metadata), test-server operator
seeing source IP during a user-started test (inherent to any speed test — disclose in UI/help).

### 3.3 Trust boundaries
1. **Device ↔ network**: only probe engines cross it, user-started, labelled, minimal payload.
2. **Kotlin ↔ Rust (FFI)**: validate both sides (`01` §6.3); Rust treats Kotlin input as untrusted.
3. **App ↔ other apps**: exported components validate everything (§7).
4. **App ↔ files**: import/export via SAF; imported bytes untrusted (§8).
5. **Repo/CI ↔ release**: signing + checksums + provenance (`08`).

## 4. On-device data protection

- Storage in app-private sandbox only; no world-readable files, no external-storage writes except
  user-chosen export destination via SAF.
- Device encryption (file-based, Android 10+) is the baseline; document honestly that we do not add
  a second encryption layer by default. **Optional** SQLCipher + Keystore-wrapped key may be offered
  later only with: performance budget re-verified on weak phones, migration + recovery UX (forgotten
  key = data loss, explained in Persian), ADR. Do not cargo-cult encryption that breaks weak phones.
- `android:allowBackup`: decide explicitly and test restore. Default recommendation: allow backup of
  **settings only** via `dataExtractionRules`/`fullBackupContent`; exclude history DB and crash
  records (usage history in cloud backup would break the promise's spirit). Document choice in
  About/privacy screen in plain Persian.
- App-lock (optional, off by default): biometric/device-credential gate on open + before export/wipe.
  Uses system `BiometricPrompt`; we store no PIN ourselves.
- Screenshot/recents: do not set `FLAG_SECURE` globally (users share result cards); offer a setting
  "پنهان کردن در برنامه‌های اخیر" that enables it. Share cards contain only the result the user sees.
- Wipe (§9.3 of `01`): DB, DataStore, cache, crash records, widget state; verify by test that files
  are gone/empty; return to onboarding. Uninstall removes everything by platform design — say so.

## 5. Permissions (minimal, contextual, explained)

| Permission | Feature | When asked | If denied |
|---|---|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Tests, connection state | Install-time (normal); explained in onboarding | — |
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE` (scan only) | Wi-Fi analysis | In context | Channel advice reduced, explained |
| Location (fine, ≤ Android 12) / `NEARBY_WIFI_DEVICES` (13+) | SSID + scan results | Only when opening Wi-Fi screen, with why | No SSID/neighbours; signal % still shown |
| `READ_PHONE_STATE` (subset) | Operator/RAT/signal detail | In context on signal screen | Basic operator name only |
| Usage access (special, settings) | Per-app usage | Education screen → settings deep link | Totals-only mode labelled |
| `POST_NOTIFICATIONS` (13+) | Plan/outage alerts | When enabling alerts | In-app banners |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_DATA_SYNC` | Local-only guardian (no background network tests) | When enabling guardian | WorkManager fallback, explained in settings |
| `RECEIVE_BOOT_COMPLETED` | Restart guardian after reboot (if enabled) | With guardian | Manual restart note |
| Exact alarm | Only if a threshold reminder truly needs it | Prefer inexact/WorkManager; justify or drop | Inexact reminder |

Rules: never ask at first launch (except none); education screen before system dialog (what, why,
what happens if no, how to revoke); re-check on every use (revocation mid-session is normal);
never request location for analytics-shaped reasons; permission list in manifest is reviewed per
release against this table — a new permission = ADR + privacy-screen update + store declaration update.

## 6. Network egress rules

1. **Allowlist by construction**: probe engines connect only to (a) bundled test-server list,
   (b) bundled/user-entered DNS resolvers for benchmark, (c) user-entered ping target if that feature
   ships (validated, labelled). No other hostnames exist in code; CI grep + egress test (§11) enforce.
2. No remote config, no update check phoning home (store/GitHub handles updates), no font/asset CDN,
   no crash/analytics endpoint, no WebView loading remote content (help/FAQ is bundled, offline).
3. Test payloads contain no identifiers: no device id, no app-instance id, generic User-Agent
   (`NetNegahban/<version>`) or none; no cookies; no auth headers. Server sees source IP + timing +
   bytes — inherent, disclosed in help («سرور تست آی‌پی شما را می‌بیند، مثل هر تست سرعتی»).
4. TLS: system trust store, hostname verification, no trust-all, no custom CA. Cleartext test
   endpoints only if a server offers nothing else: scoped per-host in `networkSecurityConfig`,
   labelled in server list UI, payload still identifier-free. Prefer dropping such servers.
5. Data caps: pre-test estimate + metered confirm + hard per-test byte cap in Rust (abort + partial
   result labelled) so a bug cannot drain a plan. Guardian background probes (if enabled) have their
   own tiny daily cap, counted and displayed.
6. DNS benchmark sends standard queries for a small fixed name set; disclose that resolvers see those
   queries. No query contains user data. Private-DNS guidance is deep-link + explanation only;
   the app never changes system DNS silently (it cannot without user action — keep it that way).

## 7. Android component & IPC security

- `android:exported` explicit on every component; exported set = launcher activity, tile service,
  widget receivers, notification action receivers. Everything else `false`.
- Deep links: own scheme/hosts only, no parameters that start tests, change settings, or open
  arbitrary screens with side effects. Validate + ignore unknown params. App Links not needed.
- Intents from notifications/widgets: `PendingIntent` immutable, explicit component, minimal extras,
  validated on receipt (ids checked against DB, actions allowlisted).
- No exported `ContentProvider`; `FileProvider` only for share/export with per-URI grants, paths
  scoped to cache/export dirs, no broad `<external-path>`.
- WebView: avoid entirely. If ever needed for help: JavaScript off, file access off, no bridges.
- Clipboard: write only on explicit user copy (diagnostics, USSD code); never read clipboard.
- USSD/operator links: shown as text / dialer intent with number prefilled for user to confirm;
  never auto-dial, never `CALL_PHONE` permission.

## 8. Input validation & parser safety

- FFI inputs: ranges, lengths, enum validity, NaN/∞ rejection, checked arithmetic (`01` §6.3).
- Import parser (Rust): magic/version check, size cap 10 MB, record count cap, field validation,
  duplicate-id handling, no allocation proportional to unvalidated length fields; fuzzed (`07` §5).
- DNS parser: bounds-checked, compression-pointer loop protection, fuzzed; malformed = error, never panic.
- Plan/form inputs: volume/date/threshold ranges with Persian error messages; Jalali dates validated
  (month lengths, leap years) in `nn-domain` with property tests.
- User-entered ping target / custom resolver: parse as IP/hostname, reject credentials-in-URL,
  reject private-range surprises? (LAN ping is a legit use — allow but label «شبکه محلی».)
- Log injection: user strings (SSID, labels) sanitized before logcat; never log them in release anyway.

## 9. Dependency & supply-chain security

- Policy in `01` §11. Security specifics: `cargo-audit` + `cargo-deny` (advisories, licenses, bans,
  sources = crates.io only unless ADR), Gradle dependency verification metadata, OWASP-style review
  for Android deps, no JitPack/unknown repos, actions pinned by commit SHA.
- Banned categories: analytics, ads, crash reporting, A/B testing, push SDKs (no FCM — notifications
  are local), social SDKs, "app booster"/cleaner SDKs, any SDK requiring an API key/account.
  Transitive inclusion counts as inclusion — check the full tree (`./gradlew dependencies`,
  `cargo tree`) in review and CI size/egress gates.
- Native deps: prefer pure Rust; C deps (ring/aws-lc etc.) only with justification, 16 KB alignment
  verification, and rebuild-from-source in CI (no vendored prebuilt `.so` blobs in repo, ever).
- Secrets: none in repo, none in app. Signing keys owner-only (`08`); CI secrets least-privilege,
  masked, never printed; fork PRs get no secrets.
- SBOM: generate CycloneDX/SPDX for Rust + Gradle per release, attach to GitHub Release (`08`).

## 10. Logging, diagnostics, crash records

- Release logging: level Warn+, codes + counts only. **Never**: SSID/BSSID, package names, IPs of
  user, plan numbers, history values, file paths with user names, exception messages containing input.
- Debug logging richer but still identifier-free by habit; `Log` wrapper with a lint/review rule.
- Diagnostics report builder: allowlisted fields only (`01` §12); unit test asserts forbidden fields
  absent; user previews exact text before copy/share.
- Crash records: stack trace + versions + screen id; scrub exception messages of user input where
  feasible; stored app-private; shown to user next launch; never auto-sent. There is no "send report"
  button that uploads — only copy/share via user's chosen app.

## 11. Verification (privacy claims are tested, not trusted)

| Check | How | Gate |
|---|---|---|
| No tracker/analytics deps | Dependency tree scan vs ban list; manifest permission diff | CI fail |
| No unexpected egress | Instrumented test with local capture / `NetworkSecurityConfig` + host allowlist grep; manual release checklist with packet capture on test device | CI + release |
| No identifiers in payloads/logs/report | Unit tests on payload builder, log wrapper, report builder | CI fail |
| Wipe completeness | Instrumented test: seed data → wipe → assert empty | CI fail |
| Permission denial flows | UI tests per permission (§5) | CI fail |
| Export content accuracy | Golden-file test; preview counts match file | CI fail |
| Backup rules | `dataExtractionRules` review + restore test on emulator | Release |
| Fuzz parsers | cargo-fuzz nightly + corpus in repo | Nightly, fix-first |
| R8/release flags | `debuggable=false`, no test keys, mapping file archived privately | Release |

Privacy screen in-app (fa/en/ru) mirrors §1–2 + permission table + egress disclosure, updated in the
same commit as any behaviour change. Store data-safety declarations (if Play/Cafe Bazaar/Myket) must
match this document exactly; owner items listed in `08`.

## 12. Incident & vulnerability handling

- Security contact in README/About (owner channel); reports acknowledged, fix-first like red CI.
- Vulnerable dependency advisory = stage interruption: patch, bump version, changelog entry in plain
  language, re-release. Never silently swap a dependency to dodge an advisory.
- If a privacy bug ships (e.g. identifier in log): disclose in changelog honestly, fix, add regression
  test + §11 check. Trust is the product; hiding is the only unforgivable option.

## 13. Security acceptance checklist (per stage)

- [ ] No new data collected beyond §2; no new egress beyond §6; no new permission beyond §5 (or ADR).
- [ ] Inputs validated at FFI/file/intent boundaries; parsers fuzzed if touched.
- [ ] Logs/report/payloads identifier-free; tests updated.
- [ ] Dependency tree clean of banned categories; audit/deny green.
- [ ] Privacy screen + store declarations still accurate.
