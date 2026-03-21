package com.example.eldra.data.Repository;

import android.content.Context;
import android.util.Log;

import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.datasource.room.RelationSoinDAO;
import com.example.eldra.data.model.RelationSoin;
import com.example.eldra.data.model.User;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RelationSoinRepository {

    private final FirebaseFirestore firestore;
    private final RelationSoinDAO relationSoinDAO;
    private final UserRepository userRepository;
    private static final String TAG = "RelationSoinRepo";

    public RelationSoinRepository(Context context) {
        AppDatabase db = AppDatabase.getDatabase(context);
        this.relationSoinDAO = db.relationSoinDao();
        firestore = FirebaseFirestore.getInstance();
        userRepository = new UserRepository(context);
    }

    public void createCareRequest(RelationSoin relation, OnCompleteListener<String> listener) {
        Map<String, Object> relationData = new HashMap<>();
        relationData.put("aidantId", relation.aidantId);
        relationData.put("patientId", relation.patientId);
        relationData.put("nomRelation", relation.nomRelation);
        relationData.put("statut", relation.statut);
        firestore.collection("relation_soin")
                .add(relationData)
                .addOnSuccessListener(documentReference -> {
                    String relationId = documentReference.getId();
                    Log.d(TAG, "Relation créée dans Firestore avec ID: " + relationId);

                    // Mettre à jour avec l'ID
                    documentReference.update("relationId", relationId)
                            .addOnSuccessListener(aVoid -> {
                                // ✅ CORRIGÉ : Assigner directement le String ID
                                relation.relationId = relationId;

                                // Sauvegarder dans Room
                                saveRelationToRoom(relation);

                                // Créer une notification
                                createNotificationForPatient(relation, relationId);
                                Log.d(TAG, "Demande de soin créée: " + relationId);

                                if (listener != null) {
                                    listener.onSuccess(relationId);
                                }
                            })

                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Erreur mise à jour ID Firestore", e);
                                // ✅ CORRIGÉ : Utiliser l'ID Firebase
                                relation.relationId = relationId;
                                saveRelationToRoom(relation);

                                if (listener != null) {
                                    listener.onSuccess(relationId);
                                }
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur création demande dans Firestore", e);
                    // ✅ CORRIGÉ : Générer un UUID temporaire
                    relation.relationId = java.util.UUID.randomUUID().toString();
                    saveRelationToRoom(relation);

                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }


    // Méthode privée pour sauvegarder dans Room
    private void saveRelationToRoom(RelationSoin relation) {
        new Thread(() -> {
            try {
                List<RelationSoin> existing = relationSoinDAO.findRelation(
                        relation.aidantId,
                        relation.patientId
                );

                if (existing != null && !existing.isEmpty()) {
                    RelationSoin existingRelation = existing.get(0);
                    relation.relationId = existingRelation.relationId;
                    relationSoinDAO.update(relation);
                    Log.d(TAG, "Relation mise à jour dans Room: " + relation.relationId);
                } else {
                    relationSoinDAO.insert(relation);
                    Log.d(TAG, "Relation insérée dans Room: " + relation.relationId);
                }
            } catch (Exception e) {
                Log.e(TAG, "Erreur sauvegarde Room", e);
            }
        }).start();
    }


    // Méthode pour créer une notification
    private void createNotificationForPatient(RelationSoin relation, String relationId) {
        userRepository.getUserById(relation.aidantId, new OnCompleteListener<User>() {
            @Override
            public void onSuccess(User aidant) {
                String aidantName = aidant != null ? aidant.getName() : "Un aidant";

                Map<String, Object> notification = new HashMap<>();
                notification.put("userId", relation.patientId);
                notification.put("type", "care_request");
                notification.put("title", "Nouvelle demande de soin");
                notification.put("message", aidantName + " souhaite s'occuper de vous en tant que " + relation.nomRelation);
                notification.put("relationId", relationId);
                notification.put("read", false);
                notification.put("createdAt", new Date());

                firestore.collection("notifications")
                        .add(notification)
                        .addOnSuccessListener(documentReference -> {
                            Log.d(TAG, "Notification créée pour le patient: " + relation.patientId);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Erreur création notification", e);
                        });
            }


            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Erreur récupération aidant", e);

                Map<String, Object> notification = new HashMap<>();
                notification.put("userId", relation.patientId);
                notification.put("type", "care_request");
                notification.put("title", "Nouvelle demande de soin");
                notification.put("message", "Quelqu'un souhaite s'occuper de vous");
                notification.put("relationId", relationId);
                notification.put("read", false);
                notification.put("createdAt", new Date());

                firestore.collection("notifications").add(notification);
            }
        });
    }

    // Récupérer les personnes dont l'aidant s'occupe (Firestore)
    public Query getSupervisedPeople(String aidantId) {
        return FirebaseFirestore.getInstance()
                .collection("relation_soin")
                .whereEqualTo("aidantId", aidantId);
    }




    // Récupérer les personnes dont l'aidant s'occupe (Room)
    public List<RelationSoin> getSupervisedPeopleFromRoom(String aidantId) {
        final List<RelationSoin>[] result = new List[]{new ArrayList<>()};
        Thread thread = new Thread(() -> {
            result[0] = relationSoinDAO.getRelationsForAidant(aidantId);
        });
        thread.start();
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Log.e(TAG, "Erreur récupération depuis Room", e);
        }
        return result[0];
    }

    // Récupérer les demandes en attente pour un patient (Firestore)
    public Query getPendingRequests(String patientId) {
        return firestore.collection("relation_soin")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("statut", "pending")
                .orderBy("createdAt", Query.Direction.DESCENDING);
    }

    // Récupérer les demandes en attente depuis Room
    public List<RelationSoin> getPendingRequestsFromRoom(String patientId) {
        final List<RelationSoin>[] result = new List[]{new ArrayList<>()};
        Thread thread = new Thread(() -> {
            result[0] = relationSoinDAO.getPendingRequestsForPatient(patientId);
        });
        thread.start();
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Log.e(TAG, "Erreur récupération pending depuis Room", e);
        }
        return result[0];
    }

    // Récupérer toutes les relations d'un patient (Firestore)
    public Query getUserRelations(String userId) {
        return firestore.collection("relation_soin")
                .whereEqualTo("patientId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING);
    }

    // Récupérer toutes les relations d'un patient depuis Room
    public List<RelationSoin> getUserRelationsFromRoom(String userId) {
        final List<RelationSoin>[] result = new List[]{new ArrayList<>()};
        Thread thread = new Thread(() -> {
            result[0] = relationSoinDAO.getRelationsForPatient(userId);
        });
        thread.start();
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Log.e(TAG, "Erreur récupération relations patient depuis Room", e);
        }
        return result[0];
    }

    // Mettre à jour le statut d'une demande
    public void updateCareRequestStatus(String relationId, String status, OnCompleteListener<Void> listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("statut", status);
        updates.put("updatedAt", new Date());

        firestore.collection("relation_soin")
                .document(relationId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Statut mis à jour dans Firestore: " + status);

                    updateRelationStatusInRoom(relationId, status);
                    createStatusUpdateNotification(relationId, status);

                    if (listener != null) {
                        listener.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur mise à jour statut dans Firestore", e);

                    updateRelationStatusInRoom(relationId, status);

                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }

    // ✅ CORRIGÉ : relationId est maintenant un String
    private void updateRelationStatusInRoom(String relationId, String status) {
        new Thread(() -> {
            try {
                long timestamp = System.currentTimeMillis();
                relationSoinDAO.updateStatus(relationId, status, timestamp);
                Log.d(TAG, "Statut mis à jour dans Room: " + relationId + " -> " + status);
            } catch (Exception e) {
                Log.e(TAG, "Erreur mise à jour statut Room", e);
            }
        }).start();
    }

    private void createStatusUpdateNotification(String relationId, String status) {
        firestore.collection("relation_soin")
                .document(relationId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        RelationSoin relation = documentSnapshot.toObject(RelationSoin.class);
                        if (relation != null) {
                            relation.setId(documentSnapshot.getId());

                            userRepository.getUserById(relation.patientId, new OnCompleteListener<User>() {
                                @Override
                                public void onSuccess(User patient) {
                                    String patientName = patient != null ? patient.getName() : "Le patient";
                                    String message, title, targetUserId;

                                    if ("accepted".equals(status)) {
                                        title = "Demande acceptée";
                                        message = patientName + " a accepté votre demande de soin";
                                        targetUserId = relation.aidantId;
                                    } else {
                                        title = "Demande refusée";
                                        message = patientName + " a refusé votre demande de soin";
                                        targetUserId = relation.aidantId;
                                    }

                                    Map<String, Object> notification = new HashMap<>();
                                    notification.put("userId", targetUserId);
                                    notification.put("type", "care_response");
                                    notification.put("title", title);
                                    notification.put("message", message);
                                    notification.put("relationId", relationId);
                                    notification.put("read", false);
                                    notification.put("createdAt", new Date());

                                    firestore.collection("notifications")
                                            .add(notification)
                                            .addOnSuccessListener(docRef -> {
                                                Log.d(TAG, "Notification de statut créée pour: " + targetUserId);
                                            })
                                            .addOnFailureListener(e -> {
                                                Log.e(TAG, "Erreur création notification statut", e);
                                            });
                                }

                                @Override
                                public void onFailure(Exception e) {
                                    Log.e(TAG, "Erreur récupération patient", e);

                                    Map<String, Object> notification = new HashMap<>();
                                    notification.put("userId", relation.aidantId);
                                    notification.put("type", "care_response");

                                    if ("accepted".equals(status)) {
                                        notification.put("title", "Demande acceptée");
                                        notification.put("message", "Votre demande de soin a été acceptée");
                                    } else {
                                        notification.put("title", "Demande refusée");
                                        notification.put("message", "Votre demande de soin a été refusée");
                                    }

                                    notification.put("relationId", relationId);
                                    notification.put("read", false);
                                    notification.put("createdAt", new Date());

                                    firestore.collection("notifications").add(notification);
                                }
                            });
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur récupération relation pour notification", e);
                });
    }

    // Supprimer une relation
    public void deleteRelation(String relationId, OnCompleteListener<Void> listener) {
        firestore.collection("relation_soin")
                .document(relationId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Relation supprimée de Firestore: " + relationId);

                    deleteRelationFromRoom(relationId);

                    if (listener != null) {
                        listener.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur suppression Firestore", e);
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }

    // ✅ CORRIGÉ : relationId est maintenant un String
    private void deleteRelationFromRoom(String relationId) {
        new Thread(() -> {
            try {
                relationSoinDAO.deleteByRelationId(relationId);
                Log.d(TAG, "Relation supprimée de Room: " + relationId);
            } catch (Exception e) {
                Log.e(TAG, "Erreur suppression Room", e);
            }
        }).start();
    }

    // Récupérer toutes les relations depuis Room
    public List<RelationSoin> getAllRelationsFromRoom() {
        final List<RelationSoin>[] result = new List[]{new ArrayList<>()};
        Thread thread = new Thread(() -> {
            result[0] = relationSoinDAO.getAllRelations();
        });
        thread.start();
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Log.e(TAG, "Erreur récupération toutes relations depuis Room", e);
        }
        return result[0];
    }

    // ✅ CORRIGÉ : relationId est maintenant un String
    public RelationSoin getRelationByIdFromRoom(String relationId) {
        final RelationSoin[] result = new RelationSoin[1];
        Thread thread = new Thread(() -> {
            result[0] = relationSoinDAO.getRelationById(relationId);
        });
        thread.start();
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Log.e(TAG, "Erreur récupération relation par ID depuis Room", e);
        }
        return result[0];
    }

    // Synchroniser depuis Firebase vers Room
    public void syncRelationsFromFirebase() {
        firestore.collection("relation_soin").get().addOnSuccessListener(querySnapshot -> {
            new Thread(() -> {
                int count = 0;
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    RelationSoin relation = doc.toObject(RelationSoin.class);
                    if (relation != null) {
                        // ✅ CORRIGÉ : Utiliser directement l'ID Firebase (String)
                        String firestoreId = doc.getId();
                        relation.relationId = firestoreId;

                        relationSoinDAO.insert(relation);
                        count++;
                    }
                }
                Log.d(TAG, count + " relations synchronisées depuis Firebase vers Room");
            }).start();
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Erreur synchronisation Firebase → Room", e);
        });
    }

    // Vérifier si une relation existe déjà
    public void checkExistingRelation(String aidantId, String patientId, OnCompleteListener<Boolean> listener) {
        firestore.collection("relation_soin")
                .whereEqualTo("aidantId", aidantId)
                .whereEqualTo("patientId", patientId)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    boolean exists = !querySnapshot.isEmpty();
                    if (listener != null) {
                        listener.onSuccess(exists);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur vérification relation", e);
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }

    // Vérifier si un patient est lié à un aidant (Room)
    public boolean isPatientLinkedToAidant(String aidantId, String patientId) {
        final int[] count = new int[1];
        Thread thread = new Thread(() -> {
            count[0] = relationSoinDAO.isPatientLinkedToAidant(aidantId, patientId);
        });
        thread.start();
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Log.e(TAG, "Erreur vérification lien Room", e);
        }
        return count[0] > 0;
    }

    // Récupérer les patients d'un aidant (LiveData - Room)
    public androidx.lifecycle.LiveData<List<User>> getPatientsForAidant(String aidantId) {
        return relationSoinDAO.getPatientsForAidant(aidantId);
    }

    // Méthode pour insérer directement une relation (compatibilité)
    public void insertRelation(RelationSoin relation) {
        saveRelationToRoom(relation);

        Map<String, Object> relationData = new HashMap<>();
        relationData.put("aidantId", relation.aidantId);
        relationData.put("patientId", relation.patientId);
        relationData.put("nomRelation", relation.nomRelation);
        relationData.put("statut", relation.statut);

        // ✅ CORRIGÉ : Utiliser directement relationId (String)
        String firestoreId = relation.relationId;
        firestore.collection("relation_soin")
                .document(firestoreId)
                .set(relationData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Relation insérée dans Firestore: " + firestoreId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur insertion Firestore", e);
                });
    }

    // Méthode pour mettre à jour directement une relation (compatibilité)
    public void updateRelation(RelationSoin relation) {
        saveRelationToRoom(relation);

        Map<String, Object> relationData = new HashMap<>();
        relationData.put("aidantId", relation.aidantId);
        relationData.put("patientId", relation.patientId);
        relationData.put("nomRelation", relation.nomRelation);
        relationData.put("statut", relation.statut);
        relationData.put("createdAt", relation.createdAt);
        relationData.put("updatedAt", relation.updatedAt);

        // ✅ CORRIGÉ : Utiliser directement relationId (String)
        String firestoreId = relation.relationId;
        firestore.collection("relation_soin")
                .document(firestoreId)
                .set(relationData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Relation mise à jour dans Firestore: " + firestoreId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur mise à jour Firestore", e);
                });
    }

    // Méthode pour supprimer directement une relation (compatibilité)
    public void deleteRelation(RelationSoin relation) {
        new Thread(() -> {
            try {
                relationSoinDAO.delete(relation);
                Log.d(TAG, "Relation supprimée de Room: " + relation.relationId);
            } catch (Exception e) {
                Log.e(TAG, "Erreur suppression Room", e);
            }
        }).start();

        // ✅ CORRIGÉ : Utiliser directement relationId (String)
        String firestoreId = relation.relationId;
        firestore.collection("relation_soin")
                .document(firestoreId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Relation supprimée de Firestore: " + firestoreId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur suppression Firestore", e);
                });
    }
    //  Supprimer plusieurs relations
    // ✅ CORRIGÉ : Supprimer plusieurs relations
    public void deleteMultipleRelations(String aidantId, List<String> patientIds, OnCompleteListener<Void> callback) {
        if (patientIds == null || patientIds.isEmpty()) {
            if (callback != null) {
                callback.onSuccess(null);
            }
            return;
        }

        final int[] deletionCount = {0};
        final int totalDeletions = patientIds.size();

        // Supprimer chaque relation
        for (String patientId : patientIds) {
            firestore.collection("relation_soin")  // ✅ CORRIGÉ : firestore au lieu de db
                    .whereEqualTo("aidantId", aidantId)
                    .whereEqualTo("patientId", patientId)
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        for (QueryDocumentSnapshot doc : querySnapshot) {  // ✅ CORRIGÉ : Type explicite
                            doc.getReference().delete()
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d(TAG, "Relation supprimée: " + doc.getId());

                                        // Supprimer aussi de Room
                                        deleteRelationFromRoom(doc.getId());

                                        deletionCount[0]++;

                                        // Vérifier si toutes les suppressions sont terminées
                                        if (deletionCount[0] >= totalDeletions && callback != null) {
                                            callback.onSuccess(null);
                                        }
                                    })
                                    .addOnFailureListener(e -> {  // ✅ CORRIGÉ : Type Exception explicite
                                        Log.e(TAG, "Erreur suppression relation: " + doc.getId(), e);
                                        if (callback != null) {
                                            callback.onFailure(e);
                                        }
                                    });
                        }

                        // Si aucune relation trouvée pour ce patientId
                        if (querySnapshot.isEmpty()) {
                            deletionCount[0]++;
                            if (deletionCount[0] >= totalDeletions && callback != null) {
                                callback.onSuccess(null);
                            }
                        }
                    })
                    .addOnFailureListener(e -> {  // ✅ CORRIGÉ : Type Exception explicite
                        Log.e(TAG, "Erreur recherche relation pour suppression", e);
                        if (callback != null) {
                            callback.onFailure(e);
                        }
                    });
        }
    }

}