package com.example.eldra.ui.viewmodel;

import android.app.Application;
import android.util.Log;
import com.example.eldra.data.Repository.OnCompleteListener;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.eldra.data.Repository.MedicamentsRepository;
import com.example.eldra.data.model.Medication;  // ✅ CHANGÉ

import java.util.List;

public class MedicationViewModel extends AndroidViewModel {

    private final MutableLiveData<List<Medication>> medicationLiveData = new MutableLiveData<>();  // ✅ CHANGÉ

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);

    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final MedicamentsRepository medicamentsRepository;
    private static final String TAG = "MedicationViewModel";

    public MedicationViewModel(Application application) {
        super(application);
        this.medicamentsRepository = new MedicamentsRepository(application);
    }

    public MutableLiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<List<Medication>> getMedication() {  // ✅ CHANGÉ
        return medicationLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public void loadMedicationsForPatient(String patientId) {
        Log.d("MedicationViewModel", "loadMedicationsForPatient appelé avec patientId=" + patientId);

        if (patientId == null || patientId.isEmpty()) {
            errorLiveData.postValue("Aucun patient avec cet ID");
            return;
        }

        loading.postValue(true);

        medicamentsRepository.getMedicationsForPatient(patientId,
                new MedicamentsRepository.OnCompleteListener<List<Medication>>() {  // ✅ CHANGÉ
                    @Override
                    public void onSuccess(List<Medication> result) {  // ✅ CHANGÉ
                        Log.d("MedicationViewModel", "Succès - Nombre de médicaments: " + result.size());
                        loading.postValue(false);
                        medicationLiveData.postValue(result);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e("MedicationViewModel", "Erreur de chargement", e);
                        loading.postValue(false);
                        errorLiveData.postValue("Erreur de chargement des médicaments: " + e.getMessage());
                    }
                });
    }

    /**
     * Mettre à jour un médicament (dosage, stock, heures)
     */
    public void updateMedication(String patientId, String medicamentId, String newDosage,
                                 int newStock, List<String> newHeures) {
        Log.d(TAG, "updateMedication appelé");
        loading.postValue(true);

        // Étape 1: Mettre à jour le dosage dans Medicaments
        medicamentsRepository.updateMedicationDosage(medicamentId, newDosage,
                new MedicamentsRepository.OnCompleteListener<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        Log.d(TAG, "Dosage mis à jour, mise à jour des détails patient...");

                        // Étape 2: Mettre à jour stock et heures dans medicament_patient
                        medicamentsRepository.updatePatientMedicationDetails(patientId, medicamentId,
                                newStock, newHeures,
                                new MedicamentsRepository.OnCompleteListener<Void>() {
                                    @Override
                                    public void onSuccess(Void result) {
                                        Log.d(TAG, "Mise à jour complète réussie");
                                        loading.postValue(false);
                                        Log.d(TAG, "Médicament modifié avec succès");
                                        // Recharger la liste
                                        loadMedicationsForPatient(patientId);
                                    }

                                    @Override
                                    public void onFailure(Exception e) {
                                        Log.e(TAG, "Erreur mise à jour détails patient", e);
                                        loading.postValue(false);
                                        errorLiveData.postValue("Erreur de modification: " + e.getMessage());
                                    }
                                });
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Erreur mise à jour dosage", e);
                        loading.postValue(false);
                        errorLiveData.postValue("Erreur de modification: " + e.getMessage());
                    }
                });
    }

    /**
     * Supprimer un médicament de la liste du patient
     */
    public void deleteMedication(String patientId, String medicamentId) {
        Log.d(TAG, "deleteMedication appelé pour medicamentId=" + medicamentId);
        loading.postValue(true);

        medicamentsRepository.deletePatientMedication(patientId, medicamentId,
                new MedicamentsRepository.OnCompleteListener<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        Log.d(TAG, "✅ Suppression réussie, rechargement de la liste...");
                        // Recharger la liste APRÈS le message de succès
                        loadMedicationsForPatient(patientId);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "❌ Erreur suppression", e);
                        loading.postValue(false);
                        errorLiveData.postValue("Erreur de suppression: " + e.getMessage());
                    }
                });
    }
}