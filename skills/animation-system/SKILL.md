# Skill: animation-system

The lively layer: springs, micro-interactions on every interactive element, screen transitions,
count-ups, gauge/ring morphs, skeletons — purposeful, capped durations, reduced-motion and weak-
phone variants always.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Adding/changing any interactive component, transition, loading or state-change animation.
- Motion-token changes; jank or reduced-motion defects.

## Inputs to read first
- docs/02-ui-ux-design-system.md, Motion tokens in ui/theme.
- skills/compose-ui, skills/accessibility-rtl, skills/performance-budgets.

## Workflow
1. Pick motion from tokens: micro <=200ms, transitions <=350ms, springs with documented
   stiffness/damping; no raw durations in feature code.
2. Every button/card/chip/toggle/tab: press scale/spring + ripple, focus ring, disabled/loading
   states; interruptible, rapid taps never queue.
3. State changes animate meaning: count-up numbers, morph bars/rings/gauges, tick-in checklists,
   gentle success draw; error shake-lite only, never aggressive.
4. Screen transitions by relationship (shared-axis/fade-through); hero continuity for plan
   ring/gauge where meaningful.
5. Reduced motion: fade/instant alternatives via token override; confetti/stagger/blur off; test in
   reduced mode.
6. Weak-phone mode: stagger/blur/shadow trimmed, core feedback kept.
7. Freeze animations in screenshot tests via token override; frame-test key flows.

## Checklist (before claiming done)
- [ ] No raw duration/easing outside Motion tokens (lint/grep clean).
- [ ] Press feedback perceived <100ms; nothing delays the task.
- [ ] Reduced-motion variant exists and is screenshot/UI tested.
- [ ] Weak-phone variant defined; 60fps frame budget on key flows.
- [ ] Animation communicates state/affordance; decorative-only motion removed.

## Pitfalls (known traps in this domain)
- Animation as decoration that slows beginners or hides state change.
- Wobble-heavy springs feeling cheap; settle cleanly.
- Layout-thrash animations (animating size/padding of large trees) causing jank.
- Forgetting focus/hover states for keyboard/large-screen users.
- Screenshot tests capturing mid-animation frames -> flaky diffs; freeze via tokens.

## Verification
- Component state screenshots (rest/pressed/focus/disabled/loading) green.
- Reduced-motion screenshot set green; frame-timing within budget.
- Manual artifact review: motion feels alive, not busy.

## Lessons learned

2026-12-24 (stage 02): gate all motion behind `LocalMotionEnabled`; screenshot tests set `motionEnabled = false` so captured frames are deterministic and never wait on infinite transitions.
2026-12-24 (stage 04): welcome ring and slide transitions stay behind the same motion token; reduced-motion tests capture the static frame without hanging.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 06): gauge needle and live graph animate from real progress snapshots only; frozen frames captured with motion off, no looping fake activity.

2026-12-24 (stage 07): Upload phase reuses Motion tokens and live graph; frozen screenshots verify state without waiting on progress ticks.

2026-12-24 (stage 08): Live ping graph draws only real probe samples into ring buffer; frozen screenshot states cover running/result/all-lost without looping fake activity.

2026-12-24 (stage 11): Plan ring arc animates fraction via Motion token; reduced-motion uses tween(0) and screenshots freeze motion.

2026-12-24 (stage 25): Added in-app reduce-motion preference honoured with system animator scale (theme motionEnabled = systemMotion && !reduceMotion); replaced raw 180/9000/spring literals with NnMotion.GAUGE_MS/WELCOME_RING_MS/PRESS_*/LEVEL_* tokens and added check-motion.sh CI gate rejecting raw tween/spring literals; gauge color transition now motion-gated.

2026-12-24 (stage 26): Completed component library states (primary/secondary/ghost/loading/disabled buttons, selected/normal chips, card) with 48dp+ targets and pressScale; loading button blocks duplicate taps (disabled while loading) and shows spinner; weak-phone mode (ActivityManager.isLowRamDevice) disables hero pulse/stagger/welcome-ring motion while preserving feedback; frame-budget gate waived honestly in PROGRESS (no emulator Macrobenchmark in CI; proxy = frozen-frame screenshots + motion token gate + 4.70MB APK), measurement deferred stage 28.

2026-12-24 (stage 37): Reduced-motion tour re-verified (animations instant while press/state feedback remains); no new infinite animations in help/about/crash/safe-mode; check-motion.sh gate green.
