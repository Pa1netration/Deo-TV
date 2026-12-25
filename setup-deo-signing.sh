#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")"
for c in gh keytool base64 sha256sum; do command -v "$c" >/dev/null || { echo "Missing $c"; exit 1; }; done
# Require explicit confirmation of the repository before uploading secrets.
repo=$(gh repo view --json nameWithOwner --jq .nameWithOwner)
printf 'Target repository: %s\n' "$repo"
read -r -p 'Type YES to continue: ' ok
[[ "$ok" == YES ]] || exit 1
umask 077
mkdir -p "$HOME/.deo-signing"
KEY="$HOME/.deo-signing/deo-release.p12"
read -r -s -p 'Keystore password (existing or new, at least 12 characters): ' DEO_PASS; echo
[[ ${#DEO_PASS} -ge 12 ]] || { echo 'Password too short'; exit 1; }
export DEO_PASS
if [[ ! -f "$KEY" ]]; then
  read -r -s -p 'Confirm password: ' confirm; echo
  [[ "$DEO_PASS" == "$confirm" ]] || { echo 'Passwords differ'; exit 1; }
  keytool -genkeypair -storetype PKCS12 -keystore "$KEY" -alias deo -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Deo TV Release' -storepass:env DEO_PASS
fi
fingerprint=$(keytool -exportcert -storetype PKCS12 -keystore "$KEY" -alias deo -storepass:env DEO_PASS | sha256sum | cut -d' ' -f1)
[[ "$fingerprint" =~ ^[0-9a-f]{64}$ ]]
base64 -w0 "$KEY" | gh secret set DEO_KEYSTORE_B64 --repo "$repo"
printf '%s' "$DEO_PASS" | gh secret set DEO_KEYSTORE_PASSWORD --repo "$repo"
printf '%s' "$fingerprint" | gh secret set DEO_CERT_SHA256 --repo "$repo"
unset DEO_PASS confirm
printf 'Certificate SHA256: %s\nKeystore: %s\nBack up the keystore securely outside this repository. Never regenerate it for updates.\n' "$fingerprint" "$KEY"
