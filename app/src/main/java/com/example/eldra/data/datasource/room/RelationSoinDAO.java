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

    // ════════════════════════════════════════════════════════════
    // OPÉRATIONS CRUD DE BASE
    // ════════════════════════════════════════════════════════════

    /**
     * Insère ou remplace une relation (gestion des conflits automatique)
     * @param relation La relation à insérer
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(RelationSoin relation);

    /**
     * Met à jour une relation existante
     * @param relation La relation à mettre à jour
     */
    @Update
    void update(RelationSoin relation);

    /**
     * Supprime une relation
     * @param relation La relation à supprimer
     */
    @Delete
    void delete(RelationSoin relation);

    // ════════════════════════════════════════════════════════════
    // REQUÊTES PAR ID
    // ════════════════════════════════════════════════════════════

    /**
     * Récupère une relation par son ID
     * @param relationId L'ID de la relation (String UUID)
     * @return La relation ou null si inexistante
     */
    @Query("SELECT * FROM relation_soin WHERE relationId = :relationId")
    RelationSoin getRelationById(String relationId);

    // ════════════════════════════════════════════════════════════
    // REQUÊTES PAR UTILISATEUR (AIDANT)
    // ════════════════════════════════════════════════════════════

    /**
     * Récupère toutes les relations ACCEPTÉES pour un aidant
     * Utilisé pour afficher la liste des patients supervisés
     * @param aidantId L'ID de l'aidant/superviseur
     * @return Liste des relations acceptées
     */
    @Query("SELECT * FROM relation_soin WHERE aidantId = :aidantId AND statut='accepted'")
    List<RelationSoin> getRelationsForAidant(String aidantId);

    // ════════════════════════════════════════════════════════════
    // REQUÊTES PAR UTILISATEUR (PATIENT)
    // ════════════════════════════════════════════════════════════

    /**
     * Récupère toutes les relations pour un patient (tous statuts)
     * @param patientId L'ID du patient
     * @return Liste de toutes les relations du patient
     */
    @Query("SELECT * FROM relation_soin WHERE patientId = :patientId")
    List<RelationSoin> getRelationsForPatient(String patientId);

    /**
     * Récupère les demandes EN ATTENTE pour un patient
     * Utilisé pour afficher les notifications de demandes de supervision
     * @param patientId L'ID du patient
     * @return Liste des demandes en attente
     */
    @Query("SELECT * FROM relation_soin WHERE statut = 'pending' AND patientId = :patientId")
    List<RelationSoin> getPendingRequestsForPatient(String patientId);

    // ════════════════════════════════════════════════════════════
    // REQUÊTES DE RECHERCHE SPÉCIFIQUES
    // ════════════════════════════════════════════════════════════

    /**
     * Recherche une relation entre un aidant et un patient spécifiques
     * @param aidantId L'ID de l'aidant
     * @param patientId L'ID du patient
     * @return Liste des relations (normalement 1 seule)
     */
    @Query("SELECT * FROM relation_soin WHERE aidantId = :aidantId AND patientId = :patientId")
    List<RelationSoin> findRelation(String aidantId, String patientId);

    /**
     * Vérifie si un patient est lié à un aidant avec statut ACCEPTED
     * @param aidantId L'ID de l'aidant
     * @param patientId L'ID du patient
     * @return 1 si lié, 0 sinon
     */
    @Query("SELECT COUNT(*) FROM relation_soin WHERE aidantId = :aidantId AND patientId = :patientId AND statut = 'accepted'")
    int isPatientLinkedToAidant(String aidantId, String patientId);

    // ════════════════════════════════════════════════════════════
    // REQUÊTES GÉNÉRALES
    // ════════════════════════════════════════════════════════════

    /**
     * Récupère TOUTES les relations (pour debug ou admin)
     * @return Liste complète de toutes les relations
     */
    @Query("SELECT * FROM relation_soin")
    List<RelationSoin> getAllRelations();

    // ════════════════════════════════════════════════════════════
    // SUPPRESSION AVEC RETOUR DE STATUT
    // ════════════════════════════════════════════════════════════

    /**
     * Supprime une relation par son ID
     * @param relationId L'ID de la relation à supprimer
     * @return Nombre de lignes supprimées (0 si inexistante, 1 si succès)
     */
    @Query("DELETE FROM relation_soin WHERE relationId = :relationId")
    int deleteByRelationId(String relationId);

    // ════════════════════════════════════════════════════════════
    // MISE À JOUR OPTIMISÉE DU STATUT
    // ════════════════════════════════════════════════════════════

    /**
     * Met à jour le statut d'une relation avec timestamp automatique
     * Plus performant que @Update pour cette opération spécifique
     * @param relationId L'ID de la relation
     * @param status Le nouveau statut (pending/accepted/rejected)
     * @param timestamp Le timestamp de mise à jour (System.currentTimeMillis())
     */
    @Query("UPDATE relation_soin SET statut = :status, updatedAt = :timestamp WHERE relationId = :relationId")
    void updateStatus(String relationId, String status, long timestamp);

    // ════════════════════════════════════════════════════════════
    // REQUÊTES AVEC JOINTURES (LiveData pour UI reactive)
    // ════════════════════════════════════════════════════════════

    /**
     * Récupère la liste des PATIENTS (objets User) supervisés par un aidant
     * Utilise LiveData pour mise à jour automatique de l'UI
     * @param aidantId L'ID de l'aidant/superviseur
     * @return LiveData contenant la liste des patients
     */
    @Query("SELECT u.* FROM users u " +
            "INNER JOIN relation_soin r ON u.userId = r.patientId " +
            "WHERE r.aidantId = :aidantId AND r.statut = 'accepted'")
    LiveData<List<User>> getPatientsForAidant(String aidantId);
}