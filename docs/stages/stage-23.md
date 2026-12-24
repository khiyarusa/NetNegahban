# Stage 23 — Export/import, reports, share cards

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
User-owned data portability: export history/plan/settings as JSON (and CSV for tests/usage), import
with validation and merge rules, a readable Persian report, and beautiful share cards (speed result,
plan status, outage summary) generated on-device.

## User value
Evidence for ISP support, moving to a new phone, or showing friends a great ping — data belongs to
the user, exportable in open formats, shareable as a tidy card with discreet credit only.

## Scope
- Rust serialization: versioned export schema (JSON) for tests/usage
  snapshots/plans/diagnoses/outages/settings, CSV writers, import validation (schema version,
  bounds, duplicates merge policy), round-trip property tests.
- Android: Storage Access Framework export/import (user picks location), share sheet for files and
  cards, no cloud, no account.
- Share cards: Compose-rendered bitmap (speed result, plan ring, outage summary) fa/en, light/dark,
  discreet 'NetNegahban' mark, creator credit NOT on cards (About only rule), numbers exactly as
  measured.
- Report view: printable/shareable summary (period usage, tests, outages, diagnosis) in plain
  Persian, PDF via Android print framework if feasible within size budget, else HTML/text report —
  decide and document.

## Non-scope (explicitly not this stage)
- No cloud backup/sync, no auto-upload, no neighbour SSID/BSSID in exports (privacy).
- Import never executes code/links from file; data only, validated.

## Prerequisites
Stages 13, 16, 17 green (history/outage/diagnosis data).

## Skills and tools to read/use
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: serde (size-checked) or hand-rolled JSON in Rust, SAF, Compose bitmap rendering, property tests.

## Implementation tasks (in order, small steps)
1. Export schema v1 + serde models in Rust; CSV formats documented; import validator with strict
   bounds and merge/dedupe rules; round-trip + malformed-input property tests (never panic, clear
   errors).
2. SAF export/import UI flow with progress, result summary (X records imported, Y skipped
   duplicates), error states in plain Persian.
3. Share card composables + bitmap rendering at share resolution, preview before share, fa RTL
   correct.
4. Report generation from history ranges; print/PDF path decision documented.
5. Privacy scrub: exports exclude SSIDs/BSSIDs/IPs of neighbours, include only user data; export
   preview shows what is included.

## Files/modules likely touched
- core/crates/nn-core/src/export.rs (schema/CSV/validation)
- ui/export/{ExportScreen,ShareCards,Report}.kt, strings fa/en/ru, docs export format section

## UX details
- Export preview lists exactly what leaves the phone; user chooses destination; no dark patterns.
- Share cards beautiful and spacious like the app, numbers big, context (operator, date Jalali)
  small.
- Import errors human: 'این فایل مال نگهبان اینترنت نیست' vs 'نسخه قدیمی است' distinguished.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Huge export (years): streamed writing, progress, cancel; import memory-bounded.
- Corrupted/truncated file: partial import never half-applies; transactional merge.
- Newer schema version import on old app: clear refusal with update hint.
- Share target missing: fallback save-to-file.

## Tests to add
- Rust: round-trip properties, malformed corpus, merge/dedupe, CSV escaping (Persian text, commas).
- UI screenshots: export preview, share cards fa/en, import summary/errors.
- Privacy test: export fixture contains no SSID/BSSID fields.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Round-trip + privacy-scrub tests green; card screenshots uploaded.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + share-card screenshots + schema version in PROGRESS.

## PROGRESS.md entry
Update the stage 23 row to: `| 23 Export/import, reports, share cards | done | <short SHA> | green <run URL or id> | Export/import + reports + share cards complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Schema evolution: versioned from v1, migrations tested in later stages.
- Bitmap rendering memory on weak phones: capped resolution, recycled bitmaps.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
