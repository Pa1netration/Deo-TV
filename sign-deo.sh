#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")"
: "${DEO_KEYSTORE_B64:?Missing DEO_KEYSTORE_B64 secret}"
: "${DEO_KEYSTORE_PASSWORD:?Missing DEO_KEYSTORE_PASSWORD secret}"
: "${DEO_CERT_SHA256:?Missing DEO_CERT_SHA256 secret}"
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
: "${SDK:?Android SDK missing}"
SIGNER=$(find "$SDK/build-tools" -maxdepth 2 -name apksigner -type f | sort -V | tail -1)
[[ -n "$SIGNER" && -x "$SIGNER" ]]
ALIGN="$(dirname "$SIGNER")/zipalign"
AAPT="$(dirname "$SIGNER")/aapt"
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
umask 077
printf '%s' "$DEO_KEYSTORE_B64" | base64 -d > "$TMP/deo.p12"
# Align before signing; never publish an unverified file.
"$ALIGN" -f 4 deo-unsigned/Deo_TV_unsigned.apk "$TMP/aligned.apk"
"$SIGNER" sign --ks "$TMP/deo.p12" --ks-type PKCS12 --ks-key-alias deo --ks-pass env:DEO_KEYSTORE_PASSWORD --key-pass env:DEO_KEYSTORE_PASSWORD --out "$TMP/signed.apk" "$TMP/aligned.apk"
"$SIGNER" verify --verbose --print-certs "$TMP/signed.apk" > "$TMP/SIGNING.txt"
actual=$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$TMP/SIGNING.txt")
expected=$(printf '%s' "$DEO_CERT_SHA256" | tr -d ':[:space:]' | tr '[:upper:]' '[:lower:]')
[[ "$actual" == "$expected" && "$expected" =~ ^[0-9a-f]{64}$ ]] || { echo 'Signing certificate mismatch'; exit 1; }
"$AAPT" dump badging "$TMP/signed.apk" | sed -n '1p' >> "$TMP/SIGNING.txt"
grep -Fq "package: name='org.smarttube.stable'" "$TMP/SIGNING.txt"
mkdir -p buntal-output
cp "$TMP/signed.apk" buntal-output/Deo_TV_1.0_release_universal.apk
cp "$TMP/SIGNING.txt" buntal-output/SIGNING.txt
(cd buntal-output && sha256sum Deo_TV_1.0_release_universal.apk > SHA256.txt)
echo 'Release APK signature and application ID verified.'
