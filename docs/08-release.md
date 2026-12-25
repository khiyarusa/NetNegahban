# 08 — Release — NetNegahban (نگهبان اینترنت)

> Status: **normative**. A release is a verified artifact + honest notes, not a tag pushed in hope.
> Signing/store secrets are **owner items**: documented, never blocking an unsigned GitHub release,
> never invented, never committed. Companions: `06` budgets, `07` QA gates, `05` §9/§11.

---

## 1. Release channels

| Channel | Artifact | Signing | Audience |
|---|---|---|---|
| GitHub Release (primary) | Per-ABI APKs + universal APK + AAB + SHA256SUMS + SBOM | Unsigned or owner-signed (label clearly) | Direct download, testers, Amin |
| Google Play (optional, owner) | AAB | Play App Signing (owner account) | Public, if owner chooses |
| Cafe Bazaar / Myket (optional, owner) | APK/AAB per store rules | Owner key/account | Iran users, if owner chooses |
| Internal QA | Debug/QA APK artifacts from CI | Debug key | Stage verification only, never public |

Never publish a debug build as a release. Never label an unsigned APK as signed. Each artifact's
signing state is stated in release notes in fa + en.

## 2. Versioning

- SemVer `MAJOR.MINOR.PATCH` for app; `versionCode` monotonic integer (scheme: `MAJOR*10000 +
  MINOR*100 + PATCH`, documented, never reused/decreased).
- Rust core version + FFI schema version tracked separately (`01` §6.1), shown in About/diagnostics,
  included in release notes. Core-only fix still bumps app PATCH.
- Tags: `vX.Y.Z` on the exact commit CI built; pre-releases `vX.Y.Z-beta.N`. No moving tags.
- Changelog: `CHANGELOG.md` fa primary + en; user-facing language (what changed for me), plus
  technical appendix (core/FFI versions, size delta, known issues). Honest known-issues section
  mandatory — empty only if truly empty.

## 3. Release pipeline (GitHub Actions, tag-triggered)

```
tag vX.Y.Z
 └─ verify: tag commit == CI-green commit, version fields match tag, changelog entry exists
 └─ build: bindgen → cargo-ndk (arm64/armv7/x86_64) → alignment + size gates
 └─ test: rust host, kotlin unit, screenshot, instrumented journeys, FFI contract
 └─ perf: macrobenchmark smoke + baseline profile present, size report vs budgets
 └─ package: release APKs (split + universal) + AAB, R8 mapping archived (private artifact)
 └─ sign: IF owner secrets configured → sign + verify (apksigner); ELSE unsigned, labelled
 └─ checksums: SHA256SUMS over all artifacts; SBOM (Rust + Gradle); provenance note
 └─ publish: GitHub Release with fa/en notes, artifacts, known issues, install guidance
 └─ post: download published APK, install on emulator/device, smoke journey, record evidence
```

Rules: release workflow is the *only* path to public artifacts (no hand-built APK from a laptop/server
uploaded manually); workflow actions pinned by SHA; permissions least-privilege (`contents: write`
only on release job); secrets masked, never echoed; failed gate = no release, fix and re-tag PATCH
(never force-move a published tag).

## 4. Signing (owner items — exact list)

Owner (Amin) provides/decides; agent documents and wires, never fabricates:

- [ ] Release keystore (`.jks`/`.keystore`) + alias + passwords, stored by owner offline + backup.
      Agent receives via GitHub Secrets only (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
      `KEY_PASSWORD`) if owner chooses CI signing; values never in repo/chat/docs.
- [ ] Decision: CI signing vs local signing of CI-built unsigned artifact (local = key never leaves
      owner machine, more manual; CI = convenient, secret in GitHub). Record ADR.
- [ ] Play Console account + Play App Signing enrolment (if Play channel chosen); upload key separate
      from app signing key.
- [ ] Cafe Bazaar / Myket developer accounts (if chosen) + store signing requirements.
- [ ] Store listing assets approval: icon, screenshots (fa), descriptions fa/en/ru, privacy policy URL
      (hosted page mirroring `05` §1 — owner hosts), data-safety declarations matching `05`.
- [ ] R8 mapping file + native debug symbols archive location (private; needed to read crash stacks).

Until owner items land: ship **unsigned** GitHub releases with clear install guidance (users may need
to allow install from browser/files; explain in fa, warn to verify SHA256). Unsigned never blocks
stage completion; pretending signed does block trust.

Key-loss warning (document for owner): losing the release key = cannot update installed apps under
same identity (Play App Signing mitigates on Play). Backup keystore + passwords in two places.

## 5. Artifact checklist (every release)

- [ ] `netnegahban-vX.Y.Z-arm64-v8a.apk` (primary recommendation for most phones)
- [ ] `netnegahban-vX.Y.Z-armeabi-v7a.apk` (old 32-bit phones)
- [ ] `netnegahban-vX.Y.Z-x86_64.apk` (emulators/rare devices) — optional if size/CI cost justified
- [ ] `netnegahban-vX.Y.Z-universal.apk` (all ABIs, labelled larger)
- [ ] `netnegahban-vX.Y.Z.aab` (store upload)
- [ ] `SHA256SUMS.txt` + verification instructions fa/en
- [ ] SBOM files; `CHANGELOG` excerpt; known issues; signing state; min Android version
- [ ] Screenshots (fa, light/dark) attached to release notes
- [ ] Size table vs budgets (`06` §2.4) + cold-start number with device/emulator labelled honestly

APK naming includes version + ABI always; no `app-release.apk` anonymity in public artifacts.

## 6. Pre-release verification pack (stage 35 pattern, every release)

1. Clean install on weak device/emulator: onboarding → home → speed (fake or real server labelled)
   → usage permission flow → plan create → diagnosis → history → wipe.
