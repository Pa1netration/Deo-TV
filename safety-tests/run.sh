#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
BUILD=$(mktemp -d)
trap 'rm -rf "$BUILD"' EXIT
javac -source 8 -target 8 -encoding UTF-8 -d "$BUILD" common/src/main/java/com/liskovsoft/smartyoutubetv2/common/safety/ContentSafetyPolicy.java safety-tests/ContentSafetyPolicyTest.java
java -cp "$BUILD" ContentSafetyPolicyTest
