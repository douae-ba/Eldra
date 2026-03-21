package com.example.eldra.data.Repository;

import android.content.Context;
import android.util.Log;

import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.datasource.room.MedicamentsDAO;
import com.example.eldra.data.model.Medicaments;
import com.example.eldra.data.model.Medication;  // ✅ CHANGÉ
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.List;

public class MedicamentsRepository {

    private static final String TAG = "MedicamentsRepository";
    private final MedicamentsDAO medicamentsDAO;
    private final FirebaseFirestore firestore;
    private final StorageReference storageRef;

    public MedicamentsRepository(Context context) {
        AppDatabase db = AppDatabase.getDatabase(context);
        this.medicamentsDAO = db.medicamentDao();
        this.firestore = FirebaseFirestore.getInstance();
        this.storageRef = FirebaseStorage.getInstance().getReference();
    }

    // Ajouter un médicament
    public void insertMedicament(Medicaments medicament) {
        new Thread(() -> medicamentsDAO.insert(medicament)).start();

        // Ajouter dans Firestore (l'ID du document sera auto-généré)
        firestore.collection("Medicaments")
                .add(medicament)
                .addOnSuccessListener(docRef ->
                        Log.d(TAG, "Médicament ajouté dans Firestore"))
                .addOnFailureListener(e ->
                        Log.e(TAG, "Erreur ajout médicament", e));
    }

    // Récupérer les médicaments d'un patient
    public void getMedicationsForPatient(
            String patientId,
            OnCompleteListener<List<Medication>> callback  // ✅ CHANGÉ
    ) {
        Log.d(TAG, "getMedicationsForPatient appelé avec patientId=" + patientId);

        firestore.collection("medicament_patient")
                .whereEqualTo("patientId", patientId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    Log.d(TAG, "Nombre de relations trouvées: " + querySnapshot.size());

                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        Log.d(TAG, "Document brut: " + doc.getId() + " => " + doc.getData());
                    }

                    if (querySnapshot.isEmpty()) {
                        Log.d(TAG, "Aucun médicament trouvé pour ce patient");
                        callback.onSuccess(new ArrayList<>());
                        return;
                    }

                    List<Medication> result = new ArrayList<>();  // ✅ CHANGÉ
                    int[] count = {0};
                    int total = querySnapshot.size();

                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        String medicamentId = doc.getString("medicamentId");
                        Long stockLong = doc.getLong("stock");
                        List<String> heuresDePrise = (List<String>) doc.get("heuresDePrise");

                        int stock = stockLong != null ? stockLong.intValue() : 0;

                        if (medicamentId == null || medicamentId.isEmpty()) {
                            Log.e(TAG, "medicamentId manquant dans: " + doc.getId());
                            count[0]++;
                            if (count[0] == total) callback.onSuccess(result);
                            continue;
                        }

                        Log.d(TAG, "Recherche du médicament avec medicamentId: " + medicamentId);

                        // 🔥 RECHERCHE PAR CHAMP medicamentId (pas par document ID)
                        firestore.collection("Medicaments")
                                .whereEqualTo("medicamentId", medicamentId)
                                .limit(1)
                                .get()
                                .addOnSuccessListener(medSnapshot -> {
                                    Log.d(TAG, "Résultat recherche pour " + medicamentId + ": " + medSnapshot.size() + " documents");

                                    if (medSnapshot.isEmpty()) {
                                        Log.e(TAG, "Aucun médicament trouvé avec medicamentId: " + medicamentId);
                                        count[0]++;
                                        if (count[0] == total) callback.onSuccess(result);
                                        return;
                                    }

                                    try {
                                        DocumentSnapshot medDoc = medSnapshot.getDocuments().get(0);
                                        Medicaments med = medDoc.toObject(Medicaments.class);

                                        if (med != null) {
                                            Log.d(TAG, "✅ Médicament trouvé: " + med.getNom());

                                            // ✅ CHANGÉ - Créer Medication au lieu de MedicationWithDetails
                                            Medication item = new Medication();
                                            item.setMedicamentId(med.getMedicamentId());
                                            item.setNom(med.getNom());
                                            item.setImageUrl(med.getImageUrl());
                                            item.setDosage(med.getDosage());
                                            item.setStock(stock);
                                            item.setHeuresDePrise(heuresDePrise);

                                            result.add(item);
                                        } else {
                                            Log.e(TAG, "❌ Conversion a retourné null");
                                        }
                                    } catch (Exception e) {
                                        Log.e(TAG, "❌ Erreur conversion: " + e.getMessage(), e);
                                    }

                                    count[0]++;
                                    if (count[0] == total) {
                                        Log.d(TAG, "Chargement terminé: " + result.size() + " médicaments");
                                        callback.onSuccess(result);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "❌ Erreur recherche Firestore: " + e.getMessage(), e);
                                    count[0]++;
                                    if (count[0] == total) callback.onSuccess(result);
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur récupération medicament_patient", e);
                    callback.onFailure(e);
                });
    }

    // Interface de callback
    public interface OnCompleteListener<T> {
        void onSuccess(T result);
        void onFailure(Exception e);
    }

    public interface OnMedicamentResult {
        void onSuccess(String medicamentId, Medicaments medicament);
        void onFailure(Exception e);
    }

    public void updateMedicationDosage(String medicamentId, String newDosage, OnCompleteListener<Void> callback) {
        firestore.collection("Medicaments")
                .whereEqualTo("medicamentId", medicamentId)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        String docId = querySnapshot.getDocuments().get(0).getId();
                        firestore.collection("Medicaments")
                                .document(docId)
                                .update("dosage", newDosage)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Dosage mis à jour avec succès");
                                    callback.onSuccess(null);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Erreur mise à jour dosage", e);
                                    callback.onFailure(e);
                                });
                    } else {
                        callback.onFailure(new Exception("Médicament introuvable"));
                    }
                })
                .addOnFailureListener(callback::onFailure);
    }

    // Mettre à jour le stock et les heures dans medicament_patient
    public void updatePatientMedicationDetails(String patientId, String medicamentId, int newStock, List<String> newHeures, OnCompleteListener<Void> callback) {
        firestore.collection("medicament_patient")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("medicamentId", medicamentId)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        String docId = querySnapshot.getDocuments().get(0).getId();
                        firestore.collection("medicament_patient")
                                .document(docId)
                                .update("stock", newStock, "heuresDePrise", newHeures)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Stock et heures mis à jour avec succès");
                                    callback.onSuccess(null);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Erreur mise à jour stock/heures", e);
                                    callback.onFailure(e);
                                });
                    } else {
                        callback.onFailure(new Exception("Relation medicament_patient introuvable"));
                    }
                })
                .addOnFailureListener(callback::onFailure);
    }

    // Supprimer un médicament de la liste d'un patient
    public void deletePatientMedication(String patientId, String medicamentId, OnCompleteListener<Void> callback) {
        firestore.collection("medicament_patient")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("medicamentId", medicamentId)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshots -> {
                    if (!querySnapshots.isEmpty()) {
                        String docId = querySnapshots.getDocuments().get(0).getId();
                        firestore.collection("medicament_patient")
                                .document(docId)
                                .delete()
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Médicament supprimé avec succès");
                                    callback.onSuccess(null);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Erreur suppression", e);
                                    callback.onFailure(e);
                                });
                    } else {
                        callback.onFailure(new Exception("Médicament introuvable"));
                    }
                })
                .addOnFailureListener(callback::onFailure);
    }
}