2. Upgrade install over previous release: data preserved (history/plans/settings), migration verified,
   no crash, guardian state preserved.
3. Downgrade attempt behaviour: designed failure, no crash loop (`01` §9.2).
4. Permission-denied pass; airplane-mode pass; fa-RTL + en + ru smoke; large font; TalkBack home pass.
5. Budgets: size, cold start, frame journey, guardian battery spot-check; numbers recorded.
6. Privacy: permission list diff vs `05` §5, dependency/egress checks (`05` §11), privacy screen current.
7. Published-artifact smoke: download from GitHub Release, verify SHA256, install, launch, version check.

Evidence (device, Android, SHA, numbers, screenshots) goes in `PROGRESS.md` + release notes appendix.
"Works on my emulator" labelled as emulator; real-device gaps stated, not hidden.

## 7. Store readiness (if owner chooses stores)

- Listing fa primary: title «نگهبان اینترنت», short/full description honest (no booster claims, no
  fake screenshots), screenshots from real build fa-RTL, icon + feature graphic from design system.
- Data safety / privacy declarations = `05` exactly: no data collected/shared, no tracking; network
  use for user-started tests disclosed. Permissions declarations justified per `05` §5.
- Target API level current per store policy; 16 KB page alignment verified; AAB splits correct.
- Review-risk notes: usage-access permission and foreground service need clear declaration + in-app
  education (already designed); no VPN/circumvention features to explain; DNS guidance is not a
  DNS-changer claim. Prepare reviewer notes fa/en.
- Rollout: staged (10 % → 50 % → 100 %) where store supports; halt criteria: crash/ANR spike,
  privacy complaint, measurement-integrity bug. No remote kill switch exists (offline law) — halt
  rollout + hotfix PATCH is the mechanism; say so in runbook.

### 7.1 Owner runbook (stage 31, concrete)

1. **Release keystore (owner-only, never committed):** on the owner machine or an offline safe,
   generate e.g. `keytool -genkeypair -keystore release.jks -alias netnegahban -keyalg RSA
   -keysize 4096 -validity 10000`; back up the keystore file and passwords in two offline places.
   Losing the key means installed apps cannot be updated under the same identity (Play App Signing
   mitigates on Play only).
2. **Wire CI signing when ready:** store `KEYSTORE_BASE64` (`base64 -w0 release.jks`),
   `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` as GitHub Actions **Secrets** (never variables
   or files). Until all four exist the release workflow builds with the Android debug key and
   labels every asset `debug-signed — NOT owner-signed`; it never pretends to be owner-signed.
3. **Local signing of the CI-built unsigned artifact (alternative):** download the unsigned APK
   artifact, run `apksigner sign --ks release.jks --out netnegahban-signed.apk <unsigned.apk>`,
   `apksigner verify --print-certs`, recompute `SHA256SUMS.txt` and publish manually only through
   the release workflow notes; prefer CI secrets so artifacts never leave CI unsigned.
4. **Tag a release:** bump `versionName`/`versionCode` (formula in §2), update `CHANGELOG.md`
   (fa + en + honest known limitations), ensure CI is green on the commit, then
   `git tag -a vX.Y.Z -m "NetNegahban vX.Y.Z" && git push origin vX.Y.Z`. The Release workflow
   refuses tags not on `main`, tags without a green CI run on the exact commit, version/changelog
   mismatches, missing checksums or size/secret gate failures.
5. **Stores (owner accounts, non-blocking):** Play Console (upload AAB, use Play App Signing,
   separate upload key), Cafe Bazaar and Myket (owner account + APK/AAB per store rules). Use
   `store/` assets from stage 34, the data-safety answers mirroring `docs/05`, and explicitly
   declare usage access + optional foreground guardian; there is no VPN/circumvention feature.
6. **After publish:** download assets from the GitHub Release, verify `sha256sum -c SHA256SUMS.txt`,
   and rely on the `smoke` job evidence (install exact published x86_64 release APK, launch home,
   confirm process alive) plus stage 35 verification pack for 1.0.0.
7. **R8 mapping:** `release-mapping` workflow artifact is private (not a public release asset);
   archive it for crash de-obfuscation if needed.

## 8. Hotfix & rollback

- Severity: P0 privacy/security/data-loss/crash-on-launch → immediate PATCH, fix-first, changelog
  disclosure honest (`05` §12). P1 measurement wrong/cancel broken → PATCH within stage. Else batch.
- Rollback = publish previous version as new PATCH with higher versionCode (stores/GitHub) +
  explanation; never delete a published release silently (mark pre-release/withdrawn with reason if
  dangerous, keep checksums record).
- DB migration in a bad release: hotfix must read both schemas; destructive recovery only with
  export-first UX and owner approval.

## 9. Release notes template

```markdown
# نگهبان اینترنت vX.Y.Z
## چه چیزی بهتر شد؟ (fa, user language, bullets)
## شناخته‌شده‌ها / Known issues (honest)
## نصب / Install: which APK for which phone, unsigned/signed state, SHA256 verify steps
## Technical: commit SHA, core vA.B.C, FFI schema N, min Android, sizes, cold-start (device labelled)
## Creator credit discreet only where About rule allows — not a billboard in notes.
```

## 10. Release acceptance checklist

- [ ] Tag == green CI commit; versions/changelog consistent.
- [ ] All `07` gates + `06` budgets green; verification pack §6 recorded.
- [ ] Artifacts §5 complete, checksums verified after publish, smoke install done.
- [ ] Signing state labelled truthfully; owner items §4 status explicit.
- [ ] Notes fa+en, known issues honest, privacy declarations current.
- [ ] `PROGRESS.md` updated with release evidence; next-stage backlog untouched by release rush.
