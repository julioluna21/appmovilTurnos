package com.example.myapplication;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.ImageFormat;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;


public class Funsiones {

    public Funsiones() {}

    // ─── OVERLAY ────────────────────────────────────────────────────────────────

    public boolean isInsideOval(Rect faceBounds, FaceGuideOverlay faceGuideOverlay) {
        int faceCenterX = faceBounds.centerX();
        int faceCenterY = faceBounds.centerY();

        int width   = faceGuideOverlay.getWidth();
        int height  = faceGuideOverlay.getHeight();
        int centerX = width  / 2;
        int centerY = height / 2;

        int ovalWidth  = (int)(width  * 0.55f);
        int ovalHeight = (int)(height * 0.45f);

        int ovalLeft   = centerX - ovalWidth  / 2;
        int ovalTop    = centerY - ovalHeight / 2;
        int ovalRight  = centerX + ovalWidth  / 2;
        int ovalBottom = centerY + ovalHeight / 2;

        return faceCenterX >= ovalLeft && faceCenterX <= ovalRight
                && faceCenterY >= ovalTop  && faceCenterY <= ovalBottom;
    }

    // ─── NORMALIZACIÓN L2 ───────────────────────────────────────────────────────

    public float[] l2Normalize(float[] embedding) {
        float[] result = new float[embedding.length];
        float sum = 0f;
        for (float v : embedding) sum += v * v;
        float norm = (float) Math.sqrt(sum);
        if (norm < 1e-10f) return embedding; // evitar división por cero
        for (int i = 0; i < embedding.length; i++) {
            result[i] = embedding[i] / norm;
        }
        return result;
    }

    // ─── PROMEDIO DE EMBEDDINGS ─────────────────────────────────────────────────

    public float[] calcularPromedio(float[][] embeddings) {
        int size = embeddings[0].length;
        float[] promedio = new float[size];
        for (int i = 0; i < size; i++) {
            float suma = 0f;
            for (float[] emb : embeddings) suma += emb[i];
            promedio[i] = suma / embeddings.length;
        }
        return promedio;
    }

    // ─── CONVERSIÓN STRING ↔ EMBEDDINGS ────────────────────────────────────────

