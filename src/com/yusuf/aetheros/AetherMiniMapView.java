package com.yusuf.aetheros;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.Locale;

public class AetherMiniMapView extends View {

    private final float d;
    private final Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bracketPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint radarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint coordPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path clipPath = new Path();
    private final RectF boundsRect = new RectF();
    private final Rect srcRect = new Rect();
    private final RectF dstRect = new RectF();

    private Bitmap mapBitmap;
    private float pinRelX = 0.5f;
    private float pinRelY = 0.5f;
    private String coordLabel = "GPS BEKLENİYOR";
    private float radarPhase = 0f;
    private ValueAnimator radarAnim;

    public AetherMiniMapView(Context context) {
        super(context);
        this.d = context.getResources().getDisplayMetrics().density;

        bgPaint.setColor(0xFF0A0F1A);
        gridPaint.setColor(0x1E00E5FF);
        gridPaint.setStrokeWidth(1f * d);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.2f * d);

        bracketPaint.setStyle(Paint.Style.STROKE);
        bracketPaint.setStrokeWidth(2.2f * d);
        bracketPaint.setColor(0xDD38BDF8);
        bracketPaint.setStrokeCap(Paint.Cap.ROUND);

        radarPaint.setStyle(Paint.Style.STROKE);
        radarPaint.setStrokeWidth(1.8f * d);

        pinGlowPaint.setColor(0x441A73E8);
        pinCorePaint.setColor(Color.WHITE);
        barBgPaint.setColor(0xB8070B12);

        textPaint.setColor(0xFF38BDF8);
        textPaint.setTextSize(10.5f * d);
        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setLetterSpacing(0.14f);

        coordPaint.setColor(0xFFDCE6FF);
        coordPaint.setTextSize(10f * d);
        coordPaint.setTypeface(Typeface.MONOSPACE);
        coordPaint.setTextAlign(Paint.Align.RIGHT);

        dotPaint.setColor(0xFF00E676);
    }

    public void setMapData(Bitmap bm, float relX, float relY, double lat, double lon, boolean hasCoords) {
        this.mapBitmap = bm;
        this.pinRelX = Math.max(0.15f, Math.min(0.85f, relX));
        this.pinRelY = Math.max(0.22f, Math.min(0.85f, relY));
        if (hasCoords) {
            this.coordLabel = String.format(Locale.US, "%.4f°%s  %.4f°%s",
                Math.abs(lat), lat >= 0 ? "K" : "G",
                Math.abs(lon), lon >= 0 ? "D" : "B");
        } else {
            this.coordLabel = "KONUM ALINIYOR";
        }
        invalidate();
    }

    public void startRadar() {
        stopRadar();
        radarAnim = ValueAnimator.ofFloat(0f, 1f);
        radarAnim.setDuration(2000L);
        radarAnim.setRepeatCount(ValueAnimator.INFINITE);
        radarAnim.setInterpolator(new LinearInterpolator());
        radarAnim.addUpdateListener(a -> {
            radarPhase = (float) a.getAnimatedValue();
            invalidate();
        });
        radarAnim.start();
    }

    public void stopRadar() {
        if (radarAnim != null) {
            radarAnim.cancel();
            radarAnim = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopRadar();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            borderPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{ 0x9938BDF8, 0x88818CF8, 0x8834D399, 0x9938BDF8 },
                null, Shader.TileMode.CLAMP
            ));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float radius = 20f * d;
        boundsRect.set(1f * d, 1f * d, w - 1f * d, h - 1f * d);
        clipPath.reset();
        clipPath.addRoundRect(boundsRect, radius, radius, Path.Direction.CW);

        int save = canvas.save();
        canvas.clipPath(clipPath);
        canvas.drawRect(boundsRect, bgPaint);

        if (mapBitmap != null && !mapBitmap.isRecycled()) {
            float bw = mapBitmap.getWidth();
            float bh = mapBitmap.getHeight();
            float scale = Math.max(w / bw, h / bh);
            float drawW = bw * scale;
            float drawH = bh * scale;
            float dx = (w - drawW) / 2f;
            float dy = (h - drawH) / 2f;
            srcRect.set(0, 0, (int) bw, (int) bh);
            dstRect.set(dx, dy, dx + drawW, dy + drawH);
            canvas.drawBitmap(mapBitmap, srcRect, dstRect, imgPaint);
        } else {
            float step = 28f * d;
            for (float x = step; x < w; x += step) canvas.drawLine(x, 0, x, h, gridPaint);
            for (float y = step; y < h; y += step) canvas.drawLine(0, y, w, y, gridPaint);
        }

        float barH = 30f * d;
        canvas.drawRect(0f, 0f, w, barH, barBgPaint);

        dotPaint.setAlpha((int) (140 + 115 * Math.sin(radarPhase * Math.PI * 2.0)));
        canvas.drawCircle(14f * d, barH / 2f, 3.5f * d, dotPaint);
        canvas.drawText("GOOGLE CANLI HARİTA", 24f * d, barH * 0.65f, textPaint);
        canvas.drawText(coordLabel, w - 12f * d, barH * 0.65f, coordPaint);

        float px = w * pinRelX;
        float py = barH + (h - barH) * pinRelY;

        float r1 = (10f + radarPhase * 34f) * d;
        int a1 = Math.max(0, (int) (185 * (1f - radarPhase)));
        radarPaint.setColor(Color.argb(a1, 26, 115, 232));
        canvas.drawCircle(px, py, r1, radarPaint);

        pinGlowPaint.setColor(0x441A73E8);
        canvas.drawCircle(px, py, 20f * d, pinGlowPaint);

        pinCorePaint.setColor(Color.WHITE);
        canvas.drawCircle(px, py, 8.2f * d, pinCorePaint);
        pinCorePaint.setColor(0xFF1A73E8);
        canvas.drawCircle(px, py, 5.6f * d, pinCorePaint);

        canvas.restoreToCount(save);
        canvas.drawRoundRect(boundsRect, radius, radius, borderPaint);

        float bLen = 14f * d;
        float m = 7f * d;
        canvas.drawLine(m, m + bLen, m, m, bracketPaint);
        canvas.drawLine(m, m, m + bLen, m, bracketPaint);
        canvas.drawLine(w - m - bLen, m, w - m, m, bracketPaint);
        canvas.drawLine(w - m, m, w - m, m + bLen, bracketPaint);
        canvas.drawLine(m, h - m - bLen, m, h - m, bracketPaint);
        canvas.drawLine(m, h - m, m + bLen, h - m, bracketPaint);
        canvas.drawLine(w - m - bLen, h - m, w - m, h - m, bracketPaint);
        canvas.drawLine(w - m, h - m - bLen, w - m, h - m, bracketPaint);
    }
}
