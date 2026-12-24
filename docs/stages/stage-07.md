# Stage 07 — Speed test: upload, latency under load, bufferbloat

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Complete the speed test: upload engine mirroring download discipline, idle vs loaded latency
measurement during both phases, bufferbloat grade A-F explained in plain Persian, and the full
result screen combining download/upload/ping-under-load with honest verdicts.

## User value
Upload and loaded latency are why calls freeze and games lag despite 'fast' download. Showing
'دانلود عالیه ولی وقتی آپلود می‌کنی پینگت می‌پره' is insight no simple speedometer gives Iranian
users on congested links.

## Scope
- Rust upload engine: adaptive connections, generated payload from preallocated buffer (no RNG in
  hot loop), same ramp/steady/median/confidence discipline as download, server capability check with
  honest fallback label if upload endpoint unavailable.
- Loaded latency: lightweight probe stream during download and upload phases (separate small
  connection, timestamped), idle baseline before, delta computed in nn-stats; bufferbloat grade
  mapping documented in docs/03 with plain-Persian explanation per grade.
- Full test orchestration: phases idle-ping -> download -> upload -> result, each cancellable, total
  data estimate updated in pre-test sheet, partial-phase results labelled.
- Result screen v2: download/upload hero numbers, ping idle vs under load, bufferbloat grade chip
  with explanation sheet, verdict sentences per use (بازی/تماس تصویری/فیلم), share-ready layout
  (share cards stage 23).

## Non-scope (explicitly not this stage)
- Standalone ping/jitter/loss tool (stage 08) and gaming/call scores (19-20) — this stage supplies
  their raw inputs only.
- No router QoS configuration; guidance text only (stage 18).

## Prerequisites
Stage 06 green (download engine, gauge, server selection, history insert).

## Skills and tools to read/use
- `skills/measurement-engines/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: tokio, criterion, shaped fixture server extended with upload sink + artificial latency.

## Implementation tasks (in order, small steps)
1. Implement upload engine reusing throughput core abstractions; payload buffer pattern documented
   (incompressible-ish, generated once).
2. Loaded-latency prober: interval, timeout, sample tagging by phase; statistics: idle median,
   loaded median/p95, delta, grade thresholds with rationale in docs/03.
3. Orchestrator state machine in Rust (phases, cancel, error per phase) with deterministic tests
   using fake transports/clock.
4. UI: phase transitions animated (gauge color/label morph download->upload), loaded-ping live chip,
   result screen v2 + grade explanation bottom sheet in plain Persian.
5. History record extended (upload, loaded latency, grade); migration for stage-06 records.
6. Fixture tests: shaped upload rate accuracy; artificial bufferbloat fixture (delay under load)
   yields expected grade band.

## Files/modules likely touched
- core/crates/nn-measure/src/{upload,loaded_latency,orchestrator}.rs, nn-stats grade mapping
- ui/speed/{GaugeScreen,ResultScreen,BufferbloatSheet}.kt, history schema migration
- docs/03 update (bufferbloat thresholds), strings fa/en/ru

## UX details
- Phase change is unmistakable: label, icon and gauge color morph; user always knows 'الان داره
  آپلود رو می‌سنجه'.
- Bufferbloat explained like a human: 'وقتی دانلود می‌کنی، بقیه کارها چقدر منتظر می‌مونن؟' with
  grade and one-line consequence, detail collapsed.
- Verdicts per use, never one fake total score.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Upload endpoint rejects/stalls: download result still shown, upload labelled ناموفق with reason,
  no zero-faking.
- Asymmetric links (ADSL): gauge scale adapts per phase so upload needle is meaningful.
- Loaded-latency probes themselves congest a tiny link: probe rate/size capped, documented, low-data
  mode reduces probe count with confidence label.
- Cancel during upload keeps download result, marks test partial.

## Tests to add
- Rust: orchestrator transitions, grade mapping boundaries, loaded-latency stats on synthetic
  traces.
- Fixture: upload shaping accuracy, bufferbloat fixture grade, cancel per phase.
- Screenshots: upload phase, full result, grade sheet fa/en light/dark.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Bench + fixture accuracy green; history migration test green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + result-screen screenshots + fixture upload/grade numbers in PROGRESS.

## PROGRESS.md entry
Update the stage 07 row to: `| 07 Speed test: upload, latency under load, bufferbloat | done | <short SHA> | green <run URL or id> | Upload + loaded latency + bufferbloat grade complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Probe traffic distorting throughput: separate connection, small packets, capped rate; validate on
  fixture.
- Grade thresholds feeling arbitrary: publish thresholds + rationale in docs/03, label grade as
  interpretation, raw ms always shown.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
