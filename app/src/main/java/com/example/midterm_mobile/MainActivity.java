package com.example.midterm_mobile;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.state.StadiumMapViewModel;
import com.example.midterm_mobile.ui.FilterPanelController;
import com.example.midterm_mobile.ui.SelectionSheetController;
import com.example.midterm_mobile.ui.StadiumUiHelper;
import com.example.midterm_mobile.view.StadiumMapView;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Entry point Activity wiring the stadium Canvas view, filter panel controller,
 * expandable selection sheet controller, and ViewModel state observation.
 */
public class MainActivity extends AppCompatActivity {

    private StadiumMapViewModel viewModel;
    private StadiumMapView stadiumMapView;
    private TextView tvZoomBadge;
    private FilterPanelController filterController;
    private SelectionSheetController sheetController;

    private final NumberFormat currency =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        applySystemBarsAppearance();
        setupInsets();

        stadiumMapView = findViewById(R.id.stadium_map_view);
        tvZoomBadge = findViewById(R.id.tv_zoom_badge);
        viewModel = new ViewModelProvider(this).get(StadiumMapViewModel.class);

        filterController = new FilterPanelController(this, viewModel);
        sheetController = new SelectionSheetController(
                this, viewModel, currency, savedInstanceState, this::locateSelectedPosition);
        setupMapAndControls();

        viewModel.getUiState().observe(this, state -> {
            stadiumMapView.submitState(state);
            filterController.render(state);
            sheetController.render(state);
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
        findViewById(R.id.btn_legend_info)
                .setOnClickListener(v -> StadiumUiHelper.showLegendDialog(this, currency));
        findViewById(R.id.legend_strip)
                .setOnClickListener(v -> StadiumUiHelper.showLegendDialog(this, currency));
    }

    private void locateSelectedPosition(MapPosition position) {
        int[] mapLocation = new int[2];
        int[] sheetLocation = new int[2];
        stadiumMapView.getLocationInWindow(mapLocation);
        sheetController.getSheetView().getLocationInWindow(sheetLocation);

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
}
