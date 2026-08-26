package com.example.myapplication;

import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.YuvImage;
import android.media.Image;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;


import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Calendar;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.json.JSONException;
import org.json.JSONObject;
import org.tensorflow.lite.Interpreter;

import android.location.Location;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;


public class MainActivity extends AppCompatActivity {

    private PreviewView previewView;
    private ImageCapture imageCapture;
    private ExecutorService cameraExecutor;
    private static final int CAMERA_PERMISSION_CODE = 100;
    private FaceDetector faceDetector;
    private Interpreter tflite;
    private DatabaseHelper dbHelper;
    private int consecutivo=0;
    private Rect ultimoFaceRect = null;
    private boolean isEnrolling = false;
    private int captureCount = 0;
    private static final String[] instrucciones = {
            "Mira directo a la cámara",
            "Gira levemente a la izquierda",
            "Gira levemente a la derecha",
            "Inclina levemente la cabeza"
    };
    private int frameCount = 0;
    private float[][] embeddingsBuffer = new float[4][512];
    private FaceGuideOverlay faceGuideOverlay;

    private Funsiones funsion=new Funsiones();

    private String nombre, cedulaU, endpoint;

    private ImageAnalysis imageAnalysis;

    private FusedLocationProviderClient fusedLocationClient;

    private  Parametros  parametros =new Parametros();

    private AlertDialog loadingDialog;

    private Calendar calendar = Calendar.getInstance();

    FaceDetectorOptions options = new FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .enableTracking()
            .build();


    private final ImageAnalysis.Analyzer faceAnalyzer = imageProxy -> {
        @SuppressWarnings("UnsafeOptInUsageError")
        Image mediaImage = imageProxy.getImage();
        if (mediaImage != null) {
            InputImage image = InputImage.fromMediaImage(
                    mediaImage,
                    imageProxy.getImageInfo().getRotationDegrees()
            );

            faceDetector.process(image)
                    .addOnSuccessListener(faces -> {
                        if (faces.size() > 1) {
                            ultimoFaceRect = null;
                            faceGuideOverlay.setFaceRect(null, 0, 0);
                            faceGuideOverlay.setDosCara(true);
                            imageProxy.close();
                            return;
                        }
                        faceGuideOverlay.setDosCara(false);

                        if (!faces.isEmpty()) {
                            Face face = faces.get(0); // solo el primer rostro
                            Rect bounds = face.getBoundingBox();

                            float scaleX = (float) faceGuideOverlay.getWidth()  / imageProxy.getWidth();
                            float scaleY = (float) faceGuideOverlay.getHeight() / imageProxy.getHeight();

                            Rect scaledBounds = new Rect(
                                    (int)(bounds.left   * scaleX),
                                    (int)(bounds.top    * scaleY),
                                    (int)(bounds.right  * scaleX),
                                    (int)(bounds.bottom * scaleY)
                            );

                            // ── Validar que el rostro esté de frente ──────────────────
                            // headEulerAngleY: rotación horizontal (-izq / +der)
                            // headEulerAngleX: inclinación arriba/abajo
                            float angleY = face.getHeadEulerAngleY(); // izq/der
                            float angleX = face.getHeadEulerAngleX(); // arriba/abajo

                            boolean deFrente = Math.abs(angleY) < 22f   // máx 20° a los lados
                                    && Math.abs(angleX) < 18f;  // máx 15° arriba/abajo

                            if (deFrente) {
                                ultimoFaceRect = scaledBounds;
                                faceGuideOverlay.setFaceRect(scaledBounds, angleY, angleX); // ← 3 parámetros
                            } else {
                                ultimoFaceRect = null;
                                faceGuideOverlay.setFaceGirado(angleY);
                            }

                            runOnUiThread(() -> {
                                frameCount++;
                                if (frameCount % 10 == 0) {
                                    Bitmap previewBmp = previewView.getBitmap();
                                    if (previewBmp != null) {
                                        // Escalar el faceRect al tamaño del bitmap del preview
                                        Rect rectEscalado = null;
                                        if (ultimoFaceRect != null && previewBmp.getWidth() > 0) {
                                            float sx = previewBmp.getWidth()  / (float) faceGuideOverlay.getWidth();
                                            float sy = previewBmp.getHeight() / (float) faceGuideOverlay.getHeight();
                                            rectEscalado = new Rect(
                                                    (int)(ultimoFaceRect.left   * sx),
                                                    (int)(ultimoFaceRect.top    * sy),
                                                    (int)(ultimoFaceRect.right  * sx),
                                                    (int)(ultimoFaceRect.bottom * sy)
                                            );
                                        }
                                        String luzStatus = funsion.validarIluminacion(previewBmp, rectEscalado);
                                        faceGuideOverlay.setAdvertenciaLuz(luzStatus);
                                        previewBmp.recycle();
                                    }
                                }
                            });

                        } else {
                            faceGuideOverlay.setFaceRect(null,0,0);
                        }
                        imageProxy.close();
                    })
                    .addOnFailureListener(e -> {
                        faceGuideOverlay.setFaceRect(null,0,0);
                        imageProxy.close();
                    });
        } else {
            imageProxy.close();
        }
    };




    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        //  PRIMERO — inicializar TODAS las vistas
        previewView      = findViewById(R.id.previewView);
        faceGuideOverlay = findViewById(R.id.faceGuideOverlay);
        ImageButton btnCapture = findViewById(R.id.btnCapture);
        LinearLayout btnVolver = findViewById(R.id.btnVolver);

