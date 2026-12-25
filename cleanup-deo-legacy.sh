#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
[[ "$(git rev-parse --show-toplevel)" == "$(pwd -P)" ]]
grep -Fq 'versionCode 2496' smarttubetv/build.gradle
[[ -f LICENSE && -f PRIVACY.md ]]
rm -f -- 'BUILD_GUIDE_MS.md' 'BUNTAL_CINEMATIC_PAGES_MS.md' 'BUNTAL_HOME_CINEMATIC_FIX.md' 'BUNTAL_HOTFIX_9_1_MS.md' 'BUNTAL_HOTFIX_9_2_MS.md' 'BUNTAL_NAVIGATION_FIX.md' 'BUNTAL_PERFORMANCE_STARTUP_MS.md' 'BUNTAL_PLAYER_REDESIGN_MS.md' 'BUNTAL_RELEASE_CANDIDATE_1_MS.md' 'BUNTAL_SAFETY_ENGINE_2_MS.md' 'BUNTAL_SHORTS_AUTOPLAY_PREBUFFER_MS.md' 'BUNTAL_SHORTS_REDESIGN_MS.md' 'BUNTAL_TV_README_MS.md' 'BUNTAL_TV_SCROLL_SHORTS_MS.md' 'BUILD_ATTEMPT.log' 'Buntal_TV_Design_Reference.png' 'cleanup-buntal-docs.sh'
printf "Legacy development files cleaned. Licenses retained.\n"
