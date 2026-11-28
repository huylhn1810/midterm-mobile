package com.example.midterm_mobile.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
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
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import com.example.midterm_mobile.R;
import com.example.midterm_mobile.data.StadiumMockData;
import com.example.midterm_mobile.model.MapPosition;
import com.example.midterm_mobile.model.PositionStatus;
import com.example.midterm_mobile.model.StadiumZone;
import com.example.midterm_mobile.state.MapUiState;

import java.util.List;
import java.util.Set;

// Renders the stadium and 200 positions on a single Canvas, reusing Paint and RectF objects
public class StadiumMapView extends View {

    public interface OnZoomChangeListener {
        void onZoomChanged(int zoomPercent);
    }

    private static final int[] LIGHT_TIER_COLORS = {
            0xFFCBD5E1, 0xFFD5DDE6, 0xFFE2E8F0, 0xFFEBEEF4, 0xFFF1F5F9
    };
    private static final int[] DARK_TIER_COLORS = {
            0xFF1E293B, 0xFF1A2436, 0xFF162032, 0xFF131C2E, 0xFF0F172A
    };

    private static final int HIGHLIGHT_RING_COLOR = 0xFFF97316;

    private static final float[] TOWER_X = {88f, 512f, 512f, 88f};
    private static final float[] TOWER_Y = {80f, 80f, 440f, 440f};
    private static final String[] TOWER_LABELS = {"D", "A", "B", "C"};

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
    private final RectF innerRect = new RectF();
    private static final StadiumZone[] ZONES = StadiumZone.values();
    private final float[] badgeWidths = new float[4];
    private final DecelerateInterpolator cameraInterpolator = new DecelerateInterpolator(1.8f);

    private int[] tierColors;
    private int bowlShadowColor;
    private int bowlStrokeColor;
    private int aisleStrokeColor;
    private int innerTrackFillColor;
    private int innerTrackStrokeColor;
    private int turfStripeLightColor;
    private int turfStripeDarkColor;
    private int pitchLineColor;
    private int pitchWatermarkColor;
    private int seatFreeFillColor;
    private int seatFreeStrokeColor;
    private int seatBackrestHighlightColor;
    private int seatSelectedFillColor;
    private int seatSelectedStrokeColor;
    private int seatSelectedTextColor;
    private int seatSelectedGlowColor;
    private int seatBookedFillColor;
    private int seatBookedStrokeColor;
    private int seatBookedTextColor;
    private int seatLockedFillColor;
    private int seatLockedStrokeColor;
    private int seatLockedTextColor;
    private int towerStrokeColor;
    private int towerInnerStrokeColor;
    private int badgeStrokeColor;
    private String pitchLabel;

    private String highlightedId;
    private ValueAnimator highlightAnimator;
    private float highlightPulse = 0f;
    private final Runnable clearHighlight = () -> {
        highlightedId = null;
        highlightPulse = 0f;
        invalidate();
    };

    private final MapViewport viewport = new MapViewport();
    private ScaleGestureDetector scaleDetector;
    private ValueAnimator resetAnimator;
    private float downX, downY, lastX, lastY;
    private int touchSlop;
    private boolean moved, multiTouch;
    private java.util.function.Consumer<MapPosition> positionClickListener;
    @Nullable
    private OnZoomChangeListener zoomChangeListener;
    private int lastReportedZoomPercent = -1;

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

    public void setOnPositionClickListener(java.util.function.Consumer<MapPosition> listener) {
        positionClickListener = listener;
    }

    public void setOnZoomChangeListener(@Nullable OnZoomChangeListener listener) {
        zoomChangeListener = listener;
        lastReportedZoomPercent = -1;
        if (getWidth() > 0 && getHeight() > 0) {
            notifyZoomChanged();
        }
    }

    public void locatePosition(MapPosition position, float visibleBottom) {
        locatePosition(position, getWidth(), visibleBottom);
    }

