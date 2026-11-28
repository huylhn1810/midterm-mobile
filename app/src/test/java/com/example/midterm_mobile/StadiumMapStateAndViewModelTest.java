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

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Unit tests for search/zone/status filtering and StadiumMapViewModel selection
 * state synchronization across filter changes, removals, and clear operations.
 */
public class StadiumMapStateAndViewModelTest {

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

        // Empty query result and clearing filters
        MapUiState noMatchState = new MapUiState(positions, selectedIds, new MapFilter("ZZZ-999", null, null));
        assertEquals(0, noMatchState.getMatchCount());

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

        // Remove single selection and clear all
        viewModel.removeSelection(freeEste.getId());
        MapUiState afterRemove = viewModel.getUiState().getValue();
        assertNotNull(afterRemove);
        assertEquals(1, afterRemove.getSelectedIds().size());
        assertFalse(afterRemove.getSelectedIds().contains(freeEste.getId()));
        assertTrue(afterRemove.getSelectedIds().contains(freeSur.getId()));
        assertEquals(freeSur.getPrice(), afterRemove.getSelectedTotalPrice());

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
