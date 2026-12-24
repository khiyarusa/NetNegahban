# Stage 12 — Plan warnings, thresholds, notifications

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Never run out by surprise: threshold warnings at 50/80/90/100% plus pace-based early warning ('با
این سرعت ۳ روز زودتر تموم می‌شه'), end-of-plan reminders, delivered as calm, useful notifications
with quiet hours and per-plan controls.

## User value
The guardian promise in the name نگهبان: a timely '۸۰٪ بسته‌ات مصرف شده، ۲ گیگ مونده' prevents the
midnight data cutoff and expensive out-of-plan usage.

## Scope
- Rust warning logic: threshold crossing detection (once per threshold per period, no repeats), pace
  warning trigger, end-date reminder scheduling inputs; pure state machine tested with event
  sequences (usage updates, renewals, edits).
- Android notifications: channels (plan warnings, reminders) with fa/en/ru text, notification
  permission education (stage 04 component), tap opens مصرف من, actions (مشاهده مصرف / یادآوری
  بعداً) where safe.
- Settings: thresholds toggle/custom percents, quiet hours, per-plan on/off; defaults sensible
  (50/80/90/100 on, quiet 23:00-07:00 for non-critical).
- In-app warning banners mirroring notifications for users who deny notification permission.

## Non-scope (explicitly not this stage)
- No background service yet (stage 21): checks run on app open + WorkManager periodic minimum; copy
  honest about check frequency until 21.
- No SMS/USSD sending, no auto-renewal purchase.

## Prerequisites
Stage 11 green (plan model + pace). Notification permission flow from stage 04.

## Skills and tools to read/use
- `skills/notifications-widgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/iran-plans-jalali/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: WorkManager (periodic, battery-safe), NotificationManager channels, Rust state machine + proptest.

## Implementation tasks (in order, small steps)
1. Warning state machine in nn-plan: inputs (usage snapshot, plan, now, already-warned set), outputs
   (warnings to fire); property tests: no duplicate threshold warnings, renewal resets, edit re-arms
   correctly.
2. WorkManager periodic check (min interval, constraints: not low battery), plus on-open check; both
   call same Rust logic.
3. Notification builder: localized, Persian numerals option, remaining + days + predicted end in
   body, deep link, channel importance calm (no sound by default for 50%).
4. Settings UI + in-app banners; quiet-hours logic with timezone correctness.
5. OEM battery-killer guidance card if checks appear delayed (detect last-check age, explain
   honestly).

## Files/modules likely touched
- core/crates/nn-plan/src/warnings.rs
- android/.../notify/{PlanWarningWorker,Notifications}.kt, ui/settings warning prefs, strings
  fa/en/ru

## UX details
- Notifications read like a helpful friend, not an alarm: 'نصف بسته‌ات مونده 🌙' style restraint —
  icon+text, one action, no marketing tone, never more than one per threshold.
- Settings spacious with live preview of notification text as thresholds change.
- Denied notification permission: in-app banner path explained once, not nagged.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Usage jumps past multiple thresholds at once (big download): single combined warning, not three
  notifications.
- Plan edited/renewed mid-period: warnings re-arm correctly, no stale alerts.
- Quiet hours crossing midnight + Jalali date change: tested boundaries.
- Device reboot: WorkManager reschedules; missed threshold fires once on next check with correct
  current figure.

## Tests to add
- Rust: state-machine sequences + property (no duplicates, monotonic thresholds).
- Kotlin: worker logic with fakes, quiet-hours boundaries, notification content snapshot fa/en/ru.
- Screenshots: settings, banner states fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- State-machine property tests green; notification text snapshots green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + settings/banner screenshots + warning-logic test summary in PROGRESS.

## PROGRESS.md entry
Update the stage 12 row to: `| 12 Plan warnings, thresholds, notifications | done | <short SHA> | green <run URL or id> | Threshold + pace warnings with quiet hours complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- WorkManager minimum interval vs user expectation of instant alerts: copy honest ('بررسی دوره‌ای'),
  stage 21 improves.
- Notification fatigue: once-per-threshold + quiet hours + easy off; guardian, not spammer.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