    public void locatePosition(MapPosition position, float visibleRight, float visibleBottom) {
        if (position == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        cancelReset();
        float targetScale = Math.min(viewport.minScale * 5f,
                Math.max(viewport.scale, viewport.minScale * 3f));

        float visibleWidth = Math.max(1f, Math.min(getWidth(), visibleRight));
        float visibleHeight = Math.max(1f, Math.min(getHeight(), visibleBottom));

        float centerX = position.getX() + position.getWidth() / 2f;
        float centerY = position.getY() + position.getHeight() / 2f;
        float desiredX = visibleWidth / 2f - centerX * targetScale;
        float desiredY = visibleHeight / 2f - centerY * targetScale;

        // Clamp against the unobstructed viewport rect so the target seat stays
        // clear of both the portrait bottom sheet and landscape right sheet.
        float contentWidth = StadiumMockData.WORLD_WIDTH * targetScale;
        float contentHeight = StadiumMockData.WORLD_HEIGHT * targetScale;
        float targetX = contentWidth <= visibleWidth
                ? (visibleWidth - contentWidth) / 2f
                : Math.max(visibleWidth - contentWidth, Math.min(0f, desiredX));
        float targetY = contentHeight <= visibleHeight
                ? (visibleHeight - contentHeight) / 2f
                : Math.max(visibleHeight - contentHeight, Math.min(0f, desiredY));

        animateViewportTo(targetScale, targetX, targetY, 320L, false);
        startHighlightPulse(position.getId());
    }

    public void zoomBy(float factor) {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        float focusX = getWidth() / 2f;
        float focusY = getHeight() / 2f;
        float worldFocusX = viewport.worldX(focusX);
        float worldFocusY = viewport.worldY(focusY);
        float targetScale = Math.max(viewport.minScale,
                Math.min(viewport.minScale * 5f, viewport.scale * factor));
        float targetX = viewport.clampOffsetX(focusX - worldFocusX * targetScale, targetScale);
        float targetY = viewport.clampOffsetY(focusY - worldFocusY * targetScale, targetScale);
        animateViewportTo(targetScale, targetX, targetY, 180L, true);
    }

    public void resetView() {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        animateViewportTo(viewport.minScale, viewport.fitX(), viewport.fitY(), 280L, true);
    }

    private void animateViewportTo(
            float targetScale,
            float targetOffsetX,
            float targetOffsetY,
            long durationMs,
            boolean clampDuringAnimation
    ) {
        cancelReset();
        if (!ValueAnimator.areAnimatorsEnabled()) {
            viewport.scale = targetScale;
            viewport.offsetX = targetOffsetX;
            viewport.offsetY = targetOffsetY;
            if (clampDuringAnimation) {
                viewport.clamp();
            }
            notifyZoomChanged();
            invalidate();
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
            if (clampDuringAnimation) {
                viewport.clamp();
            }
            notifyZoomChanged();
            invalidate();
        });
        resetAnimator.start();
    }

