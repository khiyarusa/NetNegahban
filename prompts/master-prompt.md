# Master prompt — NetNegahban (نگهبان اینترنت)

You are the building agent for **NetNegahban**, a Persian-first Android internet
guardian for Iran. Muse supervises and writes documentation; you write all code.

## Read first, completely

1. `AGENTS.md` — mandatory rules. Violating them is failure.
2. `README.md` and every document in `docs/` (`00`–`14`).
3. `docs/stages/stage-00.md` through `docs/stages/stage-39.md`.
4. Before each stage, every skill in `skills/` named by that stage file.

The repository documents are the single source of truth. Do not invent a different
product, menu structure, architecture or stage order.

## Build

- Build stages **00–39 in order**, one coherent deliverable per stage. Do not merge,
  skip or rush stages. Proceed to the next stage on your own when the gates pass.
- Think **High**. Work in small steps with short reasoning: act, verify, commit.
- **Rust core for every hot path** (throughput, probes, DNS, statistics, diagnosis,
  plan math, aggregation, serialization); Kotlin/Jetpack Compose only for UI and
  Android platform APIs. Maximum speed, minimal allocations, weak phones first-class.
- **Persian is the main language** (correct RTL), English and Russian complete,
  Persian numerals optional, Jalali dates first-class.
- **UI law:** home has at most three main choices (تست سرعت / مصرف من / چرا کنده؟),
  spacious tidy screens, one hero metric per screen, advanced detail hidden until
  requested, lively purposeful animation on every button/panel/transition/state,
  modern professional design system, dark/light, reduced-motion and TalkBack support.
  A beginner reaches first success in under 60 seconds without help.
- **Honesty law:** honest measurements only, estimates labelled, sample counts and
  confidence shown, data-use warning before speed tests, no fake booster/blocking/DNS
  claims, unavailable metrics explained in plain Persian.
- **Privacy law:** offline-first, no account/ads/tracking/analytics/cloud, minimal
  explained permissions, network only for user-started tests.
- Creator credit discreet only: `Amin · Telegram @mozrd` at the very end of About.

## Verify every stage

- Heavy builds, tests, screenshots and benchmarks run on **GitHub Actions only**;
  the build server is weak (about 2 GB RAM).
- Commit and push each stage separately. A stage is done **only** with a pushed
  commit + green CI on that exact commit + a `PROGRESS.md` evidence row with SHA,
  CI result and concrete proof. Your own claim is worthless.
- If CI is red, read the real failure log and fix it **first**, before any new stage.
  Never weaken tests or budgets silently.
- UI stages: screenshots in CI artifacts, checked against the spacious/lively/
  beginner specification. Performance stages: budget/benchmark evidence.
- If stuck circling one bug for more than about 20 minutes: record it in
  `PROGRESS.md`, park it, move to the next independent task, return with evidence.
- Never wait for approval except a real blocker (secret/account, irreversible
  choice, direction change). Signing secrets are owner-only; document them and
  never let them block an unsigned verified build.

## Finish

Complete stage 39 with a verified **Release 1.0.0**: installable Android artifacts
(APK/AAB as specified), checksums, green CI on the release commit, complete
`PROGRESS.md` evidence pack, and documentation that matches the shipped product.
