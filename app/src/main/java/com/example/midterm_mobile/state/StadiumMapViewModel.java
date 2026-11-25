package com.example.midterm_mobile.state;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.midterm_mobile.data.StadiumMockData;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class StadiumMapViewModel extends ViewModel {

    private final List<MapPosition> positions;
    private final Map<String, MapPosition> positionById;
    private final Set<String> selectedIds = new LinkedHashSet<>();
    private MapFilter currentFilter = MapFilter.EMPTY;

    private final MutableLiveData<MapUiState> uiState = new MutableLiveData<>();

    public StadiumMapViewModel() {
        this.positions = StadiumMockData.createPositions();
        this.positionById = new HashMap<>(positions.size());
        for (MapPosition position : positions) {
            positionById.put(position.getId(), position);
        }
        publishState();
    }

    public LiveData<MapUiState> getUiState() {
        return uiState;
    }

    public void toggleSelection(String id) {
        MapPosition position = positionById.get(id);
        if (position == null || position.getBaseStatus() != PositionStatus.FREE) {
            return;
        }
        if (selectedIds.contains(id)) {
            selectedIds.remove(id);
        } else {
            selectedIds.add(id);
        }
        publishState();
    }

    public void removeSelection(String id) {
        if (selectedIds.remove(id)) publishState();
    }

    public void clearSelection() {
        if (selectedIds.isEmpty()) {
            return;
        }
        selectedIds.clear();
        publishState();
    }

    public void updateFilter(MapFilter filter) {
        MapFilter next = filter == null ? MapFilter.EMPTY : filter;
        if (currentFilter.getQuery().equals(next.getQuery())
                && currentFilter.getZone() == next.getZone()
                && java.util.Objects.equals(currentFilter.getStatusFilter(), next.getStatusFilter())) {
            return;
        }
        this.currentFilter = next;
        publishState();
    }

    private void publishState() {
        uiState.setValue(new MapUiState(positions, selectedIds, currentFilter));
    }
}
