# Auto-continue protocol — NetNegahban نگهبان اینترنت

This document is the operating loop for the building agent. It exists so the build runs
stage after stage without waiting for approval, without drifting, and without ever
claiming done on a claim. Muse supervises and writes docs; the building agent writes
all code. Amin decides direction; inside an approved direction, decide the obvious
logically and keep moving.

## 1. The loop (stages 00-39, in order)

For each stage N from 00 to 39:

1. **Read before writing.** `AGENTS.md`, this document, `docs/10-deep-specification.md`,
   `docs/12-product-experience-blueprint.md`, `docs/13-android-platform-and-measurement-research.md`,
   `docs/14-engineering-excellence-playbook.md` (relevant sections), `docs/stages/stage-N.md`
   completely, and every skill the stage doc lists
   (`skills/*/SKILL.md`). If a stage doc and `AGENTS.md` conflict, `AGENTS.md` wins and
   the conflict is noted in `PROGRESS.md`.
2. **Check the starting state.** Previous stage row in `PROGRESS.md` is `done` with a
   SHA and green CI, or explicitly `partial` with the parked item named. Working tree
   clean. If CI on the current head is red, fixing it is the only task (section 3).
3. **Plan in small steps.** Break the stage doc's implementation tasks into the
   smallest verifiable increments. Short reasoning, small steps, tests first where
   feasible. Think High on design decisions (thresholds, algorithms, boundaries);
   do not burn long reasoning on mechanical code.
4. **Implement completely.** No stubs, no fake data, no inflated counts, no
   English-only strings, no measurement logic in Kotlin, no silent settings changes.
   Every screen gets loading/empty/error/permission/offline states. Persian (fa, RTL)
   first, en/ru complete in the same stage.
5. **Test locally only lightly.** The build server is weak (2GB RAM). Local
   `cargo check`/targeted unit tests if cheap; heavy builds, emulator tests,
   screenshot matrices and release builds run on GitHub Actions only.
6. **Commit and push the stage.** One stage = one commit (message:
   `stage-NN: <summary>`), plus fix-first commits if CI goes red. Never batch two
   stages into one commit; never leave a stage uncommitted overnight.
7. **Verify CI green on that commit.** Use `gh run list` / `gh run view` /
   `gh run view --log-failed`. Green means every gate job green on the pushed SHA:
   docs, Rust (fmt/clippy/test/audit/bench), Android (lint/unit), screenshots,
   size/perf/privacy/security gates as applicable to the stage.
8. **Record evidence in `PROGRESS.md`.** Stage row: status, short SHA, CI run id/URL,
   and concrete evidence (screenshot artifact names, fixture accuracy numbers,
   budget measurements, test counts). Evidence must be checkable by Amin or Muse
   without trusting the agent's word.
9. **Update skills with lessons.** Append one dated factual line to each used skill's
   `## Lessons learned`: what surprised, what broke, what to do differently.
10. **Continue immediately to stage N+1.** Do not wait for approval, praise, or a
    check-in. The only stops are real blockers (section 5).

## 2. Definition of done (every stage, no exceptions)

A stage is done **only** when all of these are true:

- Code + tests + docs/strings (fa/en/ru) for the stage are committed and pushed.
- CI is green **on that commit** (not on a later unrecorded fix).
- `PROGRESS.md` row carries SHA + CI evidence + concrete artifacts/numbers.
- UI stages have screenshot artifacts (fa RTL + en, light/dark) that were actually
  looked at, not merely produced.
- No test, threshold, budget, or gate was weakened to reach green. Any deliberate
  threshold change is justified in the commit message and `PROGRESS.md`.
- Golden rules hold: max 3 main choices, spacious/tidy, lively animated with
  reduced-motion respected, honest numbers, offline/private, weak-phone budgets,
  creator credit only discreetly at the end of About (`Amin · Telegram @mozrd`).

If any item is false, the row says `partial` and names exactly what is missing.
`partial` is honest and acceptable; fake `done` is failure.

## 3. Red CI protocol (fix first, always)

1. Stop new-stage work immediately. Red CI outranks every feature.
2. Read the real failure log (`gh run view --log-failed`). Never guess from the job
   name; never rerun blindly hoping for green.
3. Classify: code defect, test defect, flaky infrastructure, or gate/threshold issue.
   - Code/test defect: fix root cause, add regression test where the bug class allows.
   - Flaky: prove flakiness (same commit green on rerun + identified nondeterminism),
     fix the nondeterminism at the source (freeze clocks/animations, seed fixtures);
     quarantine only with an issue reference and expiry date in `PROGRESS.md`.
     Assertions are never auto-retried into green.
   - Gate issue: fix the gate if it is wrong, with justification recorded; never
     delete or weaken a gate to pass.
