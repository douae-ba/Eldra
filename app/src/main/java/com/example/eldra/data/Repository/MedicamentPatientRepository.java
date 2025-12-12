package com.example.eldra.data.Repository;

import android.content.Context;

import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.datasource.room.MedicamentPatientDAO;
import com.example.eldra.data.model.MedicamentPatient;

import java.util.List;

public class MedicamentPatientRepository {

    private final MedicamentPatientDAO medicamentPatientDAO;

    public MedicamentPatientRepository(Context context){

        AppDatabase db=AppDatabase.getDatabase(context);
        medicamentPatientDAO=db.medicamentPatientDao();
    }

    public List<MedicamentPatient> getMedicamentsForPatient(String patientId){
        return medicamentPatientDAO.getMedicamentsForPatient(patientId);
    }

}
