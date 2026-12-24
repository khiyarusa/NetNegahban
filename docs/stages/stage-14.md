# Stage 14 — Wi-Fi analysis: channels, signal, neighbours

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Wi-Fi analysis a beginner can act on: current connection quality, neighbour networks grouped by
channel with congestion graph (2.4/5GHz), best-channel recommendation, band advice, and a live walk-
test meter for finding the best spot — permission-honest on every Android version.

## User value
Half of 'internet is slow' in Iranian homes is a congested channel 6 or a router behind a wall.
Showing 'کانال ۱۱ خلوت‌تره' and a walk-test meter fixes it without buying anything.

## Scope
- Kotlin Wi-Fi layer: WifiManager scan (throttling-aware: Android limits scans, UI honest about
  refresh), current connection (SSID/BSSID/signal/link speed/frequency permission-aware),
  capabilities per API level.
- Rust analysis: channel congestion scoring (overlap-aware for 2.4GHz 1/6/11, 5GHz width-aware),
  best channel/band recommendation with reasoning, signal quality bands; pure + tested on synthetic
  neighbour sets.
- UI: current Wi-Fi hero, channel congestion graph (animated bars per channel, own network
  highlighted), neighbour list (signal, band, security type), recommendation card, walk-test live
  meter (big number, sound/vibration optional, screen-awake).
- Router guidance sheet: placement tips, 2.4 vs 5GHz plain explanation, how to change channel
  (generic steps, no router login, no credentials).

## Non-scope (explicitly not this stage)
- No router admin login/automation, no Wi-Fi password handling, no deauth/attack features ever.
- Location permission only if Android requires for scan results; education first, degrade honestly.

## Prerequisites
Stages 04-05 green (permission education, connection state).

## Skills and tools to read/use
- `skills/wifi-analysis/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: WifiManager/WifiScanner APIs by level, Rust congestion scoring + proptest, fake scan fixtures for screenshots.

## Implementation tasks (in order, small steps)
1. Scan manager respecting Android throttling (foreground limits), cache last scan with age label
   ('آخرین اسکن ۲ دقیقه پیش'), manual refresh with honest cooldown message.
2. Congestion scoring in Rust: overlap weights, signal-weighted interference, recommendation +
   confidence; synthetic tests (crowded ch6, empty ch11, 5GHz wide channels).
3. UI: hero, congestion graph, neighbour list grouped/sorted, recommendation reasoning, walk-test
   meter with haptics/sound toggles and big readable number at arm's length.
4. Permission flows: location education where required; denied state shows current-connection-only
   mode with explanation.
5. Security labels plain: WPA3/WPA2/open with calm warning for open networks (icon+text).

## Files/modules likely touched
- android/.../platform/WifiRepository.kt, ui/wifi/{WifiScreen,ChannelGraph,WalkTest}.kt
- core/crates/nn-core/src/wifi.rs (scoring), strings fa/en/ru

## UX details
- Congestion graph instantly readable: tall crowded bars vs short empty ones, 'شبکه تو' marker,
  recommended channel highlighted with star+text.
- Walk-test designed for walking: huge signal number, colour+word, optional beep/vibration rate,
  keeps screen on, one-tap stop.
- Neighbour SSIDs are other people's data: shown on-device only, never stored in history/export by
  default (privacy note).

## Edge cases (each needs a designed state, never a crash or blank screen)
- Scan throttled/empty results (location off): designed state distinguishing 'اسکن محدود شده' from
  'شبکه‌ای نیست'.
- Hidden SSID neighbours: shown as 'شبکه مخفی' with channel/signal, no guessing.
- 5GHz unavailable on old phone: band section explains device limit honestly.
- Dual-band same SSID: grouped with band chips, recommendation considers both.

## Tests to add
- Rust: congestion scoring/recommendation on synthetic sets, overlap math properties.
- Kotlin: scan-result mapping, throttle state handling with fakes.
- Screenshots: hero+graph, neighbour list, walk-test, denied/throttled states fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Scoring tests green; screenshot matrix with fixtures green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + Wi-Fi screenshots + scoring examples in PROGRESS.

## PROGRESS.md entry
Update the stage 14 row to: `| 14 Wi-Fi analysis: channels, signal, neighbours | done | <short SHA> | green <run URL or id> | Wi-Fi channels/neighbours/walk-test complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- OEM scan behaviour variance: feature-detect, label limits, never fake neighbours.
- Recommendation overconfidence: show reasoning + 'امتحانش کن و دوباره تست بگیر' loop.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
