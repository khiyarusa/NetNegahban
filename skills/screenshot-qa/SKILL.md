# Skill: screenshot-qa

Visual QA via screenshot tests: fa RTL/en/ru, light/dark, font scales, states
(content/empty/loading/error/permission), frozen animations, artifact review as acceptance evidence.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Any UI change; stage acceptance for UI stages; store asset generation.

## Inputs to read first
- skills/compose-ui, skills/accessibility-rtl, stage doc UX section, seeded fixture data.

## Workflow
1. Curate matrix: main screens x fa/en light/dark 1.0x; text-heavy +ru; key screens 1.3x/2.0x font
   and reduced-motion; states per screen.
2. Seed realistic fixture data (labelled demo, never shipped fake user data); freeze
   animations/clocks via tokens/fakes for determinism.
3. Upload artifacts every UI stage; actually review images for crowding, clipping, RTL errors,
   hierarchy — passing diff is not review.
4. Diff threshold tuned; intentional changes update baselines in same commit with explanation; flaky
   frames fixed at source.
5. Store screenshots generated from same fixtures at store sizes, fa primary.

## Checklist (before claiming done)
- [ ] fa RTL + en light/dark artifacts present and eyeballed.
- [ ] Empty/loading/error/permission states captured for changed screens.
- [ ] No clipped labels at 1.3x; main choices never ellipsized.
- [ ] Baseline updates explained; no blanket accept-all-diffs.

## Pitfalls (known traps in this domain)
- Screenshot suite green but ugly/crowded — human/agent visual review required.
- Mid-animation frames and real clocks causing flaky diffs.
- Fixture data unrealistic (tiny numbers, short names) hiding overflow.

## Verification
- CI screenshot job green + artifact links in PROGRESS evidence.
- Before/after pairs for polish stages recorded.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 25): Extended matrix with 2.0x font (home/settings/speed pretest+result/plan), reduced-motion home light/dark, and deuteranopia simulation PNGs (Machado matrix applied to captured bitmaps) for colour-blind review; keep simulation in test code only.

2026-12-24 (stage 27): State matrix screenshots for empty/error/skeleton components fa/en light/dark uploaded; dark-mode surface depth and contrast reviewed alongside shared components.

2026-12-24 (stage 30): Emulator smoke records NN_PERF launch/PSS lines to logcat as labelled proxies; screenshot artifacts remain Robolectric software PNGs, rationalized per screen state matrix rather than duplicating every screen at every scale.

2026-12-24 (stage 34): Final QA store screenshots are composed to 1080x1920 from real CI software-rendered PNGs with bordered safe padding (Play aspect limit), checked by check-store-assets.sh alongside icon 512x512 and feature graphic 1024x500; demo data stays in test fixtures only.

2026-12-24 (stage 37): Final accessibility audit re-reviewed fa/en light/dark + font 200%/133% + reduced-motion + deuteranopia screenshots; visual review remains mandatory because tests alone missed help heading clipping until screenshot was opened.

2026-12-24 (stage 39): Store screenshots 1080x1920 and final QA screenshots came from real CI artifacts; final handover mentions artifact reviews and points to v2 backlog for pixel-diff golden gate rather than claiming pixel-diff coverage.
