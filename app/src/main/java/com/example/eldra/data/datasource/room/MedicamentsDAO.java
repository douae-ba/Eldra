package com.example.eldra.data.datasource.room;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.eldra.data.model.Medicaments;

import java.util.List;

@Dao
public interface MedicamentsDAO {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(Medicaments medicament);

    @Query("SELECT * FROM medicaments")
    List<Medicaments> getAllMedicaments();

    @Query("SELECT * FROM medicaments WHERE medicamentId = :id")
    Medicaments getMedicamentById(String id);  // ✅ Changé : long → String

    @Delete
    void delete(Medicaments medicament);

    @Update
    void update(Medicaments medicament);
}