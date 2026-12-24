# Stage 34 — Final QA, store listing assets

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Final QA sweep against the vision: full-flow manual-test script executed via CI/emulator +
documented device checklist, store listing assets (icon, feature graphic, screenshots fa/en,
descriptions fa/en/ru), and a go/no-go defect list burned down.

## User value
Launch quality is decided by the last sweep: every golden rule checked on the real artifact —
spacious, lively, Persian-perfect, honest, light — before 1.0.0 is tagged.

## Scope
- QA script: first-run onboarding, three home choices end-to-end, plan setup + warning, diagnosis,
  widgets/tile, guardian opt-in, export/import, wipe, help — each with expected result; executed on
  emulator matrix, device checklist documented for owner/beta phones.
- Golden-rules audit: max 3 choices, animation/reduced-motion, fa RTL/en/ru completeness, honest
  labels, offline behaviour (airplane-mode full tour), budgets re-measured.
- Store assets: adaptive icon final, feature graphic, screenshot set fa (primary) + en from seeded
  realistic data, short/full descriptions fa/en/ru, data-safety answers from stage 24 inventory,
  category/keywords.
- Defect burn-down: P0/P1 fixed with regression tests; P2 listed as known limitations or v2 backlog
  (stage 36).

## Non-scope (explicitly not this stage)
- No new features; fixes + assets only. Scope creep here delays launch.
- No store submission (owner), assets ready to submit.

## Prerequisites
Stages 25-33 green. Seeded demo data fixture for screenshots (realistic, labelled demo in QA only,
never shipped as fake user data).

## Skills and tools to read/use
- `skills/screenshot-qa/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/release-packaging/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Emulator matrix, screenshot generation from fixtures, asset export sizes per store spec.

## Implementation tasks (in order, small steps)
1. Write + execute QA script; record pass/fail per flow in PROGRESS-linked QA report doc.
2. Golden-rules audit checklist signed off item by item with evidence links (screenshots, budget
   numbers).
3. Produce store assets + descriptions; verify text claims against capability (no exaggeration).
4. Fix P0/P1 defects; re-run affected suites; freeze string/feature changes after this stage except
   fixes.

## Files/modules likely touched
- docs/qa/final-qa-report.md, store/ assets + descriptions fa/en/ru
- defect fix files + regression tests

## UX details
- Screenshots show real spacious UI with Persian data; descriptions plain and honest, no 'fastest
  booster' claims.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Airplane-mode full tour: every screen designed state, no crash/blank.
- Fresh install vs upgrade-with-data both QA'd.

## Tests to add
- QA script results recorded; full CI matrix green after fixes; asset dimension/format checks.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- P0/P1 zero open; golden-rules audit complete; assets validated.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
QA report + asset list + CI green SHA in PROGRESS; go/no-go recommendation stated plainly.

## PROGRESS.md entry
Update the stage 34 row to: `| 34 Final QA, store listing assets | done | <short SHA> | green <run URL or id> | Final QA + store assets; P0/P1 zero |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Last-minute feature temptation: freeze enforced; ideas to stage 36 backlog.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
