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
