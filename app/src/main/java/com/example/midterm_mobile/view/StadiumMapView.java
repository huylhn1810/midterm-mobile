package com.example.midterm_mobile.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.Nullable;

import com.example.midterm_mobile.data.StadiumMockData;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.model.StadiumZone;
import com.example.midterm_mobile.state.MapUiState;

import java.util.List;
import java.util.Set;

// Renders the stadium and 200 positions on a single Canvas, reusing Paint and RectF objects
public class StadiumMapView extends View {

    private static final int[] LIGHT_TIER_COLORS = {
            0xFFCBD5E1, 0xFFD5DDE6, 0xFFE2E8F0, 0xFFEBEEF4, 0xFFF1F5F9
    };
    private static final int[] DARK_TIER_COLORS = {
            0xFF1E293B, 0xFF1A2436, 0xFF162032, 0xFF131C2E, 0xFF0F172A
    };

    private static final int HIGHLIGHT_RING_COLOR = 0xFFF97316;

    private static final float[] TOWER_X = {88f, 512f, 512f, 88f};
    private static final float[] TOWER_Y = {80f, 80f, 440f, 440f};

    private static final float[] BADGE_X = {300f, 580f, 300f, 20f};
    private static final float[] BADGE_Y = {24f, 260f, 496f, 260f};
    private static final float[] BADGE_ROT = {0f, 90f, 0f, -90f};
    private static final String[] STATIC_BADGE_LABELS = {
            "ESTE · VIP", "SUR · STANDING", "OESTE · STD A", "NORTE · STD B"
    };

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint[] towerPaints = new Paint[4];
    private final RectF tempRect = new RectF();
    private static final StadiumZone[] ZONES = StadiumZone.values();
    private final float[] badgeWidths = new float[4];

    private int[] tierColors;
    private int bowlStrokeColor;
    private int aisleStrokeColor;
    private int innerTrackFillColor;
    private int innerTrackStrokeColor;
    private int turfStripeLightColor;
    private int turfStripeDarkColor;
    private int pitchLineColor;
    private int seatFreeFillColor;
    private int seatFreeStrokeColor;
    private int seatSelectedFillColor;
    private int seatSelectedStrokeColor;
    private int seatSelectedTextColor;
    private int seatBookedFillColor;
    private int seatBookedStrokeColor;
    private int seatLockedFillColor;
    private int seatLockedStrokeColor;
    private int seatLockedTextColor;
    private int towerStrokeColor;

    private String highlightedId;
    private final Runnable clearHighlight = () -> {
        highlightedId = null;
        invalidate();
    };

    public void locatePosition(MapPosition position, float visibleBottom) {
        locatePosition(position, getWidth(), visibleBottom);
    }

    public void locatePosition(MapPosition position, float visibleRight, float visibleBottom) {
        if (position == null) {
            return;
        }
        cancelReset();
        viewport.scale = Math.min(viewport.minScale * 5f,
                Math.max(viewport.scale, viewport.minScale * 3f));

        float visibleWidth = Math.max(1f, Math.min(getWidth(), visibleRight));
        float visibleHeight = Math.max(1f, Math.min(getHeight(), visibleBottom));

        float centerX = position.getX() + position.getWidth() / 2f;
        float centerY = position.getY() + position.getHeight() / 2f;
        float desiredX = visibleWidth / 2f - centerX * viewport.scale;
        float desiredY = visibleHeight / 2f - centerY * viewport.scale;

        // Clamp against the unobstructed viewport rect so the target seat stays
        // clear of both the portrait bottom sheet and landscape right sheet.
        float contentWidth = StadiumMockData.WORLD_WIDTH * viewport.scale;
        float contentHeight = StadiumMockData.WORLD_HEIGHT * viewport.scale;
        viewport.offsetX = contentWidth <= visibleWidth
                ? (visibleWidth - contentWidth) / 2f
                : Math.max(visibleWidth - contentWidth, Math.min(0f, desiredX));
        viewport.offsetY = contentHeight <= visibleHeight
                ? (visibleHeight - contentHeight) / 2f
                : Math.max(visibleHeight - contentHeight, Math.min(0f, desiredY));

        highlightedId = position.getId();
        removeCallbacks(clearHighlight);
        postDelayed(clearHighlight, 1800);
        invalidate();
    }

