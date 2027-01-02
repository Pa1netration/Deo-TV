package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.os.Build.VERSION;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.RelativeLayout;
import android.util.TypedValue;
import com.liskovsoft.smartyoutubetv2.tv.ui.adaptive.AdaptiveDeviceDetector;
import com.liskovsoft.smartyoutubetv2.tv.ui.adaptive.AdaptiveDevicePolicy;

import androidx.fragment.app.Fragment;

import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.misc.GlobalKeyTranslator;
import com.liskovsoft.smartyoutubetv2.common.misc.PlayerKeyTranslator;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity;

public class AppDialogActivity extends MotherActivity {
    private static final String TAG = AppDialogActivity.class.getSimpleName();
    private AppDialogFragment mFragment;
    private GlobalKeyTranslator mGlobalKeyTranslator;
    private ImageButton mMobileBack;
    private View mMobileContent;
    private int mMobileOriginalTopMargin;
    private boolean mOutsideTouch;
    private boolean mOutsideTap;
    private float mOutsideX, mOutsideY;
    private View mOutsidePanel;
    private RelativeLayout mMobileRoot;
    private View mCenteredPanel;
    private FrameLayout.LayoutParams mOriginalPanelParams;
    private Drawable mOriginalPanelBackground, mOriginalRootBackground;
    private int mPanelLeft, mPanelTop, mPanelRight, mPanelBottom;
    private boolean mOriginalClip;
    private boolean mCentered;
    private final android.view.ViewTreeObserver.OnGlobalLayoutListener mDialogLayout = this::refreshCenteredDialog;

