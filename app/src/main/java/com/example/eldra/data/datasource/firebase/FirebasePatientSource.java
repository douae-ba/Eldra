package com.example.eldra.data.datasource.firebase;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.eldra.data.model.PersonWithRelation;
import com.example.eldra.data.model.User;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FirebasePatientSource - Gère les opérations Firebase pour les relations de soin
 *
 * Responsabilités :
 * 1. Créer une demande de relation (statut = "pending")
 * 2. Récupérer la liste des personnes supervisées par un superviseur
 * 3. Vérifier l'existence d'un utilisateur par ID
 * 4. Accepter/Refuser une demande de relation
 */
public class FirebasePatientSource {

    private static final String TAG = "FirebasePatientSource";

    // Références aux collections Firebase
    private final FirebaseFirestore db;
    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_RELATIONS = "relation_soin";

    /**
     * Constructeur
     */
    public FirebasePatientSource() {
        this.db = FirebaseFirestore.getInstance();
    }

    // ========== INTERFACE CALLBACKS ==========

    /**
     * Callback pour la création d'une demande de relation
     */
    public interface OnRelationRequestListener {
        void onSuccess(String relationId);
        void onFailure(String error);
    }

    /**
     * Callback pour récupérer la liste des personnes supervisées
     */
    public interface OnPeopleLoadedListener {
        void onSuccess(List<PersonWithRelation> people);
        void onFailure(String error);
    }

    /**
     * Callback pour vérifier l'existence d'un utilisateur
     */
    public interface OnUserExistsListener {
        void onUserExists(User user);
        void onUserNotFound();
        void onFailure(String error);
    }

    // ========== MÉTHODE 1 : CRÉER UNE DEMANDE DE RELATION ==========

    /**
     * Crée une nouvelle demande de relation entre un superviseur et une personne à superviser
     *
     * @param supervisorId ID du superviseur (aidant)
     * @param supervisedUserId ID de la personne à superviser (patient)
     * @param relationName Nom de la relation (ex: "Mother", "Father", "Aunt")
     * @param listener Callback pour le résultat
     *
     * LOGIQUE :
     * 1. Vérifier que la personne existe dans Firebase
     * 2. Vérifier qu'il n'y a pas déjà une relation existante
     * 3. Créer un document dans "relation_soin" avec statut = "pending"
     * 4. TODO : Envoyer une notification push à la personne supervisée
     */
    public void createRelationRequest(String supervisorId,
                                      String supervisedUserId,
                                      String relationName,
                                      OnRelationRequestListener listener) {

        Log.d(TAG, "🔄 Création demande relation: " + supervisorId + " -> " + supervisedUserId);

        // ÉTAPE 1 : Vérifier que l'utilisateur cible existe
        checkUserExists(supervisedUserId, new OnUserExistsListener() {
            @Override
            public void onUserExists(User user) {
                // L'utilisateur existe, vérifier qu'il n'y a pas déjà une relation
                checkExistingRelation(supervisorId, supervisedUserId, new OnRelationExistsListener() {
                    @Override
                    public void onRelationExists(String relationId) {
                        // Une relation existe déjà
                        Log.w(TAG, "⚠️ Relation déjà existante: " + relationId);
                        listener.onFailure("Vous avez déjà une relation avec cette personne");
                    }

                    @Override
                    public void onRelationNotFound() {
                        // Pas de relation existante, on peut créer
                        createRelationDocument(supervisorId, supervisedUserId, relationName, listener);
                    }

                    @Override
                    public void onFailure(String error) {
                        listener.onFailure(error);
                    }
                });
            }

            @Override
            public void onUserNotFound() {
                Log.w(TAG, "⚠️ Utilisateur non trouvé: " + supervisedUserId);
                listener.onFailure("ID utilisateur introuvable. Veuillez vérifier l'ID.");
            }

            @Override
            public void onFailure(String error) {
                listener.onFailure(error);
            }
        });
    }

