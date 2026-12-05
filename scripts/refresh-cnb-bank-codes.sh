#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
# Download a fresh unmodified ČNB payment-system code list (ČKPS).
# The CSV body must stay a faithful copy. After a download, update
# cnb-bank-codes.properties (ckpsVersion, validFrom, snapshotDate, sha256)
# from https://www.cnb.cz/cs/platebni-styk/ucty-kody-bank/ and re-run tests.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="$ROOT/czech-identifiers-core/src/main/resources/io/github/palaondra/czechidentifiers/cnb/kody_bank_CR.csv"
URL="https://www.cnb.cz/cs/platebni-styk/.galleries/ucty_kody_bank/download/kody_bank_CR.csv"
TMP="$(mktemp)"
trap 'rm -f "$TMP"' EXIT

curl -fsSL --retry 3 -o "$TMP" "$URL"
cp "$TMP" "$DEST"
if command -v sha256sum >/dev/null 2>&1; then
  sha256sum "$DEST"
elif command -v shasum >/dev/null 2>&1; then
  shasum -a 256 "$DEST"
fi

cat <<'EOF'

Downloaded the ČNB ČKPS CSV. Attribution required on every copy: Source: ČNB.
Do not edit the CSV contents (do not re-encode, trim fields, or add a trailing newline).
Update cnb-bank-codes.properties if the version or the "valid from" date changed,
set snapshotDate to the download date, set sha256 to the sum printed above,
then run: mvn -B verify
Index of published lists: https://www.cnb.cz/cs/platebni-styk/ucty-kody-bank/
EOF
