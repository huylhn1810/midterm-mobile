package com.example.midterm_mobile.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import com.example.midterm_mobile.data.StadiumMockData;
import com.example.midterm_mobile.model.MapPosition;

/**
 * Coordinates smooth camera transitions (locate, button zoom, reset view)
 * and the temporary pulsing highlight ring around located seats.
 */
final class MapCameraAnimator {

    private final View hostView;
    private final MapViewport viewport;
    private final Runnable onViewportUpdated;
    private final DecelerateInterpolator cameraInterpolator = new DecelerateInterpolator(1.8f);

    private ValueAnimator resetAnimator;
    private ValueAnimator highlightAnimator;
    @Nullable
    private String highlightedId;
    private float highlightPulse = 0f;

    private final Runnable clearHighlight;

    MapCameraAnimator(View hostView, MapViewport viewport, Runnable onViewportUpdated) {
        this.hostView = hostView;
        this.viewport = viewport;
        this.onViewportUpdated = onViewportUpdated;
        this.clearHighlight = () -> {
            highlightedId = null;
            highlightPulse = 0f;
            hostView.invalidate();
        };
    }

    @Nullable
    String getHighlightedId() {
        return highlightedId;
    }

    float getHighlightPulse() {
        return highlightPulse;
    }

    void locatePosition(MapPosition position, float visibleRight, float visibleBottom) {
        if (position == null || hostView.getWidth() <= 0 || hostView.getHeight() <= 0) return;
        cancelViewportAnimation();
        float targetScale = Math.min(viewport.minScale * 5f,
                Math.max(viewport.scale, viewport.minScale * 3f));
        float visibleWidth = Math.max(1f, Math.min(hostView.getWidth(), visibleRight));
        float visibleHeight = Math.max(1f, Math.min(hostView.getHeight(), visibleBottom));

        float centerX = position.getX() + position.getWidth() / 2f;
        float centerY = position.getY() + position.getHeight() / 2f;
        float desiredX = visibleWidth / 2f - centerX * targetScale;
        float desiredY = visibleHeight / 2f - centerY * targetScale;

        // Clamp against the unobstructed rect so the seat clears portrait/landscape sheets.
        float contentW = StadiumMockData.WORLD_WIDTH * targetScale;
        float contentH = StadiumMockData.WORLD_HEIGHT * targetScale;
        float targetX = contentW <= visibleWidth ? (visibleWidth - contentW) / 2f
                : Math.max(visibleWidth - contentW, Math.min(0f, desiredX));
        float targetY = contentH <= visibleHeight ? (visibleHeight - contentH) / 2f
                : Math.max(visibleHeight - contentH, Math.min(0f, desiredY));

        animateViewportTo(targetScale, targetX, targetY, 320L, false);
        startHighlightPulse(position.getId());
    }

    void zoomBy(float factor) {
        if (hostView.getWidth() <= 0 || hostView.getHeight() <= 0) return;
        float focusX = hostView.getWidth() / 2f;
        float focusY = hostView.getHeight() / 2f;
        float worldFocusX = viewport.worldX(focusX);
        float worldFocusY = viewport.worldY(focusY);
        float targetScale = Math.max(viewport.minScale,
                Math.min(viewport.minScale * 5f, viewport.scale * factor));
        animateViewportTo(targetScale,
                viewport.clampOffsetX(focusX - worldFocusX * targetScale, targetScale),
                viewport.clampOffsetY(focusY - worldFocusY * targetScale, targetScale),
                180L, true);
    }

    void resetView() {
        if (hostView.getWidth() <= 0 || hostView.getHeight() <= 0) return;
        animateViewportTo(viewport.minScale, viewport.fitX(), viewport.fitY(), 280L, true);
    }

    void cancelViewportAnimation() {
        if (resetAnimator != null) {
            resetAnimator.cancel();
            resetAnimator = null;
        }
    }

    void cancelAll() {
        cancelViewportAnimation();
        cancelHighlight();
        hostView.removeCallbacks(clearHighlight);
    }

    private void animateViewportTo(float targetScale, float targetOffsetX, float targetOffsetY,
            long durationMs, boolean clampDuringAnimation) {
        cancelViewportAnimation();
        if (!ValueAnimator.areAnimatorsEnabled()) {
            viewport.scale = targetScale;
            viewport.offsetX = targetOffsetX;
            viewport.offsetY = targetOffsetY;
            if (clampDuringAnimation) viewport.clamp();
            onViewportUpdated.run();
            return;
        }
        final float startScale = viewport.scale;
        final float startX = viewport.offsetX;
        final float startY = viewport.offsetY;
        resetAnimator = ValueAnimator.ofFloat(0f, 1f);
        resetAnimator.setDuration(durationMs);
        resetAnimator.setInterpolator(cameraInterpolator);
        resetAnimator.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();
            viewport.scale = startScale + (targetScale - startScale) * t;
            viewport.offsetX = startX + (targetOffsetX - startX) * t;
            viewport.offsetY = startY + (targetOffsetY - startY) * t;
            if (clampDuringAnimation) viewport.clamp();
            onViewportUpdated.run();
        });
        resetAnimator.start();
    }

    private void startHighlightPulse(String positionId) {
        cancelHighlight();
        hostView.removeCallbacks(clearHighlight);
        highlightedId = positionId;
        highlightPulse = 0f;
        if (!ValueAnimator.areAnimatorsEnabled()) {
            hostView.postDelayed(clearHighlight, 1700L);
            hostView.invalidate();
            return;
        }
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(850L);
        animator.setRepeatCount(1);
        animator.setRepeatMode(ValueAnimator.RESTART);
        animator.addUpdateListener(animation -> {
            highlightPulse = (float) animation.getAnimatedValue();
            hostView.invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                highlightAnimator = null;
                if (!cancelled) {
                    highlightedId = null;
                    highlightPulse = 0f;
                    hostView.invalidate();
                }
            }
        });
        highlightAnimator = animator;
        animator.start();
    }

    private void cancelHighlight() {
        if (highlightAnimator != null) {
            highlightAnimator.cancel();
            highlightAnimator = null;
        }
        highlightPulse = 0f;
    }
}
