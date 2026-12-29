#!/usr/bin/env bash
set -Eeuo pipefail
ROOT=$(cd "$(dirname "$0")" && pwd)
BASE=03e17e30a205fd6abb7cbfd99131d5191c22b0f8
OUT="$ROOT/buntal-output"
mkdir -p "$OUT"
rm -f "$OUT"/*.apk "$OUT"/SHA256.txt "$OUT"/SIGNING.txt
mkdir -p "$ROOT/deo-unsigned"
rm -f "$ROOT/deo-unsigned"/*.apk
exec > >(tee "$OUT/build.log") 2>&1
for tool in git java javac tar; do command -v "$tool" >/dev/null || { echo "Missing: $tool"; exit 1; }; done
java -version
java -version 2>&1 | grep -q 'version "17\.' || { echo 'Use JDK 17 for Gradle 7.5 / AGP 7.4.2'; exit 1; }
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
if [[ -z "$SDK" || ! -d "$SDK" ]]; then echo 'Set ANDROID_HOME to installed Android SDK'; exit 1; fi
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
# Exact commit taken from the original GitHub ZIP archive comment.
git init -q "$WORK/source"
git -C "$WORK/source" remote add origin https://github.com/yuliskov/SmartTube.git
git -C "$WORK/source" fetch --depth=1 origin "$BASE"
git -C "$WORK/source" checkout --detach FETCH_HEAD
[[ $(git -C "$WORK/source" rev-parse HEAD) == "$BASE" ]]
grep -Fq 'versionName "33.01"' "$WORK/source/smarttubetv/build.gradle"
git -C "$WORK/source" submodule update --init --recursive --depth 1
# Overlay the modified archive, retaining the exact upstream submodule checkout.
tar -C "$ROOT" --exclude='./.git' --exclude='./.github' --exclude='./SharedModules' --exclude='./MediaServiceCore' --exclude='./buntal-output' --exclude='./deo-unsigned' --exclude='*.jks' --exclude='*.p12' --exclude='*.keystore' --exclude='./local.properties' --exclude='./keystore.properties' --exclude='./build-buntal.sh' -cf - . | tar -C "$WORK/source" -xf -
cd "$WORK/source"
for f in SharedModules/core_settings.gradle SharedModules/constants.gradle MediaServiceCore/core_settings.gradle; do [[ -f "$f" ]] || { echo "Missing $f"; exit 1; }; done
# Android Gradle Plugin resolves required SDK components if licenses are accepted.
bash safety-tests/run.sh
bash safety-tests/run-shorts.sh
bash safety-tests/run-rc.sh
python3 "$ROOT/migrate-deo-namespace.py" --workspace "$WORK/source"
bash gradlew :smarttubetv:assembleStstableRelease --no-daemon --stacktrace
shopt -s nullglob
apks=(smarttubetv/build/outputs/apk/ststable/release/*_universal.apk)
[[ ${#apks[@]} -eq 1 ]] || { echo 'Expected exactly one universal release APK'; exit 1; }
cp "${apks[0]}" "$ROOT/deo-unsigned/Deo_TV_unsigned.apk"
echo 'Release APK built; signing and verification required.'
