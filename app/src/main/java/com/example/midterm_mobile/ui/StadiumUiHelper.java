package com.example.midterm_mobile.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.midterm_mobile.R;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.StadiumZone;
import com.example.midterm_mobile.state.MapUiState;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.List;
import java.util.function.Consumer;

/**
 * UI helpers for rendering the legend dialog, selection list rows, empty state,
 * summary formatting, zone tier pill styling, and density conversion.
 */
public final class StadiumUiHelper {

    private StadiumUiHelper() { }

    public static void showLegendDialog(Context context, NumberFormat currency) {
        View content = LayoutInflater.from(context).inflate(R.layout.dialog_legend, null);
        ((TextView) content.findViewById(R.id.tv_legend_price_este))
                .setText(currency.format(StadiumZone.ESTE.getPrice()));
        ((TextView) content.findViewById(R.id.tv_legend_price_sur))
                .setText(currency.format(StadiumZone.SUR.getPrice()));
        ((TextView) content.findViewById(R.id.tv_legend_price_oeste))
                .setText(currency.format(StadiumZone.OESTE.getPrice()));
        ((TextView) content.findViewById(R.id.tv_legend_price_norte))
                .setText(currency.format(StadiumZone.NORTE.getPrice()));

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.legend_title)
                .setView(content)
                .setPositiveButton(R.string.legend_dialog_close, null)
                .show();
    }

    public static String buildSelectionSummary(
            Context context,
            List<MapPosition> selectedPositions,
            int outsideFilterCount
    ) {
        int count = selectedPositions.size();
        StringBuilder preview = new StringBuilder();
        int previewCount = Math.min(3, count);
        for (int i = 0; i < previewCount; i++) {
            if (i > 0) preview.append(" · ");
            preview.append(selectedPositions.get(i).getId());
        }
        String summary = count > 3
                ? context.getString(R.string.sheet_summary_more, preview.toString(), count - 3)
                : preview.toString();
        if (outsideFilterCount > 0) {
            return context.getString(R.string.sheet_outside_filter_count, outsideFilterCount)
                    + " · " + summary;
        }
        return summary;
    }

    public static void populateSelectionList(
            Context context,
            LinearLayout container,
            MapUiState state,
            List<MapPosition> selectedPositions,
            NumberFormat currency,
            Consumer<MapPosition> onLocate,
            Consumer<String> onRemove
    ) {
        container.removeAllViews();
        if (selectedPositions.isEmpty()) {
            addEmptySelectionState(context, container);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(context);
        for (MapPosition position : selectedPositions) {
            View itemView = inflater.inflate(R.layout.item_selected_seat, container, false);
            View rowRoot = itemView.findViewById(R.id.item_row_root);
            View tierPill = itemView.findViewById(R.id.view_tier_pill);
            TextView tvId = itemView.findViewById(R.id.tv_item_id);
            TextView tvTier = itemView.findViewById(R.id.tv_item_tier);
            TextView tvMeta = itemView.findViewById(R.id.tv_item_meta);
            TextView tvOutside = itemView.findViewById(R.id.tv_item_outside_filter);
            ImageButton btnRemove = itemView.findViewById(R.id.btn_item_remove);

            bindZoneTierStyling(context, position.getZone(), tierPill, tvTier);
            tvId.setText(position.getId());
            String meta = context.getString(R.string.item_zone_price_format,
                    position.getZone().getKey(), currency.format(position.getPrice()));
            tvMeta.setText(meta);
            tvOutside.setVisibility(!state.matches(position) ? View.VISIBLE : View.GONE);

            rowRoot.setContentDescription(position.getId() + ", " + tvTier.getText() + ", "
                    + meta + ", " + context.getString(R.string.locate_position));
            rowRoot.setOnClickListener(v -> onLocate.accept(position));

            btnRemove.setContentDescription(context.getString(R.string.remove_position, position.getId()));
            btnRemove.setOnClickListener(v -> onRemove.accept(position.getId()));
            container.addView(itemView);
        }
    }

    private static void addEmptySelectionState(Context context, LinearLayout container) {
        LinearLayout emptyBox = new LinearLayout(context);
        emptyBox.setOrientation(LinearLayout.VERTICAL);
        emptyBox.setGravity(Gravity.CENTER_HORIZONTAL);
        emptyBox.setPadding(dp(context, 12), dp(context, 20), dp(context, 12), dp(context, 16));

        ImageView icon = new ImageView(context);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 28), dp(context, 28)));
        icon.setImageResource(R.drawable.ic_stadium_mark);
        icon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.ink_muted)));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        emptyBox.addView(icon);

        TextView title = new TextView(context);
        title.setText(R.string.sheet_empty_list_title);
        title.setGravity(Gravity.CENTER);
        title.setTextSize(14f);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(context, R.color.ink_primary));
        title.setPadding(0, dp(context, 8), 0, dp(context, 4));
        emptyBox.addView(title);

        TextView hint = new TextView(context);
        hint.setText(R.string.sheet_empty_list_hint);
        hint.setGravity(Gravity.CENTER);
        hint.setTextSize(12f);
        hint.setTextColor(ContextCompat.getColor(context, R.color.ink_muted));
        emptyBox.addView(hint);

        container.addView(emptyBox);
    }

    public static void bindZoneTierStyling(
            Context context, StadiumZone zone, View tierPill, TextView tvTier) {
        int labelRes, accentRes, bgRes, inkRes;
        switch (zone) {
            case ESTE:
                labelRes = R.string.chip_zone_vip;
                accentRes = R.color.zone_este;
                bgRes = R.color.zone_este_bg;
                inkRes = R.color.zone_este_ink;
                break;
            case SUR:
                labelRes = R.string.chip_zone_standing;
                accentRes = R.color.zone_sur;
                bgRes = R.color.zone_sur_bg;
                inkRes = R.color.zone_sur_ink;
                break;
            case OESTE:
                labelRes = R.string.chip_zone_std_a;
                accentRes = R.color.zone_oeste;
                bgRes = R.color.zone_oeste_bg;
                inkRes = R.color.zone_oeste_ink;
                break;
            case NORTE:
            default:
                labelRes = R.string.chip_zone_std_b;
                accentRes = R.color.zone_norte;
                bgRes = R.color.zone_norte_bg;
                inkRes = R.color.zone_norte_ink;
                break;
        }
        tvTier.setText(labelRes);
        ViewCompat.setBackgroundTintList(
                tierPill, ColorStateList.valueOf(ContextCompat.getColor(context, accentRes)));
        ViewCompat.setBackgroundTintList(
                tvTier, ColorStateList.valueOf(ContextCompat.getColor(context, bgRes)));
        tvTier.setTextColor(ContextCompat.getColor(context, inkRes));
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
