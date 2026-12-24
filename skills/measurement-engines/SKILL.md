# Skill: measurement-engines

Honest measurement science for throughput, latency, jitter, loss, loaded latency: ramp exclusion,
steady-window median, confidence, method labelling, data-use disclosure, fixture-verified accuracy.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Speed test, ping, loaded-latency, readiness/gaming score input changes.
- Server/endpoint selection, test duration/data-mode changes.
- Accuracy complaints or fixture tolerance failures.

## Inputs to read first
- docs/03-measurement-science.md (algorithm + thresholds), docs/10 section 3.
- skills/rust-core, skills/privacy-offline (endpoint/data-use honesty).

## Workflow
1. State the measurand and method before coding: what exactly is measured, what is excluded (ramp),
   estimator (median of steady window), confidence from variance/samples.
2. Pre-test disclosure: approximate data use per mode (low ~5MB, normal ~25MB, full ~100MB), metered
   warning, actual bytes counted and shown after.
3. Engine in Rust: adaptive connections 4-8, preallocated buffers, cancellation <200ms, timeouts
   everywhere, batched progress <=30/s.
4. Label everything: server name/city, method (ICMP/UDP/TCP), VPN active, partial/natمام results,
   estimates vs measurements never conflated.
5. Validate against shaped fixture servers in CI (rate/delay/loss known); tolerance assertions, no
   external network in CI.
6. Update docs/03 when algorithm/thresholds change; thresholds published with rationale.

## Checklist (before claiming done)
- [ ] Ramp excluded; steady median + confidence reported; sample counts shown where relevant.
- [ ] Data-use estimate before, actual after; low-data mode real and labelled lower-confidence.
- [ ] Cancel/timeout/partial paths labelled; no zero-faked failures.
- [ ] Method/server/VPN labels visible in UI and history.
- [ ] Fixture accuracy within tolerance at several shaped rates.
- [ ] Probe rate/duration caps cannot be bypassed (abuse resistance).

## Pitfalls (known traps in this domain)
- Including ramp-up inflates or deflates results; synthetic-trace tests guard this.
- Presenting TCP-connect time as ICMP ping without label.
- Single-connection test on fast links under-reporting; or 32 connections melting weak phones.
- Hiding server choice; far-server results blamed on user connection.
- Confidence theatre: precise-looking decimals from noisy samples; round honestly.

## Verification
- Fixture accuracy numbers recorded in PROGRESS (shaped vs measured).
- Synthetic-trace unit/property tests for estimators green.
- UI screenshots show labels (server/method/partial) fa/en.

## Lessons learned

2026-12-24 (stage 06): Reserve bytes atomically from the data cap before each read and reuse one 64 KiB buffer per connection; shaped local fixture server gives deterministic accuracy assertions without external network in CI.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 06): Loopback kernel buffers absorb small uploads; shaped download fixture is reliable for rate accuracy, upload shaping needs real backpressure. Download engine enforces byte cap with atomic reservation before each read, not after counters update, otherwise 4 parallel streams overshoot by up to 4x chunk size.

2026-12-24 (stage 07): Loopback upload writes burst into kernel buffers so tick-delta median contains zero runs; measure upload steady phase as bytes/elapsed over the 20% ramp window and keep the positive-rate assertion. Bufferbloat is grade of delta between loaded and idle latency with raw ms always shown, never guessed when samples missing.

2026-12-24 (stage 07): Upload over loopback can finish into kernel buffers before server reads; fixture must not claim shaped rate from bytes-written accounting. Loaded latency uses separate TCP-connect probes; label method, show raw ms, and grade only when idle+loaded samples exist (else None/نامشخص).

2026-12-24 (stage 08): On Android raw ICMP is unavailable; always label TCP-connect fallback and return typed Unsupported for explicit ICMP. Automatic method selection uses one short UDP probe before committing to TCP; fixture UDP echo with deterministic drops verifies loss/jitter math.

2026-12-24 (stage 09): DNS benchmark uses UDP first with labelled TCP fallback, unique/validated query set and timeout bounds; results show median, worst-case and success count, and ranking excludes failed/suspicious resolvers.
