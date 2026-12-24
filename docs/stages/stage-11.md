# Stage 11 — Data plan model: Iran operators presets

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
The data-plan model for Iran: presets for همراه اول، ایرانسل، رایتل، شاتل موبایل plus fully custom
plans; volume, Jalali start/end, night/free quotas, rollover, shared/multi-SIM; pace prediction and
predicted end date computed in Rust with exact Jalali calendar math.

## User value
'چقدر از بسته‌ام مونده و تا کی می‌رسه؟' answered at a glance with a plan ring — the daily reason to
open NetNegahban even when internet is fine.

## Scope
- Rust nn-plan: Plan model (volume bytes, Jalali period, night-quota window+volume, rollover rules,
  shared SIMs), Jalali<->Gregorian conversion exact (leap years), pace prediction (used/day,
  predicted exhaustion date, required slowdown), remaining computation from usage inputs; all pure +
  property-tested.
- Operator presets: names, typical plan shapes as editable templates (never claimed as live offers),
  USSD/app guidance shown as text only; custom plan always available; multiple plans (dual-SIM) with
  active-plan selection.
- UI: plan setup wizard (operator -> volume -> dates with Jalali picker -> night quota optional ->
  review), plan ring hero on مصرف من (remaining GB, days left, predicted end), edit/renew flows.
- Manual usage adjustment: user can correct 'مصرف تا الان' from operator SMS/app figure; adjustment
  stored as offset with date, reconciliation explained (phone measure vs operator measure).

## Non-scope (explicitly not this stage)
- No operator account login/scraping/USSD auto-dial; guidance text only, never credentials.
- Warnings/notifications are stage 12; history charts 13.

## Prerequisites
Stages 03 (Jalali formatters), 10 (usage totals) green. Jalali algorithm reference + test vectors
(known dates incl. leap years 1399/1403/1408) prepared.

## Skills and tools to read/use
- `skills/iran-plans-jalali/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Rust proptest (Jalali round-trip), Compose Jalali date picker built in-house (no heavy dep), screenshot fixtures.

## Implementation tasks (in order, small steps)
1. Implement Jalali conversion + date arithmetic in nn-plan with exhaustive round-trip property
   tests over 1300-1500 SH and known-vector tests.
2. Plan math: remaining, pace (trailing window + whole-period), predicted end with confidence
   wording inputs, night-quota accounting rules documented (what counts when), rollover cap
   handling.
3. Preset catalogue data (operator, template volumes/durations labelled 'قالب قابل ویرایش، نه
   پیشنهاد خرید'), custom plan, multi-plan storage (Room).
4. Wizard UI spacious: one question per screen, big numeric input with Persian numerals, Jalali
   picker animated, review card; edit/renew/reset flows.
5. Plan ring component (animated arc, count-up remaining, days-left chip, predicted-end sentence:
   'با این سرعت، بسته‌ات ۳ روز زودتر تموم می‌شه').

## Files/modules likely touched
- core/crates/nn-plan/src/{jalali,plan,pace}.rs
- ui/plan/{PlanWizard,PlanRing,JalaliPicker}.kt, data/plan storage, strings fa/en/ru

## UX details
- Wizard feels like a conversation, not a form: one big question, big input, ادامه; defaults
  sensible (30 days, today start).
- Ring hero: remaining is the biggest number on مصرف من; colour shifts calm->amber->red with
  icon+text, never colour alone.
- Prediction in plain words with date in Jalali (مثلاً ۱۸ آذر) and honest 'تقریبی' label.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Plan period crossing Jalali new year/leap Esfand: arithmetic exact, tested.
- Night quota window crossing midnight: accounting rule explicit, boundary tests.
- User enters volume in GB vs MB confusion: unit toggle with live conversion preview.
- Plan already expired / starts in future: designed states, ring shows correct message.
- Dual-SIM two plans: switcher clear, totals never mixed.

## Tests to add
- Rust: Jalali vectors + round-trip property, pace prediction on synthetic usage (steady, bursty,
  zero), night-quota boundaries.
- UI: wizard completion paths (preset, custom, edit, renew), screenshots fa/en light/dark.
- Storage migration test for plan schema v1.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Jalali property tests green; wizard screenshot matrix green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + wizard/ring screenshots + Jalali test-vector summary in PROGRESS.

## PROGRESS.md entry
Update the stage 11 row to: `| 11 Data plan model: Iran operators presets | done | <short SHA> | green <run URL or id> | Iran plan model + Jalali + pace prediction complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Preset templates mistaken for live offers: labelled templates, dated, editable; no prices claimed.
- Operator counting differences (rounding, night rules): manual offset + honesty copy mitigate.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
