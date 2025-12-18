package com.example.eldra.ui.viewmodel;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.datasource.room.HistoriquePriseDAO;
import com.example.eldra.data.model.HistoriquePrise;
import com.example.eldra.data.model.Medicaments;
import com.example.eldra.utils.AlarmHelper;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;
import com.example.eldra.ui.patient.RappelMedicamentActivity;

public class RappelMedicamentViewModel extends AndroidViewModel {

    private final MutableLiveData<Medicaments> medicamentLiveData = new MutableLiveData<>();

    public LiveData<Medicaments> getMedicamentLiveData() {
        return medicamentLiveData;
    }

    private final AppDatabase db;
    private final HistoriquePriseDAO historiqueDao;

    public RappelMedicamentViewModel(@NonNull Application application) {
        super(application);
        db = AppDatabase.getDatabase(application);

        historiqueDao = db.historiquePriseDao();
    }

    // 1️⃣ Récupérer les heures depuis Firebase et programmer les alarmes
    public void syncMedicationsFromFirebase(String patientId, String medicamentId) {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        firestore.collection("medication_patient")
                .document(String.valueOf(medicamentId))
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        List<String> heures = (List<String>) document.get("heuresDePrise");
                        for (String heure : heures) {
                            long timeMillis = convertToMillis(heure);
                            AlarmHelper.schedule(getApplication(), medicamentId, patientId, timeMillis);
                        }
                    }
                });
    }

    //Récupérer les données du médicaments
    public void getMedicament(String medicamentId) {
        FirebaseFirestore firestore=FirebaseFirestore.getInstance();
        firestore.collection("Medicaments")
                .document(String.valueOf(medicamentId))
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()){
                        String nom=document.getString("nom");
                        String imageUrl= document.getString("imageUrl");
                        String description = document.getString("description");
                        String dosage = document.getString("dosage");

                        //creation d'un objet médicaments
                        Medicaments medicament=new Medicaments(
                                medicamentId,
                                nom, imageUrl,
                                description, dosage);
                        medicamentLiveData.setValue(medicament);
                    }else {
                        Log.w("Firestore", "Le document n'existe pas");
                    }
                })
                .addOnFailureListener(e ->{
                    Log.e("getMedicament","erreur firestore",e);
                });
    }

    // 2️⃣ Enregistrer un choix dans l’historique
    public void saveHistorique(String medicamentId, String patientId, long heurePrevue,
                               String statut, int snoozeCount) {
        long heureReelle = System.currentTimeMillis();
        HistoriquePrise prise = new HistoriquePrise(
                medicamentId,
                patientId,
                heurePrevue,
                heureReelle,
                statut,
                snoozeCount
        );

        // ⚠️ Toujours faire l’insertion en background
        Executors.newSingleThreadExecutor().execute(() -> {
            historiqueDao.insert(prise);
        });
    }

    // 3️⃣ Convertir une heure "HH:mm" en timestamp
    private long convertToMillis(String heure) {
        Calendar cal = Calendar.getInstance();
        String[] parts = heure.split(":");
        cal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
        cal.set(Calendar.MINUTE, Integer.parseInt(parts[1]));
        cal.set(Calendar.SECOND, 0);
        return cal.getTimeInMillis();
    }


    public void handleMedicamentAction(String medicamentId, String patientId, long heurePrevue, String action) {
        Executors.newSingleThreadExecutor().execute(() -> {

            // Récupérer l'entrée existante pour ce medicament + patient + heure
            HistoriquePrise existing = historiqueDao.getPrise(medicamentId, patientId, heurePrevue);

            switch (action) {
                case "PRIS":
                    if (existing == null || existing.statut.equals("POSTPONED")) {
                        // enregistrer comme “PRIS”
                        HistoriquePrise prise = new HistoriquePrise(
                                medicamentId,
                                patientId,
                                heurePrevue,
                                System.currentTimeMillis(),
                                "PRIS",
                                existing != null ? existing.snoozeCount : 0
                        );
                        historiqueDao.insert(prise);
                    }
                    break;

                case "POSTPONED":
                    int newSnooze = existing != null ? existing.snoozeCount + 1 : 1;

                    if (newSnooze > 3) {
                        // 4ème report ou plus → considérer comme SAUTE
                        HistoriquePrise skipped = new HistoriquePrise(
                                medicamentId,
                                patientId,
                                heurePrevue,
                                System.currentTimeMillis(),
                                "SAUTE",
                                newSnooze
                        );
                        historiqueDao.insert(skipped);
                        // Optionnel : afficher un toast ou log
                        Log.i("MedicamentAction", "Médicament considéré comme SAUTE après 4 reports");
                    } else {
                        // moins de 4 → POSTPONED
                        HistoriquePrise postponed = new HistoriquePrise(
                                medicamentId,
                                patientId,
                                heurePrevue,
                                System.currentTimeMillis(),
                                "POSTPONED",
                                newSnooze
                        );
                        historiqueDao.insert(postponed);

                        // reprogrammer l'alarme 15 min plus tard
                        long newTimeMillis = System.currentTimeMillis() + 15 * 60 * 1000;
                        AlarmHelper.schedule(getApplication(), medicamentId, patientId, newTimeMillis);
                    }
                    break;


                case "SAUTE":
                    if (existing == null || !existing.statut.equals("SAUTE")) {
                        HistoriquePrise skipped = new HistoriquePrise(
                                medicamentId,
                                patientId,
                                heurePrevue,
                                System.currentTimeMillis(),
                                "SAUTE",
                                existing != null ? existing.snoozeCount : 0
                        );
                        historiqueDao.insert(skipped);
                    }
                    break;
            }
        });
    }


}
