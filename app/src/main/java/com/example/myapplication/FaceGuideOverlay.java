package com.example.myapplication;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;

public class FaceGuideOverlay extends View {

    private boolean faceInside = false;

    // Paints
    private final Paint paintOval       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintGlow       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintDark       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintText       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintCorner     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintProgress   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintProgressBg = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean faceDetected = false;
    private boolean dosCara = false;
    private boolean faceTooClose  = false;
    private boolean faceTooFar    = false;

    private int captureCount = 0;
    private int totalCaptures = 4;

    private float anguloGiro = 0f; // para saber hacia qué lado giró
    private boolean faceGirado = false;

    private boolean modoEnrolar = false;

    // Ovalpath para el recorte oscuro
    private final Path ovalPath   = new Path();
    private final Path darkPath   = new Path();
    private float[] distBuffer  = new float[2];
    private float[] ratioBuffer = new float[2];
    private int bufferIndex  = 0;
    private int bufferFilled = 0;
    private String advertenciaLuz = null;
    private boolean tieneGafas = false;

    public FaceGuideOverlay(Context context) { super(context); init(); }
    public FaceGuideOverlay(Context context, AttributeSet attrs) { super(context, attrs); init(); }

    public boolean isFaceInside() {
        return faceInside;
    }
    private void init() {
        paintDark.setColor(Color.BLACK);
        paintDark.setAlpha(140); // semitransparente alrededor
        paintDark.setStyle(Paint.Style.FILL);

        paintOval.setStyle(Paint.Style.STROKE);
        paintOval.setStrokeWidth(3f);

        paintGlow.setStyle(Paint.Style.STROKE);
        paintGlow.setStrokeWidth(14f);
        paintGlow.setMaskFilter(new BlurMaskFilter(12, BlurMaskFilter.Blur.NORMAL));

        paintText.setTextAlign(Paint.Align.CENTER);
        paintText.setTypeface(Typeface.DEFAULT_BOLD);
        paintText.setColor(Color.WHITE);

        paintCorner.setStyle(Paint.Style.STROKE);
        paintCorner.setStrokeWidth(3f);
        paintCorner.setStrokeCap(Paint.Cap.ROUND);

        paintProgress.setStyle(Paint.Style.FILL);
        paintProgress.setStrokeWidth(4f);

        paintProgressBg.setStyle(Paint.Style.FILL);
        paintProgressBg.setColor(Color.argb(80, 255, 255, 255));
    }

    public void setFaceInside(boolean inside) {
        if (this.faceInside != inside) {
            this.faceInside = inside;
            postInvalidate();
        }
    }

    public void setFaceRect(Rect faceRect, float angleY, float angleX) {
        this.faceGirado = false;

        if (getWidth() == 0 || getHeight() == 0) return;

        if (faceRect == null) {
            bufferFilled = 0;
            bufferIndex  = 0;
            faceInside   = false;
            faceTooClose = false;
            faceTooFar   = false;
            postInvalidate();
            return;
        }

        if (Math.abs(angleY) >= 22f || Math.abs(angleX) >= 18f) {
            bufferFilled = 0;
            bufferIndex  = 0;
            faceInside   = false;
            faceTooClose = false;
            faceTooFar   = false;
            faceGirado   = true;
            anguloGiro   = angleY;
            postInvalidate();
            return;
        }

        int w  = getWidth();
        int h  = getHeight();
        int cx = w / 2;
        int cy = (int)(h * 0.47f);
        int rx = (int)(w * 0.40f);
        int ry = (int)(h * 0.34f);

        // Corregir offset de cámara según dispositivo
        float offsetCamara = (w >= 1000) ? -0.133f : 0f;
        int cxCamara = cx + (int)(w * offsetCamara);

        int faceCx = faceRect.centerX();
        int faceCy = faceRect.centerY();

        float dxNorm    = (float)(faceCx - cxCamara) / rx;
        float dyNorm    = (float)(faceCy - cy) / ry;
        float distancia = dxNorm * dxNorm + dyNorm * dyNorm;
        float ratio     = faceRect.height() / (ry * 2f);

        // Buffer circular de 2 frames
        distBuffer[bufferIndex]  = distancia;
        ratioBuffer[bufferIndex] = ratio;
        bufferIndex = (bufferIndex + 1) % 2;
        if (bufferFilled < 2) bufferFilled++;

        float sumDist = 0, sumRatio = 0;
        for (int i = 0; i < bufferFilled; i++) {
            sumDist  += distBuffer[i];
            sumRatio += ratioBuffer[i];
        }
        float avgDist  = sumDist  / bufferFilled;
        float avgRatio = sumRatio / bufferFilled;


        boolean resultadoEstable = avgRatio >= 0.75f
                && avgRatio <= 1.05f   // ← de 1.05f a 0.97f
                && avgDist  <= 0.35f;  // ← de 0.35f a 0.25f

        if (resultadoEstable) {
            faceInside   = true;
            faceTooClose = false;
            faceTooFar   = false;
            faceGirado   = false;
        } else {
            faceInside   = false;
            faceTooClose = avgRatio > 1.05f;
            faceTooFar   = avgRatio < 0.75f;
        }

        postInvalidate();
    }
    private boolean puntoEnOvalo(int px, int py, int cx, int cy, int rx, int ry) {
        float dx = (float)(px - cx) / rx;
        float dy = (float)(py - cy) / ry;
        return (dx * dx + dy * dy) <= 1.0f;
    }

