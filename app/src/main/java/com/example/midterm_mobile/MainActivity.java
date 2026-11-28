package com.example.midterm_mobile;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.model.StadiumZone;
import com.example.midterm_mobile.state.MapFilter;
import com.example.midterm_mobile.state.MapUiState;
import com.example.midterm_mobile.state.StadiumMapViewModel;
import com.example.midterm_mobile.view.StadiumMapView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class MainActivity extends AppCompatActivity {

    private static final StadiumZone[] ZONE_OPTIONS = {
            StadiumZone.ESTE,
            StadiumZone.SUR,
            StadiumZone.OESTE,
            StadiumZone.NORTE
    };

    private static final String[] STATUS_OPTIONS = {
            "FREE",
            MapFilter.SELECTED,
            "BOOKED",
            "LOCKED"
    };

    private StadiumMapViewModel viewModel;
    private StadiumMapView stadiumMapView;
    private View zoomControlsPill;
    private TextView tvLiveSummary;
    private TextView tvZoomBadge;

    private EditText searchPositions;
    private ImageButton btnClearQuery;
    private final Chip[] zoneChips = new Chip[ZONE_OPTIONS.length];
    private final Chip[] statusChips = new Chip[STATUS_OPTIONS.length];
    private View activeFilterBar;
    private TextView tvFilterCount;
    private View cardEmptyFilter;
    private boolean updatingFilterControls;

    private BottomSheetBehavior<View> sheetBehavior;
    private View selectionSheet;
    private View sheetHeader;
    private TextView tvSheetTitle;
    private TextView tvSheetSubtitle;
    private TextView tvSheetTotal;
    private ImageView ivSheetChevron;
    private View sheetListHeader;
    private LinearLayout selectionList;
    private LayoutInflater inflater;

    private final NumberFormat currency =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        inflater = LayoutInflater.from(this);

        applySystemBarsAppearance();
        setupInsets();

        stadiumMapView = findViewById(R.id.stadium_map_view);
        zoomControlsPill = findViewById(R.id.zoom_controls_pill);
        tvLiveSummary = findViewById(R.id.tv_live_summary);
        tvZoomBadge = findViewById(R.id.tv_zoom_badge);
        viewModel = new ViewModelProvider(this).get(StadiumMapViewModel.class);

        setupFilters();
        setupMapAndControls();
        setupSheet(savedInstanceState);

        viewModel.getUiState().observe(this, state -> {
            stadiumMapView.submitState(state);
            renderFilterState(state);
            renderSelection(state);
        });
    }

    private void applySystemBarsAppearance() {
        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        getWindow().setNavigationBarContrastEnforced(false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!isNight);
        controller.setAppearanceLightNavigationBars(!isNight);
    }

    private void setupInsets() {
        View windowRoot = findViewById(R.id.window_root);
        ViewCompat.setOnApplyWindowInsetsListener(windowRoot, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return insets;
        });
    }

    private void setupFilters() {
        searchPositions = findViewById(R.id.search_positions);
        btnClearQuery = findViewById(R.id.btn_clear_query);
        activeFilterBar = findViewById(R.id.active_filter_bar);
        tvFilterCount = findViewById(R.id.tv_filter_count);
        cardEmptyFilter = findViewById(R.id.card_empty_filter);

        zoneChips[0] = findViewById(R.id.chip_vip);
        zoneChips[1] = findViewById(R.id.chip_standing);
        zoneChips[2] = findViewById(R.id.chip_std_a);
        zoneChips[3] = findViewById(R.id.chip_std_b);

        statusChips[0] = findViewById(R.id.chip_free);
        statusChips[1] = findViewById(R.id.chip_selected);
        statusChips[2] = findViewById(R.id.chip_booked);
        statusChips[3] = findViewById(R.id.chip_locked);

        // StadiumMapViewModel owns filter state across configuration changes.
        searchPositions.setSaveEnabled(false);
        for (Chip chip : zoneChips) {
            chip.setSaveEnabled(false);
            chip.setChipIconVisible(!chip.isChecked());
        }
        for (Chip chip : statusChips) {
            chip.setSaveEnabled(false);
            chip.setChipIconVisible(!chip.isChecked());
        }

        for (Chip chip : zoneChips) {
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (updatingFilterControls) {
                    return;
                }
                if (isChecked) {
                    updatingFilterControls = true;
                    try {
                        for (Chip peer : zoneChips) {
                            if (peer != buttonView) {
                                peer.setChecked(false);
                            }
                            peer.setChipIconVisible(!peer.isChecked());
                        }
                    } finally {
                        updatingFilterControls = false;
                    }
                } else {
                    chip.setChipIconVisible(true);
                }
                publishFilter();
            });
        }

        for (Chip chip : statusChips) {
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (updatingFilterControls) {
                    return;
                }
                if (isChecked) {
                    updatingFilterControls = true;
                    try {
                        for (Chip peer : statusChips) {
                            if (peer != buttonView) {
                                peer.setChecked(false);
                            }
                            peer.setChipIconVisible(!peer.isChecked());
                        }
                    } finally {
                        updatingFilterControls = false;
                    }
                } else {
                    chip.setChipIconVisible(true);
                }
                publishFilter();
            });
        }

        searchPositions.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) {
                return false;
            }
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(searchPositions.getWindowToken(), 0);
            }
            searchPositions.clearFocus();
            return true;
        });

        searchPositions.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClearQuery.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                if (!updatingFilterControls) {
                    publishFilter();
                }
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        btnClearQuery.setOnClickListener(v -> {
            searchPositions.setText("");
            searchPositions.requestFocus();
        });

        findViewById(R.id.btn_clear_filters).setOnClickListener(v -> clearAllFilters());
        findViewById(R.id.btn_empty_clear_filters).setOnClickListener(v -> clearAllFilters());
    }

    private void clearAllFilters() {
        updatingFilterControls = true;
        try {
            searchPositions.setText("");
            btnClearQuery.setVisibility(View.GONE);
            for (Chip chip : zoneChips) {
                chip.setChecked(false);
                chip.setChipIconVisible(true);
            }
            for (Chip chip : statusChips) {
                chip.setChecked(false);
                chip.setChipIconVisible(true);
            }
        } finally {
            updatingFilterControls = false;
        }
        viewModel.updateFilter(MapFilter.EMPTY);
    }

    private void publishFilter() {
        StadiumZone selectedZone = null;
        for (int i = 0; i < zoneChips.length; i++) {
            if (zoneChips[i].isChecked()) {
                selectedZone = ZONE_OPTIONS[i];
                break;
            }
        }
        String selectedStatus = null;
        for (int i = 0; i < statusChips.length; i++) {
            if (statusChips[i].isChecked()) {
                selectedStatus = STATUS_OPTIONS[i];
                break;
            }
        }
        viewModel.updateFilter(new MapFilter(
                searchPositions.getText().toString(),
                selectedZone,
                selectedStatus));
    }

    private void renderFilterState(MapUiState state) {
        MapFilter filter = state.getFilter();
        updatingFilterControls = true;
        try {
            String currentText = searchPositions.getText().toString();
            if (!currentText.trim().equals(filter.getQuery())) {
                searchPositions.setText(filter.getQuery());
                searchPositions.setSelection(filter.getQuery().length());
            }
            btnClearQuery.setVisibility(
                    searchPositions.getText().length() > 0 ? View.VISIBLE : View.GONE);
            for (int i = 0; i < zoneChips.length; i++) {
                boolean checked = ZONE_OPTIONS[i] == filter.getZone();
                zoneChips[i].setChecked(checked);
                zoneChips[i].setChipIconVisible(!checked);
            }
            for (int i = 0; i < statusChips.length; i++) {
                boolean checked = Objects.equals(STATUS_OPTIONS[i], filter.getStatusFilter());
                statusChips[i].setChecked(checked);
                statusChips[i].setChipIconVisible(!checked);
            }
        } finally {
            updatingFilterControls = false;
        }

        if (filter.isEmpty()) {
            activeFilterBar.setVisibility(View.GONE);
        } else {
            activeFilterBar.setVisibility(View.VISIBLE);
            tvFilterCount.setText(getString(R.string.filter_active_count, state.getMatchCount()));
        }
        cardEmptyFilter.setVisibility(state.getMatchCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void setupMapAndControls() {
        tvZoomBadge.setText(getString(R.string.zoom_percent_format, 100));
        stadiumMapView.setOnZoomChangeListener(
                pct -> tvZoomBadge.setText(getString(R.string.zoom_percent_format, pct)));
        stadiumMapView.setOnPositionClickListener(position -> {
            if (position.getBaseStatus() == PositionStatus.FREE) {
                viewModel.toggleSelection(position.getId());
            } else {
                int msgRes = position.getBaseStatus() == PositionStatus.BOOKED
                        ? R.string.toast_seat_booked
                        : R.string.toast_seat_locked;
                Toast.makeText(this, getString(msgRes, position.getId()), Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.btn_zoom_in).setOnClickListener(v -> stadiumMapView.zoomBy(1.25f));
        findViewById(R.id.btn_zoom_out).setOnClickListener(v -> stadiumMapView.zoomBy(0.8f));
        findViewById(R.id.btn_reset_view).setOnClickListener(v -> stadiumMapView.resetView());
        findViewById(R.id.btn_legend_info).setOnClickListener(v -> showLegendDialog());
        findViewById(R.id.legend_strip).setOnClickListener(v -> showLegendDialog());
    }

    private void showLegendDialog() {
        View content = inflater.inflate(R.layout.dialog_legend, null);
        ((TextView) content.findViewById(R.id.tv_legend_price_este))
                .setText(currency.format(StadiumZone.ESTE.getPrice()));
        ((TextView) content.findViewById(R.id.tv_legend_price_sur))
                .setText(currency.format(StadiumZone.SUR.getPrice()));
        ((TextView) content.findViewById(R.id.tv_legend_price_oeste))
                .setText(currency.format(StadiumZone.OESTE.getPrice()));
        ((TextView) content.findViewById(R.id.tv_legend_price_norte))
                .setText(currency.format(StadiumZone.NORTE.getPrice()));

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.legend_title)
                .setView(content)
                .setPositiveButton(R.string.legend_dialog_close, null)
                .show();
    }

    private void setupSheet(Bundle savedInstanceState) {
        selectionSheet = findViewById(R.id.selection_sheet);
        sheetHeader = findViewById(R.id.sheet_header);
        tvSheetTitle = findViewById(R.id.tv_sheet_title);
        tvSheetSubtitle = findViewById(R.id.tv_sheet_subtitle);
        tvSheetTotal = findViewById(R.id.tv_sheet_total);
        ivSheetChevron = findViewById(R.id.iv_sheet_chevron);
        sheetListHeader = findViewById(R.id.sheet_list_header);
        selectionList = findViewById(R.id.selection_list);

        sheetBehavior = BottomSheetBehavior.from(selectionSheet);
        sheetBehavior.setSaveFlags(BottomSheetBehavior.SAVE_ALL);
        sheetBehavior.setFitToContents(true);
        sheetBehavior.setHideable(false);
        if (savedInstanceState == null) {
            sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        }

        View root = findViewById(R.id.main);
        root.addOnLayoutChangeListener((v, left, top, right, bottom, ol, ot, or, ob) ->
                updateSheetPeekAndMaxHeight(root));
        sheetHeader.addOnLayoutChangeListener((v, left, top, right, bottom, ol, ot, or, ob) ->
                updateSheetPeekAndMaxHeight(root));

        sheetHeader.setOnClickListener(v -> sheetBehavior.setState(
                sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED
                        ? BottomSheetBehavior.STATE_COLLAPSED
                        : BottomSheetBehavior.STATE_EXPANDED));

        findViewById(R.id.btn_clear_selection).setOnClickListener(v -> viewModel.clearSelection());

        sheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
                syncSheetHeaderSemantics(newState);
            }

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                float clamped = Math.max(0f, Math.min(1f, slideOffset));
                ivSheetChevron.setRotation(180f * clamped);
            }
        });

        selectionSheet.post(() -> syncSheetHeaderSemantics(sheetBehavior.getState()));
    }

    private void updateSheetPeekAndMaxHeight(View root) {
        int available = root.getHeight();
        if (available <= 0) {
            return;
        }
        int headerBottom = sheetHeader.getBottom();
        int peek = headerBottom > 0
                ? headerBottom
                : getResources().getDimensionPixelSize(R.dimen.sheet_peek_height);
        if (headerBottom > 0) {
            if (sheetBehavior.getPeekHeight() != peek) {
                sheetBehavior.setPeekHeight(peek);
            }
            View screenContent = findViewById(R.id.screen_content);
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
        boolean isLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int maxHeight;
        if (isLandscape) {
            int topClearance = zoomControlsPill.getBottom() > 0
                    ? zoomControlsPill.getBottom() + dp(8)
                    : dp(72);
            maxHeight = Math.max(peek,
                    Math.min(Math.round(available * 0.84f), available - topClearance));
        } else {
            maxHeight = Math.max(peek, Math.round(available * 0.46f));
        }
        if (sheetBehavior.getMaxHeight() != maxHeight) {
            sheetBehavior.setMaxHeight(maxHeight);
        }
    }

    private void syncSheetHeaderSemantics(int sheetState) {
        boolean expanded = sheetState == BottomSheetBehavior.STATE_EXPANDED;
        ivSheetChevron.setRotation(expanded ? 180f : 0f);
        String title = tvSheetTitle.getText().toString();
        String total = tvSheetTotal.getVisibility() == View.VISIBLE
                ? ", " + tvSheetTotal.getText()
                : "";
        sheetHeader.setContentDescription(title + total + ", " + getString(
                expanded ? R.string.collapse_selection : R.string.expand_selection));
    }

    private void renderSelection(MapUiState state) {
        List<MapPosition> selectedPositions = new ArrayList<>();
        int outsideFilterCount = 0;
        int freeTotal = 0;
        for (MapPosition position : state.getPositions()) {
            if (position.getBaseStatus() == PositionStatus.FREE) {
                freeTotal++;
            }
            if (state.getSelectedIds().contains(position.getId())) {
                selectedPositions.add(position);
                if (!state.matches(position)) {
                    outsideFilterCount++;
                }
            }
        }

        int count = selectedPositions.size();
        int remainingFree = Math.max(0, freeTotal - count);
        tvLiveSummary.setText(getString(R.string.live_free_count, remainingFree));

        if (count == 0) {
            tvSheetTitle.setText(R.string.sheet_empty_title);
            tvSheetSubtitle.setText(R.string.sheet_empty_subtitle);
            tvSheetSubtitle.setTextColor(ContextCompat.getColor(this, R.color.ink_secondary));
            tvSheetSubtitle.setVisibility(View.VISIBLE);
            tvSheetTotal.setVisibility(View.GONE);
            sheetListHeader.setVisibility(View.GONE);
        } else {
            tvSheetTitle.setText(getString(R.string.sheet_selected_title, count));
            StringBuilder preview = new StringBuilder();
            int previewCount = Math.min(3, count);
            for (int i = 0; i < previewCount; i++) {
                if (i > 0) {
                    preview.append(" · ");
                }
                preview.append(selectedPositions.get(i).getId());
            }
            String summary = count > 3
                    ? getString(R.string.sheet_summary_more, preview.toString(), count - 3)
                    : preview.toString();
            if (outsideFilterCount > 0) {
                summary = getString(R.string.sheet_outside_filter_count, outsideFilterCount)
                        + " · " + summary;
                tvSheetSubtitle.setTextColor(ContextCompat.getColor(this, R.color.warn_ink));
            } else {
                tvSheetSubtitle.setTextColor(ContextCompat.getColor(this, R.color.ink_secondary));
            }
            tvSheetSubtitle.setText(summary);
            tvSheetSubtitle.setVisibility(View.VISIBLE);
            tvSheetTotal.setText(currency.format(state.getSelectedTotalPrice()));
            tvSheetTotal.setVisibility(View.VISIBLE);
            sheetListHeader.setVisibility(View.VISIBLE);
        }
        syncSheetHeaderSemantics(sheetBehavior.getState());

        selectionList.removeAllViews();
        if (count == 0) {
            addEmptySelectionState();
            return;
        }
        for (MapPosition position : selectedPositions) {
            View itemView = inflater.inflate(R.layout.item_selected_seat, selectionList, false);
            View rowRoot = itemView.findViewById(R.id.item_row_root);
            View tierPill = itemView.findViewById(R.id.view_tier_pill);
            TextView tvId = itemView.findViewById(R.id.tv_item_id);
            TextView tvTier = itemView.findViewById(R.id.tv_item_tier);
            TextView tvMeta = itemView.findViewById(R.id.tv_item_meta);
            TextView tvOutside = itemView.findViewById(R.id.tv_item_outside_filter);
            ImageButton btnRemove = itemView.findViewById(R.id.btn_item_remove);

            bindZoneTierStyling(position.getZone(), tierPill, tvTier);
            tvId.setText(position.getId());
            String meta = getString(R.string.item_zone_price_format,
                    position.getZone().getKey(), currency.format(position.getPrice()));
            tvMeta.setText(meta);
            boolean outside = !state.matches(position);
            tvOutside.setVisibility(outside ? View.VISIBLE : View.GONE);

            rowRoot.setContentDescription(position.getId() + ", " + tvTier.getText() + ", "
                    + meta + ", " + getString(R.string.locate_position));
            rowRoot.setOnClickListener(v -> locateSelectedPosition(position));

            btnRemove.setContentDescription(getString(R.string.remove_position, position.getId()));
            btnRemove.setOnClickListener(v -> viewModel.removeSelection(position.getId()));

            selectionList.addView(itemView);
        }
    }

    private void addEmptySelectionState() {
        LinearLayout emptyBox = new LinearLayout(this);
        emptyBox.setOrientation(LinearLayout.VERTICAL);
        emptyBox.setGravity(Gravity.CENTER_HORIZONTAL);
        emptyBox.setPadding(dp(12), dp(20), dp(12), dp(16));

        ImageView icon = new ImageView(this);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(28), dp(28));
        icon.setLayoutParams(iconLp);
        icon.setImageResource(R.drawable.ic_stadium_mark);
        icon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.ink_muted)));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        emptyBox.addView(icon);

        TextView title = new TextView(this);
        title.setText(R.string.sheet_empty_list_title);
        title.setGravity(Gravity.CENTER);
        title.setTextSize(14f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.ink_primary));
        title.setPadding(0, dp(8), 0, dp(4));
        emptyBox.addView(title);

        TextView hint = new TextView(this);
        hint.setText(R.string.sheet_empty_list_hint);
        hint.setGravity(Gravity.CENTER);
        hint.setTextSize(12f);
        hint.setTextColor(ContextCompat.getColor(this, R.color.ink_muted));
        emptyBox.addView(hint);

        selectionList.addView(emptyBox);
    }

    private void bindZoneTierStyling(StadiumZone zone, View tierPill, TextView tvTier) {
        int labelRes;
        int accentRes;
        int bgRes;
        int inkRes;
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
                tierPill, ColorStateList.valueOf(ContextCompat.getColor(this, accentRes)));
        ViewCompat.setBackgroundTintList(
                tvTier, ColorStateList.valueOf(ContextCompat.getColor(this, bgRes)));
        tvTier.setTextColor(ContextCompat.getColor(this, inkRes));
    }

    private void locateSelectedPosition(MapPosition position) {
        int[] mapLocation = new int[2];
        int[] sheetLocation = new int[2];
        stadiumMapView.getLocationInWindow(mapLocation);
        selectionSheet.getLocationInWindow(sheetLocation);

        boolean isLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        float visibleRight = isLandscape
                ? Math.max(1f, sheetLocation[0] - mapLocation[0])
                : stadiumMapView.getWidth();
        float visibleBottom = isLandscape
                ? stadiumMapView.getHeight()
                : Math.max(1f, sheetLocation[1] - mapLocation[1]);
        stadiumMapView.locatePosition(position, visibleRight, visibleBottom);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
