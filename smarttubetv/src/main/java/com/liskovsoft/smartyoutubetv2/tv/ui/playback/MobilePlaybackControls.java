package com.liskovsoft.smartyoutubetv2.tv.ui.playback;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.FrameLayout;
import android.text.TextUtils;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Optional touch controls over the existing player; no independent media session. */
final class MobilePlaybackControls extends LinearLayout {
    private final PlaybackActivity activity;
    private final PlaybackFragment player;
    private final LinearLayout panel;
    private final Button toggle, play, rotate, suggestions;
    private final SeekBar seek;
    private final TextView time, title, author;
    private boolean legacy, legacySeen, videoTouch, moved;
    private float touchX, touchY;
    private long legacySince;
    private View surface, subtitles;
    private FrameLayout.LayoutParams originalSurface, originalSubs;
    private int[] originalPadding;
    private boolean relocated;
    private boolean running, dragging, touching;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            update();
            postDelayed(this, 500);
        }
    };

    MobilePlaybackControls(PlaybackActivity activity, PlaybackFragment player) {
        super(activity);
        this.activity = activity;
        this.player = player;
        setOrientation(VERTICAL);
        setGravity(Gravity.END);
        setPadding(dp(8), dp(4), dp(8), dp(8));
        toggle = button("Hide controls");
        addView(toggle, new LayoutParams(LayoutParams.WRAP_CONTENT, dp(48)));
        panel = new LinearLayout(activity);
        panel.setOrientation(VERTICAL);
        panel.setBackground(shape(0xE6192233, 12));
        panel.setPadding(dp(8), dp(4), dp(8), dp(4));
        addView(panel, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        time = new TextView(activity);
        time.setTextColor(Color.WHITE);
        panel.addView(time);
        seek = new SeekBar(activity);
        seek.setMax(1000);
        seek.setContentDescription("Playback position");
        panel.addView(seek, new LayoutParams(LayoutParams.MATCH_PARENT, dp(48)));
        LinearLayout row = new LinearLayout(activity);
        panel.addView(row);
        title = new TextView(activity);
        title.setTextColor(Color.WHITE); title.setTextSize(17); title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        panel.addView(title);
        author = new TextView(activity);
        author.setTextColor(0xFFB8C0D4); author.setTextSize(13); author.setMaxLines(1);
        author.setEllipsize(TextUtils.TruncateAt.END);
        panel.addView(author);
        suggestions = button("Related videos");
        panel.addView(suggestions, new LayoutParams(LayoutParams.MATCH_PARENT, dp(48)));
        suggestions.setOnClickListener(v -> openLegacy(true));
        play = button("Play");
        rotate = button("Fullscreen");
        Button settings = button("More");
        for (Button b : new Button[]{play, rotate, settings}) row.addView(b, new LayoutParams(0, dp(48), 1));
        panel.setVisibility(VISIBLE);
        toggle.setOnClickListener(v -> {
            boolean open = panel.getVisibility() != VISIBLE;
            panel.setVisibility(open ? VISIBLE : GONE);
            toggle.setText(open ? "Hide controls" : "Controls");
            if (open && ready()) player.showOverlay(false);
            update();
        });
        play.setOnClickListener(v -> { if (ready()) player.mobileTogglePlayback(); update(); });
        rotate.setOnClickListener(v -> {
            boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
            activity.setRequestedOrientation(landscape ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        });
        settings.setOnClickListener(v -> openLegacy(false));
        if (Build.VERSION.SDK_INT >= 21) {
            seek.setProgressTintList(ColorStateList.valueOf(0xFF9084FF));
            seek.setThumbTintList(ColorStateList.valueOf(0xFF9084FF));
        }
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean user) { }
            @Override public void onStartTrackingTouch(SeekBar bar) { dragging = true; }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                if (dragging && seekable()) player.setPositionMs((long)(player.getDurationMs() * (bar.getProgress() / 1000.0)));
                dragging = false;
                update();
            }
        });
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private Button button(String label) {
        Button b = new Button(activity);
        b.setText(label); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setTextSize(13); b.setPadding(dp(4), 0, dp(4), 0);
        b.setBackground(Build.VERSION.SDK_INT >= 21 ? new RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), shape(0xFF393063, 12), null) : shape(0xFF393063, 12));
        return b;
    }
    private void openLegacy(boolean related) {
        if (!normalVideo()) return;
        legacy = true; legacySeen = false; legacySince = android.os.SystemClock.uptimeMillis();
        restoreLayout(); setVisibility(GONE);
        if (related) player.showSuggestions(true); else player.showControls(true);
    }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private boolean portrait() { return getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT; }
    private boolean normalVideo() {
        return ready() && !player.getVideo().isContentBlocked() && !player.getVideo().isShorts &&
                !player.getVideo().belongsToShorts() && !player.getVideo().belongsToShortsGroup() &&
                !(Build.VERSION.SDK_INT >= 24 && activity.isInPictureInPictureMode());
    }
    private void restoreLayout() {
        if (!relocated) return;
        if (surface != null && originalSurface != null) surface.setLayoutParams(originalSurface);
        if (subtitles != null && originalSubs != null) {
            subtitles.setLayoutParams(originalSubs);
            subtitles.setPadding(originalPadding[0], originalPadding[1], originalPadding[2], originalPadding[3]);
        }
        relocated = false; surface = null; subtitles = null;
    }
    private void placeControls() {
        View root = player.getView();
        if (root == null || !(getParent() instanceof View)) return;
        View video = root.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.surface_root);
        View subs = root.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.leanback_subtitles);
        if (video == null || !(video.getLayoutParams() instanceof FrameLayout.LayoutParams)) return;
        boolean compact = portrait();
        if (compact) {
            if (!relocated || surface != video) {
                restoreLayout(); surface = video; subtitles = subs;
                originalSurface = new FrameLayout.LayoutParams((FrameLayout.LayoutParams) video.getLayoutParams());
                if (subs != null && subs.getLayoutParams() instanceof FrameLayout.LayoutParams) {
                    originalSubs = new FrameLayout.LayoutParams((FrameLayout.LayoutParams) subs.getLayoutParams());
                    originalPadding = new int[]{subs.getPaddingLeft(), subs.getPaddingTop(), subs.getPaddingRight(), subs.getPaddingBottom()};
                } else originalSubs = null;
                relocated = true;
            }
            FrameLayout.LayoutParams vp = (FrameLayout.LayoutParams) video.getLayoutParams();
            if (vp.gravity != (Gravity.TOP | Gravity.CENTER_HORIZONTAL)) {
                vp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; video.setLayoutParams(vp);
            }
            if (originalSubs != null && video.getHeight() > 0) {
                FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) subs.getLayoutParams();
                if (sp.height != video.getHeight() || sp.width != video.getWidth() || sp.gravity != (Gravity.TOP | Gravity.CENTER_HORIZONTAL)) {
                    sp.height = video.getHeight(); sp.width = video.getWidth(); sp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                    subs.setLayoutParams(sp); subs.setPadding(dp(12), 0, dp(12), dp(8));
                }
            }
        } else restoreLayout();
        View parent = (View) getParent();
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
        int[] v = new int[2], p = new int[2]; video.getLocationOnScreen(v); parent.getLocationOnScreen(p);
        int gravity = compact ? Gravity.TOP : Gravity.BOTTOM;
        int top = compact ? Math.max(0, Math.min(v[1] - p[1] + video.getHeight(), parent.getHeight() - Math.max(getHeight(), dp(220)))) : 0;
        if (lp.gravity != gravity || lp.topMargin != top) { lp.gravity = gravity; lp.topMargin = top; setLayoutParams(lp); }
    }
    boolean videoTouch(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            View root = player.getView();
            View video = root == null ? null : root.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.surface_root);
            int[] xy = new int[2]; if (video != null) video.getLocationOnScreen(xy);
            touchX = event.getRawX(); touchY = event.getRawY(); moved = false;
            videoTouch = running && !legacy && normalVideo() && video != null && event.getRawX() >= xy[0] && event.getRawX() < xy[0]+video.getWidth() && event.getRawY() >= xy[1] && event.getRawY() < xy[1]+video.getHeight();
        }
        if (videoTouch && (Math.abs(event.getRawX() - touchX) > dp(12) || Math.abs(event.getRawY() - touchY) > dp(12) || event.getPointerCount() > 1)) moved = true;
        boolean handled = videoTouch;
        if (event.getActionMasked() == MotionEvent.ACTION_UP || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            videoTouch = false;
            if (handled && !moved && event.getActionMasked() == MotionEvent.ACTION_UP) toggle.performClick();
        }
        return handled;
    }
    private boolean ready() { return player.isEngineInitialized() && !player.isEngineBlocked() && player.getVideo() != null; }
    private boolean seekable() { return ready() && !player.getVideo().isLive && player.getDurationMs() > 0; }
    private void update() {
        boolean available = normalVideo();
        if (!available) { restoreLayout(); legacy = false; setVisibility(GONE); return; }
        if (legacy) {
            if (player.isOverlayShown()) legacySeen = true;
            if (!player.isOverlayShown() && (legacySeen || android.os.SystemClock.uptimeMillis() - legacySince > 1500)) legacy = false;
            if (legacy) { setVisibility(GONE); return; }
        }
        if (player.isOverlayShown()) player.showOverlay(false);
        if (player.isOverlayShown()) { restoreLayout(); setVisibility(GONE); return; }
        setVisibility(VISIBLE);
        placeControls();
        title.setVisibility(portrait() ? VISIBLE : GONE);
        author.setVisibility(portrait() ? VISIBLE : GONE);
        suggestions.setVisibility(portrait() ? VISIBLE : GONE);
        title.setText(player.getVideo().getTitleFull()); author.setText(player.getVideo().getAuthor());
        rotate.setText(portrait() ? "Fullscreen" : "Portrait");
        play.setEnabled(available);
        play.setText(player.getPlayWhenReady() ? "Pause" : "Play");
        boolean canSeek = seekable();
        seek.setEnabled(canSeek);
        if (!dragging) seek.setProgress(canSeek ? (int)Math.max(0, Math.min(1000, 1000.0 * player.getPositionMs() / player.getDurationMs())) : 0);
        time.setText(canSeek ? format(player.getPositionMs()) + " / " + format(player.getDurationMs()) : "Live / unavailable");
    }
    private String format(long ms) { long sec = Math.max(0, ms / 1000); return String.format(java.util.Locale.ROOT, "%d:%02d", sec / 60, sec % 60); }
    void start() { if (running) return; running = true; post(tick); }
    void stop() { running = false; removeCallbacks(tick); dragging = false; touching = false; videoTouch = false; legacy = false; restoreLayout(); setVisibility(GONE); }
    boolean contains(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            int[] xy = new int[2]; getLocationOnScreen(xy);
            View target = panel.getVisibility() == VISIBLE ? this : toggle;
            target.getLocationOnScreen(xy);
            touching = isShown() && event.getRawX() >= xy[0] && event.getRawX() < xy[0] + target.getWidth() && event.getRawY() >= xy[1] && event.getRawY() < xy[1] + target.getHeight();
        }
        boolean result = touching;
        if (event.getActionMasked() == MotionEvent.ACTION_UP || event.getActionMasked() == MotionEvent.ACTION_CANCEL) touching = false;
        return result;
    }
}
