package com.kinetra.app.tracking.hydration

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kinetra.app.tracking.service.TrackingForegroundService
import com.kinetra.app.ui.notifications.NotificationHelper

/**
 * Handles notification action buttons ("Got it" and "Snooze for 5 minutes")
 * for KINETRA Hydration Reminders without requiring the app UI to be open.
 */
class HydrationReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_GOT_IT = "com.kinetra.app.HYDRATION_GOT_IT"
        const val ACTION_SNOOZE = "com.kinetra.app.HYDRATION_SNOOZE"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_GOT_IT -> {
                NotificationHelper.cancelHydrationNotification(context)
                TrackingForegroundService.acknowledgeHydration(context)
            }
            ACTION_SNOOZE -> {
                NotificationHelper.cancelHydrationNotification(context)
                TrackingForegroundService.snoozeHydration(context)
            }
        }
    }
}
