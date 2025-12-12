package com.example.eldra.data.Repository;

import android.content.Context;
import android.net.Uri;

import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.datasource.room.MedicamentsDAO;
import com.example.eldra.data.model.Medicaments;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.List;

public class MedicamentsRepository {

    private final MedicamentsDAO medicamentsDAO;
    private final FirebaseFirestore firestore;
    private final StorageReference storageRef;


    public MedicamentsRepository(Context context){
        AppDatabase db = AppDatabase.getDatabase(context);
        this.medicamentsDAO = db.medicamentDao();
        this.firestore = FirebaseFirestore.getInstance();
        this.storageRef = FirebaseStorage.getInstance().getReference();

    }
    // Ajouter un médicament
    public void insertMedicament(Medicaments medicament) {
        new Thread(() -> medicamentsDAO.insert(medicament)).start();
        firestore.collection("medicaments").document(String.valueOf(medicament.medicamentId)).set(medicament);
    }

    // Mettre à jour un médicament
    public void updateMedicament(Medicaments medicament) {
        new Thread(() -> medicamentsDAO.update(medicament)).start();
        firestore.collection("medicaments").document(String.valueOf(medicament.medicamentId)).set(medicament);
    }

    //supprimer un médicament
    public void deleteMedicament(Medicaments medicament) {
        new Thread(() -> medicamentsDAO.delete(medicament)).start();
        firestore.collection("medicaments").document(String.valueOf(medicament.medicamentId)).delete();
    }

    // Récupérer tous les médicaments (local)
    public List<Medicaments> getAllMedicaments() {
        return medicamentsDAO.getAllMedicaments();
    }


    // Synchroniser depuis Firebase
    public void syncMedicamentsFromFirebase() {
        firestore.collection("medicaments").get().addOnSuccessListener(snapshot -> {
            new Thread(() -> {
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    Medicaments medicament = doc.toObject(Medicaments.class);
                    if (medicament != null) {
                        medicamentsDAO.insert(medicament);
                    }
                }
            }).start();
        });
    }





}
