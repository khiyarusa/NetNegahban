# Skill: iran-plans-jalali

Iran operator plans and Jalali calendar: presets (همراه اول، ایرانسل، رایتل، شاتل موبایل) as
editable templates, custom plans, night quotas, rollover, pace prediction, warnings — exact Jalali
math in Rust.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Plan model/wizard/ring, warnings, Jalali date handling anywhere.
- Operator preset or guidance (USSD/app) content updates.

## Inputs to read first
- docs/04-iran-operators-plans.md, docs/10 section 5, skills/usage-stats, skills/notifications-
  widgets.

## Workflow
1. Jalali conversion/arithmetic in nn-plan with known vectors + round-trip property tests 1300-1500
   SH incl. leap years (1399/1403/1408) and Esfand boundaries.
2. Plan model: volume, Jalali period, night window+volume, rollover cap, shared/multi-SIM; templates
   labelled editable, never live offers/prices.
3. Pace prediction: trailing + whole-period rates, predicted exhaustion Jalali date, confidence
   wording 'تقریبی'; manual usage offset reconciles operator figure.
4. Warnings state machine: 50/80/90/100 once per threshold per period + pace early warning;
   renewal/edit re-arms; quiet hours.
5. Guidance text only for USSD/app; never ask credentials, never scrape, never auto-dial.

## Checklist (before claiming done)
- [ ] Jalali vectors + round-trip properties green.
- [ ] Night-quota midnight-crossing accounting tested.
- [ ] GB/MB unit toggle with live preview; volume entry cannot silently mis-scale.
- [ ] Warning duplicates impossible (property test); combined jump = one notification.
- [ ] Presets dated/labelled templates; custom plan always available.

## Pitfalls (known traps in this domain)
- Gregorian month lengths leaking into Jalali period math.
- Week definition: fa week starts Saturday — document and test bucketing.
- Prediction presented as certainty; always approximate + pace basis shown.
- Operator counting differences blamed on user; offset + honesty copy.

## Verification
- nn-plan tests green; wizard/ring/warning screenshots fa/en.
- PROGRESS notes preset catalogue date and Jalali test coverage.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 07): Bufferbloat thresholds (A<=30,B<=60,C<=100,D<=150,E<=250,F>250 ms delta) live in nn-stats with boundary tests; Kotlin only renders grade ids and explanations.

2026-12-24 (stage 12): Only acknowledge thresholds actually delivered; combine jumps but keep quiet-hour events pending. Re-arm after plan edits via operator/volume/period/elapsed fingerprint.

2026-12-24 (stage 11): Jalaali-js break-year math needs JS-style signed modulo for leap detection (`(n+1)%33-1)%4` with -1 -> 4) and r.leap from the original year in d2j; verify 1403-12-30 leap and 1404-01-01 vectors. Presets are editable templates labelled as such, dated 2026-12-24; Jalali conversion stays in nn-plan.
