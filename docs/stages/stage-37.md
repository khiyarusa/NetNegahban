# Stage 37 — Accessibility audit final

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Independent final accessibility audit of the released app: TalkBack full flows, reduced motion, 2x
text, contrast, touch targets, RTL focus — defects fixed in a patch-ready commit or listed with
severity for 1.0.1.

## User value
Verifies stage 25 promises survived polish/QA/release changes; accessibility regressions are silent
for sighted developers and total for affected users.

## Scope
- Audit script: onboarding, home, speed test, usage/plan, diagnosis, settings, help with TalkBack
  semantics tests + manual checklist; reduced-motion tour; 2x font tour; contrast re-computation;
  target-size scan.
- Fix defects found (semantics, order, labels, clipping) with regression tests; update help
  accessibility notes if behaviour changed.
- Audit report doc with per-flow verdict and remaining known issues severity-ranked.

## Non-scope (explicitly not this stage)
- No redesign; targeted fixes only.
- No new accessibility features beyond fixing audit findings (v2 backlog for enhancements).

## Prerequisites
Stage 35 released (audit the real 1.0.0 artifact + current main).

## Skills and tools to read/use
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/screenshot-qa/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Compose semantics tests, screenshot matrix font/motion variants, contrast tests.

## Implementation tasks (in order, small steps)
1. Execute audit script; record findings with severity + screen + locale.
2. Fix P0/P1 accessibility defects with tests; re-run matrix.
3. Publish audit report; update PROGRESS with verdict + fixes or 1.0.1 list.

## Files/modules likely touched
- docs/qa/accessibility-audit.md, ui/** fixes, screenshot/semantics tests

## UX details
- Fixes preserve visual design; TalkBack story matches visual story in fa first.

## Edge cases (each needs a designed state, never a crash or blank screen)
- fa TalkBack pronunciation of technical terms: content descriptions use plain words where needed.

## Tests to add
- Semantics suite + font/motion matrix green after fixes.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- Audit P0/P1 zero or explicitly scheduled 1.0.1 with Amin visibility in PROGRESS.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
Audit report + CI green SHA in PROGRESS.

## PROGRESS.md entry
Update the stage 37 row to: `| 37 Accessibility audit final | done | <short SHA> | green <run URL or id> | Final accessibility audit complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Manual TalkBack gaps in CI: semantics tests + checklist honesty about what was device-verified vs
  inferred.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
