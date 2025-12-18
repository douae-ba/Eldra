package com.example.eldra.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.example.eldra.ui.patient.RappelMedicamentActivity;

public class AlarmHelper {

    // Méthode pour programmer une alarme
    public static void schedule(Context context, String medicamentId, String patientId, long timeMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        // Vérifier si l'app peut programmer des alarmes exactes (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w("AlarmHelper", "Permission requise pour programmer des alarmes exactes.");
                // Tu peux ici afficher une notification ou rediriger vers les paramètres
                return;
            }
        }

        // Intent qui ouvrira ton MedicationActivity
        Intent intent = new Intent(context, RappelMedicamentActivity.class);
        intent.putExtra("medicamentId", medicamentId);
        intent.putExtra("patientId", patientId);
        intent.putExtra("heurePrevue", timeMillis);

        // Flags pour Android 12+
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        // PendingIntent qui sera déclenché par l’alarme
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                Integer.parseInt(medicamentId), // identifiant unique par médicament
                intent,
                flags
        );

        // Programmer l’
        try{
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timeMillis,
                    pendingIntent
            );

        }catch (SecurityException e) {
            Log.e("AlarmHelper", "Erreur de permission pour l’alarme exacte", e);
        }

    }
}
