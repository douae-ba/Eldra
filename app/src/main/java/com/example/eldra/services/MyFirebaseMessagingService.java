package com.example.eldra.services;

import android.util.Log;
import androidx.annotation.NonNull;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import java.util.HashMap;
import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "FCMService";
    private FirebaseFirestore db;

    @Override
    public void onCreate() {
        super.onCreate();
        db = FirebaseFirestore.getInstance();
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "Nouveau token FCM: " + token);

        // CRITIQUE : Sauvegarder le token dans Firestore
        saveTokenToFirestore(token);
    }

    private void saveTokenToFirestore(String token) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser != null) {
            String userId = currentUser.getUid();

            // Créer un map avec le token
            Map<String, Object> updates = new HashMap<>();
            updates.put("fcmToken", token);

            // Sauvegarder dans Firestore
            db.collection("users")
                    .document(userId)
                    .update(updates)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "✅ Token FCM sauvegardé dans Firestore pour user: " + userId);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "❌ Erreur sauvegarde token dans Firestore", e);

                        // Si le document n'existe pas, on le crée
                        db.collection("users")
                                .document(userId)
                                .set(updates)
                                .addOnSuccessListener(aVoid2 -> {
                                    Log.d(TAG, "✅ Document user créé avec token FCM");
                                })
                                .addOnFailureListener(e2 -> {
                                    Log.e(TAG, "❌ Erreur création document user", e2);
                                });
                    });
        } else {
            Log.w(TAG, "⚠️ Utilisateur non connecté, token non sauvegardé");
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        Log.d(TAG, "📨 Message reçu de: " + remoteMessage.getFrom());

        // Gérer les notifications ici si nécessaire
        if (remoteMessage.getNotification() != null) {
            Log.d(TAG, "Titre: " + remoteMessage.getNotification().getTitle());
            Log.d(TAG, "Corps: " + remoteMessage.getNotification().getBody());
        }
    }
}