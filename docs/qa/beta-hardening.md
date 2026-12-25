# Beta hardening audit — NetNegahban (stage 32)

## Local crash capture

- `crash/CrashScrubber.kt` strips IPv4/IPv6, MAC addresses, emails, URLs, SSID/BSSID/password/
  token key-values and control bytes before any report is written; report size capped at 64 KB
  (scrubbed text view capped at 16k chars).
- `crash/LocalCrashHandler.kt` is a minimal file-based `UncaughtExceptionHandler` installed in
  `NetNegahbanApp` before any activity. It keeps the newest 5 reports in app-private
  `filesDir/crash`, never logs to Logcat, never touches the network, never uploads, and guards
  against re-entrant crashes with `AtomicBoolean`. A crash prompt on next launch offers
  view / share (user-initiated system share sheet) / delete / dismiss.
- Safe mode: 3 crashes inside 10 minutes set a local safe-mode flag. Next launch shows the
  safe-mode screen in plain Persian/English/Russian, skips guardian/widget/tile/work scheduling,
  and the continue action disables guardian and clears the flag so the app returns to home.
- ANR watchdog lite: `crash/AnrWatchdog.kt` checks a 2 s main-looper heartbeat while the activity
  is started, records a local scrubbed `filesDir/anr` entry only after an 8 s stall (log-only,
  never kills or restarts), max 3 files. Stopped in `MainActivity.onStop`.

## Stress/soak suites (time-boxed, deterministic, no network/sleeps)

- `StressSoakTest` (Robolectric unit): guardian sampling policy fast-forward over 30 days × 24
  hours (720 iterations) stays within daily caps, network probe budget 0, quiet hours paused;
  history aggregation + downsampling over 50 000 points bounded and lossless sum; 200 plan/score
  loops deterministic.
- Rust host suites cover malformed DNS/import/ping/plan inputs as property tests (stage 29) and
  local fixture measurement loops (stage 06-09); CI `rust` job runs entire workspace each push.

## Defensive audit checklist (executed stage 32)

| Risk area | Finding | Evidence / regression |
|---|---|---|
| FFI panic / typed errors | No change needed; panic boundary maps to Internal `panic.ffi` | `nn-ffi` `panic_boundary_converts_to_internal`; `FfiSmokeTest`; stage 29 malicious import tests |
| Crash handler recursion | Guarded with `AtomicBoolean`, all file IO wrapped in `runCatching`, fallback to previous handler or process kill | `CrashHandlerTest.forcedCrashFlowStoresScrubbedReportAndDeleteClearsIt` |
| Report privacy | IP/MAC/email/URL/SSID/password scrubbed; no identifiers collected | `CrashHandlerTest.scrubberRemovesIdentifiersAndSecrets`; `check-privacy.sh` |
| ANR false positives | 8 s threshold, log-only, only while started; heartbeat thread MIN_PRIORITY daemon stopped on `onStop` | `CrashHandlerTest.stallWatchdogThresholdIsConservativeAndLogsLocally` |
| Service lifecycle | `startForeground` failure handled; Android 15 fallback via WorkManager; safe mode skips sync | `GuardianTest` (stage 21), `SafeMode` UI flow |
| Widget updates | No network/usage query in receiver; destinations allowlisted | `WidgetTest`, `SecurityHardeningTest` |
| Migration / process death | Persisted settings/plan/guardian restored by fresh repositories; unknown values default | `CriticalGapTest.persistedStateSurvivesProcessDeathRecreation` |
| Permission revocation mid-flow | Denied usage/location/notifications degrade honestly, no crash | `CriticalGapTest.revokedPermissionsDegradeHonestlyWithoutCrashing` |

No P0/P1 defects found in this pass; crash prompt and safe mode screens added with screenshots
`stage32_crash_{fa_light,en_dark}`, `stage32_safemode_{fa_light,en_dark}`.