    public void setCaptureCount(int count) {
        this.captureCount = count;
        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();

        // ── Dimensiones del óvalo ──────────────────────────────────────────
        int cx = w / 2;
        int cy = (int)(h * 0.47f);
        int rx = (int)(w * 0.40f);
        int ry = (int)(h * 0.34f);

        RectF ovalRect = new RectF(cx - rx, cy - ry, cx + rx, cy + ry);

        // ── Máscara oscura alrededor del óvalo ─────────────────────────────
        ovalPath.reset();
        ovalPath.addOval(ovalRect, Path.Direction.CW);

        darkPath.reset();
        darkPath.addRect(0, 0, w, h, Path.Direction.CW);
        darkPath.op(ovalPath, Path.Op.DIFFERENCE);
        canvas.drawPath(darkPath, paintDark);

        // ── Color y mensaje según estado ───────────────────────────────────
        String msg;
        int colorBorde;

        if (faceInside) {
            colorBorde = Color.rgb(42, 180, 90);
            msg        = "✓  Listo — presiona capturar";
        } else if (faceGirado) {
            colorBorde = Color.rgb(240, 160, 30); // naranja
            if (anguloGiro < -20f) {
                msg = "Gira tu rostro a la izquierda";
            } else if (anguloGiro > 20f) {
                msg = "Gira tu rostro a la derecha";
            } else {
                msg = "Mira directo a la cámara";
            }
        } else if (faceTooClose) {
            colorBorde = Color.rgb(240, 160, 30);
            msg        = "Aléjate un poco";
        } else if (faceTooFar) {
            colorBorde = Color.rgb(220, 70, 70);
            msg        = "Acércate más al óvalo";
        } else {
            colorBorde = Color.rgb(220, 70, 70);
            msg        = "Ubica tu rostro en el óvalo";
        }

        // ── Guía de ojos dentro del óvalo ─────────────────────────────────
        if (!faceInside && !faceGirado && !dosCara) {
            Paint paintOjo = new Paint(Paint.ANTI_ALIAS_FLAG);
            paintOjo.setStyle(Paint.Style.STROKE);
            paintOjo.setStrokeWidth(3f);
            paintOjo.setColor(Color.argb(80, 255, 255, 255));

            Paint paintPupila = new Paint(Paint.ANTI_ALIAS_FLAG);
            paintPupila.setStyle(Paint.Style.FILL);
            paintPupila.setColor(Color.argb(50, 255, 255, 255));

            float eyeY   = cy - (int)(ry * 0.10f);
            float eyeSep = rx * 0.28f;
            float eyeRx  = rx * 0.18f;
            float eyeRy  = ry * 0.10f;

            RectF ojoIzq = new RectF(
                    cx - eyeSep - eyeRx, eyeY - eyeRy,
                    cx - eyeSep + eyeRx, eyeY + eyeRy);
            canvas.drawOval(ojoIzq, paintPupila);
            canvas.drawOval(ojoIzq, paintOjo);

            RectF ojoDer = new RectF(
                    cx + eyeSep - eyeRx, eyeY - eyeRy,
                    cx + eyeSep + eyeRx, eyeY + eyeRy);
            canvas.drawOval(ojoDer, paintPupila);
            canvas.drawOval(ojoDer, paintOjo);

            Paint paintNariz = new Paint(Paint.ANTI_ALIAS_FLAG);
            paintNariz.setStyle(Paint.Style.STROKE);
            paintNariz.setStrokeWidth(2f);
            paintNariz.setColor(Color.argb(40, 255, 255, 255));
            canvas.drawLine(cx, eyeY + eyeRy * 2,
                    cx, eyeY + eyeRy * 2 + ry * 0.20f, paintNariz);
        }



        // ── Glow suave ─────────────────────────────────────────────────────
        int glowAlpha = faceInside ? 60 : (faceTooClose ? 50 : 60);
        int[] rgb = colorToRGB(colorBorde);
        paintGlow.setColor(Color.argb(glowAlpha, rgb[0], rgb[1], rgb[2]));
        canvas.drawOval(ovalRect, paintGlow);

        // ── Borde principal ────────────────────────────────────────────────
        paintOval.setColor(colorBorde);
        paintOval.setPathEffect(faceInside
                ? null
                : new DashPathEffect(new float[]{20f, 12f}, 0));
        canvas.drawOval(ovalRect, paintOval);

        // ── Esquinas estilo visor ──────────────────────────────────────────
        paintCorner.setColor(colorBorde);
        paintCorner.setStrokeWidth(3f);
        int len = 28;
        // Arriba izquierda
        canvas.drawLine(cx - rx + 2, cy - ry + len + 2, cx - rx + 2, cy - ry + 2, paintCorner);
        canvas.drawLine(cx - rx + 2, cy - ry + 2, cx - rx + len + 2, cy - ry + 2, paintCorner);
        // Arriba derecha
        canvas.drawLine(cx + rx - 2, cy - ry + len + 2, cx + rx - 2, cy - ry + 2, paintCorner);
        canvas.drawLine(cx + rx - 2, cy - ry + 2, cx + rx - len - 2, cy - ry + 2, paintCorner);
        // Abajo izquierda
        canvas.drawLine(cx - rx + 2, cy + ry - len - 2, cx - rx + 2, cy + ry - 2, paintCorner);
        canvas.drawLine(cx - rx + 2, cy + ry - 2, cx - rx + len + 2, cy + ry - 2, paintCorner);
        // Abajo derecha
        canvas.drawLine(cx + rx - 2, cy + ry - len - 2, cx + rx - 2, cy + ry - 2, paintCorner);
        canvas.drawLine(cx + rx - 2, cy + ry - 2, cx + rx - len - 2, cy + ry - 2, paintCorner);

        // ── Texto de instrucción ───────────────────────────────────────────
        paintText.setTextSize(spToPx(14));
        paintText.setColor(Color.WHITE);
        paintText.setAlpha(240);

        float textW = paintText.measureText(msg);
        Paint bgPaint = new Paint();
        bgPaint.setColor(Color.argb(140, 0, 0, 0));
        float textY = cy - ry - 20;
        canvas.drawRoundRect(
                new RectF(cx - textW/2 - 20, textY - 36, cx + textW/2 + 20, textY + 8),
                20, 20, bgPaint);
        canvas.drawText(msg, cx, textY, paintText);

        if (advertenciaLuz != null) {
            String msgLuz;
            switch (advertenciaLuz) {
                case "CONTRALUZ":     msgLuz = "⚠ Mucha luz detrás de ti";       break;
                case "SOBREEXPUESTO": msgLuz = "⚠ Demasiada luz, busca sombra";  break;
                case "MUY_OSCURO":    msgLuz = "⚠ Muy oscuro, busca mejor luz";  break;
                default:              msgLuz = "⚠ Ajusta la iluminación";
            }

            paintText.setTextSize(spToPx(12));
            paintText.setColor(Color.rgb(255, 200, 50));
            paintText.setAlpha(230);

            float msgLuzW = paintText.measureText(msgLuz);
            Paint bgLuz = new Paint();
            bgLuz.setColor(Color.argb(130, 0, 0, 0));
            float luzY = textY + 52;
            canvas.drawRoundRect(
                    new RectF(cx - msgLuzW/2 - 16, luzY - 28, cx + msgLuzW/2 + 16, luzY + 8),
                    16, 16, bgLuz);
            canvas.drawText(msgLuz, cx, luzY, paintText);
        }

        // ── Check cuando está dentro ───────────────────────────────────────
        if (dosCara) {
            colorBorde = Color.rgb(220, 70, 70);
            msg = "Solo una persona a la vez";
        } else if (tieneGafas) {
            colorBorde = Color.rgb(220, 70, 70);
            msg = "Quítate las gafas para continuar";
        }  else if (faceInside) {
            paintCorner.setStrokeWidth(4f);
            paintCorner.setColor(Color.rgb(42, 180, 90));
            canvas.drawLine(cx - 18, cy, cx - 4, cy + 14, paintCorner);
            canvas.drawLine(cx - 4, cy + 14, cx + 20, cy - 12, paintCorner);
            paintCorner.setStrokeWidth(3f);
        }

        // ── Flecha indicadora cuando muy lejos o muy cerca ─────────────────
        if (faceTooFar) {
            // Flecha apuntando hacia adentro (↔ acércate)
            paintCorner.setStrokeWidth(3f);
            paintCorner.setColor(Color.rgb(220, 70, 70));
            // flecha izquierda → derecha desde los lados
            canvas.drawLine(cx - 40, cy + ry + 30, cx, cy + ry + 30, paintCorner);
            canvas.drawLine(cx - 10, cy + ry + 22, cx, cy + ry + 30, paintCorner);
            canvas.drawLine(cx - 10, cy + ry + 38, cx, cy + ry + 30, paintCorner);
        } else if (faceTooClose) {
            // Flecha apuntando hacia afuera (↔ aléjate)
            paintCorner.setStrokeWidth(3f);
            paintCorner.setColor(Color.rgb(240, 160, 30));
            canvas.drawLine(cx, cy + ry + 30, cx + 40, cy + ry + 30, paintCorner);
            canvas.drawLine(cx + 30, cy + ry + 22, cx + 40, cy + ry + 30, paintCorner);
            canvas.drawLine(cx + 30, cy + ry + 38, cx + 40, cy + ry + 30, paintCorner);
        }

        if (modoEnrolar) {
        // ── Barra de progreso ──────────────────────────────────────────────
        int barY = h - dpToPx(100) - 95;
        int barW = (int) (w * 0.55f);
        int barH = 6;
        int barX = cx - barW / 2;
        int gap = 8;
        int segW = (barW - gap * (totalCaptures - 1)) / totalCaptures;


            for (int i = 0; i < totalCaptures; i++) {
                int sx = barX + i * (segW + gap);
                RectF seg = new RectF(sx, barY, sx + segW, barY + barH);
                if (i < captureCount) {
                    paintProgress.setColor(Color.rgb(42, 120, 210));
                } else if (i == captureCount) {
                    paintProgress.setColor(Color.rgb(100, 170, 240));
                } else {
                    paintProgress.setColor(Color.argb(80, 255, 255, 255));
                }
                canvas.drawRoundRect(seg, 4, 4, paintProgress);
            }


        paintText.setTextSize(spToPx(11));
        paintText.setAlpha(180);
        paintText.setColor(Color.rgb(168, 196, 224));
        canvas.drawText("Foto " + (captureCount + 1) + " de " + totalCaptures,
                cx, barY + barH + 22, paintText);
        }

        // ── Chips de consejos ──────────────────────────────────────────────
        dibujarChips(canvas, w, h);
    }

