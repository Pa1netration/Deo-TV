package com.liskovsoft.smartyoutubetv2.tv.ui.playback;

import android.widget.ImageButton;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** Mobile-only back affordance; the original playback overlay owns all other controls. */
final class MobilePlaybackControls extends ImageButton {
    private final PlaybackActivity activity;
    private final PlaybackFragment player;
    private boolean running;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            setVisibility(!activity.isInPipMode() && (player.isControlsShown() || player.isMobileShorts() && player.canHandleMobileShortGesture()) ? VISIBLE : GONE);
            postDelayed(this, 100);
        }
    };
    MobilePlaybackControls(PlaybackActivity activity, PlaybackFragment player) {
        super(activity);
        this.activity = activity;
        this.player = player;
        setImageResource(R.drawable.deo_mobile_back);
        setScaleType(ScaleType.CENTER_INSIDE);
        int pad = Math.round(12 * getResources().getDisplayMetrics().density);
        setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xE6303543);
        setBackground(bg);
        setContentDescription(getResources().getString(R.string.deo_mobile_player_back));
        setFocusable(false);
        setVisibility(View.GONE);
        setOnClickListener(v -> activity.finish());
    }
    void start() { stop(); running = true; post(tick); }
    void stop() { running = false; removeCallbacks(tick); setVisibility(GONE); }
}
