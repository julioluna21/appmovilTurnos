package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;

import com.google.android.material.snackbar.Snackbar;

import androidx.appcompat.app.AppCompatActivity;

import android.view.View;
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
            startActivity(new Intent(menuGenral.this, activity_personal_enrolado.class));
        });

        // Próximamente → sin acción
        cardProximo.setOnClickListener(v -> {
            android.widget.Toast.makeText(this,
                    "Próximamente disponible", Toast.LENGTH_SHORT).show();
        });

    }



}