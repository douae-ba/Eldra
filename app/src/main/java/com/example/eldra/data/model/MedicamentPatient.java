package com.example.eldra.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

@Entity(tableName = "medicament_patient")
public class MedicamentPatient {

    @PrimaryKey(autoGenerate = true)
    public long id; // ID local pour Android

    // CLÉ 1 : Qui prend le médicament ?
    @ColumnInfo(name = "patientId", index = true)
    public String patientId;

    // CLÉ 2 : Quel médicament ? (L'ID venant de la table Medicament)
    @ColumnInfo(name = "medicamentRefId", index = true)
    public long medicamentRefId;

    // Infos spécifiques au patient
    @ColumnInfo(name = "stock")
    public int stock; // "Mon" stock de ce médicament

    @ColumnInfo(name = "heuresDePrise")
    public String heuresDePrise; // "Mes" heures (ex: "08:00, 20:00")

    public MedicamentPatient(String patientId, long medicamentRefId, int stock, String heuresDePrise) {
        this.patientId = patientId;
        this.medicamentRefId = medicamentRefId;
        this.stock = stock;
        this.heuresDePrise = heuresDePrise;
    }

    public MedicamentPatient() {}
}