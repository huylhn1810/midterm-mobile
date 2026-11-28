package com.example.midterm_mobile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;

import com.example.midterm_mobile.data.StadiumMockData;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.model.StadiumZone;
import com.example.midterm_mobile.state.MapFilter;
import com.example.midterm_mobile.state.MapUiState;
import com.example.midterm_mobile.state.StadiumMapViewModel;
import com.example.midterm_mobile.view.MapViewport;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class StadiumMapUnitTest {

    @Before
    public void setUpExecutor() {
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override
            public void executeOnDiskIO(@NonNull Runnable runnable) {
                runnable.run();
            }

            @Override
            public void postToMainThread(@NonNull Runnable runnable) {
                runnable.run();
            }

            @Override
            public boolean isMainThread() {
                return true;
            }
        });
    }

    @After
    public void tearDownExecutor() {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @Test
    public void mockData_isDeterministicWith200UniquePositionsAllZonesAndStatuses() {
        List<MapPosition> first = StadiumMockData.createPositions();
        List<MapPosition> second = StadiumMockData.createPositions();

        assertEquals(200, first.size());
        assertEquals(200, second.size());

        Set<String> ids = new HashSet<>();
        Map<StadiumZone, Integer> zoneCounts = new EnumMap<>(StadiumZone.class);
        Set<PositionStatus> statuses = EnumSet.noneOf(PositionStatus.class);

        for (int i = 0; i < first.size(); i++) {
            MapPosition a = first.get(i);
            MapPosition b = second.get(i);

            assertEquals(a.getId(), b.getId());
            assertEquals(a.getX(), b.getX(), 1e-5f);
            assertEquals(a.getY(), b.getY(), 1e-5f);
            assertEquals(a.getZone(), b.getZone());
            assertEquals(a.getBaseStatus(), b.getBaseStatus());
            assertEquals(a.getPrice(), b.getPrice());

            assertTrue("Duplicate ID: " + a.getId(), ids.add(a.getId()));
            zoneCounts.put(a.getZone(), zoneCounts.getOrDefault(a.getZone(), 0) + 1);
            statuses.add(a.getBaseStatus());
        }

        assertEquals(200, ids.size());
        for (StadiumZone zone : StadiumZone.values()) {
            assertEquals(Integer.valueOf(50), zoneCounts.get(zone));
        }
        assertEquals(EnumSet.allOf(PositionStatus.class), statuses);
    }

    @Test
    public void viewport_roundTripFocalZoomInvarianceScaleBoundsAndPanClamp() {
        MapViewport viewport = new MapViewport();
        float viewW = 1080f;
        float viewH = 1920f;
        viewport.resize(viewW, viewH, StadiumMockData.WORLD_WIDTH, StadiumMockData.WORLD_HEIGHT);

        assertEquals(viewport.minScale, viewport.scale, 1e-5f);
        assertTrue(viewport.minScale > 0f);

        // Forward/inverse round-trip at initial scale
        float screenX = 620f;
        float screenY = 910f;
        float wx = viewport.worldX(screenX);
        float wy = viewport.worldY(screenY);
        assertEquals(screenX, wx * viewport.scale + viewport.offsetX, 1e-3f);
        assertEquals(screenY, wy * viewport.scale + viewport.offsetY, 1e-3f);

        // Zoom in at a focal point where clamping does not shift the focal point
        float focusX = viewW / 2f;
        float focusY = viewH / 2f;
        float focalWorldXBefore = viewport.worldX(focusX);
        float focalWorldYBefore = viewport.worldY(focusY);

        viewport.zoom(2.5f, focusX, focusY);
        assertEquals(viewport.minScale * 2.5f, viewport.scale, 1e-4f);
        assertEquals(focalWorldXBefore, viewport.worldX(focusX), 1e-3f);
        assertEquals(focalWorldYBefore, viewport.worldY(focusY), 1e-3f);

        // Pan clamping when zoomed in
        viewport.pan(50000f, 50000f);
        assertTrue(viewport.offsetX <= 0f);
        assertTrue(viewport.offsetY <= 0f);

        viewport.pan(-50000f, -50000f);
        float contentW = StadiumMockData.WORLD_WIDTH * viewport.scale;
        float contentH = StadiumMockData.WORLD_HEIGHT * viewport.scale;
        assertEquals(viewW - contentW, viewport.offsetX, 1e-3f);
        assertEquals(viewH - contentH, viewport.offsetY, 1e-3f);

        // Round-trip after pan and zoom
        float postPanWorldX = viewport.worldX(345f);
        float postPanWorldY = viewport.worldY(789f);
        assertEquals(345f, postPanWorldX * viewport.scale + viewport.offsetX, 1e-3f);
        assertEquals(789f, postPanWorldY * viewport.scale + viewport.offsetY, 1e-3f);

        // Max and min scale bounds
        viewport.zoom(100f, focusX, focusY);
        assertEquals(viewport.minScale * 5f, viewport.scale, 1e-4f);

        viewport.zoom(0.01f, focusX, focusY);
        assertEquals(viewport.minScale, viewport.scale, 1e-4f);

        // Pan clamping when content fits inside viewport at minScale
        viewport.pan(300f, -300f);
        assertEquals(viewport.fitX(), viewport.offsetX, 1e-3f);
        assertEquals(viewport.fitY(), viewport.offsetY, 1e-3f);
    }

    @Test
    public void viewport_resizePreservesZoomRatioWhenZoomedAndKeepsFitAtOverview() {
        MapViewport viewport = new MapViewport();
        viewport.resize(1080f, 1600f, StadiumMockData.WORLD_WIDTH, StadiumMockData.WORLD_HEIGHT);
        assertEquals(viewport.minScale, viewport.scale, 1e-5f);
        assertEquals(100, viewport.zoomPercent());

        // Subsequent resize at 1.0x keeps scale fitted to minScale
        viewport.resize(1080f, 1200f, StadiumMockData.WORLD_WIDTH, StadiumMockData.WORLD_HEIGHT);
        assertEquals(viewport.minScale, viewport.scale, 1e-5f);
        assertEquals(100, viewport.zoomPercent());

        // Zoom to 2.5x centered, then resize (e.g., IME or filter bar change)
        viewport.zoom(2.5f, 540f, 600f);
        assertEquals(250, viewport.zoomPercent());
        float worldCenterXBefore = viewport.worldX(540f);
        float worldCenterYBefore = viewport.worldY(600f);

        viewport.resize(1080f, 1000f, StadiumMockData.WORLD_WIDTH, StadiumMockData.WORLD_HEIGHT);
        assertEquals(250, viewport.zoomPercent());
        assertEquals(viewport.minScale * 2.5f, viewport.scale, 1e-4f);
        assertEquals(worldCenterXBefore, viewport.worldX(540f), 1e-2f);
        assertEquals(worldCenterYBefore, viewport.worldY(500f), 1e-2f);
    }

    @Test
    public void hitTesting_boundaryAccuracyAfterPanAndZoom() {
        List<MapPosition> positions = StadiumMockData.createPositions();
        MapPosition target = positions.get(0);

        MapViewport viewport = new MapViewport();
        viewport.resize(1080f, 1920f, StadiumMockData.WORLD_WIDTH, StadiumMockData.WORLD_HEIGHT);
        viewport.zoom(3f, 540f, 960f);
        viewport.pan(-45f, 30f);

        // Center point mapped through screen -> world
        float centerScreenX = (target.getX() + target.getWidth() / 2f) * viewport.scale + viewport.offsetX;
        float centerScreenY = (target.getY() + target.getHeight() / 2f) * viewport.scale + viewport.offsetY;
        assertTrue(target.contains(viewport.worldX(centerScreenX), viewport.worldY(centerScreenY)));

        // Boundary interior near middle of left & right edges
        float leftEdgeScreenX = (target.getX() + 0.25f) * viewport.scale + viewport.offsetX;
        float rightEdgeScreenX = (target.getX() + target.getWidth() - 0.25f) * viewport.scale + viewport.offsetX;
        assertTrue(target.contains(viewport.worldX(leftEdgeScreenX), viewport.worldY(centerScreenY)));
        assertTrue(target.contains(viewport.worldX(rightEdgeScreenX), viewport.worldY(centerScreenY)));

        // Outside rounded corner gap (radius = 3f)
        float cornerGapScreenX = (target.getX() + 0.2f) * viewport.scale + viewport.offsetX;
        float cornerGapScreenY = (target.getY() + 0.2f) * viewport.scale + viewport.offsetY;
        assertFalse(target.contains(viewport.worldX(cornerGapScreenX), viewport.worldY(cornerGapScreenY)));

        // Outside bounding box
        float outsideScreenX = (target.getX() - 0.5f) * viewport.scale + viewport.offsetX;
        assertFalse(target.contains(viewport.worldX(outsideScreenX), viewport.worldY(centerScreenY)));
    }

    @Test
    public void filter_searchZoneStatusSelectedCombinationsEmptyAndClear() {
        List<MapPosition> positions = StadiumMockData.createPositions();
        Set<String> selectedIds = Collections.singleton("VIP-01");

        // Case-insensitive trimmed search
        MapUiState searchState = new MapUiState(positions, selectedIds, new MapFilter("  vIp-01 ", null, null));
        assertEquals(1, searchState.getMatchCount());
        assertTrue(searchState.matches(findById(positions, "VIP-01")));

        // Zone + status AND combination
        MapUiState zoneStatusState = new MapUiState(
                positions, selectedIds, new MapFilter("", StadiumZone.ESTE, PositionStatus.FREE.name()));
        int esteFreeCount = 0;
        for (MapPosition pos : positions) {
            if (pos.getZone() == StadiumZone.ESTE && pos.getBaseStatus() == PositionStatus.FREE) {
                esteFreeCount++;
                assertTrue(zoneStatusState.matches(pos));
            } else {
                assertFalse(zoneStatusState.matches(pos));
            }
        }
        assertEquals(esteFreeCount, zoneStatusState.getMatchCount());
        assertTrue(esteFreeCount > 0);

        // SELECTED filter alone and combined with mismatched zone
        MapUiState selectedOnlyState = new MapUiState(
                positions, selectedIds, new MapFilter("", null, MapFilter.SELECTED));
        assertEquals(1, selectedOnlyState.getMatchCount());

        MapUiState selectedWrongZoneState = new MapUiState(
                positions, selectedIds, new MapFilter("", StadiumZone.SUR, MapFilter.SELECTED));
        assertEquals(0, selectedWrongZoneState.getMatchCount());

        // Empty query result
        MapUiState noMatchState = new MapUiState(positions, selectedIds, new MapFilter("ZZZ-999", null, null));
        assertEquals(0, noMatchState.getMatchCount());

        // Clear filter restores all 200 positions
        assertTrue(MapFilter.EMPTY.isEmpty());
        MapUiState clearedState = new MapUiState(positions, selectedIds, MapFilter.EMPTY);
        assertEquals(200, clearedState.getMatchCount());
    }

    @Test
    public void viewModel_toggleDeselectIgnoreNonFreeFilterPreservationRemoveAndClear() {
        StadiumMapViewModel viewModel = new StadiumMapViewModel();
        MapUiState initial = viewModel.getUiState().getValue();
        assertNotNull(initial);
        assertEquals(200, initial.getPositions().size());
        assertTrue(initial.getSelectedIds().isEmpty());

        MapPosition freeEste = findFirstByZoneAndStatus(initial.getPositions(), StadiumZone.ESTE, PositionStatus.FREE);
        MapPosition freeSur = findFirstByZoneAndStatus(initial.getPositions(), StadiumZone.SUR, PositionStatus.FREE);
        MapPosition bookedSeat = findFirstByStatus(initial.getPositions(), PositionStatus.BOOKED);
        MapPosition lockedSeat = findFirstByStatus(initial.getPositions(), PositionStatus.LOCKED);

        // Toggle select and deselect restores base status without mutating position
        viewModel.toggleSelection(freeEste.getId());
        MapUiState afterSelect = viewModel.getUiState().getValue();
        assertNotNull(afterSelect);
        assertTrue(afterSelect.getSelectedIds().contains(freeEste.getId()));
        assertEquals(freeEste.getPrice(), afterSelect.getSelectedTotalPrice());

        viewModel.toggleSelection(freeEste.getId());
        MapUiState afterDeselect = viewModel.getUiState().getValue();
        assertNotNull(afterDeselect);
        assertFalse(afterDeselect.getSelectedIds().contains(freeEste.getId()));
        assertEquals(0L, afterDeselect.getSelectedTotalPrice());
        assertEquals(PositionStatus.FREE, findById(afterDeselect.getPositions(), freeEste.getId()).getBaseStatus());

        // Ignore BOOKED and LOCKED seats
        viewModel.toggleSelection(bookedSeat.getId());
        viewModel.toggleSelection(lockedSeat.getId());
        MapUiState afterInvalid = viewModel.getUiState().getValue();
        assertNotNull(afterInvalid);
        assertTrue(afterInvalid.getSelectedIds().isEmpty());

        // Preserve selections and accurate total price when filters hide selected seats
        viewModel.toggleSelection(freeEste.getId());
        viewModel.toggleSelection(freeSur.getId());
        long expectedBothPrice = freeEste.getPrice() + freeSur.getPrice();

        viewModel.updateFilter(new MapFilter("NO-MATCH", null, null));
        MapUiState filteredOut = viewModel.getUiState().getValue();
        assertNotNull(filteredOut);
        assertEquals(0, filteredOut.getMatchCount());
        assertEquals(2, filteredOut.getSelectedIds().size());
        assertTrue(filteredOut.getSelectedIds().contains(freeEste.getId()));
        assertTrue(filteredOut.getSelectedIds().contains(freeSur.getId()));
        assertEquals(expectedBothPrice, filteredOut.getSelectedTotalPrice());

        // Remove single selection
        viewModel.removeSelection(freeEste.getId());
        MapUiState afterRemove = viewModel.getUiState().getValue();
        assertNotNull(afterRemove);
        assertEquals(1, afterRemove.getSelectedIds().size());
        assertFalse(afterRemove.getSelectedIds().contains(freeEste.getId()));
        assertTrue(afterRemove.getSelectedIds().contains(freeSur.getId()));
        assertEquals(freeSur.getPrice(), afterRemove.getSelectedTotalPrice());

        // Clear all selections
        viewModel.clearSelection();
        MapUiState afterClear = viewModel.getUiState().getValue();
        assertNotNull(afterClear);
        assertTrue(afterClear.getSelectedIds().isEmpty());
        assertEquals(0L, afterClear.getSelectedTotalPrice());
    }

    private static MapPosition findById(List<MapPosition> positions, String id) {
        for (MapPosition position : positions) {
            if (position.getId().equals(id)) {
                return position;
            }
        }
        throw new AssertionError("Missing position: " + id);
    }

    private static MapPosition findFirstByStatus(List<MapPosition> positions, PositionStatus status) {
        for (MapPosition position : positions) {
            if (position.getBaseStatus() == status) {
                return position;
            }
        }
        throw new AssertionError("Missing status: " + status);
    }

    private static MapPosition findFirstByZoneAndStatus(
            List<MapPosition> positions, StadiumZone zone, PositionStatus status) {
        for (MapPosition position : positions) {
            if (position.getZone() == zone && position.getBaseStatus() == status) {
                return position;
            }
        }
        throw new AssertionError("Missing zone/status: " + zone + "/" + status);
    }
}
