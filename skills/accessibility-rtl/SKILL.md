# Skill: accessibility-rtl

Accessibility + RTL correctness: TalkBack-complete fa/en/ru flows, reduced motion, large text to 2x,
AA contrast, >=48dp targets, RTL mirroring rules, bidi safety for Latin identifiers inside Persian.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Any screen/component/string/layout change.
- Locale, numerals, font, motion, or chart/gauge changes.

## Inputs to read first
- docs/02-ui-ux-design-system.md, skills/compose-ui, skills/animation-system.

## Workflow
1. Semantics with layout: descriptions fa/en/ru, roles/headings, focus order mirrors visual RTL
   order, live regions throttled (phase/result, not samples).
2. Charts/gauges get text summary (verdict, min/max/trend); status icon+text never colour-alone;
   contrast pairs computed AA in tests.
3. Large text 1.3x/2.0x screenshot matrix main screens; no clipped main actions; scroll where
   needed, spaciousness kept.
4. Reduced motion via Motion tokens + in-app toggle; fade/instant alternatives tested.
5. RTL rules: layout mirrors, directional icons mirror, charts/gauges/media controls deliberate;
   bidi-isolate IP/host/SSID/numbers; Persian/Arabic letter variants in search.
6. Plurals per locale rules; long ru strings wrap, never ellipsis main choices.

## Checklist (before claiming done)
- [ ] TalkBack flow story = visual story, verdict first.
- [ ] Font-scale + reduced-motion screenshots reviewed.
- [ ] Contrast computed tests green; targets >=48dp tested.
- [ ] MissingTranslation/HardcodedText lint errors = zero.
- [ ] Numerals formatter applied; bidi fixtures render correctly.

## Pitfalls (known traps in this domain)
- Content descriptions in English only or missing on icon buttons.
- Focus order LTR inside RTL screen; dialogs trapping focus.
- 2x font + small screen + fa long strings combined case untested.
- Colour-blind unsafe chart palettes; simulate deuteranopia.

## Verification
- Semantics/UI tests + font/motion matrix green; artifacts reviewed.
- Audit stages 25/37 checklists signed with evidence.

## Lessons learned

2026-12-24 (stage 02): fa home verified RTL (hero cards right-to-left, AutoMirrored arrows); keep secondary destinations as quiet chips so the three hero choices stay unambiguous.

## Lessons learned

2026-12-24 (stage 04): permission cards keep icon+text state chips (never colour alone); fa RTL layout verified on onboarding permissions at 1.3x with wrapping, no ellipsis on primary actions.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 03): Back IconButton needed explicit localized contentDescription (was null); AccessibilityTest checks it and 48dp bounds on Robolectric xhdpi (96px). i18n gate compares fa(default)/en/ru key sets and greps `Text("` literals in main sources.

2026-12-24 (stage 22): Widget roots carry a full TalkBack contentDescription (value + age + stale state) and status is icon/text-word, never colour-only; ring sweep mirrors for RTL; 1.3x font previews added for fa/en plan widgets; tile label/subtitle set as text and stateDescription on API29+.

2026-12-24 (stage 25): NnChip touch targets raised to 48dp with 2-line wrapped labels; Settings now has Accessibility card (reduce-motion persisted preference, text-size guidance up to 2x, TalkBack tips + system accessibility/display deep links); speed result verdict marked polite live region; contrast test computes AA >=4.5 for all 12 scheme text pairs in light+dark (Amber600 darkened to #B45309, dark error=Rose400 / container #4C0519); 2.0x font screenshots + deuteranopia simulation artifacts reviewed.

2026-12-24 (stage 26): NnLoadingButton exposes disabled semantics while loading and keeps text label; ghost button contrast uses primary token on transparent surface; component states screenshots freeze motion for deterministic review.

2026-12-24 (stage 33): Help articles use numbered list paragraphs with heading semantics, readable bodyLarge text, vertical scroll at 1.3x/2x, and Persian-first normalization for search while labels come from resources.

2026-12-24 (stage 34): QA sweep rechecked 2x font, reduced motion, contrast and TalkBack semantics across home/speed/plan/diagnosis/settings/help; remaining device speech checks explicitly listed as owner/beta checklist.

2026-12-24 (stage 37): Final audit adds AccessibilityAuditTest scanning clickable semantics for >=48dp targets on home/help/about/crash/safe-mode and asserting Persian headings/credit; screenshot+contrast matrices re-verified; device TalkBack speech row stays parked honestly.
