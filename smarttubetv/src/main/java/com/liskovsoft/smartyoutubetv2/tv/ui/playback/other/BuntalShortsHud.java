package com.liskovsoft.smartyoutubetv2.tv.ui.playback.other;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import java.util.Locale;

/** Read-only UI for portrait Shorts. Remote input remains with the original playback controls. */
public final class BuntalShortsHud extends FrameLayout {
    private final LinearLayout mInfo;
    private final LinearLayout mRemote;
    private final LinearLayout mSkipHints;
    private final TextView mTitle;
    private final TextView mAuthor;
    private final TextView mTime;
    private final ProgressBar mProgress;

    public BuntalShortsHud(Context context) {
        super(context);
        setVisibility(GONE);
        setFocusable(false);
        setClickable(false);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        mInfo = panel();
        mRemote = panel();
        addView(mInfo, new LayoutParams(1, LayoutParams.WRAP_CONTENT, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        addView(mRemote, new LayoutParams(1, LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.CENTER_VERTICAL));

        TextView brand = text(13, 0xFF8BA9FF, true);
        brand.setText(R.string.buntal_shorts_brand);
        add(mInfo, brand, 0);
        mTitle = text(22, Color.WHITE, true);
        mTitle.setMaxLines(3);
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        add(mInfo, mTitle, 10);
        mAuthor = text(14, 0xFFCCCCCC, false);
        mAuthor.setMaxLines(2);
        mAuthor.setEllipsize(TextUtils.TruncateAt.END);
        add(mInfo, mAuthor, 6);

        mProgress = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        mProgress.setProgressDrawable(getResources().getDrawable(R.drawable.buntal_shorts_progress));
        mProgress.setMax(1000);
        mProgress.setIndeterminate(false);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(5));
        progressParams.topMargin = dp(18);
        mInfo.addView(mProgress, progressParams);
        mTime = text(13, 0xFFBBBBBB, false);
        add(mInfo, mTime, 6);

        TextView heading = text(15, Color.WHITE, true);
        heading.setText(R.string.buntal_shorts_remote);
        add(mRemote, heading, 0);
        mSkipHints = new LinearLayout(context);
        mSkipHints.setOrientation(LinearLayout.VERTICAL);
        add(mRemote, mSkipHints, 0);
        hint(mSkipHints, "↑", R.string.buntal_shorts_previous);
        hint(mSkipHints, "↓", R.string.buntal_shorts_next);
        hint(mRemote, "OK", R.string.buntal_shorts_controls);
        hint(mRemote, "↩", R.string.buntal_shorts_back);
    }

    public boolean updateGutters(View root, View surface) {
        if (surface.getHeight() <= surface.getWidth() || surface.getWidth() <= 0 ||
                surface.getRotation() != 0 || Math.abs(surface.getScaleX()) != 1f || surface.getScaleY() != 1f ||
                surface.getTranslationX() != 0f || surface.getTranslationY() != 0f) return false;
        int[] widths = BuntalShortsMetrics.gutters(root.getWidth(), root.getHeight(), surface.getLeft(),
                surface.getRight(), dp(24), dp(18), dp(150), dp(310), dp(300));
        if (widths == null) return false;
        setPanelWidth(mInfo, widths[0], Gravity.LEFT | Gravity.CENTER_VERTICAL);
        setPanelWidth(mRemote, widths[1], Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        return true;
    }

    private void setPanelWidth(LinearLayout panel, int width, int gravity) {
        LayoutParams p = (LayoutParams) panel.getLayoutParams();
        if (p.width != width || p.leftMargin != dp(24)) {
            p.width = width;
            p.gravity = gravity;
            p.leftMargin = dp(24);
            p.rightMargin = dp(24);
            panel.setLayoutParams(p);
        }
    }

    public void bind(String title, String author, long position, long duration, boolean canNavigate) {
        setText(mTitle, TextUtils.isEmpty(title) ? getContext().getString(R.string.buntal_shorts_title) : title);
        setText(mAuthor, author == null ? "" : author);
        mAuthor.setVisibility(TextUtils.isEmpty(author) ? GONE : VISIBLE);
        mSkipHints.setVisibility(canNavigate ? VISIBLE : GONE);
        if (duration > 0 && position >= 0) {
            mProgress.setVisibility(VISIBLE);
            mTime.setVisibility(VISIBLE);
            int progress = BuntalShortsMetrics.progress(position, duration);
            if (mProgress.getProgress() != progress) mProgress.setProgress(progress);
            setText(mTime, time(Math.min(position, duration)) + " / " + time(duration));
        } else {
            mProgress.setVisibility(GONE);
            mTime.setVisibility(GONE);
        }
    }

    private static String time(long millis) {
        long seconds = Math.max(0, millis / 1000);
        return seconds >= 3600 ? String.format(Locale.getDefault(), "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
                : String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60);
    }

    private void setText(TextView view, String text) {
        if (!TextUtils.equals(view.getText(), text)) view.setText(text);
    }

    private LinearLayout panel() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(14), dp(15), dp(14), dp(15));
        layout.setBackground(shape(0xDD171E2B, 0xFF39445A, 12));
        return layout;
    }

    private TextView text(int size, int color, boolean bold) {
        TextView view = new TextView(getContext());
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setFocusable(false);
        view.setClickable(false);
        return view;
    }

    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(top);
        parent.addView(child, params);
    }

    private void hint(LinearLayout parent, String key, int label) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = text(15, Color.WHITE, true);
        badge.setGravity(Gravity.CENTER);
        badge.setText(key);
        badge.setBackground(shape(0xFF242C3C, 0xFF555555, 20));
        row.addView(badge, new LinearLayout.LayoutParams(dp(38), dp(36)));
        TextView caption = text(14, 0xFFE6E6E6, false);
        caption.setText(label);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        p.leftMargin = dp(9);
        row.addView(caption, p);
        add(parent, row, 10);
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
