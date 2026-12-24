#!/usr/bin/env bash
# Secret-scan gate: no keystores, private keys, or token-shaped strings in the tree.
# Usage: check-secrets.sh [repo-root]
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
cd "$ROOT"

fail() { echo "SECRETS GATE FAIL: $*" >&2; exit 1; }

# 1. Keystores / env files / signing material must never be committed
while IFS= read -r f; do
  fail "committed keystore/secret file: $f (fix: remove from repo and rotate key)"
done < <(find . -path ./.git -prune -o -type f \( \
  -name '*.jks' -o -name '*.keystore' -o -name '*.p12' -o -name '*.pfx' \
  -o -name '*.pem' -o -name '*.key' -o -name '.env' -o -name '.env.*' \
  -o -name 'google-services.json' -o -name 'key.properties' \) -print)

# 2. Private key headers / known token shapes (exclude .git, build dirs and this scanner)
PATTERN='-----BEGIN (RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----|ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|AKIA[0-9A-Z]{16}|AIza[0-9A-Za-z_-]{35}'
if matches=$(grep -rInE --exclude-dir=.git --exclude-dir=build --exclude-dir=target --exclude-dir=.gradle \
    --exclude=check-secrets.sh "$PATTERN" . 2>/dev/null); then
  echo "$matches" >&2
  fail "token/private-key pattern found (fix: remove secret, rotate it, keep only placeholders in docs)"
fi

# 3. Android signing passwords hardcoded (allow obvious test placeholders)
if matches=$(grep -rInE --exclude-dir=.git --exclude-dir=build --exclude-dir=target --exclude-dir=.gradle \
    '(storePassword|keyPassword|KEYSTORE_PASSWORD|KEY_PASSWORD)\s*[=:]\s*"[^"$][^"]{5,}"' . 2>/dev/null); then
  echo "$matches" >&2
  fail "hardcoded signing password found (fix: read from GitHub Secrets only)"
fi

echo "secrets-ok"