    public float[] convertirStringAFloatArray(String str) {
        String[] values = str.split(",");
        float[] result = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            try {
                result[i] = Float.parseFloat(values[i].trim());
            } catch (NumberFormatException e) {
                result[i] = 0f;
            }
        }
        return result;
    }

    public float[][] convertirMultiplesEmbeddings(String str) {
        String[] bloques = str.split(";");
        float[][] result = new float[bloques.length][];
        for (int i = 0; i < bloques.length; i++) {
            result[i] = convertirStringAFloatArray(bloques[i]);
        }
        return result;
    }

    // ─── MÉTRICAS DE SIMILITUD ──────────────────────────────────────────────────

    public float cosineSimilarity(float[] a, float[] b) {
        float dot = 0f, normA = 0f, normB = 0f;
        for (int i = 0; i < a.length; i++) {
            dot   += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        float denom = (float)(Math.sqrt(normA) * Math.sqrt(normB));
        if (denom < 1e-10f) return 0f; // evitar NaN
        return dot / denom;
    }

    public float calculateDistance(float[] emb1, float[] emb2) {
        float sum = 0f;
        for (int i = 0; i < emb1.length; i++) {
            float diff = emb1[i] - emb2[i];
            sum += diff * diff;
        }
        return (float) Math.sqrt(sum);
    }

    // ─── CONVERSIÓN BITMAP → INPUT TENSOR ──────────────────────────────────────
    // FIX: getPixels() de una sola vez (10x más rápido que getPixel en loop)
    // FIX: normalización correcta /127.5f en resta Y división (antes era /128.0f)

    /* viejo tflite normal public float[][][][] convertBitmapToFloat(Bitmap bitmap) {
        float[][][][] input = new float[1][112][112][3];
        int[] pixels = new int[112 * 112];
        bitmap.getPixels(pixels, 0, 112, 0, 0, 112, 112);

        for (int y = 0; y < 112; y++) {
            for (int x = 0; x < 112; x++) {
                int pixel = pixels[y * 112 + x];
                int r = (pixel >> 16) & 0xFF;
                int g = (pixel >> 8)  & 0xFF;
                int b =  pixel        & 0xFF;

                // Convertir a gris — elimina variación de color por tipo de luz
                float gris = (0.299f * r + 0.587f * g + 0.114f * b);
                float norm = (gris - 127.5f) / 127.5f;

                // Mismo valor en los 3 canales
                input[0][y][x][0] = norm;
                input[0][y][x][1] = norm;
                input[0][y][x][2] = norm;
            }
        }
        return input;
    }*/

    public float[][][][] convertBitmapToFloat(Bitmap bitmap) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        float[][][][] input = new float[1][160][160][3]; // ← 160
        int[] pixels = new int[w * h];
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h);

        for (int y = 0; y < 160; y++) {           // ← 160
            for (int x = 0; x < 160; x++) {       // ← 160
                int sx = Math.min(x, w - 1);
                int sy = Math.min(y, h - 1);
                int pixel = pixels[sy * w + sx];
                int r = (pixel >> 16) & 0xFF;
                int g = (pixel >> 8)  & 0xFF;
                int b =  pixel        & 0xFF;

                float gris = (0.299f * r + 0.587f * g + 0.114f * b);
                float norm = (gris - 127.5f) / 127.5f;

                input[0][y][x][0] = norm;
                input[0][y][x][1] = norm;
                input[0][y][x][2] = norm;
            }
        }
        return input;
    }

    // ─── MEJORA DE CONTRASTE ADAPTIVO ──────────────────────────────────────────
    // Corrige imágenes oscuras, contraluz y sombras sin alterar el rostro
    // Úsalo justo antes de escalar a 112x112

    public Bitmap normalizarBrillo(Bitmap original) {
        int width  = original.getWidth();
        int height = original.getHeight();

        int[] pixels = new int[width * height];
        original.getPixels(pixels, 0, width, 0, 0, width, height);

        // Calcular brillo promedio (canal Y aproximado)
        long sumaL = 0;
        for (int p : pixels) {
            int r = (p >> 16) & 0xFF;
            int g = (p >> 8)  & 0xFF;
            int b =  p        & 0xFF;
            sumaL += (int)(0.299f * r + 0.587f * g + 0.114f * b);
        }
        float brilloPromedio = sumaL / (float) pixels.length;

        // Si el brillo ya es aceptable (entre 80 y 180), no tocar
        if (brilloPromedio >= 80f && brilloPromedio <= 180f) return original;

        // Calcular factor de corrección para llevar brillo al target (128)
        float target = 128f;
        float scale  = target / (brilloPromedio + 1f);   // +1 evita /0
        float offset = 0f;

        // Limitar escala para no sobreexponerbi subexponer
        scale = Math.max(0.5f, Math.min(scale, 2.2f));

        Bitmap resultado = original.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas    = new Canvas(resultado);
        Paint  paint     = new Paint();

        ColorMatrix cm = new ColorMatrix(new float[]{
                scale, 0,     0,     0, offset,
                0,     scale, 0,     0, offset,
                0,     0,     scale, 0, offset,
                0,     0,     0,     1, 0
        });
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(original, 0, 0, paint);
        return resultado;
    }

    // ─── VALIDACIÓN DE CALIDAD DE IMAGEN ───────────────────────────────────────
    // Retorna false si la imagen es demasiado oscura, blanca o borrosa

    public boolean esBitmapValido(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] pixels = new int[w * h];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);

        long sumaL = 0;
        long sumaVarianza = 0;
        int total = pixels.length;

        for (int p : pixels) {
            int r = (p >> 16) & 0xFF;
            int g = (p >> 8)  & 0xFF;
            int b =  p        & 0xFF;
            int lum = (int)(0.299f * r + 0.587f * g + 0.114f * b);
            sumaL += lum;
        }
        float brilloPromedio = sumaL / (float) total;

        // Segunda pasada: varianza (mide si hay detalle / contraste)
        for (int p : pixels) {
            int r = (p >> 16) & 0xFF;
            int g = (p >> 8)  & 0xFF;
            int b =  p        & 0xFF;
            int lum = (int)(0.299f * r + 0.587f * g + 0.114f * b);
            float diff = lum - brilloPromedio;
            sumaVarianza += (long)(diff * diff);
        }
        float varianza = sumaVarianza / (float) total;
        float stddev   = (float) Math.sqrt(varianza); // desviación estándar

        Log.d("CALIDAD", "Brillo: " + brilloPromedio + " | StdDev: " + stddev);

        // Imagen muy oscura o sobreexpuesta
        if (brilloPromedio < 25f || brilloPromedio > 230f) return false;

        // Imagen demasiado plana = borrosa o sin textura (stddev baja)
        if (stddev < 15f) return false;

        return true;
    }

    // ─── CONVERSIÓN YUV → BITMAP ────────────────────────────────────────────────
    // FIX: orden NV21 corregido (el original mezclaba U y V incorrectamente)

    public Bitmap mediaImageToBitmap(android.media.Image mediaImage) {
        try {
            android.media.Image.Plane[] planes = mediaImage.getPlanes();
            ByteBuffer yBuffer = planes[0].getBuffer();
            ByteBuffer uBuffer = planes[1].getBuffer(); // U (Cb)
            ByteBuffer vBuffer = planes[2].getBuffer(); // V (Cr)

            int ySize = yBuffer.remaining();
            int uSize = uBuffer.remaining();
            int vSize = vBuffer.remaining();

            // NV21 = Y + (V,U intercalados)
            // YUV_420_888 de CameraX tiene U en plane[1] y V en plane[2]
            // Para NV21 necesitamos Y luego V luego U (intercalados byte a byte)
            byte[] nv21 = new byte[ySize + uSize + vSize];

            // Copiar plano Y completo
            yBuffer.get(nv21, 0, ySize);

            // Intercalar V y U byte a byte para NV21 correcto
            byte[] uBytes = new byte[uSize];
            byte[] vBytes = new byte[vSize];
            uBuffer.get(uBytes);
            vBuffer.get(vBytes);

            // CameraX YUV_420_888: U y V pueden tener pixelStride=2 (ya intercalados)
            // En ese caso vBuffer ya contiene el canal VU intercalado
            int pixelStride = planes[1].getPixelStride();
            if (pixelStride == 2) {
                // Planos ya intercalados — copiar V directamente (contiene VU)
                System.arraycopy(vBytes, 0, nv21, ySize, vSize);
            } else {
                // Intercalar manualmente V,U
                for (int i = 0; i < vSize; i++) {
                    nv21[ySize + i * 2]     = vBytes[i];
                    nv21[ySize + i * 2 + 1] = uBytes[i];
                }
            }

            YuvImage yuvImage = new YuvImage(
                    nv21, ImageFormat.NV21,
                    mediaImage.getWidth(), mediaImage.getHeight(), null
            );
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            yuvImage.compressToJpeg(
                    new Rect(0, 0, mediaImage.getWidth(), mediaImage.getHeight()),
                    100, out
            );
            byte[] bytes = out.toByteArray();
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);

        } catch (Exception e) {
            Log.e("BITMAP", "Error YUV→Bitmap: " + e.getMessage(), e);
            return null;
        }
    }

    // ─── ESCALA DE GRISES (opcional) ───────────────────────────────────────────

    public Bitmap toGrayscale(Bitmap src) {
        Bitmap grayBitmap = Bitmap.createBitmap(
                src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(grayBitmap);
        Paint  paint  = new Paint();
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0);
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(src, 0, 0, paint);
        return grayBitmap;
    }

    public String validarIluminacion(Bitmap bmp, Rect faceRect) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] pixels = new int[w * h];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);

        long sumaRostro = 0, sumaFondo = 0;
        int countRostro = 0, countFondo = 0;
        int pixelesSobreexpuestos = 0;

        // Analizar solo la mitad superior del fondo (donde suele estar la ventana/luz)
        int limiteAnalisis = h / 2;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p   = pixels[y * w + x];
                int r   = (p >> 16) & 0xFF;
                int g   = (p >> 8)  & 0xFF;
                int b   =  p        & 0xFF;
                int lum = (int)(0.299f * r + 0.587f * g + 0.114f * b);

                boolean enRostro = faceRect != null
                        && x >= faceRect.left && x <= faceRect.right
                        && y >= faceRect.top  && y <= faceRect.bottom;

                if (enRostro) {
                    sumaRostro += lum;
                    countRostro++;
                } else {
                    // Solo fondo de la mitad superior para detectar ventanas/luz detrás
                    if (y < limiteAnalisis) {
                        sumaFondo += lum;
                        countFondo++;
                        if (lum > 215) pixelesSobreexpuestos++; // ← bajado de 220 a 2015
                    }
                }
            }
        }

        float brilloRostro = countRostro > 0 ? sumaRostro / (float) countRostro : 128f;
        float brilloFondo  = countFondo  > 0 ? sumaFondo  / (float) countFondo  : 128f;
        float pctSobreexp  = countFondo  > 0 ? pixelesSobreexpuestos / (float) countFondo : 0f;

        Log.d("LUZ", "Rostro: " + brilloRostro
                + " | Fondo: "   + brilloFondo
                + " | Sobreexp: " + (pctSobreexp * 100) + "%");

        // Contraluz real — diferencia muy grande entre fondo y rostro
        if (brilloFondo - brilloRostro > 70f && pctSobreexp > 0.20f) {
            return "CONTRALUZ";
        }

