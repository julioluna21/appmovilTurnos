package com.example.myapplication;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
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
    public Funsiones(){

    }

    //detectar que el rostro este dentro del ovalo
    public boolean isInsideOval(Rect faceBounds, FaceGuideOverlay faceGuideOverlay) {
        int faceCenterX = faceBounds.centerX();
        int faceCenterY = faceBounds.centerY();

        int width  = faceGuideOverlay.getWidth();
        int height = faceGuideOverlay.getHeight();

        //  Exactamente igual que onDraw
        int centerX = width / 2;
        int centerY = height / 2;

        int ovalWidth  = (int)(width * 0.55f);
        int ovalHeight = (int)(height * 0.45f);

        int ovalLeft   = centerX - ovalWidth / 2;
        int ovalTop    = centerY - ovalHeight / 2;
        int ovalRight  = centerX + ovalWidth / 2;
        int ovalBottom = centerY + ovalHeight / 2;

        return faceCenterX >= ovalLeft && faceCenterX <= ovalRight &&
                faceCenterY >= ovalTop  && faceCenterY <= ovalBottom;
    }

    //normalizacion para imagen sin l2Normalize la
    // distancia entre embeddings puede ser grande por culpa de la iluminación aunque sea
    // la misma persona. Con l2Normalize eso deja de afectar y la comparación es más precisa.
    public float[] l2Normalize(float[] embedding) {
        float[] result = new float[embedding.length];
        float sum = 0f;
        for (float v : embedding) sum += v * v;
        float norm = (float) Math.sqrt(sum);
        for (int i = 0; i < embedding.length; i++) {
            result[i] = embedding[i] / norm;
        }
        return result;
    }

    //promedio
    public float[] calcularPromedio(float[][] embeddings) {

        int size = embeddings[0].length;
        float[] promedio = new float[size];

        for (int i = 0; i < size; i++) {

            float suma = 0f;

            for (int j = 0; j < 4; j++) {
                suma += embeddings[j][i];
            }

            promedio[i] = suma / 4f;
        }

        return promedio;
    }

    //convierte el areglo que esta en estring en la bd en un areglo
    public float[] convertirStringAFloatArray(String str) {
        // El parámetro 'str' corresponde a UNA embedding (un bloque entre ';')
        String[] values = str.split(",");
        float[] result = new float[values.length];

        for (int i = 0; i < values.length; i++) {
            try {
                result[i] = Float.parseFloat(values[i].trim());
            } catch (NumberFormatException e) {
                result[i] = 0f; // en caso de error, asigna 0
            }
        }

        return result;
    }

    //separa los Embeddings de las fotos guardados en la bd
    public float[][] convertirMultiplesEmbeddings(String str) {
        String[] bloques = str.split(";");
        float[][] result = new float[bloques.length][];

        for (int i = 0; i < bloques.length; i++) {
            result[i] = convertirStringAFloatArray(bloques[i]);
        }

        return result;
    }


//cosineSimilarity mide qué tan paralelas son las dos flechas Embeddings
    public float cosineSimilarity(float[] a, float[] b) {
        float dot = 0f, normA = 0f, normB = 0f;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return (float)(dot / (Math.sqrt(normA) * Math.sqrt(normB)));
    }


    //calculateDistance mide qué tan separadas están las dos flechas en el espacio Embeddings
    public float calculateDistance(float[] emb1, float[] emb2) {

        float sum = 0f;

        for (int i = 0; i < emb1.length; i++) {
            float diff = emb1[i] - emb2[i];
            sum += diff * diff;
        }

        return (float) Math.sqrt(sum);
    }

    //convierte una imagen (Bitmap) en un array de números que el modelo MobileFaceNet puede entender.
    public float[][][][] convertBitmapToFloat(Bitmap bitmap) {
        float[][][][] input = new float[1][112][112][3];

        for (int y = 0; y < 112; y++) {
            for (int x = 0; x < 112; x++) {
                int pixel = bitmap.getPixel(x, y);

                //  Normalización correcta para MobileFaceNet
                input[0][y][x][0] = (((pixel >> 16) & 0xFF) - 127.5f) / 128.0f;  // R
                input[0][y][x][1] = (((pixel >> 8)  & 0xFF) - 127.5f) / 128.0f;  // G
                input[0][y][x][2] = (( pixel        & 0xFF) - 127.5f) / 128.0f;  // B
            }
        }

        return input;
    }

    //poner en gris la foto
    public Bitmap toGrayscale(Bitmap src) {
        int width = src.getWidth();
        int height = src.getHeight();

        Bitmap grayBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(grayBitmap);
        Paint paint = new Paint();

        ColorMatrix colorMatrix = new ColorMatrix();
        colorMatrix.setSaturation(0); // elimina el color

        ColorMatrixColorFilter filter = new ColorMatrixColorFilter(colorMatrix);
        paint.setColorFilter(filter);

        canvas.drawBitmap(src, 0, 0, paint);
        return grayBitmap;
    }

    //convierte la imagen cruda que viene de la cámara en un Bitmap que Android puede manejar normalmente.
    public Bitmap mediaImageToBitmap(android.media.Image mediaImage) {
        try {
            android.media.Image.Plane[] planes = mediaImage.getPlanes();
            ByteBuffer yBuffer = planes[0].getBuffer();
            ByteBuffer uBuffer = planes[1].getBuffer();
            ByteBuffer vBuffer = planes[2].getBuffer();

            int ySize = yBuffer.remaining();
            int uSize = uBuffer.remaining();
            int vSize = vBuffer.remaining();

            byte[] nv21 = new byte[ySize + uSize + vSize];
            yBuffer.get(nv21, 0, ySize);
            vBuffer.get(nv21, ySize, vSize);         // V primero → formato NV21
            uBuffer.get(nv21, ySize + vSize, uSize);

            YuvImage yuvImage = new YuvImage(
                    nv21, ImageFormat.NV21,
                    mediaImage.getWidth(), mediaImage.getHeight(), null
            );
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            yuvImage.compressToJpeg(
                    new Rect(0, 0, mediaImage.getWidth(), mediaImage.getHeight()),
                    100, out
            );
            byte[] imageBytes = out.toByteArray();
            return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);

        } catch (Exception e) {
            Log.e("BITMAP", "Error convirtiendo YUV a Bitmap: " + e.getMessage(), e);
            return null;
        }
    }

}
