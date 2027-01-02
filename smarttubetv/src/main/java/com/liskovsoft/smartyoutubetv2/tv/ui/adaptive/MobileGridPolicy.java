package com.liskovsoft.smartyoutubetv2.tv.ui.adaptive;

/** Responsive feed geometry in density-independent pixels. */
public final class MobileGridPolicy {
    private MobileGridPolicy() {}
    public static int columns(int widthDp) {
        if (widthDp >= 1200) return 4;
        if (widthDp >= 840) return 3;
        if (widthDp >= 560) return 2;
        return 1;
    }
    public static int resumeWidth(int widthDp) {
        return widthDp >= 840 ? 240 : widthDp >= 560 ? 216 : 184;
    }
}
