# NetNegahban — نگهبان اینترنت

**NetNegahban** is a Persian-first Android internet guardian for people in Iran. It answers three questions in seconds, in plain Persian and without making a beginner's brain hang:

1. **Is my internet good right now?**
2. **How much of my data plan is left, and when will it run out?**
3. **Why is it slow, and what exactly should I do?**

The home screen therefore has only three main choices:

- **تست سرعت** — honest download, upload, ping, jitter, packet loss and latency-under-load results.
- **مصرف من** — remaining plan volume, days left, pace prediction, per-app usage and warnings before data ends.
- **چرا کنده؟** — an explainable diagnosis wizard that ranks likely causes with evidence and concrete fix steps.

Everything else — Wi-Fi analysis, mobile signal, DNS benchmark, history, reports and settings — is one calm step away, never a crowded wall of detail.

## Product principles

- **Beginner first, power underneath.** The first success must take less than a minute without outside help. Advanced detail appears only when the user asks for it.
- **Spacious, tidy, lively.** Generous breathing room, a modern professional design system, and purposeful animation on every button, panel, transition, gauge, loading state and result. Never dead, old, dry or cluttered.
- **Honest numbers only.** Measurements are labelled as measurements, estimates as estimates. No fake "booster" claims, no invented scores, no silent DNS changes, no pretending an app can be blocked without the platform mechanism to do it.
- **Weak phones are first-class.** Fast startup, low RAM, negligible background battery use and smooth animation on old hardware are acceptance gates, not wishes.
- **Private by architecture.** Offline-first, no account, no ads, no tracking or analytics SDKs, no cloud. User data stays on the device unless the user explicitly exports or shares it.
- **Network use is explicit.** The app uses the network for tests the user starts — speed, ping and DNS — and says so clearly, including approximate data consumption before a speed test.

## Languages

- **Persian (fa)** is the main language, with correct RTL layout and an optional Persian-numerals setting.
- **English (en)** and **Russian (ru)** are complete, not partial.
- Jalali dates are first-class for Iranian data plans.

## Technology

- **Rust core** for every hot path: throughput engine, latency/jitter/loss probes, DNS benchmark, statistics, diagnosis rules, plan mathematics, history aggregation and export serialization. Maximum speed, minimal allocations, deterministic tests.
- **Kotlin + Jetpack Compose** only for Android UI and platform APIs.
- **Narrow typed FFI** between Rust and Kotlin; no per-sample JNI crossings, no panics across the boundary.
- **GitHub Actions** for all heavy builds and tests; the development server is intentionally weak.

## Documentation map

The repository is the single source of truth for the building agent.

| Document | Purpose |
|---|---|
| `AGENTS.md` | Mandatory building rules and definition of done |
| `docs/00-vision.md` | Vision, users, non-goals, success criteria |
| `docs/01-architecture.md` | System architecture and module boundaries |
| `docs/02-ui-ux-design-system.md` | Design system, motion, accessibility, RTL |
| `docs/03-measurement-science.md` | Honest measurement methodology |
| `docs/04-iran-operators-plans.md` | Iranian operators, plans, Jalali rules |
| `docs/05-privacy-security.md` | Privacy, permissions, threat model |
| `docs/06-performance-budgets.md` | Weak-phone performance budgets and gates |
| `docs/07-testing-qa.md` | Testing strategy and QA matrix |
| `docs/08-release.md` | Release pipeline and owner-only items |
| `docs/09-auto-continue.md` | Autonomous stage execution rules |
| `docs/10-deep-specification.md` | Complete product specification |
| `docs/11-rust-max-speed-and-tools.md` | Rust maximum-speed strategy, skills and tools |
| `docs/12-product-experience-blueprint.md` | Every menu, screen, state and microcopy rule |
| `docs/13-android-platform-and-measurement-research.md` | Android platform research and limits |
| `docs/14-engineering-excellence-playbook.md` | Engineering, CI, benchmark and release playbook |
| `docs/stages/stage-00.md` … `stage-39.md` | Ordered build stages with acceptance evidence |
| `skills/*/SKILL.md` | Agent playbooks to read before each stage |
| `prompts/master-prompt.md` | The one prompt that starts the build |
| `PROGRESS.md` | Stage evidence: commit, CI result, proof |

## Build discipline

- Stages run in order, **00 through 39**, each ending in a verifiable result.
- A stage is done only with a **pushed commit + green CI on that commit + `PROGRESS.md` evidence**. An agent's claim alone is worthless.
- Red CI is fixed first, before any new stage, from the real failure log.
- The final deliverable is a verified **Release 1.0.0** with installable Android artifacts and checksums. Signing secrets are owner-only items and never block an otherwise finished unsigned build.

## Building from clean

Heavy builds run on GitHub Actions (the build server is ~2 GB RAM; never run full Android/Rust
release builds there). The commands below are exactly what CI runs.

Prerequisites on a clean machine: Rust stable/pinned toolchain (`rustup show` reads
`core/rust-toolchain.toml`), JDK 17, Android SDK (platform 35, build-tools 35), NDK 27+, and
`cargo-ndk` for Android targets.

```bash
# 1. Docs, secrets and workflow gates
bash scripts/ci/check-docs.sh
bash scripts/ci/check-secrets.sh
bash scripts/ci/check-workflows.sh

# 2. Rust core (host tests, lint, benches)
cd core
cargo fmt --all --check
cargo clippy --workspace --all-targets -- -D warnings
cargo test --workspace --locked

# 3. Android (bindings + native libs are generated by CI first; see scripts/ci/build-android.sh)
cd ../android
./gradlew --no-daemon lintDebug testDebugUnitTest assembleDebug
```

Commit convention: `stage-NN: <summary>` for each stage, `fix(ci): ...` for red-CI fixes, and an
immediate evidence commit updating `PROGRESS.md` with the green commit SHA and CI run URL.

## License

No license has been chosen by the owner yet; see `PROGRESS.md` owner-items note. Do not treat the
repository as licensed for redistribution until the owner records a decision.

## Creator credit

Discreet, at the very end of About only: **Amin · Telegram @mozrd**
