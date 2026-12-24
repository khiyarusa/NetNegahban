#!/usr/bin/env python3
"""Stage 29 Gradle dependency vulnerability gate.

Queries the public OSV API (Maven ecosystem) for every pinned dependency declared in
android/app/build.gradle.kts. Every finding must be fixed or recorded in
scripts/ci/security-exceptions.json with a reason and expiry date (checked by
scripts/ci/check-security.sh). No unbounded automatic ignore list.
"""
import datetime
import json
import pathlib
import re
import sys
import time
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parents[2]
GRADLE = ROOT / "android/app/build.gradle.kts"
EXCEPTIONS = ROOT / "scripts/ci/security-exceptions.json"
API = "https://api.osv.dev/v1/querybatch"
COORD_RE = re.compile(
    r'(?:implementation|api|runtimeOnly|compileOnly|debugImplementation|testImplementation)\("([A-Za-z0-9_.\-]+):([A-Za-z0-9_.\-]+):([^@"$\s]+)"\)'
)


def main() -> int:
    text = GRADLE.read_text()
    coords = sorted(set(COORD_RE.findall(text)))
    if not coords:
        print("VULN GATE FAIL: no pinned dependencies parsed from build.gradle.kts", file=sys.stderr)
        return 1
    queries = [
        {"package": {"ecosystem": "Maven", "name": f"{g}:{a}"}, "version": v}
        for g, a, v in coords
    ]
    payload = json.dumps({"queries": queries}).encode()
    body = None
    last_error = None
    for attempt in range(3):
        try:
            req = urllib.request.Request(
                API,
                data=payload,
                headers={"Content-Type": "application/json", "User-Agent": "NetNegahban-CI"},
                method="POST",
            )
            with urllib.request.urlopen(req, timeout=30) as resp:
                body = json.loads(resp.read().decode())
            break
        except Exception as exc:  # network/API failure retried, then fails closed
            last_error = exc
            time.sleep(3 * (attempt + 1))
    if body is None:
        print(f"VULN GATE FAIL: OSV API unavailable after retries: {last_error}", file=sys.stderr)
        return 1

    exceptions = []
    if EXCEPTIONS.exists():
        exceptions = json.loads(EXCEPTIONS.read_text())
    today = datetime.date.today()

    findings = []
    results = body.get("results", [])
    for (g, a, v), result in zip(coords, results):
        pkg = f"{g}:{a}"
        for vuln in result.get("vulns", []) or []:
            vid = vuln.get("id", "UNKNOWN")
            severity = ""
            for sev in vuln.get("severity", []) or []:
                severity = sev.get("score", "")
            allowed = False
            for exc in exceptions:
                if exc.get("id") == vid and exc.get("package") == pkg:
                    try:
                        expires = datetime.date.fromisoformat(exc["expires"])
                    except Exception:
                        expires = None
                    if expires is not None and expires >= today and exc.get("reason"):
                        allowed = True
            if not allowed:
                findings.append((pkg, v, vid, severity, vuln.get("summary", "")))

    print(f"vuln gate: checked {len(coords)} pinned dependencies against OSV")
    if findings:
        for pkg, v, vid, severity, summary in findings:
            print(f"VULN GATE FAIL: {pkg}:{v} -> {vid} {severity} {summary}", file=sys.stderr)
        return 1
    print("vuln-gate-ok")
    return 0


if __name__ == "__main__":
    sys.exit(main())
