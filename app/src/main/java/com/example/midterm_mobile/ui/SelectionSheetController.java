package com.example.midterm_mobile.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.midterm_mobile.R;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.state.MapUiState;
import com.example.midterm_mobile.state.StadiumMapViewModel;
import com.google.android.material.bottomsheet.BottomSheetBehavior;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Coordinates the expandable selection BottomSheet, adaptive portrait/landscape
 * peek & max heights, live free-seat counter, and bidirectional selection sync.
 */
public final class SelectionSheetController {

    private final Context context;
    private final StadiumMapViewModel viewModel;
    private final NumberFormat currency;
    private final Consumer<MapPosition> onLocatePosition;

    private final BottomSheetBehavior<View> sheetBehavior;
    private final View selectionSheet;
    private final View sheetHeader;
    private final TextView tvSheetTitle;
    private final TextView tvSheetSubtitle;
    private final TextView tvSheetTotal;
    private final ImageView ivSheetChevron;
    private final View sheetListHeader;
    private final LinearLayout selectionList;
    private final TextView tvLiveSummary;
    private final View zoomControlsPill;
    @Nullable
    private final View screenContent;

    public SelectionSheetController(AppCompatActivity activity, StadiumMapViewModel viewModel,
            NumberFormat currency, @Nullable Bundle savedInstanceState,
            Consumer<MapPosition> onLocatePosition) {
        this.context = activity;
        this.viewModel = viewModel;
        this.currency = currency;
        this.onLocatePosition = onLocatePosition;

        selectionSheet = activity.findViewById(R.id.selection_sheet);
        sheetHeader = activity.findViewById(R.id.sheet_header);
        tvSheetTitle = activity.findViewById(R.id.tv_sheet_title);
        tvSheetSubtitle = activity.findViewById(R.id.tv_sheet_subtitle);
        tvSheetTotal = activity.findViewById(R.id.tv_sheet_total);
        ivSheetChevron = activity.findViewById(R.id.iv_sheet_chevron);
        sheetListHeader = activity.findViewById(R.id.sheet_list_header);
        selectionList = activity.findViewById(R.id.selection_list);
        tvLiveSummary = activity.findViewById(R.id.tv_live_summary);
        zoomControlsPill = activity.findViewById(R.id.zoom_controls_pill);
        screenContent = activity.findViewById(R.id.screen_content);

        sheetBehavior = BottomSheetBehavior.from(selectionSheet);
        sheetBehavior.setSaveFlags(BottomSheetBehavior.SAVE_ALL);
        sheetBehavior.setFitToContents(true);
        sheetBehavior.setHideable(false);
        if (savedInstanceState == null) sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);

        View root = activity.findViewById(R.id.main);
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> updateSheetBounds(root));
        sheetHeader.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> updateSheetBounds(root));

        sheetHeader.setOnClickListener(v -> sheetBehavior.setState(
                sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED
                        ? BottomSheetBehavior.STATE_COLLAPSED
                        : BottomSheetBehavior.STATE_EXPANDED));
        activity.findViewById(R.id.btn_clear_selection).setOnClickListener(v -> viewModel.clearSelection());

        sheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
                syncSheetHeaderSemantics(newState);
            }

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                ivSheetChevron.setRotation(180f * Math.max(0f, Math.min(1f, slideOffset)));
            }
        });
        selectionSheet.post(() -> syncSheetHeaderSemantics(sheetBehavior.getState()));
    }

    public View getSheetView() { return selectionSheet; }

    private void updateSheetBounds(View root) {
        int available = root.getHeight();
        if (available <= 0) return;
        int headerBottom = sheetHeader.getBottom();
        int peek = headerBottom > 0 ? headerBottom
                : context.getResources().getDimensionPixelSize(R.dimen.sheet_peek_height);
        if (headerBottom > 0) {
            if (sheetBehavior.getPeekHeight() != peek) sheetBehavior.setPeekHeight(peek);
            if (screenContent != null
                    && screenContent.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams) screenContent.getLayoutParams();
                if (lp.bottomMargin != peek) {
                    lp.bottomMargin = peek;
                    screenContent.requestLayout();
                }
            }
        }
        boolean isLandscape = context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int maxHeight;
        if (isLandscape) {
            int topClearance = zoomControlsPill.getBottom() > 0
                    ? zoomControlsPill.getBottom() + StadiumUiHelper.dp(context, 8)
                    : StadiumUiHelper.dp(context, 72);
            maxHeight = Math.max(peek, Math.min(Math.round(available * 0.84f), available - topClearance));
        } else {
            maxHeight = Math.max(peek, Math.round(available * 0.46f));
        }
        if (sheetBehavior.getMaxHeight() != maxHeight) sheetBehavior.setMaxHeight(maxHeight);
    }

    private void syncSheetHeaderSemantics(int sheetState) {
        boolean expanded = sheetState == BottomSheetBehavior.STATE_EXPANDED;
        ivSheetChevron.setRotation(expanded ? 180f : 0f);
        String title = tvSheetTitle.getText().toString();
        String total = tvSheetTotal.getVisibility() == View.VISIBLE ? ", " + tvSheetTotal.getText() : "";
        sheetHeader.setContentDescription(title + total + ", " + context.getString(
                expanded ? R.string.collapse_selection : R.string.expand_selection));
    }

    public void render(MapUiState state) {
        List<MapPosition> selectedPositions = new ArrayList<>();
        int outsideFilterCount = 0;
        int freeTotal = 0;
        for (MapPosition position : state.getPositions()) {
            if (position.getBaseStatus() == PositionStatus.FREE) freeTotal++;
            if (state.getSelectedIds().contains(position.getId())) {
                selectedPositions.add(position);
                if (!state.matches(position)) outsideFilterCount++;
            }
        }

        int count = selectedPositions.size();
        tvLiveSummary.setText(context.getString(R.string.live_free_count, Math.max(0, freeTotal - count)));

        if (count == 0) {
            tvSheetTitle.setText(R.string.sheet_empty_title);
            tvSheetSubtitle.setText(R.string.sheet_empty_subtitle);
            tvSheetSubtitle.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
            tvSheetSubtitle.setVisibility(View.VISIBLE);
            tvSheetTotal.setVisibility(View.GONE);
            sheetListHeader.setVisibility(View.GONE);
        } else {
            tvSheetTitle.setText(context.getString(R.string.sheet_selected_title, count));
            tvSheetSubtitle.setText(StadiumUiHelper.buildSelectionSummary(
                    context, selectedPositions, outsideFilterCount));
            tvSheetSubtitle.setTextColor(ContextCompat.getColor(context,
                    outsideFilterCount > 0 ? R.color.warn_ink : R.color.ink_secondary));
            tvSheetSubtitle.setVisibility(View.VISIBLE);
            tvSheetTotal.setText(currency.format(state.getSelectedTotalPrice()));
            tvSheetTotal.setVisibility(View.VISIBLE);
            sheetListHeader.setVisibility(View.VISIBLE);
        }
        syncSheetHeaderSemantics(sheetBehavior.getState());
        StadiumUiHelper.populateSelectionList(context, selectionList, state, selectedPositions,
                currency, onLocatePosition, viewModel::removeSelection);
    }
}
