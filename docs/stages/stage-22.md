# Stage 22 — Widgets and quick settings tile

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Home-screen widgets (plan ring, connection/ping status, quick test) and a Quick Settings tile, all
glanceable, Persian/RTL correct, battery-cheap updates, deep-linking into the right screen.

## User value
The 3-second promise without opening the app: remaining plan on the home screen, one-tap speed test
from quick settings — daily visibility that makes the guardian habit-forming.

## Scope
- App widgets (Glance or RemoteViews — decide by size/API, record why): plan ring widget (remaining,
  days, predicted end), status widget (operator/RAT/quality or Wi-Fi), quick-test widget button;
  sizes small/medium, light/dark, fa/en/ru + numerals.
- Update policy: event-driven + periodic minimum, no battery drain; stale data labelled with time;
  tap targets deep-link (plan/usage/speed).
- QS tile: shows status/remaining, tap opens app to speed test (or starts quick ping if feasible
  within tile limits — honest scope), long-press opens settings; tile state updates on guardian
  events.

## Non-scope (explicitly not this stage)
- No live gauge in widget (platform limits); quick test opens app.
- No widget ads/config complexity; one config screen max.

## Prerequisites
Stages 11, 21 green (plan data, guardian events).

## Skills and tools to read/use
- `skills/notifications-widgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/accessibility-rtl/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/performance-budgets/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: Glance/RemoteViews, QS TileService, widget screenshot fixtures (preview renders).

## Implementation tasks (in order, small steps)
1. Widget data provider reading cached plan/status (no network, no heavy query on update), staleness
   timestamps.
2. Layouts RTL-correct, numerals option applied, dark/light, resizable constraints, TalkBack
   descriptions.
3. QS tile service with state sync from guardian/connection events, deep-link intents.
4. Config activity minimal (choose plan for multi-SIM) or none if single plan; empty states (no plan
   set -> tap to set up).
5. Update budget: measure update frequency, coalesce events, WorkManager periodic fallback.

## Files/modules likely touched
- android/.../widget/{PlanWidget,StatusWidget,QuickTestWidget}.kt, tile/GuardianTileService.kt
- res/xml widget providers, strings fa/en/ru, preview fixtures

## UX details
- Glanceable in one second: ring + remaining big, days small; status widget icon+word; nothing
  crowded at small size.
- Stale data honest ('۲ ساعت پیش') rather than silently wrong.
- Persian numerals and RTL ring direction correct; en/ru equally tidy.

## Edge cases (each needs a designed state, never a crash or blank screen)
- No plan configured: widget invites setup, never shows fake ring.
- Launcher differences (resize, dark wallpaper): contrast-safe backgrounds, tested sizes.
- Guardian off: widgets still update on app open/periodic, staleness labelled.

## Tests to add
- Unit: widget data mapping + staleness logic; tile state logic.
- Preview screenshots widgets fa/en light/dark sizes; deep-link intent tests.

## CI gates
- Compose screenshot tests green for fa (RTL) + en, light + dark, at 1.0x and 1.3x font scale;
  artifacts uploaded for visual review.
- Accessibility checks in UI tests: content descriptions present, touch targets >=48dp, no color-
  only status.
- Widget preview artifacts uploaded; update-policy budget test green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + widget/tile previews in artifacts; PROGRESS notes update policy.

## PROGRESS.md entry
Update the stage 22 row to: `| 22 Widgets and quick settings tile | done | <short SHA> | green <run URL or id> | Widgets + QS tile complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Glance dependency size vs RemoteViews effort: decide with APK size gate data, record in PROGRESS.
- OEM launcher widget quirks: standard APIs only, graceful fallback sizes.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
