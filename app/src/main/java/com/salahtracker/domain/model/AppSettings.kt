package com.salahtracker.domain.model

import java.time.LocalTime

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** User preferences persisted in DataStore. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val remindersEnabled: Boolean = false,
    val reminderTime: LocalTime = LocalTime.of(21, 0),
)
