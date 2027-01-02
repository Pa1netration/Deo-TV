package com.liskovsoft.smartyoutubetv2.tv.ui.playback;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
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
    private final Button toggle, play, rotate;
    private final SeekBar seek;
    private final TextView time;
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
        toggle = button("Touch controls");
        addView(toggle, new LayoutParams(LayoutParams.WRAP_CONTENT, dp(48)));
        panel = new LinearLayout(activity);
        panel.setOrientation(VERTICAL);
        panel.setBackgroundColor(0xEE192233);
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
        play = button("Play");
        rotate = button("Rotate");
        Button settings = button("More");
        for (Button b : new Button[]{play, rotate, settings}) row.addView(b, new LayoutParams(0, dp(48), 1));
        panel.setVisibility(GONE);
        toggle.setOnClickListener(v -> {
            boolean open = panel.getVisibility() != VISIBLE;
            panel.setVisibility(open ? VISIBLE : GONE);
            toggle.setText(open ? "Hide controls" : "Touch controls");
            if (open && ready()) player.showOverlay(false);
            update();
        });
        play.setOnClickListener(v -> { if (ready()) player.mobileTogglePlayback(); update(); });
        rotate.setOnClickListener(v -> {
            boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
            activity.setRequestedOrientation(landscape ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        });
        settings.setOnClickListener(v -> { panel.setVisibility(GONE); toggle.setText("Touch controls"); if (ready()) player.showOverlay(true); });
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
        b.setBackgroundColor(0xFF393063);
        return b;
    }
    private boolean ready() { return player.isEngineInitialized() && !player.isEngineBlocked() && player.getVideo() != null; }
    private boolean seekable() { return ready() && !player.getVideo().isLive && player.getDurationMs() > 0; }
    private void update() {
        boolean available = ready();
        boolean visible = available && !player.getVideo().isShorts && !(Build.VERSION.SDK_INT >= 24 && activity.isInPictureInPictureMode());
        setVisibility(visible ? VISIBLE : GONE);
        if (!visible) return;
        play.setEnabled(available);
        play.setText(player.getPlayWhenReady() ? "Pause" : "Play");
        boolean canSeek = seekable();
        seek.setEnabled(canSeek);
        if (!dragging) seek.setProgress(canSeek ? (int)Math.max(0, Math.min(1000, 1000.0 * player.getPositionMs() / player.getDurationMs())) : 0);
        time.setText(canSeek ? format(player.getPositionMs()) + " / " + format(player.getDurationMs()) : "Live / unavailable");
    }
    private String format(long ms) { long sec = Math.max(0, ms / 1000); return String.format(java.util.Locale.ROOT, "%d:%02d", sec / 60, sec % 60); }
    void start() { if (running) return; running = true; post(tick); }
    void stop() { running = false; removeCallbacks(tick); dragging = false; touching = false; setVisibility(GONE); }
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
