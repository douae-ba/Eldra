package com.example.eldra.data.Repository;

import static android.content.ContentValues.TAG;

import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.datasource.room.UserDAO;
import com.example.eldra.data.model.User;
import android.content.Context;
import android.util.Log;

import com.google.firebase.Firebase;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class UserRepository {

    private final UserDAO userDAO;
    private final FirebaseFirestore firestore;
    private static final String TAG = "UserRepository";

    public UserRepository(Context context){
        AppDatabase db=AppDatabase.getDatabase(context);
        this.userDAO=db.userDao();
        this.firestore=FirebaseFirestore.getInstance();
    }

    // Ajouter un user dans room et firebase
    public void insertUser(User user){
        new Thread(() -> userDAO.insert(user)).start();
        firestore.collection("users").document(user.userId).set(user);
    }

    // Mettre à jour un user
    public void updateUser(User user){
        new Thread(() ->userDAO.update(user)).start();
        firestore.collection("users").document(user.userId).set(user);
    }

    // Supprimer un user
    public void deleteUser(User user){
        new Thread(() -> userDAO.delete(user)).start();
        firestore.collection("users").document(user.userId).delete();
    }

    // Récupérer depuis room
    public User getUserById(String id){
        return userDAO.getUserById(id);
    }

    public void getUserById(String userId, OnCompleteListener<User> listener) {
        // D'abord essayer de récupérer depuis Room (cache)
        if (userDAO != null) {
            new Thread(() -> {
                User cachedUser = userDAO.getUserById(userId);
                if (cachedUser != null) {
                    // Retourner immédiatement depuis le cache
                    Log.d(TAG, "Utilisateur récupéré depuis Room: " + userId);
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        listener.onSuccess(cachedUser);
                    });

                    // Rafraîchir depuis Firestore en arrière-plan
                    refreshFromFirestore(userId);
                    return;
                }

                // Si pas dans cache, chercher dans Firestore
                fetchFromFirestore(userId, listener);
            }).start();
        } else {
            // Si Room non disponible, utiliser seulement Firestore
            fetchFromFirestore(userId, listener);
        }
    }

    // Synchroniser depuis Firebase vers Room

    public void syncUsersFromFirebase() {

        firestore.collection("users")
                .get()
                .addOnSuccessListener(query -> {

                    new Thread(() -> {
                        for (DocumentSnapshot doc : query.getDocuments()) {

                            User user = doc.toObject(User.class);

                            if (user != null) {
                                // Important : ajouter l’ID Firestore si tu l’utilises
                                user.setUserId(doc.getId());

                                userDAO.insert(user);
                            }
                        }
                    }).start();
                })
                .addOnFailureListener(e -> {
                    e.printStackTrace();
                });
    }

    private void fetchFromFirestore(String userId, OnCompleteListener<User> listener) {
        firestore.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) {
                            user.setUserId(documentSnapshot.getId());

                            // Sauvegarder dans Room pour le cache
                            saveUserToRoom(user);

                            listener.onSuccess(user);
                        } else {
                            listener.onSuccess(null);
                        }
                    } else {
                        listener.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur récupération par ID", e);
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }

    // Rafraîchir depuis Firestore (en arrière-plan)
    private void refreshFromFirestore(String userId) {
        firestore.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User freshUser = documentSnapshot.toObject(User.class);
                        if (freshUser != null) {
                            freshUser.setUserId(documentSnapshot.getId());
                            saveUserToRoom(freshUser);
                            Log.d(TAG, "Utilisateur rafraîchi depuis Firestore: " + userId);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur rafraîchissement Firestore: " + userId, e);
                });
    }

    // Méthode pour sauvegarder dans Room
    private void saveUserToRoom(User user) {
        if (userDAO == null) {
            Log.w(TAG, "userDAO est null - Room non disponible");
            return;
        }

        new Thread(() -> {
            try {
                // Vérifier si l'utilisateur existe déjà
                User existingUser = userDAO.getUserById(user.getUserId());
                if (existingUser != null) {
                    userDAO.update(user);
                    Log.d(TAG, "Utilisateur mis à jour dans Room: " + user.getUserId());
                } else {
                    userDAO.insert(user);
                    Log.d(TAG, "Utilisateur ajouté dans Room: " + user.getUserId());
                }
            } catch (Exception e) {
                Log.e(TAG, "Erreur sauvegarde Room", e);
            }
        }).start();
    }

    public void getUserByEmail(String email, OnCompleteListener<User> listener) {
        firestore.collection("users")
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                        User user = doc.toObject(User.class);
                        if (user != null) {
                            user.setUserId(doc.getId());

                            // Sauvegarder dans Room pour le cache
                            saveUserToRoom(user);

                            listener.onSuccess(user);
                        } else {
                            listener.onSuccess(null);
                        }
                    } else {
                        listener.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur récupération par email", e);
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }



    // Ajouter un utilisateur avec synchronisation Room/Firestore
    public void addUser(User user, OnCompleteListener<String> listener) {
        if (user.getUserId() == null || user.getUserId().isEmpty()) {
            // Créer un nouvel ID Firestore
            Map<String, Object> userData = new HashMap<>();
            userData.put("firstName", user.getFirstName());
            userData.put("lastName", user.getLastName());
            userData.put("email", user.getEmail());
            userData.put("role", user.getRole());
            userData.put("password", user.getPassword());

            firestore.collection("users")
                    .add(userData)
                    .addOnSuccessListener(documentReference -> {
                        String userId = documentReference.getId();
                        user.setUserId(userId);
                        Log.d(TAG, "User ajouté à Firestore avec ID: " + userId);

                        // Mettre à jour avec l'ID dans Firestore
                        documentReference.update("userId", userId)
                                .addOnSuccessListener(aVoid -> {
                                    // Sauvegarder dans Room
                                    saveUserToRoom(user);

                                    if (listener != null) {
                                        listener.onSuccess(userId);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Erreur mise à jour ID Firestore", e);
                                    // Sauvegarder quand même dans Room
                                    saveUserToRoom(user);

                                    if (listener != null) {
                                        listener.onSuccess(userId);
                                    }
                                });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Erreur ajout Firestore", e);
                        if (listener != null) {
                            listener.onFailure(e);
                        }
                    });
        } else {
            // Utiliser l'ID existant
            Map<String, Object> userData = new HashMap<>();
            userData.put("firstName", user.getFirstName());
            userData.put("lastName", user.getLastName());
            userData.put("email", user.getEmail());
            userData.put("role", user.getRole());
            userData.put("password", user.getPassword());
            userData.put("userId", user.getUserId());

            firestore.collection("users")
                    .document(user.getUserId())
                    .set(userData)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "User mis à jour dans Firestore: " + user.getUserId());

                        // Sauvegarder dans Room
                        saveUserToRoom(user);

                        if (listener != null) {
                            listener.onSuccess(user.getUserId());
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Erreur mise à jour Firestore", e);
                        if (listener != null) {
                            listener.onFailure(e);
                        }
                    });
        }
    }
}