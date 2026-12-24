# Stage 05 — Live connection state engine (operator, RAT, signal)

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
A live, battery-cheap connection-state engine: current transport (Wi-Fi/mobile/none), operator name,
RAT (2G/3G/4G/5G), signal level, metered/roaming/VPN/captive-portal flags, streamed as a single
state flow every screen consumes, with a beautiful live status hero on home.

## User value
The 3-second promise starts here: open the app and instantly see 'ایرانسل، 4G، سیگنال خوب' or
'وای‌فای خانه، متصل' — before tapping anything, the user knows where they stand.

## Scope
- Kotlin platform layer: ConnectivityManager NetworkCallback, TelephonyManager (operator, RAT,
  signal strength where permitted), WifiManager (SSID/signal permission-aware), subscription info
  for dual-SIM (default data SIM identified).
- Rust-side state model + smoothing: raw platform events normalized into ConnectionState (transport,
  operator, rat, signalDbm/level, metered, roaming, vpn, captivePortal, validated) with hysteresis
  so signal bars do not flicker; pure reducer in nn-core, unit-tested with event sequences.
- Home hero: live status card with animated signal bars/ring, operator + RAT chip, plain quality
  word (عالی/خوب/متوسط/ضعیف/بدون اتصال), updates animated (count/level transitions), tap opens
  signal/Wi-Fi detail placeholders (stages 14-15).
- Callback lifecycle: register/unregister with UI visibility, no wake-locks, no polling; background
  monitor is stage 21.

## Non-scope (explicitly not this stage)
- No speed/ping measurement (06-08), no deep band/cell detail (15), no Wi-Fi neighbour scan (14).
- No location permission ask here; SSID shown only if already permitted, otherwise honest 'نام
  وای‌فای بدون اجازه مکان نمایش داده نمی‌شود' state.

## Prerequisites
Stages 01-04 green. Permission education component exists for any new ask (prefer none in this
stage).

## Skills and tools to read/use
- `skills/signal-analysis/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/wifi-analysis/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: ConnectivityManager/TelephonyManager APIs, Kotlin Flow, Rust reducer + proptest, screenshot tests with fake states.

## Implementation tasks (in order, small steps)
1. Define ConnectionState + event types in Rust (nn-core) with reducer + hysteresis (signal level
   changes require sustained crossing, e.g. 2 samples or 3s) and plain-quality mapping thresholds
   documented from docs/03.
2. Kotlin collectors: NetworkCallback (capabilities: transport, metered, VPN, captive portal,
   validated), TelephonyCallback/legacy listener by API level, Wi-Fi info; map to Rust events in
   batches, expose StateFlow<ConnectionState>.
3. Dual-SIM: identify default-data subscription, show its operator; if ambiguous, show both quietly
   in detail, never guess wrong on hero.
4. Home hero UI: animated bars, operator/RAT chips, quality word, transport icon; states for
   airplane/no-SIM/no-service/captive-portal/VPN each designed with icon+text+next step.
5. Fake-state harness for screenshots/tests: every state renderable without a real radio.
6. Battery discipline: callbacks only while UI visible; verify no wakelock, no polling loops in code
   review checklist.

## Files/modules likely touched
- core/crates/nn-core/src/connection.rs (state, reducer, quality bands)
- android/.../platform/ConnectionMonitor.kt, ui/home/ConnectionHero.kt
- strings fa/en/ru for operators/RAT/quality/states, screenshot tests

## UX details
- Hero answers in one glance: big quality word, operator + 4G/5G chip, animated bars; technical dBm
  hidden until tap (progressive disclosure).
- State changes animate (bars grow/shrink with spring, chip crossfades); airplane mode is calm and
  clear (حالت پرواز روشن است), never an error-red alarm.
- VPN active shown as neutral info chip (VPN روشن است — نتایج تست ممکن است متفاوت باشد), preparing
  honest measurement later.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Airplane mode, no SIM, SIM locked, no service, emergency-only: distinct states, distinct plain
  text.
- Captive portal (hotel/café Wi-Fi): 'به وای‌فای وصلی ولی اینترنت ندارد — صفحه ورود؟' with guidance.
- Rapid transport flapping (Wi-Fi/mobile handover): reducer debounces, hero does not strobe.
- Permission revoked for phone state: degrade to transport-only state with education card, no crash.

## Tests to add
- Rust: reducer sequences (flap, handover, airplane toggle) + hysteresis property tests.
- Kotlin unit: capability-flag mapping (VPN/metered/captive) from fakes.
- Screenshots: every hero state fa/en light/dark.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Fake-state screenshot matrix for all connection states; no polling/wakelock lint or code-search
  check in CI.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + hero screenshots for connected/airplane/captive/VPN states; PROGRESS notes thresholds
source (docs/03).

## PROGRESS.md entry
Update the stage 05 row to: `| 05 Live connection state engine (operator, RAT, signal) | done | <short SHA> | green <run URL or id> | Live connection hero + Rust reducer; state screenshots green |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- OEM TelephonyManager quirks (wrong RAT/operator strings): normalize known operator names (همراه
  اول/ایرانسل/رایتل/شاتل موبایل) with fallback to raw name, never blank.
- Signal APIs differing by API level: feature-detect, label unavailable honestly.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