    /**
     * Crée le document relation_soin dans Firebase
     */
    private void createRelationDocument(String supervisorId,
                                        String supervisedUserId,
                                        String relationName,
                                        OnRelationRequestListener listener) {

        // Créer le document relation
        Map<String, Object> relation = new HashMap<>();
        relation.put("aidantId", supervisorId);
        relation.put("patientId", supervisedUserId);
        relation.put("nomRelation", relationName);
        relation.put("statut", "pending");  // Statut initial : en attente
        relation.put("createdAt", System.currentTimeMillis());

        // Ajouter à Firebase
        db.collection(COLLECTION_RELATIONS)
                .add(relation)
                .addOnSuccessListener(documentReference -> {
                    String relationId = documentReference.getId();
                    Log.d(TAG, "✅ Demande de relation créée: " + relationId);

                    // TODO : Envoyer notification push au patient
                    sendNotificationToSupervised(supervisedUserId, supervisorId, relationName);

                    listener.onSuccess(relationId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur création relation", e);
                    listener.onFailure("Erreur lors de la création de la relation : " + e.getMessage());
                });
    }

    // ========== MÉTHODE 2 : VÉRIFIER SI UN UTILISATEUR EXISTE ==========

    /**
     * Vérifie si un utilisateur existe dans Firebase avec cet ID
     */
    public void checkUserExists(String userId, OnUserExistsListener listener) {
        db.collection(COLLECTION_USERS)
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Convertir le document en objet User
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) {
                            user.userId = documentSnapshot.getId();
                            listener.onUserExists(user);
                        } else {
                            listener.onUserNotFound();
                        }
                    } else {
                        listener.onUserNotFound();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur vérification utilisateur", e);
                    listener.onFailure("Erreur lors de la vérification de l'utilisateur : " + e.getMessage());
                });
    }

    // ========== MÉTHODE 3 : VÉRIFIER SI UNE RELATION EXISTE DÉJÀ ==========

    /**
     * Interface callback pour vérifier l'existence d'une relation
     */
    private interface OnRelationExistsListener {
        void onRelationExists(String relationId);
        void onRelationNotFound();
        void onFailure(String error);
    }

    /**
     * Vérifie s'il existe déjà une relation entre ces deux utilisateurs
     */
    private void checkExistingRelation(String supervisorId,
                                       String supervisedUserId,
                                       OnRelationExistsListener listener) {

        db.collection(COLLECTION_RELATIONS)
                .whereEqualTo("aidantId", supervisorId)
                .whereEqualTo("patientId", supervisedUserId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        // Une relation existe
                        String relationId = querySnapshot.getDocuments().get(0).getId();
                        listener.onRelationExists(relationId);
                    } else {
                        // Aucune relation trouvée
                        listener.onRelationNotFound();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur vérification relation", e);
                    listener.onFailure("Erreur lors de la vérification de la relation : " + e.getMessage());
                });
    }

    // ========== MÉTHODE 4 : RÉCUPÉRER LA LISTE DES PERSONNES SUPERVISÉES ==========

    /**
     * Récupère toutes les personnes supervisées par un superviseur
     *
     * @param supervisorId ID du superviseur
     * @param includeSelf Si true, ajoute le superviseur lui-même avec "Myself" comme relation
     * @param listener Callback avec la liste
     *
     * LOGIQUE :
     * 1. Récupérer toutes les relations où aidantId = supervisorId
     * 2. Pour chaque relation, récupérer les infos de l'utilisateur (patientId)
     * 3. Combiner relation + user dans un objet PersonWithRelation
     * 4. Si includeSelf = true, ajouter le superviseur en premier
     */
    public void getSupervisedPeople(String supervisorId,
                                    boolean includeSelf,
                                    OnPeopleLoadedListener listener) {

        Log.d(TAG, "🔄 Récupération personnes supervisées pour: " + supervisorId);

        final List<PersonWithRelation> peopleList = new ArrayList<>();

        // ÉTAPE 1 : Si includeSelf = true, ajouter le superviseur lui-même
        if (includeSelf) {
            addSupervisorToList(supervisorId, peopleList, new OnSupervisorAddedListener() {
                @Override
                public void onAdded() {
                    // Superviseur ajouté, continuer avec les autres
                    loadSupervisedPeopleFromFirebase(supervisorId, peopleList, listener);
                }

                @Override
                public void onFailure(String error) {
                    // Erreur, mais on continue quand même
                    Log.w(TAG, "⚠️ Impossible d'ajouter le superviseur: " + error);
                    loadSupervisedPeopleFromFirebase(supervisorId, peopleList, listener);
                }
            });
        } else {
            // Pas de superviseur à ajouter, charger directement
            loadSupervisedPeopleFromFirebase(supervisorId, peopleList, listener);
        }
    }

    /**
     * Interface callback pour l'ajout du superviseur
     */
    private interface OnSupervisorAddedListener {
        void onAdded();
        void onFailure(String error);
    }

    /**
     * Ajoute le superviseur lui-même à la liste avec "Myself"
     */
    private void addSupervisorToList(String supervisorId,
                                     List<PersonWithRelation> list,
                                     OnSupervisorAddedListener listener) {

        db.collection(COLLECTION_USERS)
                .document(supervisorId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User supervisor = documentSnapshot.toObject(User.class);
                        if (supervisor != null) {
                            supervisor.userId = documentSnapshot.getId();

                            // Créer PersonWithRelation pour "Me"
                            PersonWithRelation me = new PersonWithRelation(
                                    supervisor.userId,
                                    supervisor.firstName,
                                    supervisor.lastName,
                                    supervisor.email,
                                    null,           // Pas de relationId
                                    "Moi",       // Relation = "Moi"
                                    "accepted",     // Toujours accepté
                                    true            // isMe = true
                            );

                            list.add(0, me);  // Ajouter en premier
                            Log.d(TAG, "✅ Superviseur ajouté comme 'Me'");
                            listener.onAdded();
                        } else {
                            listener.onFailure("Supervisor data is null");
                        }
                    } else {
                        listener.onFailure("Supervisor not found");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur récupération superviseur", e);
                    listener.onFailure(e.getMessage());
                });
    }

    /**
     * Charge les personnes supervisées depuis Firebase
     */
    private void loadSupervisedPeopleFromFirebase(String supervisorId,
                                                  List<PersonWithRelation> existingList,
                                                  OnPeopleLoadedListener listener) {

        // Récupérer toutes les relations où aidantId = supervisorId
        db.collection(COLLECTION_RELATIONS)
                .whereEqualTo("aidantId", supervisorId)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    if (querySnapshot.isEmpty()) {
                        // Aucune relation trouvée
                        Log.d(TAG, "ℹ️ Aucune relation trouvée");
                        listener.onSuccess(existingList);
                        return;
                    }

                    int totalRelations = querySnapshot.size();
                    final int[] processedCount = {0};

                    // Pour chaque relation, récupérer les infos de l'utilisateur
                    for (QueryDocumentSnapshot relationDoc : querySnapshot) {
                        String relationId = relationDoc.getId();
                        String patientId = relationDoc.getString("patientId");
                        String nomRelation = relationDoc.getString("nomRelation");
                        String statut = relationDoc.getString("statut");

                        // Récupérer les infos de l'utilisateur supervisé
                        db.collection(COLLECTION_USERS)
                                .document(patientId)
                                .get()
                                .addOnSuccessListener(userDoc -> {
                                    if (userDoc.exists()) {
                                        User user = userDoc.toObject(User.class);
                                        if (user != null) {
                                            user.userId = userDoc.getId();

                                            // Créer PersonWithRelation
                                            PersonWithRelation person = new PersonWithRelation(
                                                    user.userId,
                                                    user.firstName,
                                                    user.lastName,
                                                    user.email,
                                                    relationId,
                                                    nomRelation,
                                                    statut,
                                                    false  // Ce n'est pas "Me"
                                            );

                                            existingList.add(person);
                                        }
                                    }

                                    // Vérifier si toutes les relations ont été traitées
                                    processedCount[0]++;
                                    if (processedCount[0] == totalRelations) {
                                        Log.d(TAG, "✅ " + existingList.size() + " personnes chargées");
                                        listener.onSuccess(existingList);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "❌ Erreur récupération utilisateur " + patientId, e);

                                    // Continuer même en cas d'erreur
                                    processedCount[0]++;
                                    if (processedCount[0] == totalRelations) {
                                        listener.onSuccess(existingList);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur récupération relations", e);
                    listener.onFailure("Erreur lors du chargement des personnes : " + e.getMessage());
                });
    }

    // ========== MÉTHODE 5 : ENVOYER NOTIFICATION (TODO) ==========

    /**
     * Envoie une notification push à la personne supervisée
     * TODO : Implémenter avec Firebase Cloud Messaging
     */
    private void sendNotificationToSupervised(String supervisedUserId,
                                              String supervisorId,
                                              String relationName) {

        Log.d(TAG, "📱 TODO: Envoyer notification à " + supervisedUserId);

        // TODO : Implémenter FCM
        // 1. Récupérer le fcmToken de l'utilisateur supervisé
        // 2. Envoyer une notification via Firebase Functions ou API
        // Message : "X wants to add you as their [relationName]"
    }

    // ========== MÉTHODE 6 : ACCEPTER/REFUSER UNE DEMANDE ==========

    /**
     * Met à jour le statut d'une relation (accepter ou refuser)
     *
     * @param relationId ID du document relation_soin
     * @param newStatus "accepted" ou "rejected"
     * @param listener Callback
     */
    public void updateRelationStatus(String relationId,
                                     String newStatus,
                                     OnRelationRequestListener listener) {

        Map<String, Object> updates = new HashMap<>();
        updates.put("statut", newStatus);
        updates.put("updatedAt", System.currentTimeMillis());

        db.collection(COLLECTION_RELATIONS)
                .document(relationId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Statut relation mis à jour: " + newStatus);
                    listener.onSuccess(relationId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur mise à jour statut", e);
                    listener.onFailure("Erreur lors de la mise à jour du statut : " + e.getMessage());
                });
    }
}