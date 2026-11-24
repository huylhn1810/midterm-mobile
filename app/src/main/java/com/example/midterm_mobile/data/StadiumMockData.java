package com.example.midterm_mobile.data;

import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.model.StadiumZone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

// Deterministic mock data for 200 positions in a 600x520 world space
public final class StadiumMockData {

    public static final float WORLD_WIDTH = 600f;
    public static final float WORLD_HEIGHT = 520f;
    public static final float POSITION_WIDTH = 15f;
    public static final float POSITION_HEIGHT = 13f;

    private static final int ROWS_PER_ZONE = 5;
    private static final int COLS_PER_ROW = 10;
    private static final int CURVE_STEPS = 400;

    private StadiumMockData() {
    }

    public static List<MapPosition> createPositions() {
        List<MapPosition> positions = new ArrayList<>(StadiumZone.values().length * ROWS_PER_ZONE * COLS_PER_ROW);

        for (StadiumZone zone : StadiumZone.values()) {
            int k = zone.getStandIndex();
            for (int r = 0; r < ROWS_PER_ZONE; r++) {
                double[] xs = new double[CURVE_STEPS + 1];
                double[] ys = new double[CURVE_STEPS + 1];
                double[] dists = new double[CURVE_STEPS + 1];
                double totalDistance = 0.0;

                for (int step = 0; step <= CURVE_STEPS; step++) {
                    double angle = (-135.0 + k * 90.0 + step * 90.0 / CURVE_STEPS) * Math.PI / 180.0;
                    double cx = Math.cos(angle);
                    double sy = Math.sin(angle);
                    double px = 300.0 + (155.0 + r * 23.0) * Math.signum(cx) * Math.sqrt(Math.abs(cx));
                    double py = 260.0 + (115.0 + r * 22.0) * Math.signum(sy) * Math.sqrt(Math.abs(sy));
                    if (step > 0) {
                        totalDistance += Math.hypot(px - xs[step - 1], py - ys[step - 1]);
                    }
                    xs[step] = px;
                    ys[step] = py;
                    dists[step] = totalDistance;
                }

                for (int c = 0; c < COLS_PER_ROW; c++) {
                    double target = totalDistance * (0.065 + c * 0.87 / 9.0);
                    int idx = findPointIndex(dists, target);
                    float x = (float) (xs[idx] - POSITION_WIDTH / 2.0);
                    float y = (float) (ys[idx] - POSITION_HEIGHT / 2.0);

                    int n = r * COLS_PER_ROW + c;
                    String shortNum = String.format(Locale.US, "%02d", n + 1);
                    String id = zone.getPrefix() + "-" + shortNum;
                    PositionStatus status = n % 11 == 7
                            ? PositionStatus.LOCKED
                            : (n % 4 == 3 ? PositionStatus.BOOKED : PositionStatus.FREE);

                    positions.add(new MapPosition(
                            id,
                            shortNum,
                            zone,
                            x,
                            y,
                            POSITION_WIDTH,
                            POSITION_HEIGHT,
                            status,
                            zone.getPrice()
                    ));
                }
            }
        }

        return Collections.unmodifiableList(positions);
    }

    private static int findPointIndex(double[] dists, double target) {
        for (int i = 0; i < dists.length; i++) {
            if (dists[i] >= target) {
                return i;
            }
        }
        return dists.length - 1;
    }
}
