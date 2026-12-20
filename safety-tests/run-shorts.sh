#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
BUILD=$(mktemp -d)
trap 'rm -rf "$BUILD"' EXIT
javac -encoding UTF-8 -d "$BUILD" smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/playback/other/BuntalShortsMetrics.java safety-tests/BuntalShortsMetricsTest.java
java -cp "$BUILD" BuntalShortsMetricsTest
