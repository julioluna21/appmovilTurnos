package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class login extends AppCompatActivity {

    private EditText etUsuario, etClave;
    private Button btnLogin;
    private ProgressBar progressBar;

    private  Parametros parametros= new Parametros();


    private String BASE_URL = "http://"+parametros.getIp()+"/api/";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etUsuario    = findViewById(R.id.etUsuario);
        etClave      = findViewById(R.id.etClave);
        btnLogin     = findViewById(R.id.btnLogin);
        progressBar  = findViewById(R.id.progressBar);

        // Si ya hay token guardado, ir directo al menú
        SharedPreferences prefs = getSharedPreferences("regency_prefs", MODE_PRIVATE);
        //prefs.edit().clear().apply();
        String tokenGuardado = prefs.getString("token", null);
        if (tokenGuardado != null) {
            irAlMenu();
            return;
        }

        btnLogin.setOnClickListener(v -> {
            String usuario = etUsuario.getText().toString().trim();
            String clave   = etClave.getText().toString().trim();

            if (usuario.isEmpty()) {
                etUsuario.setError("Ingrese su usuario");
                return;
            }
            if (clave.isEmpty()) {
                etClave.setError("Ingrese su contraseña");
                return;
            }

            hacerLogin(usuario, clave);
        });
    }

    private void hacerLogin(String usuario, String clave) {
        // Mostrar loading
        btnLogin.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        OkHttpClient client = new OkHttpClient();

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("usuario", usuario);
            jsonBody.put("clave", clave);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        RequestBody body = RequestBody.create(
                jsonBody.toString(),
                MediaType.parse("application/json")
        );

        Request request = new Request.Builder()
                .url(BASE_URL + "login/")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    btnLogin.setVisibility(View.VISIBLE);
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(login.this,
                            "Error de conexion con el servidor",
                            Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String responseBody = response.body().string();
                runOnUiThread(() -> {
                    btnLogin.setVisibility(View.VISIBLE);
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(responseBody);
                        boolean success = json.getBoolean("success");

                        if (success) {
                            String token  = json.getString("token");
                            String nombre = json.getString("nombre");
                            int centro    = json.getInt("centro");

                            // Guardar token y datos en SharedPreferences
                            SharedPreferences prefs = getSharedPreferences(
                                    "regency_prefs", MODE_PRIVATE);
                            prefs.edit()
                                    .putString("token", token)
                                    .putString("nombre", nombre)
                                    .putInt("centro", centro)
                                    .apply();

                            Toast.makeText(login.this,
                                    "Bienvenido " + nombre,
                                    Toast.LENGTH_SHORT).show();
                            irAlMenu();

                        } else {
                            String mensaje = json.getString("mensaje");
                            Toast.makeText(login.this,
                                    mensaje, Toast.LENGTH_SHORT).show();
                        }

                    } catch (JSONException e) {
                        Toast.makeText(login.this,
                                "Error procesando respuesta",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void irAlMenu() {
        Intent intent = new Intent(login.this, menuGenral.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}