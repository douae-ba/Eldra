package com.example.eldra.data.datasource.room;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.eldra.data.model.HistoriquePrise;

import java.util.List;

@Dao
public interface HistoriquePriseDAO {

    @Insert
    void insert(HistoriquePrise historique);

    @Query("SELECT * FROM historique_prise WHERE patientId = :patientId")
    List<HistoriquePrise> getHistoriqueForPatient(String patientId);

    @Delete
    void delete(HistoriquePrise historique);

    @Update
    void update(HistoriquePrise historique);


    @Query("SELECT * FROM historique_prise WHERE medicamentId = :medicamentId AND patientId = :patientId AND heurePrevue = :heurePrevue LIMIT 1")
    HistoriquePrise getPrise(String medicamentId, String patientId, long heurePrevue);


}
