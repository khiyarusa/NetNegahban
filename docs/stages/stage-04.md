# Stage 04 — Onboarding, permissions education, beginner path

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
A maximum-3-step, skippable onboarding that gets a beginner to first success in under 60 seconds,
explains each permission before Android asks (why, what we see, what we never do, how to revoke),
and never blocks the app behind a permission wall.

## User value
First minute decides trust: users in Iran are rightly suspicious of apps asking usage/location
access. Honest education in plain Persian, with 'بعداً' always available, converts suspicion into
informed consent.

## Scope
- Onboarding flow: (1) welcome + promise (offline, no account, no tracking) with lively animation,
  (2) language/numerals confirm (prefilled from system), (3) permissions education cards (usage
  access, notifications, location-for-Wi-Fi-scan on old Android) each individually skippable, then
  home.
- Permission education component reusable by later stages: icon, plain title, why, what exactly is
  read, what is never collected/sent, revoke path; deep-link to system settings where Android
  requires it (usage access), runtime request where allowed (notifications).
- Beginner path: home first-run coach marks (max 3, dismissible, never repeat after dismissal),
  empty states that teach the next tap.
- State persistence: onboarding completed/skipped versioned flag; re-show only the education card
  for a newly needed permission, never whole onboarding again.

## Non-scope (explicitly not this stage)
- No actual usage-stats reading (stage 10) or Wi-Fi scan (14); education + grant-state detection
  only.
- No account, no phone-number ask, no analytics consent (there is no analytics).

## Prerequisites
Stages 02-03 green (shell + i18n). Permission list frozen with privacy doc (docs/05): usage access,
notifications, location (old Android Wi-Fi), foreground service (stage 21, educated later).

## Skills and tools to read/use
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/animation-system/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Compose navigation, Accompanist-style permission handling implemented manually (avoid extra deps), screenshot tests.

## Implementation tasks (in order, small steps)
1. Design onboarding screens spacious: one idea per screen, big illustration/icon animation,
   progress dots, رد کردن (skip) always visible, ادامه primary.
2. Build PermissionEducationCard + flow logic: check grant state, explain, request/deep-link, re-
   check on resume, celebrate grant gently, accept denial gracefully with 'بدون این هم کار می‌کند،
   فقط …' honesty text.
3. First-run coach marks on home three choices; store dismissal; reduced-motion and TalkBack paths
   equal quality.
4. Persist onboarding version; migration test from no-flag to current.
5. Screenshot + UI tests: skip-all path reaches home; grant path; denial path; rotation mid-flow.

## Files/modules likely touched
- ui/onboarding/{OnboardingScreen,PermissionEducation}.kt, ui/home coach marks
- data/prefs/OnboardingPrefs.kt, strings fa/en/ru, screenshot tests

## UX details
- Tone: warm, plain, zero scare tactics; each permission card answers 'چرا؟ چی می‌بینی؟ چی نمی‌بینی؟
  چطور لغوش کنم؟' in four short lines max.
- Animations: welcome gauge/ring draws itself, cards slide with spring, progress dots morph; all
  reduced-motion safe (fade only).
- Skip is never punished: no repeated nagging; a quiet banner in the relevant feature later re-
  offers education in context.

## Edge cases (each needs a designed state, never a crash or blank screen)
- User grants then revokes in settings while app backgrounded: state re-checked on resume, UI
  updates without restart.
- OEM settings deep-link differences (Xiaomi/Samsung usage-access screens): fallback instructions
  with screenshots description in text if intent fails.
- TalkBack user: onboarding fully operable, focus order logical in RTL.
- Process death mid-onboarding: resume at same step, choices kept.

## Tests to add
- UI tests: skip-all, grant-all (fake permission state), deny-all paths reach home; coach marks
  shown once.
- Screenshots fa/en/ru onboarding steps light/dark, 1.3x font.
- Unit: onboarding version migration, permission state reducer.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- Screenshot artifacts for onboarding; UI tests for three paths green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + onboarding screenshots fa RTL + UI-test report; PROGRESS notes time-to-first-success
design (<60s, 3 steps, skippable).

## PROGRESS.md entry
Update the stage 04 row to: `| 04 Onboarding, permissions education, beginner path | done | <short SHA> | green <run URL or id> | 3-step onboarding + permission education; paths tested |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Asking too much too early kills trust: only educate, request in context where possible; measure
  nothing (no analytics) — rely on design discipline.
- Deep-link intent failures on OEM ROMs: always provide manual-path text fallback.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
