# Stage 03 — Persian-first i18n, RTL, fa/en/ru, numerals

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Make Persian the complete, default, RTL-correct language with full English and Russian, a Persian-
numerals toggle, Jalali date formatting hooks, and string-resource discipline that makes
untranslated or hardcoded text a CI failure.

## User value
Amin's users think in Persian; a half-English UI with broken RTL instantly reads as foreign and
untrustworthy. Complete fa/en/ru from the foundation means no stage later ships English-only
strings.

## Scope
- String resources: values-fa (default/main), values-en, values-ru; every user-visible string via
  resources, plurals handled per language (fa/en/ru plural rules differ), placeholders typed and
  ordered correctly for RTL.
- Locale selection: follow system by default, in-app override (فارسی/English/Русский) persisted,
  applied without process restart bugs; layout direction flips correctly, icons that must mirror do,
  icons that must not (charts, gauges) do not.
- Numerals: Persian digits (۰۱۲۳…) toggle independent of language, applied to
  metrics/dates/percentages through one formatter API; Latin digits inside Persian text (IP, DNS,
  SSID) stay LTR-isolated with bidi controls.
- Formatters in one place: bytes (KB/MB/GB with fa labels), bitrate (Mbps), ms, percent, Jalali
  dates (full conversion stage 11, formatter API + tests here), relative time (امروز/دیروز).
- CI checks: missing-translation lint (all locales complete), hardcoded-string lint, screenshot
  matrix extended to ru.

## Non-scope (explicitly not this stage)
- No new screens or features; existing shell strings fully localized only.
- No operator/plan content (stage 11) beyond formatter readiness.

## Prerequisites
Stage 02 shell green. Translation approach decided: fa written first (source of truth for meaning),
en/ru translated from fa, glossary file started (docs/glossary or strings comments) for terms like
پینگ، جیتر، مصرف.

## Skills and tools to read/use
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Android lint (MissingTranslation, HardcodedText), screenshot tests, ICU/plural rules reference, Jalali conversion test vectors.

## Implementation tasks (in order, small steps)
1. Extract every existing string to resources; write fa first, then en, then ru; add glossary for
   recurring technical terms with plain-Persian explanations.
2. Implement LocaleManager + numeral formatter + unit/date formatters as pure Kotlin (plan/Jalali
   math that is hot or shared moves to Rust in stage 11; formatting stays UI-side).
3. Bidi safety: wrap IPs/hostnames/SSIDs/numbers-in-Latin with Unicode isolates in a helper; test
   mixed strings (سرور 1.1.1.1 در تهران) render in correct order in screenshots.
4. Settings entry for language + numerals (quiet, in تنظیمات placeholder becoming real minimal
   settings screen).
5. Enable lint gates: MissingTranslation=error, HardcodedText=error in app code; screenshot matrix
   fa/en/ru light/dark.
6. TalkBack language: content descriptions localized; locale-aware TTS hint where Android allows.

## Files/modules likely touched
- android/app/src/main/res/values-fa/strings.xml, values-en/, values-ru/ (+ plurals)
- ui/i18n/{LocaleManager,Formatters,Bidi}.kt, ui/settings/SettingsScreen.kt (language/numerals)
- docs/glossary.md (fa/en/ru terms), CI lint config

## UX details
- Language picker shows each language in its own script (فارسی / English / Русский) with a gentle
  animated selection; switching animates layout flip without jank or restart flash where possible.
- Persian numerals toggle previewed live (۱۲۳۴۵۶۷۸۹۰ vs 1234567890) so the choice is obvious without
  reading instructions.
- No string is jargon-only: پینگ always paired with plain explanation on first use per screen (تأخیر
  پاسخ).

## Edge cases (each needs a designed state, never a crash or blank screen)
- Russian long strings overflow cards designed for fa: screenshot ru at 1.3x font, allow wrapping,
  never ellipsis on main choices.
- Plural edge cases: 1 روز / ۲ روز / ۵ روز, ru 1 день/2 дня/5 дней — tested per locale.
- System locale fa but numerals Latin (common in Iran): defaults respect that combination.
- RTL + LTR chart axes: time axis direction decided deliberately (stage 13) and documented, not
  accidental.

## Tests to add
- Formatter unit tests: bytes/bitrate/percent/numerals/Jalali vectors including leap years and month
  boundaries.
- Lint gates prove zero missing translations and zero hardcoded strings.
- Screenshot matrix 3 locales x light/dark; bidi fixture strings screenshot-verified.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- MissingTranslation and HardcodedText are errors; ru screenshots added to artifacts.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + screenshot artifacts in fa/en/ru + glossary committed; PROGRESS cites locales complete
(string count per locale equal).

## PROGRESS.md entry
Update the stage 03 row to: `| 03 Persian-first i18n, RTL, fa/en/ru, numerals | done | <short SHA> | green <run URL or id> | fa/en/ru complete, RTL + numerals toggle; lint/screenshots green |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Machine-translated ru/en sounding wrong: keep strings short/plain, glossary-driven; flag for human
  review in PROGRESS rather than claiming perfection.
- Locale override restart loops on some OEMs: test configuration-change path, fall back to activity
  recreate.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
