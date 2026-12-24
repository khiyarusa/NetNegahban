# Skill: diagnosis-rules

Explainable rule-based diagnosis (چرا کنده؟) and recommendations: ranked causes with
evidence/confidence/fix steps, healthy result first-class, safe reversible guidance, before/after
verification.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Diagnosis wizard, rules/thresholds, recommendation generation or guidance content.
- Gaming/readiness score interpretation wording.

## Inputs to read first
- docs/10 sections 9/18, docs/03 thresholds, skills/signal-analysis, skills/wifi-analysis,
  skills/dns-benchmark, skills/measurement-engines.

## Workflow
1. Rules in nn-diagnosis: each with trigger thresholds, evidence values, confidence from evidence
   strength, false-positive guards, fix-step ids; documented in code + docs.
2. Trivial causes first (airplane, captive portal, no service, plan exhausted); ranking confidence x
   impact; max 3 primary recommendations.
3. Check sequence: parallel local checks, sequential mini-probes, per-check timeout, partial results
   labelled, data use disclosed, cancellable, <30s.
4. Evidence sentences generated from real values fa/en/ru; confidence words (احتمال زیاد/متوسط/کم);
   healthy outcome celebrated with good numbers.
5. Recommendations safe/reversible with undo, expected-effect honesty, deep-link + manual fallback,
   re-test before/after comparison admitting no-change.
6. Scenario fixtures per rule positive/negative/borderline + multi-cause + healthy; assert top cause
   and confidence band.

## Checklist (before claiming done)
- [ ] Every rule has fixtures and documented thresholds.
- [ ] Missing-permission checks skipped+labelled, confidence reduced.
- [ ] No silent settings changes; APN guidance caution + undo.
- [ ] Dismissal/snooze respected; no nagging.
- [ ] Diagnosis saved without neighbour SSID/BSSID.

## Pitfalls (known traps in this domain)
- Wrong confident top cause — conservative confidence, evidence always visible.
- Inventing a problem when healthy to look smart.
- Black-box score without components; always breakdown.
- Guidance steps wrong for OEM/Android version; variants + fallback text.

## Verification
- Scenario suite green; wizard/result/healthy screenshots fa/en.
- Recommendation content completeness (fa/en/ru steps+undo) CI check green.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

## Lessons learned
2026-12-24 (stage 17): Keep rules ranked by explicit score, cap top causes, return stable ids + evidence values + fix ids; Kotlin owns all localized wording; healthy is first-class empty report.
2026-12-24 (stage 18): Recommendations derive from diagnosis cause ids, dedupe by id, cap primary at 3 and put rest under More; every recommendation carries effort/risk/expected effect and a verify step.
