package com.example.midterm_mobile.view;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

import androidx.annotation.Nullable;

import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.state.MapUiState;

import java.util.List;
import java.util.Set;

/**
 * Draws the 200 stadium seats on Canvas with visual state differentiation,
 * semantic-zoom numbering, filter dimming, and highlight rings, plus hit-testing.
 */
public final class StadiumSeatRenderer {

    private final StadiumMapPalette palette;

    StadiumSeatRenderer(StadiumMapPalette palette) {
        this.palette = palette;
    }

    @Nullable
    public static MapPosition findHitPosition(
            @Nullable MapUiState uiState,
            float worldX,
            float worldY
    ) {
        if (uiState == null) {
            return null;
        }
        List<MapPosition> positions = uiState.getPositions();
        for (int i = 0; i < positions.size(); i++) {
            MapPosition position = positions.get(i);
            if (uiState.matches(position) && position.contains(worldX, worldY)) {
                return position;
            }
        }
        return null;
    }

    void drawPositions(
            Canvas canvas,
            @Nullable MapUiState uiState,
            boolean showSeatNumbers,
            @Nullable String highlightedId,
            float highlightPulse
    ) {
        if (uiState == null) {
            return;
        }

        List<MapPosition> positions = uiState.getPositions();
        Set<String> selectedIds = uiState.getSelectedIds();
        Paint fillPaint = palette.fillPaint;
        Paint strokePaint = palette.strokePaint;
        Paint textPaint = palette.textPaint;
        RectF tempRect = palette.tempRect;
        RectF innerRect = palette.innerRect;

        for (int i = 0; i < positions.size(); i++) {
            MapPosition pos = positions.get(i);
            boolean isSelected = selectedIds.contains(pos.getId());
            PositionStatus status = pos.getBaseStatus();
            boolean matches = uiState.matches(pos);
            int alpha = matches ? 255 : 40;

            tempRect.set(pos.getX(), pos.getY(),
                    pos.getX() + pos.getWidth(), pos.getY() + pos.getHeight());

            if (isSelected && matches) {
                innerRect.set(tempRect);
                innerRect.inset(-1.8f, -1.8f);
                fillPaint.setColor(palette.seatSelectedGlowColor);
                canvas.drawRoundRect(innerRect, 4.5f, 4.5f, fillPaint);
            }

            applySeatPaint(status, isSelected);
            fillPaint.setAlpha(alpha);
            strokePaint.setAlpha(alpha);
            canvas.drawRoundRect(tempRect, 3f, 3f, fillPaint);
            canvas.drawRoundRect(tempRect, 3f, 3f, strokePaint);

            if (status == PositionStatus.FREE && !isSelected && matches) {
                innerRect.set(tempRect.left + 2.2f, tempRect.top + 1.6f,
                        tempRect.right - 2.2f, tempRect.top + 3.6f);
                fillPaint.setColor(palette.seatBackrestHighlightColor);
                canvas.drawRoundRect(innerRect, 1f, 1f, fillPaint);
            }

            drawSeatGlyph(canvas, pos, status, isSelected, showSeatNumbers, alpha);

            fillPaint.setAlpha(255);
            strokePaint.setAlpha(255);
            textPaint.setAlpha(255);

            if (pos.getId().equals(highlightedId)) {
                drawHighlightOverlay(canvas, highlightPulse);
            }
        }
    }

    private void applySeatPaint(PositionStatus status, boolean isSelected) {
        Paint fillPaint = palette.fillPaint;
        Paint strokePaint = palette.strokePaint;
        if (isSelected) {
            fillPaint.setColor(palette.seatSelectedFillColor);
            strokePaint.setColor(palette.seatSelectedStrokeColor);
            strokePaint.setStrokeWidth(2f);
        } else if (status == PositionStatus.BOOKED) {
            fillPaint.setColor(palette.seatBookedFillColor);
            strokePaint.setColor(palette.seatBookedStrokeColor);
            strokePaint.setStrokeWidth(1.4f);
        } else if (status == PositionStatus.LOCKED) {
            fillPaint.setColor(palette.seatLockedFillColor);
            strokePaint.setColor(palette.seatLockedStrokeColor);
            strokePaint.setStrokeWidth(1.4f);
        } else {
            fillPaint.setColor(palette.seatFreeFillColor);
            strokePaint.setColor(palette.seatFreeStrokeColor);
            strokePaint.setStrokeWidth(1.4f);
        }
    }

    private void drawSeatGlyph(
            Canvas canvas,
            MapPosition pos,
            PositionStatus status,
            boolean isSelected,
            boolean showSeatNumbers,
            int alpha
    ) {
        Paint textPaint = palette.textPaint;
        float centerX = pos.getX() + pos.getWidth() / 2f;
        float centerY = pos.getY() + pos.getHeight() / 2f;
        if (isSelected) {
            textPaint.setColor(palette.seatSelectedTextColor);
            textPaint.setTextSize(9.5f);
            textPaint.setAlpha(alpha);
            canvas.drawText("✓", centerX,
                    centerY - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint);
        } else if (status == PositionStatus.LOCKED) {
            textPaint.setColor(palette.seatLockedTextColor);
            textPaint.setTextSize(9.5f);
            textPaint.setAlpha(alpha);
            canvas.drawText("×", centerX,
                    centerY - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint);
        } else if (showSeatNumbers) {
            textPaint.setColor(status == PositionStatus.BOOKED
                    ? palette.seatBookedTextColor
                    : Color.WHITE);
            textPaint.setTextSize(6.2f);
            textPaint.setAlpha(alpha);
            canvas.drawText(pos.getShortNum(), centerX,
                    centerY - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint);
        }
    }

    private void drawHighlightOverlay(Canvas canvas, float highlightPulse) {
        Paint strokePaint = palette.strokePaint;
        RectF tempRect = palette.tempRect;
        RectF innerRect = palette.innerRect;

        strokePaint.setColor(StadiumMapPalette.HIGHLIGHT_RING_COLOR);
        strokePaint.setStrokeWidth(2.6f);
        innerRect.set(tempRect);
        innerRect.inset(-3f, -3f);
        canvas.drawRoundRect(innerRect, 5f, 5f, strokePaint);

        int pulseAlpha = Math.round((1f - highlightPulse) * 200f);
        if (pulseAlpha > 0) {
            strokePaint.setColor(StadiumMapPalette.HIGHLIGHT_RING_COLOR);
            strokePaint.setAlpha(pulseAlpha);
            strokePaint.setStrokeWidth(2f);
            float expand = 3f + highlightPulse * 7f;
            innerRect.set(tempRect);
            innerRect.inset(-expand, -expand);
            canvas.drawRoundRect(innerRect, 5f + highlightPulse * 3f,
                    5f + highlightPulse * 3f, strokePaint);
            strokePaint.setAlpha(255);
        }
    }
}
