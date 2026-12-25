package com.yusuf.aetheros;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Deep Dark Flagship Squircle Icon Engine for Aether OS 1.0.
 * Restores the bold V1 solid-glyph squircle geometry in rich, deep dark tones
 * and applies matching deep-obsidian dark framing to every third-party app icon.
 */
public class AetherIconFactory {

    public static final int ICON_PHONE = 1;
    public static final int ICON_CONTACTS = 2;
    public static final int ICON_AI = 3;
    public static final int ICON_MESSAGES = 4;
    public static final int ICON_CAMERA = 5;
    public static final int ICON_PHOTOS = 6;
    public static final int ICON_WEATHER_MAP = 7;
    public static final int ICON_NOTES = 8;
    public static final int ICON_CLOCK = 9;
    public static final int ICON_CALC = 10;
    public static final int ICON_SETTINGS = 11;
    public static final int ICON_APPS = 12;

    public static View createIconView(Context ctx, int iconType) {
        return new DeepDarkSquircleView(ctx, iconType);
    }

    public static View createUnifiedThirdPartyIcon(Context ctx, Drawable appDrawable, int accentColor) {
        return new DeepDarkThirdPartyIconView(ctx, appDrawable);
    }

    private static class DeepDarkThirdPartyIconView extends View {
        private final Drawable drawable;
        private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint darkenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF rect = new RectF();
        private final RectF innerRect = new RectF();

        DeepDarkThirdPartyIconView(Context ctx, Drawable d) {
            super(ctx);
            this.drawable = d;
            darkenPaint.setColor(0x36040710); // Tones down harsh white third-party backgrounds into deep dark harmony
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setColor(0x2EFFFFFF);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w > 0 && h > 0) {
                basePaint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{ 0xFF111827, 0xFF04070F }, null, Shader.TileMode.CLAMP));
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float pad = w * 0.03f;
            float r = w * 0.27f;
            rect.set(pad, pad, w - pad, h - pad);
            c.drawRoundRect(rect, r, r, basePaint);

            if (drawable != null) {
                float inset = w * 0.14f;
                innerRect.set(inset, inset, w - inset, h - inset);
                clipPath.reset();
                clipPath.addRoundRect(innerRect, w * 0.20f, w * 0.20f, Path.Direction.CW);
                int save = c.save();
                c.clipPath(clipPath);
                drawable.setBounds((int) innerRect.left, (int) innerRect.top, (int) innerRect.right, (int) innerRect.bottom);
                drawable.draw(c);
                c.drawRoundRect(innerRect, w * 0.20f, w * 0.20f, darkenPaint);
                c.restoreToCount(save);
            }

