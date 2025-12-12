package com.example.eldra.data.datasource.room;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.eldra.data.model.RelationSoin;
import com.example.eldra.data.model.User;

import java.util.List;

@Dao
public interface RelationSoinDAO {

    @Insert
    void insert(RelationSoin relation);

    @Update
    void update(RelationSoin relation);

    @Query("SELECT * FROM relation_soin WHERE aidantId = :aidantId AND statut='accepted'")
    List<RelationSoin> getRelationsForAidant(String aidantId);

    @Query("SELECT * FROM relation_soin WHERE patientId = :patientId")
    List<RelationSoin> getRelationsForPatient(String patientId);

    @Delete
    void delete(RelationSoin relation);

    @Query("SELECT u.* FROM users u " +
            "INNER JOIN relation_soin r ON u.userId = r.patientId " +
            "WHERE r.aidantId = :aidantId AND r.statut = 'accepted'")
    LiveData<List<User>> getPatientsForAidant(String aidantId);


    @Query("SELECT COUNT(*) FROM relation_soin WHERE aidantId = :aidantId AND patientId = :patientId AND statut = 'accepted'")
    int isPatientLinkedToAidant(String aidantId, String patientId);


    @Query("SELECT * FROM relation_soin WHERE aidantId = :aidantId AND patientId = :patientId")
    List<RelationSoin> findRelation(String aidantId, String patientId);

    @Query("SELECT * FROM relation_soin WHERE statut = 'pending' AND patientId = :patientId")
    List<RelationSoin> getPendingRequestsForPatient(String patientId);

    @Query("DELETE FROM relation_soin WHERE relationId = :relationId")
    void deleteByRelationId(long relationId);

    @Query("SELECT * FROM relation_soin")
    List<RelationSoin> getAllRelations();

    @Query("SELECT * FROM relation_soin WHERE relationId = :relationId")
    RelationSoin getRelationById(long relationId);

    @Query("UPDATE relation_soin SET statut = :status, updatedAt = :timestamp WHERE relationId = :relationId")
    void updateStatus(long relationId, String status, long timestamp);


}
