# Skill: wifi-analysis

Wi-Fi analysis: scan throttling honesty, channel congestion scoring (overlap-aware), neighbour
grouping, band advice, walk-test meter, router guidance — neighbour data stays on device.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Wi-Fi screen, congestion/recommendation logic, walk-test changes.
- Location-permission flow for scan results.

## Inputs to read first
- docs/10 section 6, skills/privacy-offline, skills/error-states.

## Workflow
1. Feature-detect WifiManager capabilities per API level; respect scan throttling, cache last scan
   with age label, honest cooldown on refresh.
2. Permission education where location required; denied mode shows current connection only with
   explanation.
3. Congestion scoring in Rust: 2.4GHz overlap (1/6/11), 5GHz width-aware, signal-weighted
   interference, recommendation + reasoning + confidence.
4. UI: current hero, channel graph own-network marked, neighbours grouped (dual-band same SSID),
   security labels plain (WPA3/WPA2/open calm warning).
5. Walk-test: huge number, word+colour, optional sound/vibration, screen-awake, peak marker.
6. Privacy: neighbour SSID/BSSID on-device only, excluded from history/export.

## Checklist (before claiming done)
- [ ] Throttled/empty scan distinguished from no networks.
- [ ] Hidden SSIDs labelled, never guessed; 5GHz absence explained as device limit.
- [ ] Recommendation shows reasoning + re-test loop, not bare command.
- [ ] Export/history privacy test excludes neighbour identifiers.

## Pitfalls (known traps in this domain)
- Fake-refreshing scan results Android throttled, presenting stale as live.
- Recommending channel from count alone ignoring signal strength/overlap.
- Storing neighbour BSSIDs in history/export (privacy breach).

## Verification
- Scoring synthetic-set tests green; Wi-Fi screenshots fixtures fa/en.
- Denied/throttled states screenshot-verified.

## Lessons learned

2026-12-24 (stage 05): Wi-Fi transport/capability flags (metered, VPN, captive portal, validated) map purely in ConnectionEventMapper and feed Rust reducer; SSID is never read here (location permission stays untouched until stage 14).

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.
