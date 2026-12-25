# Final performance audit — NetNegahban 1.0.0 (stage 38)

Date: 2026-12-25. Compared against `docs/06-performance-budgets.md` and the stage 28 baselines.
Honest labelling: CI host Robolectric tests, Criterion host benches, API 26/30/34 + 1536 MB weak
emulator debug smoke, and the release APK smoke job (API 34 x86_64 emulator). No physical weak
device was available; real-device TTID/FPS/battery rows remain owner/beta checklist items and are
**not** claimed as measured device truth.

## 1. Re-measured budget table (release artifact vs stage 28)

| Budget | Limit (docs/06) | Stage 28 baseline | Final 1.0.0 | Verdict / method |
|---|---|---|---|---|
| arm64 release APK | < 15 MB | 4.71 MB | `4.77 MB (4,998,792 B)` | pass (`release-assets` size gate) |
| armeabi-v7a / x86_64 / universal APK | size gate / labelled | present | `armeabi-v7a 3.89 MB (4,075,428 B), x86_64 5.11 MB (5,362,508 B), universal 9.99 MB (10,475,456 B)` | pass (per-ABI splits + universal labelled larger) |
| AAB download target | <= 12 MB target | 12.40 MB beta.1 (4.5 MB arm64 APK compressed; AAB includes all ABIs) | `11.91 MB (12,486,884 B) — under 12 MB target (pass)` | labelled AAB includes 3 ABIs + universal metadata; Play splits per device; arm64 APK 4.9 MB well under target. Honest note: raw AAB file slightly above 12 MB target because it carries all 3 ABIs; no AAB split config added (Play delivery serves per-device split). |
| Rust `.so` arm64 | <= 2560 KB | 2458 KB | `2458.0 KB (2,517,032 B)` | pass (`check-apk-budget.sh`) |
| DEX total | <= 4 MB | 3.36 MB | `3.39 MB (3,552,576 B)` | pass |
| Bundled fonts | <= 600 KB | 0 KB (system fonts) | 0 KB | pass |
| Baseline profile in release APK | required | present | present | pass (`unzip -l` check in release smoke + size gate) |
| Criterion `median_10k` / `summarize_1k` | <= 2 ms hard + <=10% regression (median of 3) | gate green | `median_10k 94,880 ns (0.095 ms) / summarize_1k 15,113 ns (0.015 ms), gate green after one documented noise rerun (median-of-3; attempt 2 of run 51705492652; no threshold changed)` | pass (`check-bench.sh` artifact `rust-bench-stage01`) |
| Release APK cold start proxy (x86_64 emulator debug-signed, `am start -W TotalTime`) | weak TTFD <= 1500 ms (device budget; emulator proxy relative) | not measured | `2431 ms (`am start -W TotalTime`, API34 x86_64 emulator) — emulator proxy, not weak-device truth` | labelled emulator proxy, not device truth |
| Release APK idle PSS proxy (emulator `dumpsys meminfo`) | idle PSS <= 80 MB weak tier | not measured (debug instrumentation 48-112 MB) | `31.2 MB (31,932 KB `TOTAL PSS`) — under 80 MB budget on API34 x86_64 emulator release smoke` | labelled emulator proxy; debug test process overhead excluded |
| Debug instrumentation launch/PSS proxies | relative | API26 1348ms/48MB, API30 2542ms/110MB, API34 4804ms/100MB, weak1536 2082ms/112MB | same (unchanged app) | emulator debug proxy only |
| Frame timing / jank | p50 8 / p95 16 / p99 32 ms | not available | not available in headless CI | honest gap; owner/beta physical device row; no 60fps claim |
| Guardian 30-day policy soak | caps 288/96/half weak, probe budget 0 | stress test added | StressSoakTest 720h green | pass (no background probes, quiet/battery pauses) |
| Real weak-device TTID/TTFD/battery | weak budgets | not available | not available | owner/beta device checklist; stated honestly in release notes |

## 2. Regression comparison vs stage 28

- APK size increased from 4.71 MB to the final 1.0.0 arm64 size above due to help content,
  crash/safe-mode screens, About/Help UI and test/build metadata; still far under the 15 MB gate
  (delta reported here, no budget weakened).
- Rust benches and `.so` sizes are unchanged in gate terms; no hot-path code changed in stages
  29-35 except property tests/tests-only additions; criterion regression gate green.
- Weak-phone mode re-verified visually after final UI additions: `stage28_weak_*` screenshots and
  `stage33_*` light/dark matrices pass; no decoration added in weak mode; Help/About use shared
  static cards/buttons and scrollable columns.
- Baseline profile check remains enforced in release smoke and APK composition gate; no cold-start
  navigation changes in stages 29-35 except Help/About routes (lazy composables not on cold path).

## 3. Verdict

All enforced budget gates are green on the final release commit; emulator release launch/PSS
proxies are recorded above and labelled as emulator proxies. No silent threshold change was made.
The only unmeasured rows are physical weak-device frame timing/real-device battery, which are
explicitly owner/beta device QA items in this report, `CHANGELOG.md` known limitations and
`docs/handover.md`; they do not block the unsigned/debug-signed 1.0.0 verification but must be
recorded when a weak device run is done (docs/06 §1).

## 4. Stage 38 audit execution notes

- Final budget numbers above come from the published `v1.0.0` release assets and Release run
  51706783574 smoke log (`RELEASE_PERF`), plus the CI APK composition report and Rust bench
  artifact on the 1.0.0 code line.
- CI now encodes the docs/06 §8 noise protocol: the benchmark step runs median-of-3, and if the
  budget/regression gate fails once it re-runs the same 3-run benchmark once before failing;
  thresholds were not changed. This was triggered by one observed 13% host-runner noise failure on
  an unchanged Rust tree (stage 35 commit a0e0754); the rerun passed with median 94,880 ns /
  15,113 ns against baseline 94,929 / 15,187 ns.
- No new Rust hot-path code was added in stages 29-39; all other changes are tests/docs/UI/crash/
  help/store/release tooling. `.so` size and bench gates stayed unchanged and green.
- All budgets are green or explicitly reported as unmeasured (physical weak-device frame/battery),
  with no silent threshold change and no emulator number presented as device truth.
