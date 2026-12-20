package com.liskovsoft.smartyoutubetv2.tv.ui.playback.other;

/** Pure geometry and timeline math, independent of Android. */
public final class BuntalShortsMetrics {
    private BuntalShortsMetrics() { }

    public static int[] gutters(int width, int height, int left, int right, int margin,
                                int gap, int minWidth, int maxWidth, int minHeight) {
        if (width <= height || height < minHeight || left < 0 || right <= left || right > width) return null;
        int a = Math.min(maxWidth, left - margin - gap);
        int b = Math.min(maxWidth, width - right - margin - gap);
        if (a < minWidth || b < minWidth) return null;
        return new int[] {a, b};
    }

    public static int progress(long position, long duration) {
        if (duration <= 0 || position <= 0) return 0;
        if (position >= duration) return 1000;
        return (int) (1000.0 * position / duration);
    }
}
