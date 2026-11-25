package com.example.midterm_mobile;

import android.os.Bundle;
import android.widget.TextView;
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
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        stadiumMapView = findViewById(R.id.stadium_map_view);
        tvSheetSummary = findViewById(R.id.tv_sheet_summary);

        viewModel = new ViewModelProvider(this).get(StadiumMapViewModel.class);
        setupFilters();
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
            int count = state.getSelectedIds().size();
            if (count == 0) {
                tvSheetSummary.setText(R.string.sheet_placeholder_empty);
            } else {
                tvSheetSummary.setText(count + " vị trí đang chọn");
            }
        });
    }
}
