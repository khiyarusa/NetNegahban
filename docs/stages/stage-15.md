# Stage 15 — Mobile signal deep dive: bands, RSRP/RSRQ/SINR

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Mobile signal explained like a human: operator, RAT, band, RSRP/RSRQ/SINR with plain quality bands,
cell info where permitted, best-spot walk test, and signal history timeline — every metric labelled
measured vs unavailable on this device.

## User value
'آنتن دارم ولی اینترنت نیست' finally explained: bars lie, RSRQ/SINR tell the truth about congestion
and interference. Users learn whether to move, switch band, or blame the operator's busy hour.

## Scope
- Kotlin telephony layer: CellInfo/CellSignalStrength per RAT (LTE/NR/WCDMA/GSM), band/frequency
  where API permits, operator/SIM info dual-SIM aware, permission-aware degradation (location/phone-
  state).
- Rust interpretation: quality bands per metric per RAT (thresholds documented in docs/03 with
  sources), combined verdict (قدرت سیگنال/کیفیت/نویز), congestion hint when RSRP good but RSRQ/SINR
  bad; pure + boundary-tested.
- UI: signal hero (plain verdict), metric cards each with gauge + plain explanation + 'خوب یعنی چی؟'
  sheet, band/RAT chips, walk-test meter (shared component with stage 14), timeline of recent signal
  (from history snapshots).
- Best-spot guidance: walk-test records peak location-in-room note (user-labelled, no GPS stored by
  default).

## Non-scope (explicitly not this stage)
- No cell-tower map/GPS tracking; no forcing band lock (requires privileged access — guidance only
  stage 18).
- No fake metrics: unavailable SINR on a device shows 'روی این گوشی قابل اندازه‌گیری نیست'.

## Prerequisites
Stages 05, 14 green (connection state, walk-test component).

## Skills and tools to read/use
- `skills/signal-analysis/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: TelephonyManager CellInfo APIs, Rust band tables + tests, fake cell fixtures.

## Implementation tasks (in order, small steps)
1. Telephony collector with API-level feature detection; normalize to Rust SignalSample (rat, band,
   rsrp, rsrq, sinr, level) with Option per metric.
2. Quality-band tables + combined verdict in Rust; boundary tests at every threshold; docs/03
   updated with table + rationale.
3. UI metric cards with animated gauges, explanation sheets in plain Persian (RSRP='قدرت صدای دکل',
   RSRQ/SINR='شلوغی و نویز' analogies reviewed for accuracy).
4. Walk-test reuse + peak marker; timeline chart from snapshots (stage 13 series).
5. Dual-SIM: per-SIM tabs, default-data SIM marked; no-SIM/airplane states designed.

## Files/modules likely touched
- android/.../platform/SignalRepository.kt, ui/signal/{SignalScreen,MetricCard}.kt
- core/crates/nn-core/src/signal.rs, docs/03 thresholds, strings fa/en/ru

## UX details
- Verdict first ('سیگنال قویه ولی شبکه شلوغه'), metrics second, raw dBm in detail; each card one
  idea, spacious, gauge animated on change.
- Analogies plain but not wrong; every metric sheet ends with 'چی کار می‌تونم بکنم؟' one-liner.
- Unavailable metric is a calm grey card with reason, never zero or blank.

## Edge cases (each needs a designed state, never a crash or blank screen)
- NR (5G) NSA vs SA reporting differences: label what Android reports, no guessing.
- CellInfo empty without location permission: degrade to SignalStrength level with education card.
- Rapid cell handover: smoothing/hysteresis, timeline shows handovers as markers.
- Roaming/foreign operator: names shown raw + roaming chip.

## Tests to add
- Rust: band-table boundaries, combined verdict matrix (good RSRP+bad SINR etc.).
- Kotlin: CellInfo mapping fixtures per RAT/API level.
- Screenshots: LTE good, congested, unavailable-metric, dual-SIM fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Threshold boundary tests green; fixture screenshot matrix green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + signal screenshots + threshold table in docs/03 cited in PROGRESS.

## PROGRESS.md entry
Update the stage 15 row to: `| 15 Mobile signal deep dive: bands, RSRP/RSRQ/SINR | done | <short SHA> | green <run URL or id> | Signal deep dive with plain verdicts complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- OEMs reporting bogus SINR/band: sanity-range validation, out-of-range shown as unavailable with
  note.
- Threshold disputes: publish table + sources, label verdict as interpretation.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
