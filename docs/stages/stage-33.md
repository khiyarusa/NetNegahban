# Stage 33 — Docs, help, FAQ Persian

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
In-app help and FAQ in plain Persian (complete en/ru): how each tool works, what numbers mean,
permission explanations, troubleshooting by symptom, glossary — searchable, offline, spacious; plus
README/docs brought to release quality.

## User value
Beginners who can self-serve answers in Persian do not uninstall in confusion. Help content is also
where honesty explanations live permanently (estimates vs measurements, operator counting
differences).

## Scope
- Help centre in app: categories (شروع سریع، تست سرعت، مصرف و بسته، وای‌فای و سیگنال، DNS، نگهبان و
  باتری، حریم خصوصی), articles short/spacious with steps, search over titles/keywords fa/en/ru,
  deep-links from relevant screens ('این عدد یعنی چی؟').
- FAQ from real confusion points: why speed differs from operator claim, why usage differs from
  operator count, why ping jumps, VPN effect, night quota, widget not updating, OEM killing
  guardian.
- Glossary integrated (docs/glossary from stage 03) with plain definitions; About screen final form
  with discreet creator credit at very end (Amin · Telegram @mozrd) and nowhere else.
- README fa/en release quality: features, screenshots, install guide (which APK), privacy summary,
  build instructions, licence.

## Non-scope (explicitly not this stage)
- No online help centre/account; offline bundled content only.
- No marketing exaggeration; claims match measured capability.

## Prerequisites
Stages 17-18, 24, 32 green (features + privacy + beta learnings to document).

## Skills and tools to read/use
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Bundled content format (structured strings/markdown-lite renderer decision by size), search index in-memory, screenshot tests.

## Implementation tasks (in order, small steps)
1. Content writing fa first (plain, short paragraphs, steps), then en/ru; glossary terms linked.
2. Help UI: category list, article screen spacious typography, search, deep-link intents from
   feature screens.
3. About screen: version, privacy link, licences, creator credit discreet at end — verify no other
   credit placement in app (grep).
4. README rewrite fa/en with screenshots from CI artifacts; docs index updated.

## Files/modules likely touched
- ui/help/{HelpScreen,ArticleScreen}.kt, help content resources fa/en/ru
- ui/about/AboutScreen.kt, README.md, docs index

## UX details
- Articles readable at large text, one idea per paragraph, steps numbered, related links at end;
  search forgiving of Persian/Arabic letter variants (ی/ي، ک/ك).
- Help reachable in <=2 taps from any confusing number.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Search normalization fa variants + en/ru; empty search state helpful.
- Content size vs APK budget: text compressed, no heavy images.

## Tests to add
- Content completeness CI check (every article fa/en/ru, every deep-link target exists).
- Screenshots help/article/about fa/en; credit-placement grep gate.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- Content completeness + credit grep green; screenshots uploaded.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + help/about screenshots + article count per locale in PROGRESS.

## PROGRESS.md entry
Update the stage 33 row to: `| 33 Docs, help, FAQ Persian | done | <short SHA> | green <run URL or id> | Help/FAQ/glossary + About complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Help drifting from behaviour after changes: deep-link + completeness checks; stage 34 QA reads
  help against app.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
