package com.example.eldra.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;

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
    }

