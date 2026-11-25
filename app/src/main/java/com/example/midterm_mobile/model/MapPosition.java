package com.example.midterm_mobile.model;

public final class MapPosition {

    private final String id;
    private final String shortNum;
    private final StadiumZone zone;
    private final float x;
    private final float y;
    private final float width;
    private final float height;
    private final PositionStatus baseStatus;
    private final long price;

    public MapPosition(
            String id,
            String shortNum,
            StadiumZone zone,
            float x,
            float y,
            float width,
            float height,
            PositionStatus baseStatus,
            long price
    ) {
        this.id = id;
        this.shortNum = shortNum;
        this.zone = zone;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.baseStatus = baseStatus;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public String getShortNum() {
        return shortNum;
    }

    public StadiumZone getZone() {
        return zone;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public PositionStatus getBaseStatus() {
        return baseStatus;
    }

    public long getPrice() {
        return price;
    }

    public boolean contains(float worldX, float worldY) {
        if (worldX < x || worldX > x + width || worldY < y || worldY > y + height) {
            return false;
        }
        // Match the rounded rectangle drawn by StadiumMapView, including corner gaps.
        float radius = Math.min(3f, Math.min(width, height) / 2f);
        float nearestX = Math.max(x + radius, Math.min(x + width - radius, worldX));
        float nearestY = Math.max(y + radius, Math.min(y + height - radius, worldY));
        float dx = worldX - nearestX, dy = worldY - nearestY;
        // Small tolerance for subtraction of fractional world coordinates at the border.
        return dx * dx + dy * dy <= radius * radius + 0.001f;
    }
}
