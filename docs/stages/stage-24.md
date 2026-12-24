# Stage 24 — Privacy: offline-first, no tracking, data wipe

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Prove the privacy promise: full data inventory, network-traffic audit (only user-started tests),
permission audit, one-tap data wipe, encrypted-at-rest option evaluation, dependency/SDK audit —
with in-app privacy screen in plain Persian.

## User value
Trust is the moat against ad-filled competitors. 'هیچ داده‌ای از گوشی‌ت بیرون نمی‌ره' must be
verifiably true in code, dependencies, and network behaviour — and explainable in one screen.

## Scope
- Data inventory doc + in-app screen: what is stored, where, retention, what leaves device (only
  test traffic to chosen endpoints, listed), permissions table with why/revoke.
- Network audit: code search + CI check for analytics/ads/tracking SDKs and unexpected endpoints;
  all network call sites enumerated with user-action trigger; cleartext traffic disabled except
  documented test needs.
- One-tap wipe: deletes history/plans/settings/widgets state, resets onboarding, confirmation with
  typed/button safeguard, verification (counts before/after shown).
- Storage hardening: Room encryption option evaluated (SQLCipher size/perf cost) — implement if
  within budgets, else document decision + Android file-based encryption reliance honestly.
- Log hygiene: no raw identifiers (IMEI/IMSI/SSID/BSSID/IP) in logs; release log stripping; crash
  reports local-only (stage 32) with user-shared export.

## Non-scope (explicitly not this stage)
- No account/cloud to delete (none exists); no consent banners for tracking that does not exist.
- No legal-policy theatre; plain-language screen + docs, owner reviews store declarations stage 31.

## Prerequisites
All data-producing stages to date (10-23). Dependency list frozen for audit.

## Skills and tools to read/use
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: cargo audit, Gradle dependency analysis, CI grep gates, Android network security config.

## Implementation tasks (in order, small steps)
1. Write data inventory (docs/05 expansion) + in-app privacy screen fa/en/ru from same source
   content.
2. CI privacy gates: banned SDK/dependency list, endpoint allowlist check, cleartext config check,
   log-statement scan for identifier patterns.
3. Wipe implementation transactional across Room/prefs/files/widgets; test with seeded data
   asserting empty state + onboarding reset.
4. Encryption evaluation spike: size/perf numbers, decision recorded; implement if adopted with key
   in Android Keystore.
5. Permission audit table verified against manifest; remove any unused permission found.

## Files/modules likely touched
- docs/05-privacy-security.md (inventory), ui/privacy/PrivacyScreen.kt
- data/wipe, network_security_config.xml, CI privacy checks, strings fa/en/ru

## UX details
- Privacy screen calm and concrete: three sections (چی ذخیره می‌شه/چی بیرون می‌ره/دسترسی‌ها) with
  icons, no legalese wall.
- Wipe flow respectful: what will be deleted listed, export-first suggestion, confirm, done state.
- Endpoint list for tests shown by name/city — transparency as feature.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Wipe while guardian running: service stops, widgets cleared, no resurrection from cache.
- Export-then-wipe path smooth; import after wipe restores (stage 23 round-trip).
- Encryption key loss (device restore): honest recovery message, data reset path.

## Tests to add
- CI gates catch planted banned dependency/endpoint fixture.
- Wipe integration test seeded->empty; manifest permission snapshot test.
- Screenshots privacy screen + wipe flow fa/en.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Privacy CI gates green; permission snapshot matches docs table.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + privacy screenshots + inventory/decision notes in PROGRESS.

## PROGRESS.md entry
Update the stage 24 row to: `| 24 Privacy: offline-first, no tracking, data wipe | done | <short SHA> | green <run URL or id> | Privacy audit + wipe + inventory complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Future dependency adding tracker transitively: banned-list + dependency-diff review in CI.
- Encryption cost on weak phones: measured decision, not dogma.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
