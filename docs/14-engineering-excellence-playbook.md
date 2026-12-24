# 14 — Engineering Excellence Playbook — NetNegahban (نگهبان اینترنت)

> Status: **normative working method**. How stages are executed, verified, and handed over so the
> result is the best achievable: fastest Rust core, lively spacious Persian UI, weak-phone light,
> offline/private, honest numbers. Read with `AGENTS.md` (golden rules) — this doc operationalizes
> them; it never overrides them.
> Docs map: `00` vision · `01` architecture · `02` UI/UX · `03` measurement science · `04` Iran
> operators/plans · `05` privacy/security · `06` performance budgets · `07` testing/QA · `08` release
> · `09` auto-continue · `10` deep specification · `11` Rust max speed & tools · `14` this playbook.

---

## 1. Roles & boundaries

| Role | Does | Never |
|---|---|---|
| Amin (owner) | Direction, taste, owner items (signing keys, store accounts, final beauty judgment) | — |
| Muse (supervisor) | Exhaustive docs/specs/prompts, supervision, verification, reporting | Write product code; claim done without artifact |
| Building agent | All programming, tests, CI fixes, `PROGRESS.md` evidence | Wait for approval except real blockers; stub/fake/inflate |

Real blockers only: secret/account needed, irreversible action, direction change, contradictory spec.
Everything else: decide logically, document decision, proceed. Obvious questions are not asked;
genuinely open design choices with real tradeoffs are asked once, with options + recommendation.

## 2. The stage loop (every stage, no exceptions)

```
1 READ    stage brief + relevant docs sections + skills/<domain>/SKILL.md (11 §7 map)
2 PLAN    files to touch, tests to write, risks/edge cases from 01 §13; small steps listed
3 BUILD   code in correct module (01 §3); Rust truth / Kotlin Android; no stubs
4 TEST    unit/property/UI/screenshot/contract as applicable (07); run via CI, not weak server
5 PUSH    commit per stage (conventional message §6), push, watch CI on that exact SHA
6 FIX     red CI → read real log → fix first, same stage; never weaken tests/thresholds silently
7 VERIFY  artifact check: screenshots for UI, APK/AAB for packaging, numbers for perf (06)
8 RECORD  PROGRESS.md row: stage, SHA, CI link/result, evidence, size/perf deltas, known gaps
9 LEARN   update skill file with lessons; update docs if behaviour changed (same commit)
```

Stage done ⟺ pushed commit + green CI on that commit + `PROGRESS.md` evidence + artifact verified.
Agent claim, local build, or docs alone = not done. If stuck circling a bug > 20 min: note in
`PROGRESS.md`, park it, move to next independent step; supervisor restarts/continues dead or
stuck-thinking agents (thinking level High for building agents).

### 2.1 Stage map (00–39) with excellence focus

| Stages | Theme | Excellence bar |
|---|---|---|
| 00–01 | Repo/CI skeleton, Rust workspace + FFI + errors | Gates wired before features; FFI contract tests from day one |
| 02–04 | Compose shell, design tokens, fa/en/ru RTL, onboarding | Screenshot matrix from first screen; beginner < 60 s |
| 05 | Live connection state | Honest degraded states per device capability |
| 06–09 | Speed up/down, bufferbloat, ping/jitter/loss, DNS | Science per `03`; fake-server tests; data caps enforced |
| 10–13 | Per-app usage, Iran plans, warnings, history/charts | Jalali correctness property-tested; permission education |
| 14–15 | Wi-Fi, mobile signal deep dive | Plain-Persian explanations; walk-test lively + cheap |
| 16–20 | Outage log, diagnosis, recommendations, gaming/call/stream scores | Explainable rules; evidence + confidence; no fake single score |
| 21–22 | Background guardian, widgets/tile | Battery budget gate; OEM-kill honesty |
| 23–24 | Export/import/share, privacy wipe | Parser fuzzed; wipe verified; egress checks |
| 25–27 | Accessibility, animation system, spacious polish | TalkBack/large-font/reduced-motion; every control animated |
| 28 | Performance budgets, weak-phone mode | Macrobenchmark + Baseline Profile; budgets as gates |
| 29 | Security hardening | Audit/deny/fuzz/permission review vs `05` |
| 30 | Testing consolidation | Coverage, flake elimination, matrix completion |
| 31 | Release pipeline | APK/AAB/checksums/signing notes per `08` |
| 32 | Beta hardening | Crash-free, ANR watch, real-device pass |
| 33 | Docs/help/FAQ Persian | Help offline, plain language, honest limits |
| 34–35 | Final QA, store assets, 1.0 verification pack | `08` §6 pack recorded with numbers |
| 36 | v2 backlog freeze | Ideas parked, not smuggled into v1 |
| 37–38 | Accessibility + performance final audits | Independent re-check vs `02`/`06`, fix-first |
| 39 | Ship verification & handover | Published artifact smoke, owner items status, docs current |

