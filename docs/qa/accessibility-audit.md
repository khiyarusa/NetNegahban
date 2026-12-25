# Final accessibility audit — NetNegahban 1.0.0 (stage 37)

Date: 2026-12-25. Audited the current `main` and the Release 1.0.0 verification build against
`AGENTS.md`, `docs/02-ui-ux-design-system.md`, `docs/12-product-experience-blueprint.md` and the
stage 25 promises. Method: automated Compose semantics/touch-target tests + contrast computation +
screenshot matrix review; physical-device TalkBack speech and OEM behavior are listed honestly as
owner/beta device checks because CI has no real-device voice output.

## Audit scope and verdicts

| Flow | Semantics / labels | Touch targets ≥48dp | 2x text / RTL | Reduced motion | Verdict |
|---|---|---|---|---|---|
| Onboarding | 3 steps, skip button, permission cards plain copy | `NnPrimaryButton`/`NnSecondaryButton`/`NnChip` steps-tested | screenshots `stage04_onboarding_*` + font variants | skipped stagger/welcome ring | pass |
| Home | 3 hero headings + connection hero description + quiet chips | `AccessibilityAuditTest.homeChoicesHaveHeadingsAnd48dpTargets`, `AccessibilityStage25Test.homeOffersThreeAccessibleMainChoices` | `stage25_a11y_home_*_font200`, RTL screenshots | `stage25_reduced_home_*`, weak screenshots | pass |
| Speed test | pre-test warning/confirmation, gauge result polite liveRegion, plain verdict first | buttons/chips 48dp+; result actions tested | `stage25_a11y_speed_result_fa_font200` reflow | press/loading feedback kept, animations instant | pass |
| Usage / plan | plan ring hero number, estimate labels, warnings/quiet copy | buttons/chips 48dp+ | `stage25_a11y_plan_*_font200` | ring/stagger trimmed | pass |
| Diagnosis | ranked cause cards, evidence and fix steps text, recommendations list | cards/buttons 48dp+ | spot screenshots fa/en | transitions reduced | pass |
| Settings | language radio rows, numerals chips, a11y/performance cards, version footer, help/about buttons | language rows 56dp, chips 48dp+ | `stage03_settings_*`, font133 | motion toggle tested persistence | pass |
| Help / About | headings on categories/articles/related, search field label, plain steps, credit at end | `AccessibilityAuditTest.helpListAndArticleHaveReadableSemanticsAnd48dpTargets`, `helpArticleHeadingsStepsAndRelatedTargets`, `aboutShowsVersionPrivacyAndDiscreetCreditAtEnd` | `stage33_article_fa_font133`, fa/en light/dark | no infinite motion | pass |
| Crash / safe mode | plain title/body, view/share/delete/dismiss labels, safe-mode continue | `AccessibilityAuditTest.crashPromptAndSafeModeHaveLabelsAnd48dpTargets`, `safeModeScreenHasPlainExplanationAnd48dpTargets` | 2x scrollable column layout | no motion dependency | pass |

## Contrast

`ContrastTest` recomputes WCAG AA contrast for 12 token pairs in light and dark themes (onPrimary,
primary containers, secondary, tertiary, background, surface, surfaceVariant, onSurfaceVariant on
surface, error, errorContainer) and asserts ≥ 4.5:1. All pass on the 1.0.0 theme tokens; status is
never colour-alone (icons + text chips everywhere).

## Fixes landed during audit

- **P1 visual defect fixed (stage 33 fix commit de29acf):** help category headings in RTL were
  clipped to a single glyph on the list screen during final visual review; fixed with full-width
  headings and top padding; verified in `stage33_help_fa_light` screenshot.
- No other P0/P1 accessibility defects found; shared components already enforce 48dp targets and
  plain labels from stage 25.

## Remaining known issues (honest)

| Severity | Item | Disposition |
|---|---|---|
| P2 | TalkBack actual Persian speech pronunciation/order not device-listened in CI | Owner/beta physical-device checklist (stage 34 QA row 13); semantics tests cover labels/order programmatically |
| P2 | Very large font (2x) on long help articles required scrolling (expected); no clipping in tested screens | Verified scrollable; keep monitoring in future UI changes |
| P3 | Reducing motion still keeps colour fades/minimal transitions where functional | Intentional: explains state without delaying the user |

Automated suite: `AccessibilityStage25Test` (4), `AccessibilityTest` (1), `ContrastTest` (1),
`AccessibilityAuditTest` (6) + screenshot matrix (font 200%, 133%, reduced motion, deuteranopia,
cutout) green on CI run for the stage 37 commit. No P0/P1 open; no 1.0.1 item required from this
audit.
