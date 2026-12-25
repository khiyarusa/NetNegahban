# Skill: error-states

Designed failure: every screen/feature has loading, empty, error, permission-denied, offline,
partial states in plain Persian with cause + next step; no crashes, blank screens, raw exceptions,
or fake zeros.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Any feature touching network, permissions, storage, FFI, service, import.
- Crash/ANR/beta defect fixes.

## Inputs to read first
- docs/01 failure modes, docs/10 section 14 edge cases, skills/privacy-offline,
  skills/accessibility-rtl.

## Workflow
1. Enumerate failure modes per feature before coding: airplane, no SIM, dual-SIM, VPN, captive
   portal, IPv6-only, DNS hijack, metered, roaming, permission denied/revoked, process death,
   rotation, low battery, Doze, OEM killers, clock/Jalali boundaries.
2. Map Rust CoreError codes to localized plain messages with retry/next-step; raw strings/stack
   traces never reach UI.
3. Partial results labelled partial (ناتمام); unavailable metrics labelled unavailable; estimates
   labelled estimates; never fake zero/success.
4. Retry actually retries; deep-link fallbacks have manual-path text; denied permission keeps app
   useful.
5. Crash safety: catch_unwind at FFI, local crash capture user-shared, safe-mode after repeated
   crashes, migration fallback with honest message.

## Checklist (before claiming done)
- [ ] Every failure mode has designed state + screenshot/fixture test.
- [ ] Error copy: what happened, why likely, what to do — three short lines max, fa first.
- [ ] No blank screen, infinite spinner, or dead button path exists.
- [ ] State survives rotation/process death correctly.

## Pitfalls (known traps in this domain)
- Generic 'خطایی رخ داد' with no cause or next step.
- Treating permission denial as fatal wall instead of degraded mode.
- Hiding partial failure inside a success-looking result.
- Retry button that only dismisses the error.

## Verification
- State screenshot matrix green; error-path UI tests green.
- Forced-failure fixtures (offline/captive/denied) exercised in CI.

## Lessons learned

2026-12-24 (stage 04): permission denial and settings-intent failure render a plain fallback instruction inside the card instead of crashing or blocking onboarding.

2026-12-24 (stage 12): Quiet-hours suppression is deferred, not dismissed; tests must assert the next daytime check emits the warning. Without usage access, user-entered plan usage remains the explicitly available fallback.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 04): Permission denial is a first-class state, not an error: card shows inactive chip + honest degradation line + settings/manual fallback; no nag loop because onboarding completion and coach dismissal are persisted.

2026-12-24 (stage 05): Missing READ_PHONE_STATE degrades the hero to transport-only/unknown RAT instead of requesting a permission or crashing; captive portal/VPN/airplane each show icon+text guidance.

2026-12-24 (stage 07): Upload endpoint refusal/stall marks only upload as ناموفق with reason while keeping download result; cancel during upload keeps download partial and is labelled uncompleted.

2026-12-24 (stage 09): All-skipped/UDP-blocked/TCP-fallback and suspicious-answer states are explicit plain-language states; settings intent failure shows manual path text.

## Lessons learned
2026-12-24 (stage 16): Episode detection closes on kind change or recovery; gaps >30s between foreground samples are marked inferred instead of pretending continuous monitoring; store stays local and bounded.

2026-12-24 (stage 21): Guardian states: off, active, stale (killed/force-stopped/OEM with kind explanation), fallback (Android 15 timeout/boot WorkManager), notifications denied hint, Android 15 onTimeout graceful fallback; no crash on FGS refusal. Boot receiver handles BOOT_COMPLETED + MY_PACKAGE_REPLACED and routes Android 15+ to fallback.

2026-12-24 (stage 23): Import errors are distinct localized codes: not-bundle (1011), newer app (1012), corrupt/truncated (1013), too large (1014), plus apply-failed; validation happens before writes so corrupt files never half-apply and share-target absence offers save-PNG fallback.

2026-12-24 (stage 24): Privacy wipe has explicit IDLE/CONFIRM/WORKING/DONE/FAILED states; failure offers retry and never claims success because WipeManager re-reads inventory and returns null if anything remains; permission rows show granted/denied text+icon with settings fallback.

2026-12-24 (stage 27): Unified empty/error/loading visuals via NnEmptyState/NnErrorState/NnSkeleton with one clear CTA/retry; skeleton matches card shape and stays static under reduced motion; CI gate check-ui-states.sh rejects bare unlabelled progress indicators.

2026-12-24 (stage 29): Crafted intents/deep links and malicious import files now have regression tests producing reified null/typed-error states only; no parser/input path throws raw exceptions.

2026-12-24 (stage 32): Crash prompt and safe mode are designed states (view/share/delete/dismiss; safe mode skips guardian scheduling and continue disables guardian); reports are scrubbed locally and never uploaded; ANR watchdog is log-only with an 8 s conservative threshold.

2026-12-24 (stage 33): Help search empty state uses shared NnEmptyState with a printed hint example; malformed/missing deep-link article id falls back to article list instead of blank screen.
