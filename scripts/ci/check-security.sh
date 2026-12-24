#!/usr/bin/env bash
# Stage 29 security gates: TLS bypass greps, manifest exported-component audit, backup/cleartext
# rules, and expiry-dated vulnerability exception hygiene. Usage: check-security.sh [repo-root]
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
cd "$ROOT"
fail() { echo "SECURITY GATE FAIL: $*" >&2; exit 1; }

# 1. TLS validation must never be disabled and WebView must stay absent.
BYPASS='X509TrustManager|TrustManager|HostnameVerifier|hostnameVerifier|danger_accept_invalid|accept_invalid_certs|ServerCertVerifier|checkServerTrusted|WebView|loadUrl\('
if [ -d android/app/src/main/java ] || [ -d core/crates ]; then
  if matches=$(grep -rInE --include='*.kt' --include='*.java' --include='*.rs' \
      --exclude-dir=build --exclude-dir=target "$BYPASS" \
      android/app/src/main/java core/crates 2>/dev/null || true); then
    [ -n "$matches" ] && { echo "$matches" >&2; fail "TLS bypass or WebView pattern found in production code"; }
  fi
fi

# 2. Manifest + backup + exported component audit (exact allowlist).
if [ -f android/app/src/main/AndroidManifest.xml ]; then
  python3 - "$ROOT" <<'PY'
import sys, xml.etree.ElementTree as ET
from pathlib import Path
root = Path(sys.argv[1])
ns = {"android": "http://schemas.android.com/apk/res/android"}
A = "{http://schemas.android.com/apk/res/android}"
manifest = root / "android/app/src/main/AndroidManifest.xml"
tree = ET.parse(manifest)
application = tree.getroot().find("application")
if application is None:
    print("SECURITY GATE FAIL: manifest missing application", file=sys.stderr); sys.exit(1)
if application.get(A + "allowBackup") != "false":
    print("SECURITY GATE FAIL: allowBackup must be false", file=sys.stderr); sys.exit(1)
if application.get(A + "networkSecurityConfig") != "@xml/network_security_config":
    print("SECURITY GATE FAIL: networkSecurityConfig missing", file=sys.stderr); sys.exit(1)
allowed_exported = {
    ("activity", ".MainActivity"),
    ("service", ".tile.GuardianTileService"),
    ("receiver", ".service.BootReceiver"),
}
seen = set()
for tag in ("activity", "service", "receiver", "provider"):
    for node in application.findall(tag):
        name = node.get(A + "name")
        exported = node.get(A + "exported")
        if exported not in ("true", "false"):
            print(f"SECURITY GATE FAIL: {tag} {name} missing explicit exported", file=sys.stderr); sys.exit(1)
        if exported == "true":
            key = (tag, name)
            if key not in allowed_exported:
                print(f"SECURITY GATE FAIL: unexpected exported component {tag} {name}", file=sys.stderr); sys.exit(1)
            seen.add(key)
missing = allowed_exported - seen
if missing:
    print(f"SECURITY GATE FAIL: expected exported components missing: {sorted(missing)}", file=sys.stderr); sys.exit(1)
# Backups/extraction must exclude every sensitive domain.
rules = root / "android/app/src/main/res/xml/data_extraction_rules.xml"
text = rules.read_text() if rules.exists() else ""
for domain in ("root", "database", "sharedpref", "file", "external"):
    if f'domain="{domain}"' not in text:
        print(f"SECURITY GATE FAIL: data extraction rules do not exclude domain {domain}", file=sys.stderr); sys.exit(1)
PY
fi

# 3. Vulnerability exceptions must be expiry-dated and justified (empty list is valid).
python3 - "$ROOT" <<'PY'
import json, sys, datetime
from pathlib import Path
root = Path(sys.argv[1])
path = root / "scripts/ci/security-exceptions.json"
if path.exists():
    try:
        data = json.loads(path.read_text())
    except Exception as exc:
        print(f"SECURITY GATE FAIL: invalid security-exceptions.json: {exc}", file=sys.stderr); sys.exit(1)
    today = datetime.date.today()
    for item in data:
        for key in ("id", "package", "reason", "expires"):
            if not str(item.get(key, "")).strip():
                print(f"SECURITY GATE FAIL: exception missing {key}: {item}", file=sys.stderr); sys.exit(1)
        try:
            expires = datetime.date.fromisoformat(item["expires"])
        except Exception:
            print(f"SECURITY GATE FAIL: exception has invalid expiry: {item}", file=sys.stderr); sys.exit(1)
        if expires < today:
            print(f"SECURITY GATE FAIL: expired vulnerability exception {item['id']} ({expires})", file=sys.stderr); sys.exit(1)
print("security-ok")
PY
