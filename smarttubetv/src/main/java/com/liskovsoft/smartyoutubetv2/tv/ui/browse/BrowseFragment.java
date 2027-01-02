package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.TextView;
import android.text.TextUtils;
import com.bumptech.glide.Glide;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;
import androidx.leanback.widget.TitleHelper;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SplashPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.MainApplication;
import com.liskovsoft.smartyoutubetv2.tv.presenter.IconHeaderItemPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.dialog.ErrorDialogFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultipleRowsFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.headers.ExtendedHeadersSupportFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/*
 * Main class to show BrowseFragment with header and rows of videos
 */
public class BrowseFragment extends BrowseSupportFragment implements BrowseView {
    private static final String TAG = BrowseFragment.class.getSimpleName();
    private ArrayObjectAdapter mSectionRowAdapter;
    private BrowsePresenter mBrowsePresenter;
    private Map<Integer, BrowseSection> mSections;
    private BrowseSectionFragmentFactory mSectionFragmentFactory;
    private Handler mHandler;
    private ProgressBarManager mProgressBarManager;
    private boolean mIsFragmentCreated;
    private boolean mFocusOnContent;
    private CrashRestorer mCrashRestorer;
    private LinearLayout mBuntalTabs;
    private FrameLayout mDeoNavSlot;
    private LinearLayout mBuntalSettings;
    private FrameLayout mBuntalHero;
    private LinearLayout mHeroDots;
    private final List<Video> mFeaturedItems = new ArrayList<>();
    private int mFeaturedIndex;
    private ImageView mHeroImage;
    private TextView mHeroTitle, mHeroAuthor, mHeroWatch, mHeroOptions;
    private Video mFeaturedVideo;
    private final Map<Integer, TextView> mTabViews = new HashMap<>();
    private final Runnable mRebuildTabsTask = this::rebuildBuntalTabs;
    private boolean mReportedHomeContent;