    // Only opt-in ordinary dialogs receive the new chrome. Do not change protected
    // confirmation screens or transient playback notifications.
    private void refreshCenteredDialog() {
        if (mMobileRoot == null || mMobileBack == null || mFragment == null) return;
        View panel = findViewById(R.id.settings_preference_fragment_container);
        boolean eligible = mFragment.allowsOutsideDismiss() && !mFragment.isOverlay()
                && panel != null && panel.getLayoutParams() instanceof FrameLayout.LayoutParams;
        if (!eligible) {
            restoreCenteredDialog();
            return;
        }
        if (mCenteredPanel != null && mCenteredPanel != panel) restoreCenteredDialog();
        int width = mMobileRoot.getWidth(), height = mMobileRoot.getHeight();
        if (width <= dp(96) || height <= dp(120)) return;
        if (!mCentered) {
            mCenteredPanel = panel;
            mOriginalPanelParams = new FrameLayout.LayoutParams((FrameLayout.LayoutParams) panel.getLayoutParams());
            mOriginalPanelBackground = panel.getBackground();
            mOriginalRootBackground = mMobileRoot.getBackground();
            mPanelLeft = panel.getPaddingLeft(); mPanelTop = panel.getPaddingTop();
            mPanelRight = panel.getPaddingRight(); mPanelBottom = panel.getPaddingBottom();
            mOriginalClip = panel.getClipToOutline();
            mCentered = true;
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFF222532);
            bg.setCornerRadius(dp(20));
            panel.setBackground(bg);
            panel.setClipToOutline(true);
            panel.setPadding(0, dp(48), 0, 0);
            mMobileRoot.setBackgroundColor(0x99000000);
            mMobileBack.setImageResource(R.drawable.deo_mobile_dialog_close);
            mMobileBack.setContentDescription(getString(R.string.deo_mobile_dialog_close));
            panel.setAlpha(0.80f);
            panel.animate().alpha(1f).setDuration(150).start();
        }
        // The original top margin reserved space for the old Back button. Center
        // within the entire available content area instead.
        RelativeLayout.LayoutParams content = (RelativeLayout.LayoutParams) mMobileContent.getLayoutParams();
        if (content.topMargin != mMobileOriginalTopMargin) {
            content.topMargin = mMobileOriginalTopMargin;
            mMobileContent.setLayoutParams(content);
        }
        int availableWidth = mMobileContent.getWidth();
        int availableHeight = mMobileContent.getHeight();
        if (availableWidth <= dp(96) || availableHeight <= dp(120)) return;
        int w = Math.min(dp(480), Math.round(availableWidth * .90f));
        int h = Math.round(availableHeight * (availableWidth > availableHeight ? .85f : .72f));
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) panel.getLayoutParams();
        if (lp.width != w || lp.height != h || lp.gravity != Gravity.CENTER
                || lp.leftMargin != 0 || lp.rightMargin != 0 || lp.topMargin != 0 || lp.bottomMargin != 0) {
            FrameLayout.LayoutParams centered = new FrameLayout.LayoutParams(w, h, Gravity.CENTER);
            panel.setLayoutParams(centered);
            return; // Wait for the panel's actual position before placing X.
        }
        int[] origin = new int[2], bounds = new int[2];
        mMobileRoot.getLocationOnScreen(origin);
        panel.getLocationOnScreen(bounds);
        int x = bounds[0] - origin[0] + panel.getWidth() - dp(48);
        int y = bounds[1] - origin[1];
        RelativeLayout.LayoutParams close = (RelativeLayout.LayoutParams) mMobileBack.getLayoutParams();
        if (close.leftMargin != x || close.topMargin != y || close.getRule(RelativeLayout.ALIGN_PARENT_START) != 0) {
            close = new RelativeLayout.LayoutParams(dp(48), dp(48));
            close.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
            close.addRule(RelativeLayout.ALIGN_PARENT_TOP);
            close.leftMargin = x;
            close.topMargin = y;
            mMobileBack.setLayoutParams(close);
        }
    }

    private void restoreCenteredDialog() {
        if (!mCentered) return;
        mCentered = false;
        if (mCenteredPanel != null) {
            mCenteredPanel.animate().cancel();
            mCenteredPanel.setAlpha(1f);
            mCenteredPanel.setLayoutParams(mOriginalPanelParams);
            mCenteredPanel.setBackground(mOriginalPanelBackground);
            mCenteredPanel.setPadding(mPanelLeft, mPanelTop, mPanelRight, mPanelBottom);
            mCenteredPanel.setClipToOutline(mOriginalClip);
        }
        mCenteredPanel = null;
        mMobileRoot.setBackground(mOriginalRootBackground);
        mMobileBack.setImageResource(R.drawable.deo_mobile_back);
        mMobileBack.setContentDescription(getString(R.string.deo_mobile_player_back));
        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(dp(48), dp(48));
        lp.addRule(RelativeLayout.ALIGN_PARENT_START);
        lp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        mMobileBack.setLayoutParams(lp);
        updateMobileNavigation(mFragment != null && mFragment.isOverlay());
    }

    @Override
    protected void onDestroy() {
        if (mMobileRoot != null && mMobileRoot.getViewTreeObserver().isAlive()) {
            mMobileRoot.getViewTreeObserver().removeOnGlobalLayoutListener(mDialogLayout);
        }
        super.onDestroy();
    }


    private boolean containsScreenPoint(View view, float x, float y) {
        if (view == null || !view.isShown() || view.getWidth() <= 0 || view.getHeight() <= 0) return false;
        int[] xy = new int[2];
        view.getLocationOnScreen(xy);
        return x >= xy[0] && x < xy[0] + view.getWidth()
                && y >= xy[1] && y < xy[1] + view.getHeight();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            mOutsideTouch = false;
            mOutsideTap = false;
            mOutsidePanel = null;
            if (mMobileBack != null && mFragment != null && mFragment.allowsOutsideDismiss()) {
                View panel = findViewById(R.id.settings_preference_fragment_container);
                float x = event.getRawX(), y = event.getRawY();
                if (panel != null && panel.isShown() && panel.getWidth() > 0 && panel.getHeight() > 0
                        && !containsScreenPoint(panel, x, y) && !containsScreenPoint(mMobileBack, x, y)) {
                    mOutsideTouch = mOutsideTap = true;
                    mOutsideX = x;
                    mOutsideY = y;
                    mOutsidePanel = panel;
                    return true;
                }
            }
        }
        if (!mOutsideTouch) return super.dispatchTouchEvent(event);
        float dx = event.getRawX() - mOutsideX, dy = event.getRawY() - mOutsideY;
        int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        if (event.getPointerCount() != 1 || dx * dx + dy * dy > (float) slop * slop) mOutsideTap = false;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            boolean dismiss = action == MotionEvent.ACTION_UP && mOutsideTap
                    && mFragment != null && mFragment.allowsOutsideDismiss()
                    && mOutsidePanel == findViewById(R.id.settings_preference_fragment_container)
                    && !containsScreenPoint(mOutsidePanel, event.getRawX(), event.getRawY());
            mOutsideTouch = mOutsideTap = false;
            mOutsidePanel = null;
            if (dismiss) {
                if (mFragment.canGoBack()) mFragment.goBack();
                else finish();
            }
        }
        // Consume the complete outside gesture; never activate the underlying page.
        return true;
    }

    /** Keep transient playback notifications untouched. */
    void updateMobileNavigation(boolean overlay) {
        if (mMobileBack == null || mMobileContent == null) return;
        mMobileBack.setVisibility(overlay ? View.GONE : View.VISIBLE);
        RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) mMobileContent.getLayoutParams();
        int top = mMobileOriginalTopMargin + (overlay || mCentered ? 0 : dp(48));
        if (lp.topMargin != top) {
            lp.topMargin = top;
            mMobileContent.setLayoutParams(lp);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void installMobileNavigation() {
        if (AdaptiveDeviceDetector.detect(this) == AdaptiveDevicePolicy.Mode.TV) return;
        View content = findViewById(R.id.app_settings_fragment);
        if (content == null || !(content.getParent() instanceof RelativeLayout)
                || !(content.getLayoutParams() instanceof RelativeLayout.LayoutParams)) return;
        mMobileContent = content;
        mMobileOriginalTopMargin = ((RelativeLayout.LayoutParams) content.getLayoutParams()).topMargin;
        RelativeLayout parent = (RelativeLayout) content.getParent();
        mMobileRoot = parent;
        mMobileBack = new ImageButton(this);
        mMobileBack.setImageResource(R.drawable.deo_mobile_back);
        mMobileBack.setContentDescription(getString(R.string.deo_mobile_player_back));
        TypedValue ripple = new TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
            mMobileBack.setBackgroundResource(ripple.resourceId);
        }
        mMobileBack.setPadding(dp(12), dp(12), dp(12), dp(12));
        mMobileBack.setOnClickListener(v -> {
            if (mCentered && (mFragment == null || !mFragment.allowsOutsideDismiss())) return;
            if (mFragment != null && mFragment.canGoBack()) mFragment.goBack();
            else finish();
        });
        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(dp(48), dp(48));
        lp.addRule(RelativeLayout.ALIGN_PARENT_START);
        lp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        parent.addView(mMobileBack, lp);
        if (VERSION.SDK_INT >= 21) parent.getViewTreeObserver().addOnGlobalLayoutListener(mDialogLayout);
        updateMobileNavigation(mFragment != null && mFragment.isOverlay());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_app_settings);
        // Can't use getSupportFragmentManager because AppDialogFragment isn't subclass of androidx fragment
        mFragment = (AppDialogFragment) getFragmentManager().findFragmentById(R.id.app_settings_fragment);

        installMobileNavigation();
        mGlobalKeyTranslator = new PlayerKeyTranslator(this);
        mGlobalKeyTranslator.apply();
    }

    @Override
    protected void initTheme() {
        int settingsThemeResId = MainUIData.instance(this).getColorScheme().settingsThemeResId;
        if (settingsThemeResId > 0) {
            setTheme(settingsThemeResId);
        }
    }

    private void setupActivity() {
        // Fix crash in AppSettingsActivity: "Only fullscreen opaque activities can request orientation"
        // Error happen only on Android O (api 26) when you set "portrait" orientation in manifest
        // So, to fix the problem, set orientation here instead of manifest
        // More info: https://stackoverflow.com/questions/48072438/java-lang-illegalstateexception-only-fullscreen-opaque-activities-can-request-o
        if (VERSION.SDK_INT != 26) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        //if (KeyHelpers.isConfirmKey(event.getKeyCode()) && !event.isLongPress()) {
        //    return true;
        //}

        //return mGlobalKeyTranslator.translate(event) || super.dispatchKeyEvent(event);
        KeyEvent newEvent = mGlobalKeyTranslator.translate(event);
        return handleNavigation(newEvent) || super.dispatchKeyEvent(newEvent);
    }
    
    private boolean handleNavigation(KeyEvent event) {
        if (event == null) {
            return false;
        }

        // Toggle dialog
        if (!mFragment.isOverlay() && (KeyHelpers.isLeftRightKey(event.getKeyCode()) || KeyHelpers.isMenuKey(event.getKeyCode()))) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                finish();
            }
            return true;
        }

        // Notification dialog type. Imitate notification behavior.
        if (mFragment.isOverlay() && (KeyHelpers.isNavigationKey(event.getKeyCode()) || KeyHelpers.isMenuKey(event.getKeyCode()))) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                finish();
            }
            PlaybackView view = PlaybackPresenter.instance(this).getView();
            if (view instanceof Fragment) {
                Activity activity = ((Fragment) view).getActivity();
                if (activity != null) {
                    activity.dispatchKeyEvent(event);
                }
            }
            return true;
        }

        return false;
    }

    @Override
    public void finish() {
        // NOTE: Fragment's onDestroy/onDestroyView are not reliable way to catch dialog finish
        Log.d(TAG, "Dialog finish");
        if (mFragment != null) { // fragment isn't created yet (expandable = true)
            // Fix touchscreen/mouse DPAD emulation on API 28+
            // The bug on API 28+ when using touchscreen/mouse to traverse nested dialog categories.
            // In this case the back gesture closes dialog instead of return to the previous category.
            // Cause: touchscreen/mouse input flips the view hierarchy into touch mode, which back-handling
            // treats differently than real D-pad input.
            if (isBackPressed() && mFragment.canGoBack()) {
                mFragment.goBack();
                // No additional event like onResume is fired, so we should reset the state explicitly
                resetBackState();
                return;
            }

            mFragment.onFinish();
        }

        // Destroy dialog when BACK is pressed. NoHistory isn't reliable if combined with singleInstance
        finishReally();
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();

        // Respect PIP mode
        if (ViewManager.instance(this).getTopView() == PlaybackView.class && PlaybackPresenter.instance(this).getContext() instanceof PlaybackActivity) {
            ((PlaybackActivity) PlaybackPresenter.instance(this).getContext()).onUserLeaveHint();
        }

        finish();
    }
}
