package com.liskovsoft.smartyoutubetv2.tv.ui.adaptive;

import android.app.UiModeManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;

/** Reads the current device configuration without modifying shared preferences or density. */
public final class AdaptiveDeviceDetector {
    private AdaptiveDeviceDetector() {}

    public static AdaptiveDevicePolicy.Mode detect(Context context) {
        Configuration config = context.getResources().getConfiguration();
        PackageManager pm = context.getPackageManager();
        UiModeManager uiMode = (UiModeManager) context.getSystemService(Context.UI_MODE_SERVICE);
        boolean television = (config.uiMode & Configuration.UI_MODE_TYPE_MASK)
                == Configuration.UI_MODE_TYPE_TELEVISION
                || (uiMode != null && uiMode.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION);
        int width = config.smallestScreenWidthDp;
        if (width <= 0) {
            width = Math.min(config.screenWidthDp, config.screenHeightDp);
        }
        return AdaptiveDevicePolicy.classify(television,
                pm.hasSystemFeature("android.software.leanback"),
                pm.hasSystemFeature("android.hardware.type.television"),
                pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN), width);
    }
}
