package com.example.eldra.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;

import java.util.List;

@Entity(tableName = "medicament_patient",
        foreignKeys = {
                // Lien vers le Patient (Si le patient est supprimé, son traitement aussi)
                @ForeignKey(entity = User.class,
                        parentColumns = "userId",
                        childColumns = "patientId",
                        onDelete = ForeignKey.CASCADE),
                // Lien vers le Médicament (Si le médicament disparait du catalogue, le traitement aussi)
                @ForeignKey(entity = Medicaments.class,
                        parentColumns = "medicamentId",
                        childColumns = "medicamentId",
                        onDelete = ForeignKey.CASCADE)
        })
public class MedicamentPatient {

    @PrimaryKey(autoGenerate = true)
    public long id; // ID local pour Android

    // CLÉ 1 : Qui prend le médicament ?
    @ColumnInfo(name = "patientId", index = true)
    public String patientId;

    // CLÉ 2 : Quel médicament ? (L'ID venant de la table Medicament)
    @ColumnInfo(name = "medicamentId", index = true)
    public String medicamentId;

    // Infos spécifiques au patient
    @ColumnInfo(name = "stock")
    public int stock; // "Mon" stock de ce médicament

    @ColumnInfo(name = "heuresDePrise")
    public List<String> heuresDePrise; // Liste des heures (ex: ["08:00", "20:00"])

    // ═══════════════════════════════════════════════════════════════
    // CONSTRUCTEURS
    // ═══════════════════════════════════════════════════════════════

    public MedicamentPatient() {}

    public MedicamentPatient(String patientId, String medicamentId, int stock, List<String> heuresDePrise) {
        this.patientId = patientId;
        this.medicamentId = medicamentId;
        this.stock = stock;
        this.heuresDePrise = heuresDePrise;
    }
}