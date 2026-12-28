#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")"
repo=Pa1netration/Deo-TV
id=${1:?Usage: bash publish-deo.sh RUN_ID}
[[ "$id" =~ ^[0-9]+$ ]]
sha=$(git rev-parse HEAD)
[[ $(gh run view "$id" -R "$repo" --json conclusion,headSha,headBranch,workflowName --jq 'select(.conclusion == "success" and .headBranch == "main" and .workflowName == "Build Deo TV signed release APK") | .headSha') == "$sha" ]]
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
gh run download "$id" -R "$repo" -n Deo-TV-build-result -D "$work"
apk=Deo_TV_1.5_release_universal.apk
(cd "$work"; [[ -s "$apk" && -s SIGNING.txt && -s SHA256.txt ]]; sha256sum -c SHA256.txt; grep -Fq "package: name='org.deotv.stable' versionCode='2499' versionName='1.5'" SIGNING.txt)
if git rev-parse -q --verify refs/tags/v1.5 >/dev/null; then
  [[ $(git rev-list -n 1 v1.5) == "$sha" ]]
else
  git tag -a v1.5 "$sha" -m 'Deo TV 1.5 Stable'
fi
git push origin refs/tags/v1.5
gh release create v1.5 "$work/$apk" "$work/SHA256.txt" "$work/SIGNING.txt" -R "$repo" --verify-tag --prerelease --title 'Deo TV 1.5 Package Migration Candidate' --notes-file CHANGELOG.md
