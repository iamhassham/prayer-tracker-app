package com.salahtracker.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.getSystemService
import com.salahtracker.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Schedules a single daily local reminder to log prayers.
 *
 * Deliberately minimal: one repeating alarm, no prayer-time calculation, no
 * location permission and no network. The [ReminderReceiver] indirection means a
 * future version could schedule five per-prayer reminders (or real prayer times)
 * without changing anything else.
 */
class ReminderScheduler(private val context: Context) {

    fun createNotificationChannel() {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun schedule(time: LocalTime) {
        val alarmManager = context.getSystemService<AlarmManager>() ?: return
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val firstTrigger = today.atTime(time)
            .let { if (it.isBefore(java.time.LocalDateTime.now(zone))) it.plusDays(1) else it }
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        // Inexact repeating is correct here: a "log your prayers" nudge does not
        // need to fire to the second, and it avoids exact-alarm permissions.
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            firstTrigger,
            AlarmManager.INTERVAL_DAY,
            pendingIntent(),
        )
    }

    fun cancel() {
        context.getSystemService<AlarmManager>()?.cancel(pendingIntent())
    }

    private fun pendingIntent(): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags = flags or PendingIntent.FLAG_IMMUTABLE
        }
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)
    }

    companion object {
        const val CHANNEL_ID = "salah_reminders"
        private const val REQUEST_CODE = 1001
    }
}
