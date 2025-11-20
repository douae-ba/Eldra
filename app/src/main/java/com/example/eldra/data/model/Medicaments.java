package com.example.eldra.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.annotation.NonNull;

@Entity(tableName = "medicaments")
public class Medicaments {


    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "medicamentId")
    public long medicamentId;

    @ColumnInfo(name = "nom")
    public String nom;

    @ColumnInfo(name = "imageUrl")
    public String imageUrl;

    @ColumnInfo(name = "description")
    public String description; // Info générique (ex: "Contre la douleur")

    @ColumnInfo(name = "dosage")
    public String dosage;

    public Medicaments(@NonNull String medicamentId, String nom, String imageUrl, String description, String dosage) {
        this.medicamentId = medicamentId;
        this.nom = nom;
        this.imageUrl = imageUrl;
        this.description = description;
        this.dosage = dosage;
    }

    public Medicaments() {}
}