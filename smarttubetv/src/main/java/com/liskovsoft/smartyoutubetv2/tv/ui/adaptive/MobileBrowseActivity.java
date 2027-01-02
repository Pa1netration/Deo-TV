package com.liskovsoft.smartyoutubetv2.tv.ui.adaptive;

import android.content.res.Configuration;
import android.content.Intent;
import android.os.Build;
import android.view.WindowManager;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.PasswordError;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SplashPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AboutSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.GeneralSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.prefs.AccountsData;
import com.liskovsoft.smartyoutubetv2.common.prefs.BlockedChannelData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Native mobile BrowseView; all content requests go through the existing authenticated presenter. */
public final class MobileBrowseActivity extends LeanbackActivity implements BrowseView {
    private static final int BG = 0xff0e111a, PANEL = 0xff141a28, ACCENT = 0xffb28bff, MUTED = 0xffa1a9ba;
    private static final int TITLE = 0, CARD = 1, RESUME = 2, MORE = 3, ACTION = 4;
    private final List<BrowseSection> sections = new ArrayList<>();
    private final Map<Integer, Row> groups = new LinkedHashMap<>();
    private final List<Entry> entries = new ArrayList<>();
    private BrowsePresenter presenter;
    private BrowseSection selected;
    private SettingsGroup settings;
    private ErrorFragmentData error;
    private boolean menuOpen, loading, destroyed, resumed;
    private FrameLayout body, menuOverlay;
    private LinearLayout nav, menuPanel;
    private ScrollView menuScroll;
    private RecyclerView feed;
    private GridLayoutManager grid;
    private int feedWidthPx;
    private FeedAdapter adapter;
    private ProgressBar progress;
    private TextView heading;
    private Button menuButton, refreshButton;

    private static final class Row {
        VideoGroup group;
        final List<Video> videos = new ArrayList<>();
        String requestedKey;
    }
    private static final class Entry {
        final int type; final String title; final Video video; final Row row; final Runnable action;
        Entry(int type, String title, Video video, Row row, Runnable action) {
            this.type=type; this.title=title; this.video=video; this.row=row; this.action=action;
        }
    }

