# Skill: usage-stats

Per-app and device data usage via NetworkStatsManager, Rust aggregation with reconciliation, history
snapshots/series, spike detection — phone-measured estimates labelled honestly vs operator counting.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- Usage screen, history charts, plan consumption inputs, spike alerts.
- Bucket/range/Jalali aggregation changes.

## Inputs to read first
- docs/04-iran-operators-plans.md, docs/10 sections 4-5, skills/iran-plans-jalali, skills/privacy-
  offline.

## Workflow
1. Permission education before usage-access settings deep-link; denied state still useful with
   honest limits; re-check on resume.
2. Query NetworkStatsManager with Asia/Tehran day boundaries; Wi-Fi/mobile split; fg/bg; removed-app
   buckets labelled; dual-SIM limits stated, never invented split.
3. Aggregate in Rust: ranking, shares, daily series, spike vs trailing median; reconciliation
   invariant sum(apps)+other = device total, difference row shown.
4. Cache aggregates/icons with memory caps; queries off main thread; range caps for weak phones.
5. Copy honesty: phone-measured estimate, operator may count differently; manual offset path (stage
   11) referenced.

## Checklist (before claiming done)
- [ ] Reconciliation invariant property-tested; difference labelled not hidden.
- [ ] Day/week/Jalali-month boundaries exact incl. leap Esfand.
- [ ] Denied/revoked permission degrades gracefully.
- [ ] Huge numbers format cleanly fa numerals + Latin; bars proportional.
- [ ] No app blocking claims (impossible without VPN).

## Pitfalls (known traps in this domain)
- Bucket misalignment shifting usage across days (timezone/Jalali).
- Icon/label loading jank or memory blowup on many-app phones.
- Presenting estimates as operator-exact billing figures.
- Work-profile/cloned-app UIDs merged incorrectly.

## Verification
- Rust aggregation property tests green; DAO/range tests green.
- Usage/history screenshots with fixtures fa/en; denied/empty states shown.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

## Lessons learned
2026-12-24 (stage 13): Daily usage snapshot codec v1 + Tehran epoch day; Rust series bucketing preserves totals and downsample keeps peaks; DataStore chosen over Room in this build to keep KSP out of weak server, deviation recorded in PROGRESS.
