# Stage 09 — DNS benchmark and resolver comparison

> Read first: `AGENTS.md` (golden rules), `docs/10-deep-specification.md`, `docs/09-auto-continue.md`, `docs/12-product-experience-blueprint.md`,
> `docs/13-android-platform-and-measurement-research.md`, `docs/14-engineering-excellence-playbook.md`
> (sections relevant to this stage), and the skills listed below. This stage is one commit (plus fix-first commits if CI is red). It is done only with pushed commit + green CI on that commit + PROGRESS.md evidence. Heavy builds/tests run on GitHub Actions only; the build server is weak (2GB RAM).

## Goal
Benchmark DNS resolvers honestly: operator DNS, global resolvers (1.1.1.1, 8.8.8.8, 9.9.9.9) and
Iran-relevant resolvers (Shecan, 403.online) labelled for what they are, median/worst latency +
reliability, a clear recommendation, and Private DNS guidance without ever silently changing
settings.

## User value
Slow or hijacked DNS makes everything feel broken while speed tests look fine. A trustworthy
comparison in plain Persian — including what DNS can and cannot fix — saves users from random 'DNS
changer' apps full of ads.

## Scope
- Rust DNS benchmark: real DNS queries (A/AAAA) over UDP with TCP fallback, DoT/DoH latency where
  supported and labelled separately, multiple domains (mix of .ir and global), warm/cold cache
  distinction (unique subdomains to defeat cache, documented), timeouts, retries counted as
  reliability data.
- Resolver catalogue with honest labels: name, operator, location claim, filtering/anti-sanction
  purpose for Shecan/403.online stated plainly, privacy note per resolver (who sees queries).
- Results UI: ranked list with median + worst + success rate, animated bars, recommendation card
  with reasoning (سریع‌ترین و پایدارترین), current system DNS shown for comparison.
- Guidance: Private DNS (DoT) deep-link to Android settings with step-by-step plain-Persian
  instructions; explanation sheet 'DNS چه کار می‌کند و چه کار نمی‌کند' (does not increase speed of
  downloads, does not bypass filtering by itself except labelled resolvers).
- Hijack detection: known-answer canary queries; if answers are forged/redirected, state explains
  'پاسخ DNS دستکاری شده به نظر می‌رسد' with evidence, carefully worded.

## Non-scope (explicitly not this stage)
- No silent DNS changing, no VPN-based DNS forcing, no circumvention features; guidance + system
  settings deep-link only.
- No recommendation of resolvers on ideology; ranking by measured latency/reliability + labelled
  properties.

## Prerequisites
Stages 01, 05, 08 green (probe discipline, connection state). Resolver list + labels reviewed
against docs/03 honesty rules.

## Skills and tools to read/use
- `skills/dns-benchmark/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/measurement-engines/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/rust-core/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/compose-ui/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/privacy-offline/SKILL.md` — read before starting; update it with lessons learned in this stage.
- `skills/error-states/SKILL.md` — read before starting; update it with lessons learned in this stage.
- Tools: tokio UDP/TCP, DNS wire-format implementation or vetted crate (size/audit checked), local fake DNS server fixture.

## Implementation tasks (in order, small steps)
1. Implement DNS query engine: wire format encode/decode with strict validation (compression
   pointers, truncation, malformed packets never panic — fuzz/property tests).
2. Benchmark protocol: domains set, rounds, cache-defeat method, statistics (median/p95/worst,
   success %), documented in docs/03.
3. Catalogue data file with labels fa/en/ru; current-DNS detection via ConnectivityManager
   LinkProperties.
4. UI: benchmark running state (per-resolver progress), ranked results, recommendation reasoning,
   guidance + explanation sheets, history save.
5. Canary/hijack checks with conservative wording and evidence display.

## Files/modules likely touched
- core/crates/nn-measure/src/dns.rs, core data/resolvers (catalogue)
- ui/dns/{DnsScreen,ResolverRow,GuidanceSheet}.kt, strings fa/en/ru, docs/03 update

## UX details
- Ranking understandable at a glance: medal/order, median big, worst-case visible (بدترین پاسخ),
  reliability icon; technical detail collapsed.
- Labels honest and calm: Shecan/403 described by purpose without hype or warning theatre; privacy
  note one line per resolver.
- Recommendation explains itself: 'چون هم سریع‌تره هم هیچ خطایی نداشت' — never a bare command.

## Edge cases (each needs a designed state, never a crash or blank screen)
- UDP DNS blocked/filtered: TCP fallback labelled; all-blocked state explains captive portal/VPN
  possibilities.
- Resolver returns wrong/filtered answers: correctness check vs expected canary, marked 'پاسخ
  نادرست/فیلترشده', excluded from recommendation.
- IPv6 resolvers on IPv4-only network (and reverse): skipped with label, not counted as failures.
- Benchmark data use tiny but disclosed; runs only on user tap.

## Tests to add
- Rust: wire-format round-trip + malformed-packet property/fuzz tests, statistics, ranking logic
  with ties/failures.
- Fixture: fake DNS servers with shaped latency/loss/wrong answers; ranking + hijack detection
  asserted.
- Screenshots: running, ranked results, guidance sheet fa/en light/dark.

## CI gates
- Rust gates (fmt/clippy/test/audit) and Android gates (lint, unit tests, screenshot tests fa/en
  light/dark) both green in the same run.
- FFI boundary tests pass: no panic crosses UniFFI, every Rust error maps to a localized plain-
  language code.
- Fuzz/property corpus green in CI; fixture ranking accuracy green.
- Full CI green on the pushed commit for this stage (not a later fix-up commit silently replacing
  it; if a fix is needed, it is its own commit and PROGRESS.md cites the green SHA).
- No test, threshold, or budget weakened to get green; any threshold change is justified in the
  commit message and PROGRESS.md.

## Acceptance evidence
CI green + results/guidance screenshots + fixture numbers in PROGRESS.

## PROGRESS.md entry
Update the stage 09 row to: `| 09 DNS benchmark and resolver comparison | done | <short SHA> | green <run URL or id> | DNS benchmark + honest labels + guidance complete |`
If any part is parked (bug circling >20 minutes), the row says `partial` and names the parked item and the follow-up stage; never mark done on a claim.

## Risks and rollback
- Resolver catalogue going stale (IPs/purposes change): catalogue versioned, update path documented,
  labels dated in PROGRESS.
- Hijack false positives harm trust: conservative thresholds, evidence shown, wording 'به نظر
  می‌رسد'.
- DNS crate bloat/vulns: prefer small audited implementation; cargo audit gate.
- Rollback: revert this stage commit; stages are sequential and independently revertible, and no stage may depend on uncommitted work from a later stage. Data migrations (if any) must be backward-readable for one version so a rollback does not strand user data.
