# Stage 06 — Speed test engine: download, multi-connection

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
The download half of the speed test: adaptive multi-connection throughput engine in Rust (ramp-up
excluded, steady-window median, live batched progress, cancel anytime), pre-test data-use warning,
transparent server choice, and the animated gauge UI that makes تست سرعت feel alive.

## User value
The headline feature. A fast, honest download number with a beautiful live gauge is why users
install the app; a fake or inflated number would destroy trust permanently.

## Scope
- Rust nn-measure throughput engine: 4-8 adaptive connections, HTTP(S) range/stream download from
  test endpoints, preallocated buffers, zero allocation in the hot loop, per-connection byte
  counters, ramp exclusion, steady-window median + confidence, cancellation token checked in loop.
- Server selection: small curated endpoint list with city/name shown to user, latency pre-check
  picks nearest healthy, manual override in advanced; endpoint failure falls over honestly with
  label, never silently to a far server.
- Pre-test sheet: approximate data use by mode (کم‌مصرف ~۵ مگابایت / معمولی ~۲۵ / کامل ~۱۰۰),
  metered-connection warning, confirm before spending user's plan; low-data mode is a real shorter
  test, labelled with lower confidence.
- Gauge UI: animated arc + count-up number, live mini-graph, phase label (در حال دانلود…), cancel
  button, result card (download Mbps, plain verdict, server, data used actually measured).
- Result saved to history store skeleton (full history stage 13) with network context from stage 05.

## Non-scope (explicitly not this stage)
- Upload + loaded latency/bufferbloat (stage 07); ping/jitter/loss detail (08) beyond a basic pre-
  check latency.
- No fake 'booster', no server-side account, no uploading user data; test traffic only, labelled.

## Prerequisites
Stages 01, 02, 05 green. Test endpoint decision documented: which public endpoints, terms respected,
no scraping; if no suitable endpoint, a tiny static-file endpoint spec for owner hosting is
documented and engine tested against local fixture server in CI.

## Skills and tools to read/use
- `skills/measurement-engines/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: tokio (bounded concurrency), reqwest/hyper decision recorded (size vs control; raw hyper/tokio-rustls preferred for size), criterion, local fixture HTTP server in tests.

## Implementation tasks (in order, small steps)
1. Design engine API: start(config) -> stream of ProgressBatch (bytes, instant rate, phase) at
   <=30/s to UI, finish -> DownloadResult (median Mbps, peak, steady window, bytes used, duration,
   confidence, server).
2. Implement connection ramp: start 4, scale to 8 if link saturates slowly, drop connections that
   stall; exclude first ramp window (time+bytes criteria) from median; document algorithm in docs/03
   update.
3. Statistics in nn-stats: median, trimmed mean, confidence from variance/sample count; property
   tests vs naive reference.
4. Cancellation + timeouts everywhere: cancel stops sockets within 200ms, partial result labelled
   'ناتمام' and not saved as a full result.
5. Kotlin: pre-test sheet, gauge screen (Canvas arc, spring needle, count-up), live graph (ring
   buffer), result card, history insert.
6. Fixture-server integration tests in CI (throttled local server) asserting measured rate within
   tolerance of shaped rate; no external network in CI.
7. Data-used accounting: actual bytes counted and shown; pre-test estimate vs actual compared in
   tests.

## Files/modules likely touched
- core/crates/nn-measure/src/{throughput,server_select}.rs, nn-stats/src/throughput_stats.rs
- ui/speed/{PreTestSheet,GaugeScreen,ResultCard}.kt, data/history insert
- docs/03-measurement-science.md (algorithm section), strings fa/en/ru

## UX details
- One big button starts; gauge needle springs, number counts, graph draws live; phase words in plain
  Persian; cancel always visible, never buried.
- Result verdict in human terms first (برای فیلم 4K و بازی آنلاین عالیه), Mbps second, technical
  detail (server, connections, confidence) collapsed under جزئیات.
- Data warning is respectful, not scary: 'این تست حدود ۲۵ مگابایت از اینترنتت مصرف می‌کند' with
  کم‌مصرف alternative one tap away.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Connection drops mid-test: partial result labelled, retry offered, no fake completion.
- Captive portal / DNS hijack: pre-check detects, explains, does not report 0 Mbps as a measurement.
- VPN on: test runs, result labelled 'با VPN اندازه‌گیری شد'.
- Very slow link (<1 Mbps): adaptive duration so test finishes, confidence labelled low, gauge scale
  adapts (log-ish) so needle still moves meaningfully.
- Rotation/process death mid-test: test cancels cleanly, state restored to pre-test with
  explanation.

## Tests to add
- Rust unit/property: median/confidence, ramp exclusion on synthetic traces (slow-start, stall,
  spike).
- Integration: shaped fixture server at several rates, tolerance assertions; cancel latency test.
- UI/screenshot: pre-test sheet, running gauge (frozen frame), result card fa/en light/dark; metered
  warning state.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Criterion bench for stats hot path; fixture integration tests green; APK size gate still green
  with networking deps.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + gauge/result screenshots + fixture-rate accuracy numbers in PROGRESS (shaped vs
measured).

## PROGRESS.md entry
Update the stage 06 row to: `| 06 Speed test engine: download, multi-connection | done | <short SHA> | green <run URL or id> | Download engine + gauge; fixture accuracy verified |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Endpoint availability/terms: curated list with fallover + owner-hosted fallback spec; never hammer
  a free endpoint (rate-limit ourselves, cache server choice).
- TLS + multi-connection CPU on weak phones: cap connections by device class, buffers preallocated,
  measure CPU in stage 28.
- Inflated numbers from ramp inclusion: algorithm + synthetic-trace tests are the guard; honesty
  over impressiveness.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
