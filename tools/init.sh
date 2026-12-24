#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

PASS=""
[ -f signing.properties ] && PASS=$(grep '^STORE_PASS=' signing.properties | cut -d= -f2-)

if [ ! -f release.jks ] || [ -z "$PASS" ]; then
  PASS=$(openssl rand -hex 16)
  rm -f release.jks
  keytool -genkeypair -keystore release.jks -alias cvix \
    -keyalg RSA -keysize 4096 -validity 12000 \
    -storepass "$PASS" -keypass "$PASS" -dname "CN=CVIX,O=CVIX,C=TN"
  printf 'STORE_PASS=%s\nKEY_PASS=%s\nKEY_ALIAS=cvix\n' "$PASS" "$PASS" > signing.properties
  echo "[+] keystore"
fi

mkdir -p app/src/main/res/raw

if [ ! -f tools/private.pem ]; then
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out tools/private.pem
  echo "[+] license key"
fi
if [ ! -f app/src/main/res/raw/cvix_pub ]; then
  openssl rsa -in tools/private.pem -pubout -outform DER -out app/src/main/res/raw/cvix_pub 2>/dev/null
  echo "[+] public key"
fi

RAW=$(keytool -list -v -keystore release.jks -storepass "$PASS" -alias cvix \
      | grep -m1 'SHA256:' | sed 's/.*SHA256: //' | tr -d ':' | tr 'A-F' 'a-f')
python3 - "$RAW" <<'PY'
import re, sys, pathlib
h = sys.argv[1].strip()
assert len(h) == 64, "bad hash: %r" % h
p = pathlib.Path('app/src/main/cpp/integrity.h')
p.write_text(re.sub(r'kExpectedCertSha256\[\] *=\s*\n?\s*"[0-9a-f]*"',
                    'kExpectedCertSha256[] =\n    "%s"' % h, p.read_text()))
print('[+] pinned:', h[:16] + '...')
PY
echo "[ok]"
