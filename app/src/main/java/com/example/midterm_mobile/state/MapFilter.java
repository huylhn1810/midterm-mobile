package com.example.midterm_mobile.state;

import androidx.annotation.Nullable;

import com.example.midterm_mobile.model.StadiumZone;

public final class MapFilter {

    public static final MapFilter EMPTY = new MapFilter("", null, null);

    private final String query;
    @Nullable
    private final StadiumZone zone;
    @Nullable
    private final String statusFilter;

    public MapFilter(String query, @Nullable StadiumZone zone, @Nullable String statusFilter) {
        this.query = query == null ? "" : query;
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

    public boolean isEmpty() {
        return query.trim().isEmpty() && zone == null && (statusFilter == null || statusFilter.isEmpty());
    }
}
