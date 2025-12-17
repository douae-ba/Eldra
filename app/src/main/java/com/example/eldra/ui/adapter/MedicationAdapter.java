package com.example.eldra.ui.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.eldra.R;
import com.example.eldra.data.model.Medication;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter pour afficher la liste des médicaments dans un RecyclerView
 *
 * RÔLE : Transformer une liste de Medication en cartes visuelles
 *
 * ANALOGIE : 
 * - RecyclerView = Restaurant
 * - Adapter = Chef cuisinier
 * - ViewHolder = Assiette (réutilisable)
 * - Medication = Ingrédient
 */
public class MedicationAdapter extends RecyclerView.Adapter<MedicationAdapter.MedicationViewHolder> {

    // ═══════════════════════════════════════════════════════════════
    // VARIABLES
    // ═══════════════════════════════════════════════════════════════

    private Context context;                      // Contexte Android (pour accéder aux ressources)
    private List<Medication> medicationList;      // Liste des médicaments à afficher
    private OnMedicationClickListener listener;   // Interface pour gérer les clics

    // ═══════════════════════════════════════════════════════════════
    // INTERFACE CALLBACK
    // ═══════════════════════════════════════════════════════════════

    /**
     * Interface pour communiquer avec le Fragment
     * Quand l'utilisateur clique sur "J'ai pris ce médicament"
     */
    public interface OnMedicationClickListener {
        void onTakeMedicationClick(Medication medication);
    }

    // ═══════════════════════════════════════════════════════════════
    // CONSTRUCTEUR
    // ═══════════════════════════════════════════════════════════════

    /**
     * Constructeur de l'Adapter
     *
     * @param context Contexte Android
     * @param listener Interface pour gérer les clics
     */
    public MedicationAdapter(Context context, OnMedicationClickListener listener) {
        this.context = context;
        this.medicationList = new ArrayList<>(); // Liste vide au départ
        this.listener = listener;
    }

    // ═══════════════════════════════════════════════════════════════
    // MÉTHODES OBLIGATOIRES DU RecyclerView.Adapter
    // ═══════════════════════════════════════════════════════════════