        //  SEGUNDO — inicializar servicios
        dbHelper            = new DatabaseHelper(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        cameraExecutor      = Executors.newSingleThreadExecutor();
        loadModel();

        //  TERCERO — ahora sí la lógica de modo (faceGuideOverlay ya no es null)
        String modo = getIntent().getStringExtra("modo");
        if ("marcacion".equals(modo)) {
            isEnrolling = false;
            faceGuideOverlay.setModoEnrolar(false);
            Toast.makeText(this, "Modo Marcación activo", Toast.LENGTH_SHORT).show();
        } else {
            isEnrolling  = true;
            captureCount = 0;
            nombre       = "";
            cedulaU      = "";
            faceGuideOverlay.setModoEnrolar(true);
            faceGuideOverlay.setCaptureCount(0);
            pedirNombre();
            Toast.makeText(this, "Modo Enrolar: toma 4 fotos", Toast.LENGTH_SHORT).show();
        }

        //  CUARTO — detector de rostros
        faceDetector = FaceDetection.getClient(options);

        //  QUINTO — permisos y cámara
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        } else {
            startCamera();
        }

        //  SEXTO — listeners de botones
        btnCapture.setOnClickListener(v -> {
            if (!faceGuideOverlay.isFaceInside()) {
                Toast.makeText(this, "Ubica bien tu rostro antes de capturar",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            imageAnalysis.clearAnalyzer();
            takePhoto();
            new Handler(Looper.getMainLooper()).postDelayed(() ->
                    imageAnalysis.setAnalyzer(cameraExecutor, faceAnalyzer), 500);
        });

        btnVolver.setOnClickListener(v -> finish());
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                // Preview
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // ImageAnalysis (overlay en tiempo real)
                 imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, imageProxy -> {
                    @SuppressWarnings("UnsafeOptInUsageError")
                    Image mediaImage = imageProxy.getImage();
                    if (mediaImage != null) {
                        InputImage image = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.getImageInfo().getRotationDegrees()
                        );

                        faceDetector.process(image)
                                .addOnSuccessListener(faces -> {
                                    if (faces.size() > 1) {
                                        ultimoFaceRect = null;
                                        faceGuideOverlay.setFaceRect(null, 0, 0);
                                        faceGuideOverlay.setDosCara(true);
                                        imageProxy.close();
                                        return;
                                    }
                                    faceGuideOverlay.setDosCara(false);
                                    if (!faces.isEmpty()) {
                                        Face face = faces.get(0); // solo el primer rostro
                                        Rect bounds = face.getBoundingBox();

                                        float scaleX = (float) faceGuideOverlay.getWidth()  / imageProxy.getWidth();
                                        float scaleY = (float) faceGuideOverlay.getHeight() / imageProxy.getHeight();

                                        Rect scaledBounds = new Rect(
                                                (int)(bounds.left   * scaleX),
                                                (int)(bounds.top    * scaleY),
                                                (int)(bounds.right  * scaleX),
                                                (int)(bounds.bottom * scaleY)
                                        );

                                        // ── Validar que el rostro esté de frente ──────────────────
                                        // headEulerAngleY: rotación horizontal (-izq / +der)
                                        // headEulerAngleX: inclinación arriba/abajo
                                        float angleY = face.getHeadEulerAngleY(); // izq/der
                                        float angleX = face.getHeadEulerAngleX(); // arriba/abajo

                                        boolean deFrente = Math.abs(angleY) < 22f   // máx 20° a los lados
                                                && Math.abs(angleX) < 18f;  // máx 15° arriba/abajo

                                        Log.d("ANGULO", "angleY=" + angleY + " angleX=" + angleX);

                                        if (deFrente) {
                                            ultimoFaceRect = scaledBounds;
                                            faceGuideOverlay.setFaceRect(scaledBounds, angleY, angleX); // ← 3 parámetros
                                        } else {
                                            ultimoFaceRect = null;
                                            faceGuideOverlay.setFaceGirado(angleY);
                                        }

                                        runOnUiThread(() -> {
                                            frameCount++;
                                            if (frameCount % 30 == 0) {
                                                Bitmap previewBmp = previewView.getBitmap();
                                                if (previewBmp != null) {
                                                    // Escalar el faceRect al tamaño del bitmap del preview
                                                    Rect rectEscalado = null;
                                                    if (ultimoFaceRect != null && previewBmp.getWidth() > 0) {
                                                        float sx = previewBmp.getWidth()  / (float) faceGuideOverlay.getWidth();
                                                        float sy = previewBmp.getHeight() / (float) faceGuideOverlay.getHeight();
                                                        rectEscalado = new Rect(
                                                                (int)(ultimoFaceRect.left   * sx),
                                                                (int)(ultimoFaceRect.top    * sy),
                                                                (int)(ultimoFaceRect.right  * sx),
                                                                (int)(ultimoFaceRect.bottom * sy)
                                                        );
                                                    }
                                                    String luzStatus = funsion.validarIluminacion(previewBmp, rectEscalado);
                                                    faceGuideOverlay.setAdvertenciaLuz(luzStatus);
                                                    previewBmp.recycle();
                                                }
                                            }
                                        });

                                    } else {
                                        faceGuideOverlay.setFaceRect(null,0,0);
                                    }
                                    imageProxy.close();
                                })
                                .addOnFailureListener(e -> {
                                    faceGuideOverlay.setFaceRect(null,0,0);
                                    imageProxy.close();
                                });
                    } else {
                        imageProxy.close();
                    }
                });

