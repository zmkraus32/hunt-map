#!/usr/bin/env bash
# Signs the app: sign.sh <unsigned.apk> <signed.apk>
# Releases use the private key in the repo's SIGNING_KEY secret (a base64 keystore). signing.lineage
# is public. It lets phones that have the first test builds accept the new key and keep their data.
# Without the secret, the build gets a throwaway key: fine for testing, never released.
set -euo pipefail
cd "$(dirname "$0")"
tools=$(ls -d "$ANDROID_HOME"/build-tools/3[5-9]* | sort -V | tail -1)
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT; key="$tmp/key"
opts=(--min-sdk-version 29 --v1-signing-enabled false)
if [ -n "${SIGNING_KEY:-}" ]; then
  printf '%s' "$SIGNING_KEY" | tr -d '[:space:]' | base64 -d > "$key"
  opts+=(--v2-signing-enabled false --lineage signing.lineage --rotation-min-sdk-version 28)
else
  keytool -genkeypair -keystore "$key" -storetype pkcs12 -storepass huntmap -alias personal -keyalg RSA -keysize 2048 -validity 30 -dname "CN=Throwaway"
fi
"$tools/apksigner" sign --ks "$key" --ks-pass pass:huntmap --ks-key-alias personal "${opts[@]}" --out "$2" "$1"
"$tools/apksigner" verify --min-sdk-version 29 --print-certs "$2"
