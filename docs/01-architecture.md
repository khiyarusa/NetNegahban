# Architecture
- Rust core (`core/`): measurement engines (throughput, latency, jitter, loss, DNS), statistics, diagnosis rules, plan math. Pure, deterministic, unit/property tested. No Android deps.
- Kotlin/Compose (`android/`): UI, Android APIs (NetworkStatsManager, TelephonyManager, WifiManager, ConnectivityManager), foreground service, widgets, notifications.
- FFI: UniFFI or JNI with a narrow, versioned, typed boundary; all errors mapped to plain-language codes; no panics across FFI (catch_unwind).
- Storage: Room/SQLite on device only; encrypted-at-rest option; export/import JSON.
- Threading: measurements on dedicated executor; UI never blocked; cancellation everywhere; timeouts on every probe.
- CI: GitHub Actions builds APK/AAB, runs Rust tests, Android unit/UI/screenshot tests, lint, bundle-size and perf budgets.
## Failure modes
No permission, airplane mode, VPN active, dual-SIM, captive portal, IPv6-only, DNS hijack, metered Wi-Fi, roaming, OEM battery killers — each has a designed state, never a crash or blank screen.
