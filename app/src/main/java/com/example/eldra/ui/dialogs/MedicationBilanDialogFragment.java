package com.example.eldra.ui.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.MedicationBilan;
import com.example.eldra.ui.adapters.MedicationBilanAdapter;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MedicationBilanDialogFragment extends DialogFragment {

    private static final String TAG = "MedicationBilanDialog";
    private static final String ARG_PATIENT_ID = "patient_id";
    private static final String ARG_PATIENT_NAME = "patient_name";

    private String patientId;
    private String patientName;
    private FirebaseFirestore db;

    private RecyclerView rvMedicationBilan;
    private TextView tvNoMedications;
    private MedicationBilanAdapter adapter;

    /**
     * Méthode statique pour créer une nouvelle instance du DialogFragment
     * @param patientId ID du patient dont on veut voir le bilan
     * @param patientName Nom du patient pour l'affichage
     * @return Instance du DialogFragment
     */
    public static MedicationBilanDialogFragment newInstance(String patientId, String patientName) {
        MedicationBilanDialogFragment fragment = new MedicationBilanDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PATIENT_ID, patientId);
        args.putString(ARG_PATIENT_NAME, patientName);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            patientId = getArguments().getString(ARG_PATIENT_ID);
            patientName = getArguments().getString(ARG_PATIENT_NAME);
        }
        db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        // Supprimer le titre par défaut du dialog
        if (dialog.getWindow() != null) {
            dialog.getWindow().requestFeature(Window.FEATURE_NO_TITLE);
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_medication_bilan_dialog, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialiser les vues
        ImageButton btnClose = view.findViewById(R.id.btn_close_dialog);
        rvMedicationBilan = view.findViewById(R.id.rv_medication_bilan);
        tvNoMedications = view.findViewById(R.id.tv_no_medications);

        // Configuration du bouton fermer
        btnClose.setOnClickListener(v -> dismiss());

        // Configuration du RecyclerView
        adapter = new MedicationBilanAdapter();
        rvMedicationBilan.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMedicationBilan.setAdapter(adapter);

        // Charger les données
        loadMedicationBilan();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Définir la taille du dialog (90% de la largeur de l'écran)
        if (getDialog() != null && getDialog().getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            getDialog().getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    /**
     * Charge le bilan des médicaments depuis Firebase
     */
    private void loadMedicationBilan() {
        Log.d(TAG, "=== DÉBUT CHARGEMENT BILAN ===");
        Log.d(TAG, "Patient ID: " + patientId);
        Log.d(TAG, "Patient Name: " + patientName);

        // Étape 1 : Récupérer tous les médicaments du patient depuis medicament_patient
        db.collection("medicament_patient")
                .whereEqualTo("patientId", patientId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "✅ Requête medicament_patient SUCCESS");
                    Log.d(TAG, "Nombre de documents retournés: " + queryDocumentSnapshots.size());

                    if (queryDocumentSnapshots.isEmpty()) {
                        Log.e(TAG, "❌ Aucun médicament trouvé pour patientId: " + patientId);
                        showNoMedications();
                        return;
                    }

                    // Afficher tous les documents pour debug
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Log.d(TAG, "📄 Document ID: " + doc.getId());
                        Log.d(TAG, "   Données: " + doc.getData());
                    }

                    List<MedicationBilan> bilanList = new ArrayList<>();
                    Map<String, Integer> expectedDosesMap = new HashMap<>();
                    List<String> medicamentIds = new ArrayList<>();

                    // Utiliser un tableau pour rendre les variables "effectively final"
                    final int[] totalToProcess = {0};
                    final int[] processedCount = {0};

                    // Première passe : compter les médicaments valides
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String medicamentId = doc.getString("medicamentId");
                        List<String> heuresDePrise = (List<String>) doc.get("heuresDePrise");
                        int frequenceParJour = (heuresDePrise != null) ? heuresDePrise.size() : 0;

                        if (medicamentId != null && frequenceParJour > 0) {
                            totalToProcess[0]++;
                        }
                    }

                    Log.d(TAG, "Nombre de médicaments valides à traiter: " + totalToProcess[0]);

                    if (totalToProcess[0] == 0) {
                        Log.e(TAG, "❌ Aucun médicament valide trouvé");
                        showNoMedications();
                        return;
                    }

                    // Deuxième passe : traiter les médicaments
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String medicamentId = doc.getString("medicamentId");

                        // Calculer les doses attendues depuis heuresDePrise
                        List<String> heuresDePrise = (List<String>) doc.get("heuresDePrise");
                        int frequenceParJour = (heuresDePrise != null) ? heuresDePrise.size() : 0;

                        Log.d(TAG, "🔍 Traitement document:");
                        Log.d(TAG, "   medicamentId: " + medicamentId);
                        Log.d(TAG, "   heuresDePrise: " + heuresDePrise);
                        Log.d(TAG, "   frequenceParJour (calculée): " + frequenceParJour);

                        if (medicamentId != null && frequenceParJour > 0) {
                            medicamentIds.add(medicamentId);

                            // Calcul sur 7 jours
                            int totalExpected = frequenceParJour * 7;
                            expectedDosesMap.put(medicamentId, totalExpected);

                            // Récupérer le nom depuis la collection Medicaments
                            db.collection("Medicaments")
                                    .document(medicamentId)
                                    .get()
                                    .addOnSuccessListener(medicamentDoc -> {
                                        String medicamentNom = "Médicament inconnu";

                                        Log.d(TAG, "📦 Medicaments/" + medicamentId);
                                        Log.d(TAG, "   Existe: " + medicamentDoc.exists());

                                        if (medicamentDoc.exists()) {
                                            Log.d(TAG, "   Données: " + medicamentDoc.getData());

                                            String nom = medicamentDoc.getString("nom");
                                            String dosage = medicamentDoc.getString("dosage");

                                            Log.d(TAG, "   nom: " + nom);
                                            Log.d(TAG, "   dosage: " + dosage);

                                            // Construction du nom complet
                                            if (nom != null && !nom.trim().isEmpty() && !"null".equalsIgnoreCase(nom)) {
                                                medicamentNom = nom.trim();

                                                if (dosage != null && !dosage.trim().isEmpty() && !"null".equalsIgnoreCase(dosage)) {
                                                    medicamentNom += " " + dosage.trim();
                                                }
                                            } else {
                                                medicamentNom = "Médicament " + medicamentId;
                                            }
                                        } else {
                                            Log.e(TAG, "   ❌ Document n'existe pas");
                                            medicamentNom = "Médicament " + medicamentId;
                                        }

                                        Log.d(TAG, "   Nom final: " + medicamentNom);

                                        // Créer un objet bilan
                                        MedicationBilan bilan = new MedicationBilan(
                                                medicamentId,
                                                medicamentNom,
                                                totalExpected,
                                                0 // Sera mis à jour après
                                        );
                                        bilanList.add(bilan);

                                        processedCount[0]++;
                                        Log.d(TAG, "   Progression: " + processedCount[0] + "/" + totalToProcess[0]);

                                        // Si c'est le dernier médicament traité, charger l'historique
                                        if (processedCount[0] == totalToProcess[0]) {
                                            Log.d(TAG, "✅ Tous les médicaments traités: " + bilanList.size());
                                            loadHistoriquePrises(medicamentIds, bilanList);
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "❌ Erreur récupération nom médicament " + medicamentId, e);

                                        // Créer quand même un bilan avec nom par défaut
                                        MedicationBilan bilan = new MedicationBilan(
                                                medicamentId,
                                                "Médicament " + medicamentId,
                                                totalExpected,
                                                0
                                        );
                                        bilanList.add(bilan);

                                        processedCount[0]++;

                                        // Si c'est le dernier, charger l'historique
                                        if (processedCount[0] == totalToProcess[0]) {
                                            loadHistoriquePrises(medicamentIds, bilanList);
                                        }
                                    });

                            Log.d(TAG, "   ✅ Médicament ajouté à la liste");
                        } else {
                            Log.e(TAG, "   ❌ Données invalides (medicamentId ou frequence manquante)");
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ ERREUR lors du chargement des médicaments", e);
                    Toast.makeText(getContext(), "Erreur: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    dismiss();
                });
    }

    /**
     * Charge l'historique des prises pour calculer le nombre de prises effectuées
     * SUR LES 7 DERNIERS JOURS UNIQUEMENT (en filtrant par priseId)
     */
    private void loadHistoriquePrises(List<String> medicamentIds, List<MedicationBilan> bilanList) {
        Log.d(TAG, "=== CHARGEMENT HISTORIQUE ===");
        Log.d(TAG, "Médicaments à rechercher: " + medicamentIds);

        if (medicamentIds.isEmpty()) {
            Log.e(TAG, "❌ Aucun ID de médicament à rechercher");
            showBilanResults(bilanList);
            return;
        }

        // Calculer la date d'il y a 7 jours au format AAAAMMJJ
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -7);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd", Locale.FRENCH);
        String dateLimit = sdf.format(calendar.getTime());

        Log.d(TAG, "📅 Date limite (7 jours): " + dateLimit);
        Log.d(TAG, "📅 Date aujourd'hui: " + new SimpleDateFormat("yyyyMMdd", Locale.FRENCH).format(Calendar.getInstance().getTime()));

        // Firestore limite à 10 éléments dans whereIn
        List<String> idsToQuery = medicamentIds.subList(0, Math.min(10, medicamentIds.size()));
        Log.d(TAG, "IDs pour la requête (max 10): " + idsToQuery);

        db.collection("historique_prise")
                .whereEqualTo("patientId", patientId)
                .whereIn("medicamentId", idsToQuery)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "✅ Requête historique_prise SUCCESS");
                    Log.d(TAG, "Nombre total de documents: " + queryDocumentSnapshots.size());

                    // Compter les prises par médicament (filtrer par date dans le code)
                    Map<String, Integer> prisesCount = new HashMap<>();
                    int prisesIgnorees = 0;

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String medicamentId = doc.getString("medicamentId");
                        String statut = doc.getString("statut");
                        String priseId = doc.getString("priseId");

                        // Extraire la date du priseId (format: AAAAMMJJHHMMSS)
                        String datePrise = null;
                        if (priseId != null && priseId.length() >= 8) {
                            datePrise = priseId.substring(0, 8); // Récupérer AAAAMMJJ
                        }

                        Log.d(TAG, "🔍 Traitement prise:");
                        Log.d(TAG, "   Document ID: " + doc.getId());
                        Log.d(TAG, "   medicamentId: " + medicamentId);
                        Log.d(TAG, "   statut: " + statut);
                        Log.d(TAG, "   priseId: " + priseId);
                        Log.d(TAG, "   datePrise extraite: " + datePrise);

                        // Vérifier si c'est dans les 7 derniers jours ET pris
                        boolean isDansLaPeriode = datePrise != null && datePrise.compareTo(dateLimit) >= 0;
                        boolean estPris = "PRIS".equals(statut);

                        Log.d(TAG, "   Dans période 7j: " + isDansLaPeriode + " (datePrise >= " + dateLimit + ")");
                        Log.d(TAG, "   Est PRIS: " + estPris);

                        if (medicamentId != null && estPris && isDansLaPeriode) {
                            prisesCount.put(medicamentId,
                                    prisesCount.getOrDefault(medicamentId, 0) + 1);
                            Log.d(TAG, "   ✅ Prise comptée (total pour médicament " + medicamentId + ": " + prisesCount.get(medicamentId) + ")");
                        } else {
                            prisesIgnorees++;
                            String raison = "";
                            if (!estPris) raison = "statut != PRIS";
                            else if (!isDansLaPeriode) raison = "hors période 7 jours";
                            else raison = "medicamentId null";
                            Log.d(TAG, "   ⏭️ Prise ignorée (" + raison + ")");
                        }
                    }

                    Log.d(TAG, "📊 RÉSUMÉ:");
                    Log.d(TAG, "   Total documents: " + queryDocumentSnapshots.size());
                    Log.d(TAG, "   Prises comptées: " + (queryDocumentSnapshots.size() - prisesIgnorees));
                    Log.d(TAG, "   Prises ignorées: " + prisesIgnorees);
                    Log.d(TAG, "   Répartition par médicament: " + prisesCount);

                    // Mettre à jour les bilans avec les vraies données
                    for (MedicationBilan bilan : bilanList) {
                        int prisesPrises = prisesCount.getOrDefault(bilan.getMedicamentId(), 0);
                        bilan.setPrisesPrises(prisesPrises);

                        Log.d(TAG, "📊 Bilan final pour " + bilan.getMedicamentNom() + ":");
                        Log.d(TAG, "   ID: " + bilan.getMedicamentId());
                        Log.d(TAG, "   Prises effectuées (7 jours): " + prisesPrises);
                        Log.d(TAG, "   Total attendu (7 jours): " + bilan.getTotalPrisesAttendues());
                        Log.d(TAG, "   Compliance: " + String.format(Locale.FRENCH, "%.1f%%", bilan.getCompliancePercentage()));
                    }

                    showBilanResults(bilanList);
                    Log.d(TAG, "=== FIN CHARGEMENT BILAN ===");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ ERREUR lors du chargement de l'historique", e);
                    Log.e(TAG, "   Type: " + e.getClass().getSimpleName());
                    Log.e(TAG, "   Message: " + e.getMessage());

                    // Afficher quand même les médicaments avec 0 prises
                    Log.d(TAG, "⚠️ Affichage des médicaments sans historique");
                    showBilanResults(bilanList);
                });
    }

    /**
     * Affiche les résultats du bilan
     */
    private void showBilanResults(List<MedicationBilan> bilanList) {
        if (bilanList.isEmpty()) {
            Log.e(TAG, "❌ Liste finale vide");
            showNoMedications();
        } else {
            Log.d(TAG, "✅ Affichage de " + bilanList.size() + " médicaments");
            adapter.setBilanList(bilanList);
            rvMedicationBilan.setVisibility(View.VISIBLE);
            tvNoMedications.setVisibility(View.GONE);
        }
    }

    /**
     * Affiche le message "Aucun médicament"
     */
    private void showNoMedications() {
        rvMedicationBilan.setVisibility(View.GONE);
        tvNoMedications.setVisibility(View.VISIBLE);
    }
}