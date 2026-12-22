package com.salahtracker.domain.repository

import com.salahtracker.domain.model.AppSettings
import com.salahtracker.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.time.LocalTime

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setRemindersEnabled(enabled: Boolean)

    suspend fun setReminderTime(time: LocalTime)
}
