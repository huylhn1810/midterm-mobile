package com.example.midterm_mobile.view;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

import com.example.midterm_mobile.model.StadiumZone;

/**
 * Draws static stadium architecture (bowl tiers, aisles, light towers, pitch,
 * and stand zone badges) using pre-allocated objects from StadiumMapPalette.
 */
final class StadiumArenaRenderer {

    private static final String[] TOWER_LABELS = {"D", "A", "B", "C"};
    private static final float[] BADGE_X = {300f, 580f, 300f, 20f};
    private static final float[] BADGE_Y = {24f, 260f, 496f, 260f};
    private static final float[] BADGE_ROT = {0f, 90f, 0f, -90f};
    private static final StadiumZone[] ZONES = StadiumZone.values();

    private final StadiumMapPalette palette;

    StadiumArenaRenderer(StadiumMapPalette palette) {
        this.palette = palette;
    }

    void drawBackground(Canvas canvas) {
        drawBowl(canvas);
        drawAisles(canvas);
        drawTowers(canvas);
        drawPitch(canvas);
    }

    void drawZoneBadges(Canvas canvas) {
        Paint fillPaint = palette.fillPaint;
        Paint strokePaint = palette.strokePaint;
        Paint textPaint = palette.textPaint;
        RectF tempRect = palette.tempRect;

        textPaint.setTextSize(11f);
        float textCenterOffset = -(textPaint.descent() + textPaint.ascent()) / 2f;
        strokePaint.setColor(palette.badgeStrokeColor);
        strokePaint.setStrokeWidth(1.5f);

        for (StadiumZone zone : ZONES) {
            int standIndex = zone.getStandIndex();
            String label = StadiumMapPalette.STATIC_BADGE_LABELS[standIndex];
            float pillWidth = palette.badgeWidths[standIndex];

            canvas.save();
            canvas.translate(BADGE_X[standIndex], BADGE_Y[standIndex]);
            if (BADGE_ROT[standIndex] != 0f) {
                canvas.rotate(BADGE_ROT[standIndex]);
            }

            tempRect.set(-pillWidth / 2f, -8f, pillWidth / 2f, 12f);
            fillPaint.setColor(palette.bowlShadowColor);
            canvas.drawRoundRect(tempRect, 10f, 10f, fillPaint);

            tempRect.set(-pillWidth / 2f, -10f, pillWidth / 2f, 10f);
            fillPaint.setColor(zone.getColorInt());
            canvas.drawRoundRect(tempRect, 10f, 10f, fillPaint);
            canvas.drawRoundRect(tempRect, 10f, 10f, strokePaint);

            textPaint.setColor(Color.WHITE);
            canvas.drawText(label, 0f, textCenterOffset, textPaint);
            canvas.restore();
        }
    }

    private void drawBowl(Canvas canvas) {
        Paint fillPaint = palette.fillPaint;
        Paint strokePaint = palette.strokePaint;
        RectF tempRect = palette.tempRect;

        tempRect.set(34f, 45f, 566f, 485f);
        fillPaint.setColor(palette.bowlShadowColor);
        canvas.drawRoundRect(tempRect, 104f, 104f, fillPaint);

        strokePaint.setColor(palette.bowlStrokeColor);
        strokePaint.setStrokeWidth(1.6f);
        for (int i = 0; i < palette.tierColors.length; i++) {
            float inset = i * 24f;
            float rad = Math.max(28f, 100f - i * 14f);
            tempRect.set(38f + inset, 40f + inset,
                    38f + inset + (524f - inset * 2f), 40f + inset + (440f - inset * 2f));
            fillPaint.setColor(palette.tierColors[i]);
            canvas.drawRoundRect(tempRect, rad, rad, fillPaint);
            canvas.drawRoundRect(tempRect, rad, rad, strokePaint);
        }

        tempRect.set(168f, 164f, 168f + 264f, 164f + 192f);
        fillPaint.setColor(palette.innerTrackFillColor);
        canvas.drawRoundRect(tempRect, 26f, 26f, fillPaint);
        strokePaint.setColor(palette.innerTrackStrokeColor);
        strokePaint.setStrokeWidth(1.5f);
        canvas.drawRoundRect(tempRect, 26f, 26f, strokePaint);
    }

