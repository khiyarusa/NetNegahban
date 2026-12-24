# Stage 25 — Accessibility, reduced motion, large text

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Accessibility as a release gate: TalkBack-complete flows, reduced-motion mode honoured everywhere,
large-text (up to 2x) layouts without clipping, contrast AA+, focus order RTL-correct, touch targets
>=48dp — audited screen by screen.

## User value
A guardian for everyone in the family, including grandparents with large fonts and blind users with
TalkBack. Accessibility here is not compliance; it is the beginner-brain rule applied honestly.

## Scope
- Audit + fix all screens to date: content descriptions (fa/en/ru), roles/headings, focus order,
  live-region announcements for test progress/results, chart summaries, gauge values as text.
- Reduced motion: system animator-scale + in-app toggle; every animation has fade/instant
  alternative via Motion tokens; confetti-lite disabled; verified by screenshot/UI tests in reduced
  mode.
- Large text: layouts survive 1.3x/2.0x font scale (scroll where needed, no clipped main actions),
  screenshot matrix extended.
- Contrast + colour-blind safety: status icon+text everywhere, palette pairs AA-verified by computed
  test, deuteranopia simulation review of charts/gauges.

## Non-scope (explicitly not this stage)
- No new features; fixes + settings toggles (motion, text size shortcut) only.
- Final audit stage 37 re-verifies after polish stages.

## Prerequisites
Stages 02-24 screens exist. Accessibility checklist from skills/accessibility-rtl.

## Skills and tools to read/use
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/screenshot-qa/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Compose semantics tests, Accessibility Scanner guidance, screenshot matrix font scales, contrast computation tests.

## Implementation tasks (in order, small steps)
1. Screen-by-screen semantics audit with checklist; fix descriptions/order/roles; add semantics
   tests for main flows (home->speed->result, usage, diagnosis).
2. Motion token enforcement: grep/lint for direct animation calls bypassing tokens; reduced-motion
   variants + tests.
3. Large-text screenshot matrix 1.3x/2.0x for main screens; fix clipping/overflow.
4. Contrast test suite over token pairs; chart/gauge colour-blind review with simulation
   screenshots.
5. Settings: motion toggle, text-size guidance, TalkBack tips link.

## Files/modules likely touched
- ui/** semantics fixes, ui/theme/Motion.kt enforcement, ui/settings accessibility section
- screenshot tests matrix, strings for descriptions fa/en/ru

## UX details
- TalkBack user hears the same story sighted user sees: verdict first, numbers, then detail;
  progress announced without chatter.
- Reduced motion still feels designed (fades, instant values), not broken.
- Large text keeps spaciousness; main choices remain one-thumb reachable.

## Edge cases (each needs a designed state, never a crash or blank screen)
- RTL focus order mirrors visual order; charts announce summary not every point.
- Live regions during speed test throttled (phase changes + result, not every sample).
- 2x font + small screen + fa long strings combined screenshot case.

## Tests to add
- Semantics/UI tests main flows; reduced-motion screenshot set; font-scale matrix.
- Contrast computed tests; touch-target size test over main screens.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- Accessibility test suite green; font-scale screenshots uploaded.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + matrix screenshots + audit checklist summary in PROGRESS.

## PROGRESS.md entry
Update the stage 25 row to: `| 25 Accessibility, reduced motion, large text | done | <short SHA> | green <run URL or id> | Accessibility pass: TalkBack/motion/large-text complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Screenshot matrix explosion: curate main screens x scales, full matrix nightly/manual if CI time
  grows.
- Description strings drifting from UI: same resource files, review in stage 37.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
