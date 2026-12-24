# Skill: signal-analysis

Mobile signal interpretation: RSRP/RSRQ/SINR/band/RAT per operator and SIM, plain quality bands with
published thresholds, congestion hints, walk-test, unavailable-metric honesty.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Signal screen, connection hero quality, diagnosis signal rules.
- Threshold table or band/operator normalization changes.

## Inputs to read first
- docs/03 signal thresholds, docs/10 section 7, skills/diagnosis-rules.

## Workflow
1. Collect via TelephonyManager CellInfo/SignalStrength with API feature detection; normalize
   operator names (همراه اول/ایرانسل/رایتل/شاتل موبایل) with raw fallback.
2. Validate ranges; out-of-range/bogus OEM values become unavailable with note, never displayed as
   fact.
3. Interpret in Rust: per-RAT quality bands, combined verdict (strength/quality/noise), good-
   RSRP+bad-SINR = congestion hint; boundary tests every threshold.
4. UI verdict first, metric cards with gauges + plain analogy + 'چی کار می‌تونم بکنم؟', raw dBm in
   detail, unavailable = calm grey card with reason.
5. Dual-SIM tabs with default-data marked; hysteresis against handover flicker; timeline markers for
   handovers.

## Checklist (before claiming done)
- [ ] Thresholds published in docs/03 with rationale; verdict labelled interpretation.
- [ ] Unavailable metrics never zero/blank/faked.
- [ ] Airplane/no-SIM/no-service/emergency-only distinct states.
- [ ] Permission degradation (no location) labelled with education path.

## Pitfalls (known traps in this domain)
- Trusting bars instead of RSRQ/SINR for congestion story.
- 5G NSA/SA mislabelling from Android reporting; label what is reported.
- Analogies that are plain but wrong; review accuracy.

## Verification
- Band-boundary + verdict-matrix tests green.
- Signal screenshots: good/congested/unavailable/dual-SIM fa/en.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 05): Android 12+ `PhoneStateListener` and older cell APIs have permission/OEM quirks; mapper catches SecurityException and degrades to transport-only with unknown quality rather than inventing bars. First telephony observation is accepted immediately, later level changes require 2 samples + 3s hysteresis in Rust to avoid flicker.

## Lessons learned
2026-12-24 (stage 15): Metric bands and combined verdict live in nn-core with Option metrics so unavailable SINR stays calm/unknown; CellInfoNr needs API guard + lint suppression, fallback to level-only state.
