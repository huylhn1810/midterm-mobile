package com.example.midterm_mobile.view;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.Nullable;

import com.example.midterm_mobile.data.StadiumMockData;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.state.MapUiState;

import java.util.function.Consumer;

/**
 * Single Canvas custom View handling touch pan/zoom/tap interaction and
 * delegating stadium drawing and camera animations to helper objects.
 */
public class StadiumMapView extends View {

    public interface OnZoomChangeListener {
        void onZoomChanged(int zoomPercent);
    }

    private final MapViewport viewport = new MapViewport();
    private StadiumMapPalette palette;
    private StadiumArenaRenderer arenaRenderer;
    private StadiumSeatRenderer seatRenderer;
    private MapCameraAnimator cameraAnimator;
    private ScaleGestureDetector scaleDetector;

    private float downX, downY, lastX, lastY;
    private int touchSlop;
    private boolean moved, multiTouch;
    private Consumer<MapPosition> positionClickListener;
    @Nullable
    private OnZoomChangeListener zoomChangeListener;
    private int lastReportedZoomPercent = -1;
    @Nullable
    private MapUiState uiState;

    public StadiumMapView(Context context) { super(context); init(); }

    public StadiumMapView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(); }

    public StadiumMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setClickable(true);
        touchSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        palette = new StadiumMapPalette(getContext());
        arenaRenderer = new StadiumArenaRenderer(palette);
        seatRenderer = new StadiumSeatRenderer(palette);
        cameraAnimator = new MapCameraAnimator(this, viewport, () -> {
            notifyZoomChanged();
            invalidate();
        });
        scaleDetector = new ScaleGestureDetector(getContext(),
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    private float focusX, focusY;

                    @Override public boolean onScaleBegin(ScaleGestureDetector d) {
                        focusX = d.getFocusX();
                        focusY = d.getFocusY();
                        return true;
                    }

                    @Override public boolean onScale(ScaleGestureDetector d) {
                        viewport.zoom(d.getScaleFactor(), focusX, focusY);
                        viewport.pan(d.getFocusX() - focusX, d.getFocusY() - focusY);
                        focusX = d.getFocusX();
                        focusY = d.getFocusY();
                        notifyZoomChanged();
                        invalidate();
                        return true;
                    }
                });
    }

    public void setOnPositionClickListener(Consumer<MapPosition> listener) {
        positionClickListener = listener;
    }

    public void setOnZoomChangeListener(@Nullable OnZoomChangeListener listener) {
        zoomChangeListener = listener;
        lastReportedZoomPercent = -1;
        if (getWidth() > 0 && getHeight() > 0) notifyZoomChanged();
    }

    public void locatePosition(MapPosition position, float visibleBottom) {
        locatePosition(position, getWidth(), visibleBottom);
    }

    public void locatePosition(MapPosition position, float visibleRight, float visibleBottom) {
        cameraAnimator.locatePosition(position, visibleRight, visibleBottom);
    }

    public void zoomBy(float factor) { cameraAnimator.zoomBy(factor); }
    public void resetView() { cameraAnimator.resetView(); }

    public void submitState(@Nullable MapUiState state) {
        this.uiState = state;
        invalidate();
    }

    private void notifyZoomChanged() {
        int pct = viewport.zoomPercent();
        if (pct != lastReportedZoomPercent) {
            lastReportedZoomPercent = pct;
            if (zoomChangeListener != null) zoomChangeListener.onZoomChanged(pct);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cameraAnimator.cancelAll();
        super.onDetachedFromWindow();
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cameraAnimator.cancelViewportAnimation();
            downX = lastX = event.getX();
            downY = lastY = event.getY();
            moved = multiTouch = false;
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        if (event.getPointerCount() > 1) multiTouch = true;
        scaleDetector.onTouchEvent(event);
        if (action == MotionEvent.ACTION_MOVE && !multiTouch) {
            float x = event.getX(), y = event.getY();
            if (!moved && Math.hypot(x - downX, y - downY) > touchSlop) moved = true;
            if (moved) {
                viewport.pan(x - lastX, y - lastY);
                invalidate();
            }
            lastX = x;
            lastY = y;
        } else if (action == MotionEvent.ACTION_UP) {
            if (!moved && !multiTouch
                    && Math.hypot(event.getX() - downX, event.getY() - downY) <= touchSlop) {
                performClick();
                dispatchTapHit(event);
            }
            getParent().requestDisallowInterceptTouchEvent(false);
        } else if (action == MotionEvent.ACTION_CANCEL) {
            moved = true;
            getParent().requestDisallowInterceptTouchEvent(false);
        }
        return true;
    }

    private void dispatchTapHit(MotionEvent event) {
        if (uiState != null && positionClickListener != null) {
            MapPosition hit = StadiumSeatRenderer.findHitPosition(
                    uiState, viewport.worldX(event.getX()), viewport.worldY(event.getY()));
            if (hit != null) positionClickListener.accept(hit);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        cameraAnimator.cancelViewportAnimation();
        viewport.resize(w, h, StadiumMockData.WORLD_WIDTH, StadiumMockData.WORLD_HEIGHT);
        notifyZoomChanged();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() == 0 || getHeight() == 0) return;
        canvas.save();
        canvas.translate(viewport.offsetX, viewport.offsetY);
        canvas.scale(viewport.scale, viewport.scale);
        arenaRenderer.drawBackground(canvas);
        seatRenderer.drawPositions(canvas, uiState, viewport.scale >= viewport.minScale * 1.8f,
                cameraAnimator.getHighlightedId(), cameraAnimator.getHighlightPulse());
        arenaRenderer.drawZoneBadges(canvas);
        canvas.restore();
    }
}
