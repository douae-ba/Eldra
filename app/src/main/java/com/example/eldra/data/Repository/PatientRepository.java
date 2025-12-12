package com.example.eldra.data.Repository;

import android.content.Context;

import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.datasource.room.HistoriquePriseDAO;
import com.example.eldra.data.datasource.room.MedicamentPatientDAO;
import com.example.eldra.data.datasource.room.RelationSoinDAO;
import com.example.eldra.data.datasource.room.UserDAO;
import com.example.eldra.data.model.HistoriquePrise;
import com.example.eldra.data.model.MedicamentPatient;
import com.example.eldra.data.model.RelationSoin;
import com.example.eldra.data.model.User;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class PatientRepository {
    private final UserDAO userDAO;
    private final RelationSoinDAO relationSoinDAO;
    private final MedicamentPatientDAO medicamentPatientDAO;
    private final HistoriquePriseDAO historiquePriseDAO;
    private final FirebaseFirestore firestore;

    public PatientRepository(Context context) {
        AppDatabase db = AppDatabase.getDatabase(context);
        this.userDAO = db.userDao();
        this.relationSoinDAO = db.relationSoinDao();
        this.medicamentPatientDAO = db.medicamentPatientDao();
        this.historiquePriseDAO = db.historiquePriseDao();
        this.firestore = FirebaseFirestore.getInstance();
    }

    // 🔹 Récupérer les médicaments d’un patient
    public List<MedicamentPatient> getTraitementsForPatient(String patientId) {
        return medicamentPatientDAO.getMedicamentsForPatient(patientId);
    }

    // 🔹 Récupérer l’historique de prise d’un patient
    public List<HistoriquePrise> getHistoriqueForPatient(String patientId) {
        return historiquePriseDAO.getHistoriqueForPatient(patientId);
    }

    // 🔹 Mettre à jour la géolocalisation
    public void updateLocalisation(String patientId, double lat, double lon, long timestamp) {
        new Thread(() -> {
            User user = userDAO.getUserById(patientId);
            if (user != null) {
                user.derniereLatitude = lat;
                user.derniereLongitude = lon;
                user.derniereLocalisationMiseAJour = timestamp;
                userDAO.update(user);
                firestore.collection("users").document(patientId).set(user);
            }
        }).start();
    }

    // 🔹 Synchroniser tous les patients depuis Firebase
    public void syncPatientsFromFirebase() {
        firestore.collection("users").get().addOnSuccessListener(snapshot -> {
            new Thread(() -> {
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    User user = doc.toObject(User.class);
                    if (user != null && "ROLE_PATIENT".equals(user.role)) {
                        userDAO.insert(user);
                    }
                }
            }).start();
        });
    }

    // 🔹 Ajouter une relation soin
    public void addRelation(RelationSoin relation) {
        new Thread(() -> relationSoinDAO.insert(relation)).start();
        String docId = relation.aidantId + "_" + relation.patientId;
        firestore.collection("relation_soin").document(docId).set(relation);
    }

    // 🔹 Ajouter un traitement
    public void addTraitement(MedicamentPatient traitement) {
        new Thread(() -> medicamentPatientDAO.insert(traitement)).start();
        String docId = traitement.patientId + "_" + traitement.medicamentId;
        firestore.collection("medicament_patient").document(docId).set(traitement);
    }

    // 🔹 Ajouter une prise
    public void enregistrerPrise(HistoriquePrise prise) {
        new Thread(() -> historiquePriseDAO.insert(prise)).start();
        firestore.collection("historique_prise").add(prise);
    }

    // 🔹 Récupérer les patients supervisés par un aidant
    public void getPatientsByAidant(String aidantId, OnPatientsLoaded callback) {
        firestore.collection("relation_soin")
                .whereEqualTo("aidantId", aidantId)
                .whereEqualTo("statut", "accepted")
                .get()
                .addOnSuccessListener(relationsSnapshot -> {
                    List<RelationSoin> relations = relationsSnapshot.toObjects(RelationSoin.class);

                    List<String> patientIds = new ArrayList<>();
                    for (RelationSoin relation : relations) {
                        patientIds.add(relation.patientId);
                    }

                    firestore.collection("users")
                            .whereIn("userId", patientIds)
                            .get()
                            .addOnSuccessListener(usersSnapshot -> {
                                List<User> users = usersSnapshot.toObjects(User.class);

                                // Construire une liste de maps {name, relation}
                                List<java.util.Map<String, String>> result = new ArrayList<>();
                                for (RelationSoin relation : relations) {
                                    for (User user : users) {
                                        if (user.userId.equals(relation.patientId)) {
                                            java.util.Map<String, String> item = new java.util.HashMap<>();
                                            item.put("name", user.firstName + " " + user.lastName);
                                            item.put("relation", relation.nomRelation);
                                            result.add(item);
                                        }
                                    }
                                }
                                callback.onLoaded(result);
                            });
                });
    }

    // Interface callback
    public interface OnPatientsLoaded {
        void onLoaded(List<java.util.Map<String, String>> patients);
    }




}

