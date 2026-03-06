package com.example.myapplication;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

public class FaceGuideOverlay extends View {

    private Paint paint;
    private boolean faceInside = false; // estado: rostro dentro o no

    public FaceGuideOverlay(Context context) {
        super(context);
        init();
    }

    public FaceGuideOverlay(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FaceGuideOverlay(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    /* private void init() {
        paint = new Paint();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setAntiAlias(true);
        updateColor();
    }*/

    private void init() {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null); // ✅ necesario para PorterDuff.CLEAR
        paint = new Paint();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setAntiAlias(true);
        updateColor();
    }

    // Método para actualizar el estado desde tu lógica de detección
    public void setFaceInside(boolean inside) {
        this.faceInside = inside;
        updateColor();
        invalidate(); // redibuja la vista
    }

    private void updateColor() {
        if (faceInside) {
            paint.setColor(Color.GREEN); // rostro dentro → verde
        } else {
            paint.setColor(Color.RED);   // rostro fuera → rojo
        }
    }

    @Override
    /*protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        // ✅ Óvalo más pequeño - ocupa ~50% del ancho y ~40% del alto
        int centerX = width / 2;
        int centerY = height / 2;

        int ovalWidth  = (int)(width * 0.55f);   // 55% del ancho
        int ovalHeight = (int)(height * 0.45f);  // 45% del alto

        int ovalLeft   = centerX - ovalWidth / 2;
        int ovalTop    = centerY - ovalHeight / 2;
        int ovalRight  = centerX + ovalWidth / 2;
        int ovalBottom = centerY + ovalHeight / 2;

        canvas.drawOval(ovalLeft, ovalTop, ovalRight, ovalBottom, paint);
    }*/

    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        int centerX = width / 2;
        int centerY = height / 2;

        int ovalWidth  = (int)(width * 0.55f);
        int ovalHeight = (int)(height * 0.45f);

        int ovalLeft   = centerX - ovalWidth / 2;
        int ovalTop    = centerY - ovalHeight / 2;
        int ovalRight  = centerX + ovalWidth / 2;
        int ovalBottom = centerY + ovalHeight / 2;

        // ✅ 1. Dibujar overlay gris oscuro sobre toda la pantalla
        Paint overlayPaint = new Paint();
        overlayPaint.setColor(Color.argb(150, 0, 0, 0)); // negro semitransparente
        canvas.drawRect(0, 0, width, height, overlayPaint);

        // ✅ 2. "Borrar" el óvalo para que quede transparente
        Paint clearPaint = new Paint();
        clearPaint.setXfermode(new android.graphics.PorterDuffXfermode(
                android.graphics.PorterDuff.Mode.CLEAR));
        canvas.drawOval(ovalLeft, ovalTop, ovalRight, ovalBottom, clearPaint);

        // ✅ 3. Dibujar el borde del óvalo encima
        canvas.drawOval(ovalLeft, ovalTop, ovalRight, ovalBottom, paint);
    }

}
