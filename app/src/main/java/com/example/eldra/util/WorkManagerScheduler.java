package com.example.eldra.util;

import android.content.Context;
import android.util.Log;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.eldra.services.MissedDoseCheckerService;

import java.util.concurrent.TimeUnit;

public class WorkManagerScheduler {

    private static final String TAG = "WorkManagerScheduler";
    private static final String WORK_NAME = "MissedDoseChecker";

    /**
     * Programme la vérification périodique des doses manquées
     */
    public static void scheduleMissedDoseChecker(Context context) {
        Log.d(TAG, "📅 Programmation de la vérification des doses manquées");

        // Vérifier toutes les 15 minutes
        PeriodicWorkRequest workRequest = new PeriodicWorkRequest.Builder(
                MissedDoseCheckerService.class,
                15, // intervalle
                TimeUnit.MINUTES
        ).build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, // Ne pas recréer si existe déjà
                workRequest
        );

        Log.d(TAG, "✅ Vérification programmée toutes les 15 minutes");
    }

    /**
     * Annule la vérification périodique
     */
    public static void cancelMissedDoseChecker(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
        Log.d(TAG, "🛑 Vérification annulée");
    }
}