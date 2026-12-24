# Stage 21 — Background monitor service, battery-safe

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
The guardian that watches while the app is closed: optional foreground service with battery-safe
sampling (connection/outage/quality/plan checks), quiet persistent notification, quiet hours, OEM
autostart guidance — with measured battery budget as a gate.

## User value
Outage log, plan warnings and quality alerts only become a true نگهبان when they work without
opening the app — but only if battery cost is negligible and the user opted in knowingly.

## Scope
- Foreground service (dataSync/connectedDevice type as appropriate, documented) with low-importance
  persistent notification (plan remaining + status, tap opens app), start/stop from settings +
  onboarding-education reuse, boot receiver if user enabled.
- Sampling policy in Rust: adaptive intervals (screen on/off, charging, network type), event-driven
  where possible (NetworkCallback), probe budget caps, Doze/App-Standby compliance; policy pure +
  tested.
- Integrations: outage recorder (16) becomes measured 24/7, plan warnings (12) timely, quality-drop
  alerts optional with thresholds, daily summary notification optional.
- OEM guidance: Xiaomi/Samsung/Huawei autostart/battery exemption education cards with deep-
  links/fallbacks; detect service killed and explain on next open honestly.
- Battery accounting: self-measured wake time/probe counts shown in settings ('مصرف باتری نگهبان:
  ناچیز — جزئیات').

## Non-scope (explicitly not this stage)
- No location tracking, no traffic interception/VPN service, no wake-lock abuse.
- Off by default; opt-in only with education.

## Prerequisites
Stages 12, 16 green (warnings, outage log). Android 14+ FGS type/permission requirements researched
and documented.

## Skills and tools to read/use
- `skills/notifications-widgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Foreground service + WorkManager fallback, Rust sampling policy + tests, battery stats via dumpsys in manual QA notes (CI: policy tests).

## Implementation tasks (in order, small steps)
1. Sampling policy engine in Rust: inputs (screen, charging, transport, last events), outputs (next
   check delay, probe budget); property tests: budget caps never exceeded, quiet hours respected.
2. Service implementation: lifecycle, notification, boot receiver, stop conditions, process-death
   restart behaviour, Android version FGS rules.
3. Wire outage/plan/quality integrations through same Rust logic as foreground paths (no duplicate
   rules).
4. Settings UI: guardian toggle with education, sampling mode (کم‌مصرف/معمولی), quiet hours, battery
   self-report, OEM guidance cards.
5. Kill-detection: heartbeat timestamp, on-open gap explanation + guidance if OEM killed service.

## Files/modules likely touched
- core/crates/nn-core/src/monitor_policy.rs
- android/.../service/{GuardianService,BootReceiver}.kt, ui/settings guardian section, strings
  fa/en/ru

## UX details
- Opt-in education honest: what it watches, battery cost, persistent notification why, how to stop;
  toggle big and reversible.
- Persistent notification quiet and useful (remaining plan + status), never ads/tips spam.
- Killed-by-OEM state explains kindly with fix steps, no blame.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Android 14+ FGS restrictions/timeouts: compliant type, graceful degradation to WorkManager with
  honest copy.
- Battery saver/Doze: sampling stretches, alerts delayed labelled.
- User force-stops app: service stays off until manual open (Android rule), explained.
- Dual-SIM/plan change while running: policy reloads without restart loop.

## Tests to add
- Rust: policy budget/quiet-hours properties, interval adaptation sequences.
- Kotlin: service lifecycle with fakes, notification content snapshots, boot receiver logic.
- Screenshots: guardian settings, education, OEM guidance fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Policy property tests green; manifest FGS declarations lint green; battery budget documented
  (<0.5%/day target, measurement method in PROGRESS).
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + settings screenshots + policy/budget summary in PROGRESS; manual battery observation
noted honestly if device available, otherwise labelled unverified-on-device.

## PROGRESS.md entry
Update the stage 21 row to: `| 21 Background monitor service, battery-safe | done | <short SHA> | green <run URL or id> | Battery-safe guardian service + OEM guidance complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- OEM killers making guardian unreliable: guidance + kill detection + WorkManager fallback; never
  promise what OEM prevents.
- Play policy FGS scrutiny: correct type, prominent disclosure, opt-in; documented for stage 31.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
