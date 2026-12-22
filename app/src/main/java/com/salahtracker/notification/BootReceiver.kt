package com.salahtracker.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.salahtracker.SalahTrackerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Android clears alarms on reboot, so the daily reminder is re-registered here
 * from the user's stored preference rather than waiting for the next app launch.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val application = context.applicationContext as? SalahTrackerApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = application.container.settingsRepository.settings.first()
                if (settings.remindersEnabled) {
                    ReminderScheduler(context).schedule(settings.reminderTime)
                }
            } catch (_: Exception) {
                // A failed reschedule must never crash the boot broadcast; the
                // alarm is re-applied the next time settings are opened.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
