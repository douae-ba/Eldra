package com.example.eldra.notifications;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.eldra.R;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class Reminder extends FirebaseMessagingService {


    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        // Récupérer le corps du messaefjége
        String myMessage = remoteMessage.getNotification() != null
                ? remoteMessage.getNotification().getBody()
                : "Message vide";

        Log.d("Eldra", "Message reçu: " + myMessage);

        // Créer un canal de notification (Android 8+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "eldra_channel",
                    "Eldra Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }

        // Construire la notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "eldra_channel")
                .setSmallIcon(R.drawable.logo) // mets une icône valide
                .setContentTitle("Rappel Eldra")
                .setContentText(myMessage)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(this).notify(1, builder.build());
        } else {
            Log.w("Eldra", "Permission POST_NOTIFICATIONS not granted. Notification not shown");
        }

    }


}
