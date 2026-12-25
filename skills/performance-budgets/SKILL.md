# Skill: performance-budgets

Performance law for weak phones: cold start <1.5s, base APK <15MB, idle RAM <80MB, background <0.5%
battery/day, 60fps animations, Rust bench regressions >10% fail — budgets are CI gates with measured
numbers.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Any dependency/asset/font addition, startup path, animation, service sampling, or hot-path change.
- Budget breach, jank, size growth, weak-phone mode work.

## Inputs to read first
- docs/06-performance-budgets.md, scripts/ci/budgets.env (single source), skills/rust-core,
  skills/animation-system.

## Workflow
1. Measure before/after with CI gates: size report, startup trace, frame timing, criterion benches,
   RAM/policy proxies; record numbers in PROGRESS.
2. Weak-phone mode: decoration scales (stagger/blur/shadows/graph points/probe connections),
   capability never removed; auto-detect + manual override.
3. Startup: lazy init, defer Rust load, baseline profile maintained, R8/resource shrinking verified
   with release smoke test.
4. Hot paths Rust: preallocation, bounded concurrency, batching; UI: stable state, avoid
   recomposition/overdraw/allocation in scroll/animation.
5. Battery: event-driven over polling, sampling policy budgets property-tested, wake-locks
   minimal/released, guardian opt-in.

## Checklist (before claiming done)
- [ ] Budgets enforcing and green; numbers (measured vs limit) in PROGRESS.
- [ ] No threshold weakened silently; change justified + Amin-visible.
- [ ] APK composition audited when size grows >200KB.
- [ ] Baseline profile refreshed after major UI change.
- [ ] Weak-mode screenshots/UI tests still pass.

## Pitfalls (known traps in this domain)
- Emulator proxy treated as real weak-device truth; keep headroom, label method/device.
- CI perf noise -> weakening thresholds; use median-of-runs and trend comparison.
- Font/asset bloat (unsubset weights, large images) sneaking past size gate per-ABI.
- Animation jank from layout-thrash or blur on low-end GPUs.

## Verification
- Budget/bench/frame/size gates green in CI run cited in PROGRESS.
- Audit table updated at stages 28/38 with measured numbers.

## Lessons learned

2026-12-24 (stage 02): arm64 release APK measured 1.54 MB against the 15 MB base budget (UniFFI/JNA + Compose, R8 on). Emulator cold-start baseline still pending stage 28; no device claim made.
2026-12-24 (stage 06): Adding tokio/rustls download engine grew arm64 release APK to 3.25 MB (still well under 15 MB); buffers are preallocated and progress coalesced to 10 Hz.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 06): Adding tokio/rustls download engine grew arm64 release APK to 3.25 MB (still well under 15 MB); buffers are preallocated and progress coalesced to 10 Hz.

## Lessons learned
2026-12-24 (stages 19-20): Gaming and readiness scores stay in Rust with explicit weights/thresholds and component breakdown; UI only renders score, band and limiting factor; never claim a booster or change network silently.

2026-12-24 (stage 21): Guardian sampling policy lives in Rust (adaptive 5-60 min intervals, daily local cap 288 normal/96 saver/half weak, quiet/battery-saver pauses, network probe budget always 0). Service is event-driven via NetworkCallback/screen-power broadcasts plus policy timer, no wake locks; WorkManager fallback >=15 min with battery-not-low constraint. Battery target <0.5%/day documented as unverified on device with self-reported wake/check counters.

2026-12-24 (stage 22): Widgets add no dependency and no NetworkStatsManager/radio query; updates are coalesced to 60 s events + 30 min WorkManager/system floor, ring bitmap is tiny 68dp software draw, APK stays 4.27 MB (<15 MB). Connection status uses a small local SharedPreferences cache of the foreground snapshot, labelled with data age.

2026-12-24 (stage 26): Weak-phone detection via ActivityManager.isLowRamDevice feeds LocalWeakPhoneMode; stagger/pulse/welcome-ring motion skipped on low-RAM devices while press feedback remains; APK 4.70MB (<15MB). Frame-timing instrumentation not available in Robolectric CI; recorded waiver and measurements deferred to stage 28 (no claim of 60fps measurement).

2026-12-24 (stage 28): `check-apk-budget.sh` enforces per-ABI .so/DEX/fonts and baseline.prof presence from the built APK; values-fa must stay key-synced with default values or lint MissingTranslation fails; emulator startup/frame/RAM measurements remain parked until emulator CI exists (no proxy number claimed as device truth).

2026-12-24 (stage 32): Soak tests stay deterministic and time-boxed (30-day guardian policy fast-forward, 50k history aggregation/downsample, 200 plan/score loops); ANR watchdog uses a MIN_PRIORITY daemon heartbeat only while started.

2026-12-24 (stage 38): Final 1.0.0 budgets: arm64 APK 4.77 MB, v7 3.89, x86_64 5.11, universal 9.99, AAB 11.91 MB; .so arm64 2458 KB; DEX 3.39 MB; fonts 0; release-smoke API34 emulator launch 2431 ms and idle PSS 31.2 MB (proxies, not weak-device truth); no threshold weakened; physical weak-device frame/battery rows remain owner QA.