    @Override
    protected boolean usesExternalPageNavigation() {
        return true;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        setHeadersState(HEADERS_DISABLED);
        setHeadersTransitionOnBackEnabled(false);
        super.onCreate(null);

        if (getContext() == null) {
            return;
        }
        
        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;

        mSections = new HashMap<>();
        mHandler = new Handler(android.os.Looper.getMainLooper());
        mBrowsePresenter = BrowsePresenter.instance(getContext());
        mBrowsePresenter.setView(this);
        mProgressBarManager = new ProgressBarManager();

        setupAdapter();
        setupFragmentFactory();
        setupUi();

        enableMainFragmentScaling(false);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistHeaderIndex(outState, getSelectedPosition());
        mCrashRestorer.persistVideo(outState, mBrowsePresenter.getCurrentVideo());
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = super.onCreateView(inflater, container, savedInstanceState);

        mProgressBarManager.setRootView((ViewGroup) root);
        View oldDock = root.findViewById(R.id.browse_headers_dock);
        if (oldDock != null) { oldDock.setOnClickListener(null); oldDock.setClickable(false); oldDock.setFocusable(false); }

        LinearLayout screen = new LinearLayout(requireContext());
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff102337, 0xff0b0e19, 0xff171327}));
        screen.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        screen.addView(createBuntalHeader(), new LinearLayout.LayoutParams(-1, dp(72)));
        // Build Featured only when an eligible video arrives, not during first layout.
        mReportedHomeContent = false;
        scheduleBuntalTabs();
        screen.addView(root, new LinearLayout.LayoutParams(-1, 0, 1f));
        return screen;
    }

    @Override
    public View onInflateTitleView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        return null; // The new header contains search and account actions.
    }

    private int dp(float value) {
        return Math.round(value * requireContext().getResources().getDisplayMetrics().density);
    }

    private GradientDrawable pill(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(2), stroke);
        return d;
    }

    private GradientDrawable deoGradient(int radius, boolean focused) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff328dec, 0xff7553ed});
        d.setCornerRadius(dp(radius));
        if (focused) d.setStroke(dp(2), 0xffb5caff);
        return d;
    }

    private TextView remoteButton(String text) {
        TextView v = new TextView(requireContext());
        v.setText(text);
        v.setTextColor(Color.WHITE);
        v.setTextSize(16);
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setFocusable(true);
        v.setClickable(true);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(android.widget.Button.class.getName());
            }
        });
        v.setPadding(dp(8), 0, dp(8), 0);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_focused}, pill(0xff374b79, Color.WHITE, 20));
        bg.addState(new int[]{android.R.attr.state_selected}, deoGradient(20, false));
        bg.addState(new int[]{}, pill(Color.TRANSPARENT, 0, 20));
        v.setBackground(bg);
        return v;
    }

    private TextView iconButton(int iconRes, String description) {
        TextView button = remoteButton("");
        Drawable icon = ContextCompat.getDrawable(requireContext(), iconRes);
        if (icon != null) {
            icon = icon.mutate(); icon.setTint(Color.WHITE);
            icon.setBounds(0, 0, dp(25), dp(25));
            button.setCompoundDrawables(null, icon, null, null);
            button.setPadding(0, dp(9), 0, 0);
        }
        button.setContentDescription(description);
        return button;
    }

    private View createBuntalHeader() {
        LinearLayout header = new LinearLayout(requireContext());
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(28), dp(7), dp(28), dp(7));
        header.setBackgroundColor(Color.TRANSPARENT);
        boolean compact = getResources().getConfiguration().screenWidthDp < 850;
        ImageView logo = new ImageView(requireContext());
        logo.setImageResource(R.drawable.deo_header_logo);
        logo.setContentDescription(getString(R.string.app_name));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(logo, new LinearLayout.LayoutParams(dp(compact ? 92 : 130), dp(46)));
        
        mBuntalTabs = new LinearLayout(requireContext());
        mBuntalTabs.setGravity(Gravity.CENTER_VERTICAL | Gravity.CENTER_HORIZONTAL);
        mBuntalTabs.setPadding(dp(4), dp(4), dp(4), dp(4));
        mBuntalTabs.setBackground(pill(0xff1b2230, 0xff343c51, 28));
        HorizontalScrollView scroll = new HorizontalScrollView(requireContext());
        scroll.setHorizontalScrollBarEnabled(false);
        // Keep the navigation group centered inside its scroll area.
        scroll.setFocusable(false);
        scroll.setClipToPadding(true);
        scroll.setClipChildren(true);
        scroll.setFillViewport(false);
        scroll.addView(mBuntalTabs, new FrameLayout.LayoutParams(-2, -1));
        // Give the navigation an isolated, bounded slot. The pill wraps its tabs,
        // not the whole slot. Overflow stays inside the scroll view.
        mDeoNavSlot = new FrameLayout(requireContext());
        mDeoNavSlot.setClipChildren(true);
        mDeoNavSlot.addView(scroll, new FrameLayout.LayoutParams(-2, -1, Gravity.CENTER));
        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(0, -1, 1f);
        navParams.setMargins(dp(12), 0, dp(12), 0);
        header.addView(mDeoNavSlot, navParams);
        mDeoNavSlot.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (v == mDeoNavSlot && r - l != oldR - oldL) fitDeoNavTabs();
        });
        
        mBuntalSettings = new LinearLayout(requireContext());
        mBuntalSettings.setGravity(Gravity.CENTER_VERTICAL);
        
        TextView search = iconButton(android.R.drawable.ic_menu_search, getString(R.string.deo_a11y_search));
        search.setOnClickListener(v -> SearchPresenter.instance(requireContext()).startSearch(null));
        search.setOnLongClickListener(v -> { SearchPresenter.instance(requireContext()).startVoice(); return true; });
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(dp(compact ? 40 : 48), dp(44));
        searchParams.leftMargin = dp(compact ? 6 : 12);
        header.addView(search, searchParams);
        TextView voice = iconButton(android.R.drawable.ic_btn_speak_now, getString(R.string.deo_a11y_voice));
        voice.setOnClickListener(v -> SearchPresenter.instance(requireContext()).startVoice());
        LinearLayout.LayoutParams voiceParams = new LinearLayout.LayoutParams(dp(compact ? 40 : 48), dp(44));
        voiceParams.leftMargin = dp(compact ? 5 : 10);
        header.addView(voice, voiceParams);
        header.addView(mBuntalSettings, new LinearLayout.LayoutParams(-2, -1));
        TextView profile = iconButton(R.drawable.browse_title_account, getString(R.string.deo_a11y_account));
        profile.setOnClickListener(v -> AccountSelectionPresenter.instance(requireContext()).nextAccountOrDialog());
        LinearLayout.LayoutParams profileParams = new LinearLayout.LayoutParams(dp(compact ? 40 : 48), dp(44));
        profileParams.leftMargin = dp(compact ? 5 : 10);
        header.addView(profile, profileParams);
        return header;
    }

    private void addHeaderDivider(LinearLayout header, int margin) {
        View divider = new View(requireContext());
        divider.setBackgroundColor(0xff343C51);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(1), dp(32));
        params.setMargins(dp(margin), 0, dp(margin), 0);
        header.addView(divider, params);
    }

    private View createFeaturedPanel() {
        mBuntalHero = new FrameLayout(requireContext());
        mBuntalHero.setBackground(pill(0xff111827, 0, 18));
        mBuntalHero.setClipToOutline(true);
        mHeroImage = new ImageView(requireContext());
        mHeroImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        // Keep the left side readable while using the actual featured thumbnail on the right.
        LinearLayout backdrop = new LinearLayout(requireContext());
        backdrop.addView(new View(requireContext()), new LinearLayout.LayoutParams(0, -1, .32f));
        backdrop.addView(mHeroImage, new LinearLayout.LayoutParams(0, -1, .68f));
        mBuntalHero.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));
        View scrim = new View(requireContext());
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xff101522, 0xe6101522, 0x33101522, 0x00101522}));
        mBuntalHero.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout overlay = new LinearLayout(requireContext());
        overlay.setPadding(dp(24), dp(8), dp(24), dp(8));
        overlay.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout copy = new LinearLayout(requireContext());
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        overlay.addView(copy, new LinearLayout.LayoutParams(0, -1, .57f));
        overlay.addView(new View(requireContext()), new LinearLayout.LayoutParams(0, 1, .43f));
        TextView label = new TextView(requireContext());
        label.setText(R.string.deo_home_featured); label.setTextColor(Color.WHITE); label.setTextSize(12);
        label.setTypeface(null, android.graphics.Typeface.BOLD);
        label.setBackground(pill(0xff253553, 0, 12));
        label.setPadding(dp(10), dp(3), dp(10), dp(3));
        copy.addView(label, new LinearLayout.LayoutParams(-2, -2));
        mHeroTitle = new TextView(requireContext());
        mHeroTitle.setTextColor(Color.WHITE); mHeroTitle.setTextSize(getResources().getConfiguration().screenHeightDp < 500 ? 22 : 26);
        mHeroTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        mHeroTitle.setMaxLines(2); mHeroTitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(5);
        copy.addView(mHeroTitle, titleParams);
        mHeroAuthor = new TextView(requireContext());
        mHeroAuthor.setTextColor(0xffdddddd); mHeroAuthor.setSingleLine(true); mHeroAuthor.setTextSize(14);
        copy.addView(mHeroAuthor);
        LinearLayout actions = new LinearLayout(requireContext());
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-2, -2);
        actionsParams.topMargin = dp(8);
        mHeroWatch = remoteButton(getString(R.string.deo_home_watch));
        mHeroWatch.setPadding(dp(16), 0, dp(16), 0);
        StateListDrawable watchBg = new StateListDrawable();
        watchBg.addState(new int[]{android.R.attr.state_focused}, pill(0xff374b79, Color.WHITE, 20));
        watchBg.addState(new int[]{}, deoGradient(20, false));
        mHeroWatch.setBackground(watchBg);
        mHeroWatch.setOnClickListener(v -> { if (mFeaturedVideo != null && !mFeaturedVideo.isContentBlocked()) mBrowsePresenter.onVideoItemClicked(mFeaturedVideo); });
        actions.addView(mHeroWatch, new LinearLayout.LayoutParams(-2, dp(40)));
        mHeroOptions = remoteButton(getString(R.string.deo_home_details));
        mHeroOptions.setPadding(dp(14), 0, dp(14), 0);
        StateListDrawable detailsBg = new StateListDrawable();
        detailsBg.addState(new int[]{android.R.attr.state_focused}, pill(0xff374b79, Color.WHITE, 20));
        detailsBg.addState(new int[]{}, pill(0xff293142, 0xff41495b, 20));
        mHeroOptions.setBackground(detailsBg);
        mHeroOptions.setOnClickListener(v -> { if (mFeaturedVideo != null && !mFeaturedVideo.isContentBlocked()) mBrowsePresenter.onVideoItemLongClicked(mFeaturedVideo); });
        LinearLayout.LayoutParams opt = new LinearLayout.LayoutParams(-2, dp(40)); opt.leftMargin=dp(8);
        actions.addView(mHeroOptions, opt); copy.addView(actions, actionsParams);
        mBuntalHero.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        mHeroDots = new LinearLayout(requireContext());
        mHeroDots.setGravity(Gravity.CENTER);
        mHeroDots.setBackground(pill(0xdd101b2b, 0, 16));
        FrameLayout.LayoutParams dots = new FrameLayout.LayoutParams(-2, dp(32), Gravity.BOTTOM | Gravity.RIGHT);
        dots.rightMargin = dp(16); dots.bottomMargin = dp(6);
        mBuntalHero.addView(mHeroDots, dots);
        // A static border is cheap to render; actual remote focus is marked on the controls.
        mBuntalHero.setForeground(new com.liskovsoft.smartyoutubetv2.tv.ui.widgets.DeoGradientOutline(dp(18), dp(2)));
        mBuntalHero.setVisibility(View.GONE);
        return mBuntalHero;
    }

    private void scheduleBuntalTabs() {
        if (mHandler == null || mBuntalTabs == null) return;
        // Section refresh performs multiple add/remove calls in the same main-thread turn.
        mHandler.removeCallbacks(mRebuildTabsTask);
        mHandler.post(mRebuildTabsTask);
    }

    private void rebuildBuntalTabs() {
        if (mBuntalTabs == null || mBuntalSettings == null) return;
        // Restore only an existing header focus; never steal focus from content or dialogs.
        Integer focusedSection = null;
        for (Map.Entry<Integer, TextView> entry : mTabViews.entrySet()) {
            if (entry.getValue().hasFocus()) { focusedSection = entry.getKey(); break; }
        }
        mBuntalTabs.removeAllViews(); mBuntalSettings.removeAllViews(); mTabViews.clear();
        int[] ids = {MediaGroup.TYPE_HOME, MediaGroup.TYPE_SHORTS, MediaGroup.TYPE_KIDS_HOME,
                MediaGroup.TYPE_HISTORY, MediaGroup.TYPE_SETTINGS};
        for (int id : ids) {
            BrowseSection section = mSections.get(id);
            if (section == null) continue;
            boolean compact = getResources().getConfiguration().screenWidthDp < 850;
            boolean settings = id == MediaGroup.TYPE_SETTINGS;
            int res = id == MediaGroup.TYPE_HOME ? R.drawable.icon_home :
                    id == MediaGroup.TYPE_SHORTS ? R.drawable.icon_shorts :
                    id == MediaGroup.TYPE_KIDS_HOME ? R.drawable.icon_kids_home :
                    id == MediaGroup.TYPE_HISTORY ? R.drawable.icon_history : R.drawable.icon_settings;
            String label = section.getTitle();
            // Keep the full localized title for accessibility; shorten only the Malay Home label.
            if (id == MediaGroup.TYPE_HOME && "Laman Utama".equalsIgnoreCase(label)) label = "Utama";
            TextView tab = settings ? iconButton(res, section.getTitle()) : remoteButton(label);
            tab.setContentDescription(section.getTitle());
            if (!settings) {
                tab.setTextSize(15);
                tab.setPadding(dp(8), 0, dp(8), 0);
                tab.setMinWidth(dp(64));
                Drawable icon = ContextCompat.getDrawable(requireContext(), res);
                if (icon != null) {
                    icon = icon.mutate();
                    icon.setTint(Color.WHITE);
                    icon.setBounds(0, 0, dp(18), dp(18));
                    tab.setCompoundDrawablesRelative(icon, null, null, null);
                    tab.setCompoundDrawablePadding(dp(4));
                }
                tab.setEllipsize(null);
                StateListDrawable navBg = new StateListDrawable();
                navBg.addState(new int[]{android.R.attr.state_focused}, pill(0xff374b79, Color.WHITE, 20));
                navBg.addState(new int[]{android.R.attr.state_selected}, deoGradient(20, false));
                navBg.addState(new int[]{}, pill(Color.TRANSPARENT, 0, 20));
                tab.setBackground(navBg);
            }
            tab.setTypeface(null, android.graphics.Typeface.BOLD);
            tab.setId(View.generateViewId());
            tab.setOnClickListener(v -> {
                mBrowsePresenter.requestBuntalShortsAutoplay(id == MediaGroup.TYPE_SHORTS);
                selectSection(indexOf(id), false);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(settings ? dp(compact ? 40 : 48) : -2, dp(48));
            lp.setMargins(dp(2), 0, dp(2), 0);
            (settings ? mBuntalSettings : mBuntalTabs).addView(tab, lp);
            mTabViews.put(id, tab);
        }
        fitDeoNavTabs();
        updateBuntalSelection(getSelectedHeaderId());
        if (focusedSection != null) {
            TextView target = mTabViews.get(focusedSection);
            if (target == null) target = mTabViews.get(getSelectedHeaderId());
            if (target != null && target.isShown() && target.isFocusable()) target.requestFocus();
        }
    }

    private void fitDeoNavTabs() {
        if (mDeoNavSlot == null || mBuntalTabs == null || mDeoNavSlot.getWidth() <= 0) return;
        int available = mDeoNavSlot.getWidth();
        // Measure actual localized labels, including font scaling, rather than
        // assuming English widths or using the physical display resolution.
        for (int tier = 0; tier < 2; tier++) {
            int needed = mBuntalTabs.getPaddingLeft() + mBuntalTabs.getPaddingRight();
            for (int i = 0; i < mBuntalTabs.getChildCount(); i++) {
                TextView tab = (TextView) mBuntalTabs.getChildAt(i);
                tab.setTextSize(tier == 0 ? 15 : 14);
                int pad = dp(tier == 0 ? 8 : 4);
                tab.setPadding(pad, 0, pad, 0);
                Drawable icon = tab.getCompoundDrawablesRelative()[0];
                if (icon != null) {
                    int size = dp(tier == 0 ? 18 : 16);
                    icon.setBounds(0, 0, size, size);
                    // Reapply bounds before measuring so TextView updates drawable width.
                    tab.setCompoundDrawablesRelative(icon, null, null, null);
                }
                tab.setCompoundDrawablePadding(dp(tier == 0 ? 4 : 3));
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) tab.getLayoutParams();
                tab.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                        View.MeasureSpec.makeMeasureSpec(dp(48), View.MeasureSpec.EXACTLY));
                needed += tab.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
            }
            if (needed <= available) break;
        }
        // If even the compact tier cannot fit, keep full labels and let
        // HorizontalScrollView follow D-pad focus within the reserved slot.
        mBuntalTabs.requestLayout();
    }

    private void updateBuntalSelection(int id) {
        for (Map.Entry<Integer, TextView> tab : mTabViews.entrySet()) tab.getValue().setSelected(tab.getKey() == id);
        if (id != MediaGroup.TYPE_HOME) clearFeatured();
    }

    private void clearFeatured() {
        boolean hadImage = mFeaturedVideo != null;
        mFeaturedVideo = null;
        mFeaturedItems.clear(); mFeaturedIndex = 0;
        if (mHeroDots != null) mHeroDots.removeAllViews();
        if (mBuntalHero != null) mBuntalHero.setVisibility(View.GONE);
        if (mSectionFragmentFactory != null && mSectionFragmentFactory.getCurrentFragment() instanceof MultipleRowsFragment) {
            ((MultipleRowsFragment) mSectionFragmentFactory.getCurrentFragment()).clearFeaturedPanel();
        }
        if (hadImage && mHeroImage != null) Glide.with(mHeroImage.getContext().getApplicationContext()).clear(mHeroImage);
    }

    private void showFeatured(int index) {
        if (index < 0 || index >= mFeaturedItems.size() || mHeroImage == null) return;
        Video video = mFeaturedItems.get(index);
        if (video.isContentBlocked()) return;
        mFeaturedIndex = index;
        mFeaturedVideo = video;
        mHeroTitle.setText(video.getTitle());
        long seconds = video.getDurationMs() / 1000;
        String duration = seconds > 0 ? String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60) : "";
        String author = video.getAuthor();
        mHeroAuthor.setText((author != null ? author : "") + (duration.isEmpty() ? "" : "  •  " + duration));
        Glide.with(mHeroImage.getContext().getApplicationContext()).asBitmap().load(video.getCardImageUrl())
                .placeholder(R.drawable.card_placeholder).error(R.drawable.card_placeholder)
                .override(dp(640), dp(260)).into(mHeroImage);
        for (int i = 0; i < mHeroDots.getChildCount(); i++) mHeroDots.getChildAt(i).setSelected(i == index);
        mBuntalHero.setVisibility(View.VISIBLE);
    }

    private void updateFeatured(VideoGroup group) {
        if (mBuntalTabs == null || group == null || getSelectedHeaderId() != MediaGroup.TYPE_HOME ||
                group.getSection() == null || group.getSection().getId() != MediaGroup.TYPE_HOME) return;
        if (group.getId() == VideoGroup.BUNTAL_CONTINUE_WATCHING_ID) return;
        if (group.getAction() == VideoGroup.ACTION_REPLACE) clearFeatured();
        if (group.isEmpty() || group.getAction() == VideoGroup.ACTION_REMOVE ||
                group.getAction() == VideoGroup.ACTION_REMOVE_AUTHOR || group.getAction() == VideoGroup.ACTION_SYNC) return;
        for (Video video : group.getVideos()) {
            if (mFeaturedItems.size() >= 4) break;
            if (video == null || !video.hasVideo() || video.isContentBlocked() || TextUtils.isEmpty(video.getTitle())) continue;
            boolean exists = false;
            for (Video item : mFeaturedItems) if (TextUtils.equals(item.videoId, video.videoId)) { exists = true; break; }
            if (exists) continue;
            if (mBuntalHero == null) createFeaturedPanel();
            final int index = mFeaturedItems.size();
            mFeaturedItems.add(video);
            TextView dot = remoteButton("●");
            dot.setTextSize(11);
            dot.setTextColor(new android.content.res.ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_focused}, new int[]{android.R.attr.state_selected}, new int[]{}},
                    new int[]{Color.WHITE, 0xff8BA9FF, 0xffAAB4C7}));
            dot.setContentDescription(getString(R.string.deo_home_featured_item, index + 1));
            dot.setOnClickListener(v -> showFeatured(index));
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(24), dp(28));
            dotParams.leftMargin = dp(3);
            mHeroDots.addView(dot, dotParams);
            dot.setSelected(index == mFeaturedIndex);
        }
        if (mFeaturedVideo == null && !mFeaturedItems.isEmpty()) showFeatured(0);
        if (mFeaturedVideo != null && mSectionFragmentFactory.getCurrentFragment() instanceof MultipleRowsFragment) {
            int height = Math.max(190, Math.min(280, (int)(getResources().getConfiguration().screenHeightDp * .39f)));
            ((MultipleRowsFragment) mSectionFragmentFactory.getCurrentFragment()).setFeaturedPanel(mBuntalHero, dp(height), dp(28), dp(10));
        }
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        setupEventListeners();

        prepareEntranceTransition();

        mBrowsePresenter.onViewInitialized();

        // Restore state after crash
        mCrashRestorer.restoreHeader((idx, video) -> {
            selectSection(idx, true);
            selectSectionItem(video);
        });
        mCrashRestorer.restorePlayback();
    }

    @Override
    public HeadersSupportFragment onCreateHeadersSupportFragment() {
        return new ExtendedHeadersSupportFragment();
    }

    private void setupEventListeners() {
        getHeadersSupportFragment().setOnHeaderClickedListener(
                (viewHolder, row) -> {
                    long headerId = row.getHeaderItem().getId();
                    int newPosition = indexOf(headerId);

                    if (getHeadersSupportFragment().getSelectedPosition() != newPosition) {
                        // touch screen support
                        getHeadersSupportFragment().setSelectedPosition(newPosition);
                    } else {
                        // update section when clicked or pressed
                        mBrowsePresenter.onSectionFocused((int) headerId);
                        startHeadersTransitionSafe(false);
                    }
                }
        );

        ((ExtendedHeadersSupportFragment) getHeadersSupportFragment()).setOnHeaderLongPressedListener(
                (viewHolder, row) -> {
                    long headerId = row.getHeaderItem().getId();

                    mBrowsePresenter.onSectionLongPressed((int) headerId);
                }
        );

        setOnSearchClickedListener(view -> SearchPresenter.instance(getContext()).startSearch(null));
    }

    private void setupFragmentFactory() {
        mSectionFragmentFactory = new BrowseSectionFragmentFactory(
                (row) -> {
                    if (!isCurrentPageRow(row) || row.getHeaderItem() == null) return;
                    int sectionId = (int) row.getHeaderItem().getId();
                    if (sectionId != getSelectedHeaderId()) return;
                    focusOnContentIfNeeded();
                    updateBuntalSelection(sectionId);
                    mBrowsePresenter.onSectionFocused(sectionId);
                }
        );

        getMainFragmentRegistry().registerFragment(PageRow.class, mSectionFragmentFactory);
    }

    private int indexOf(long headerId) {
        for (int i = 0; i < mSectionRowAdapter.size(); i++) {
            PageRow row = (PageRow) mSectionRowAdapter.get(i);
            HeaderItem header = row.getHeaderItem();
            if (header.getId() == headerId) {
                return i;
            }
        }

        return 0;
    }

    private void setupAdapter() {
        // Map category results from the database to ListRow objects.
        // This Adapter is used to render the MainFragment sidebar labels.
        mSectionRowAdapter = new ArrayObjectAdapter(new ListRowPresenter());
        setAdapter(mSectionRowAdapter);
    }

    private void setupUi() {
        if (getContext() == null) {
            return;
        }

        setHeadersState(HEADERS_DISABLED);
        setHeadersTransitionOnBackEnabled(false);

        int brandColorRes = Helpers.getThemeAttr(getContext(), R.attr.brandColor);
        int brandAccentColorRes = Helpers.getThemeAttr(getContext(), R.attr.brandAccentColor);

        updateBadge();

        // This title replaces badge in case one is null
        //setTitle(getString(R.string.browse_title));

        // Set fastLane (or headers) background color
        setBrandColor(ContextCompat.getColor(getContext(), brandColorRes));

        // Set search icon color.
        setSearchAffordanceColor(ContextCompat.getColor(getContext(), brandAccentColorRes));

        setHeaderPresenterSelector(new PresenterSelector() {
            private final Map<Integer, Presenter> mPresenterMap = new HashMap<>();

            @Override
            public Presenter getPresenter(Object o) {
                Presenter presenter = mPresenterMap.get(o.hashCode());

                if (presenter == null) {
                    presenter = new IconHeaderItemPresenter(getHeaderResId(o), getIconUrl(o));
                    mPresenterMap.put(o.hashCode(), presenter);
                }

                return presenter;
            }

            private int getHeaderResId(Object o) {
                if (o instanceof PageRow) {
                    return ((SectionHeaderItem) ((PageRow) o).getHeaderItem()).getResId();
                }

                return -1;
            }

            private String getIconUrl(Object o) {
                if (o instanceof PageRow) {
                    return ((SectionHeaderItem) ((PageRow) o).getHeaderItem()).getIconUrl();
                }

                return null;
            }
        });
    }

    private int getSelectedHeaderId() {
        if (mSectionRowAdapter == null || getSelectedPosition() < 0 || getSelectedPosition() >= mSectionRowAdapter.size()) {
            return -1;
        }

        return (int) ((PageRow) mSectionRowAdapter.get(getSelectedPosition())).getHeaderItem().getId();
    }
    
    public void updateErrorIfEmpty(ErrorFragmentData data) {
        if (mHandler == null) return;
        mHandler.postDelayed(() -> {
            if (getView() != null) showErrorIfEmpty(data);
        }, 500); // allow header update
    }

    @Override
    public void showError(ErrorFragmentData data) {
        replaceMainFragment(new ErrorDialogFragment(data));
    }

    private void showErrorIfEmpty(ErrorFragmentData data) {
        if (isEmpty()) {
            replaceMainFragment(new ErrorDialogFragment(data));
        }
    }

    private void replaceMainFragment(Fragment fragment) {
        //Object mainFragment = Helpers.getField(this,"mMainFragment");
        Fragment mainFragment = getMainFragment();

        if (mainFragment != null && fragment != null && mainFragment != fragment) {
            Helpers.setField(this, "mMainFragment", fragment);

            FragmentTransaction ft = getChildFragmentManager().beginTransaction();
            ft.replace(R.id.scale_frame, fragment);
            //mFocusOnContent = !isShowingHeaders(); // Fix focus lost when error fragment shown and sidebar is hidden
            mFocusOnContent = hasFocus(); // Maintain focus
            ft.runOnCommit(this::focusOnContentIfNeeded);
            ft.commitAllowingStateLoss(); // FIX: "Can not perform this action after onSaveInstanceState"
        }
    }

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section == null) {
            return;
        }

        if (mSections.get(section.getId()) != null && (index == -1 || indexOf(section.getId()) == index)) {
            return;
        }

        removeSection(section);

        mSections.put(section.getId(), section);
        createHeader(index, section);
        scheduleBuntalTabs();
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (section == null) {
            return;
        }

        mSections.remove(section.getId());
        removeHeader(section);
        scheduleBuntalTabs();
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        mSectionRowAdapter.clear();
        clearFeatured();
        scheduleBuntalTabs();
    }

    @Override
    public void updateSection(VideoGroup group) {
        restoreMainFragment();

        mSectionFragmentFactory.updateCurrentFragment(group);
        updateFeatured(group);
        if (!mReportedHomeContent && group != null && !group.isEmpty() &&
                group.getSection() != null && group.getSection().getId() == MediaGroup.TYPE_HOME &&
                getSelectedHeaderId() == MediaGroup.TYPE_HOME &&
                group.getAction() != VideoGroup.ACTION_REMOVE && group.getAction() != VideoGroup.ACTION_REMOVE_AUTHOR &&
                group.getAction() != VideoGroup.ACTION_SYNC) {
            mReportedHomeContent = true;
            MainApplication.logStartupStage("Home content delivered to adapter");
        }

        fixInvisibleSearchOrb();
    }

    @Override
    public void updateSection(SettingsGroup group) {
        restoreMainFragment();

        mSectionFragmentFactory.updateCurrentFragment(group);
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        if (index >= 0 && mSectionRowAdapter.size() > 0) {
            mFocusOnContent = focusOnContent; // focus after header transition

            // Fix refresh current section
            if (index < mSectionRowAdapter.size() && getSelectedPosition() == index
                    && isCurrentPageRow(mSectionRowAdapter.get(index))
                    && mSectionFragmentFactory.getCurrentFragment() != null) {
                // update section manually
                // headers transition event not fired on the same index
                focusOnContentIfNeeded();
                updateBuntalSelection(getSelectedHeaderId());
                mBrowsePresenter.onSectionFocused(getSelectedHeaderId());
            }

            // Need select again if current header is removed previously (can't check for it right now)
            // Fallback to the last section if index above size
            setSelectedPosition(index < mSectionRowAdapter.size() ? index : mSectionRowAdapter.size() - 1, false);
        }
    }

    @Override
    public void focusOnContent() {
        startHeadersTransitionSafe(false);
        if (getMainFragment() != null && getMainFragment().getView() != null) {
            getMainFragment().getView().requestFocus();
        }
    }

    /**
     * Usually called after header transition or fragment transaction
     */
    private void focusOnContentIfNeeded() {
        if (mFocusOnContent) {
            focusOnContent();
            mFocusOnContent = false;
        }
    }

    private boolean hasFocus() {
        if (getMainFragment() == null || getMainFragment().getView() == null) {
            return false;
        }

        return getMainFragment().getView().hasFocus();
    }

    @Override
    public void selectSectionItem(int index) {
        if (index >= 0) {
            mSectionFragmentFactory.setCurrentFragmentItemIndex(index);
        }
    }

    @Override
    public void selectSectionItem(Video item) {
        if (item != null) {
            mSectionFragmentFactory.selectCurrentFragmentItem(item);
        }
    }

    /**
     * Fix: IllegalStateException: "Can not perform this action after onSaveInstanceState"
     */
    private void startHeadersTransitionSafe(boolean withHeaders) {
        // Header navigation is handled by the top bar.
        if (getHeadersState() == HEADERS_DISABLED) return;
        if (!Utils.checkActivity(getActivity())) {
            return;
        }

        try {
            startHeadersTransition(withHeaders);
        } catch (IllegalStateException e) {
            // NOP
        }
    }

    /**
     * Restore after the error fragment
     */
    private void restoreMainFragment() {
        Fragment currentFragment = mSectionFragmentFactory.getCurrentFragment();

        if (currentFragment != null) {
            replaceMainFragment(currentFragment);
        }
    }

    private void createHeader(int index, BrowseSection header) {
        HeaderItem headerItem = new SectionHeaderItem(header);

        PageRow pageRow = new PageRow(headerItem);
        if (index == -1 || mSectionRowAdapter.size() < index) {
            mSectionRowAdapter.add(pageRow); // add to the end
        } else {
            mSectionRowAdapter.add(index, pageRow);
        }
    }

    private void removeHeader(BrowseSection header) {
        Object foundHeader = null;

        for (Object item : mSectionRowAdapter.unmodifiableList()) {
            if (((PageRow) item).getHeaderItem().getId() == header.getId()) {
                foundHeader = item;
                break;
            }
        }

        if (foundHeader != null) {
            mSectionRowAdapter.remove(foundHeader);
        }
    }

    @Override
    public void clearSection(BrowseSection section) {
        mSectionFragmentFactory.clearCurrentFragment();
    }

    @Override
    public void onDestroyView() {
        // This handler belongs to this fragment: discard queued UI work for the old view.
        if (mHandler != null) mHandler.removeCallbacksAndMessages(null);
        if (mProgressBarManager != null) mProgressBarManager.release();
        clearFeatured();
        mTabViews.clear();
        mDeoNavSlot = null; mBuntalTabs = null; mBuntalSettings = null; mBuntalHero = null; mHeroImage = null; mHeroDots = null;
        mHeroTitle = null; mHeroAuthor = null; mHeroWatch = null; mHeroOptions = null;
        mSectionFragmentFactory.cleanup();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mBrowsePresenter.onViewDestroyed();
    }

    @Override
    public void onPause() {
        super.onPause();

        if (!mIsFragmentCreated) {
            mBrowsePresenter.onViewPaused();
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mBrowsePresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    /**
     * Fix suddenly invisible search orb<br/>
     * Could happen on topmost category when the page partially scrolled<br/>
     * More info: {@link TitleHelper}
     */
    private void fixInvisibleSearchOrb() {
        if (isShowingTitle() && getTitleView() != null && getTitleView().getVisibility() != View.VISIBLE) {
            getTitleView().setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        if (mHandler == null) return;
        // Reuse the fragment handler so pending UI work can be cancelled on destruction.
        mHandler.post(() -> {
            if (getView() == null || mProgressBarManager == null) return;
            if (show) mProgressBarManager.show();
            else mProgressBarManager.hide();
        });
    }

    @Override
    public boolean isProgressBarShowing() {
        return mProgressBarManager.isShowing();
    }

    @Override
    public boolean isEmpty() {
        return mSectionFragmentFactory == null || mSectionFragmentFactory.isEmpty();
    }

    @Override
    public void updateBadge() {
        if (getContext() == null) {
            return;
        }

        SplashPresenter splashPresenter = SplashPresenter.instance(getContext());

        if (splashPresenter == null) {
            return;
        }

        int appLogoRes = Helpers.getThemeAttr(getContext(), R.attr.appLogo);

        Drawable bridgeIcon = Utils.getDrawable(getContext(), splashPresenter.getBridgePackageName(), "app_icon");

        // Top right corner logo
        setBadgeDrawable(bridgeIcon != null ? bridgeIcon : appLogoRes > 0 ? ContextCompat.getDrawable(getContext(), appLogoRes) : null);
    }
}
