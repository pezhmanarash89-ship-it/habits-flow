package com.example.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

interface ReminderAlarmPort {
    fun scheduleDailyReminder(
        ownerType: String,
        ownerId: Long,
        title: String,
        message: String,
        hour: Int,
        minute: Int,
    )

    fun cancelReminder(ownerType: String, ownerId: Long)
}

class ReminderScheduler(private val context: Context) : ReminderAlarmPort {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun scheduleDailyReminder(
        ownerType: String,
        ownerId: Long,
        title: String,
        message: String,
        hour: Int,
        minute: Int,
    ) {
        ReminderNotificationHelper.ensureChannel(context)
        val requestCode = buildRequestCode(ownerType, ownerId)
        val pendingIntent = buildPendingIntent(
            requestCode = requestCode,
            title = title,
            message = message,
        )

        val triggerAt = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager?.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent,
        )
    }

    override fun cancelReminder(ownerType: String, ownerId: Long) {
        val requestCode = buildRequestCode(ownerType, ownerId)
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(
        requestCode: Int,
        title: String,
        message: String,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_MESSAGE, message)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildRequestCode(ownerType: String, ownerId: Long): Int {
        return ((ownerType.hashCode() * 31) + ownerId.toInt()) and 0x7FFFFFFF
    }
}
