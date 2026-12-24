# ADR 0002 — Synchronous FFI calls backed by an internal Tokio runtime (stage 06)

## Context

`docs/01-architecture.md` sketches `async fn run_speed_test(...)` across UniFFI. UniFFI 0.28
async Kotlin bindings require its async-runtime feature plus generated future polling and
callback plumbing; the Rust engine already owns Tokio internally for bounded multi-connection
I/O and cancellation. The product goal is fast, reliable, panic-contained measurement with
explicit cancellation on weak phones, not async syntax at the boundary.

## Decision

Export `run_speed_test(config, progress_sink, cancel_token) -> Result<SpeedTestResult, CoreError>`
as a blocking FFI function. The Rust core owns one lazily created multi-thread Tokio runtime
(2–4 workers) and runs the async engine with `block_on`. Kotlin always calls it from
`Dispatchers.IO` inside a `suspend` facade (`CoreFacade.runSpeedTest`), so UI coroutines stay
responsive. Progress callbacks are coalesced ≤ 10 Hz complete snapshots. Cancellation uses an
explicit `CancelToken` object checked every 100 ms and at every connect/read (aborting tasks
closes sockets, returns `Cancelled` well under 300 ms; partial snapshot carries `partial_bps`).

## Consequences

- Simpler, smaller, more reliable FFI; no UniFFI async runtime feature coupling.
- Kotlin must never call measurement functions on the main thread (enforced by facade design;
  unit tests run the facade on the test dispatcher).
- If a future engine needs true cancellation of a long CPU-bound call, blocking call sites are
  already on `Dispatchers.IO` and the token remains cooperative.
- Schema version bumped additively (FFI 1.2); no breaking change to existing lifecycle/stats
  exports.
