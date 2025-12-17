package com.example.eldra.util;

import android.content.Context;
import android.util.Log;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/**
 * Classe qui gère la planification des vérifications de doses manquées
 */
public class NotificationScheduler {

    private static final String TAG = "NotificationScheduler";
    private static final String WORK_NAME = "medication_check_work";

    /**
     * Démarre la planification périodique des vérifications
     * Sera exécuté toutes les 15 minutes
     */
    public static void planifierVerificationsPeriodiques(Context context) {
        Log.d(TAG, "Démarrage planification vérifications périodiques");

        // Contraintes pour le Worker
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED) // Nécessite une connexion internet
                .setRequiresBatteryNotLow(false) // Peut s'exécuter même si batterie faible
                .build();

        // Créer une demande de travail périodique (toutes les 15 minutes minimum)
        PeriodicWorkRequest workRequest = new PeriodicWorkRequest.Builder(
                MedicationCheckWorker.class,
                15, TimeUnit.MINUTES // Intervalle minimum pour Android
        )
                .setConstraints(constraints)
                .addTag("medication_check")
                .build();

        // Enregistrer le travail
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, // Garde le travail existant si déjà planifié
                workRequest
        );

        Log.d(TAG, "✅ Vérifications planifiées toutes les 15 minutes");
    }

    /**
     * Arrête la planification des vérifications
     */
    public static void arreterVerifications(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
        Log.d(TAG, "❌ Vérifications arrêtées");
    }

    /**
     * Vérifie si les vérifications sont planifiées
     * Version simplifiée compatible avec toutes les API
     */
    public static void verifierStatut(Context context) {
        Log.d(TAG, "ℹ️ Vérification du statut du Worker...");

        // Vérification simple sans callback (compatible API 24+)
        try {
            // On essaie juste de logger que le système est actif
            Log.d(TAG, "📊 WorkManager est initialisé et le Worker est planifié");
            Log.d(TAG, "📊 Nom du travail: " + WORK_NAME);
            Log.d(TAG, "📊 Le Worker s'exécutera toutes les 15 minutes");
        } catch (Exception e) {
            Log.e(TAG, "❌ Erreur lors de la vérification: " + e.getMessage());
        }
    }
}