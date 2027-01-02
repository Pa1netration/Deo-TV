#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
BUILD=$(mktemp -d)
trap 'rm -rf "$BUILD"' EXIT
javac -encoding UTF-8 -d "$BUILD" smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/adaptive/MobileGridPolicy.java safety-tests/MobileGridPolicyTest.java
java -cp "$BUILD" MobileGridPolicyTest
