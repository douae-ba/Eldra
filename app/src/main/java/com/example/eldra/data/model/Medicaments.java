package com.example.eldra.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.annotation.NonNull;

import com.google.firebase.firestore.PropertyName;

@Entity(tableName = "medicaments")
public class Medicaments {

    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "medicamentId")
    private String medicamentId = "";

    @ColumnInfo(name = "nom")
    @PropertyName("nom")
    private String nom;

    @ColumnInfo(name = "imageUrl")
    private String imageUrl;

    @ColumnInfo(name = "description")
    private String description; // Info générique (ex: "Contre la douleur")

    @ColumnInfo(name = "dosage")
    private String dosage;

    // ═══════════════════════════════════════════════════════════════
    // CONSTRUCTEURS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Constructeur vide OBLIGATOIRE pour Firestore et Room
     */
    public Medicaments() {
        this.medicamentId = "";
    }

    /**
     * Constructeur avec paramètres
     */
    public Medicaments(@NonNull String medicamentId, String nom, String imageUrl, String description, String dosage) {
        this.medicamentId = medicamentId;
        this.nom = nom;
        this.imageUrl = imageUrl;
        this.description = description;
        this.dosage = dosage;
    }

    // ═══════════════════════════════════════════════════════════════
    // GETTERS ET SETTERS - OBLIGATOIRES pour Firestore
    // ═══════════════════════════════════════════════════════════════

    @NonNull
    public String getMedicamentId() {
        return medicamentId;
    }

    public void setMedicamentId(@NonNull String medicamentId) {
        this.medicamentId = medicamentId;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }
}