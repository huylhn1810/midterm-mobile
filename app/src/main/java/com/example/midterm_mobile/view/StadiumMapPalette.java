package com.example.midterm_mobile.view;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import com.example.midterm_mobile.R;

/**
 * Holds Day/Night theme colors and pre-allocated Paint, Shader, and RectF
 * instances shared across canvas renderers so onDraw() performs zero allocations.
 */
final class StadiumMapPalette {

    static final int HIGHLIGHT_RING_COLOR = 0xFFF97316;

    private static final int[] LIGHT_TIER_COLORS = {
            0xFFCBD5E1, 0xFFD5DDE6, 0xFFE2E8F0, 0xFFEBEEF4, 0xFFF1F5F9
    };
    private static final int[] DARK_TIER_COLORS = {
            0xFF1E293B, 0xFF1A2436, 0xFF162032, 0xFF131C2E, 0xFF0F172A
    };

    static final float[] TOWER_X = {88f, 512f, 512f, 88f};
    static final float[] TOWER_Y = {80f, 80f, 440f, 440f};
    static final String[] STATIC_BADGE_LABELS = {
            "ESTE · VIP", "SUR · STANDING", "OESTE · STD A", "NORTE · STD B"
    };

    final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint[] towerPaints = new Paint[4];
    final RectF tempRect = new RectF();
    final RectF innerRect = new RectF();
    final float[] badgeWidths = new float[4];
    final String pitchLabel;

    final int[] tierColors;
    final int bowlShadowColor;
    final int bowlStrokeColor;
    final int aisleStrokeColor;
    final int innerTrackFillColor;
    final int innerTrackStrokeColor;
    final int turfStripeLightColor;
    final int turfStripeDarkColor;
    final int pitchLineColor;
    final int pitchWatermarkColor;
    final int seatFreeFillColor;
    final int seatFreeStrokeColor;
    final int seatBackrestHighlightColor;
    final int seatSelectedFillColor;
    final int seatSelectedStrokeColor;
    final int seatSelectedTextColor;
    final int seatSelectedGlowColor;
    final int seatBookedFillColor;
    final int seatBookedStrokeColor;
    final int seatBookedTextColor;
    final int seatLockedFillColor;
    final int seatLockedStrokeColor;
    final int seatLockedTextColor;
    final int towerStrokeColor;
    final int towerInnerStrokeColor;
    final int badgeStrokeColor;

    StadiumMapPalette(Context context) {
        pitchLabel = context.getString(R.string.pitch_canvas_label);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        boolean isNight = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (isNight) {
            tierColors = DARK_TIER_COLORS;
            bowlShadowColor = 0x55000000;
            bowlStrokeColor = 0xFF334155;
            aisleStrokeColor = 0xFF334155;
            innerTrackFillColor = 0xFF0B1220;
            innerTrackStrokeColor = 0xFF334155;
            turfStripeLightColor = 0xFF15803D;
            turfStripeDarkColor = 0xFF166534;
            pitchLineColor = 0xFFDCFCE7;
            pitchWatermarkColor = 0x52DCFCE7;
            seatFreeFillColor = 0xFF3B82F6;
            seatFreeStrokeColor = 0xFF60A5FA;
            seatBackrestHighlightColor = 0x35FFFFFF;
            seatSelectedFillColor = 0xFF10B981;
            seatSelectedStrokeColor = 0xFF34D399;
            seatSelectedTextColor = Color.WHITE;
            seatSelectedGlowColor = 0x4D10B981;
            seatBookedFillColor = 0xFF334155;
            seatBookedStrokeColor = 0xFF64748B;
            seatBookedTextColor = 0xFFCBD5E1;
            seatLockedFillColor = 0xFF1E293B;
            seatLockedStrokeColor = 0xFF64748B;
            seatLockedTextColor = 0xFF94A3B8;
            towerStrokeColor = 0xFF475569;
            towerInnerStrokeColor = 0x2E94A3B8;
            badgeStrokeColor = 0x55FFFFFF;
        } else {
            tierColors = LIGHT_TIER_COLORS;
            bowlShadowColor = 0x160F172A;
            bowlStrokeColor = 0xFFFFFFFF;
            aisleStrokeColor = 0xFFFFFFFF;
            innerTrackFillColor = 0xFFF8FAFC;
            innerTrackStrokeColor = 0xFFCBD5E1;
            turfStripeLightColor = 0xFF4ADE80;
            turfStripeDarkColor = 0xFF22C55E;
            pitchLineColor = 0xFFFFFFFF;
            pitchWatermarkColor = 0x59FFFFFF;
            seatFreeFillColor = 0xFF2563EB;
            seatFreeStrokeColor = 0xFF1D4ED8;
            seatBackrestHighlightColor = 0x45FFFFFF;
            seatSelectedFillColor = 0xFF10B981;
            seatSelectedStrokeColor = 0xFF047857;
            seatSelectedTextColor = Color.WHITE;
            seatSelectedGlowColor = 0x3810B981;
            seatBookedFillColor = 0xFFCBD5E1;
            seatBookedStrokeColor = 0xFF94A3B8;
            seatBookedTextColor = 0xFF475569;
            seatLockedFillColor = 0xFFF1F5F9;
            seatLockedStrokeColor = 0xFF94A3B8;
            seatLockedTextColor = 0xFF64748B;
            towerStrokeColor = 0xFFFFFFFF;
            towerInnerStrokeColor = 0x33FFFFFF;
            badgeStrokeColor = 0xCCFFFFFF;
        }

        initTowerShaders(isNight);
        measureZoneBadges();
    }

    private void initTowerShaders(boolean isNight) {
        int towerGradientStart = 0xFF334155;
        int towerGradientEnd = isNight ? 0xFF1E293B : 0xFF0F172A;
        for (int i = 0; i < 4; i++) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(
                    TOWER_X[i] - 6f,
                    TOWER_Y[i] - 6f,
                    26f,
                    towerGradientStart,
                    towerGradientEnd,
                    Shader.TileMode.CLAMP
            ));
            towerPaints[i] = p;
        }
    }

    private void measureZoneBadges() {
        textPaint.setTextSize(11f);
        for (int i = 0; i < STATIC_BADGE_LABELS.length; i++) {
            badgeWidths[i] = textPaint.measureText(STATIC_BADGE_LABELS[i]) + 20f;
        }
    }
}
