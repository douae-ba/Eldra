package com.example.eldra.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;

import java.util.Date;

@Entity(tableName = "relation_soin",
        foreignKeys = {
                // Si l'aidant est supprimé, la relation est supprimée (CASCADE)
                @ForeignKey(entity = User.class,
                        parentColumns = "userId",
                        childColumns = "aidantId",
                        onDelete = ForeignKey.CASCADE),
                // Si le patient est supprimé, la relation est supprimée
                @ForeignKey(entity = User.class,
                        parentColumns = "userId",
                        childColumns = "patientId",
                        onDelete = ForeignKey.CASCADE)
        })
public class RelationSoin {

    @PrimaryKey(autoGenerate = true)
    public long relationId; // Clé auto-générée pour Room

    @ColumnInfo(name = "aidantId", index = true) // Index pour accélérer la recherche
    public String aidantId;

    @ColumnInfo(name = "patientId", index = true)
    public String patientId;

    @ColumnInfo(name = "nomRelation")
    public String nomRelation; // Ex: "Mère", "Père"

    @ColumnInfo(name = "statut")
    public String statut; // "pending" ou "accepted"

    @ColumnInfo(name = "createdAt")
    public Date createdAt;

    @ColumnInfo(name = "updatedAt")
    public Date updatedAt;

    // Constructeur pour Room
    public RelationSoin() {}
    public RelationSoin(String aidantId, String patientId, String nomRelation) {
        this.aidantId = aidantId;
        this.patientId = patientId;
        this.nomRelation = nomRelation;
        this.statut = "pending";
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }


    // Getters et Setters (TOUS nécessaires)
    public long getRelationId() { return relationId; }
    public void setRelationId(long relationId) { this.relationId = relationId; }

    public String getAidantId() { return aidantId; }
    public void setAidantId(String aidantId) { this.aidantId = aidantId; }

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getNomRelation() { return nomRelation; }
    public void setNomRelation(String nomRelation) { this.nomRelation = nomRelation; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) {
        this.statut = statut;
        this.updatedAt = new Date();
    }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public Date getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Date updatedAt) { this.updatedAt = updatedAt; }

    // Méthodes utilitaires
    public String getId() { return String.valueOf(relationId); }
    public void setId(String id) {
        try {
            this.relationId = Long.parseLong(id);
        } catch (NumberFormatException e) {
            // Ignorer
        }
    }

    public String getSupervisorId() { return aidantId; }
    public void setSupervisorId(String supervisorId) { this.aidantId = supervisorId; }

    public String getRelationship() { return nomRelation; }
    public void setRelationship(String relationship) { this.nomRelation = relationship; }

    public String getStatus() { return statut; }
    public void setStatus(String status) {
        this.statut = status;
        this.updatedAt = new Date();
    }
}

