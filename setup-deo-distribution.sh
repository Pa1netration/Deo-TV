#!/usr/bin/env bash
set -euo pipefail
gh repo view Pa1netration/Deo-TV --json visibility --jq .visibility | grep -qx PUBLIC
echo "Public Deo-TV repository is ready. No separate distribution repo or token needed."
