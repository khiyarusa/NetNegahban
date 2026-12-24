# Stage 17 — Smart diagnosis: why is internet slow?

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
The چرا کنده؟ wizard: one tap runs a guided check sequence (connection state, signal, Wi-Fi
congestion, DNS health, ping/jitter/loss, background consumers, VPN/captive/data-saver checks), then
ranks likely causes with evidence, confidence, and plain-Persian fix steps.

## User value
This is the product's brain and Amin's headline idea: instead of five tools and guesswork, one
answer — 'مشکل اصلی: کانال وای‌فای شلوغه' — with proof and what to do, in language a beginner's
brain does not hang on.

## Scope
- Rust diagnosis engine (nn-diagnosis): rule-based, explainable; inputs snapshot (connection, signal
  metrics, Wi-Fi scan summary, DNS benchmark mini, ping stats, top background consumers,
  VPN/captive/data-saver/roaming flags, time-of-day congestion hint from history); outputs ranked
  causes {id, evidence values, confidence, fix-step ids}.
- Rules v1: weak signal, congested Wi-Fi channel, far-from-router (low RSSI), bad/slow DNS, DNS
  hijack suspicion, peak-hour congestion pattern, background download hog, VPN overhead, captive
  portal, data saver on, roaming throttling hint, plan exhausted/throttled hint (usage vs plan),
  airplane/no-service trivial causes first.
- Wizard UI: animated check sequence (each check ticks in with plain label, skippable/cancellable,
  total <30s, data use disclosed and minimal), results ranked cards (cause, evidence sentence,
  confidence word, fix steps expandable), 'دوباره بررسی کن' after fix loop.
- Every rule documented: trigger thresholds, evidence, false-positive guards in docs + code
  comments; diagnosis saved to history.

## Non-scope (explicitly not this stage)
- No automatic fixing (no settings changed silently); fix steps are guidance/deep-links (stage 18
  deepens recommendations).
- No ML/black-box scoring; explainable rules only, confidence from evidence strength.

## Prerequisites
Stages 05, 08, 09, 10, 14, 15 green (all input signals exist). History (13) for congestion pattern +
saving.

## Skills and tools to read/use
- `skills/diagnosis-rules/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/measurement-engines/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/signal-analysis/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/wifi-analysis/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/dns-benchmark/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Rust rule engine + scenario fixtures, Compose wizard, screenshot fixtures per cause.

## Implementation tasks (in order, small steps)
1. Define DiagnosisInput/Output types + rule trait; implement rules v1 with thresholds from
   docs/03/10; each rule unit-tested with positive/negative/borderline fixtures.
2. Ranking: confidence x impact ordering, trivial causes (airplane/captive) short-circuit; 'همه‌چیز
   سالمه' healthy result is a first-class outcome with evidence.
3. Check-sequence orchestrator: parallel where safe (signal+Wi-Fi+state), sequential where measuring
   (DNS mini, ping burst), timeouts per check, partial results if a check fails (labelled).
4. Wizard UI: progress with animated check rows, cancel, results cards with evidence sentences
   generated from values (fa/en/ru templates), fix steps, re-check loop.
5. Scenario fixture suite: synthetic snapshots for each cause + healthy + multi-cause; assert top
   cause + confidence band.
6. Save diagnosis to history with inputs summary (privacy: no SSID/neighbour storage).

## Files/modules likely touched
- core/crates/nn-diagnosis/src/{lib,rules}.rs
- ui/diagnosis/{WizardScreen,CauseCard}.kt, strings fa/en/ru, docs diagnosis rules section

## UX details
- Wizard feels alive: checks tick in one by one with springs, plain labels ('دارم سیگنال رو چک
  می‌کنم…'), never a frozen spinner.
- Result card: cause in big plain words, evidence one sentence with real numbers, confidence word
  (احتمال زیاد/متوسط/کم), fix steps numbered and doable.
- Healthy result celebrates calmly and shows the good numbers; no invented problem to look smart.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Multiple simultaneous causes: ranked list, top highlighted, others quiet below.
- Missing permission for a check (Wi-Fi scan): check skipped with label, confidence of related
  causes reduced, education offered in context.
- Offline entirely: diagnosis still runs local checks, identifies airplane/no-service/captive first.
- Contradictory evidence (great signal, terrible ping): congestion/VPN rules surface with reasoning,
  uncertainty stated.

## Tests to add
- Rust scenario suite per rule + ranking + healthy case; threshold boundary tests.
- Orchestrator timeout/partial tests with fakes.
- Screenshots: running wizard, top-cause result, healthy result, multi-cause fa/en light/dark.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Scenario suite green (every rule has positive+negative fixture); screenshot matrix green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + wizard/result screenshots + rule list with thresholds in PROGRESS.

## PROGRESS.md entry
Update the stage 17 row to: `| 17 Smart diagnosis: why is internet slow? | done | <short SHA> | green <run URL or id> | Diagnosis wizard with ranked explainable causes complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Wrong top cause destroys trust: conservative confidence, evidence always shown, re-check loop,
  rules tuned only with fixture evidence.
- Check sequence data/battery cost: mini-probes, disclosed, cancellable, cached inputs reused.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
