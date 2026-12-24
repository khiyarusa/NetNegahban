# Stage 26 — Animation system: every button micro-interactions

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
The lively layer completed systematically: every button, card, chip, toggle, tab, dialog, sheet,
list item and state change has purposeful micro-interaction
(press/hover/focus/loading/success/error) via shared components and Motion tokens, 60fps on weak
phones, reduced-motion safe.

## User value
Amin's taste law: alive, never dead/dry. Micro-interactions are how the app feels premium and how
beginners understand what is tappable and what just happened.

## Scope
- Component library completion: buttons (primary/secondary/ghost/icon), cards, chips, switches,
  sliders, tabs/bottom bar, dialogs/sheets, snackbars, progress/gauge/skeleton components — each
  with press scale/ripple/spring, focus ring, disabled/loading states.
- Screen transitions: shared-axis/fade-through per navigation relationship, hero element continuity
  where meaningful (plan ring, gauge), list item enter/stagger capped for weak phones.
- State-change animations: number count-ups, bar/ring morphs, check tick-ins, success check draw,
  error shake-lite (gentle, reduced-motion off), empty-state idle animation subtle.
- Performance: animation frame budget, no layout-thrash animations, weak-phone mode reduces
  stagger/blur; frame metrics in perf tests (stage 28).

## Non-scope (explicitly not this stage)
- No gratuitous animation delaying tasks; durations capped by Motion tokens (micro <=200ms,
  transitions <=350ms).
- No Lottie/heavy asset deps unless size-justified; Compose-native first.

## Prerequisites
Stages 02 (tokens), 25 (reduced motion) green; all main screens exist to apply components.

## Skills and tools to read/use
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Compose animation APIs, screenshot tests with frozen frames, frame-timing tests (Macrobenchmark in CI where feasible).

## Implementation tasks (in order, small steps)
1. Audit every interactive element against micro-interaction checklist; replace ad-hoc buttons/cards
   with library components.
2. Implement component states + previews; screenshot each state fa/en light/dark.
3. Navigation transitions per route pair; predictive-back support where API allows.
4. Count-up/morph utilities with reduced-motion + weak-phone variants; apply to gauges/rings/bars.
5. Frame-budget test on home/speed/diagnosis flows; fix jank sources (overdraw, recomposition)
   found.

## Files/modules likely touched
- ui/components/** (library), ui/theme/Motion.kt, navigation transitions
- screenshot tests component states, strings unchanged except a11y

## UX details
- Press feedback instant (<100ms perceived), springs settle without wobble excess; success moments
  delightful but brief.
- Focus visible for keyboard/switch users; hover states for large-screen/mouse.
- Nothing animates that does not communicate state or affordance.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Reduced motion: all above degrade to fades/instant, tested.
- Weak-phone mode: stagger/blur off, core feedback kept.
- Rapid repeated taps: animations interruptible, no queue buildup, actions debounced where needed.

## Tests to add
- Component state screenshots; animation-token lint (no raw durations).
- Frame timing on key flows within budget; UI tests still green with animations on/off.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- Component screenshot matrix green; frame-budget check green or waived with numbers in PROGRESS.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + component screenshots + frame numbers in PROGRESS.

## PROGRESS.md entry
Update the stage 26 row to: `| 26 Animation system: every button micro-interactions | done | <short SHA> | green <run URL or id> | Animation system complete across components |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Animation causing jank on weak phones: budgets + weak-phone mode + frame tests.
- Inconsistency creep: library-only rule enforced by lint/review.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
