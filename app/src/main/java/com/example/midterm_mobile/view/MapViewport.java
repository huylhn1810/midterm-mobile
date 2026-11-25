package com.example.midterm_mobile.view;

/** screen = world * scale + offset. Independent of Android for coordinate tests. */
public final class MapViewport {
    public float scale = 1f;
    public float offsetX;
    public float offsetY;
    public float minScale = 1f;
    private float width, height, worldWidth, worldHeight;

    public void resize(float width, float height, float worldWidth, float worldHeight) {
        this.width = width;
        this.height = height;
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        minScale = Math.max(0.001f, Math.min(Math.max(1f, width - 18f) / worldWidth,
                Math.max(1f, height - 20f) / worldHeight));
        scale = minScale;
        clamp();
    }

    public float worldX(float screenX) { return (screenX - offsetX) / scale; }
    public float worldY(float screenY) { return (screenY - offsetY) / scale; }
    public float fitX() { return (width - worldWidth * minScale) / 2f; }
    public float fitY() { return (height - worldHeight * minScale) / 2f; }

    public void pan(float dx, float dy) {
        offsetX += dx;
        offsetY += dy;
        clamp();
    }

    public void zoom(float factor, float focusX, float focusY) {
        float x = worldX(focusX), y = worldY(focusY);
        scale = Math.max(minScale, Math.min(minScale * 5f, scale * factor));
        offsetX = focusX - x * scale;
        offsetY = focusY - y * scale;
        clamp();
    }

    public void clamp() {
        offsetX = bound(offsetX, width, worldWidth * scale);
        offsetY = bound(offsetY, height, worldHeight * scale);
    }

    private static float bound(float offset, float viewport, float content) {
        return content <= viewport ? (viewport - content) / 2f
                : Math.max(viewport - content, Math.min(0f, offset));
    }
}
