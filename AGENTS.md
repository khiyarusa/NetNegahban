# AGENTS.md — NetNegahban building rules (MANDATORY)

You are the building agent. Muse supervises and writes documentation only; **you write all code**.
Read this file, `README.md`, every document in `docs/`, the current stage file in
`docs/stages/`, and every skill named by that stage before writing code for the stage.
The repository documents are the single source of truth. If code and documents disagree,
fix the code or update the document in the same commit with the reason recorded in
`PROGRESS.md`; never silently drift.

## 1. Product law — Amin's taste, learned from real testing

1. **A beginner's brain must never hang.** Home has at most three main choices:
   تست سرعت، مصرف من، چرا کنده؟. One hero metric per screen. Advanced detail is hidden
   until requested (progressive disclosure). Never a crowded wall of detail.
2. **Spacious and tidy.** Generous padding, clear grouping, room to work. If a screen
   feels busy, remove or merge before adding anything.
3. **Lively and animated everywhere.** Every button, panel, transition, press, focus,
   loading state, gauge, number change and result has a purposeful micro-interaction.
   Animation explains state; it never delays the user. Reduced-motion is fully respected.
4. **Modern, beautiful, professional.** A real design system with tokens. Never dead,
   old, dry, grey or cluttered. Dark and light themes are both first-class.
5. **Persian first.** Main language Persian with correct RTL. English and Russian are
   complete. Persian numerals are a user option. Jalali dates are first-class.
6. **Plain language.** Every number is explained in words a non-specialist understands:
   what it means, whether it is good, and what to do next. Jargon only with explanation.
7. **Guided first success.** A new user reaches a useful result in under 60 seconds
   without outside help. Onboarding is at most three steps and skippable.
8. **Creator credit is discreet only:** `Amin · Telegram @mozrd` at the very end of
   About. Nowhere else, never showy, never in notifications, widgets or share cards.

## 2. Honesty law

9. **Honest numbers only.** Never inflate counts, stub features, fake measurements or
   present estimates as measurements. Label every estimate and show sample counts and
   confidence where the methodology requires it.
10. **No fake magic.** No "internet booster", no silent DNS changing, no claiming an
    app's traffic can be blocked without a real platform mechanism, no VPN or
    circumvention features, no traffic interception.
11. **Say what cannot be done.** If a metric or permission is unavailable on a device,
    explain it in plain Persian with the reason and the next step. Never crash, never
    show a blank screen, never invent a value.
12. **Data-use warning before speed tests.** State approximate consumption for the
    chosen test size and confirm on metered connections. Low-data mode always exists.

## 3. Engineering law — maximum speed, minimum weight

13. **Rust for every hot path:** throughput, latency/jitter/loss probes, DNS benchmark,
    statistics, diagnosis rules, plan mathematics, history aggregation, serialization.
    Kotlin/Jetpack Compose is UI and Android platform APIs only; no measurement logic
    in Kotlin.
14. **Zero waste in probe loops:** preallocated buffers, bounded concurrency, no
    allocation in inner loops, batched FFI calls, UI updates at most once per frame.
15. **Narrow typed FFI.** Versioned boundary, typed errors mapped to plain-language
    codes, cancellation everywhere, timeouts on every probe, no panics across FFI.
16. **Weak phones are first-class.** Startup, RAM, CPU, battery, APK size and frame
    budgets in `docs/06-performance-budgets.md` are CI acceptance gates. A regression
    beyond budget fails the stage until fixed or explicitly re-baselined with evidence.
17. **Offline-first and private.** No account, ads, tracking or analytics SDKs, no
    cloud. Data stays on device. Network only for user-started tests, clearly labelled.
    Minimal permissions, each explained before it is requested, each revocable without
    breaking the app.
18. **Heavy work on GitHub Actions only.** The build server has about 2 GB RAM. Never
    run full Android/Rust release builds, emulator suites or benchmarks on it.

## 4. Stage discipline

19. Build stages **00–39 in order**. Do not merge, skip or rush stages. Each stage file
    lists goal, scope, non-scope, skills/tools, tasks, edge cases, tests and acceptance.
20. **A stage is done only with:** pushed commit + green CI on that exact commit +
    `PROGRESS.md` evidence row (stage, commit SHA, CI result, proof). Your own claim,
    a document, or green CI alone is not completion.
21. **Fix red CI first**, before any new stage, by reading the real failure log. Never
    weaken tests, thresholds or budgets silently to get green.
22. **Small steps, short reasoning.** Act, verify, commit. If you circle one bug for
    more than about 20 minutes, record it in `PROGRESS.md`, park it, and move to the
    next independent task; return with fresh evidence, not longer reasoning.
23. **Commit and push every stage separately** with a message naming the stage.
    Update `PROGRESS.md` in the same stage commit or an immediate evidence commit.
24. **Never wait for approval** except a real blocker: a needed secret/account, an
    irreversible choice, or a direction change. Signing secrets are owner-only and
    must not block an unsigned verified build; document them instead.
25. **Think High** for the whole build. Verify the model/effort setting after every
    restart or new session; do not assume it survived.
26. **Verify the real artifact.** UI stages need screenshots in CI artifacts checked
    against the spacious/lively/beginner specification. Release stages need the actual
    APK/AAB artifacts, checksums and installability evidence, not a claim.

## 5. Edge cases are designed states, never crashes

Airplane mode, no SIM, dual SIM, VPN active, captive portal, IPv6-only, DNS hijack,
metered Wi-Fi, roaming, permission denied/revoked, process death, rotation, low
battery, Doze, OEM battery killers, Jalali month boundaries, plan reset mid-cycle,
huge usage numbers, RTL/LTR mixing, very large fonts, TalkBack, reduced motion.
Each has a designed, plain-language state. See `docs/10-deep-specification.md` and
`docs/12-product-experience-blueprint.md`.

## 6. Definition of done — every stage

- Code, tests and documentation updated together.
- Relevant skills in `skills/` read before the stage and updated with lessons learned.
- CI green on the pushed stage commit; failure logs read and fixed first if red.
- `PROGRESS.md` row with commit SHA, CI evidence and concrete proof of the deliverable.
- Screenshots for UI stages; benchmark/budget evidence for performance stages;
  artifact names and checksums for release stages.
- No stub, placeholder, TODO-only feature or inflated count presented as finished.
