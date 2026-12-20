package com.liskovsoft.smartyoutubetv2.common.exoplayer.other;

import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.audio.BaseAudioProcessor;
import java.nio.ByteBuffer;

/** PCM16 mono/stereo, ~20 ms analysis windows, reused ExoPlayer output buffer. */
public final class BuntalAudioLevelProcessor extends BaseAudioProcessor {
    private double gain = 1.0;
    @Override public boolean configure(int rate, int channels, int inputEncoding) {
        return setInputFormat(rate, channels, inputEncoding);
    }
    @Override public boolean isActive() {
        return sampleRateHz > 0 && encoding == C.ENCODING_PCM_16BIT && channelCount >= 1 && channelCount <= 2;
    }
    @Override public void queueInput(ByteBuffer input) {
        int bytes = input.remaining();
        if (bytes == 0) return;
        ByteBuffer output = replaceOutputBuffer(bytes);
        if (!isActive()) { output.put(input); output.flip(); return; }
        int frameBytes = channelCount * 2;
        int windowBytes = Math.max(frameBytes, (sampleRateHz / 50) * frameBytes);
        while (input.remaining() >= frameBytes) {
            int size = Math.min(windowBytes, input.remaining());
            size -= size % frameBytes;
            int start = input.position();
            int end = start + size;
            double squares = 0;
            int peak = 0;
            for (int i = start; i < end; i += 2) {
                int sample = input.getShort(i);
                squares += (double) sample * sample;
                peak = Math.max(peak, Math.abs(sample));
            }
            double rms = Math.sqrt(squares / (size / 2)) / 32768.0;
            double target = BuntalAudioLevel.desiredGain(rms, peak);
            double previous = gain;
            gain = BuntalAudioLevel.smooth(gain, target, peak);
            // Interpolate gain over each frame, keeping left/right balance identical.
            int frames = size / frameBytes;
            double step = (gain - previous) / frames;
            double peakGain = peak > 0 ? BuntalAudioLevel.CEILING / (double) peak : BuntalAudioLevel.MAX_GAIN;
            for (int frame = 1; frame <= frames; frame++) {
                double applied = Math.min(previous + step * frame, peakGain);
                for (int ch = 0; ch < channelCount; ch++) output.putShort(BuntalAudioLevel.limit(input.getShort(), applied));
            }
        }
        // ExoPlayer supplies frame-aligned PCM; preserve any unexpected trailing bytes.
        output.put(input);
        output.flip();
    }
    @Override protected void onFlush() { gain = 1.0; }
}
