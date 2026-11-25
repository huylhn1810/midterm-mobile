package com.example.midterm_mobile.state;

import androidx.annotation.Nullable;

import com.example.midterm_mobile.model.StadiumZone;
import com.example.midterm_mobile.model.MapPosition;
import java.util.Set;

public final class MapFilter {

    public static final String SELECTED = "SELECTED";
    public static final MapFilter EMPTY = new MapFilter("", null, null);

    private final String query;
    @Nullable
    private final StadiumZone zone;
    @Nullable
    private final String statusFilter;

    public MapFilter(String query, @Nullable StadiumZone zone, @Nullable String statusFilter) {
        this.query = query == null ? "" : query.trim();
        this.zone = zone;
        this.statusFilter = statusFilter;
    }

    public String getQuery() {
        return query;
    }

    @Nullable
    public StadiumZone getZone() {
        return zone;
    }

    @Nullable
    public String getStatusFilter() {
        return statusFilter;
    }

    public boolean matches(MapPosition position, Set<String> selectedIds) {
        if (zone != null && position.getZone() != zone) return false;
        boolean queryMatches = query.isEmpty();
        String id = position.getId();
        for (int i = 0; !queryMatches && i <= id.length() - query.length(); i++) {
            queryMatches = id.regionMatches(true, i, query, 0, query.length());
        }
        if (!queryMatches) return false;
        if (statusFilter == null || statusFilter.isEmpty()) return true;
        if (SELECTED.equals(statusFilter)) return selectedIds.contains(position.getId());
        return position.getBaseStatus().name().equals(statusFilter);
    }

    public boolean isEmpty() {
        return query.trim().isEmpty() && zone == null && (statusFilter == null || statusFilter.isEmpty());
    }
}
