package com.salahtracker

import android.app.Application
import com.salahtracker.di.AppContainer
import com.salahtracker.notification.ReminderScheduler

class SalahTrackerApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler(this).createNotificationChannel()
    }
}
