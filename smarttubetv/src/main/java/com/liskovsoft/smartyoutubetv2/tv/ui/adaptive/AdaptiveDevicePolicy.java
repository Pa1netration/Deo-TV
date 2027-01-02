package com.liskovsoft.smartyoutubetv2.tv.ui.adaptive;

/** Pure device classification policy; independent of Android and display density overrides. */
public final class AdaptiveDevicePolicy {
    public enum Mode { TV, MOBILE, TABLET }

    private AdaptiveDevicePolicy() {}

    public static Mode classify(boolean televisionMode, boolean leanback,
                                boolean televisionFeature, boolean touchscreen,
                                int smallestWidthDp) {
        if (televisionMode || leanback || televisionFeature || !touchscreen) {
            return Mode.TV;
        }
        return smallestWidthDp >= 600 ? Mode.TABLET : Mode.MOBILE;
    }
}