            rimPaint.setStrokeWidth(Math.max(1.5f, w * 0.024f));
            c.drawRoundRect(rect, r, r, rimPaint);
        }
    }

    private static class DeepDarkSquircleView extends View {
        private final int type;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path path = new Path();

        DeepDarkSquircleView(Context ctx, int type) {
            super(ctx);
            this.type = type;
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setColor(0x2EFFFFFF);
            fgPaint.setColor(0xFFF1F5F9);
            fgPaint.setStrokeCap(Paint.Cap.ROUND);
            fgPaint.setStrokeJoin(Paint.Join.ROUND);
            accentPaint.setStrokeCap(Paint.Cap.ROUND);
            accentPaint.setStrokeJoin(Paint.Join.ROUND);
        }

        private int[] deepDarkColors() {
            switch (type) {
                case ICON_PHONE:       return new int[]{ 0xFF047857, 0xFF022C22 }; // Koyu Zümrüt
                case ICON_CONTACTS:    return new int[]{ 0xFF1D4ED8, 0xFF0B1A44 }; // Koyu Safir
                case ICON_MESSAGES:    return new int[]{ 0xFF0F766E, 0xFF042F2E }; // Koyu Turkuaz
                case ICON_AI:          return new int[]{ 0xFF0369A1, 0xFF312E81, 0xFF064E3B }; // Koyu Kozmik AI
                case ICON_WEATHER_MAP: return new int[]{ 0xFF1E40AF, 0xFF0A1433 }; // Koyu Gece Mavisi
                case ICON_CLOCK:       return new int[]{ 0xFF1E293B, 0xFF020617 }; // Koyu Obsidyen
                case ICON_NOTES:       return new int[]{ 0xFFB45309, 0xFF451A03 }; // Koyu Kehribar
                case ICON_CALC:        return new int[]{ 0xFF334155, 0xFF0F172A }; // Koyu Grafit
                case ICON_CAMERA:      return new int[]{ 0xFF1F2937, 0xFF030712 }; // Koyu Antrasit
                case ICON_PHOTOS:      return new int[]{ 0xFF7E22CE, 0xFF2E1065 }; // Koyu Mor
                case ICON_SETTINGS:    return new int[]{ 0xFF334155, 0xFF0B1120 }; // Koyu Titanyum
                case ICON_APPS:        return new int[]{ 0xFF3730A3, 0xFF1E1B4B }; // Koyu İndigo
                default:               return new int[]{ 0xFF1E293B, 0xFF090D16 };
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w > 0 && h > 0) {
                bgPaint.setShader(new LinearGradient(0, 0, w, h, deepDarkColors(), null, Shader.TileMode.CLAMP));
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float pad = w * 0.03f;
            float r = w * 0.27f;
            rect.set(pad, pad, w - pad, h - pad);
            c.drawRoundRect(rect, r, r, bgPaint);

            rimPaint.setStrokeWidth(Math.max(1.5f, w * 0.024f));
            c.drawRoundRect(rect, r, r, rimPaint);

            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float u = w / 24f;

            fgPaint.setStyle(Paint.Style.FILL);
            fgPaint.setColor(0xFFF1F5F9);

            switch (type) {
                case ICON_PHONE: {
                    path.reset();
                    path.moveTo(8.2f * u, 6.2f * u);
                    path.cubicTo(7.4f * u, 11.8f * u, 12.2f * u, 16.6f * u, 17.8f * u, 15.8f * u);
                    path.lineTo(19.0f * u, 13.6f * u);
                    path.lineTo(16.0f * u, 12.3f * u);
                    path.lineTo(14.7f * u, 13.5f * u);
                    path.cubicTo(12.6f * u, 12.7f * u, 11.3f * u, 11.4f * u, 10.5f * u, 9.3f * u);
                    path.lineTo(11.7f * u, 8.0f * u);
                    path.lineTo(10.4f * u, 5.0f * u);
                    path.close();
                    c.drawPath(path, fgPaint);
                    break;
                }
                case ICON_CONTACTS: {
                    c.drawCircle(cx, 9.2f * u, 3.0f * u, fgPaint);
                    rect.set(6.5f * u, 13.4f * u, 17.5f * u, 21.0f * u);
                    c.drawArc(rect, 180f, 180f, true, fgPaint);
                    break;
                }
                case ICON_AI: {
                    accentPaint.setStyle(Paint.Style.STROKE);
                    accentPaint.setStrokeWidth(1.2f * u);
                    accentPaint.setColor(0x77FFFFFF);
                    c.drawCircle(cx, cy, 7.6f * u, accentPaint);

                    path.reset();
                    path.moveTo(cx, 5.5f * u);
                    path.quadTo(cx, cy, 18.5f * u, cy);
                    path.quadTo(cx, cy, cx, 18.5f * u);
                    path.quadTo(cx, cy, 5.5f * u, cy);
                    path.quadTo(cx, cy, cx, 5.5f * u);
                    path.close();
                    c.drawPath(path, fgPaint);
                    break;
                }
                case ICON_MESSAGES: {
                    rect.set(5.5f * u, 6.2f * u, 18.5f * u, 15.6f * u);
                    c.drawRoundRect(rect, 3.8f * u, 3.8f * u, fgPaint);
                    path.reset();
                    path.moveTo(9.2f * u, 15.2f * u);
                    path.lineTo(6.8f * u, 18.5f * u);
                    path.lineTo(12.0f * u, 15.2f * u);
                    path.close();
                    c.drawPath(path, fgPaint);
                    break;
                }
                case ICON_CAMERA: {
                    accentPaint.setStyle(Paint.Style.STROKE);
                    accentPaint.setStrokeWidth(1.9f * u);
                    accentPaint.setColor(0xFF38BDF8);
                    c.drawCircle(cx, cy, 5.5f * u, accentPaint);
                    c.drawCircle(cx, cy, 2.6f * u, fgPaint);
                    accentPaint.setStyle(Paint.Style.FILL);
                    accentPaint.setColor(0xFF00E676);
                    c.drawCircle(17.5f * u, 6.8f * u, 1.1f * u, accentPaint);
                    break;
                }
                case ICON_PHOTOS: {
                    c.drawCircle(9.2f * u, 9.0f * u, 2.1f * u, fgPaint);
                    path.reset();
                    path.moveTo(5.5f * u, 17.5f * u);
                    path.lineTo(10.2f * u, 12.2f * u);
                    path.lineTo(13.2f * u, 15.2f * u);
                    path.lineTo(15.6f * u, 12.8f * u);
                    path.lineTo(18.8f * u, 17.5f * u);
                    path.close();
                    c.drawPath(path, fgPaint);
                    break;
                }
                case ICON_WEATHER_MAP: {
                    c.drawCircle(cx, 9.6f * u, 4.4f * u, fgPaint);
                    path.reset();
                    path.moveTo(8.2f * u, 11.8f * u);
                    path.lineTo(cx, 19.0f * u);
                    path.lineTo(15.8f * u, 11.8f * u);
                    path.close();
                    c.drawPath(path, fgPaint);
                    accentPaint.setStyle(Paint.Style.FILL);
                    accentPaint.setColor(0xFF1E40AF);
                    c.drawCircle(cx, 9.6f * u, 1.9f * u, accentPaint);
                    break;
                }
                case ICON_NOTES: {
                    rect.set(6.5f * u, 5.5f * u, 17.5f * u, 18.5f * u);
                    c.drawRoundRect(rect, 2.4f * u, 2.4f * u, fgPaint);
                    accentPaint.setStyle(Paint.Style.STROKE);
                    accentPaint.setStrokeWidth(1.4f * u);
                    accentPaint.setColor(0xFF92400E);
                    c.drawLine(9.0f * u, 9.5f * u, 15.0f * u, 9.5f * u, accentPaint);
                    c.drawLine(9.0f * u, 12.3f * u, 15.0f * u, 12.3f * u, accentPaint);
                    c.drawLine(9.0f * u, 15.1f * u, 13.0f * u, 15.1f * u, accentPaint);
                    break;
                }
                case ICON_CLOCK: {
                    fgPaint.setStyle(Paint.Style.STROKE);
                    fgPaint.setStrokeWidth(1.6f * u);
                    c.drawCircle(cx, cy, 6.8f * u, fgPaint);
                    accentPaint.setStyle(Paint.Style.STROKE);
                    accentPaint.setStrokeWidth(1.8f * u);
                    accentPaint.setColor(0xFF38BDF8);
                    c.drawLine(cx, cy, cx, 7.6f * u, accentPaint);
                    c.drawLine(cx, cy, 15.6f * u, 13.6f * u, fgPaint);
                    break;
                }
                case ICON_CALC: {
                    rect.set(6.2f * u, 6.0f * u, 17.8f * u, 9.2f * u);
                    accentPaint.setStyle(Paint.Style.FILL);
                    accentPaint.setColor(0xFF38BDF8);
                    c.drawRoundRect(rect, 1.2f * u, 1.2f * u, accentPaint);
                    float[] xs = { 7.8f * u, 12.0f * u, 16.2f * u };
                    float[] ys = { 12.2f * u, 15.8f * u };
                    for (float y : ys) {
                        for (int i = 0; i < xs.length; i++) {
                            Paint p = (i == 2) ? accentPaint : fgPaint;
                            c.drawCircle(xs[i], y, 1.35f * u, p);
                        }
                    }
                    break;
                }
                case ICON_SETTINGS: {
                    fgPaint.setStyle(Paint.Style.STROKE);
                    fgPaint.setStrokeWidth(2.0f * u);
                    c.drawCircle(cx, cy, 3.6f * u, fgPaint);
                    for (int a = 0; a < 8; a++) {
                        double rad = a * Math.PI / 4.0;
                        float x1 = cx + (float) Math.cos(rad) * 5.2f * u;
                        float y1 = cy + (float) Math.sin(rad) * 5.2f * u;
                        float x2 = cx + (float) Math.cos(rad) * 7.2f * u;
                        float y2 = cy + (float) Math.sin(rad) * 7.2f * u;
                        c.drawLine(x1, y1, x2, y2, fgPaint);
                    }
                    break;
                }
                case ICON_APPS: {
                    float sz = 4.6f * u;
                    float gap = 2.0f * u;
                    float start = cx - sz - gap * 0.5f;
                    for (int row = 0; row < 2; row++) {
                        for (int col = 0; col < 2; col++) {
                            float l = start + col * (sz + gap);
                            float t = start + row * (sz + gap);
                            rect.set(l, t, l + sz, t + sz);
                            c.drawRoundRect(rect, 1.3f * u, 1.3f * u, fgPaint);
                        }
                    }
                    break;
                }
            }
        }
    }
}