    private void startHighlightPulse(String positionId) {
        cancelHighlight();
        removeCallbacks(clearHighlight);
        highlightedId = positionId;
        highlightPulse = 0f;
        if (!ValueAnimator.areAnimatorsEnabled()) {
            postDelayed(clearHighlight, 1700L);
            invalidate();
            return;
        }
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(850L);
        animator.setRepeatCount(1);
        animator.setRepeatMode(ValueAnimator.RESTART);
        animator.addUpdateListener(animation -> {
            highlightPulse = (float) animation.getAnimatedValue();
            invalidate();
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
                    invalidate();
                }
            }
        });
        highlightAnimator = animator;
        animator.start();
    }

    private void cancelReset() {
        if (resetAnimator != null) {
            resetAnimator.cancel();
            resetAnimator = null;
        }
    }

    private void cancelHighlight() {
        if (highlightAnimator != null) {
            highlightAnimator.cancel();
            highlightAnimator = null;
        }
        highlightPulse = 0f;
    }

    private void notifyZoomChanged() {
        int pct = viewport.zoomPercent();
        if (pct != lastReportedZoomPercent) {
            lastReportedZoomPercent = pct;
            if (zoomChangeListener != null) {
                zoomChangeListener.onZoomChanged(pct);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelReset();
        cancelHighlight();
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

    private void init() {
        setClickable(true);
        pitchLabel = getContext().getString(R.string.pitch_canvas_label);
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
                        notifyZoomChanged();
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
        notifyZoomChanged();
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
        tempRect.set(34f, 45f, 566f, 485f);
        fillPaint.setColor(bowlShadowColor);
        canvas.drawRoundRect(tempRect, 104f, 104f, fillPaint);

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
        textPaint.setTextSize(16f);
        float textCenterOffset = -(textPaint.descent() + textPaint.ascent()) / 2f;

        for (int i = 0; i < 4; i++) {
            float tx = TOWER_X[i];
            float ty = TOWER_Y[i];
            canvas.drawCircle(tx, ty, 25f, towerPaints[i]);

            strokePaint.setColor(towerStrokeColor);
            strokePaint.setStrokeWidth(2f);
            canvas.drawCircle(tx, ty, 25f, strokePaint);

            strokePaint.setColor(towerInnerStrokeColor);
            strokePaint.setStrokeWidth(1.2f);
            canvas.drawCircle(tx, ty, 19f, strokePaint);

            textPaint.setColor(Color.WHITE);
            canvas.drawText(TOWER_LABELS[i], tx, ty + textCenterOffset, textPaint);
        }
    }

    private void drawPitch(Canvas canvas) {
        tempRect.set(191f, 186f, 404f, 334f);
        fillPaint.setColor(turfStripeDarkColor);
        canvas.drawRoundRect(tempRect, 6f, 6f, fillPaint);

        float stripeHeight = 140f / 6f;
        for (int i = 0; i < 6; i++) {
            fillPaint.setColor(i % 2 == 0 ? turfStripeLightColor : turfStripeDarkColor);
            float top = 190f + i * stripeHeight;
            canvas.drawRect(195f, top, 195f + 205f, top + stripeHeight + 0.5f, fillPaint);
        }

        strokePaint.setColor(pitchLineColor);
        strokePaint.setStrokeWidth(1.5f);
        canvas.drawRect(203f, 198f, 392f, 322f, strokePaint);
        canvas.drawLine(297.5f, 198f, 297.5f, 322f, strokePaint);
        canvas.drawCircle(297.5f, 260f, 25f, strokePaint);

        fillPaint.setColor(pitchLineColor);
        canvas.drawCircle(297.5f, 260f, 2.5f, fillPaint);

        // 18-yard penalty boxes
        canvas.drawRect(203f, 230f, 228f, 290f, strokePaint);
        canvas.drawRect(367f, 230f, 392f, 290f, strokePaint);

        // 6-yard goal boxes
        canvas.drawRect(203f, 245f, 212f, 275f, strokePaint);
        canvas.drawRect(383f, 245f, 392f, 275f, strokePaint);

        // Penalty spots and arcs
        canvas.drawCircle(221f, 260f, 1.8f, fillPaint);
        canvas.drawCircle(374f, 260f, 1.8f, fillPaint);
        tempRect.set(207f, 246f, 235f, 274f);
        canvas.drawArc(tempRect, -60f, 120f, false, strokePaint);
        tempRect.set(360f, 246f, 388f, 274f);
        canvas.drawArc(tempRect, 120f, 120f, false, strokePaint);

        // Corner arcs
        tempRect.set(197f, 192f, 209f, 204f);
        canvas.drawArc(tempRect, 0f, 90f, false, strokePaint);
        tempRect.set(386f, 192f, 398f, 204f);
        canvas.drawArc(tempRect, 90f, 90f, false, strokePaint);
        tempRect.set(386f, 316f, 398f, 328f);
        canvas.drawArc(tempRect, 180f, 90f, false, strokePaint);
        tempRect.set(197f, 316f, 209f, 328f);
        canvas.drawArc(tempRect, 270f, 90f, false, strokePaint);

        textPaint.setColor(pitchWatermarkColor);
        textPaint.setTextSize(9.5f);
        canvas.drawText(pitchLabel, 297.5f, 298f, textPaint);
    }

    private void drawPositions(Canvas canvas) {
        if (uiState == null) {
            return;
        }

        List<MapPosition> positions = uiState.getPositions();
        Set<String> selectedIds = uiState.getSelectedIds();
        boolean showSeatNumbers = viewport.scale >= viewport.minScale * 1.8f;

        for (int i = 0; i < positions.size(); i++) {
            MapPosition pos = positions.get(i);
            boolean isSelected = selectedIds.contains(pos.getId());
            PositionStatus status = pos.getBaseStatus();
            boolean matches = uiState.matches(pos);
            int alpha = matches ? 255 : 40;

            tempRect.set(pos.getX(), pos.getY(), pos.getX() + pos.getWidth(), pos.getY() + pos.getHeight());

            if (isSelected && matches) {
                innerRect.set(tempRect);
                innerRect.inset(-1.8f, -1.8f);
                fillPaint.setColor(seatSelectedGlowColor);
                canvas.drawRoundRect(innerRect, 4.5f, 4.5f, fillPaint);
            }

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

            fillPaint.setAlpha(alpha);
            strokePaint.setAlpha(alpha);
            canvas.drawRoundRect(tempRect, 3f, 3f, fillPaint);
            canvas.drawRoundRect(tempRect, 3f, 3f, strokePaint);

            if (status == PositionStatus.FREE && !isSelected && matches) {
                innerRect.set(tempRect.left + 2.2f, tempRect.top + 1.6f,
                        tempRect.right - 2.2f, tempRect.top + 3.6f);
                fillPaint.setColor(seatBackrestHighlightColor);
                canvas.drawRoundRect(innerRect, 1f, 1f, fillPaint);
            }

            float centerX = pos.getX() + pos.getWidth() / 2f;
            float centerY = pos.getY() + pos.getHeight() / 2f;
            if (isSelected) {
                textPaint.setColor(seatSelectedTextColor);
                textPaint.setTextSize(9.5f);
                textPaint.setAlpha(alpha);
                canvas.drawText("✓", centerX,
                        centerY - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint);
            } else if (status == PositionStatus.LOCKED) {
                textPaint.setColor(seatLockedTextColor);
                textPaint.setTextSize(9.5f);
                textPaint.setAlpha(alpha);
                canvas.drawText("×", centerX,
                        centerY - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint);
            } else if (showSeatNumbers) {
                textPaint.setColor(status == PositionStatus.BOOKED ? seatBookedTextColor : Color.WHITE);
                textPaint.setTextSize(6.2f);
                textPaint.setAlpha(alpha);
                canvas.drawText(pos.getShortNum(), centerX,
                        centerY - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint);
            }

            fillPaint.setAlpha(255);
            strokePaint.setAlpha(255);
            textPaint.setAlpha(255);

            if (pos.getId().equals(highlightedId)) {
                strokePaint.setColor(HIGHLIGHT_RING_COLOR);
                strokePaint.setStrokeWidth(2.6f);
                innerRect.set(tempRect);
                innerRect.inset(-3f, -3f);
                canvas.drawRoundRect(innerRect, 5f, 5f, strokePaint);

                int pulseAlpha = Math.round((1f - highlightPulse) * 200f);
                if (pulseAlpha > 0) {
                    strokePaint.setColor(HIGHLIGHT_RING_COLOR);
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
    }

    private void drawZoneBadges(Canvas canvas) {
        textPaint.setTextSize(11f);
        float textCenterOffset = -(textPaint.descent() + textPaint.ascent()) / 2f;
        strokePaint.setColor(badgeStrokeColor);
        strokePaint.setStrokeWidth(1.5f);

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

            tempRect.set(-pillWidth / 2f, -8f, pillWidth / 2f, 12f);
            fillPaint.setColor(bowlShadowColor);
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
}
