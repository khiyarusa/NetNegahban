# Stage 27 — Spacious UI polish, empty states, skeletons

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Visual polish pass over every screen: spacing rhythm, hierarchy, icon consistency, delightful
empty/loading/error states with shimmer skeletons, illustration style unified — the difference
between functional and beautiful.

## User value
Users judge trust by polish. Spacious, tidy, consistent screens with thoughtful empty states make
beginners feel guided instead of lost, and make Amin proud to share the app.

## Scope
- Screen-by-screen polish audit vs design system: margins, card padding, type hierarchy, icon set
  consistency (single style/weight), alignment RTL/LTR, dark-mode depth (not pure-black harshness).
- Empty states for every list/screen (history, usage, outages, neighbours, diagnosis healthy) with
  illustration/icon animation + one clear next action.
- Skeleton loading for usage/history/wifi/dns with shimmer (reduced-motion static), matching final
  layout to avoid jump.
- Error states unified component (icon, plain title, cause, retry/next step) applied everywhere;
  offline banner pattern.

## Non-scope (explicitly not this stage)
- No new features or navigation changes; polish within existing structure.
- No brand/logo redesign beyond consistency (store assets stage 34).

## Prerequisites
Stages 25-26 green (a11y + animation systems to polish within).

## Skills and tools to read/use
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/screenshot-qa/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Screenshot matrix review, design-token lint, icon audit.

## Implementation tasks (in order, small steps)
1. Polish checklist per screen; fix spacing/hierarchy/icon issues; record before/after screenshots
   in artifacts.
2. Empty/skeleton/error component completion + application audit (grep for bare
   CircularProgressIndicator/Text errors).
3. Dark-mode pass: surfaces, dividers, gauge/chart colours, skeleton shimmer contrast.
4. Illustration/icon consistency: single set, sizes, RTL mirroring rules applied.

## Files/modules likely touched
- ui/** polish, ui/components/{EmptyState,Skeleton,ErrorState}.kt
- screenshot tests expanded states matrix

## UX details
- Every screen breathes: whitespace is a feature; one hero, supporting detail quiet.
- Empty states teach and invite; skeletons promise the shape of coming content; errors explain and
  offer a way forward.
- Dark mode equally beautiful, not an afterthought.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Skeleton->content transition without layout jump (matched sizes).
- Error state with retry that actually retries the failed operation.
- Empty state at 2x font/small screen remains tidy.

## Tests to add
- Screenshot matrix: main screens x states (content/empty/loading/error) fa/en light/dark curated
  set.
- Lint: no bare progress indicators / raw error text in UI.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- State-matrix screenshots uploaded and reviewed; lint green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + before/after screenshot artifacts; polish checklist summary in PROGRESS.

## PROGRESS.md entry
Update the stage 27 row to: `| 27 Spacious UI polish, empty states, skeletons | done | <short SHA> | green <run URL or id> | Spacious polish + states complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Polish churn breaking a11y/tests: screenshot+semantics suites are the guard.
- Subjective taste loops: checklist + Amin review point noted, move on.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
