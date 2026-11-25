package com.example.midterm_mobile;

import android.os.Bundle;
import android.widget.TextView;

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
            int count = state.getSelectedIds().size();
            if (count == 0) {
                tvSheetSummary.setText(R.string.sheet_placeholder_empty);
            } else {
                tvSheetSummary.setText(count + " vị trí đang chọn");
            }
        });
    }
}
