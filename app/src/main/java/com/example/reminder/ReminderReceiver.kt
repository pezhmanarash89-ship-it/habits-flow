package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Daily Activity Reminder"
        val message = intent.getStringExtra(EXTRA_MESSAGE)
            ?.takeIf { it.isNotBlank() }
            ?: "Time to practice and keep your streak going!"

        ReminderNotificationHelper.showReminderNotification(
            context = context,
            notificationId = notificationId,
            title = title,
            body = message,
        )
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
    }
}