// Fondo realmente sobreexpuesto (ventana directa, sol)
        if (pctSobreexp > 0.45f || brilloFondo > 210f) {
            return "SOBREEXPUESTO";
        }

// Rostro muy oscuro
        if (brilloRostro < 40f) {
            return "MUY_OSCURO";
        }

        return null;
    }

    public Bitmap normalizarParaModelo(Bitmap bitmap) {
        // Paso 1: escala de grises
        Bitmap gris = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(gris);
        Paint paint = new Paint();
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0); // quita el color
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(bitmap, 0, 0, paint);

        // Paso 2: ecualización de histograma — normaliza brillo/contraste
        int[] pixels = new int[gris.getWidth() * gris.getHeight()];
        gris.getPixels(pixels, 0, gris.getWidth(), 0, 0, gris.getWidth(), gris.getHeight());

        int[] histograma = new int[256];
        for (int pixel : pixels) {
            int valor = Color.red(pixel); // en gris R=G=B
            histograma[valor]++;
        }

        // CDF acumulada
        int[] cdf = new int[256];
        cdf[0] = histograma[0];
        for (int i = 1; i < 256; i++) {
            cdf[i] = cdf[i - 1] + histograma[i];
        }

        int cdfMin = 0;
        for (int i = 0; i < 256; i++) {
            if (cdf[i] > 0) { cdfMin = cdf[i]; break; }
        }

        int total = pixels.length;
        int[] lut = new int[256];
        for (int i = 0; i < 256; i++) {
            lut[i] = Math.round((float)(cdf[i] - cdfMin) / (total - cdfMin) * 255);
            lut[i] = Math.max(0, Math.min(255, lut[i]));
        }

        // Aplicar LUT
        for (int i = 0; i < pixels.length; i++) {
            int v = lut[Color.red(pixels[i])];
            pixels[i] = Color.rgb(v, v, v);
        }

        gris.setPixels(pixels, 0, gris.getWidth(), 0, 0, gris.getWidth(), gris.getHeight());
        return gris;
    }

    public Bitmap aplicarCLAHE(Bitmap bitmap, int gridSize, float clipLimit) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();

        int[] pixels = new int[w * h];
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h);

        // Convertir a gris
        int[] gris = new int[w * h];
        for (int i = 0; i < pixels.length; i++) {
            int r = Color.red(pixels[i]);
            int g = Color.green(pixels[i]);
            int b = Color.blue(pixels[i]);
            gris[i] = (int)(0.299f * r + 0.587f * g + 0.114f * b);
        }

        int cellW = w / gridSize;
        int cellH = h / gridSize;

        // LUT por cada celda
        int[][][] luts = new int[gridSize][gridSize][256];

        for (int gy = 0; gy < gridSize; gy++) {
            for (int gx = 0; gx < gridSize; gx++) {
                int[] hist = new int[256];
                int x0 = gx * cellW;
                int y0 = gy * cellH;
                int x1 = Math.min(x0 + cellW, w);
                int y1 = Math.min(y0 + cellH, h);
                int count = 0;

                for (int y = y0; y < y1; y++) {
                    for (int x = x0; x < x1; x++) {
                        hist[gris[y * w + x]]++;
                        count++;
                    }
                }

                // Clip limit — evita sobreamplicar zonas uniformes
                int clip = (int)(clipLimit * count / 256);
                int exceso = 0;
                for (int i = 0; i < 256; i++) {
                    if (hist[i] > clip) {
                        exceso += hist[i] - clip;
                        hist[i] = clip;
                    }
                }
                // Redistribuir exceso uniformemente
                int redistribuir = exceso / 256;
                for (int i = 0; i < 256; i++) {
                    hist[i] += redistribuir;
                }

                // CDF → LUT
                int[] cdf = new int[256];
                cdf[0] = hist[0];
                for (int i = 1; i < 256; i++) {
                    cdf[i] = cdf[i - 1] + hist[i];
                }
                int cdfMin = 0;
                for (int i = 0; i < 256; i++) {
                    if (cdf[i] > 0) { cdfMin = cdf[i]; break; }
                }
                for (int i = 0; i < 256; i++) {
                    luts[gy][gx][i] = Math.max(0, Math.min(255,
                            Math.round((float)(cdf[i] - cdfMin) / (count - cdfMin) * 255)));
                }
            }
        }

        // Interpolación bilineal entre celdas
        int[] resultado = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float gxf = (float)x / cellW - 0.5f;
                float gyf = (float)y / cellH - 0.5f;

                int gx0 = Math.max(0, (int)gxf);
                int gy0 = Math.max(0, (int)gyf);
                int gx1 = Math.min(gridSize - 1, gx0 + 1);
                int gy1 = Math.min(gridSize - 1, gy0 + 1);

                float tx = gxf - gx0;
                float ty = gyf - gy0;

                int v = gris[y * w + x];

                float v00 = luts[gy0][gx0][v];
                float v10 = luts[gy0][gx1][v];
                float v01 = luts[gy1][gx0][v];
                float v11 = luts[gy1][gx1][v];

                int vFinal = Math.round(
                        (1-ty) * ((1-tx)*v00 + tx*v10) +
                                ty     * ((1-tx)*v01 + tx*v11)
                );
                vFinal = Math.max(0, Math.min(255, vFinal));
                resultado[y * w + x] = Color.rgb(vFinal, vFinal, vFinal);
            }
        }

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(resultado, 0, w, 0, 0, w, h);
        return out;
    }

}