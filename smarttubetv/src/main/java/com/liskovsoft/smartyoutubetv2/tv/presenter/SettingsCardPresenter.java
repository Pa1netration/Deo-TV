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

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        SettingsItem settingsItem = (SettingsItem) item;
        View tile = viewHolder.view;
        TextView title = tile.findViewById(R.id.settings_title);
        ImageView icon = tile.findViewById(R.id.settings_image);
        title.setText(settingsItem.title);
        tile.setContentDescription(settingsItem.title);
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
