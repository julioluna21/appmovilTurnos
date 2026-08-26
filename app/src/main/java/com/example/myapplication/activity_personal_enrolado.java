package com.example.myapplication;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class activity_personal_enrolado extends AppCompatActivity {

    private RecyclerView recyclerPersonal;
    private LinearLayout emptyState;
    private TextView tvContador;
    private DatabaseHelper dbHelper;
    private PersonalAdapter adapter;
    private List<PersonalModel> listaPersonal;
    private Calendar calendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personal_enrolado);

        dbHelper = new DatabaseHelper(this);

        recyclerPersonal = findViewById(R.id.recyclerPersonal);
        emptyState       = findViewById(R.id.emptyState);
        tvContador       = findViewById(R.id.tvContador);
        ImageButton btnVolver = findViewById(R.id.btnVolver);

        btnVolver.setOnClickListener(v -> finish());

        listaPersonal = new ArrayList<>();
        adapter = new PersonalAdapter(listaPersonal, this::confirmarEliminacion);

        recyclerPersonal.setLayoutManager(new LinearLayoutManager(this));
        recyclerPersonal.setAdapter(adapter);

        cargarPersonal();
    }

    private void cargarPersonal() {
        listaPersonal.clear();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int hora = calendar.get(Calendar.HOUR_OF_DAY);
        Cursor cursor;
        if (hora > 8 && hora<18) {
            cursor = db.rawQuery("SELECT cedula, nombre FROM users", null);
        }else {
            cursor = db.rawQuery("SELECT cedula, nombre FROM users2", null);
        }
        while (cursor.moveToNext()) {
            String cedula = cursor.getString(0);
            String nombre = cursor.getString(1);
            listaPersonal.add(new PersonalModel(cedula, nombre));
        }
        cursor.close();
        db.close();

        adapter.notifyDataSetChanged();

        // Actualizar contador y estado vacío
        tvContador.setText(listaPersonal.size() + " reg.");
        if (listaPersonal.isEmpty()) {
            recyclerPersonal.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            recyclerPersonal.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);
        }
    }

    private void confirmarEliminacion(PersonalModel personal, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar registro")
                .setMessage("¿Deseas eliminar a " + personal.getNombre() + "?\nEsta acción no se puede deshacer.")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    eliminarPersonal(personal.getCedula(), position);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarPersonal(String cedula, int position) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int hora = calendar.get(Calendar.HOUR_OF_DAY);
        if (hora > 8 && hora<18) {
            db.delete("users", "cedula = ?", new String[]{cedula});
        }else {
            db.delete("users2", "cedula = ?", new String[]{cedula});
        }
        db.close();

        listaPersonal.remove(position);
        adapter.notifyItemRemoved(position);
        adapter.notifyItemRangeChanged(position, listaPersonal.size());

        tvContador.setText(listaPersonal.size() + " reg.");

        if (listaPersonal.isEmpty()) {
            recyclerPersonal.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        }
    }
}
