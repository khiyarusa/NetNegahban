# Stage 32 — Beta hardening, crash-free, ANR watch

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Beta hardening: local crash/ANR capture with user-shared reports (no tracking SDK), defensive fixes
for top risk areas (FFI, service, widgets, migrations), soak/stress tests, and a beta feedback
channel documented.

## User value
First real users on diverse Iranian phones/OEMs will find what CI cannot. Crash-free stability with
privacy-respecting diagnostics protects the launch reputation.

## Scope
- Local crash handler: stack trace + app/device context (no identifiers) stored on device, next-
  launch prompt to share via export/share sheet, user can delete; ANR watchdog lite (main-thread
  stall detection, local log).
- Stress/soak tests: repeated speed tests, long ping session, guardian 24h policy simulation, huge
  history queries, rotation/process-death fuzz on main flows.
- Defensive audit: FFI error paths, service lifecycle, widget updates, migration fallbacks,
  permission revocation mid-flow — fix with regression tests.
- Beta distribution notes: GitHub pre-release channel, feedback template fa/en (device, Android,
  operator, what happened), triage procedure in docs.

## Non-scope (explicitly not this stage)
- No Firebase/Crashlytics or any tracking SDK (privacy law); local + user-shared only.
- No feature additions; hardening only.

## Prerequisites
Stage 31 pipeline green (beta builds distributable).

## Skills and tools to read/use
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Local crash capture, stress test harness in CI, emulator soak jobs (time-boxed).

## Implementation tasks (in order, small steps)
1. Crash/ANR local capture + share/delete UI + privacy copy; test with forced crash in debug.
2. Stress suites in CI (time-boxed): measurement loops vs fixture, history scale, guardian policy
   simulation 30 days fast-forward.
3. Risk-area audit checklist executed; fixes landed each with regression test, listed in PROGRESS.
4. Beta feedback template + triage doc; pre-release published via stage 31 pipeline.

## Files/modules likely touched
- android/.../crash/LocalCrashHandler.kt, ui/crash share prompt
- stress tests core/android, docs beta section, strings fa/en/ru

## UX details
- Crash prompt kind and honest: 'برنامه یه بار بسته شد؛ گزارشش فقط روی گوشی توئه، اگه دوست داشتی
  بفرستش' with view/delete/send choices.
- No crash loop: safe-mode start after repeated crashes (guardian off, home only) with explanation.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Crash during crash handling: minimal handler, file-based, no recursion.
- Report contains no SSID/IP/identifiers: scrub test.
- ANR watchdog false positives on weak phones: conservative threshold, log only.

## Tests to add
- Forced-crash flow test; scrub test; stress suites green within time box; safe-mode test.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Stress/soak jobs green; crash-report privacy test green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + beta pre-release link + hardening fix list in PROGRESS.

## PROGRESS.md entry
Update the stage 32 row to: `| 32 Beta hardening, crash-free, ANR watch | done | <short SHA> | green <run URL or id> | Beta hardening + local crash capture complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Low beta feedback volume: template + in-app share prompt lower friction; do not add tracking to
  compensate.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
