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
# Compare the configured fingerprint with the actual keystore before signing.
normalize_fingerprint() {
  LC_ALL=C tr -d ':[:space:]' | LC_ALL=C tr '[:upper:]' '[:lower:]'
}
expected=$(printf '%s' "$DEO_CERT_SHA256" | normalize_fingerprint)
[[ "$expected" =~ ^[0-9a-f]{64}$ ]] || { echo 'Invalid DEO_CERT_SHA256 format'; exit 1; }
keytool -exportcert -storetype PKCS12 -keystore "$TMP/deo.p12" -alias deo -storepass:env DEO_KEYSTORE_PASSWORD > "$TMP/cert.der"
keystore_digest=$(sha256sum "$TMP/cert.der" | cut -d' ' -f1)
[[ "$keystore_digest" == "$expected" ]] || { echo 'Configured fingerprint differs from keystore; rerun setup with existing key'; exit 1; }
# Align before signing; never publish an unverified file.
"$ALIGN" -f 4 deo-unsigned/Deo_TV_unsigned.apk "$TMP/aligned.apk"
"$SIGNER" sign --ks "$TMP/deo.p12" --ks-type PKCS12 --ks-key-alias deo --ks-pass env:DEO_KEYSTORE_PASSWORD --key-pass env:DEO_KEYSTORE_PASSWORD --out "$TMP/signed.apk" "$TMP/aligned.apk"
"$SIGNER" verify --verbose --print-certs "$TMP/signed.apk" > "$TMP/SIGNING.txt"
# Match signer certificate digest field irrespective of scheme prefix.
parse_signer_digests() {
  LC_ALL=C awk 'tolower($0) !~ /source[[:space:]]+stamp/ && tolower($0) ~ /^[[:space:]]*([[:alnum:]._-]+[[:space:]]+)*signer([[:space:]:#(]|$).*certificate[[:space:]]+sha-256[[:space:]]+digest[[:space:]]*:/ {
    line=$0
    sub(/^.*[Dd][Ii][Gg][Ee][Ss][Tt][[:space:]]*:[[:space:]]*/, "", line)
    print line
  }' "$1"
}
mapfile -t digests < <(parse_signer_digests "$TMP/SIGNING.txt")
if (( ${#digests[@]} == 0 )); then
  echo 'Unable to parse APK signer SHA-256 (no recognized signer labels)'
  # Print labels only, never secret fingerprint values.
  sed -nE 's/(.*[Dd][Ii][Gg][Ee][Ss][Tt][[:space:]]*:).*/\1 [redacted]/p' "$TMP/SIGNING.txt" || true
  exit 1
fi
for digest in "${digests[@]}"; do
  actual=$(printf '%s' "$digest" | normalize_fingerprint)
  [[ "$actual" =~ ^[0-9a-f]{64}$ ]] || { echo 'Invalid APK signer digest format'; exit 1; }
  [[ "$actual" == "$expected" && "$actual" == "$keystore_digest" ]] || { echo 'APK certificate differs from verified keystore'; exit 1; }
done
"$AAPT" dump badging "$TMP/signed.apk" | sed -n '1p' >> "$TMP/SIGNING.txt"
version=$(python3 deo-update/version.py)
read -r code name <<< "$version"
grep -Fq "package: name='org.deotv.stable' versionCode='$code' versionName='$name'" "$TMP/SIGNING.txt"
APK="Deo_TV_${name}_release_universal.apk"
mkdir -p buntal-output
cp "$TMP/signed.apk" "buntal-output/$APK"
cp "$TMP/SIGNING.txt" buntal-output/SIGNING.txt
(cd buntal-output && sha256sum "$APK" > SHA256.txt)
echo 'Release APK signature and application ID verified.'
