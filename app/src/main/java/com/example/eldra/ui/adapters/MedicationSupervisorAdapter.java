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

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.eldra.R;
import com.example.eldra.data.model.Medication;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter pour l'interface SUPERVISEUR
 * Affiche les médicaments avec boutons Edit et Delete
 */
public class MedicationSupervisorAdapter extends RecyclerView.Adapter<MedicationSupervisorAdapter.MedicationViewHolder> {

    private List<Medication> medications = new ArrayList<>();
    private OnMedicationClickListener listener;

    public interface OnMedicationClickListener {
        void onEditClick(Medication medication);
        void onDeleteClick(Medication medication);
    }

    public void setOnMedicationClickListener(OnMedicationClickListener listener) {
        this.listener = listener;
    }

    /**
     * Mettre à jour la liste des médicaments
     */
    public void setMedications(List<Medication> list) {
        this.medications = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MedicationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_medication_card2, parent, false);
        return new MedicationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MedicationViewHolder holder, int position) {
        Medication medication = medications.get(position);

        Log.d("MedicationSupervisorAdapter", "Position: " + position + ", Name: " + medication.getNom());

        // Afficher les informations
        holder.nameMed.setText(medication.getNom());
        holder.dose.setText("Dose: " + medication.getDosage());
        holder.time.setText(medication.getHeuresFormatees()); // Utilise votre méthode
        holder.stock.setText("Stock: " + medication.getStock());

        // Charger l'image avec Glide (plus performant que Picasso)
        if (medication.getImageUrl() != null && !medication.getImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(medication.getImageUrl())
                    .apply(new RequestOptions()
                            .transform(new RoundedCorners(16))
                            .placeholder(R.drawable.logo)
                            .error(R.drawable.logo))
                    .into(holder.imageMed);
        } else {
            holder.imageMed.setImageResource(R.drawable.logo);
        }

        // Clic sur le bouton éditer
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(medication);
            }
        });

        // Clic sur le bouton supprimer
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(medication);
            }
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