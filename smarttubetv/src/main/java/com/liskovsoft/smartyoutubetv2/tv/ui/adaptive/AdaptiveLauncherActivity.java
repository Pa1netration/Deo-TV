package com.liskovsoft.smartyoutubetv2.tv.ui.adaptive;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity;

/** Both device types use the existing authenticated startup sequence. */
public final class AdaptiveLauncherActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent intent = new Intent(this, SplashActivity.class);
        intent.setAction(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        startActivity(intent);
        finish();
    }
}