    private final MapViewport viewport = new MapViewport();
    private ScaleGestureDetector scaleDetector;
    private ValueAnimator resetAnimator;
    private float downX, downY, lastX, lastY;
    private int touchSlop;
    private boolean moved, multiTouch;
    private java.util.function.Consumer<MapPosition> positionClickListener;

    public void setOnPositionClickListener(java.util.function.Consumer<MapPosition> listener) {
        positionClickListener = listener;
    }

    public void zoomBy(float factor) {
        cancelReset();
        viewport.zoom(factor, getWidth() / 2f, getHeight() / 2f);
        invalidate();
    }

    private void cancelReset() {
        if (resetAnimator != null) {
            resetAnimator.cancel();
            resetAnimator = null;
        }
    }

    public void resetView() {
        cancelReset();
        final float scale = viewport.scale, x = viewport.offsetX, y = viewport.offsetY;
        resetAnimator = ValueAnimator.ofFloat(0f, 1f);
        resetAnimator.setDuration(280);
        resetAnimator.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();
            viewport.scale = scale + (viewport.minScale - scale) * t;
            viewport.offsetX = x + (viewport.fitX() - x) * t;
            viewport.offsetY = y + (viewport.fitY() - y) * t;
            viewport.clamp();
            invalidate();
        });
        resetAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelReset();
        removeCallbacks(clearHighlight);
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
            cancelReset();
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
                if (uiState != null && positionClickListener != null) {
                    float x = viewport.worldX(event.getX()), y = viewport.worldY(event.getY());
                    for (MapPosition position : uiState.getPositions()) {
                        if (uiState.matches(position) && position.contains(x, y)) {
                            positionClickListener.accept(position);
                            break;
                        }
                    }
                }
            }
            getParent().requestDisallowInterceptTouchEvent(false);
        } else if (action == MotionEvent.ACTION_CANCEL) {
            moved = true;
            getParent().requestDisallowInterceptTouchEvent(false);
        }
        return true;
    }

    @Nullable
    private MapUiState uiState;

    public StadiumMapView(Context context) {
        super(context);
        init();
    }

    public StadiumMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public StadiumMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setClickable(true);
        touchSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        scaleDetector = new ScaleGestureDetector(getContext(),
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    private float focusX, focusY;

                    @Override
                    public boolean onScaleBegin(ScaleGestureDetector detector) {
                        focusX = detector.getFocusX();
                        focusY = detector.getFocusY();
                        return true;
                    }

                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        viewport.zoom(detector.getScaleFactor(), focusX, focusY);
                        viewport.pan(detector.getFocusX() - focusX, detector.getFocusY() - focusY);
                        focusX = detector.getFocusX();
                        focusY = detector.getFocusY();
                        invalidate();
                        return true;
                    }
                });
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (isNight) {
            tierColors = DARK_TIER_COLORS;
            bowlStrokeColor = 0xFF334155;
            aisleStrokeColor = 0xFF334155;
            innerTrackFillColor = 0xFF0B1220;
            innerTrackStrokeColor = 0xFF334155;
            turfStripeLightColor = 0xFF15803D;
            turfStripeDarkColor = 0xFF166534;
            pitchLineColor = 0xFFDCFCE7;
            seatFreeFillColor = 0xFF3B82F6;
            seatFreeStrokeColor = 0xFF60A5FA;
            seatSelectedFillColor = 0xFF10B981;
            seatSelectedStrokeColor = 0xFF34D399;
            seatSelectedTextColor = Color.WHITE;
            seatBookedFillColor = 0xFF334155;
            seatBookedStrokeColor = 0xFF64748B;
            seatLockedFillColor = 0xFF1E293B;
            seatLockedStrokeColor = 0xFF64748B;
            seatLockedTextColor = 0xFF94A3B8;
            towerStrokeColor = 0xFF475569;
        } else {
            tierColors = LIGHT_TIER_COLORS;
            bowlStrokeColor = 0xFFFFFFFF;
            aisleStrokeColor = 0xFFFFFFFF;
            innerTrackFillColor = 0xFFF8FAFC;
            innerTrackStrokeColor = 0xFFCBD5E1;
            turfStripeLightColor = 0xFF4ADE80;
            turfStripeDarkColor = 0xFF22C55E;
            pitchLineColor = 0xFFFFFFFF;
            seatFreeFillColor = 0xFF2563EB;
            seatFreeStrokeColor = 0xFF1D4ED8;
            seatSelectedFillColor = 0xFF10B981;
            seatSelectedStrokeColor = 0xFF047857;
            seatSelectedTextColor = Color.WHITE;
            seatBookedFillColor = 0xFFCBD5E1;
            seatBookedStrokeColor = 0xFF94A3B8;
            seatLockedFillColor = 0xFFF1F5F9;
            seatLockedStrokeColor = 0xFF94A3B8;
            seatLockedTextColor = 0xFF64748B;
            towerStrokeColor = 0xFFFFFFFF;
        }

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

        textPaint.setTextSize(11f);
        for (int i = 0; i < STATIC_BADGE_LABELS.length; i++) {
            badgeWidths[i] = textPaint.measureText(STATIC_BADGE_LABELS[i]) + 20f;
        }
    }

    public void submitState(@Nullable MapUiState state) {
        this.uiState = state;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) {
            return;
        }
        cancelReset();
        viewport.resize(w, h, StadiumMockData.WORLD_WIDTH, StadiumMockData.WORLD_HEIGHT);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() == 0 || getHeight() == 0) {
            return;
        }

        canvas.save();
        canvas.translate(viewport.offsetX, viewport.offsetY);
        canvas.scale(viewport.scale, viewport.scale);

        drawBowl(canvas);
        drawAisles(canvas);
        drawTowers(canvas);
        drawPitch(canvas);
        drawPositions(canvas);
        drawZoneBadges(canvas);

        canvas.restore();
    }

    private void drawBowl(Canvas canvas) {
        strokePaint.setColor(bowlStrokeColor);
        strokePaint.setStrokeWidth(1.6f);
        for (int i = 0; i < tierColors.length; i++) {
            float inset = i * 24f;
            float rad = Math.max(28f, 100f - i * 14f);
            tempRect.set(
                    38f + inset,
                    40f + inset,
                    38f + inset + (524f - inset * 2f),
                    40f + inset + (440f - inset * 2f)
            );
            fillPaint.setColor(tierColors[i]);
            canvas.drawRoundRect(tempRect, rad, rad, fillPaint);
            canvas.drawRoundRect(tempRect, rad, rad, strokePaint);
        }

        tempRect.set(168f, 164f, 168f + 264f, 164f + 192f);
        fillPaint.setColor(innerTrackFillColor);
        canvas.drawRoundRect(tempRect, 26f, 26f, fillPaint);
        strokePaint.setColor(innerTrackStrokeColor);
        strokePaint.setStrokeWidth(1.5f);
        canvas.drawRoundRect(tempRect, 26f, 26f, strokePaint);
    }

    private void drawAisles(Canvas canvas) {
        strokePaint.setColor(aisleStrokeColor);
        strokePaint.setStrokeWidth(12f);
        for (int k = 0; k < 4; k++) {
            double angle = Math.toRadians(-135.0 + k * 90.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            float ax = (float) (Math.signum(cos) * Math.sqrt(Math.abs(cos)));
            float ay = (float) (Math.signum(sin) * Math.sqrt(Math.abs(sin)));
            canvas.drawLine(
                    300f + 148f * ax,
                    260f + 106f * ay,
                    300f + 264f * ax,
                    260f + 220f * ay,
                    strokePaint
            );
        }
    }

    private void drawTowers(Canvas canvas) {
        strokePaint.setColor(towerStrokeColor);
        strokePaint.setStrokeWidth(2f);

        for (int i = 0; i < 4; i++) {
            float tx = TOWER_X[i];
            float ty = TOWER_Y[i];
            canvas.drawCircle(tx, ty, 25f, towerPaints[i]);
            canvas.drawCircle(tx, ty, 25f, strokePaint);
        }
    }

    private void drawPitch(Canvas canvas) {
        float stripeHeight = 140f / 6f;
        for (int i = 0; i < 6; i++) {
            fillPaint.setColor(i % 2 == 0 ? turfStripeLightColor : turfStripeDarkColor);
            float top = 190f + i * stripeHeight;
            canvas.drawRect(195f, top, 195f + 205f, top + stripeHeight + 0.5f, fillPaint);
        }

        strokePaint.setColor(pitchLineColor);
        strokePaint.setStrokeWidth(1.5f);
        canvas.drawRect(203f, 198f, 203f + 189f, 198f + 124f, strokePaint);
        canvas.drawLine(298f, 198f, 298f, 322f, strokePaint);
        canvas.drawCircle(298f, 260f, 25f, strokePaint);
        fillPaint.setColor(pitchLineColor);
        canvas.drawCircle(298f, 260f, 2.5f, fillPaint);
        canvas.drawRect(203f, 230f, 203f + 25f, 230f + 60f, strokePaint);
        canvas.drawRect(367f, 230f, 367f + 25f, 230f + 60f, strokePaint);
    }

    private void drawPositions(Canvas canvas) {
        if (uiState == null) {
            return;
        }

        List<MapPosition> positions = uiState.getPositions();
        Set<String> selectedIds = uiState.getSelectedIds();

        for (int i = 0; i < positions.size(); i++) {
            MapPosition pos = positions.get(i);
            boolean isSelected = selectedIds.contains(pos.getId());
            PositionStatus status = pos.getBaseStatus();

            if (isSelected) {
                fillPaint.setColor(seatSelectedFillColor);
                strokePaint.setColor(seatSelectedStrokeColor);
                strokePaint.setStrokeWidth(2f);
            } else if (status == PositionStatus.BOOKED) {
                fillPaint.setColor(seatBookedFillColor);
                strokePaint.setColor(seatBookedStrokeColor);
                strokePaint.setStrokeWidth(1.4f);
            } else if (status == PositionStatus.LOCKED) {
                fillPaint.setColor(seatLockedFillColor);
                strokePaint.setColor(seatLockedStrokeColor);
                strokePaint.setStrokeWidth(1.4f);
            } else {
                fillPaint.setColor(seatFreeFillColor);
                strokePaint.setColor(seatFreeStrokeColor);
                strokePaint.setStrokeWidth(1.4f);
            }

            boolean matches = uiState.matches(pos);
            fillPaint.setAlpha(matches ? 255 : 40);
            strokePaint.setAlpha(matches ? 255 : 40);
            tempRect.set(pos.getX(), pos.getY(), pos.getX() + pos.getWidth(), pos.getY() + pos.getHeight());
            canvas.drawRoundRect(tempRect, 3f, 3f, fillPaint);
            canvas.drawRoundRect(tempRect, 3f, 3f, strokePaint);

            if (isSelected) {
                textPaint.setColor(seatSelectedTextColor);
                textPaint.setTextSize(10f);
                textPaint.setAlpha(matches ? 255 : 40);
                canvas.drawText("✓", pos.getX() + 7.5f, pos.getY() + 10f, textPaint);
            } else if (status == PositionStatus.LOCKED) {
                textPaint.setColor(seatLockedTextColor);
                textPaint.setTextSize(10f);
                textPaint.setAlpha(matches ? 255 : 40);
                canvas.drawText("×", pos.getX() + 7.5f, pos.getY() + 10f, textPaint);
            }
            fillPaint.setAlpha(255);
            strokePaint.setAlpha(255);
            textPaint.setAlpha(255);
            if (pos.getId().equals(highlightedId)) {
                strokePaint.setColor(HIGHLIGHT_RING_COLOR);
                strokePaint.setStrokeWidth(3f);
                tempRect.inset(-3f, -3f);
                canvas.drawRoundRect(tempRect, 5f, 5f, strokePaint);
            }
        }
    }

    private void drawZoneBadges(Canvas canvas) {
        textPaint.setTextSize(11f);
        for (int i = 0; i < ZONES.length; i++) {
            StadiumZone zone = ZONES[i];
            int standIndex = zone.getStandIndex();
            String label = STATIC_BADGE_LABELS[standIndex];
            float pillWidth = badgeWidths[standIndex];

            canvas.save();
            canvas.translate(BADGE_X[standIndex], BADGE_Y[standIndex]);
            if (BADGE_ROT[standIndex] != 0f) {
                canvas.rotate(BADGE_ROT[standIndex]);
            }
            fillPaint.setColor(zone.getColorInt());
            tempRect.set(-pillWidth / 2f, -10f, pillWidth / 2f, 10f);
            canvas.drawRoundRect(tempRect, 10f, 10f, fillPaint);

            textPaint.setColor(Color.WHITE);
            canvas.drawText(label, 0f, 4f, textPaint);
            canvas.restore();
        }
    }
}
