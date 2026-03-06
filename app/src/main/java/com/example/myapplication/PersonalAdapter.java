package com.example.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PersonalAdapter extends RecyclerView.Adapter<PersonalAdapter.ViewHolder> {

    public interface OnDeleteListener {
        void onDelete(PersonalModel personal, int position);
    }

    private List<PersonalModel> lista;
    private OnDeleteListener deleteListener;

    public PersonalAdapter(List<PersonalModel> lista, OnDeleteListener deleteListener) {
        this.lista = lista;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_personal, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PersonalModel personal = lista.get(position);
        holder.tvCedula.setText(personal.getCedula());
        holder.tvNombre.setText(personal.getNombre());

        // Alternar color de fila para mejor legibilidad
        if (position % 2 == 0) {
            holder.itemView.setBackgroundResource(R.drawable.bg_item_personal);
        } else {
            holder.itemView.setBackgroundResource(R.drawable.bg_item_personal_alt);
        }

        holder.btnEliminar.setOnClickListener(v ->
                deleteListener.onDelete(personal, holder.getAdapterPosition()));
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCedula, tvNombre;
        ImageButton btnEliminar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCedula    = itemView.findViewById(R.id.tvCedula);
            tvNombre    = itemView.findViewById(R.id.tvNombre);
            btnEliminar = itemView.findViewById(R.id.btnEliminar);
        }
    }
}