4. Fix in its own commit (`fix(ci): ...` or `stage-NN: fix ...`), push, verify green,
   then resume the loop. `PROGRESS.md` cites the final green SHA.

## 4. Stuck protocol (20-minute rule)

If circling one bug or design question for more than ~20 minutes:

1. Write down in `PROGRESS.md` (stage row note or a `## Parked` section): symptom,
   what was tried, current hypothesis, what would unblock it.
2. Park it and move to the next independent task in the stage, or mark the stage
   `partial` and continue to the next stage if dependencies allow.
3. Return to parked items at the next stage boundary or when new information arrives
   (CI logs, fixture results). A parked item is never silently forgotten: stages
   30/32/34 explicitly sweep parked/P2 items.
4. Prefer a smaller correct implementation over a grand stuck one. Shipping the
   honest subset with labelled limits beats blocking the whole build.

## 5. Real blockers (the only reasons to stop and ask)

Stop and surface to Amin/Muse only for:

- A secret, account, or signing key only the owner holds (document as owner item;
  unsigned GitHub release must never be blocked by it).
- An irreversible action (deleting the repo, force-pushing over published release
  assets, changing a published tag).
- A genuine direction change (new platform, monetization, removing a golden rule,
  adding tracking/account/cloud, VPN/circumvention features).
- A safety/legal risk that cannot be designed around (e.g. endpoint terms forbidding
  the planned test traffic with no alternative).

Everything else: decide logically, document the decision in `PROGRESS.md`, continue.
Obvious questions are not asked; consequential design choices inside the approved
direction are decided with High thinking and recorded.

## 6. Supervision interface (what Muse checks)

Muse supervises the server/OpenCode session itself plus GitHub, roughly every
15 minutes during active builds. To make supervision cheap and truthful:

- Keep the current stage, current step, and any parked item visible in `PROGRESS.md`
  or the session; an idle/dead/stuck-thinking session will be restarted or told to
  take small steps and skip the circling bug.
- Commit+push at every stage boundary so GitHub always shows the last verified state.
- Red CI will be read and fix-first will be forced in the same supervision run;
  pre-empt it by following section 3 yourself.
- Status reports to Amin are short, ordered, and evidence-based: stage, SHA, CI,
  what is next, any blocker. No inflated progress percentages.

## 7. Quality gates summary (enforced in CI, details in stage docs)

| Gate | Rule |
|---|---|
| Docs | Stages 00-39 + 18 skills present and non-stub; PROGRESS/AGENTS present |
| Rust | fmt, clippy `-D warnings`, tests, cargo audit, criterion bench regression <=10% |
| Android | lint (MissingTranslation/HardcodedText = error), ktlint/detekt, unit tests |
| Screenshots | fa/en (+ru text-heavy), light/dark, font scales; artifacts reviewed |
| Size/perf | Base APK <15MB, cold start <1.5s proxy, frame budgets, budgets.env single source |
| Privacy/security | Banned SDKs/endpoints, cleartext, log-scan, secret scan, manifest snapshot |
| Release | Tag == green commit, APK/AAB + SHA256SUMS verified, install smoke on published files |

## 8. Stage order and dependencies

Stages run 00 -> 39 in numeric order; the order encodes dependencies
(foundations 00-05, measurement 06-09, usage/plan 10-13, Wi-Fi/signal/outage
14-16, diagnosis/recommendations/scores 17-20, guardian/widgets/export/privacy
21-24, accessibility/animation/polish/perf/security 25-29, testing/release/beta
30-32, help/QA/release 33-35, backlog/audits/handover 36-39). Skipping ahead is
allowed only for a parked item's independent work, and `PROGRESS.md` must say so.
Later stages never depend on uncommitted work.

## 9. Finish line

The build finishes with **Release 1.0.0 verified** (stage 35): tag `v1.0.0` on the
green-CI commit, GitHub Release with APK + AAB + `SHA256SUMS`, checksums verified
after download, install/upgrade smoke-tested from the published files, fa/en
changelog, then backlog freeze (36), final accessibility (37) and performance (38)
audits, and ship verification + handover (39). After 39, stop: v2 starts only on
Amin's decision from the frozen backlog.

## 10. Non-negotiables recap

- Beginner brain never hangs; spacious, tidy, lively, animated, modern.
- Persian main (RTL perfect), en/ru complete, Persian numerals option, Jalali dates.
- Honest numbers only; estimates labelled; unavailable labelled; partial labelled.
- Rust for all hot paths; Kotlin/Compose UI + platform APIs only.
- Offline-first, private, no tracking/ads/account/cloud; network only for
  user-started, clearly labelled tests.
- Extremely light on weak phones; budgets are gates.
- Creator credit discreet, end of About only: `Amin · Telegram @mozrd`.
- Done = pushed + CI green + PROGRESS evidence. Everything else is a claim.
