package com.kinetra.app.ui.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kinetra.app.MainActivity
import com.kinetra.app.R

object NotificationHelper {

    const val CHANNEL_ID = "kinetra_alerts_channel"
    const val CHANNEL_NAME = "Kinetra Activity & Reminders"

    const val CHANNEL_EVENTS_ID = "kinetra_events_channel"
    const val CHANNEL_EVENTS_NAME = "Events"

    const val CHANNEL_HYDRATION_ID = "kinetra_hydration_channel"
    const val CHANNEL_HYDRATION_NAME = "Hydration Reminders"
    const val HYDRATION_NOTIFICATION_ID = 3045

    const val EXTRA_OPEN_EVENT_ID = "extra_open_event_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_OPEN_LIVE_TRACKING = "extra_open_live_tracking"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alertsChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Kinetra training reminders, fitness achievements, and alerts."
                enableVibration(true)
            }
            manager.createNotificationChannel(alertsChannel)

            val eventsChannel = NotificationChannel(
                CHANNEL_EVENTS_ID,
                CHANNEL_EVENTS_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Nearby sports, marathon, and fitness event alerts."
                enableVibration(true)
            }
            manager.createNotificationChannel(eventsChannel)

            val hydrationChannel = NotificationChannel(
                CHANNEL_HYDRATION_ID,
                CHANNEL_HYDRATION_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Drink-break reminders during Walking, Running, and Cycling workouts."
                enableVibration(true)
            }
            manager.createNotificationChannel(hydrationChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showSystemNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = (System.currentTimeMillis() % 10000).toInt()
    ) {
        createNotificationChannel(context)

        if (!hasNotificationPermission(context)) {
            return
        }

        try {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_kinetra_notification)
                .setColor(0xFF800020.toInt())
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission check caught above
        }
    }

    fun showEventNotification(
        context: Context,
        title: String,
        message: String,
        eventId: Int,
        notificationId: Int
    ) {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) {
            return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_EVENT_ID, eventId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            pendingFlags
        )

        try {
            val builder = NotificationCompat.Builder(context, CHANNEL_EVENTS_ID)
                .setSmallIcon(R.drawable.ic_kinetra_notification)
                .setColor(0xFF800020.toInt())
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission check caught above
        }
    }

    /**
     * Displays a high-priority Hydration Reminder notification with "Got it" and
     * "Snooze for 5 minutes" actions. Returns true only if notification delivery succeeded.
     */
    fun showHydrationReminderNotification(
        context: Context,
        title: String,
        message: String
    ): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_LIVE_TRACKING, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            HYDRATION_NOTIFICATION_ID,
            launchIntent,
            pendingFlags
        )

        val gotItIntent = Intent(context, com.kinetra.app.tracking.hydration.HydrationReminderReceiver::class.java).apply {
            action = com.kinetra.app.tracking.hydration.HydrationReminderReceiver.ACTION_GOT_IT
        }
        val gotItPendingIntent = PendingIntent.getBroadcast(
            context,
            HYDRATION_NOTIFICATION_ID + 1,
            gotItIntent,
            pendingFlags
        )

        val snoozeIntent = Intent(context, com.kinetra.app.tracking.hydration.HydrationReminderReceiver::class.java).apply {
            action = com.kinetra.app.tracking.hydration.HydrationReminderReceiver.ACTION_SNOOZE
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            HYDRATION_NOTIFICATION_ID + 2,
            snoozeIntent,
            pendingFlags
        )

        return try {
            val builder = NotificationCompat.Builder(context, CHANNEL_HYDRATION_ID)
                .setSmallIcon(R.drawable.ic_kinetra_notification)
                .setColor(0xFF800020.toInt())
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(contentPendingIntent)
                .setAutoCancel(true)
                .addAction(0, "Got it", gotItPendingIntent)
                .addAction(0, "Snooze for 5 minutes", snoozePendingIntent)

            NotificationManagerCompat.from(context).notify(HYDRATION_NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelHydrationNotification(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(HYDRATION_NOTIFICATION_ID)
        } catch (_: Exception) {}
    }
}
