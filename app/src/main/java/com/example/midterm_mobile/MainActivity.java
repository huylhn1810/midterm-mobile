package com.example.midterm_mobile;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Button;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.state.MapUiState;
import java.text.NumberFormat;
import java.util.Locale;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.view.View;
import android.text.TextWatcher;
import android.text.Editable;
import com.example.midterm_mobile.state.MapFilter;
import com.example.midterm_mobile.model.StadiumZone;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.midterm_mobile.state.StadiumMapViewModel;
import com.example.midterm_mobile.view.StadiumMapView;

public class MainActivity extends AppCompatActivity {

    private StadiumMapViewModel viewModel;
    private StadiumMapView stadiumMapView;
    private TextView tvSheetSummary;
    private BottomSheetBehavior<View> sheetBehavior;
    private View selectionSheet;
    private LinearLayout selectionList;
    private final NumberFormat currency = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));

    private void setupSheet() {
        selectionSheet = findViewById(R.id.selection_sheet);
        selectionList = findViewById(R.id.selection_list);
        sheetBehavior = BottomSheetBehavior.from(selectionSheet);
        sheetBehavior.setSaveFlags(BottomSheetBehavior.SAVE_ALL);
        sheetBehavior.setFitToContents(true);
        sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        View root = findViewById(R.id.main);
        root.addOnLayoutChangeListener((v, left, top, right, bottom, ol, ot, or, ob) -> {
            int available = root.getHeight() - root.getPaddingTop() - root.getPaddingBottom();
            int height = Math.max(dp(64), (int) (available * 0.42f));
            if (selectionSheet.getLayoutParams().height != height) {
                selectionSheet.getLayoutParams().height = height;
                selectionSheet.requestLayout();
            }
        });
        tvSheetSummary.setOnClickListener(v -> sheetBehavior.setState(
                sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED
                        ? BottomSheetBehavior.STATE_COLLAPSED : BottomSheetBehavior.STATE_EXPANDED));
        sheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override public void onStateChanged(View sheet, int state) {
                tvSheetSummary.setContentDescription(tvSheetSummary.getText() + ", " + getString(
                        state == BottomSheetBehavior.STATE_EXPANDED ? R.string.collapse_selection : R.string.expand_selection));
            }
            @Override public void onSlide(View sheet, float offset) { }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void renderSelection(MapUiState state) {
        int count = state.getSelectedIds().size();
        tvSheetSummary.setText(getString(R.string.selection_summary, count,
                currency.format(state.getSelectedTotalPrice())));
        tvSheetSummary.setContentDescription(tvSheetSummary.getText() + ", " + getString(
                sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED
                        ? R.string.collapse_selection : R.string.expand_selection));
        selectionList.removeAllViews();
        if (count == 0) {
            TextView empty = new TextView(this);
            empty.setText(R.string.selection_empty);
            empty.setPadding(0, dp(12), 0, dp(12));
            selectionList.addView(empty);
            return;
        }
        for (MapPosition position : state.getPositions()) {
            if (!state.getSelectedIds().contains(position.getId())) continue;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            Button locate = new Button(this);
            locate.setAllCaps(false);
            locate.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            locate.setText(getString(R.string.selection_item, position.getId(), position.getZone().getLabel(),
                    currency.format(position.getPrice())) + (state.matches(position) ? "" : "\n" + getString(R.string.outside_filter)));
            locate.setContentDescription(locate.getText() + ", " + getString(R.string.locate_position));
            locate.setOnClickListener(v -> {
                int[] mapLocation = new int[2], sheetLocation = new int[2];
                stadiumMapView.getLocationInWindow(mapLocation);
                selectionSheet.getLocationInWindow(sheetLocation);
                stadiumMapView.locatePosition(position, sheetLocation[1] - mapLocation[1]);
            });
            row.addView(locate, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button remove = new Button(this);
            remove.setText(R.string.remove_selection);
            remove.setContentDescription(getString(R.string.remove_position, position.getId()));
            remove.setOnClickListener(v -> viewModel.removeSelection(position.getId()));
            row.addView(remove, new LinearLayout.LayoutParams(dp(72), LinearLayout.LayoutParams.WRAP_CONTENT));
            selectionList.addView(row);
        }
    }

    private EditText search;
    private Spinner zoneFilter, statusFilter;
    private String[] zoneLabels, statusLabels;
    private static final String[] STATUS_KEYS = {null, "FREE", "BOOKED", "LOCKED", MapFilter.SELECTED};

    private void setupFilters() {
        search = findViewById(R.id.search_positions);
        zoneFilter = findViewById(R.id.filter_zone);
        statusFilter = findViewById(R.id.filter_status);
        // ViewModel owns filter values, including after rotation.
        search.setSaveEnabled(false);
        zoneFilter.setSaveEnabled(false);
        statusFilter.setSaveEnabled(false);
        StadiumZone[] zones = StadiumZone.values();
        zoneLabels = new String[zones.length + 1];
        zoneLabels[0] = getString(R.string.all_zones);
        for (int i = 0; i < zones.length; i++) zoneLabels[i + 1] = zones[i].getLabel();
        statusLabels = new String[]{getString(R.string.all_statuses), getString(R.string.legend_free),
                getString(R.string.legend_booked), getString(R.string.legend_locked), getString(R.string.filter_selected)};
        setOptions(zoneFilter, zoneLabels);
        setOptions(statusFilter, statusLabels);
        MapFilter initial = viewModel.getUiState().getValue().getFilter();
        search.setText(initial.getQuery());
        zoneFilter.setSelection(initial.getZone() == null ? 0 : initial.getZone().ordinal() + 1);
        int statusIndex = 0;
        for (int i = 1; i < STATUS_KEYS.length; i++) {
            if (STATUS_KEYS[i].equals(initial.getStatusFilter())) statusIndex = i;
        }
        statusFilter.setSelection(statusIndex);
        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                publishFilter();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        };
        zoneFilter.setOnItemSelectedListener(listener);
        statusFilter.setOnItemSelectedListener(listener);
        search.setOnEditorActionListener((v, action, event) -> {
            if (action != android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
            ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(search.getWindowToken(), 0);
            search.clearFocus();
            return true;
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { publishFilter(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        findViewById(R.id.clear_filters).setOnClickListener(v -> {
            zoneFilter.setSelection(0);
            statusFilter.setSelection(0);
            search.setText("");
            publishFilter();
        });
    }

    private void setOptions(Spinner spinner, String[] labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void publishFilter() {
        int zone = zoneFilter.getSelectedItemPosition();
        viewModel.updateFilter(new MapFilter(search.getText().toString(),
                zone <= 0 ? null : StadiumZone.values()[zone - 1],
                STATUS_KEYS[Math.max(0, statusFilter.getSelectedItemPosition())]));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets keyboard = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right,
                    Math.max(systemBars.bottom, keyboard.bottom));
            return insets;
        });

        stadiumMapView = findViewById(R.id.stadium_map_view);
        tvSheetSummary = findViewById(R.id.tv_sheet_summary);

        viewModel = new ViewModelProvider(this).get(StadiumMapViewModel.class);
        setupFilters();
        setupSheet();
        stadiumMapView.setOnPositionClickListener(position -> {
            if (position.getBaseStatus() == com.example.midterm_mobile.model.PositionStatus.FREE) {
                viewModel.toggleSelection(position.getId());
            } else {
                android.widget.Toast.makeText(this, position.getId() + ": "
                        + (position.getBaseStatus() == com.example.midterm_mobile.model.PositionStatus.BOOKED
                        ? "Vị trí đã được đặt" : "Vị trí đang bị khóa"), android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.btn_zoom_in).setOnClickListener(v -> stadiumMapView.zoomBy(1.25f));
        findViewById(R.id.btn_zoom_out).setOnClickListener(v -> stadiumMapView.zoomBy(0.8f));
        findViewById(R.id.btn_reset_view).setOnClickListener(v -> stadiumMapView.resetView());
        viewModel.getUiState().observe(this, state -> {
            stadiumMapView.submitState(state);
            MapFilter filter = state.getFilter();
            int matches = state.getMatchCount();
            int statusIndex = 0;
            for (int i = 1; i < STATUS_KEYS.length; i++) {
                if (STATUS_KEYS[i].equals(filter.getStatusFilter())) statusIndex = i;
            }
            String conditions = getString(R.string.filter_results, matches,
                    zoneLabels[filter.getZone() == null ? 0 : filter.getZone().ordinal() + 1],
                    statusLabels[statusIndex], filter.getQuery().isEmpty()
                            ? getString(R.string.no_query) : "\"" + filter.getQuery() + "\"");
            ((TextView) findViewById(R.id.filter_summary)).setText(conditions + "\n"
                    + getString(matches == 0 ? R.string.no_matches : R.string.filter_selection_note));
            renderSelection(state);
        });
    }
}
