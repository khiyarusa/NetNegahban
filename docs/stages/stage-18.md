# Stage 18 — Recommendations engine: DNS, band, APN guidance

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Turn diagnosis into safe action: recommendation cards for DNS change (Private DNS guidance), Wi-Fi
channel/band change, mobile band/APN guidance, router placement, background-app management — each
with why, expected effect, exact steps, and undo path; never silent changes.

## User value
Knowing the cause is half; safe, reversible steps a beginner can follow without fear are the other
half. Honest expected-effect wording ('ممکنه پینگت بهتر بشه، سرعت دانلود عوض نمی‌شه') sets
NetNegahban apart from magic-booster apps.

## Scope
- Rust recommendation logic: from diagnosis + context, generate ordered recommendations {id,
  rationale evidence, expected effect, effort, risk, steps ids, deep-link kind}; deduplicate, cap at
  3 primary (beginner rule), rest under 'پیشنهادهای بیشتر'.
- Guidance content fa/en/ru: Private DNS setup (Android versions), Wi-Fi channel change generic
  router steps, 2.4/5GHz choice, APN check guidance per operator (view-only, warn before editing,
  screenshot-your-old-APN advice), band preference guidance where device settings allow, data-
  saver/background restriction steps per OEM.
- UI: recommendation cards with effort/effect chips, step-by-step sheet with progress checkboxes,
  'انجام دادم، دوباره تست بگیر' loop into diagnosis/speed test, dismiss/snooze per recommendation.
- Safety: every recommendation reversible, undo steps included; APN guidance carries explicit
  caution; no root/privileged tricks.

## Non-scope (explicitly not this stage)
- No automatic applying of DNS/APN/band changes; deep-links to system settings only.
- No affiliate/router purchase recommendations.

## Prerequisites
Stage 17 green (diagnosis outputs). Guidance content reviewed for accuracy per Android version/OEM.

## Skills and tools to read/use
- `skills/diagnosis-rules/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/dns-benchmark/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/wifi-analysis/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/signal-analysis/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Rust recommendation rules + fixtures, deep-link intents per Android version, screenshot fixtures.

## Implementation tasks (in order, small steps)
1. Recommendation engine in nn-diagnosis with ordering (impact/effort), caps, dismissal state
   inputs; fixture tests from diagnosis scenarios.
2. Write guidance step content fa first, then en/ru; version/OEM variants where steps differ; each
   sheet: why, effect, steps, undo, caution.
3. Deep-links: Private DNS settings, Wi-Fi settings, app info/background, APN settings where intent
   exists; fallback manual path text always.
4. UI cards + step sheet with checkboxes + re-test loop + snooze; track completion locally only.
5. Effect verification loop: after re-test, compare before/after numbers honestly ('پینگ از ۸۰ شد
   ۴۵' or 'تغییری نکرد، برگردونش').

## Files/modules likely touched
- core/crates/nn-diagnosis/src/recommend.rs
- ui/recommend/{RecommendationCard,StepsSheet}.kt, guidance strings fa/en/ru

## UX details
- Max 3 primary recommendations, each one sentence why + chips (آسون/۵ دقیقه/اثر روی پینگ); steps
  big, checkable, one per row.
- Expected effect honest and specific; undo always visible, fear removed.
- Before/after comparison celebrates real improvement, admits no-change without blame.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Deep-link intent missing on OEM: manual path fallback, never dead button.
- Recommendation already applied (Private DNS set): detected where possible, card becomes 'انجام
  شده' state.
- Conflicting recommendations (change DNS + VPN on): ordering explains interaction.
- User dismisses repeatedly: snooze respected, no nagging.

## Tests to add
- Rust: recommendation generation/ordering/cap from scenario fixtures.
- Kotlin: deep-link fallback logic with fakes; before/after comparison math.
- Screenshots: cards, steps sheet, before/after fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Fixture tests green; guidance content completeness check (every recommendation id has fa/en/ru
  steps + undo) in CI.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + recommendation screenshots + content-completeness evidence in PROGRESS.

## PROGRESS.md entry
Update the stage 18 row to: `| 18 Recommendations engine: DNS, band, APN guidance | done | <short SHA> | green <run URL or id> | Recommendations with safe steps + verify loop complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Wrong APN guidance can break mobile data: view-first, caution, undo, operator defaults listed
  carefully and dated.
- OEM settings paths drift: generic + variant steps, fallback text, content review note in PROGRESS.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
