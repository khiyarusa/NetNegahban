# Skill: dns-benchmark

DNS resolver benchmarking and guidance: wire-format engine, cache-defeat protocol, honest resolver
catalogue (operator/global/Shecan/403.online), hijack canaries, Private DNS guidance without silent
changes.

Golden rules from `AGENTS.md` always apply: beginner brain never hangs (max 3 main choices, spacious, tidy), lively animated UI with reduced-motion respected, Persian (fa, RTL) first with complete en/ru, honest numbers only, offline-first and private, extremely light on weak phones, stage done only with pushed commit + green CI + PROGRESS.md evidence, fix red CI first, heavy work on GitHub Actions only.

## When to use (triggers)
- DNS screen, resolver catalogue, benchmark protocol, or guidance content changes.
- Hijack-detection wording/threshold changes.

## Inputs to read first
- docs/03 DNS section, docs/10 section 8, skills/measurement-engines, skills/privacy-offline.

## Workflow
1. Catalogue first: each resolver name/operator/purpose/privacy note labelled honestly and dated;
   Shecan/403 purpose stated plainly without hype.
2. Engine: UDP queries with TCP fallback, DoT/DoH labelled separately, A/AAAA mix of .ir + global
   domains, unique subdomains to defeat cache (documented), timeouts/retries as reliability data.
3. Statistics: median/p95/worst + success rate; correctness canaries exclude wrong/filtered answers
   from recommendation.
4. Hijack detection conservative: evidence shown, wording 'به نظر می‌رسد', false-positive guard
   thresholds.
5. Guidance: Private DNS deep-link + steps per Android version, what DNS does/does not do; never
   change settings silently, no VPN DNS forcing.
6. Fixture fake-DNS servers (latency/loss/wrong answers) verify ranking + detection in CI.

## Checklist (before claiming done)
- [ ] Resolver labels honest/dated; privacy note per resolver.
- [ ] Cache-defeat documented; warm/cold not conflated.
- [ ] Wrong/filtered answers marked and excluded from recommendation.
- [ ] Method (UDP/TCP/DoT/DoH) labelled; IPv6-only cases handled.
- [ ] Guidance reversible with undo; no silent changes anywhere.
- [ ] Malformed-packet property/fuzz tests green (compression pointers, truncation).

## Pitfalls (known traps in this domain)
- Benchmarking cached answers and calling it resolver speed.
- Recommending on median alone while worst-case/reliability are terrible.
- Claiming DNS makes downloads faster or bypasses filtering generally — honest effect wording only.
- Parser panics on malformed responses from hijacking middleboxes.

## Verification
- Fixture ranking/hijack tests green; fuzz corpus green.
- Results/guidance screenshots fa/en; catalogue date in PROGRESS.

## Update this skill
After each stage that uses this skill, append one dated line under a `## Lessons learned` heading: what surprised you, what broke, what to do differently. Keep it factual and short; delete lessons that stop being true.

2026-12-24 (stage 09): Hand-rolled DNS wire codec with strict label/pointer bounds and compression hop limit; malformed corpus never panics. Hijack heuristic flags only known sinkholes and excludes suspicious resolvers from recommendation with calm wording; never change DNS automatically.
