# Stage 16 — Outage and quality log, timeline

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
An outage/quality log: detect and record connection loss, captive-portal episodes, and severe
quality drops with start/end/duration and context, presented as a calm timeline users can show their
operator or ISP as evidence.

## User value
'از دیروز اینترنت هی قطع می‌شه' becomes proof: dated, timed episodes with duration and network
context — useful for support calls and for seeing patterns (every night 21:00).

## Scope
- Detection inputs: connection-state transitions (stage 05), validated-internet loss vs transport
  loss distinction, quality-drop events (signal collapse, repeated probe failure when monitor runs
  stage 21; in this stage, while app/foreground checks run + on-open gap inference labelled as
  inferred).
- Rust episode logic: debounce flaps into episodes, merge close episodes, classify (قطعی کامل/بدون
  اینترنت با اتصال/کیفیت خیلی بد), duration/statistics (count, total downtime, worst hour); pure +
  sequence-tested.
- Storage in Room history DB; timeline UI grouped by Jalali day, episode cards (start, duration,
  network, operator), summary header (این هفته: ۵ قطعی، مجموع ۴۲ دقیقه), pattern hint when regular.
- Honesty labels: measured while app active vs inferred gap; monitoring limits explained until stage
  21, then updated.

## Non-scope (explicitly not this stage)
- No background service yet (21) — no claiming 24/7 detection before it exists.
- No automatic complaint submission to operators; evidence view/export is stage 23.

## Prerequisites
Stages 05, 13 green (state engine, history DB).

## Skills and tools to read/use
- `skills/diagnosis-rules/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/usage-stats/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Rust episode state machine + proptest, Room, fake event-sequence fixtures.

## Implementation tasks (in order, small steps)
1. Episode state machine in Rust with debounce/merge/classify; property tests (durations sum, no
   overlap, flap collapse).
2. Recorder wiring from ConnectionMonitor + on-open gap inference with inferred label; storage +
   retention shared with history.
3. Timeline UI: day groups (Jalali), episode cards animated in, summary + pattern hint, empty state
   ('قطعی ثبت نشده — خبر خوبیه!').
4. Detail sheet per episode: context (transport/operator/signal before-after if known), plain
   classification explanation.

## Files/modules likely touched
- core/crates/nn-core/src/outage.rs
- data/history outage entities/DAO, ui/outage/{OutageScreen,EpisodeCard}.kt, strings fa/en/ru

## UX details
- Timeline calm, not alarming: episodes as tidy cards, summary sentence first, pattern hint helpful
  ('بیشتر قطعی‌ها ساعت ۹ شبه').
- Inferred episodes visually distinct (dashed/برآوردی label) from measured ones.
- Empty state celebrates; monitoring-limit note one quiet line with link to enable guardian later
  (stage 21).

## Edge cases (each needs a designed state, never a crash or blank screen)
- Airplane mode user-initiated: recorded as حالت پرواز, excluded from outage stats, labelled.
- Reboot/process death gap: inferred episode boundaries labelled approximate.
- Flapping Wi-Fi (10 drops/minute): merged episode with flap count, not 10 cards.
- Clock change during episode: monotonic duration, wall-clock display annotated.

## Tests to add
- Rust: episode sequences (flap, merge, airplane, captive) + properties.
- Room: episode queries by day/range.
- Screenshots: timeline, summary, empty, inferred episode fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Episode logic property tests green; screenshot matrix green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + timeline screenshots + episode-logic summary in PROGRESS.

## PROGRESS.md entry
Update the stage 16 row to: `| 16 Outage and quality log, timeline | done | <short SHA> | green <run URL or id> | Outage log + timeline with honest labels complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- False outage claims erode trust: conservative debounce, classification evidence stored, inferred
  clearly labelled.
- Battery: no polling added in this stage; events only.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