Do not reorder stages to do fun UI before measurement truth, or release before QA. Dependencies in
briefs win; skipping a stage requires ADR + supervisor note.

## 3. Definition of done (checklist pasted into every stage PR/commit notes)

- [ ] Acceptance criteria from brief each mapped to test/screenshot/artifact evidence.
- [ ] Correct modules (`01` §3.1); no Kotlin measurement logic; no feature→feature deps.
- [ ] Errors typed end-to-end; Persian designed states for loading/empty/error/permission/offline.
- [ ] Cancellation + timeouts on new async work; concurrency bounded; no main-thread I/O.
- [ ] fa-RTL primary + en + ru complete; Persian numerals; TalkBack; 48 dp; reduced motion; large font.
- [ ] Animation on every new control/transition; weak-phone + reduced-motion variants; frame-checked.
- [ ] Budgets (`06`) green; size delta reported; criterion/macrobenchmark where applicable.
- [ ] Privacy (`05`): no new data/egress/permission/dependency without ADR + privacy screen update.
- [ ] Tests: unit/property/UI/screenshot/contract per `07`; regression test for every bug fixed.
- [ ] CI green on pushed SHA; `PROGRESS.md` evidence; docs + skill lessons updated same commit.
- [ ] Creator credit only discreet at end of About («Amin · Telegram @mozrd»), nowhere else.

## 4. Code excellence standards

### 4.1 Rust
Edition/toolchain pinned; `fmt` + `clippy -D warnings`; no `unwrap/expect/panic` in library paths;
`#![forbid(unsafe_code)]` in pure crates; checked arithmetic; integer units (`01` §4.1);
allocation-free hot loops (`11` §4); doc comments on public API with units/ranges/errors;
examples in doc tests for pure functions. Naming: domain language (bps, micros, jalali), no
abbreviation soup. Errors: `CoreError` taxonomy only across FFI.

### 4.2 Kotlin/Compose
ktlint + detekt + Android lint clean; immutable UiState; unidirectional flow (`01` §5.1);
no hard-coded user strings; start/end (not left/right) layout; stable keys in lazy lists;
state read late for animation; previews fa/en × light/dark × large font for every screen;
no `GlobalScope`, no `runBlocking` in product code, no swallowed exceptions (map to `UiError`).

### 4.3 Both
Small functions, one responsibility; delete dead code (no commented-out blocks); comments explain
*why* (constraint, tradeoff, bug history), not *what*; TODO only with stage/issue reference and
owner — TODO without reference fails review; no magic numbers (named constants with units);
consistent error/empty/loading patterns from design system, never bespoke per screen.

## 5. Review discipline (self-review before push; supervisor review after)

Reviewer checklist (agent applies to own diff first):
correctness vs brief + `03` science; edge cases `01` §13; concurrency/cancel races; allocation/
size/perf impact; privacy/permission/egress diff; i18n/RTL/a11y; test quality (would it catch the
bug?); docs/skill updates; `PROGRESS.md` honesty (gaps stated). Diff size: one stage = one logical
change; giant mixed diffs get split. Supervisor verifies server/OpenCode session itself, not GitHub
alone, and checks real artifact (UI screenshots/APK/numbers) before reporting done to Amin.

## 6. Git & CI discipline

- Commit per stage, message: `stage-NN: <imperative summary>` + body (what, why, evidence, gaps).
  Fix commits: `fix(stage-NN): ...`. Docs: `docs: ...`. No force-push to shared history without
  owner/supervisor agreement; never commit secrets, keystores, `.so` blobs, generated goldens
  without visual review, or large binaries.
- CI per `07` §9: lint → Rust host → bindgen/cargo-ndk/alignment/size → Kotlin unit/screenshot →
  assemble → instrumented/FFI → benches. Heavy jobs GitHub Actions only; 2 GB server = docs/prompts/
  supervision. Actions pinned by SHA; least-privilege tokens; caches optional for correctness.
- Red CI: read log, fix first, same stage/run where possible; flaky protocol `07` §5; threshold/
  test weakening only via ADR + owner-visible note. Green CI on exact SHA is the only green that counts.

## 7. Performance excellence loop

Measure → profile → fix top hotspot → re-measure → record. Budgets `06`; tools `11` §8
(criterion, macrobenchmark, Baseline/Startup Profiles, Perfetto, size script, LeakCanary).
Weak tier is reference; emulator labelled emulator; real-device numbers per release.
Animation liveliness and performance are both gates — never trade one away silently; weak-phone
mode simplifies effects while staying beautiful (`06` §9).