    /**
     * MÉTHODE 1 : Créer un nouveau ViewHolder
     * Appelée quand le RecyclerView a besoin d'une nouvelle "assiette"
     *
     * @return Un ViewHolder vide prêt à être rempli
     */
    @NonNull
    @Override
    public MedicationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Gonfler (inflate) le layout XML de la carte
        View view = LayoutInflater.from(context).inflate(R.layout.item_medication_card, parent, false);
        return new MedicationViewHolder(view);
    }

    /**
     * MÉTHODE 2 : Remplir un ViewHolder avec des données
     * Appelée pour afficher le médicament à la position "position"
     *
     * @param holder Le ViewHolder à remplir
     * @param position Position dans la liste (0, 1, 2, ...)
     */
    @Override
    public void onBindViewHolder(@NonNull MedicationViewHolder holder, int position) {
        Medication medication = medicationList.get(position);
        holder.bind(medication); // Remplir la carte avec les données
    }

    /**
     * MÉTHODE 3 : Retourner le nombre total d'éléments
     *
     * @return Nombre de médicaments dans la liste
     */
    @Override
    public int getItemCount() {
        return medicationList.size();
    }

    // ═══════════════════════════════════════════════════════════════
    // MÉTHODE PUBLIQUE : METTRE À JOUR LA LISTE
    // ═══════════════════════════════════════════════════════════════

    /**
     * Mettre à jour la liste des médicaments et rafraîchir l'affichage
     * Appelée depuis le Fragment après le chargement Firebase
     *
     * @param medications Nouvelle liste de médicaments
     */
    public void setMedications(List<Medication> medications) {
        this.medicationList = medications;
        notifyDataSetChanged(); // Dire au RecyclerView de se redessiner
    }

    // ═══════════════════════════════════════════════════════════════
    // CLASSE INTERNE : ViewHolder
    // ═══════════════════════════════════════════════════════════════

    /**
     * ViewHolder : Représente UNE carte de médicament
     * Contient toutes les vues (TextView, ImageView, Button...)
     *
     * ANALOGIE : C'est comme une "assiette réutilisable"
     * Au lieu de créer une nouvelle assiette à chaque fois,
     * on la réutilise et on change juste le contenu
     */
    class MedicationViewHolder extends RecyclerView.ViewHolder {

        // Références vers les vues du layout
        private ImageView ivMedicationImage;        // Image du médicament
        private TextView tvMedicationName;          // Nom + dosage
        private TextView tvMedicationFrequency;     // Fréquence (ex: "2 fois par jour")
        private LinearLayout layoutDoseTimes;       // Container pour les heures
        private TextView tvMedicationStock;         // Stock
        private MaterialButton btnTakeMedication;   // Bouton "J'ai pris ce médicament"

        /**
         * Constructeur du ViewHolder
         * Initialise toutes les références vers les vues
         */
        public MedicationViewHolder(@NonNull View itemView) {
            super(itemView);

            // Lier les vues avec les IDs du XML
            ivMedicationImage = itemView.findViewById(R.id.iv_medication_image);
            tvMedicationName = itemView.findViewById(R.id.tv_medication_name);
            tvMedicationFrequency = itemView.findViewById(R.id.tv_medication_frequency);
            layoutDoseTimes = itemView.findViewById(R.id.layout_dose_times);
            tvMedicationStock = itemView.findViewById(R.id.tv_medication_stock);
            btnTakeMedication = itemView.findViewById(R.id.btn_take_medication);
        }

        /**
         * Remplir la carte avec les données d'un médicament
         * C'est ici que la "magie" opère !
         *
         * @param medication Le médicament à afficher
         */
        public void bind(Medication medication) {

            // ═══════════════════════════════════════════════════════
            // 1. AFFICHER LE NOM ET LE DOSAGE
            // ═══════════════════════════════════════════════════════

            String nomAvecDosage = medication.getNom() + " " + medication.getDosage();
            tvMedicationName.setText(nomAvecDosage);
            // Ex: "Doliprane 500 mg"

            // ═══════════════════════════════════════════════════════
            // 2. AFFICHER LA FRÉQUENCE
            // ═══════════════════════════════════════════════════════

            tvMedicationFrequency.setText(medication.getFrequence());
            // Ex: "2 fois par jour"

            // ═══════════════════════════════════════════════════════
            // 3. CHARGER L'IMAGE AVEC GLIDE
            // ═══════════════════════════════════════════════════════

            if (medication.getImageUrl() != null && !medication.getImageUrl().isEmpty()) {
                // Utiliser Glide pour charger l'image depuis l'URL
                Glide.with(context)
                        .load(medication.getImageUrl())
                        .apply(new RequestOptions()
                                .transform(new RoundedCorners(16))  // Coins arrondis
                                .placeholder(R.drawable.logo)        // Image pendant le chargement
                                .error(R.drawable.logo))            // Image si erreur
                        .into(ivMedicationImage);
            } else {
                // Si pas d'URL, afficher le logo par défaut
                ivMedicationImage.setImageResource(R.drawable.logo);
            }

            // ═══════════════════════════════════════════════════════
            // 4. AFFICHER LES HEURES DE PRISE (BADGES)
            // ═══════════════════════════════════════════════════════

            afficherHeuresDePrise(medication.getHeuresDePrise());
            // Ex: Affiche "08:00" et "20:00" dans des badges

            // ═══════════════════════════════════════════════════════
            // 5. AFFICHER LE STOCK AVEC COULEUR CONDITIONNELLE
            // ═══════════════════════════════════════════════════════

            afficherStock(medication);
            // Ex: "Stock : 30 comprimés (15 jours restants)"
            // Couleur rouge si < 3 jours, vert sinon

            // ═══════════════════════════════════════════════════════
            // 6. GÉRER LE CLIC SUR LE BOUTON
            // ═══════════════════════════════════════════════════════

            btnTakeMedication.setOnClickListener(v -> {
                if (listener != null) {
                    // Notifier le Fragment que le bouton a été cliqué
                    listener.onTakeMedicationClick(medication);
                }
            });
        }

        /**
         * Afficher les heures de prise sous forme de badges colorés
         * Ex: ["08:00", "20:00"] → Deux badges bleus
         *
         * @param heures Liste des heures
         */
        private void afficherHeuresDePrise(List<String> heures) {
            // Vider le container avant d'ajouter de nouveaux badges
            layoutDoseTimes.removeAllViews();

            if (heures == null || heures.isEmpty()) {
                return; // Rien à afficher
            }

            // Pour chaque heure, créer un badge
            for (String heure : heures) {
                // Créer un TextView pour le badge
                TextView badge = new TextView(context);
                badge.setText(heure);
                badge.setTextSize(12);
                badge.setTextColor(Color.WHITE);
                badge.setPadding(24, 12, 24, 12); // Padding interne

                // Couleur de fond (couleur primaire teal)
                badge.setBackgroundColor(context.getResources().getColor(R.color.primary_teal));

                // Coins arrondis (en utilisant un drawable)
                badge.setBackground(context.getResources().getDrawable(R.drawable.bg_time_badge));

                // Marges entre les badges
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(0, 0, 16, 0); // Marge à droite de 16dp
                badge.setLayoutParams(params);

                // Ajouter le badge au container
                layoutDoseTimes.addView(badge);
            }
        }

        /**
         * Afficher le stock avec couleur conditionnelle
         *
         * RÈGLE :
         * - Stock < 3 jours → ROUGE (alerte)
         * - Stock >= 3 jours → VERT (OK)
         *
         * @param medication Le médicament
         */
        private void afficherStock(Medication medication) {
            String stockText = medication.getStockFormate();
            tvMedicationStock.setText(stockText);
            // Ex: "Stock : 30 comprimés (15 jours restants)"

            // Choisir la couleur selon le niveau de stock
            if (medication.isStockFaible()) {
                // Stock faible : ROUGE
                tvMedicationStock.setTextColor(Color.RED);
            } else {
                // Stock OK : VERT
                tvMedicationStock.setTextColor(context.getResources().getColor(R.color.primary_green));
            }
        }
    }
}