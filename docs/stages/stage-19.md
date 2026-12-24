# Stage 19 — Gaming mode: ping stability score

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Gaming mode: a focused stability session (continuous ping to chosen target with spike/loss
tracking), an explainable gaming score from ping+jitter+loss+spikes, session history, and plain
verdicts per game sensitivity — no fake 'game booster'.

## User value
Iranian gamers ask one question: 'پینگم برای بازی خوبه؟' A stability score with visible spikes and
honest verdict (برای FPS رقابتی سخته، برای بازی معمولی اوکیه) answers it better than any single ping
number.

## Scope
- Rust gaming score: weighted function of median ping, jitter, loss, spike rate/magnitude;
  thresholds documented; score 0-100 with band words, component breakdown always shown (never bare
  score).
- Session engine: reuse ping probes (stage 08) in timed session (1/5/15 min), live graph with spike
  markers, session stats, background-safe stop, data/battery disclosure.
- UI: gaming screen (target presets incl. custom, big score ring animated, component chips, verdict
  per sensitivity), session history list, compare sessions (e.g. Wi-Fi vs mobile, before/after fix).
- Honesty copy: score measures connection stability only, cannot fix server distance/operator
  routing; VPN effect labelled if active.

## Non-scope (explicitly not this stage)
- No traffic prioritization/QoS claims, no 'boost' toggle, no per-game server database scraping.
- Call/streaming scores are stage 20 (shared score framework here).

## Prerequisites
Stages 08, 13 green (ping engine, history).

## Skills and tools to read/use
- `skills/measurement-engines/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/diagnosis-rules/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Rust score function + property tests (monotonicity), live graph component reuse, session fixtures.

## Implementation tasks (in order, small steps)
1. Score function in nn-stats with documented weights/thresholds; property tests: worse
   jitter/loss/spikes never raise score; boundary tests per band.
2. Session orchestrator: duration options, probe rate caps, pause on background/call, partial
   session labelling.
3. UI: score ring count-up animation, component breakdown, verdict sentences, live graph,
   history/compare.
4. Save sessions to history with context (transport/operator/VPN).

## Files/modules likely touched
- core/crates/nn-stats/src/gaming_score.rs
- ui/gaming/{GamingScreen,ScoreRing}.kt, strings fa/en/ru, docs/03 score section

## UX details
- Score ring big and alive, but components directly beneath it — user sees why, not just a number.
- Verdict by sensitivity in plain words; spike moments marked on graph with time.
- Session start one tap, stop always visible, remaining time calm.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Target unreachable: session explains, score not computed (never 0-faked).
- Incoming call/background: session pauses/stops labelled, partial stats kept.
- Very long session battery: rate caps + disclosure, screen-dim option.
- VPN on: labelled, score still computed on measured path.

## Tests to add
- Rust: score monotonicity/boundaries, session stats on synthetic traces.
- UI screenshots: running session, result breakdown, history fa/en.
- Fixture echo server with spike/loss pattern yields expected band.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Score property tests green; fixture band test green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + gaming screenshots + score formula in docs/03 cited in PROGRESS.

## PROGRESS.md entry
Update the stage 19 row to: `| 19 Gaming mode: ping stability score | done | <short SHA> | green <run URL or id> | Gaming stability score + sessions complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Score perceived as arbitrary: publish formula, show components, label interpretation.
- Probe rate vs battery/data: caps + disclosure.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
