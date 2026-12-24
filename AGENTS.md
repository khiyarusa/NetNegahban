# AGENTS.md — NetNegahban building rules (MANDATORY)

You are the building agent. Muse supervises and writes docs only; you write all code.

## Golden rules (lessons from Amin's previous projects — violating these = failure)
1. Beginner brain must never hang: home screen max 3 main choices, spacious, tidy, generous breathing room, never a crowded wall of detail. Advanced detail hidden until needed (progressive disclosure).
2. Lively animated UI everywhere: every button/panel/transition/hover/press/focus/loading/state change has purposeful animation/micro-interaction. Respect reduced-motion fully.
3. Beautiful modern professional design system; never dead, old, dry, or cluttered.
4. Extremely optimized and light for weak phones: startup, RAM, CPU, battery budgets are acceptance gates, not wishes.
5. Persian is the main language (fa, RTL correct). English and Russian complete. Persian numerals option.
6. Honest numbers only: never inflate counts, never stub features, never fake measurements. If a metric cannot be measured on a device, say so in plain Persian.
7. A stage is done ONLY with: pushed commit + green CI on that commit + PROGRESS.md evidence. Your own claim is worthless.
8. Fix red CI first, before any new stage. Read the real failure log. Never weaken tests/thresholds silently.
9. Small steps, short reasoning. If stuck circling a bug >20 min: note it in PROGRESS.md, park it, move on.
10. Heavy builds/tests on GitHub Actions only; the build server is weak (2GB RAM).
11. Offline-first and private: no tracking, no analytics SDKs, no account, no cloud. Data stays on device. Network use only for explicit tests the user starts (speed/ping/DNS) and clearly labelled.
12. Creator credit discreet only: "Amin · Telegram @mozrd" at the very end of About. Nowhere else, never showy.
13. Never wait for approval except real blockers (secret/account/irreversible/direction change).
14. Think High. Commit+push every stage separately.

## Definition of done (every stage)
- Code + tests + docs updated; CI green; PROGRESS.md row with commit SHA and evidence; screenshots for UI stages in CI artifacts.
