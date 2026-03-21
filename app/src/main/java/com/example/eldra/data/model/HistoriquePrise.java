package com.example.eldra.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;

@Entity(tableName = "historique_prise",
        foreignKeys = {
                @ForeignKey(entity = Medicaments.class,
                        parentColumns = "medicamentId",
                        childColumns = "medicamentId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = User.class,
                        parentColumns = "userId",
                        childColumns = "patientId",
                        onDelete = ForeignKey.CASCADE)
        })
public class HistoriquePrise {

    @PrimaryKey(autoGenerate = true)
    public long priseId; // Clé auto-générée

    @ColumnInfo(name = "medicamentId", index = true)
    public String medicamentId;

    @ColumnInfo(name = "patientId", index = true)
    public String patientId;

    @ColumnInfo(name = "heurePrevue")
    public long heurePrevue; // Timestamp

    @ColumnInfo(name = "heureReelle")
    public long heureReelle; // Timestamp du clic

    @ColumnInfo(name = "statut")
    public String statut; // "PRIS", "SAUTE", "MANQUE"

    @ColumnInfo(name = "snoozeCount")
    public int snoozeCount; // Nombre de reports (0 à 4)

    @ColumnInfo(name = "superviseurId")
    public String superviseurId; // Pour notifier un aidant spécifique

    // ═══════════════════════════════════════════════════════════════
    // CONSTRUCTEURS
    // ═══════════════════════════════════════════════════════════════

    public HistoriquePrise() {}

    /**
     * Constructeur de base (sans snooze ni superviseur)
     */
    public HistoriquePrise(String medicamentId, String patientId, long heurePrevue, long heureReelle, String statut) {
        this.medicamentId = medicamentId;
        this.patientId = patientId;
        this.heurePrevue = heurePrevue;
        this.heureReelle = heureReelle;
        this.statut = statut;
        this.snoozeCount = 0;
    }

    /**
     * Constructeur complet (avec snooze)
     */
    public HistoriquePrise(String medicamentId, String patientId, long heurePrevue, long heureReelle, String statut, int snoozeCount) {
        this.medicamentId = medicamentId;
        this.patientId = patientId;
        this.heurePrevue = heurePrevue;
        this.heureReelle = heureReelle;
        this.statut = statut;
        this.snoozeCount = snoozeCount;
    }
}