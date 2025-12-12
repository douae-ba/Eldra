package com.example.eldra.data.datasource.room;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import com.example.eldra.data.model.MedicamentPatient;

import java.util.List;

@Dao
public interface MedicamentPatientDAO {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(MedicamentPatient medicamentPatient);

    @Query("SELECT * FROM medicament_patient WHERE patientId = :patientId")
    List<MedicamentPatient> getMedicamentsForPatient(String patientId);

    @Delete
    void delete(MedicamentPatient medicamentPatient);

    @Update
    void update(MedicamentPatient medicamentPatient);


}
