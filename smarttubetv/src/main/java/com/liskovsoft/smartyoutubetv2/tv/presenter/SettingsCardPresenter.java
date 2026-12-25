package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** Visual-only tiles: SettingsGridFragment retains all action and password checks. */
public class SettingsCardPresenter extends Presenter {
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        View tile = LayoutInflater.from(parent.getContext()).inflate(R.layout.settings_card, parent, false);
        return new ViewHolder(tile);
    }

    private int descriptionRes(int icon) {
        if (icon == R.drawable.settings_account) return R.string.deo_settings_desc_account;
        if (icon == R.drawable.settings_cast) return R.string.deo_settings_desc_cast;
        if (icon == R.drawable.settings_language) return R.string.deo_settings_desc_language;
        if (icon == R.drawable.settings_app) return R.string.deo_settings_desc_app;
        if (icon == R.drawable.settings_main_ui) return R.string.deo_settings_desc_main_ui;
        if (icon == R.drawable.settings_player) return R.string.deo_settings_desc_player;
        if (icon == R.drawable.settings_afr) return R.string.deo_settings_desc_afr;
        if (icon == R.drawable.settings_subtitles) return R.string.deo_settings_desc_subtitles;
        if (icon == R.drawable.settings_search) return R.string.deo_settings_desc_search;
        if (icon == R.drawable.settings_block) return R.string.deo_settings_desc_block;
        if (icon == R.drawable.settings_dearrow) return R.string.deo_settings_desc_dearrow;
        if (icon == R.drawable.settings_backup) return R.string.deo_settings_desc_backup;
        if (icon == R.drawable.settings_about) return R.string.deo_settings_desc_about;
        return 0;
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        SettingsItem settingsItem = (SettingsItem) item;
        View tile = viewHolder.view;
        TextView title = tile.findViewById(R.id.settings_title);
        ImageView icon = tile.findViewById(R.id.settings_image);
        title.setText(settingsItem.title);
        TextView description = tile.findViewById(R.id.deo_settings_description);
        int descriptionId = descriptionRes(settingsItem.imageResId);
        description.setText(descriptionId == 0 ? "" : tile.getContext().getString(descriptionId));
        description.setVisibility(descriptionId == 0 ? View.GONE : View.VISIBLE);
        tile.setContentDescription(descriptionId == 0 ? settingsItem.title : settingsItem.title + ", " + description.getText());
        icon.setImageDrawable(null);
        if (settingsItem.imageResId > 0) {
            Context context = tile.getContext();
            icon.setImageDrawable(ContextCompat.getDrawable(context, settingsItem.imageResId));
            icon.setVisibility(View.VISIBLE);
        } else {
            icon.setVisibility(View.INVISIBLE);
        }
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
        ImageView icon = viewHolder.view.findViewById(R.id.settings_image);
        icon.setImageDrawable(null);
        viewHolder.view.setContentDescription(null);
    }
}
