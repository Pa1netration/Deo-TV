#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")"
old=Pa1netration/Buntal-TV
new=Pa1netration/Deo-TV
[[ $(git branch --show-current) == main ]]
[[ -f LICENSE && -f PRIVACY.md && -f sign-deo.sh ]]
grep -Fq 'versionCode 2498' smarttubetv/build.gradle
grep -Fq 'versionName "1.4.1"' smarttubetv/build.gradle
grep -Fq 'Deo_TV_1.4.1_release_universal.apk' sign-deo.sh
# Confirm repository identity and visibility before renaming.
repo=$(gh repo view "$old" --json nameWithOwner,isPrivate --jq 'select(.isPrivate == true) | .nameWithOwner')
[[ "$repo" == "$old" || "$repo" == "$new" ]] || { echo 'Unexpected repository or visibility'; exit 1; }
if [[ "$repo" == "$old" ]]; then
  gh repo rename Deo-TV --repo "$old" --yes
fi
[[ $(gh repo view "$new" --json nameWithOwner,isPrivate --jq 'select(.isPrivate == true) | .nameWithOwner') == "$new" ]]
git remote set-url origin "https://github.com/$new.git"
secrets=$(gh secret list --repo "$new" --json name --jq '.[].name')
for key in DEO_KEYSTORE_B64 DEO_KEYSTORE_PASSWORD DEO_CERT_SHA256; do
  grep -Fxq "$key" <<< "$secrets" || { echo "Missing secret: $key"; exit 1; }
done
rm -f .github/workflows/build-buntal.yml cleanup-deo-legacy.sh cleanup-buntal-docs.sh Buntal_TV_Design_Reference.png
# Stage only known release changes; do not stage credentials or unrelated changes.
git add -A -- README.md CHANGELOG.md common/src/main/res/values/deo_branding.xml .github/workflows finalize-deo.sh publish-deo.sh
for f in cleanup-deo-legacy.sh cleanup-buntal-docs.sh Buntal_TV_Design_Reference.png; do
  if git ls-files --error-unmatch "$f" >/dev/null 2>&1; then git add -u -- "$f"; fi
done
if ! git diff --cached --quiet; then git commit -m 'Deo TV 1.4.1 stable release preparation'; fi
git push origin main
gh workflow run build-deo.yml --repo "$new" --ref main
printf 'Build commit: %s\n' "$(git rev-parse HEAD)"
printf 'After successful build, run: bash publish-deo.sh RUN_ID\n'
