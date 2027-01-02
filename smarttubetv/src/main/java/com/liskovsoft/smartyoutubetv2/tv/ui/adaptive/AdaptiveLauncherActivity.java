package com.liskovsoft.smartyoutubetv2.tv.ui.adaptive;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.util.Log;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity;

/** Phase 1: native-density entry screen. All actual content uses the existing splash/auth flow. */
public final class AdaptiveLauncherActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AdaptiveDevicePolicy.Mode mode = AdaptiveDeviceDetector.detect(this);
        Log.i("DeoAdaptive", "Detected mode: " + mode.name());
        if (mode == AdaptiveDevicePolicy.Mode.TV) {
            openExistingInterface();
            return;
        }
        showPreview(mode);
    }

    private void openExistingInterface() {
        // Never directly open BrowseActivity: SplashPresenter owns the account/master-password checks.
        Intent intent = new Intent(this, SplashActivity.class);
        intent.setAction(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        startActivity(intent);
        finish();
    }

    private void showPreview(AdaptiveDevicePolicy.Mode mode) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(11, 14, 25));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        int padding = dp(24);
        content.setPadding(padding, padding, padding, padding);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        TextView title = text(getString(R.string.deo_adaptive_title), 30, Color.WHITE);
        content.addView(title);
        TextView subtitle = text(getString(mode == AdaptiveDevicePolicy.Mode.TABLET
                ? R.string.deo_adaptive_tablet : R.string.deo_adaptive_mobile), 20, Color.rgb(185, 173, 255));
        content.addView(subtitle);
        TextView description = text(getString(R.string.deo_adaptive_preview), 16, Color.rgb(224, 229, 240));
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.topMargin = dp(20);
        descriptionParams.bottomMargin = dp(20);
        content.addView(description, descriptionParams);
        Button open = new Button(this);
        open.setText(R.string.deo_adaptive_open_legacy);
        open.setMinHeight(dp(56));
        open.setAllCaps(false);
        open.setOnClickListener(v -> openExistingInterface());
        content.addView(open, new LinearLayout.LayoutParams(-1, -2));
        setContentView(scroll);
    }

    private TextView text(String value, int sp, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