    private void drawAisles(Canvas canvas) {
        Paint strokePaint = palette.strokePaint;
        strokePaint.setColor(palette.aisleStrokeColor);
        strokePaint.setStrokeWidth(12f);
        for (int k = 0; k < 4; k++) {
            double angle = Math.toRadians(-135.0 + k * 90.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            float ax = (float) (Math.signum(cos) * Math.sqrt(Math.abs(cos)));
            float ay = (float) (Math.signum(sin) * Math.sqrt(Math.abs(sin)));
            canvas.drawLine(300f + 148f * ax, 260f + 106f * ay,
                    300f + 264f * ax, 260f + 220f * ay, strokePaint);
        }
    }

    private void drawTowers(Canvas canvas) {
        Paint strokePaint = palette.strokePaint;
        Paint textPaint = palette.textPaint;
        textPaint.setTextSize(16f);
        float textCenterOffset = -(textPaint.descent() + textPaint.ascent()) / 2f;

        for (int i = 0; i < 4; i++) {
            float tx = StadiumMapPalette.TOWER_X[i];
            float ty = StadiumMapPalette.TOWER_Y[i];
            canvas.drawCircle(tx, ty, 25f, palette.towerPaints[i]);

            strokePaint.setColor(palette.towerStrokeColor);
            strokePaint.setStrokeWidth(2f);
            canvas.drawCircle(tx, ty, 25f, strokePaint);

            strokePaint.setColor(palette.towerInnerStrokeColor);
            strokePaint.setStrokeWidth(1.2f);
            canvas.drawCircle(tx, ty, 19f, strokePaint);

            textPaint.setColor(Color.WHITE);
            canvas.drawText(TOWER_LABELS[i], tx, ty + textCenterOffset, textPaint);
        }
    }

    private void drawPitch(Canvas canvas) {
        Paint fillPaint = palette.fillPaint;
        Paint strokePaint = palette.strokePaint;
        Paint textPaint = palette.textPaint;
        RectF tempRect = palette.tempRect;

        tempRect.set(191f, 186f, 404f, 334f);
        fillPaint.setColor(palette.turfStripeDarkColor);
        canvas.drawRoundRect(tempRect, 6f, 6f, fillPaint);

        float stripeHeight = 140f / 6f;
        for (int i = 0; i < 6; i++) {
            fillPaint.setColor(i % 2 == 0
                    ? palette.turfStripeLightColor
                    : palette.turfStripeDarkColor);
            float top = 190f + i * stripeHeight;
            canvas.drawRect(195f, top, 195f + 205f, top + stripeHeight + 0.5f, fillPaint);
        }

        strokePaint.setColor(palette.pitchLineColor);
        strokePaint.setStrokeWidth(1.5f);
        canvas.drawRect(203f, 198f, 392f, 322f, strokePaint);
        canvas.drawLine(297.5f, 198f, 297.5f, 322f, strokePaint);
        canvas.drawCircle(297.5f, 260f, 25f, strokePaint);

        fillPaint.setColor(palette.pitchLineColor);
        canvas.drawCircle(297.5f, 260f, 2.5f, fillPaint);

        // 18-yard penalty boxes and 6-yard goal boxes
        canvas.drawRect(203f, 230f, 228f, 290f, strokePaint);
        canvas.drawRect(367f, 230f, 392f, 290f, strokePaint);
        canvas.drawRect(203f, 245f, 212f, 275f, strokePaint);
        canvas.drawRect(383f, 245f, 392f, 275f, strokePaint);

        // Penalty spots, arcs, and corner arcs
        canvas.drawCircle(221f, 260f, 1.8f, fillPaint);
        canvas.drawCircle(374f, 260f, 1.8f, fillPaint);
        tempRect.set(207f, 246f, 235f, 274f);
        canvas.drawArc(tempRect, -60f, 120f, false, strokePaint);
        tempRect.set(360f, 246f, 388f, 274f);
        canvas.drawArc(tempRect, 120f, 120f, false, strokePaint);

        tempRect.set(197f, 192f, 209f, 204f);
        canvas.drawArc(tempRect, 0f, 90f, false, strokePaint);
        tempRect.set(386f, 192f, 398f, 204f);
        canvas.drawArc(tempRect, 90f, 90f, false, strokePaint);
        tempRect.set(386f, 316f, 398f, 328f);
        canvas.drawArc(tempRect, 180f, 90f, false, strokePaint);
        tempRect.set(197f, 316f, 209f, 328f);
        canvas.drawArc(tempRect, 270f, 90f, false, strokePaint);

        textPaint.setColor(palette.pitchWatermarkColor);
        textPaint.setTextSize(9.5f);
        canvas.drawText(palette.pitchLabel, 297.5f, 298f, textPaint);
    }
}
