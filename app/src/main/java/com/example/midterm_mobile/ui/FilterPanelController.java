package com.example.midterm_mobile.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.midterm_mobile.R;
import com.example.midterm_mobile.model.StadiumZone;
import com.example.midterm_mobile.state.MapFilter;
import com.example.midterm_mobile.state.MapUiState;
import com.example.midterm_mobile.state.StadiumMapViewModel;
import com.google.android.material.chip.Chip;

import java.util.Objects;

/**
 * Manages the search input, mutually-exclusive zone and status filter chips,
 * active filter banner, and empty-results overlay, synced with StadiumMapViewModel.
 */
public final class FilterPanelController {

    private static final StadiumZone[] ZONE_OPTIONS = {
            StadiumZone.ESTE, StadiumZone.SUR, StadiumZone.OESTE, StadiumZone.NORTE
    };
    private static final String[] STATUS_OPTIONS = {
            "FREE", MapFilter.SELECTED, "BOOKED", "LOCKED"
    };

    private final Context context;
    private final StadiumMapViewModel viewModel;
    private final EditText searchPositions;
    private final ImageButton btnClearQuery;
    private final Chip[] zoneChips = new Chip[ZONE_OPTIONS.length];
    private final Chip[] statusChips = new Chip[STATUS_OPTIONS.length];
    private final View activeFilterBar;
    private final TextView tvFilterCount;
    private final View cardEmptyFilter;
    private boolean updatingFilterControls;

    public FilterPanelController(AppCompatActivity activity, StadiumMapViewModel viewModel) {
        this.context = activity;
        this.viewModel = viewModel;

        searchPositions = activity.findViewById(R.id.search_positions);
        btnClearQuery = activity.findViewById(R.id.btn_clear_query);
        activeFilterBar = activity.findViewById(R.id.active_filter_bar);
        tvFilterCount = activity.findViewById(R.id.tv_filter_count);
        cardEmptyFilter = activity.findViewById(R.id.card_empty_filter);

        zoneChips[0] = activity.findViewById(R.id.chip_vip);
        zoneChips[1] = activity.findViewById(R.id.chip_standing);
        zoneChips[2] = activity.findViewById(R.id.chip_std_a);
        zoneChips[3] = activity.findViewById(R.id.chip_std_b);

        statusChips[0] = activity.findViewById(R.id.chip_free);
        statusChips[1] = activity.findViewById(R.id.chip_selected);
        statusChips[2] = activity.findViewById(R.id.chip_booked);
        statusChips[3] = activity.findViewById(R.id.chip_locked);

        // StadiumMapViewModel owns filter state across configuration changes.
        searchPositions.setSaveEnabled(false);
        bindChipGroup(zoneChips);
        bindChipGroup(statusChips);
        bindSearchInput();

        activity.findViewById(R.id.btn_clear_filters).setOnClickListener(v -> clearAllFilters());
        activity.findViewById(R.id.btn_empty_clear_filters).setOnClickListener(v -> clearAllFilters());
    }

    private void bindChipGroup(Chip[] chips) {
        for (Chip chip : chips) {
            chip.setSaveEnabled(false);
            chip.setChipIconVisible(!chip.isChecked());
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (updatingFilterControls) return;
                if (isChecked) {
                    updatingFilterControls = true;
                    try {
                        for (Chip peer : chips) {
                            if (peer != buttonView) peer.setChecked(false);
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
    }

    private void bindSearchInput() {
        searchPositions.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) return false;
            InputMethodManager imm = (InputMethodManager)
                    context.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(searchPositions.getWindowToken(), 0);
            searchPositions.clearFocus();
            return true;
        });

        searchPositions.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void afterTextChanged(Editable s) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClearQuery.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                if (!updatingFilterControls) publishFilter();
            }
        });

        btnClearQuery.setOnClickListener(v -> {
            searchPositions.setText("");
            searchPositions.requestFocus();
        });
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
                searchPositions.getText().toString(), selectedZone, selectedStatus));
    }

    public void render(MapUiState state) {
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

        activeFilterBar.setVisibility(filter.isEmpty() ? View.GONE : View.VISIBLE);
        if (!filter.isEmpty()) {
            tvFilterCount.setText(context.getString(R.string.filter_active_count, state.getMatchCount()));
        }
        cardEmptyFilter.setVisibility(state.getMatchCount() == 0 ? View.VISIBLE : View.GONE);
    }
}
