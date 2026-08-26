package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import com.google.android.material.snackbar.Snackbar;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.cardview.widget.CardView;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.example.myapplication.databinding.ActivityMenuGenralBinding;

public class menuGenral extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu_genral);
        CardView cardEnrolar   = findViewById(R.id.cardEnrolar);
        CardView cardMarcacion = findViewById(R.id.cardMarcacion);
        CardView cardTurnos    = findViewById(R.id.cardTurnos);
        CardView cardPersonal  = findViewById(R.id.cardPersonal);
        CardView cardProximo   = findViewById(R.id.cardProximo);

        // Enrolar Personal → va a MainActivity (tu activity de cámara)
        cardEnrolar.setOnClickListener(v -> {
            Intent intent = new Intent(menuGenral.this, MainActivity.class);
            startActivity(intent);
        });

        // Marcación de Turno → va a MainActivity en modo reconocimiento
        cardMarcacion.setOnClickListener(v -> {
            Intent intent = new Intent(menuGenral.this, MainActivity.class);
            intent.putExtra("modo", "marcacion"); // ← para distinguir el modo
            intent.putExtra("iten", "entrada/"); // ← para distinguir el modo
            startActivity(intent);
        });

        // Turnos Personal → próximamente
        cardTurnos.setOnClickListener(v -> {
            Intent intent = new Intent(menuGenral.this, MainActivity.class);
            intent.putExtra("modo", "marcacion"); // ← para distinguir el modo
            intent.putExtra("iten", "salida/"); // ← para distinguir el modo
            startActivity(intent);
        });

        // Personal Enrolado → próximamente
        cardPersonal.setOnClickListener(v -> {
            pedirClave();

        });

        // Próximamente → sin acción
        cardProximo.setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences("regency_prefs", MODE_PRIVATE);
            prefs.edit().clear().apply();
            Intent intent = new Intent(menuGenral.this, login.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

    }


    private void pedirClave() {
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
        titleView.setText("Clave Acceso");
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
        subtitleView.setText("Ingrese clave de administración");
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
        labelCedula.setText("Clave de acceso");
        labelCedula.setTextColor(android.graphics.Color.parseColor("#1A3A5C"));
        labelCedula.setTextSize(11f);
        labelCedula.setTypeface(null, android.graphics.Typeface.BOLD);
        labelCedula.setLetterSpacing(0.1f);
        body.addView(labelCedula);

        // Campo Cédula
        final EditText inputcalve = new EditText(this);
        inputcalve.setHint("Ingrese clave de acceso");
        inputcalve.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        inputcalve.setTextColor(android.graphics.Color.parseColor("#1A3A5C"));
        inputcalve.setHintTextColor(android.graphics.Color.parseColor("#9CA3AF"));
        inputcalve.setTextSize(15f);
        inputcalve.setPadding(30, 28, 30, 28);
        inputcalve.setBackground(buildInputDrawable());
        android.widget.LinearLayout.LayoutParams cedulaParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        cedulaParams.topMargin = 10;
        cedulaParams.bottomMargin = 28;
        inputcalve.setLayoutParams(cedulaParams);
        body.addView(inputcalve);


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
        btnAceptar.setText("Aceptar");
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
            dialog.dismiss();
        });

        btnAceptar.setOnClickListener(v -> {
            String Clave = inputcalve.getText().toString().trim();

            if (Clave.isEmpty()) {
                inputcalve.setError("Ingrese clave de acceso");
                inputcalve.requestFocus();
                return;
            }

            if(Clave.equals("0120")){
                dialog.dismiss();
                startActivity(new Intent(menuGenral.this, activity_personal_enrolado.class));
            }else{
                Toast.makeText(menuGenral.this,
                        "Clave Incorrecta",
                        Toast.LENGTH_SHORT).show();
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



}