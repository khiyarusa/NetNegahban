# Stage 08 — Ping, jitter, packet loss probes (ICMP/UDP/TCP fallback)

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
A dedicated ping tool: multi-target latency probing in Rust with honest method labelling (ICMP where
permitted, UDP echo, TCP-connect fallback), jitter and packet-loss statistics with sample counts,
live animated graph, and plain-Persian interpretation.

## User value
Gamers and callers live or die by ping stability, not raw Mbps. 'پینگت ۴۰ هست ولی هر چند ثانیه
می‌پره تا ۳۰۰' with a visible graph is the answer they actually need.

## Scope
- Rust probe engine: targets (gateway if discoverable, operator DNS, 1.1.1.1, 8.8.8.8, custom
  host/IP with validation), methods in preference order with per-method labelling,
  interval/count/duration config, timeout per probe, sequence numbers for loss/reorder detection.
- Statistics: min/median/mean/p95/max, jitter (mean absolute deviation of successive RTTs,
  definition documented), loss %, longest spike, stability verdict inputs for stage 19.
- UI: target picker (preset chips + custom), live strip graph (animated, spike-highlighted), big
  median number, jitter/loss chips, method label always visible (مثلاً: روش: TCP — چون ICMP روی این
  شبکه بسته است).
- Custom target validation: hostname/IP syntax, no port-scan behaviour (single target, rate-capped,
  documented as anti-abuse), private-IP allowed only for gateway/LAN with label.

## Non-scope (explicitly not this stage)
- No traceroute (v2 backlog, stage 36), no port scanning, no flood/stress features ever.
- Gaming score composition is stage 19; raw stats + simple verdict here.

## Prerequisites
Stages 01, 05-07 green (core, connection state, measurement discipline).

## Skills and tools to read/use
- `skills/measurement-engines/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: tokio UDP/TCP, ICMP via socket where Android permits (expect fallback; test on emulator + document), criterion for stats.

## Implementation tasks (in order, small steps)
1. Implement probe engine with method abstraction + fake transport for deterministic tests
   (loss/jitter/spike traces).
2. Rate limiting + caps: max probes/sec, max duration, stop on background; battery note in UI for
   long runs.
3. Statistics + verdict thresholds in nn-stats/docs/03 (jitter/loss bands for gaming/call in plain
   words).
4. UI: presets, custom target sheet with validation errors in plain Persian, live graph component
   (reused later), results summary + history save.
5. Method fallback logic: try ICMP, on permission/block fall to UDP/TCP and label; never present
   TCP-connect time as ICMP ping without label.

## Files/modules likely touched
- core/crates/nn-measure/src/ping.rs, nn-stats/src/latency.rs
- ui/ping/{PingScreen,LiveGraph}.kt, strings fa/en/ru, docs/03 update

## UX details
- Graph tells the story: stable line = آرامش, spikes highlighted amber/red with icon+text; median
  big, p95 visible (بدترین لحظه‌ها) because spikes are what users feel.
- Method honesty is a feature, styled as info chip, not fine print.
- Presets named by meaning (دروازه خانه، DNS اپراتور، اینترنت جهانی) with addresses in detail.

## Edge cases (each needs a designed state, never a crash or blank screen)
- All probes lost (offline/captive): state explains likely cause, distinguishes 'شبکه نیست' from
  'هدف جواب نمی‌دهد' via gateway comparison.
- ICMP blocked by operator (common): automatic labelled fallback, no error screen.
- IPv6-only network: targets resolve v6, labels show family; custom IPv4 literal handled honestly.
- Clock changes mid-run: monotonic clock only in engine.

## Tests to add
- Rust: stats on synthetic traces (known jitter/loss/spikes), sequence/loss accounting, validation
  property tests (host input never panics, rejects scan-like input).
- Fixture: local UDP echo server with artificial delay/loss, measured within tolerance.
- Screenshots: running graph, results, all-lost state, custom-target errors fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Fixture loss/jitter accuracy green; rate-cap test proves engine cannot exceed probe budget.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + graph/result screenshots + fixture accuracy in PROGRESS.

## PROGRESS.md entry
Update the stage 08 row to: `| 08 Ping, jitter, packet loss probes (ICMP/UDP/TCP fallback) | done | <short SHA> | green <run URL or id> | Ping/jitter/loss with labelled methods; fixture-verified |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Android ICMP restrictions vary by OEM/API: fallback is the norm, design and copy assume it.
- Abuse potential: hard rate/duration caps in Rust, single-target only, documented.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