                //  ImageCapture (para tu takePhoto)
                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setTargetResolution(new android.util.Size(640, 480))
                        .build();

                // Seleccionar cámara frontal
                CameraSelector cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA;

                // Vincular cámara al ciclo de vida
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(
                        this,
                        cameraSelector,
                        preview,
                        imageAnalysis,
                        imageCapture // se incluye aquí
                );

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }


    private void takePhoto() {

        if (imageCapture == null) return;
        imageCapture.takePicture(
                ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageCapturedCallback() {

                    @androidx.camera.core.ExperimentalGetImage
                    @Override
                    public void onCaptureSuccess(@NonNull ImageProxy image) {

                        //  FIX #1: Conversión correcta YUV → Bitmap
                        android.media.Image mediaImage = image.getImage();
                        if (mediaImage == null) {
                            image.close();
                            return;
                        }
                        Bitmap bitmap;
                        if (mediaImage.getPlanes().length == 1) {
                            // Formato JPEG directo (un solo plano)
                            ByteBuffer buffer = mediaImage.getPlanes()[0].getBuffer();
                            byte[] bytes = new byte[buffer.remaining()];
                            buffer.get(bytes);
                            bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        } else {
                            // Formato YUV_420_888 (3 planos)
                            bitmap = funsion.mediaImageToBitmap(mediaImage);
                        }

                        if (bitmap == null) {
                            image.close();
                            return;
                        }

                        int rotation = image.getImageInfo().getRotationDegrees();
                        if (rotation != 0) {
                            Matrix rotationMatrix = new Matrix();
                            rotationMatrix.postRotate(rotation);
                            bitmap = Bitmap.createBitmap(bitmap, 0, 0,
                                    bitmap.getWidth(), bitmap.getHeight(), rotationMatrix, true);
                        }
                        final Bitmap finalBitmap = bitmap;

                        // InputImage construido desde el Bitmap ya convertido
                        InputImage inputImage = InputImage.fromBitmap(finalBitmap, 0);

                        faceDetector.process(inputImage)
                                .addOnSuccessListener(faces -> {

                                    if (faces.size() > 0) {
                                        Face face = faces.get(0);
                                        Rect bounds = face.getBoundingBox();

                                        Log.d("FACE_DEBUG", "Bitmap size: " + finalBitmap.getWidth() + "x" + finalBitmap.getHeight());
                                        Log.d("FACE_DEBUG", "Face bounds: " + bounds.left + "," + bounds.top +
                                                " - " + bounds.right + "," + bounds.bottom);
                                        Log.d("FACE_DEBUG", "Face size: " + bounds.width() + "x" + bounds.height());
                                        Log.d("FACE_DEBUG", "Rotation: " + image.getImageInfo().getRotationDegrees());

                                        // ✅ FIX #2: && en lugar de || para validar tamaño real
                                        if (bounds.width() > 100 && bounds.height() > 100) {

                                            int marginX = (int)(bounds.width() * 0.15f);
                                            int marginY = (int)(bounds.height() * 0.15f);

                                            int left   = Math.max(bounds.left   - marginX, 0);
                                            int top    = Math.max(bounds.top    - marginY, 0);
                                            int right  = Math.min(bounds.right  + marginX, finalBitmap.getWidth());
                                            int bottom = Math.min(bounds.bottom + marginY, finalBitmap.getHeight());

                                            Bitmap faceBitmap = Bitmap.createBitmap(
                                                    finalBitmap, left, top,
                                                    right - left,
                                                    bottom - top
                                            );

                                            String problemaLuz = funsion.validarIluminacion(faceBitmap, null);
                                            if (problemaLuz != null) {
                                                String mensajeLuz;
                                                switch (problemaLuz) {
                                                    case "CONTRALUZ":
                                                        mensajeLuz = "Hay mucha luz detrás — busca una luz frontal";
                                                        break;
                                                    case "SOBREEXPUESTO":
                                                        mensajeLuz = "Demasiada luz — muévete a un lugar menos iluminado";
                                                        break;
                                                    case "MUY_OSCURO":
                                                        mensajeLuz = "Muy poca luz — busca un lugar más iluminado";
                                                        break;
                                                    default:
                                                        mensajeLuz = "Condiciones de luz no adecuadas, intenta de nuevo";
                                                }
                                                runOnUiThread(() -> mostrarMensaje("Aviso", mensajeLuz, "#801010"));

                                                image.close();
                                                return;
                                            }


                                            Log.d("FACE_DEBUG", "FaceBitmap size: " + faceBitmap.getWidth() + "x" + faceBitmap.getHeight());
                                            faceBitmap = funsion.normalizarBrillo(faceBitmap); //  corrige luz
                                            faceBitmap = funsion.aplicarCLAHE(faceBitmap, 4, 1.5f);  // luego normaliza por zonas
                                            //faceBitmap = funsion.normalizarParaModelo(faceBitmap);
                                            //faceBitmap = funsion.aplicarCLAHE(faceBitmap, 8, 2.0f);
                                            Bitmap resizedFace = resizeExacto(faceBitmap, 160);

                                            // Validar calidad antes de correr el modelo
                                            if (!funsion.esBitmapValido(resizedFace)) {
                                                runOnUiThread(() -> mostrarMensaje("Aviso", "Imagen con poca luz o sin nitidez, intente de nuevo", "#801010"));
                                                image.close();
                                                return;
                                            }

                                            float[][][][] input = funsion.convertBitmapToFloat(resizedFace);

                                            float[][] output = new float[1][512];
                                            tflite.run(input, output);

                                            if (isEnrolling) {
                                                enrolar(output[0]);
                                            } else {
                                                String cedulaEncontrada = findMatchingUser(output[0]);
                                                if (cedulaEncontrada != null) {
                                                    obtenerUbicacionYRegistrar(cedulaEncontrada);
                                                } else {
                                                    runOnUiThread(() -> mostrarMensaje("Aviso", "El usuario no existe", "#801010"));

                                                }
                                            }

                                        } else {
                                            runOnUiThread(() -> mostrarMensaje("Aviso", "Rostro demasiado pequeño o de baja calidad, intente de nuevo", "#801010"));
                                        }
                                    }
                                    image.close();
                                })
                                .addOnFailureListener(e -> image.close());
                    }
                });
    }

    private Bitmap resizeExacto(Bitmap src, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Rect destRect = new Rect(0, 0, size, size);
        canvas.drawBitmap(src, null, destRect, new Paint(Paint.FILTER_BITMAP_FLAG));
        return out;
    }


    private void enrolar(float[] embedding) {
        embedding = funsion.l2Normalize(embedding);
        embeddingsBuffer[captureCount] = embedding;
        captureCount++;

        // ← Sincroniza el overlay con el progreso real
        faceGuideOverlay.setCaptureCount(captureCount);

        if (captureCount < 4) {
            Toast.makeText(this,
                    "✓ Foto " + captureCount + "/4 — " + instrucciones[captureCount],
                    Toast.LENGTH_LONG).show();
        } else {
            saveUser(cedulaU, nombre, embeddingsBuffer);
            Toast.makeText(this, "✅ Usuario enrolado", Toast.LENGTH_LONG).show();
            isEnrolling = false;
            captureCount = 0;
            faceGuideOverlay.setCaptureCount(0);
            new Handler(Looper.getMainLooper()).postDelayed(this::finish, 1500);
        }
    }

    private void loadModel() {
        try {
            AssetFileDescriptor fileDescriptor =
                    getAssets().openFd("facenet_512.tflite");

            FileInputStream inputStream =
                    new FileInputStream(fileDescriptor.getFileDescriptor());

            FileChannel fileChannel = inputStream.getChannel();

            long startOffset = fileDescriptor.getStartOffset();
            long declaredLength = fileDescriptor.getDeclaredLength();

            MappedByteBuffer modelBuffer =
                    fileChannel.map(FileChannel.MapMode.READ_ONLY,
                            startOffset,
                            declaredLength);

            tflite = new Interpreter(modelBuffer);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    private void saveUser(String cedula,String nombre, float[][] embeddings) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        StringBuilder sb = new StringBuilder();
        int hora = calendar.get(Calendar.HOUR_OF_DAY);

        for (int i = 0; i < embeddings.length; i++) {
            float[] emb = embeddings[i];
            for (int j = 0; j < emb.length; j++) {
                sb.append(emb[j]);
                if (j < emb.length - 1) sb.append(","); //  sin coma al final
            }
            if (i < embeddings.length - 1) sb.append(";");
        }

        ContentValues values = new ContentValues();
        values.put("cedula", cedula);
        values.put("nombre", nombre);
        values.put("embedding", sb.toString());

        if (hora > 8 && hora<18) {
            db.insert("users", null, values);
        }else {
            db.insert("users2", null, values);
        }
        db.close();
    }


    private boolean validacion(String cedula){
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int hora = calendar.get(Calendar.HOUR_OF_DAY);
        Cursor cursor;
        if (hora > 8 && hora<18) {
             cursor = db.rawQuery("SELECT COUNT(*) FROM users where cedula =?", new String[]{cedula});
        }else {
             cursor = db.rawQuery("SELECT COUNT(*) FROM users2 where cedula =?", new String[]{cedula});
        }
        boolean validador=false;
        if (cursor.moveToFirst()) {
            validador = cursor.getInt(0) > 0;
        }
        cursor.close();
        db.close();
        return validador;
    }



    private String findMatchingUser(float[] newEmbedding) {
        newEmbedding = funsion.l2Normalize(newEmbedding);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        int hora = calendar.get(Calendar.HOUR_OF_DAY);
        Cursor cursor;
        if (hora > 8 && hora<18) {
            cursor = db.rawQuery("SELECT cedula, nombre, embedding FROM users", null);
        }else {
            cursor = db.rawQuery("SELECT cedula, nombre, embedding FROM users2", null);
        }

        String matchedCedula = null;
        float bestScore = Float.MAX_VALUE; // menor es mejor

        while (cursor.moveToNext()) {
            String cedula = cursor.getString(0);
            String nombre= cursor.getString(1);
            String embeddingString = cursor.getString(2);
            float[][] storedEmbeddings = funsion.convertirMultiplesEmbeddings(embeddingString);

            float minDistance = Float.MAX_VALUE;
            float sumDistance = 0f;
            float maxCosineSim = -1f;
            int count = 0;

            for (float[] storedEmbedding : storedEmbeddings) {
                float distance = funsion.calculateDistance(newEmbedding, storedEmbedding);
                float sim = funsion.cosineSimilarity(newEmbedding, storedEmbedding);

                minDistance = Math.min(minDistance, distance);
                sumDistance += distance;
                maxCosineSim = Math.max(maxCosineSim, sim);
                count++;
            }

            float avgDistance = sumDistance / count;

            Log.d("VALIDACION", nombre +
                    " Min: " + minDistance +
                    " Avg: " + avgDistance +
                    " CosSim: " + maxCosineSim);

            //  Validar que ESTE usuario cumple los umbrales
            if (minDistance < 0.62f && avgDistance < 0.74f && maxCosineSim > 0.82f) {
                //  Elegir el mejor candidato por score combinado
                float score = minDistance - maxCosineSim; // menor distancia + mayor similitud
                if (score < bestScore) {
                    bestScore = score;
                    matchedCedula = cedula;
                }
            }
        }
        cursor.close();

        if (matchedCedula != null) {
            Log.d("VALIDACION", "Detectado: " + matchedCedula);
        } else {
            Log.d("VALIDACION", "No detectado");
        }

        return matchedCedula;
    }



    private void pedirNombre() {
        // Crear el layout del dialog programáticamente
        android.widget.LinearLayout container = new android.widget.LinearLayout(this);
        container.setOrientation(android.widget.LinearLayout.VERTICAL);
        container.setPadding(0, 0, 0, 0);
        container.setBackgroundColor(android.graphics.Color.WHITE);

        // Header azul
        android.widget.LinearLayout header = new android.widget.LinearLayout(this);
        header.setOrientation(android.widget.LinearLayout.VERTICAL);
        header.setBackgroundColor(android.graphics.Color.parseColor("#801010"));
        header.setPadding(60, 50, 60, 40);

        // Ícono en círculo
        android.widget.TextView iconView = new android.widget.TextView(this);
        iconView.setText("👤");
        iconView.setTextSize(28f);
        iconView.setGravity(android.view.Gravity.CENTER);
        android.widget.LinearLayout.LayoutParams iconParams =
                new android.widget.LinearLayout.LayoutParams(100, 100);
        iconParams.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        iconView.setLayoutParams(iconParams);
        iconView.setBackground(buildCircleDrawable("#E6F1FC"));
        header.addView(iconView);

        // Título
        android.widget.TextView titleView = new android.widget.TextView(this);
        titleView.setText("Erolar Personal");
        titleView.setTextColor(android.graphics.Color.WHITE);
        titleView.setTextSize(18f);
        titleView.setTypeface(null, android.graphics.Typeface.BOLD);
        titleView.setGravity(android.view.Gravity.CENTER);
        android.widget.LinearLayout.LayoutParams titleParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = 16;
        titleView.setLayoutParams(titleParams);
        header.addView(titleView);

        // Subtítulo
        android.widget.TextView subtitleView = new android.widget.TextView(this);
        subtitleView.setText("Complete los datos del empleado");
        subtitleView.setTextColor(android.graphics.Color.parseColor("#A8C4E0"));
        subtitleView.setTextSize(12f);
        subtitleView.setGravity(android.view.Gravity.CENTER);
        android.widget.LinearLayout.LayoutParams subtitleParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = 6;
        subtitleView.setLayoutParams(subtitleParams);
        header.addView(subtitleView);

        container.addView(header);

        // Cuerpo del formulario
        android.widget.LinearLayout body = new android.widget.LinearLayout(this);
        body.setOrientation(android.widget.LinearLayout.VERTICAL);
        body.setPadding(60, 50, 60, 30);
        body.setBackgroundColor(android.graphics.Color.WHITE);

        // Label Cédula
        android.widget.TextView labelCedula = new android.widget.TextView(this);
        labelCedula.setText("CÉDULA");
        labelCedula.setTextColor(android.graphics.Color.parseColor("#1A3A5C"));
        labelCedula.setTextSize(11f);
        labelCedula.setTypeface(null, android.graphics.Typeface.BOLD);
        labelCedula.setLetterSpacing(0.1f);
        body.addView(labelCedula);

        // Campo Cédula
        final EditText inputCedula = new EditText(this);
        inputCedula.setHint("Ej: 12345678");
        inputCedula.setInputType(InputType.TYPE_CLASS_NUMBER);
        inputCedula.setTextColor(android.graphics.Color.parseColor("#1A3A5C"));
        inputCedula.setHintTextColor(android.graphics.Color.parseColor("#9CA3AF"));
        inputCedula.setTextSize(15f);
        inputCedula.setPadding(30, 28, 30, 28);
        inputCedula.setBackground(buildInputDrawable());
        android.widget.LinearLayout.LayoutParams cedulaParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        cedulaParams.topMargin = 10;
        cedulaParams.bottomMargin = 28;
        inputCedula.setLayoutParams(cedulaParams);
        body.addView(inputCedula);

        // Label Nombre
        android.widget.TextView labelNombre = new android.widget.TextView(this);
        labelNombre.setText("NOMBRE COMPLETO");
        labelNombre.setTextColor(android.graphics.Color.parseColor("#1A3A5C"));
        labelNombre.setTextSize(11f);
        labelNombre.setTypeface(null, android.graphics.Typeface.BOLD);
        labelNombre.setLetterSpacing(0.1f);
        body.addView(labelNombre);

        // Campo Nombre
        final EditText inputNombre = new EditText(this);
        inputNombre.setHint("Ej: Juan Pérez");
        inputNombre.setInputType(InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        inputNombre.setTextColor(android.graphics.Color.parseColor("#1A3A5C"));
        inputNombre.setHintTextColor(android.graphics.Color.parseColor("#9CA3AF"));
        inputNombre.setTextSize(15f);
        inputNombre.setPadding(30, 28, 30, 28);
        inputNombre.setBackground(buildInputDrawable());
        android.widget.LinearLayout.LayoutParams nombreParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        nombreParams.topMargin = 10;
        inputNombre.setLayoutParams(nombreParams);
        body.addView(inputNombre);

        // Botones
        android.widget.LinearLayout buttonsLayout = new android.widget.LinearLayout(this);
        buttonsLayout.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        buttonsLayout.setGravity(android.view.Gravity.END);
        android.widget.LinearLayout.LayoutParams buttonsParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        buttonsParams.topMargin = 40;
        buttonsLayout.setLayoutParams(buttonsParams);

        // Botón Cancelar
        android.widget.Button btnCancelar = new android.widget.Button(this);
        btnCancelar.setText("Cancelar");
        btnCancelar.setTextColor(android.graphics.Color.parseColor("#6B7280"));
        btnCancelar.setTextSize(13f);
        btnCancelar.setTypeface(null, android.graphics.Typeface.BOLD);
        btnCancelar.setBackground(buildButtonDrawable("#F3F4F6", 12));
        android.widget.LinearLayout.LayoutParams cancelParams =
                new android.widget.LinearLayout.LayoutParams(0,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cancelParams.setMarginEnd(24);
        btnCancelar.setLayoutParams(cancelParams);
        btnCancelar.setPadding(0, 28, 0, 28);
        buttonsLayout.addView(btnCancelar);

        // Botón Aceptar
        android.widget.Button btnAceptar = new android.widget.Button(this);
        btnAceptar.setText("Registrar");
        btnAceptar.setTextColor(android.graphics.Color.WHITE);
        btnAceptar.setTextSize(13f);
        btnAceptar.setTypeface(null, android.graphics.Typeface.BOLD);
        btnAceptar.setBackground(buildButtonDrawable("#801010", 12));
        android.widget.LinearLayout.LayoutParams acceptParams =
                new android.widget.LinearLayout.LayoutParams(0,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnAceptar.setLayoutParams(acceptParams);
        btnAceptar.setPadding(0, 28, 0, 28);
        buttonsLayout.addView(btnAceptar);

        body.addView(buttonsLayout);
        container.addView(body);

        // Crear el dialog
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(container)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(
                            android.graphics.Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    (int)(getResources().getDisplayMetrics().widthPixels * 0.9f),
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        // Listeners
        btnCancelar.setOnClickListener(v -> {
            isEnrolling = false;
            captureCount = 0;
            faceGuideOverlay.setCaptureCount(0);
            nombre="";
            cedulaU="";
            dialog.dismiss();
            finish();
        });

        btnAceptar.setOnClickListener(v -> {
            String cedulaIngresada = inputCedula.getText().toString().trim();
            String nombreIngresado = inputNombre.getText().toString().trim();

            if (cedulaIngresada.isEmpty()) {
                inputCedula.setError("Ingrese la cédula");
                inputCedula.requestFocus();
                return;
            }
            if (nombreIngresado.isEmpty()) {
                inputNombre.setError("Ingrese el nombre");
                inputNombre.requestFocus();
                return;
            }

            if(!validacion(cedulaIngresada)){
                cedulaU = cedulaIngresada; // ← agrega campo String cedula a tu clase
                nombre = nombreIngresado;
                dialog.dismiss();
                Toast.makeText(this,
                        "Toma 4 fotos de " + nombreIngresado,
                        Toast.LENGTH_SHORT).show();
            }else{
                runOnUiThread(() -> mostrarMensaje("Aviso", "El documento ya se encuentra registrado en el sistema", "#801010"));

            }


        });

        dialog.show();
    }

    // Helpers para construir drawables programáticamente
    private android.graphics.drawable.GradientDrawable buildInputDrawable() {
        android.graphics.drawable.GradientDrawable drawable =
                new android.graphics.drawable.GradientDrawable();
        drawable.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(12f);
        drawable.setColor(android.graphics.Color.parseColor("#F8FAFC"));
        drawable.setStroke(2, android.graphics.Color.parseColor("#E2E8F0"));
        return drawable;
    }

    private android.graphics.drawable.GradientDrawable buildButtonDrawable(
            String color, int radius) {
        android.graphics.drawable.GradientDrawable drawable =
                new android.graphics.drawable.GradientDrawable();
        drawable.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radius);
        drawable.setColor(android.graphics.Color.parseColor(color));
        return drawable;
    }

    private android.graphics.drawable.GradientDrawable buildCircleDrawable(String color) {
        android.graphics.drawable.GradientDrawable drawable =
                new android.graphics.drawable.GradientDrawable();
        drawable.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        drawable.setColor(android.graphics.Color.parseColor(color));
        return drawable;
    }

    private void obtenerUbicacionYRegistrar(String cedula) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            // Pedir permiso si no lo tiene
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    101);
            Toast.makeText(this, "Se necesita permiso de ubicación", Toast.LENGTH_SHORT).show();
            return;
        }

        mostrarCargando("Procesando...");

        CancellationTokenSource cts = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        String latitud  = String.valueOf(location.getLatitude());
                        String longitud = String.valueOf(location.getLongitude());
                        registrarAsistencia(cedula, latitud, longitud);
                    } else {
                        ocultarCargando();
                        Toast.makeText(this,
                                "No se pudo obtener la ubicación, intente de nuevo",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    ocultarCargando();
                    Toast.makeText(this,
                            "Error al obtener ubicación: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void registrarAsistencia(String cedula, String latitud, String longitud) {
        SharedPreferences prefs = getSharedPreferences("regency_prefs", MODE_PRIVATE);
        String token  = prefs.getString("token", null);
        int centro    = prefs.getInt("centro", 0);

        if (token == null) {
            Toast.makeText(this, "Sesión expirada", Toast.LENGTH_SHORT).show();
            return;
        }

        OkHttpClient client = new OkHttpClient();

        JSONObject body = new JSONObject();
        try {
            body.put("documento", cedula);
            body.put("latitud",   latitud);
            body.put("longitud",  longitud);
            body.put("centro",    centro);
        } catch (JSONException e) {
            e.printStackTrace();
            return;
        }

        endpoint=getIntent().getStringExtra("iten");
        Request request = new Request.Builder()
                .url("http://"+parametros.getIp()+"/api/" + endpoint)
                .addHeader("Authorization", "Bearer " + token)
                .post(RequestBody.create(
                        body.toString(),
                        MediaType.parse("application/json")
                ))
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    ocultarCargando();
                    runOnUiThread(() -> mostrarMensaje("Aviso", "Error de conexión", "#801010"));
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String respBody = response.body().string();
                runOnUiThread(() -> {
                    ocultarCargando();
                    // Token expirado o inválido
                    if (response.code() == 401) {
                        SharedPreferences p = getSharedPreferences("regency_prefs", MODE_PRIVATE);
                        p.edit().clear().apply();
                        Intent intent = new Intent(MainActivity.this, login.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        return;
                    }

                    try {
                        JSONObject json = new JSONObject(respBody);
                        boolean success = json.getBoolean("success");
                        String mensaje  = json.getString("mensaje");
                        String color;
                        if(success){
                            color="#10801F";
                        }else{
                            color="#801010";
                        }
                        runOnUiThread(() -> mostrarMensaje("Aviso", mensaje, color));
                        if(json.getBoolean("success")){
                            finish();
                        }
                    } catch (JSONException e) {
                        Toast.makeText(MainActivity.this,
                                "Error procesando respuesta", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }


    private void mostrarCargando(String mensaje) {
        // Layout del dialog
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setPadding(60, 50, 60, 50);
        layout.setGravity(android.view.Gravity.CENTER_VERTICAL);
        layout.setBackgroundColor(android.graphics.Color.WHITE);

        // Spinner
        ProgressBar spinner = new ProgressBar(this);
        spinner.setIndeterminate(true);
        android.graphics.PorterDuffColorFilter colorFilter =
                new android.graphics.PorterDuffColorFilter(
                        android.graphics.Color.parseColor("#1A3A5C"),
                        android.graphics.PorterDuff.Mode.SRC_IN);
        spinner.getIndeterminateDrawable().setColorFilter(colorFilter);
        LinearLayout.LayoutParams spinnerParams =
                new LinearLayout.LayoutParams(80, 80);
        spinnerParams.setMarginEnd(40);
        spinner.setLayoutParams(spinnerParams);
        layout.addView(spinner);

        // Texto
        TextView tv = new TextView(this);
        tv.setText(mensaje);
        tv.setTextColor(android.graphics.Color.parseColor("#1A3A5C"));
        tv.setTextSize(15f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(tv);

        loadingDialog = new AlertDialog.Builder(this)
                .setView(layout)
                .setCancelable(false)
                .create();

        if (loadingDialog.getWindow() != null) {
            loadingDialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.GradientDrawable() {{
                        setShape(RECTANGLE);
                        setCornerRadius(24f);
                        setColor(android.graphics.Color.WHITE);
                    }}
            );
        }
        loadingDialog.show();
    }


    private void ocultarCargando() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }


    private void mostrarMensaje(String titulo, String mensaje, String colorHeader) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(android.graphics.Color.WHITE);

        // Header con color
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(android.graphics.Color.parseColor(colorHeader));
        header.setPadding(60, 50, 60, 40);

        TextView titleView = new TextView(this);
        titleView.setText(titulo);
        titleView.setTextColor(android.graphics.Color.WHITE);
        titleView.setTextSize(16f);
        titleView.setTypeface(null, android.graphics.Typeface.BOLD);
        titleView.setGravity(android.view.Gravity.CENTER);
        header.addView(titleView);
        container.addView(header);

        // Cuerpo con el mensaje
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(60, 50, 60, 30);
        body.setBackgroundColor(android.graphics.Color.WHITE);

        TextView msgView = new TextView(this);
        msgView.setText(mensaje);
        msgView.setTextColor(android.graphics.Color.parseColor("#1A3A5C"));
        msgView.setTextSize(14f);
        msgView.setGravity(android.view.Gravity.CENTER);
        body.addView(msgView);

        // Botón Aceptar
        android.widget.Button btnAceptar = new android.widget.Button(this);
        btnAceptar.setText("Aceptar");
        btnAceptar.setTextColor(android.graphics.Color.WHITE);
        btnAceptar.setTypeface(null, android.graphics.Typeface.BOLD);
        btnAceptar.setBackground(buildButtonDrawable(colorHeader, 12));
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.topMargin = 40;
        btnAceptar.setLayoutParams(btnParams);
        btnAceptar.setPadding(0, 28, 0, 28);
        body.addView(btnAceptar);

        container.addView(body);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(container)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    (int)(getResources().getDisplayMetrics().widthPixels * 0.85f),
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        btnAceptar.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }




}