    // Helper para extraer R,G,B de un color int
    private int[] colorToRGB(int color) {
        return new int[]{
                Color.red(color),
                Color.green(color),
                Color.blue(color)
        };
    }

    private void dibujarChips(Canvas canvas, int w, int h) {
        String[] tips = {"☀ Buena luz", "👤 Sin lentes", "🤚 Quieto"};

        Paint chipBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        chipBg.setColor(Color.argb(70, 255, 255, 255));

        Paint chipText = new Paint(Paint.ANTI_ALIAS_FLAG);
        chipText.setColor(Color.argb(220, 255, 255, 255));
        chipText.setTextAlign(Paint.Align.CENTER);
        chipText.setTextSize(spToPx(10));
        chipText.setTypeface(Typeface.DEFAULT);

        int chipH  = 30;
        // ✅ subir por encima de la barra inferior (100dp) + barra de progreso (80px) + margen
        int chipY  = h - dpToPx(100) - 50;

        float[] widths = new float[tips.length];
        int totalW = 0;
        for (int i = 0; i < tips.length; i++) {
            widths[i] = chipText.measureText(tips[i]) + 32;
            totalW += (int) widths[i];
        }
        totalW += 10 * (tips.length - 1);

        int startX = w / 2 - totalW / 2;
        for (int i = 0; i < tips.length; i++) {
            RectF chip = new RectF(startX, chipY - chipH / 2f,
                    startX + widths[i], chipY + chipH / 2f);
            canvas.drawRoundRect(chip, 15, 15, chipBg);
            canvas.drawText(tips[i], startX + widths[i] / 2f,
                    chipY + spToPx(4), chipText);
            startX += (int) widths[i] + 10;
        }
    }
    private float spToPx(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }

    private int dpToPx(int dp) {
        return (int)(dp * getResources().getDisplayMetrics().density);
    }

    public void setModoEnrolar(boolean enrolar) {
        this.modoEnrolar = enrolar;
        postInvalidate();
    }

    public void setFaceGirado(float angleY) {
        bufferFilled = 0;
        bufferIndex  = 0;
        this.faceInside   = false;
        this.faceTooClose = false;
        this.faceTooFar   = false;
        this.faceGirado   = true;
        this.anguloGiro   = angleY;
        postInvalidate();
    }

    public void setAdvertenciaLuz(String advertencia) {
        this.advertenciaLuz = advertencia;
        postInvalidate();
    }

    public void setDosCara(boolean dos) {
        this.dosCara = dos;
        if (dos) {
            bufferFilled = 0;
            bufferIndex  = 0;
            faceInside   = false;
        }
        postInvalidate();
    }

    public void setGafas(boolean gafas) {
        this.tieneGafas = gafas;
        if (gafas) {
            bufferFilled = 0;
            bufferIndex  = 0;
            faceInside   = false;
        }
        postInvalidate();
    }
}