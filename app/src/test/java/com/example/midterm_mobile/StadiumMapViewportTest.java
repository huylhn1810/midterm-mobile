package com.example.midterm_mobile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.midterm_mobile.data.StadiumMockData;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.model.StadiumZone;
import com.example.midterm_mobile.state.MapFilter;
import com.example.midterm_mobile.state.MapUiState;
import com.example.midterm_mobile.view.MapViewport;
import com.example.midterm_mobile.view.StadiumSeatRenderer;

import org.junit.Test;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Unit tests for mock data integrity, MapViewport coordinate math & clamping,
 * and seat boundary / filter-aware hit-testing.
 */
public class StadiumMapViewportTest {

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

        float screenX = 620f;
        float screenY = 910f;
        float wx = viewport.worldX(screenX);
        float wy = viewport.worldY(screenY);
        assertEquals(screenX, wx * viewport.scale + viewport.offsetX, 1e-3f);
        assertEquals(screenY, wy * viewport.scale + viewport.offsetY, 1e-3f);

        float focusX = viewW / 2f;
        float focusY = viewH / 2f;
        float focalWorldXBefore = viewport.worldX(focusX);
        float focalWorldYBefore = viewport.worldY(focusY);

        viewport.zoom(2.5f, focusX, focusY);
        assertEquals(viewport.minScale * 2.5f, viewport.scale, 1e-4f);
        assertEquals(focalWorldXBefore, viewport.worldX(focusX), 1e-3f);
        assertEquals(focalWorldYBefore, viewport.worldY(focusY), 1e-3f);

        viewport.pan(50000f, 50000f);
        assertTrue(viewport.offsetX <= 0f);
        assertTrue(viewport.offsetY <= 0f);

        viewport.pan(-50000f, -50000f);
        float contentW = StadiumMockData.WORLD_WIDTH * viewport.scale;
        float contentH = StadiumMockData.WORLD_HEIGHT * viewport.scale;
        assertEquals(viewW - contentW, viewport.offsetX, 1e-3f);
        assertEquals(viewH - contentH, viewport.offsetY, 1e-3f);

        float postPanWorldX = viewport.worldX(345f);
        float postPanWorldY = viewport.worldY(789f);
        assertEquals(345f, postPanWorldX * viewport.scale + viewport.offsetX, 1e-3f);
        assertEquals(789f, postPanWorldY * viewport.scale + viewport.offsetY, 1e-3f);

        viewport.zoom(100f, focusX, focusY);
        assertEquals(viewport.minScale * 5f, viewport.scale, 1e-4f);

        viewport.zoom(0.01f, focusX, focusY);
        assertEquals(viewport.minScale, viewport.scale, 1e-4f);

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

        viewport.resize(1080f, 1200f, StadiumMockData.WORLD_WIDTH, StadiumMockData.WORLD_HEIGHT);
        assertEquals(viewport.minScale, viewport.scale, 1e-5f);
        assertEquals(100, viewport.zoomPercent());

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

        float centerScreenX = (target.getX() + target.getWidth() / 2f) * viewport.scale + viewport.offsetX;
        float centerScreenY = (target.getY() + target.getHeight() / 2f) * viewport.scale + viewport.offsetY;
        assertTrue(target.contains(viewport.worldX(centerScreenX), viewport.worldY(centerScreenY)));

        float leftEdgeScreenX = (target.getX() + 0.25f) * viewport.scale + viewport.offsetX;
        float rightEdgeScreenX = (target.getX() + target.getWidth() - 0.25f) * viewport.scale + viewport.offsetX;
        assertTrue(target.contains(viewport.worldX(leftEdgeScreenX), viewport.worldY(centerScreenY)));
        assertTrue(target.contains(viewport.worldX(rightEdgeScreenX), viewport.worldY(centerScreenY)));

        float cornerGapScreenX = (target.getX() + 0.2f) * viewport.scale + viewport.offsetX;
        float cornerGapScreenY = (target.getY() + 0.2f) * viewport.scale + viewport.offsetY;
        assertFalse(target.contains(viewport.worldX(cornerGapScreenX), viewport.worldY(cornerGapScreenY)));

        float outsideScreenX = (target.getX() - 0.5f) * viewport.scale + viewport.offsetX;
        assertFalse(target.contains(viewport.worldX(outsideScreenX), viewport.worldY(centerScreenY)));
    }

    @Test
    public void hitTesting_seatRendererIgnoresNonMatchingFilteredSeats() {
        List<MapPosition> positions = StadiumMockData.createPositions();
        MapPosition vipSeat = positions.get(0);
        float centerX = vipSeat.getX() + vipSeat.getWidth() / 2f;
        float centerY = vipSeat.getY() + vipSeat.getHeight() / 2f;

        MapUiState allState = new MapUiState(positions, Collections.emptySet(), MapFilter.EMPTY);
        MapPosition hitAll = StadiumSeatRenderer.findHitPosition(allState, centerX, centerY);
        assertNotNull(hitAll);
        assertEquals(vipSeat.getId(), hitAll.getId());

        MapUiState otherZoneState = new MapUiState(
                positions, Collections.emptySet(), new MapFilter("", StadiumZone.SUR, null));
        assertNull(StadiumSeatRenderer.findHitPosition(otherZoneState, centerX, centerY));
    }
}
