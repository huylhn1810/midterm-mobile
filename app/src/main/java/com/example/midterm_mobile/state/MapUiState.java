package com.example.midterm_mobile.state;

import com.example.midterm_mobile.model.MapPosition;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class MapUiState {

    private final List<MapPosition> positions;
    private final Set<String> selectedIds;
    private final MapFilter filter;

    public MapUiState(List<MapPosition> positions, Set<String> selectedIds, MapFilter filter) {
        this.positions = Collections.unmodifiableList(positions);
        this.selectedIds = Collections.unmodifiableSet(new LinkedHashSet<>(selectedIds));
        this.filter = filter == null ? MapFilter.EMPTY : filter;
    }

    public List<MapPosition> getPositions() {
        return positions;
    }

    public Set<String> getSelectedIds() {
        return selectedIds;
    }

    public MapFilter getFilter() {
        return filter;
    }

    public boolean matches(MapPosition position) {
        return filter.matches(position, selectedIds);
    }

    public int getMatchCount() {
        int count = 0;
        for (MapPosition position : positions) {
            if (matches(position)) count++;
        }
        return count;
    }

    public long getSelectedTotalPrice() {
        long total = 0L;
        for (MapPosition position : positions) {
            if (selectedIds.contains(position.getId())) {
                total += position.getPrice();
            }
        }
        return total;
    }
}
