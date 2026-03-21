package com.example.eldra.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.example.eldra.ui.patient.RappelMedicamentActivity;

/**
 * Helper pour programmer des alarmes système pour les rappels de médicaments
 * Utilise AlarmManager pour des alarmes précises même en veille
 */
public class AlarmHelper {

    private static final String TAG = "AlarmHelper";

    /**
     * Programme une alarme pour un médicament à une heure précise
     *
     * @param context Contexte Android
     * @param medicamentId ID du médicament
     * @param patientId ID du patient
     * @param timeMillis Timestamp de l'alarme (milliseconds depuis epoch)
     */
    public static void schedule(Context context, String medicamentId, String patientId, long timeMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager non disponible");
            return;
        }

        // Vérifier si l'app peut programmer des alarmes exactes (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w(TAG, "Permission requise pour programmer des alarmes exactes.");
                // L'utilisateur doit autoriser dans les paramètres système
                return;
            }
        }

        // Intent qui ouvrira RappelMedicamentActivity
        Intent intent = new Intent(context, RappelMedicamentActivity.class);
        intent.putExtra("medicamentId", medicamentId);
        intent.putExtra("patientId", patientId);
        intent.putExtra("heurePrevue", timeMillis);

        // Flags pour Android 12+
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        // PendingIntent qui sera déclenché par l'alarme
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                medicamentId.hashCode(), // Identifiant unique par médicament
                intent,
                flags
        );

        // Programmer l'alarme exacte (réveille l'appareil si nécessaire)
        try {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timeMillis,
                    pendingIntent
            );
            Log.d(TAG, "Alarme programmée pour " + medicamentId + " à " + timeMillis);
        } catch (SecurityException e) {
            Log.e(TAG, "Erreur de permission pour l'alarme exacte", e);
        }
    }

    /**
     * Annule une alarme programmée pour un médicament
     *
     * @param context Contexte Android
     * @param medicamentId ID du médicament
     */
    public static void cancel(Context context, String medicamentId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager non disponible");
            return;
        }

        Intent intent = new Intent(context, RappelMedicamentActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                medicamentId.hashCode(),
                intent,
                flags
        );

        alarmManager.cancel(pendingIntent);
        Log.d(TAG, "Alarme annulée pour " + medicamentId);
    }
}