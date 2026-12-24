# Skill: notifications-widgets

Notifications, guardian service surface, widgets, QS tile: calm useful alerts, channels, quiet
hours, battery-safe updates, glanceable Persian widgets, OEM killer guidance.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Plan warnings, guardian service, daily summary, widgets, QS tile changes.
- Notification permission/channel/copy changes.

## Inputs to read first
- docs/10 section 10, skills/iran-plans-jalali (warnings), skills/performance-budgets,
  skills/privacy-offline.

## Workflow
1. Channels per purpose (plan warnings, reminders, guardian status) with calm importance; fa/en/ru
   copy, numerals option, deep-link tap, max one action pair.
2. Once-per-threshold + quiet hours + combined-jump single notification; settings preview live;
   denied permission -> in-app banner path.
3. Guardian FGS opt-in with education, low-importance persistent notification, sampling policy
   budgets, boot receiver, kill detection + OEM guidance (Xiaomi/Samsung/Huawei).
4. Widgets glanceable: plan ring/status/quick-test, cached data + staleness label, event-driven
   updates coalesced, RTL/numerals/dark correct, empty state invites setup.
5. QS tile state sync from guardian/connection events; tap deep-links; long-press settings.

## Checklist (before claiming done)
- [ ] No notification spam: thresholds/quiet-hours/dismissal respected, property-tested logic.
- [ ] Battery policy budgets never exceeded; wake-locks minimal/released.
- [ ] Widget stale data labelled; no fake ring without plan.
- [ ] OEM guidance + fallback when service killed; honest limits copy.
- [ ] Notification/widget text snapshots fa/en/ru green.

## Pitfalls (known traps in this domain)
- Alarm-tone copy for 50% plan warning; guardian must feel calm.
- Polling widgets/service draining battery; event-driven + periodic minimum only.
- Persistent notification with marketing/tips; status + remaining only.
- Assuming FGS survives OEM killers; detect and explain.

## Verification
- Warning/policy property tests green; notification snapshots green.
- Widget/tile preview artifacts fa/en light/dark reviewed.

## Lessons learned

2026-12-24 (stage 12): Quiet-suppressed warnings must stay unacknowledged or they never arrive after quiet hours. Localize every notification number, use a separate action PendingIntent request code, and reset the warned set from a plan fingerprint on every save/check.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

## Lessons learned
2026-12-24 (stage 12): WorkManager periodic checks plus in-app banners; keep threshold/pace/quiet state machine pure in Rust (single combined warning on jumps, once-per-threshold state reset on renewal) and guard notify() with permission check + lint annotation.

2026-12-24 (stage 21): Guardian uses IMPORTANCE_MIN persistent status + separate low guardian_alerts channel; notification action Stop also persists enabled=false and foreground type must match manifest (FOREGROUND_SERVICE_TYPE_DATA_SYNC=1, not 16). Android 15 boot cannot start dataSync FGS: route to WorkManager and persist fallbackOnly.

2026-12-24 (stage 22): Chose platform RemoteViews over Jetpack Glance (no new dependency/APK growth; 4.27 MB APK unchanged). 3 widgets + QS tile, receivers exported=false, updatePeriodMillis 30 min + WorkManager 30 min + 60 s event coalescing; staleness shown from real data timestamps, missing plan invites setup, tile tap only deep-links to speed pre-test (no traffic from tile). Android has no tile long-press callback; document honestly.