    @Override protected boolean usesNativeDisplayMetrics() { return true; }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (!SplashPresenter.isStartupAuthorized()) {
            Intent launch = new Intent(this, SplashActivity.class);
            launch.setAction(Intent.ACTION_MAIN);
            launch.addCategory(Intent.CATEGORY_LAUNCHER);
            startActivity(launch);
            if (Build.VERSION.SDK_INT >= 21) finishAndRemoveTask(); else super.finishReally();
            return;
        }
        applyMobileSystemBars();
        buildShell();
        presenter = BrowsePresenter.instance(this);
        presenter.setView(this);
        presenter.onViewInitialized();
    }

    private void applyMobileSystemBars() {
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN |
                WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS |
                WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION |
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_OVERSCAN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().getDecorView().setSystemUiVisibility(0);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(PANEL);
    }
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && body != null) applyMobileSystemBars();
    }
    @Override protected void onResume() {
        super.onResume();
        applyMobileSystemBars();
        if (presenter == null) return;
        resumed = true;
        if (presenter.getView() != this) {
            presenter.setView(this);
            presenter.onViewInitialized();
        }
        if (locked()) { clearFeed(); setMenu(false); rebuild(); }
        else if (selected != null && selected.getData() instanceof PasswordError) presenter.updateSections();
        else if (selected != null && !permittedSection(selected)) presenter.updateSections();
        else rebuild();
        updateNav();
        presenter.onViewResumed();
    }
    @Override protected void onPause() {
        resumed = false;
        if (presenter != null && presenter.getView() == this) presenter.onViewPaused();
        super.onPause();
    }
    @Override protected void onDestroy() {
        destroyed = true;
        if (presenter != null && presenter.getView() == this) presenter.onViewDestroyed();
        if (feed != null) feed.setAdapter(null);
        groups.clear(); entries.clear();
        super.onDestroy();
    }
    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        applyMobileSystemBars();
        if (feed != null) feed.post(this::updateFeedGeometry);
        if (menuScroll != null) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) menuScroll.getLayoutParams();
            params.width = drawerWidth(); menuScroll.setLayoutParams(params);
        }
    }

    private boolean locked() {
        AccountsData data = AccountsData.instance(this);
        return data.getAccountPassword() != null && !data.isPasswordAccepted();
    }
    private boolean childMode() { return GeneralData.instance(this).isChildModeEnabled(); }
    private boolean permittedSection(BrowseSection section) {
        if (section == null || !childMode()) return true;
        int id = section.getId();
        return section.getType() == BrowseSection.TYPE_ERROR || id == MediaGroup.TYPE_HISTORY ||
                id == MediaGroup.TYPE_USER_PLAYLISTS || id == MediaGroup.TYPE_SUBSCRIPTIONS ||
                id == MediaGroup.TYPE_CHANNEL_UPLOADS || id == MediaGroup.TYPE_SETTINGS;
    }
    private boolean allowed(Video video) {
        return !locked() && permittedSection(selected) && video != null && !video.isContentBlocked() && !video.isContinuation()
                && !BlockedChannelData.instance(this).containsChannel(video.channelId, video.getAuthor());
    }
    private boolean liveView() { return !destroyed && presenter != null && presenter.getView() == this; }
    private int columns() {
        int width = feedWidthPx > 0 ? Math.round(feedWidthPx / getResources().getDisplayMetrics().density)
                : getResources().getConfiguration().screenWidthDp;
        return isShortsSection() ? Math.max(2, MobileGridPolicy.columns(width)) : MobileGridPolicy.columns(width);
    }
    private boolean isShortsSection() { return selected != null && selected.getId() == MediaGroup.TYPE_SHORTS; }
    private boolean isSettingsSection() { return selected != null && selected.getId() == MediaGroup.TYPE_SETTINGS; }
    private void updateFeedGeometry() {
        if (destroyed || feed == null || grid == null || adapter == null) return;
        int width = feed.getWidth() - feed.getPaddingLeft() - feed.getPaddingRight();
        if (width <= 0 || width == feedWidthPx) return;
        int position = grid.findFirstVisibleItemPosition();
        View anchor = position == RecyclerView.NO_POSITION ? null : grid.findViewByPosition(position);
        int offset = anchor == null ? 0 : grid.getDecoratedTop(anchor) - feed.getPaddingTop();
        feedWidthPx = width;
        int span = columns();
        if (grid.getSpanCount() != span) grid.setSpanCount(span);
        adapter.notifyDataSetChanged();
        if (position >= 0 && position < entries.size()) grid.scrollToPositionWithOffset(position, offset);
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private LinearLayout vertical() { LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    private TextView label(String value, int sp, int color) {
        TextView v = new TextView(this); v.setText(value); v.setTextSize(sp); v.setTextColor(color); return v;
    }
    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private GradientDrawable bordered(int color, int radius) {
        GradientDrawable d = rounded(color, radius); d.setStroke(dp(1), 0xff272e40); return d;
    }
    private GradientDrawable aurora(int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff9149f8, 0xff6926d6}); d.setCornerRadius(dp(radius)); return d;
    }
    private void styleNav(Button b, boolean active) {
        styleButton(b, false);
        b.setTextColor(active ? ACCENT : MUTED);
        b.setPadding(dp(4), dp(6), dp(4), dp(4));
        if (active) {
            android.graphics.drawable.LayerDrawable pill = new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[]{aurora(24)});
            pill.setLayerInset(0, dp(12), dp(3), dp(12), dp(28));
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22ffffff), pill, rounded(Color.WHITE, 12)));
        }
    }
    private void styleButton(Button b, boolean active) {
        b.setBackgroundTintList(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                active ? aurora(10) : rounded(Color.TRANSPARENT, 10), rounded(Color.WHITE, 10)));
        b.setTextColor(new ColorStateList(new int[][] {new int[] {-android.R.attr.state_enabled}, new int[] {}},
                new int[] {0xff778197, Color.WHITE}));
    }
    private Button button(String name, Runnable action) {
        Button b = new Button(this); b.setText(name); b.setAllCaps(false); b.setTextSize(14);
        b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48)); b.setMinWidth(0); b.setMinimumWidth(0);
        b.setPadding(dp(10), dp(4), dp(10), dp(4)); styleButton(b, false);
        b.setOnClickListener(v -> action.run()); return b;
    }
    private void putIcon(Button b, int res, boolean top, boolean only) {
        android.graphics.drawable.Drawable icon = getDrawable(res);
        if (icon == null) return;
        icon = icon.mutate(); icon.setTintList(b.getTextColors());
        icon.setBounds(0, 0, dp(24), dp(24));
        if (top) { if (b.isSelected()) icon.setTint(Color.WHITE); b.setCompoundDrawables(null, icon, null, null); }
        else b.setCompoundDrawablesRelative(icon, null, null, null);
        b.setCompoundDrawablePadding(dp(top ? 3 : 8));
        if (only) { b.setContentDescription(b.getText()); b.setText(""); b.setPadding(dp(12), dp(12), dp(12), dp(12)); }
    }
    private Button iconButton(String name, int res, Runnable action) {
        Button b = button(name, action); putIcon(b, res, false, true); return b;
    }
    private int sectionIcon(int id) {
        if (id == MediaGroup.TYPE_HOME) return R.drawable.deo_polish_home;
        if (id == MediaGroup.TYPE_SHORTS) return R.drawable.deo_polish_shorts;
        if (id == MediaGroup.TYPE_HISTORY) return R.drawable.deo_polish_history;
        if (id == MediaGroup.TYPE_SETTINGS) return R.drawable.deo_polish_settings;
        if (id == MediaGroup.TYPE_KIDS_HOME) return R.drawable.deo_polish_kids;
        return R.drawable.deo_polish_menu;
    }
    private int mobileSettingsIcon(SettingsItem item) {
        if (TextUtils.equals(item.title, getString(com.liskovsoft.smartyoutubetv2.common.R.string.deo_settings_advanced))) return R.drawable.deo_settings_advanced_icon;
        int id = item.imageResId;
        if (id == com.liskovsoft.smartyoutubetv2.common.R.drawable.settings_account) return R.drawable.deo_polish_account;
        if (id == com.liskovsoft.smartyoutubetv2.common.R.drawable.settings_player) return R.drawable.deo_polish_shorts;
        if (id == com.liskovsoft.smartyoutubetv2.common.R.drawable.settings_language) return R.drawable.deo_settings_language_icon;
        if (id == com.liskovsoft.smartyoutubetv2.common.R.drawable.settings_main_ui) return R.drawable.deo_settings_ui_icon;
        if (id == com.liskovsoft.smartyoutubetv2.common.R.drawable.settings_subtitles) return R.drawable.deo_settings_subtitle_icon;
        if (id == com.liskovsoft.smartyoutubetv2.common.R.drawable.settings_search) return R.drawable.deo_polish_search;
        if (id == com.liskovsoft.smartyoutubetv2.common.R.drawable.settings_about) return R.drawable.deo_polish_info;
        return R.drawable.deo_polish_settings;
    }
    private Button drawerButton(String name, int res, Runnable action) {
        Button b = button(name, action); putIcon(b, res, false, false); return b;
    }
    private int drawerWidth() {
        return Math.min(dp(320), Math.round(getResources().getDisplayMetrics().widthPixels * 0.85f));
    }
    private void drawerItem(Button b, boolean active) {
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        styleButton(b, active);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(48));
        params.setMargins(dp(4),dp(2),dp(4),dp(2)); menuPanel.addView(b, params);
        View line = new View(this); line.setBackgroundColor(0xff272e40);
        LinearLayout.LayoutParams divider = new LinearLayout.LayoutParams(-1, dp(1));
        divider.setMargins(dp(12),0,dp(12),0); menuPanel.addView(line, divider);
    }
    private void buildShell() {
        LinearLayout root = vertical(); root.setBackgroundColor(BG); root.setFitsSystemWindows(true);
        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setBackgroundColor(PANEL);
        top.setPadding(dp(4), 0, dp(4), 0);
        menuButton = iconButton(getString(R.string.deo_nav_menu), R.drawable.deo_polish_menu, () -> setMenu(!menuOpen)); top.addView(menuButton, new LinearLayout.LayoutParams(dp(48), dp(56)));
        ImageView logo = new ImageView(this); logo.setImageResource(R.mipmap.app_icon); logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        top.addView(logo, new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView brand = label("Deo TV", 18, Color.WHITE); brand.setPadding(dp(6),0,0,0); brand.setSingleLine(true); brand.setEllipsize(TextUtils.TruncateAt.END); brand.setTypeface(null, Typeface.BOLD);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        if (!childMode()) top.addView(iconButton(getString(R.string.deo_nav_search), R.drawable.deo_polish_search, this::openSearch), new LinearLayout.LayoutParams(dp(48),dp(48)));
        top.addView(iconButton(getString(R.string.deo_nav_account), R.drawable.deo_polish_account, () -> guarded(() -> AccountSelectionPresenter.instance(this).nextAccountOrDialog())), new LinearLayout.LayoutParams(dp(48),dp(48)));
        root.addView(top, new LinearLayout.LayoutParams(-1,-2));
        LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL);
        heading = label(getString(R.string.deo_nav_home), 21, Color.WHITE); heading.setPadding(dp(12),0,0,0); heading.setTypeface(null, Typeface.BOLD);
        bar.addView(heading, new LinearLayout.LayoutParams(0,-2,1));
        refreshButton = iconButton(getString(R.string.deo_feed_refresh), R.drawable.deo_polish_refresh, this::refresh); bar.addView(refreshButton, new LinearLayout.LayoutParams(dp(48),dp(48))); root.addView(bar);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); progress.setIndeterminate(true); progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(-1,dp(4)));
        body = new FrameLayout(this); root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        feed = new RecyclerView(this); feed.setPadding(dp(6),dp(4),dp(6),dp(8)); feed.setClipToPadding(false);
        grid = new GridLayoutManager(this, columns());
        grid.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() { @Override public int getSpanSize(int p) {
            return p < entries.size() && entries.get(p).type == CARD ? 1 : grid.getSpanCount();
        }});
        adapter = new FeedAdapter(); feed.setLayoutManager(grid); feed.setAdapter(adapter); feed.setItemAnimator(null);
        body.addView(feed, new FrameLayout.LayoutParams(-1,-1));
        feed.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol) feed.post(this::updateFeedGeometry);
        });
        menuOverlay = new FrameLayout(this); menuOverlay.setBackgroundColor(0x99000000);
        menuOverlay.setOnClickListener(v -> setMenu(false));
        menuScroll = new ScrollView(this); menuScroll.setBackgroundColor(BG); menuScroll.setClickable(true);
        menuPanel = vertical(); menuPanel.setPadding(dp(8), dp(8), dp(8), dp(8));
        menuPanel.setClickable(true); menuScroll.addView(menuPanel);
        menuOverlay.addView(menuScroll, new FrameLayout.LayoutParams(drawerWidth(), -1, Gravity.START));
        menuOverlay.setVisibility(View.GONE); body.addView(menuOverlay,new FrameLayout.LayoutParams(-1,-1));
        nav = new LinearLayout(this); nav.setBackgroundColor(PANEL); nav.setPadding(dp(4), dp(4), dp(4), dp(4));
        root.addView(nav,new LinearLayout.LayoutParams(-1,-2));
        setContentView(root); applyMobileSystemBars(); root.requestApplyInsets(); setMenu(false);
    }
    private void guarded(Runnable action) {
        if (!liveView()) return;
        if (locked()) { showError(new PasswordError(this)); return; }
        setMenu(false); action.run();
    }
    private void openSearch() {
        if (!childMode()) guarded(() -> SearchPresenter.instance(this).startSearch(null));
    }
    private void guardedSettings(Runnable action) {
        guarded(() -> {
            String password = GeneralData.instance(this).getSettingsPassword();
            if (password == null) { action.run(); return; }
            SimpleEditDialog.showPassword(this, getString(com.liskovsoft.smartyoutubetv2.common.R.string.enter_settings_password), null,
                value -> {
                    if (!liveView() || locked() || !Utils.passwordMatch(password, value)) return false;
                    action.run(); return true;
                });
        });
    }
    private void refresh() {
        if (!liveView()) return;
        if (locked()) { showError(new PasswordError(this)); return; }
        if (selected != null && permittedSection(selected) && selected.getType() != BrowseSection.TYPE_ERROR) {
            clearFeed(); rebuild(); presenter.refresh(false);
        } else presenter.updateSections();
    }
    private void setMenu(boolean open) {
        boolean wasOpen = menuOpen;
        menuOpen = open && !locked();
        putIcon(menuButton, menuOpen ? R.drawable.deo_polish_close : R.drawable.deo_polish_menu, false, true);
        menuButton.setContentDescription(getString(menuOpen ? R.string.deo_nav_close : R.string.deo_nav_menu));
        feed.setImportantForAccessibility(menuOpen ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        menuScroll.animate().cancel();
        menuScroll.setTranslationX(0);
        menuOverlay.setVisibility(menuOpen ? View.VISIBLE : View.GONE);
        updateNav();
        if (menuOpen && !wasOpen) {
            float offset = menuScroll.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? drawerWidth() : -drawerWidth();
            menuScroll.setTranslationX(offset);
            menuScroll.animate().translationX(0).setDuration(160).start();
        }
    }
    private void updateNav() {
        if (nav == null) return;
        nav.removeAllViews(); menuPanel.removeAllViews();
        if (locked()) return;
        quick(MediaGroup.TYPE_HOME, R.string.deo_nav_home); quick(MediaGroup.TYPE_SHORTS,R.string.deo_nav_shorts); quick(MediaGroup.TYPE_HISTORY,R.string.deo_nav_history);
        Button m = button(getString(R.string.deo_nav_menu), () -> setMenu(!menuOpen)); m.setTextSize(12);
        m.setSelected(menuOpen); styleNav(m, menuOpen); putIcon(m,R.drawable.deo_polish_menu,true,false); nav.addView(m,new LinearLayout.LayoutParams(0,dp(64),1));
        for (BrowseSection s : sections) {
            if (!permittedSection(s)) continue;
            // Keep the original Settings section (including its guarded settings items) if present.
            drawerItem(drawerButton(s.getTitle(), sectionIcon(s.getId()), () -> choose(s.getId())), selected != null && selected.getId()==s.getId());
        }
        if (!childMode()) drawerItem(drawerButton(getString(R.string.deo_nav_search), R.drawable.deo_polish_search, this::openSearch), false);
        drawerItem(drawerButton(getString(R.string.deo_nav_account), R.drawable.deo_polish_account, () -> guarded(() -> AccountSelectionPresenter.instance(this).nextAccountOrDialog())), false);
        if (find(MediaGroup.TYPE_SETTINGS)<0) drawerItem(drawerButton(getString(R.string.deo_nav_settings), R.drawable.deo_polish_settings, () -> guardedSettings(() -> GeneralSettingsPresenter.instance(this).show())), false);
        drawerItem(drawerButton(getString(R.string.deo_nav_update), R.drawable.deo_polish_update, () -> guardedSettings(() -> AboutSettingsPresenter.instance(this).showUpdates())), false);
        drawerItem(drawerButton(getString(R.string.deo_nav_about), R.drawable.deo_polish_info, () -> guardedSettings(() -> AboutSettingsPresenter.instance(this).show())), false);
    }
    private void quick(int id,int name) {
        Button b=button(getString(name), () -> choose(id)); b.setTextSize(12);
        boolean active=selected!=null && selected.getId()==id && !menuOpen; b.setSelected(active); styleNav(b, active);
        b.setEnabled(find(id)>=0 && permittedSection(sections.get(find(id)))); putIcon(b,sectionIcon(id),true,false); nav.addView(b,new LinearLayout.LayoutParams(0,dp(64),1));
    }
    private int find(int id) { for(int i=0;i<sections.size();i++) if(sections.get(i).getId()==id) return i; return -1; }
    private void choose(int id) { if (!locked() && liveView()) {int index=find(id); if(index>=0 && permittedSection(sections.get(index))) selectSection(index,true);} }
    @Override public void onBackPressed() {
        if(menuOpen) setMenu(false);
        else if(!locked() && selected!=null && selected.getId()!=MediaGroup.TYPE_HOME && find(MediaGroup.TYPE_HOME)>=0) choose(MediaGroup.TYPE_HOME);
        else super.onBackPressed();
    }
    @Override public void addSection(int index, BrowseSection section) {
        if(section==null) return; int old=find(section.getId()); if(old>=0) sections.remove(old);
        sections.add(index<0?sections.size():Math.min(index,sections.size()),section); updateNav();
    }
    @Override public void removeSection(BrowseSection section) { if(section!=null){int i=find(section.getId());if(i>=0)sections.remove(i);} updateNav(); }
    @Override public void removeAllSections() { sections.clear(); selected=null; clearFeed(); rebuild(); updateNav(); }
    @Override public void selectSection(int index, boolean focusOnContent) {
        if(!liveView() || sections.isEmpty()) return;
        BrowseSection next=sections.get(Math.max(0,Math.min(index,sections.size()-1)));
        if(locked() && !(next.getData() instanceof PasswordError)) {showError(new PasswordError(this));return;}
        if (!permittedSection(next)) {
            for (BrowseSection candidate : sections) if (permittedSection(candidate)) {
                next = candidate; break;
            }
            if (!permittedSection(next)) {selected=null;clearFeed();rebuild();return;}
        }
        if(selected==next && presenter.getCurrentSection()==next) {setMenu(false);return;}
        selected=next; clearFeed(); heading.setText(next.getTitle()); refreshButton.setVisibility(isSettingsSection()?View.GONE:View.VISIBLE); grid.setSpanCount(columns()); setMenu(false); rebuild(); feed.scrollToPosition(0);
        presenter.onSectionFocused(next.getId());
        if(next.getData() instanceof ErrorFragmentData) showError((ErrorFragmentData)next.getData());
    }
    private void clearFeed() { groups.clear(); settings=null; error=null; loading=false; if(progress!=null)progress.setVisibility(View.GONE); }
    @Override public void clearSection(BrowseSection section) { if(section==null || selected==null || selected.getId()==section.getId()){clearFeed();rebuild();} }
    @Override public void updateSection(VideoGroup group) {
        if(!liveView() || group==null || locked() || !permittedSection(selected)) return;
        if(group.getSection()!=null && (selected==null || group.getSection().getId()!=selected.getId())) return;
        int action=group.getAction(); List<Video> incoming=group.getVideos();
        if(action==VideoGroup.ACTION_REMOVE || action==VideoGroup.ACTION_REMOVE_AUTHOR || action==VideoGroup.ACTION_SYNC) {
            for(Row row:groups.values()) {
                for(Video item:incoming) {
                    if(action==VideoGroup.ACTION_SYNC) { for(Video old:row.videos) if(old.equals(item)) old.sync(item); }
                    else for (int i=row.videos.size()-1;i>=0;i--) {
                        Video v=row.videos.get(i);
                        boolean remove=action==VideoGroup.ACTION_REMOVE ? v.equals(item) :
                            item.channelId!=null ? item.channelId.equals(v.channelId) : item.getAuthor()!=null && item.getAuthor().equals(v.getAuthor());
                        if(remove)row.videos.remove(i);
                    }
                }
            }
        } else {
            if(action==VideoGroup.ACTION_REPLACE) {
                if(group.getId()==VideoGroup.BUNTAL_CONTINUE_WATCHING_ID) groups.remove(group.getId());
                else {groups.clear();settings=null;}
            }
            if(!incoming.isEmpty()) {
                Row row=groups.get(group.getId()); if(row==null){row=new Row();groups.put(group.getId(),row);}
                row.group=group;
                List<Video> newItems=new ArrayList<>();
                Set<Video> seen = new HashSet<>(row.videos);
                for(Video v:incoming) if(allowed(v) && seen.add(v)) newItems.add(v);
                if(action==VideoGroup.ACTION_PREPEND)row.videos.addAll(0,newItems); else row.videos.addAll(newItems);
                error=null;
            }
        }
        rebuild();
    }
    @Override public void updateSection(SettingsGroup group) { if(liveView()&&!locked()&&permittedSection(selected)){settings=group;rebuild();} }
    @Override public void showError(ErrorFragmentData data) { if(!destroyed){error=data;rebuild();} }
    @Override public void showProgressBar(boolean show) { if(!destroyed){loading=show;progress.setVisibility(show?View.VISIBLE:View.GONE); if(!show)rebuild();} }
    @Override public boolean isProgressBarShowing() { return loading; }
    @Override public boolean isEmpty() { for(Row r:groups.values())for(Video v:r.videos)if(allowed(v))return false;return settings==null||settings.isEmpty(); }
    @Override public void focusOnContent() { if(feed!=null)feed.requestFocus(); }
    @Override public void selectSectionItem(int index) { if(index>=0&&index<entries.size())feed.scrollToPosition(index); }
    @Override public void selectSectionItem(Video item) { if(item!=null)for(int i=0;i<entries.size();i++)if(item.equals(entries.get(i).video)){feed.scrollToPosition(i);break;} }
    @Override public void updateBadge() { }

    private void rebuild() {
        if(destroyed || adapter==null)return;
        entries.clear();
        if(locked()) {
            PasswordError password=new PasswordError(this); entries.add(new Entry(ACTION,password.getActionText(),null,null,password::onAction));
        } else {
            Row resume=groups.get(VideoGroup.BUNTAL_CONTINUE_WATCHING_ID); if(resume!=null)appendRow(resume,true);
            for(Map.Entry<Integer,Row> pair:groups.entrySet())if(pair.getKey()!=VideoGroup.BUNTAL_CONTINUE_WATCHING_ID)appendRow(pair.getValue(),false);
            if(settings!=null&&!settings.isEmpty())for(SettingsItem item:settings.getItems())entries.add(new Entry(ACTION,item.title,null,null,() -> guardedSettings(item.onClick)));
            if(error!=null){if(!TextUtils.isEmpty(error.getMessage()))entries.add(new Entry(TITLE,error.getMessage(),null,null,null));if(!TextUtils.isEmpty(error.getActionText())){ErrorFragmentData shown=error;entries.add(new Entry(ACTION,shown.getActionText(),null,null,() -> {if(liveView()&&!locked())shown.onAction();}));}}
            else if(entries.isEmpty()&&!loading&&selected!=null)entries.add(new Entry(TITLE,getString(R.string.deo_feed_empty),null,null,null));
        }
        adapter.notifyDataSetChanged();
    }
    private void appendRow(Row row, boolean resume) {
        boolean has=false;for(Video v:row.videos)if(allowed(v)){has=true;break;} if(!has)return;
        if(!TextUtils.isEmpty(row.group.getTitle()) && !(selected != null && TextUtils.equals(row.group.getTitle(),selected.getTitle()) && !resume))entries.add(new Entry(TITLE,row.group.getTitle(),null,null,null));
        if(resume)entries.add(new Entry(RESUME,null,null,row,null));
        else {
            for(Video v:row.videos)if(allowed(v))entries.add(new Entry(CARD,null,v,row,null));
            if(row.group.getMediaGroup()!=null&&!TextUtils.isEmpty(row.group.getNextPageKey())) entries.add(new Entry(MORE,getString(R.string.deo_feed_more),null,row,null));
        }
    }
    private void more(Row row) {
        if(!liveView()||locked()||!permittedSection(selected)||loading||row==null||row.group.getMediaGroup()==null||row.videos.isEmpty())return;
        String key=row.group.getNextPageKey();if(TextUtils.isEmpty(key))return;
        // The presenter owns the continuation and safety filtering. Throttle duplicate taps.
        if(key.equals(row.requestedKey))return;
        row.requestedKey=key; feed.postDelayed(() -> {if(key.equals(row.requestedKey))row.requestedKey=null;}, 2500);
        presenter.onScrollEnd(row.videos.get(row.videos.size()-1));
    }
    private void openVideo(Video v) { if(liveView()&&resumed&&allowed(v)){presenter.onVideoItemSelected(v);presenter.onVideoItemClicked(v);} }
    /** Reuse card children, but recheck policy and rebind all mutable metadata. */
    private final class CardViews {
        final ImageView image;
        final ProgressBar watched;
        final TextView title, author, badge, duration;
        final FrameLayout thumbnail;
        String imageUrl;
        CardViews(LinearLayout card) {
            card.setPadding(dp(6),dp(6),dp(6),dp(12));
            image=new ImageView(MobileBrowseActivity.this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP); image.setBackground(rounded(PANEL,12)); image.setClipToOutline(true);
            thumbnail=new FrameLayout(MobileBrowseActivity.this); thumbnail.setBackground(rounded(PANEL,12)); thumbnail.setClipToOutline(true);
            card.addView(thumbnail,new LinearLayout.LayoutParams(-1,1));
            thumbnail.addView(image,new FrameLayout.LayoutParams(-1,-1));
            duration=label("",12,Color.WHITE); duration.setPadding(dp(6),dp(2),dp(6),dp(2)); duration.setBackground(rounded(0xcc0e111a,5));
            FrameLayout.LayoutParams durationParams=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.END);
            durationParams.setMargins(0,0,dp(6),dp(8)); thumbnail.addView(duration,durationParams);
            watched=new ProgressBar(MobileBrowseActivity.this,null,android.R.attr.progressBarStyleHorizontal);
            watched.setMax(100); watched.setProgressTintList(ColorStateList.valueOf(0xff9460f5)); watched.setProgressBackgroundTintList(ColorStateList.valueOf(0xff414658)); thumbnail.addView(watched,new FrameLayout.LayoutParams(-1,dp(4),Gravity.BOTTOM));
            title=label("",15,Color.WHITE); title.setPadding(0,dp(5),0,0); title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END); card.addView(title);
            author=label("",13,MUTED); card.addView(author);
            badge=label("",12,ACCENT); card.addView(badge);
            card.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22ffffff),rounded(Color.TRANSPARENT,10),rounded(Color.WHITE,10)));
        }
        void resetImage() {
            Glide.with(getApplicationContext()).clear(image);
            image.setImageDrawable(null); imageUrl=null;
        }
    }
    private void bindCard(LinearLayout card,Video video,int fixedWidth) {
        CardViews views;
        if(card.getTag() instanceof CardViews) views=(CardViews)card.getTag();
        else {card.removeAllViews(); views=new CardViews(card); card.setTag(views);}
        if(!allowed(video)) {
            views.resetImage(); views.title.setText(""); views.author.setText(""); views.badge.setText(""); views.duration.setText(""); views.duration.setVisibility(View.GONE); views.watched.setProgress(0);
            card.setVisibility(View.INVISIBLE); card.setFocusable(false); card.setContentDescription(null);
            card.setOnClickListener(null); card.setOnLongClickListener(null); return;
        }
        card.setVisibility(View.VISIBLE);
        int width=fixedWidth>0?fixedWidth:Math.max(1,(feedWidthPx>0?feedWidthPx:dp(getResources().getConfiguration().screenWidthDp)-dp(12))/columns()-dp(12));
        int height=Math.max(1,isShortsSection() && fixedWidth<=0 ? width*16/9 : width*9/16);
        if(views.thumbnail.getLayoutParams().height!=height) {
            views.thumbnail.getLayoutParams().height=height; views.thumbnail.requestLayout();
        }
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22ffffff),
                fixedWidth>0 ? bordered(PANEL,14) : rounded(Color.TRANSPARENT,12), rounded(Color.WHITE,12)));
        long seconds=video.getDurationMs()/1000;
        views.duration.setVisibility(seconds>0 && !video.isLive ? View.VISIBLE : View.GONE);
        views.duration.setText(seconds>=3600 ? String.format(java.util.Locale.ROOT,"%d:%02d:%02d",seconds/3600,(seconds/60)%60,seconds%60)
                : String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60));
        String url=video.getCardImageUrl();
        if(!TextUtils.equals(url,views.imageUrl)) {
            views.resetImage();
            if(!TextUtils.isEmpty(url)) {views.imageUrl=url; Glide.with(this).load(url).into(views.image);}
        }
        boolean partial=video.percentWatched>0&&video.percentWatched<100;
        views.watched.setProgress(partial?Math.round(video.percentWatched):0);
        views.watched.setVisibility(partial?View.VISIBLE:View.GONE);
        views.title.setText(video.getTitle());
        views.author.setText(video.getAuthor()); views.author.setVisibility(TextUtils.isEmpty(video.getAuthor())?View.GONE:View.VISIBLE);
        views.badge.setText(video.badge); views.badge.setVisibility(TextUtils.isEmpty(video.badge)?View.GONE:View.VISIBLE);
        card.setFocusable(true); card.setFocusableInTouchMode(false);
        if(Build.VERSION.SDK_INT>=26)card.setDefaultFocusHighlightEnabled(!card.isInTouchMode());
        card.setContentDescription(video.getTitle()); card.setOnClickListener(v -> openVideo(video));
        card.setOnLongClickListener(v -> {if(liveView()&&allowed(video)){presenter.onVideoItemLongClicked(video);return true;}return false;});
    }
    private void clearCardImages(View v) {
        if(v instanceof ImageView) Glide.with(getApplicationContext()).clear(v);
        else if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)clearCardImages(g.getChildAt(i));}
    }
    private final class FeedAdapter extends RecyclerView.Adapter<Holder> {
        @Override public int getItemCount(){return entries.size();}
        @Override public int getItemViewType(int position){return entries.get(position).type;}
        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent,int type){
            LinearLayout v=vertical();v.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));return new Holder(v);
        }
        @Override public void onBindViewHolder(@NonNull Holder holder,int pos){
            LinearLayout card=holder.container;
            Entry e=entries.get(pos);
            if(e.type==CARD){bindCard(card,e.video,0);return;}
            clearCardImages(card);card.removeAllViews();card.setTag(null);card.setOnClickListener(null);card.setOnLongClickListener(null);card.setFocusable(false);card.setContentDescription(null);card.setPadding(dp(6),dp(6),dp(6),dp(6));
            if(e.type==TITLE){TextView t=label(e.title,18,Color.WHITE);t.setTypeface(null,Typeface.BOLD);card.addView(t);}
            else if(e.type==MORE)card.addView(button(e.title,()->more(e.row)));
            else if(e.type==ACTION){
                Button action=button(e.title,e.action);
                if(isSettingsSection() && !locked() && error==null){
                    action.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                    int icon=R.drawable.deo_polish_settings;
                    if(settings!=null)for(SettingsItem item:settings.getItems())if(TextUtils.equals(item.title,e.title)&&item.imageResId>0){icon=mobileSettingsIcon(item);break;}
                    putIcon(action,icon,false,false);
                    android.graphics.drawable.Drawable[] icons=action.getCompoundDrawablesRelative();
                    if(icons[0]!=null) { icons[0].setTint(ACCENT); }
                    android.graphics.drawable.Drawable chevron=getDrawable(R.drawable.deo_polish_chevron);
                    if(chevron!=null) { chevron=chevron.mutate(); chevron.setTint(MUTED); chevron.setBounds(0,0,dp(20),dp(20)); }
                    action.setCompoundDrawablesRelative(icons[0],null,chevron,null);
                    action.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),bordered(PANEL,14),rounded(Color.WHITE,14)));
                    card.addView(action,new LinearLayout.LayoutParams(-1,dp(56)));
                } else card.addView(action);
            }
            else if(e.type==RESUME){HorizontalScrollView scroll=new HorizontalScrollView(MobileBrowseActivity.this);LinearLayout row=new LinearLayout(MobileBrowseActivity.this);scroll.addView(row);int w=dp(MobileGridPolicy.resumeWidth(Math.round((feedWidthPx > 0 ? feedWidthPx : dp(getResources().getConfiguration().screenWidthDp)) / getResources().getDisplayMetrics().density)));for(Video v:e.row.videos)if(allowed(v)){LinearLayout tile=vertical();LinearLayout.LayoutParams tileParams=new LinearLayout.LayoutParams(w-dp(8),-2); tileParams.setMarginEnd(dp(8)); row.addView(tile,tileParams);bindCard(tile,v,w-dp(20));}card.addView(scroll);}
        }
        @Override public void onViewRecycled(@NonNull Holder holder){if(holder.container.getTag() instanceof CardViews) {
                CardViews views=(CardViews)holder.container.getTag(); views.resetImage();
                views.title.setText(""); views.author.setText(""); views.badge.setText(""); views.duration.setText(""); views.duration.setVisibility(View.GONE); views.watched.setProgress(0);
                holder.container.setOnClickListener(null); holder.container.setOnLongClickListener(null); holder.container.setContentDescription(null);
            } else {clearCardImages(holder.container);holder.container.removeAllViews();}
            super.onViewRecycled(holder);}
    }
    private static final class Holder extends RecyclerView.ViewHolder {final LinearLayout container;Holder(LinearLayout v){super(v);container=v;}}
}