## 8. Privacy/security excellence loop

Data inventory `05` §2 is closed: new data/egress/permission/dependency = ADR + privacy screen +
store declaration update + `05` §11 verification. Dependency audit/deny + banned-category scan +
egress/host-allowlist checks in CI. Parsers fuzzed. Logs/reports identifier-free with tests.
Signing owner items tracked in `08` §4; unsigned labelled unsigned.

## 9. UX excellence loop (Amin's taste, operationalized)

Home = 3 choices, spacious, one hero metric per screen, progressive disclosure; springs/micro-
interactions everywhere, reduced-motion respected; deep teal + warm amber, AA+ contrast, icon+text
status (never colour alone); Vazirmatn fa, Persian numerals option; plain Persian explanations with
«چرا؟» for every score/verdict; empty/error/permission states designed, delightful, never dead ends.
Judge from screenshots/recordings on fa-RTL weak-tier rendering — crowded/dry/cluttered fails the
stage even if code is correct. First success < 60 s without help is a test, not a slogan.

## 10. Documentation excellence

Docs are normative and current: behaviour change + doc change same commit; stage briefs reference
doc sections; ADRs in `docs/adr/` for boundary/dependency/permission/schema decisions (`01` §16);
help/FAQ Persian plain language offline in-app; changelog fa+en user language + technical appendix;
`PROGRESS.md` is evidence log (SHA, CI, artifacts, numbers, gaps), not marketing. Exhaustive where
it prevents bugs (contracts, edge cases, budgets), concise where repetition adds nothing — no padding,
no inflated counts, honest unknowns labelled unknown.

## 11. Failure recovery & supervision

- Agent dead/idle/stuck-thinking > 20 min → supervisor continues/restarts with small-step prompt:
  think briefly, smallest next step, park circling bug in `PROGRESS.md`.
- Red CI → fix-first forced in same run; supervisor reads failure log, not just status colour.
- Build server weak (2 GB): never heavy-build there; GitHub Actions does it; server OOM is a
  process bug, not bad luck.
- Data/DB corruption, OEM kills, permission revocation, network switch mid-test: designed states
  (`01` §13) + tests, never crash loops.
- Release incident: `08` §8 hotfix/rollback; privacy incident: `05` §12 disclose + fix + regression.
- Overnight/autonomous stretches: supervisor uses best logical judgment inside agreed scope,
  queues next stage when one finishes, never codes product code itself, reports simply.

## 12. Metrics that matter (tracked in PROGRESS.md per release)

Cold start TTID/TTFD (device labelled), frame p95 in journeys, APK/AAB/`.so` sizes, idle/test PSS,
guardian battery/day, criterion bench trends, test counts + coverage by area, screenshot matrix
completeness, crash/ANR local records in beta, stage cycle time, CI duration/flake count.
Vanity metrics banned: inflated line counts, fake user numbers, unmeasured "30 % faster" claims.

## 13. Anti-patterns (instant stage failure)

Stub/fake feature presented as done · inflated counts · measurement logic in Kotlin · per-sample FFI ·
`panic=abort` across FFI · analytics/tracker dep (even transitive) · silent DNS/settings change ·
operator credential ask/scrape · VPN/circumvention creep · crowded home screen · dead unanimated UI ·
hard-coded strings / broken RTL · raising budgets or deleting tests to go green · heavy build on
2 GB server · waiting for approval on obvious decisions · claiming device results from emulator ·
creator credit anywhere except discreet About ending.

## 14. Handover (stage 39 and any pause)

Repo state: all stages' SHAs + CI evidence in `PROGRESS.md`; docs current; skills lessons updated;
release artifacts + checksums + signing state; owner items open list (`08` §4); known issues honest;
v2 backlog frozen (stage 36) with rationale; how to build/verify from clean checkout (CI workflow
names, toolchain pins); how to run QA matrix (`07` §8). A new agent/human must be able to continue
from docs + `PROGRESS.md` alone without tribal knowledge.

## 15. Excellence acceptance (whole project)

- [ ] Beginner succeeds < 60 s, fa-RTL, weak phone, no help.
- [ ] Numbers honest, labelled, reproducible; diagnosis explainable in plain Persian.
- [ ] Budgets (`06`) met on weak tier with recorded evidence; UI alive at 60 fps.
- [ ] Privacy promise (`05` §1) literally true and verified (`05` §11).
- [ ] Release artifacts verified post-publish (`08` §6); owner items explicit.
- [ ] Docs/skills/`PROGRESS.md` sufficient for handover without the original agent.
