package com.liskovsoft.smartyoutubetv2.tv.ui.adaptive;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.util.Log;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity;

/** Native-density mobile shell. Content access remains in the authenticated TV flow. */
public final class AdaptiveLauncherActivity extends Activity {
    private static final int BG = Color.rgb(11, 14, 25);
    private static final int PANEL = Color.rgb(25, 34, 51);
    private static final int SELECTED = Color.rgb(57, 48, 99);
    private static final int MUTED = Color.rgb(185, 193, 211);
    private static final int[] PAGES = {R.string.deo_nav_home, R.string.deo_nav_shorts,
            R.string.deo_nav_kids, R.string.deo_nav_history, R.string.deo_nav_search,
            R.string.deo_nav_account, R.string.deo_nav_settings, R.string.deo_nav_update,
            R.string.deo_nav_about};
    private int page;
    private boolean menu;
    private AdaptiveDevicePolicy.Mode mode;
    private FrameLayout body;
    private LinearLayout bottom;
    private Button menuButton;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        mode = AdaptiveDeviceDetector.detect(this);
        Log.i("DeoAdaptive", "Detected mode: " + mode.name());
        if (mode == AdaptiveDevicePolicy.Mode.TV) {
            openExistingInterface();
            return;
        }
        if (state != null) {
            page = Math.max(0, Math.min(PAGES.length - 1, state.getInt("page", 0)));
            menu = state.getBoolean("menu", false);
        }
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(PANEL);
        buildShell();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("page", page);
        state.putBoolean("menu", menu);
        super.onSaveInstanceState(state);
    }

    private void openExistingInterface() {
        // Do not bypass SplashPresenter or route directly to content activities.
        Intent intent = new Intent(this, SplashActivity.class);
        intent.setAction(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        startActivity(intent);
        finish();
    }

    private void buildShell() {
        LinearLayout root = column();
        root.setBackgroundColor(BG);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(PANEL);
        menuButton = button("☰", () -> toggleMenu());
        header.addView(menuButton, new LinearLayout.LayoutParams(dp(48), dp(56)));
        TextView brand = text("Deo TV", 20, Color.WHITE);
        brand.setTypeface(null, Typeface.BOLD);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        Button search = button(getString(R.string.deo_nav_search), () -> select(4));
        Button account = button(getString(R.string.deo_nav_account), () -> select(5));
        header.addView(search, new LinearLayout.LayoutParams(-2, dp(56)));
        header.addView(account, new LinearLayout.LayoutParams(-2, dp(56)));
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));
        body = new FrameLayout(this);
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        bottom = new LinearLayout(this);
        bottom.setBackgroundColor(PANEL);
        root.addView(bottom, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        render();
    }

    private void select(int index) {
        page = index;
        menu = false;
        render();
    }

    private void toggleMenu() { menu = !menu; render(); }

    private void render() {
        menuButton.setText(menu ? "×" : "☰");
        menuButton.setContentDescription(getString(menu ? R.string.deo_nav_close : R.string.deo_nav_menu));
        body.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = column();
        content.setPadding(dp(16), dp(16), dp(16), dp(16));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        body.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        if (menu) {
            content.setBackgroundColor(PANEL);
            content.addView(text(getString(R.string.deo_nav_menu), 22, Color.WHITE));
            for (int i = 0; i < PAGES.length; i++) {
                final int index = i;
                Button item = button(getString(PAGES[i]), () -> select(index));
                item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                style(item, i == page);
                content.addView(item, new LinearLayout.LayoutParams(-1, -2));
            }
        } else {
            TextView title = text(getString(PAGES[page]), 26, Color.WHITE);
            title.setTypeface(null, Typeface.BOLD);
            content.addView(title);
            content.addView(text(getString(mode == AdaptiveDevicePolicy.Mode.TABLET
                    ? R.string.deo_adaptive_tablet : R.string.deo_adaptive_mobile), 14, MUTED));
            TextView message = text(getString(page == 8 ? R.string.deo_nav_about_text
                    : R.string.deo_nav_pending), 16, MUTED);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
            mp.topMargin = dp(20); mp.bottomMargin = dp(20);
            content.addView(message, mp);
            Button open = button(getString(R.string.deo_adaptive_open_legacy), this::openExistingInterface);
            style(open, true);
            content.addView(open, new LinearLayout.LayoutParams(-1, -2));
        }
        bottom.removeAllViews();
        int[] quick = {0, 1, 3, -1};
        for (int index : quick) {
            Button item = button(getString(index < 0 ? R.string.deo_nav_menu : PAGES[index]),
                    () -> { if (index < 0) toggleMenu(); else select(index); });
            item.setTextSize(12);
            style(item, index < 0 ? menu : !menu && page == index);
            bottom.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
    }

    @Override public void onBackPressed() {
        if (menu) { menu = false; render(); }
        else if (page != 0) select(0);
        else super.onBackPressed();
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }
    private Button button(String label, Runnable action) {
        Button view = new Button(this);
        view.setText(label);
        view.setAllCaps(false);
        view.setTextColor(Color.WHITE);
        view.setTextSize(14);
        view.setMinHeight(dp(48));
        view.setMinimumHeight(dp(48));
        view.setMinWidth(0);
        view.setMinimumWidth(0);
        view.setPadding(dp(6), dp(8), dp(6), dp(8));
        style(view, false);
        view.setOnClickListener(v -> action.run());
        return view;
    }
    private void style(Button view, boolean active) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(active ? SELECTED : PANEL);
        shape.setCornerRadius(dp(8));
        if (active) shape.setStroke(dp(2), Color.rgb(185, 173, 255));
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), shape, null));
        view.setSelected(active);
    }
    private TextView text(String value, int sp, int color) {
        TextView view = new TextView(this);
        view.setText(value); view.setTextSize(sp); view.setTextColor(color);
        return view;
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
