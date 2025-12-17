package com.example.eldra.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.eldra.MainActivity;
import com.example.eldra.R;
import com.example.eldra.data.model.NotificationDoseManquee;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MissedDoseCheckerService extends Worker {

    private static final String TAG = "MissedDoseChecker";
    private static final String CHANNEL_ID = "missed_dose_notifications";
    private static final int DELAY_MINUTES = 30; // Délai avant de considérer une dose comme manquée

    private FirebaseFirestore db;

    public MissedDoseCheckerService(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
        db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "=== VÉRIFICATION DES DOSES MANQUÉES ===");

        try {
            checkMissedDoses();
            return Result.success();
        } catch (Exception e) {
            Log.e(TAG, "Erreur lors de la vérification", e);
            return Result.failure();
        }
    }

    /**
     * Vérifie toutes les doses qui auraient dû être prises
     */
    private void checkMissedDoses() {
        // Récupérer tous les médicaments patients
        db.collection("medicament_patient")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "Nombre de médicaments à vérifier: " + queryDocumentSnapshots.size());

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        checkMedicamentForMissedDose(doc);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur lors de la récupération des médicaments", e);
                });
    }

    /**
     * Vérifie si une dose spécifique a été manquée
     */
    private void checkMedicamentForMissedDose(QueryDocumentSnapshot medicamentDoc) {
        String medicamentId = medicamentDoc.getString("medicamentId");
        String patientId = medicamentDoc.getString("patientId");
        List<String> heuresDePrise = (List<String>) medicamentDoc.get("heuresDePrise");

        if (medicamentId == null || patientId == null || heuresDePrise == null) {
            return;
        }

        Log.d(TAG, "Vérification pour patient: " + patientId + ", médicament: " + medicamentId);

        // Vérifier chaque heure de prise
        for (String heurePrevue : heuresDePrise) {
            checkIfDoseMissedAtTime(patientId, medicamentId, heurePrevue);
        }
    }

    /**
     * Vérifie si une dose à une heure précise a été manquée
     */
    private void checkIfDoseMissedAtTime(String patientId, String medicamentId, String heurePrevue) {
        // Calculer la fenêtre de temps (heure prévue + délai)
        Calendar now = Calendar.getInstance();
        Calendar scheduledTime = parseTimeToCalendar(heurePrevue);

        if (scheduledTime == null) {
            return;
        }

        // Ajouter le délai de tolérance
        scheduledTime.add(Calendar.MINUTE, DELAY_MINUTES);

        // Si on n'a pas encore dépassé le délai, ne rien faire
        if (now.before(scheduledTime)) {
            return;
        }

        // Calculer le début de la fenêtre de vérification (heure prévue)
        Calendar windowStart = parseTimeToCalendar(heurePrevue);
        if (windowStart == null) {
            return;
        }

        // Vérifier si une prise existe dans cette fenêtre
        Timestamp startTimestamp = new Timestamp(windowStart.getTime());
        Timestamp endTimestamp = new Timestamp(scheduledTime.getTime());

        db.collection("historique_prise")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("medicamentId", medicamentId)
                .whereGreaterThanOrEqualTo("heureReelle", startTimestamp)
                .whereLessThanOrEqualTo("heureReelle", endTimestamp)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        // Aucune prise trouvée = dose manquée !
                        Log.w(TAG, "⚠️ DOSE MANQUÉE détectée !");
                        Log.w(TAG, "Patient: " + patientId);
                        Log.w(TAG, "Médicament: " + medicamentId);
                        Log.w(TAG, "Heure prévue: " + heurePrevue);

                        handleMissedDose(patientId, medicamentId, heurePrevue);
                    } else {
                        Log.d(TAG, "✅ Dose prise à temps pour " + medicamentId + " à " + heurePrevue);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur lors de la vérification de l'historique", e);
                });
    }

    /**
     * Gère une dose manquée : crée une notification et alerte le superviseur
     */
    private void handleMissedDose(String patientId, String medicamentId, String heurePrevue) {
        // 1. Récupérer le superviseur de ce patient
        db.collection("relation_soin")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("statut", "ACCEPTE")
                .get()
                .addOnSuccessListener(relations -> {
                    if (relations.isEmpty()) {
                        Log.w(TAG, "Aucun superviseur trouvé pour le patient: " + patientId);
                        return;
                    }

                    for (QueryDocumentSnapshot relation : relations) {
                        String supervisorId = relation.getString("aidantId");

                        if (supervisorId != null) {
                            // Récupérer les informations du patient
                            getPatientInfo(patientId, supervisorId, medicamentId, heurePrevue);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur lors de la récupération du superviseur", e);
                });
    }

    /**
     * Récupère les informations du patient pour la notification
     */
    private void getPatientInfo(String patientId, String supervisorId,
                                String medicamentId, String heurePrevue) {
        db.collection("users")
                .document(patientId)
                .get()
                .addOnSuccessListener(patientDoc -> {
                    if (!patientDoc.exists()) {
                        return;
                    }

                    String nom = patientDoc.getString("nom");
                    String prenom = patientDoc.getString("prenom");
                    String patientNom = (nom != null ? nom : "") + " " + (prenom != null ? prenom : "");
                    patientNom = patientNom.trim();

                    if (patientNom.isEmpty()) {
                        patientNom = "Patient " + patientId.substring(0, 8);
                    }

                    // Récupérer les informations du médicament
                    getMedicamentInfo(supervisorId, patientId, patientNom,
                            medicamentId, heurePrevue);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur lors de la récupération du patient", e);
                });
    }

    /**
     * Récupère les informations du médicament pour la notification
     */
    private void getMedicamentInfo(String supervisorId, String patientId, String patientNom,
                                   String medicamentId, String heurePrevue) {
        db.collection("Medicaments")
                .document(medicamentId)
                .get()
                .addOnSuccessListener(medDoc -> {
                    String medicamentNom = "Médicament " + medicamentId;

                    if (medDoc.exists()) {
                        String nom = medDoc.getString("nom");
                        String dosage = medDoc.getString("dosage");

                        if (nom != null) {
                            medicamentNom = nom;
                            if (dosage != null) {
                                medicamentNom += " " + dosage;
                            }
                        }
                    }

                    // Créer et envoyer la notification
                    sendMissedDoseNotification(supervisorId, patientId, patientNom,
                            medicamentId, medicamentNom, heurePrevue);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur lors de la récupération du médicament", e);
                });
    }

    /**
     * Envoie la notification au superviseur
     */
    private void sendMissedDoseNotification(String supervisorId, String patientId, String patientNom,
                                            String medicamentId, String medicamentNom, String heurePrevue) {
        // Vérifier si cette notification n'a pas déjà été envoyée aujourd'hui
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        Timestamp todayStart = new Timestamp(today.getTime());

        String notifId = patientId + "_" + medicamentId + "_" + heurePrevue + "_" +
                new SimpleDateFormat("yyyyMMdd", Locale.FRANCE).format(new Date());

        db.collection("notifications_doses_manquees")
                .document(notifId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Log.d(TAG, "Notification déjà envoyée aujourd'hui pour cette dose");
                        return;
                    }

                    // Créer l'objet notification
                    NotificationDoseManquee notification = new NotificationDoseManquee(
                            supervisorId, patientId, patientNom,
                            medicamentId, medicamentNom, heurePrevue
                    );

                    // Sauvegarder dans Firebase
                    Map<String, Object> notifData = new HashMap<>();
                    notifData.put("supervisorId", supervisorId);
                    notifData.put("patientId", patientId);
                    notifData.put("patientNom", patientNom);
                    notifData.put("medicamentId", medicamentId);
                    notifData.put("medicamentNom", medicamentNom);
                    notifData.put("heurePrevu", heurePrevue);
                    notifData.put("dateManquee", Timestamp.now());
                    notifData.put("envoyee", true);
                    notifData.put("dateEnvoi", Timestamp.now());

                    db.collection("notifications_doses_manquees")
                            .document(notifId)
                            .set(notifData)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "✅ Notification sauvegardée dans Firebase");

                                // Afficher la notification locale
                                showLocalNotification(patientNom, medicamentNom, heurePrevue);
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "❌ Erreur sauvegarde notification", e);
                            });
                });
    }

    /**
     * Affiche une notification locale sur l'appareil du superviseur
     */
    private void showLocalNotification(String patientNom, String medicamentNom, String heurePrevue) {
        createNotificationChannel();

        // Intent pour ouvrir l'app quand on clique sur la notification
        Intent intent = new Intent(getApplicationContext(), MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                getApplicationContext(),
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE
        );

        // Construire la notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle("⚠️ Dose manquée")
                .setContentText(patientNom + " n'a pas pris " + medicamentNom + " à " + heurePrevue)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(patientNom + " n'a pas pris son médicament " +
                                medicamentNom + " prévu à " + heurePrevue))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        // Afficher la notification
        NotificationManager notificationManager =
                (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);

        if (notificationManager != null) {
            notificationManager.notify((int) System.currentTimeMillis(), builder.build());
            Log.d(TAG, "✅ Notification locale affichée");
        }
    }

    /**
     * Crée le canal de notification (requis pour Android 8+)
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Doses manquées";
            String description = "Notifications pour les doses de médicaments manquées";
            int importance = NotificationManager.IMPORTANCE_HIGH;

            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager =
                    getApplicationContext().getSystemService(NotificationManager.class);

            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Parse une heure au format "HH:mm" vers un Calendar
     */
    private Calendar parseTimeToCalendar(String timeString) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.FRANCE);
            Date time = sdf.parse(timeString);

            if (time == null) {
                return null;
            }

            Calendar calendar = Calendar.getInstance();
            Calendar timeCalendar = Calendar.getInstance();
            timeCalendar.setTime(time);

            calendar.set(Calendar.HOUR_OF_DAY, timeCalendar.get(Calendar.HOUR_OF_DAY));
            calendar.set(Calendar.MINUTE, timeCalendar.get(Calendar.MINUTE));
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            return calendar;
        } catch (ParseException e) {
            Log.e(TAG, "Erreur lors du parsing de l'heure: " + timeString, e);
            return null;
        }
    }
}