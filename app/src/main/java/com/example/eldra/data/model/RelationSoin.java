package com.example.eldra.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;

import com.google.firebase.firestore.Exclude;

import java.util.UUID;

@Entity(tableName = "relation_soin",
        foreignKeys = {
                @ForeignKey(entity = User.class,
                        parentColumns = "userId",
                        childColumns = "aidantId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = User.class,
                        parentColumns = "userId",
                        childColumns = "patientId",
                        onDelete = ForeignKey.CASCADE)
        })
public class RelationSoin {

    // ✅ CHANGÉ : long → String pour compatibilité Firebase
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "relationId")
    public String relationId;

    @ColumnInfo(name = "aidantId", index = true)
    public String aidantId;

    @ColumnInfo(name = "patientId", index = true)
    public String patientId;

    @ColumnInfo(name = "nomRelation")
    public String nomRelation;

    @ColumnInfo(name = "statut")
    public String statut;

    @ColumnInfo(name = "createdAt")
    public Long createdAt;

    @ColumnInfo(name = "updatedAt")
    public Long updatedAt;

    // ════════════════════════════════════════════════════════════
    // CONSTRUCTEURS
    // ════════════════════════════════════════════════════════════

    /**
     * Constructeur vide pour Room et Firebase
     */
    public RelationSoin() {
        // Générer un ID unique si pas fourni par Firebase
        this.relationId = UUID.randomUUID().toString();
    }

    /**
     * Constructeur avec paramètres
     */
    public RelationSoin(String aidantId, String patientId, String nomRelation) {
        this.relationId = UUID.randomUUID().toString();  // ✅ Générer ID unique
        this.aidantId = aidantId;
        this.patientId = patientId;
        this.nomRelation = nomRelation;
        this.statut = "pending";
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    // ════════════════════════════════════════════════════════════
    // GETTERS ET SETTERS
    // ════════════════════════════════════════════════════════════

    public String getRelationId() {
        return relationId;
    }

    public void setRelationId(String relationId) {
        this.relationId = relationId;
    }

    public String getAidantId() {
        return aidantId;
    }

    public void setAidantId(String aidantId) {
        this.aidantId = aidantId;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getNomRelation() {
        return nomRelation;
    }

    public void setNomRelation(String nomRelation) {
        this.nomRelation = nomRelation;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
        this.updatedAt = System.currentTimeMillis();
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public Long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Long updatedAt) {
        this.updatedAt = updatedAt;
    }

    // ════════════════════════════════════════════════════════════
    // MÉTHODES UTILITAIRES POUR COMPATIBILITÉ
    // ════════════════════════════════════════════════════════════

    /**
     * Alias pour getId() - retourne l'ID de la relation
     */
    public String getId() {
        return relationId;
    }

    /**
     * Définit l'ID de la relation (utilisé après création Firebase)
     */
    public void setId(String id) {
        this.relationId = id;
    }

    /**
     * Alias pour getAidantId()
     */
    public String getSupervisorId() {
        return aidantId;
    }

    public void setSupervisorId(String supervisorId) {
        this.aidantId = supervisorId;
    }

    /**
     * Alias pour getNomRelation()
     */
    public String getRelationship() {
        return nomRelation;
    }

    public void setRelationship(String relationship) {
        this.nomRelation = relationship;
    }

    /**
     * Alias pour getStatut()
     */
    public String getStatus() {
        return statut;
    }

    public void setStatus(String status) {
        this.statut = status;
        this.updatedAt = System.currentTimeMillis();
    }

    // ════════════════════════════════════════════════════════════
    // MÉTHODES DE VALIDATION
    // ════════════════════════════════════════════════════════════

    /**
     * Vérifie si la relation est acceptée
     */
    public boolean isAccepted() {
        return "accepted".equalsIgnoreCase(statut);
    }

    /**
     * Vérifie si la relation est en attente
     */
    public boolean isPending() {
        return "pending".equalsIgnoreCase(statut);
    }

    /**
     * Vérifie si la relation est rejetée
     */
    public boolean isRejected() {
        return "rejected".equalsIgnoreCase(statut);
    }
}