package com.example.eldra.data.Repository;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.eldra.data.model.Medication;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Repository pour gérer toutes les opérations Firebase liées aux médicaments
 * VERSION CORRIGÉE - Gestion robuste des null
 */
public class MedicationFirebaseRepository {

    private static final String TAG = "MedicationFirebaseRepo";

    private static final String COLLECTION_MEDICAMENTS = "Medicaments";
    private static final String COLLECTION_MEDICAMENT_PATIENT = "medicament_patient";
    private static final String COLLECTION_HISTORIQUE_PRISE = "historique_prise";

    private FirebaseFirestore db;

    public MedicationFirebaseRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    public interface OnMedicationsLoadedListener {
        void onSuccess(List<Medication> medications);
        void onError(String error);
    }

    public interface OnMedicationTakenListener {
        void onSuccess();
        void onError(String error);
    }

    // ═══════════════════════════════════════════════════════════════
    // MÉTHODE CORRIGÉE : CHARGER LES MÉDICAMENTS
    // ═══════════════════════════════════════════════════════════════

    public void getmedicamentsDuJourPourPatient(String patientId, OnMedicationsLoadedListener listener) {
        Log.d(TAG, "🔍 Chargement des médicaments pour le patient: " + patientId);

        db.collection(COLLECTION_MEDICAMENT_PATIENT)
                .whereEqualTo("patientId", patientId)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {

                        if (task.isSuccessful() && task.getResult() != null) {

                            List<Medication> medications = new ArrayList<>();
                            int totalDocs = task.getResult().size();

                            Log.d(TAG, "📦 Nombre de documents medicament_patient trouvés: " + totalDocs);

                            if (totalDocs == 0) {
                                Log.d(TAG, "⚠️ Aucun médicament trouvé pour ce patient");
                                listener.onSuccess(medications);
                                return;
                            }

                            final int[] processedCount = {0};

                            for (QueryDocumentSnapshot medPatientDoc : task.getResult()) {

                                String medicamentPatientId = medPatientDoc.getId();
                                String medicamentId = medPatientDoc.getString("medicamentId");
                                List<String> heuresDePrise = (List<String>) medPatientDoc.get("heuresDePrise");

                                // ✅ CORRECTION : Gestion sécurisée du stock
                                Long stockLong = getLongSafely(medPatientDoc, "stock", 0L);
                                int stock = stockLong.intValue();

                                Log.d(TAG, "📄 Document medicament_patient: " + medicamentPatientId);
                                Log.d(TAG, "   medicamentId: " + medicamentId);
                                Log.d(TAG, "   stock: " + stock);
                                Log.d(TAG, "   heuresDePrise: " + heuresDePrise);

                                // ✅ CORRECTION 1 : Vérifier d'abord medicamentRef
                                DocumentReference medicamentRef = medPatientDoc.getDocumentReference("medicamentRef");

                                Log.d(TAG, "   medicamentRef existe: " + (medicamentRef != null));

                                if (medicamentRef != null) {
                                    Log.d(TAG, "   Chemin medicamentRef: " + medicamentRef.getPath());
                                }

                                // ✅ CORRECTION 2 : Si pas de medicamentRef, utiliser medicamentId
                                if (medicamentRef == null && medicamentId != null) {
                                    Log.d(TAG, "⚠️ Pas de medicamentRef, création depuis medicamentId: " + medicamentId);
                                    medicamentRef = db.collection(COLLECTION_MEDICAMENTS).document(medicamentId);
                                }

                                if (medicamentRef != null) {
                                    final DocumentReference finalRef = medicamentRef;

                                    medicamentRef.get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                                        @Override
                                        public void onComplete(@NonNull Task<DocumentSnapshot> medicamentTask) {

                                            if (medicamentTask.isSuccessful() && medicamentTask.getResult() != null) {
                                                DocumentSnapshot medicamentDoc = medicamentTask.getResult();

                                                Log.d(TAG, "🔍 Document Medicaments: " + finalRef.getPath());
                                                Log.d(TAG, "   Existe: " + medicamentDoc.exists());
                                                Log.d(TAG, "   Données complètes: " + medicamentDoc.getData());

                                                // ✅ CORRECTION 3 : Gestion robuste des champs null
                                                String nom = getStringSafely(medicamentDoc, "nom", "Médicament sans nom");
                                                String description = getStringSafely(medicamentDoc, "description", "Pas de description");
                                                String dosage = getStringSafely(medicamentDoc, "dosage", "Dosage non spécifié");
                                                String imageUrl = getStringSafely(medicamentDoc, "imageUrl", "");

                                                Log.d(TAG, "   nom récupéré: " + nom);
                                                Log.d(TAG, "   dosage récupéré: " + dosage);
                                                Log.d(TAG, "   description: " + description);

                                                // Créer l'objet Medication
                                                Medication medication = new Medication(
                                                        medicamentId,
                                                        nom,
                                                        description,
                                                        dosage,
                                                        imageUrl,
                                                        patientId,
                                                        heuresDePrise,
                                                        stock
                                                );
                                                medication.setMedicamentPatientId(medicamentPatientId);

                                                medications.add(medication);

                                                Log.d(TAG, "✅ Médicament ajouté: " + nom + " (" + dosage + ")");
                                            } else {
                                                Log.e(TAG, "❌ Erreur récupération Medicaments/" + medicamentId, medicamentTask.getException());
                                            }

                                            processedCount[0]++;
                                            Log.d(TAG, "Progression: " + processedCount[0] + "/" + totalDocs);

                                            if (processedCount[0] == totalDocs) {
                                                Log.d(TAG, "🎉 TERMINÉ: " + medications.size() + " médicaments chargés");
                                                listener.onSuccess(medications);
                                            }
                                        }
                                    });
                                } else {
                                    Log.e(TAG, "❌ Aucune référence disponible pour medicamentPatientId: " + medicamentPatientId);
                                    processedCount[0]++;

                                    if (processedCount[0] == totalDocs) {
                                        listener.onSuccess(medications);
                                    }
                                }
                            }

                        } else {
                            Log.e(TAG, "❌ Erreur requête medicament_patient", task.getException());
                            listener.onError("Erreur lors du chargement des médicaments");
                        }
                    }
                });
    }

    // ═══════════════════════════════════════════════════════════════
    // MÉTHODES UTILITAIRES SÉCURISÉES
    // ═══════════════════════════════════════════════════════════════

    /**
     * Récupère un String en toute sécurité depuis Firestore
     * Gère les cas : null, string vide, "null"
     */
    private String getStringSafely(DocumentSnapshot doc, String field, String defaultValue) {
        try {
            String value = doc.getString(field);

            // Si null ou vide ou string "null"
            if (value == null || value.trim().isEmpty() || "null".equalsIgnoreCase(value.trim())) {
                Log.d(TAG, "⚠️ Champ '" + field + "' null/vide, valeur par défaut: " + defaultValue);
                return defaultValue;
            }

            return value.trim();
        } catch (Exception e) {
            Log.e(TAG, "❌ Erreur lecture champ '" + field + "': " + e.getMessage());
            return defaultValue;
        }
    }

    /**
     * Récupère un Long en toute sécurité depuis Firestore
     * Gère les cas : null, String, Number
     */
    private Long getLongSafely(DocumentSnapshot doc, String field, Long defaultValue) {
        try {
            Object value = doc.get(field);

            if (value == null) {
                return defaultValue;
            }

            if (value instanceof Number) {
                return ((Number) value).longValue();
            }

            if (value instanceof String) {
                return Long.parseLong((String) value);
            }

            return defaultValue;
        } catch (Exception e) {
            Log.e(TAG, "❌ Erreur lecture champ '" + field + "': " + e.getMessage());
            return defaultValue;
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // MÉTHODE 2 : ENREGISTRER PRISE (INCHANGÉE)
    // ═══════════════════════════════════════════════════════════════

    public void enregistrerPriseMedicament(Medication medication, OnMedicationTakenListener listener) {
        Log.d(TAG, "💊 Enregistrement de la prise : " + medication.getNom());

        Map<String, Object> historiquePrise = new HashMap<>();
        historiquePrise.put("medicamentId", medication.getMedicamentId());
        historiquePrise.put("patientId", medication.getPatientId());
        historiquePrise.put("heureReelle", new Date());
        historiquePrise.put("statut", "PRIS");
        historiquePrise.put("priseId", genererPriseId());

        DocumentReference medicamentRef = db.collection(COLLECTION_MEDICAMENTS)
                .document(medication.getMedicamentId());
        historiquePrise.put("medicamentRef", medicamentRef);

        db.collection(COLLECTION_HISTORIQUE_PRISE)
                .add(historiquePrise)
                .addOnSuccessListener(documentReference -> {
                    Log.d(TAG, "✅ Historique créé avec succès");
                    decrementerStock(medication, listener);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur création historique", e);
                    listener.onError("Erreur lors de l'enregistrement");
                });
    }

    private void decrementerStock(Medication medication, OnMedicationTakenListener listener) {
        int nouveauStock = medication.getStock() - 1;

        if (nouveauStock < 0) {
            listener.onError("Stock insuffisant");
            return;
        }

        db.collection(COLLECTION_MEDICAMENT_PATIENT)
                .document(medication.getMedicamentPatientId())
                .update("stock", nouveauStock)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Stock décrémenté. Nouveau stock: " + nouveauStock);
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur décrémentation stock", e);
                    listener.onError("Erreur lors de la mise à jour du stock");
                });
    }

    private String genererPriseId() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault());
        return sdf.format(new Date());
    }
}