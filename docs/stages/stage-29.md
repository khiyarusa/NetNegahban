# Stage 29 — Security hardening, input validation

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Security hardening pass: input validation at every boundary (FFI, import, custom targets, plan
inputs), network security config, dependency vulnerability gates, secure storage review, exported-
component audit, and abuse-resistance of probe features.

## User value
A network tool must never become a liability: no crash-on-input, no data leak, no probe abuse, no
vulnerable dependency quietly shipping to thousands of phones.

## Scope
- Boundary fuzz/property coverage: FFI inputs, DNS wire parser, import files, custom host/target,
  plan/wizard inputs, deep links; panic/crash = test failure.
- Android hardening: exported components audit (activities/services/receivers/providers), intent
  validation, network security config (cleartext off except documented test endpoints), WebView
  absent or locked down if any, backup rules (exclude sensitive, allow user export instead).
- Dependency security: cargo audit + Gradle vulnerability check gates, pinned versions, update
  procedure; licence audit for bundled fonts/libs.
- Probe abuse caps verified: rate/duration/target limits in Rust cannot be bypassed via
  UI/import/settings tampering.
- Secrets hygiene: no keys/tokens in repo/APK (CI secret scan from stage 00 extended to APK strings
  check).

## Non-scope (explicitly not this stage)
- No penetration-test theatre; focused hardening + gates.
- Signing key management is owner/stage 31.

## Prerequisites
Stages 23-24 green (import/privacy surfaces exist to harden).

## Skills and tools to read/use
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/ci-github-actions/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: cargo audit, OWASP dependency check or Gradle audit equivalent, fuzz/property tests, manifest audit.

## Implementation tasks (in order, small steps)
1. Fuzz/property suites for parsers/validators; fix findings with regression tests.
2. Manifest/exported audit + intent fuzzing unit tests; backup/data-extraction rules set.
3. Network security config + endpoint allowlist re-verified; TLS validation never disabled anywhere
   (grep gate).
4. Dependency audit gates armed with expiry-dated exception process; licence file completed.
5. APK secret/endpoint scan in CI on release candidate build.

## Files/modules likely touched
- AndroidManifest.xml, res/xml/{network_security_config,backup_rules}.xml
- core fuzz/property tests, CI security jobs, docs/05 update, LICENSES

## UX details
- Security invisible when things go right; invalid input gets plain, kind errors with correction
  hints, never stack traces.

## Edge cases (each needs a designed state, never a crash or blank screen)
- Malicious import file (zip bomb-like JSON, huge numbers): bounded, rejected kindly.
- Deep link with crafted parameters: validated, ignored safely.
- Custom DNS/ping target pointing at LAN services: allowed only as single-target probe with caps,
  documented.

## Tests to add
- Fuzz/property suites green; manifest snapshot; TLS-bypass grep gate; audit gates green.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Security gates enforcing in CI; exceptions expiry-dated or none.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + hardening checklist + audit results in PROGRESS.

## PROGRESS.md entry
Update the stage 29 row to: `| 29 Security hardening, input validation | done | <short SHA> | green <run URL or id> | Security hardening + validation complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Audit false positives blocking releases: exception process with expiry + owner note, never silent
  ignore.
- Over-validation rejecting valid Persian inputs: fa input fixtures in tests.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
