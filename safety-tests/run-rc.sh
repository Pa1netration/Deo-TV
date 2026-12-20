#!/usr/bin/env bash
# Compile against the repository's real AudioProcessor and BaseAudioProcessor interfaces.
# Only Android-dependent constants/annotation are stubbed for this JVM test.
set -eu
cd "$(dirname "$0")/.."
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/stubs/com/google/android/exoplayer2" "$TMP/stubs/androidx/annotation" "$TMP/classes"
cat > "$TMP/stubs/com/google/android/exoplayer2/C.java" <<'EOF'
package com.google.android.exoplayer2;
public final class C { public static final int ENCODING_PCM_16BIT=2; public @interface PcmEncoding {} }
EOF
cat > "$TMP/stubs/com/google/android/exoplayer2/Format.java" <<'EOF'
package com.google.android.exoplayer2;
public final class Format { public static final int NO_VALUE=-1; }
EOF
cat > "$TMP/stubs/androidx/annotation/CallSuper.java" <<'EOF'
package androidx.annotation; public @interface CallSuper {}
EOF
E=exoplayer-amzn-2.10.6/library/core/src/main/java/com/google/android/exoplayer2/audio
C=common/src/main/java/com/liskovsoft/smartyoutubetv2/common
javac -source 8 -target 8 -encoding UTF-8 -d "$TMP/classes" \
 "$TMP/stubs/com/google/android/exoplayer2/C.java" "$TMP/stubs/com/google/android/exoplayer2/Format.java" "$TMP/stubs/androidx/annotation/CallSuper.java" \
 "$E/AudioProcessor.java" "$E/BaseAudioProcessor.java" \
 "$C/exoplayer/other/BuntalAudioLevel.java" "$C/exoplayer/other/BuntalAudioLevelProcessor.java" \
 "$C/app/presenters/BuntalResumePolicy.java" safety-tests/BuntalReleaseCandidateTest.java
java -cp "$TMP/classes" BuntalReleaseCandidateTest
