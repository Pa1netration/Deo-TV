#!/usr/bin/env bash
set -Eeuo pipefail
SOURCE=Pa1netration/Deo-TV
DIST=Pa1netration/Deo-TV-Releases
[[ $(gh repo view "$SOURCE" --json visibility --jq .visibility) == PRIVATE ]] || { echo 'Expected private development repository'; exit 1; }
if ! gh repo view "$DIST" --json nameWithOwner,visibility; then
  echo "This creates a PUBLIC APK distribution repository: $DIST. The development repository remains private."
  read -r -p 'Type YES to create it: ' answer
  [[ $answer == YES ]] || exit 1
  gh repo create "$DIST" --public --add-readme --description 'Official Deo TV signed APK distribution'
fi
[[ $(gh repo view "$DIST" --json visibility --jq .visibility) == PUBLIC ]] || { echo 'Distribution repository must be public; not changing visibility automatically'; exit 1; }
echo "Distribution repository ready: https://github.com/$DIST"
echo 'Create a fine-grained GitHub token restricted to Deo-TV-Releases, Contents: Read and write.'
echo 'Then run: gh secret set DEO_RELEASE_TOKEN --repo Pa1netration/Deo-TV'
echo 'Enter the token at the prompt. Never paste it into chat or commit it.'
