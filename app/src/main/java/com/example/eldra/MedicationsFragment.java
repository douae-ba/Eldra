package com.example.eldra;

import android.app.Dialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.eldra.data.Repository.MedicationCacheRepository;
import com.example.eldra.data.model.Medication;
import com.example.eldra.ui.adapter.MedicationAdapter;
import com.example.eldra.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * Fragment pour afficher la liste des médicaments du jour
 *
 * ACCESSIBLE PAR :
 * - SUPERVISOR : voit ses propres médicaments
 * - CARE_RECIPIENT : voit ses propres médicaments
 *
 * FONCTIONNALITÉS :
 * 1. Afficher la liste des médicaments (AVEC ou SANS internet)
 * 2. Permettre de confirmer la prise
 * 3. Décrémenter le stock automatiquement
 *
 * ✅ NOUVEAU : Fonctionne maintenant HORS LIGNE grâce au cache Room !
 */
public class MedicationsFragment extends Fragment implements MedicationAdapter.OnMedicationClickListener {

    // ═══════════════════════════════════════════════════════════════
    // CONSTANTES
    // ═══════════════════════════════════════════════════════════════

    private static final String TAG = "MedicationsFragment";

    // ═══════════════════════════════════════════════════════════════
    // VUES
    // ═══════════════════════════════════════════════════════════════

    private RecyclerView recyclerView;
    private LinearLayout tvNoMedications;
    private TextView tvTitle;
    private FloatingActionButton fabAddMedication;

    // ═══════════════════════════════════════════════════════════════
    // COMPOSANTS
    // ═══════════════════════════════════════════════════════════════

    private SessionManager sessionManager;
    private MedicationAdapter adapter;
    private MedicationCacheRepository repository; // ✅ CHANGEMENT : Nouveau Repository avec cache

    // ═══════════════════════════════════════════════════════════════
    // CYCLE DE VIE DU FRAGMENT
    // ═══════════════════════════════════════════════════════════════

    /**
     * Méthode appelée pour créer la vue du Fragment
     * C'est le point d'entrée principal
     */
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Gonfler le layout XML
        View view = inflater.inflate(R.layout.fragment_medications, container, false);

        // Initialiser tous les composants
        initialiserComposants(view);

        // Configurer le RecyclerView
        configurerRecyclerView();

        // Charger les médicaments (Firebase OU Room selon disponibilité internet)
        chargerMedicaments();

