package com.example.eldra.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.example.eldra.MainActivity;
import com.example.eldra.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Service qui gère la réception des notifications Firebase Cloud Messaging
 * Ce service s'exécute même quand l'application est fermée
 */
public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "FCMService";
    private static final String CHANNEL_ID = "medication_alerts";
    private static final String CHANNEL_NAME = "Alertes Médicaments";

    /**
     * Appelé quand un nouveau token FCM est généré
     * Ce token est unique pour chaque appareil et permet d'envoyer des notifications ciblées
     */
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "Nouveau token FCM: " + token);

        // Sauvegarder le token dans Firestore pour l'utilisateur connecté
        saveTokenToFirestore(token);
    }

    /**
     * Appelé quand une notification est reçue
     */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        Log.d(TAG, "Message reçu de: " + remoteMessage.getFrom());

        // Vérifier s'il y a des données dans le message
        if (remoteMessage.getData().size() > 0) {
            Log.d(TAG, "Données du message: " + remoteMessage.getData());

            Map<String, String> data = remoteMessage.getData();
            String type = data.get("type");

            // Si c'est une alerte de dose manquée
            if ("DOSE_MANQUEE".equals(type)) {
                String patientNom = data.get("patientNom");
                String medicamentNom = data.get("medicamentNom");
                String heurePrevue = data.get("heurePrevue");

                afficherNotificationDoseManquee(patientNom, medicamentNom, heurePrevue);
            }
        }

        // Si le message contient une notification (envoyée depuis Firebase Console)
        if (remoteMessage.getNotification() != null) {
            String titre = remoteMessage.getNotification().getTitle();
            String corps = remoteMessage.getNotification().getBody();
            Log.d(TAG, "Notification: " + titre + " - " + corps);

            afficherNotificationGenerique(titre, corps);
        }
    }

    /**
     * Affiche une notification pour une dose manquée
     */
    private void afficherNotificationDoseManquee(String patientNom, String medicamentNom, String heurePrevue) {
        // Créer le canal de notification (obligatoire pour Android 8+)
        creerCanalNotification();

        // Intent pour ouvrir l'application quand on clique sur la notification
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("ouvrir_alertes", true); // Pour naviguer vers l'écran d'alertes

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE
        );

        // Son de notification
        Uri sonNotification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        // Construction de la notification
        NotificationCompat.Builder notificationBuilder =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notifications) // Icône de notification
                        .setContentTitle("⚠️ Dose manquée")
                        .setContentText(patientNom + " n'a pas pris " + medicamentNom)
                        .setStyle(new NotificationCompat.BigTextStyle()
                                .bigText(patientNom + " n'a pas pris son médicament " +
                                        medicamentNom + " prévu à " + heurePrevue))
                        .setAutoCancel(true) // La notification disparaît après clic
                        .setSound(sonNotification)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setContentIntent(pendingIntent)
                        .setColor(getResources().getColor(R.color.primary_purple))
                        .setVibrate(new long[]{1000, 1000, 1000}); // Vibration

        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Afficher la notification avec un ID unique basé sur l'heure
        int notificationId = (int) System.currentTimeMillis();
        notificationManager.notify(notificationId, notificationBuilder.build());

        Log.d(TAG, "Notification affichée pour dose manquée: " + patientNom + " - " + medicamentNom);
    }

    /**
     * Affiche une notification générique
     */
    private void afficherNotificationGenerique(String titre, String message) {
        creerCanalNotification();

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE
        );

        Uri sonNotification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        NotificationCompat.Builder notificationBuilder =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notifications)
                        .setContentTitle(titre)
                        .setContentText(message)
                        .setAutoCancel(true)
                        .setSound(sonNotification)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setContentIntent(pendingIntent);

        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        notificationManager.notify(0, notificationBuilder.build());
    }

    /**
     * Crée le canal de notification (nécessaire pour Android 8.0+)
     */
    private void creerCanalNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications pour les doses de médicaments manquées");
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{1000, 1000, 1000});

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Sauvegarde le token FCM dans Firestore pour l'utilisateur connecté
     */
    private void saveTokenToFirestore(String token) {
        String userId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() : null;

        if (userId != null) {
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(userId)
                    .update("fcmToken", token)
                    .addOnSuccessListener(aVoid ->
                            Log.d(TAG, "Token FCM sauvegardé dans Firestore"))
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Erreur sauvegarde token: " + e.getMessage()));
        }
    }
}