package com.liskovsoft.smartyoutubetv2.tv.ui.playback;

/** Pure gesture classification; input distances are density-independent pixels. */
public final class MobileShortGesture {
    public static final int NONE = 0, TAP = 1, NEXT = 2, PREVIOUS = 3, CONTROLS = 4;
    private MobileShortGesture() {}
    public static int classify(float dx, float dy, long elapsedMs) {
        if (elapsedMs < 0 || elapsedMs > 1500) return NONE;
        if (Math.abs(dy) >= 64 && Math.abs(dy) >= 1.5f * Math.abs(dx)) {
            return dy > 0 ? NEXT : PREVIOUS;
        }
        if (Math.abs(dx) <= 12 && Math.abs(dy) <= 12) {
            return elapsedMs <= 350 ? TAP : elapsedMs >= 550 ? CONTROLS : NONE;
        }
        return NONE;
    }
}
