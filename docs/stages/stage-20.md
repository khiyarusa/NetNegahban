# Stage 20 — Call/streaming readiness scores

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Readiness scores for video calls and streaming (SD/HD/4K) computed from measured
download/upload/ping/jitter/loss with published thresholds, component breakdowns, and plain verdicts
— reusing the score framework from gaming mode.

## User value
'برای کلاس آنلاین/تماس تصویری/فیلم 4K اینترنتام می‌رسه؟' is a daily family question. A readiness
answer from real measurements, with the limiting factor named, prevents buffering surprises.

## Scope
- Rust readiness models: video call (upload+download+jitter+loss), streaming tiers (sustained
  download with headroom factor), browsing responsiveness (ping+DNS); thresholds documented with
  sources/rationale in docs/03; each score returns limiting factor.
- Inputs from latest speed/ping/DNS results or fresh quick check (disclosed data use); staleness
  labelled ('بر اساس تست ۲ ساعت پیش روی وای‌فای').
- UI: readiness cards (تماس تصویری، فیلم HD، فیلم 4K، وب‌گردی) with animated gauges, verdict +
  limiting factor sentence, tap for component detail and 'تست تازه بگیر'.
- History: readiness snapshots saved with source test ids.

## Non-scope (explicitly not this stage)
- No actual call/stream simulation traffic beyond existing tests; no codec/server claims.
- No single overall score; per-use only (honesty rule).

## Prerequisites
Stages 07-09, 19 green (measurements + score framework).

## Skills and tools to read/use
- `skills/measurement-engines/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/diagnosis-rules/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Rust threshold models + boundary tests, screenshot fixtures per verdict band.

## Implementation tasks (in order, small steps)
1. Implement readiness functions in nn-stats with limiting-factor logic; boundary/property tests
   (more bandwidth never lowers streaming tier).
2. Freshness/context labelling logic: source test age, transport match warning if network changed
   since test.
3. UI cards + detail sheets + quick-check flow reusing speed/ping engines with low-data mode
   default.
4. Docs/03 thresholds table with rationale (bitrates per tier, headroom, jitter/loss limits for
   calls).

## Files/modules likely touched
- core/crates/nn-stats/src/readiness.rs
- ui/readiness/{ReadinessScreen,ReadinessCard}.kt, strings fa/en/ru, docs/03 update

## UX details
- Cards answer yes/borderline/no with icon+word+limiting factor ('برای 4K نزدیکی، ولی آپلودت برای
  تماس تصویری کمه').
- Stale data visibly stale; fresh test one tap, data cost disclosed.
- Gauges animate to value; reduced-motion instant.

## Edge cases (each needs a designed state, never a crash or blank screen)
- No test yet: cards show 'اول تست بگیر' empty state, never guessed scores.
- Network changed since source test (Wi-Fi->mobile): warning + retest prompt.
- Borderline values: 'مرزی' verdict with what would tip it, no false certainty.

## Tests to add
- Rust: threshold boundaries, limiting-factor selection, monotonicity.
- Screenshots: ready/borderline/not-ready/empty/stale fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Boundary tests green; docs thresholds table present (CI docs check).
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + readiness screenshots + thresholds citation in PROGRESS.

## PROGRESS.md entry
Update the stage 20 row to: `| 20 Call/streaming readiness scores | done | <short SHA> | green <run URL or id> | Call/streaming readiness with limiting factors complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Thresholds vs real services vary: publish assumptions, label estimate, show raw inputs.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