        return view;
    }

    // ═══════════════════════════════════════════════════════════════
    // INITIALISATION
    // ═══════════════════════════════════════════════════════════════

    /**
     * Initialiser tous les composants du Fragment
     *
     * @param view La vue racine du Fragment
     */
    private void initialiserComposants(View view) {
        Log.d(TAG, "🔧 Initialisation des composants");

        // Initialiser SessionManager et Repository
        sessionManager = new SessionManager(requireContext());
        repository = new MedicationCacheRepository(requireContext()); //  Nouveau Repository
        

        // Lier les vues avec les IDs du XML
        recyclerView = view.findViewById(R.id.recycler_medications);
        tvNoMedications = view.findViewById(R.id.tv_no_medications);
        tvTitle = view.findViewById(R.id.tv_title_medications);
        fabAddMedication = view.findViewById(R.id.fab_add_medication);

        // Définir le titre
        if (tvTitle != null) {
            tvTitle.setText("Mes Médicaments");
        }

        // Gérer le bouton FAB (Floating Action Button)
        // Ce bouton sera implémenté par votre collègue
        if (fabAddMedication != null) {
            // Cacher le bouton si l'utilisateur est CARE_RECIPIENT
            // Seul le SUPERVISOR peut ajouter des médicaments
            if (!sessionManager.isSupervisor()) {
                fabAddMedication.setVisibility(View.GONE);
            } else {
                fabAddMedication.setOnClickListener(v -> {
                    // TODO: Sera implémenté par votre collègue
                    Toast.makeText(requireContext(),
                            "Fonctionnalité d'ajout (à implémenter par collègue)",
                            Toast.LENGTH_SHORT).show();
                });
            }
        }
    }

    /**
     * Configurer le RecyclerView avec l'Adapter
     */
    private void configurerRecyclerView() {
        Log.d(TAG, "🔧 Configuration du RecyclerView");

        // Créer l'Adapter avec le callback
        adapter = new MedicationAdapter(requireContext(), this);

        // Configurer le RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
    }

    // ═══════════════════════════════════════════════════════════════
    // CHARGEMENT DES DONNÉES
    // ═══════════════════════════════════════════════════════════════

    /**
     * Charger les médicaments (Firebase OU Room selon connexion)
     *
     * ÉTAPES :
     * 1. Récupérer l'userId depuis SessionManager
     * 2. Appeler le Repository (détecte automatiquement si internet disponible)
     * 3. Afficher les résultats dans le RecyclerView
     *
     * ✅ NOUVEAU : Le Repository gère automatiquement le mode offline !
     */
    private void chargerMedicaments() {
        String userId = sessionManager.getUserId();
        Log.d(TAG, "📥 Chargement des médicaments pour l'utilisateur: " + userId);

        // Afficher un message de chargement
        afficherChargement();

        // ✅ CHANGEMENT : Appeler le nouveau Repository
        // Il détectera automatiquement s'il faut charger depuis Firebase ou Room
        repository.getMedicamentsDuJourPourPatient(userId, new MedicationCacheRepository.OnMedicationsLoadedListener() {

            /**
             * Callback appelé quand les médicaments sont chargés avec succès
             * (depuis Firebase OU depuis Room)
             */
            @Override
            public void onSuccess(List<Medication> medications) {
                Log.d(TAG, "✅ Médicaments chargés avec succès: " + medications.size());

                // S'assurer qu'on est sur le thread UI
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Vérifier si la liste est vide
                        if (medications.isEmpty()) {
                            afficherMessageAucunMedicament();
                        } else {
                            afficherListeMedicaments(medications);
                        }
                    });
                }
            }

            /**
             * Callback appelé en cas d'erreur
             */
            @Override
            public void onError(String error) {
                Log.e(TAG, "❌ Erreur lors du chargement: " + error);

                // S'assurer qu'on est sur le thread UI
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        afficherMessageAucunMedicament();
                        Toast.makeText(requireContext(), "Erreur: " + error, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    // ═══════════════════════════════════════════════════════════════
    // AFFICHAGE DES ÉTATS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Afficher le message de chargement
     */
    private void afficherChargement() {
        tvNoMedications.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        // Le texte "Chargement..." sera géré par le XML
    }

    /**
     * Afficher le message "Aucun médicament"
     */
    private void afficherMessageAucunMedicament() {
        recyclerView.setVisibility(View.GONE);
        tvNoMedications.setVisibility(View.VISIBLE);
        // Le texte "Aucun médicament pour aujourd'hui" est déjà dans le XML
    }

    /**
     * Afficher la liste des médicaments
     *
     * @param medications Liste des médicaments à afficher
     */
    private void afficherListeMedicaments(List<Medication> medications) {
        recyclerView.setVisibility(View.VISIBLE);
        tvNoMedications.setVisibility(View.GONE);

        // Passer les données à l'Adapter
        adapter.setMedications(medications);
    }

    // ═══════════════════════════════════════════════════════════════
    // GESTION DES CLICS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Callback appelé quand l'utilisateur clique sur "J'ai pris ce médicament"
     * Implémente l'interface MedicationAdapter.OnMedicationClickListener
     *
     * @param medication Le médicament concerné
     */
    @Override
    public void onTakeMedicationClick(Medication medication) {
        Log.d(TAG, "🖱️ Clic sur le bouton de prise pour: " + medication.getNom());
        afficherDialogConfirmation(medication);
    }

    // ═══════════════════════════════════════════════════════════════
    // DIALOG DE CONFIRMATION
    // ═══════════════════════════════════════════════════════════════

    /**
     * Afficher le pop-up de confirmation
     *
     * CONTENU DU POP-UP :
     * - Image du médicament
     * - Question "Avez-vous pris [nom] ?"
     * - Info "Cela réduira votre stock de 1 comprimé"
     * - Bouton "Oui, je l'ai pris"
     * - Bouton "Annuler"
     *
     * @param medication Le médicament concerné
     */
    private void afficherDialogConfirmation(Medication medication) {
        Log.d(TAG, "💬 Affichage du dialog de confirmation");

        // Créer le Dialog
        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE); // Pas de titre par défaut
        dialog.setContentView(R.layout.dialog_confirm_medication);
        dialog.setCancelable(true); // Peut être fermé en cliquant à l'extérieur

        // Récupérer les vues du dialog
        ImageView ivDialogImage = dialog.findViewById(R.id.iv_dialog_medication_image);
        TextView tvDialogQuestion = dialog.findViewById(R.id.tv_dialog_question);
        TextView tvDialogInfo = dialog.findViewById(R.id.tv_dialog_info);
        MaterialButton btnConfirmYes = dialog.findViewById(R.id.btn_confirm_yes);
        MaterialButton btnConfirmCancel = dialog.findViewById(R.id.btn_confirm_cancel);

        // Charger l'image du médicament avec Glide
        if (medication.getImageUrl() != null && !medication.getImageUrl().isEmpty()) {
            Glide.with(requireContext())
                    .load(medication.getImageUrl())
                    .placeholder(R.drawable.logo)
                    .error(R.drawable.logo)
                    .into(ivDialogImage);
        } else {
            ivDialogImage.setImageResource(R.drawable.logo);
        }

        // Construire la question
        String question = "Avez-vous pris " + medication.getNom() + " " + medication.getDosage() + " ?";
        tvDialogQuestion.setText(question);

        // L'info est déjà définie dans le XML
        // tvDialogInfo.setText("Cela réduira votre stock de 1 comprimé.");

        // Bouton CONFIRMER
        btnConfirmYes.setOnClickListener(v -> {
            dialog.dismiss(); // Fermer le dialog
            confirmerPriseMedicament(medication); // Enregistrer la prise
        });

        // Bouton ANNULER
        btnConfirmCancel.setOnClickListener(v -> {
            dialog.dismiss(); // Juste fermer le dialog
        });

        // Afficher le dialog
        dialog.show();

        // Ajuster la taille du dialog (optionnel)
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // CONFIRMATION DE LA PRISE
    // ═══════════════════════════════════════════════════════════════

    /**
     * Confirmer la prise du médicament et mettre à jour (Firebase ET Room)
     *
     * ACTIONS :
     * 1. Créer un document dans historique_prise (Firebase + Room)
     * 2. Décrémenter le stock (Firebase + Room)
     * 3. Recharger la liste pour afficher le nouveau stock
     *
     * ✅ NOUVEAU : Fonctionne même sans internet !
     *
     * @param medication Le médicament qui a été pris
     */
    private void confirmerPriseMedicament(Medication medication) {
        Log.d(TAG, "✅ Confirmation de la prise du médicament: " + medication.getNom());

        // Afficher un toast de chargement
        Toast.makeText(requireContext(), "Enregistrement...", Toast.LENGTH_SHORT).show();

        // ✅ CHANGEMENT : Appeler le nouveau Repository
        // Il sauvegarde dans Firebase ET Room (ou seulement Room si pas d'internet)
        repository.enregistrerPriseMedicament(medication, new MedicationCacheRepository.OnMedicationTakenListener() {

            /**
             * Callback appelé quand la prise est enregistrée avec succès
             */
            @Override
            public void onSuccess() {
                Log.d(TAG, "🎉 Prise enregistrée avec succès");

                // S'assurer qu'on est sur le thread UI
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Afficher un message de succès
                        Toast.makeText(requireContext(),
                                "✅ Médicament pris avec succès !",
                                Toast.LENGTH_SHORT).show();

                        // Recharger la liste pour mettre à jour le stock
                        chargerMedicaments();
                    });
                }
            }

            /**
             * Callback appelé en cas d'erreur
             */
            @Override
            public void onError(String error) {
                Log.e(TAG, "❌ Erreur lors de l'enregistrement: " + error);

                // S'assurer qu'on est sur le thread UI
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Afficher un message d'erreur
                        Toast.makeText(requireContext(),
                                "❌ Erreur: " + error,
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
}