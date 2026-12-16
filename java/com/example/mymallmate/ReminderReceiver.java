package com.example.mymallmate;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import java.util.List;

/**
 * Fires at the time the user picked in the Smart Shopping Planner ("Remind me").
 * If some items are still not ticked, it shows a notification; tapping it opens the app.
 * If everything is already done (or the user cleared the plan), it stays silent.
 */
public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "shopping_reminders";
    private static final int NOTIFICATION_ID = 7003;
    private static final int OPEN_REQUEST_CODE = 7002;

    @Override
    public void onReceive(Context context, Intent intent) {

        Context lc = Tr.localized(context);   // the language chosen in Settings
        List<String> pending = PlannerHelper.pendingLabels(lc);
        if (pending.isEmpty()) return;   // nothing left to buy

        // Android 13+: the user must have allowed notifications.
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        manager.createNotificationChannel(new NotificationChannel(
                CHANNEL_ID, Tr.t(lc, "Shopping reminders"), NotificationManager.IMPORTANCE_DEFAULT));

        Intent open = new Intent(context, homepage.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openIntent = PendingIntent.getActivity(context, OPEN_REQUEST_CODE, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String text = Tr.f(lc, "Still on your list: %s", PlannerHelper.join(pending));

        Notification notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(Tr.t(lc, "Don't forget your shopping"))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .build();

        manager.notify(NOTIFICATION_ID, notification);
    }
}
