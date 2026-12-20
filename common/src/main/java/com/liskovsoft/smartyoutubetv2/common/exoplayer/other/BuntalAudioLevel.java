package com.liskovsoft.smartyoutubetv2.common.exoplayer.other;

/** Conservative short-window RMS leveling. No changes to device volume or stream format. */
public final class BuntalAudioLevel {
    private static final double TARGET_RMS = 0.126; // approximately -18 dBFS, not LUFS
    public static final double MAX_GAIN = 1.4;
    public static final int CEILING = 26000; // approximately -2 dBFS
    private BuntalAudioLevel() {}
    public static double desiredGain(double rms, int peak) {
        if (peak <= 0 || rms < 0.008) return 1.0; // do not amplify silence/noise
        double target = Math.max(.20, Math.min(MAX_GAIN, TARGET_RMS / rms));
        return Math.min(target, CEILING / (double) peak);
    }
    public static double smooth(double previous, double desired, int peak) {
        double next = previous + (desired - previous) * (desired < previous ? .55 : .045);
        return peak > 0 ? Math.min(next, CEILING / (double) peak) : next;
    }
    public static short limit(int sample, double gain) {
        int value = (int) Math.round(sample * gain);
        return (short) Math.max(-CEILING, Math.min(CEILING, value));
    }
}
