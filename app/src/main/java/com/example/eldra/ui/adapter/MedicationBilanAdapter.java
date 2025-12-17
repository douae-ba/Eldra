package com.example.eldra.ui.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.MedicationBilan;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MedicationBilanAdapter extends RecyclerView.Adapter<MedicationBilanAdapter.BilanViewHolder> {

    private List<MedicationBilan> bilanList;

    public MedicationBilanAdapter() {
        this.bilanList = new ArrayList<>();
    }

    public void setBilanList(List<MedicationBilan> bilanList) {
        this.bilanList = bilanList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BilanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_medication_bilan, parent, false);
        return new BilanViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BilanViewHolder holder, int position) {
        MedicationBilan bilan = bilanList.get(position);
        holder.bind(bilan);
    }

    @Override
    public int getItemCount() {
        return bilanList.size();
    }

    static class BilanViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMedicationName;
        private final TextView tvTakenCount;
        private final TextView tvCompliancePercentage;
        private final ProgressBar pbCompliance;

        public BilanViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMedicationName = itemView.findViewById(R.id.tv_medication_name);
            tvTakenCount = itemView.findViewById(R.id.tv_taken_count);
            tvCompliancePercentage = itemView.findViewById(R.id.tv_compliance_percentage);
            pbCompliance = itemView.findViewById(R.id.pb_compliance);
        }

        public void bind(MedicationBilan bilan) {
            // Nom du médicament
            tvMedicationName.setText(bilan.getMedicamentNom());

            // Nombre de prises (ex: "3 / 4")
            String takenText = String.format(Locale.FRENCH, "%d / %d",
                    bilan.getPrisesPrises(),
                    bilan.getTotalPrisesAttendues());
            tvTakenCount.setText(takenText);

            // Pourcentage de compliance
            int percentage = (int) bilan.getCompliancePercentage();
            String percentageText = String.format(Locale.FRENCH, "%d%% compliance", percentage);
            tvCompliancePercentage.setText(percentageText);

            // Barre de progression
            pbCompliance.setProgress(percentage);

            // Couleur du pourcentage selon le niveau de compliance
            String colorHex = bilan.getComplianceColor();
            int color = Color.parseColor(colorHex);
            tvCompliancePercentage.setTextColor(color);
        }
    }
}