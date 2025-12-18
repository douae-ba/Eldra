package com.example.eldra.ui.adapters;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.MedicationWithDetails;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.List;

public class MedicationAdapter extends RecyclerView.Adapter<MedicationAdapter.MedicationViewHolder> {

    private List<MedicationWithDetails> medications = new ArrayList<>();
    private MedicationAdapter.OnMedicationClickListener listener;

    public interface OnMedicationClickListener {
        void onEditClick(MedicationWithDetails medication);
        void onDeleteClick(MedicationWithDetails medication);
    }

    public void setOnMedicationClickListener(OnMedicationClickListener listener) {
        this.listener = listener;
    }

    // Mettre à jour la liste des médicaments
    public void setMedications(List<MedicationWithDetails> list) {
        medications = list;
        notifyDataSetChanged();
    }

    @Override
    public MedicationViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_medication_card, parent, false);
        return new MedicationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(MedicationViewHolder holder, int position) {
        MedicationWithDetails medication = medications.get(position);

        Log.d("MedicationAdapter", "Position: " + position + ", Name: " + medication.nom);

        holder.nameMed.setText(medication.nom);
        holder.dose.setText("Dose: " + medication.dosage);
        holder.time.setText(String.join(", ", medication.heuresDePrise));
        holder.stock.setText("Stock: " + medication.stock);

        // Charger l'image depuis Firebase avec Picasso
        if (medication.imageURL != null && !medication.imageURL.isEmpty()) {
            Picasso.get()
                    .load(medication.imageURL)
                    .placeholder(R.drawable.logo)      // Image pendant le chargement
                    .error(R.drawable.logo)            // Image en cas d'erreur
                    .fit()                             // Ajuster à la taille de l'ImageView
                    .centerCrop()                      // Recadrer au centre
                    .into(holder.imageMed);
        } else {
            // Pas d'URL : afficher l'image par défaut
            holder.imageMed.setImageResource(R.drawable.logo);
        }

        // Clic sur le bouton éditer
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) listener.onEditClick(medication);
        });

        // Clic sur le bouton supprimer
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteClick(medication);
        });
    }

    @Override
    public int getItemCount() {
        return medications.size();
    }

    static class MedicationViewHolder extends RecyclerView.ViewHolder {
        ImageView imageMed;
        TextView nameMed, dose, time, stock;
        ImageButton btnEdit, btnDelete;

        public MedicationViewHolder(@NonNull View itemView) {
            super(itemView);
            imageMed = itemView.findViewById(R.id.imageMed);
            nameMed = itemView.findViewById(R.id.nameMed);
            dose = itemView.findViewById(R.id.dose);
            stock = itemView.findViewById(R.id.stock);
            time = itemView.findViewById(R.id.time);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}