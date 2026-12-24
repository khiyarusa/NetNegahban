#!/usr/bin/env bash
# Criterion benchmark gate: hard micro-budgets from docs/06 plus optional stored baseline
# regression check (>10% fails). Run from core/ after `cargo bench -p nn-stats --bench stats`.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
# shellcheck source=scripts/ci/budgets.env
source "$ROOT/scripts/ci/budgets.env"

CRIT="$ROOT/core/target/criterion"
[ -d "$CRIT" ] || { echo "BENCH GATE FAIL: no criterion output at $CRIT" >&2; exit 1; }

python3 - "$CRIT" "$ROOT/core/benches-baseline.json" "$RUST_STATS_10K_MAX_MS" "$BENCH_REGRESSION_MAX_PERCENT" <<'PY'
import json, sys, pathlib
crit = pathlib.Path(sys.argv[1])
baseline_path = pathlib.Path(sys.argv[2])
hard_limit_s = float(sys.argv[3]) / 1000.0
tolerance = float(sys.argv[4]) / 100.0

bench_dirs = sorted(p for p in crit.glob("*") if p.is_dir() and (p / "new" / "estimates.json").exists())
if not bench_dirs:
    print("BENCH GATE FAIL: no estimates.json found under", crit, file=sys.stderr)
    sys.exit(1)

baseline = json.loads(baseline_path.read_text()) if baseline_path.exists() else {}
fail = False
lines = []
for bdir in bench_dirs:
    name = bdir.name
    runs = []
    for run in ("runA", "runB", "runC"):
        est_path = bdir / run / "estimates.json"
        if est_path.exists():
            runs.append(json.loads(est_path.read_text())["median"]["point_estimate"])
    if not runs:
        runs.append(json.loads((bdir / "new" / "estimates.json").read_text())["median"]["point_estimate"])
    runs.sort()
    median = runs[len(runs) // 2]
    seconds = median / 1e9
    print(f"bench {name}: median={median:.0f}ns of {len(runs)} runs ({seconds*1000:.3f}ms)")
    lines.append(f"{name}\t{median:.0f}")
    if name.startswith("median_10k") and seconds > hard_limit_s:
        print(f"BENCH GATE FAIL: {name} {seconds*1000:.3f}ms exceeds hard budget {hard_limit_s*1000:.1f}ms", file=sys.stderr)
        fail = True
    if name in baseline:
        prev = float(baseline[name])
        if prev > 0 and median > prev * (1 + tolerance):
            print(f"BENCH GATE FAIL: {name} regressed {(median/prev-1)*100:.1f}% > {tolerance*100:.0f}% vs baseline {prev:.0f}ns", file=sys.stderr)
            fail = True

out = pathlib.Path("bench-results.tsv")
out.write_text("\n".join(lines) + "\n")
print("Wrote", out)
if fail:
    sys.exit(1)
print("bench-ok")
PY
