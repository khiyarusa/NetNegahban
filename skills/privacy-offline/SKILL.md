# Skill: privacy-offline

Offline-first privacy law: no tracking/analytics/ads/account/cloud, minimal explained permissions,
local storage, user-initiated export, network only for labelled user-started tests, one-tap wipe.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Any dependency, permission, network call, storage, export, logging, or crash-report change.
- Privacy screen/inventory/store data-safety updates.

## Inputs to read first
- docs/05-privacy-security.md inventory, AGENTS.md rule 11, skills/ci-github-actions (gates).

## Workflow
1. Before adding: ask what data, why, where stored, retention, what leaves device; if answer
   includes a server/account/tracker, stop — redesign offline.
2. Permissions minimal, educated before ask (why/what/never/revoke), degrade gracefully when denied;
   manifest snapshot vs docs table.
3. Network call sites enumerated with user-action trigger; endpoints allowlisted and shown to user
   by name/city; cleartext off except documented test need; TLS validation never disabled.
4. Dependencies audited: banned SDK list, cargo audit, Gradle vuln check, licence check; transitive
   additions reviewed.
5. Logs/reports scrubbed: no IMEI/IMSI/SSID/BSSID/IP/identifiers; crash reports local + user-shared
   only.
6. Wipe/export completeness: new data store must join wipe + export + inventory in same stage.

## Checklist (before claiming done)
- [ ] Data inventory + in-app privacy screen updated same commit.
- [ ] CI privacy gates green (banned deps, endpoints, cleartext, log scan).
- [ ] Permission table matches manifest snapshot.
- [ ] Wipe test covers new store; export privacy-scrub test passes.
- [ ] No analytics/ads/account/cloud introduced, directly or transitively.

## Pitfalls (known traps in this domain)
- Helpful SDK that phones home (crash/analytics/fonts) — banned regardless of convenience.
- Neighbour SSID/BSSID or precise location leaking into history/export/logs.
- Backup rules silently cloud-backing sensitive data; set extraction rules deliberately.
- Consent banner theatre for tracking that must simply not exist.

## Verification
- Privacy CI gates + wipe/export tests green; inventory diff reviewed.
- PROGRESS states data/permission/endpoint changes explicitly, or 'none'.

## Lessons learned

2026-12-24 (stage 04): each permission card states why, what is read, what is never read, revoke path and honest degradation; OEM deep-link failure falls back to manual settings path text. No analytics or new data collection added.

2026-12-24 (stage 12): Background warning checks only query local NetworkStatsManager; notifications include current remaining bytes but no identifiers and open only the local usage screen.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 04): POST_NOTIFICATIONS declared only after education card design; usage access/notifications/location each explained (why/seen/never/revoke/degrades) and individually skippable via deep-link with manual-path fallback; app remains useful on denial. Onboarding step persisted in DataStore so Activity recreate on language change resumes same step.

2026-12-24 (stage 05): Connection monitor registers callbacks only while UI is observing (start/stop lifecycle), uses no wake-locks and no polling; operator/RAT/signal are read permission-aware and never persisted or sent anywhere.

2026-12-24 (stage 06): Download engine egress only goes to the bundled cloudflare allowlist after explicit user start; bytes are counted and capped, TLS verified, and fixture tests use a local server so CI never touches external network.

2026-12-24 (stage 06): Download engine egress only goes to the bundled cloudflare allowlist after explicit user start; bytes are counted and capped, TLS verified, and fixture tests use a local server so CI never touches external network.

2026-12-24 (stage 08): Ping is single-target, rate-capped, duration-capped, no port scan/flood; ICMP explicitly Unsupported on Android; targets and results stay on device.

2026-12-24 (stage 09): DNS guidance only deep-links to Android Private DNS settings with manual fallback and states what DNS cannot fix; catalogue labels who sees queries; no DNS/VPN changes are performed by the app.

## Lessons learned
2026-12-24 (stage 12): Notifications use local NotificationManager, no push/analytics; only user-enabled plan warnings, quiet hours and per-threshold ID are stored locally.

## Lessons learned
2026-12-24 (stage 14): Wi-Fi scan needs location permission on modern Android; show education and degrade to current connection only; neighbour SSIDs stay on-device and are never stored.

2026-12-24 (stage 21): Guardian stores only local prefs/counters/heartbeat; no background network probes (policy budget 0), no location, no wake locks, off by default with education; outage samples remain local. New manifest permissions FOREGROUND_SERVICE, FOREGROUND_SERVICE_DATA_SYNC, RECEIVE_BOOT_COMPLETED documented in docs/05/13.

2026-12-24 (stage 23): Export schema v1 carries only user data; CI privacy fixture asserts no SSID/BSSID/IP/location/password fields. Imports are validated in Rust before any store write, rejects newer schema/corrupt/not-bundle distinctly, imported diagnoses/outages join local DataStore inventory for future wipe/export; guardian opt-in is never imported.

2026-12-24 (stage 24): Added check-privacy.sh CI gate (banned SDKs, URL allowlist https://speed.cloudflare.com, cleartext network_security_config=false, no production Log/println) with planted-fixture self-tests; wipe clears 9 DataStores + SharedPrefs + share cache, stops guardian/work/notifications, refreshes widgets/tile and verifies empty inventory before claiming success; encryption decision documented (Android FBE + app sandbox, SQLCipher rejected on APK/CPU/key-loss grounds, measured APK 4.65 MB).

2026-12-24 (stage 29): Added `check-security.sh` (TLS bypass grep, manifest exported-component exact allowlist, backup/cleartext rules, expiry-dated exception JSON), OSV Gradle direct-dependency audit job, and release APK secret scan; exceptions file is empty and any future entry must carry reason + expiry.

2026-12-24 (stage 32): Local crash/ANR files live in app-private filesDir, scrubbed of IP/MAC/email/URL/SSID/password, capped at 5 crash + 3 ANR reports; no Logcat/network upload; safe mode skips guardian scheduling.

2026-12-24 (stage 33): Help content is bundled in res/raw JSON (offline, no WebView, no network); About credit is the only place containing "Amin · Telegram @mozrd" and is enforced by check-help.sh.

2026-12-24 (stage 36): Backlog re-rejects VPN/booster/tracking/silent-DNS ideas; maintenance policy requires privacy/security/help/store gates on every patch and honest owner-item tracking.

2026-12-24 (stage 39): Final handover and ship verification re-checked privacy inventory/owner items: no tracking/account/cloud added through stages 28-39; crash reports local/user-shared; store data-safety mirrors docs/05; privacy policy URL hosting remains owner item.
