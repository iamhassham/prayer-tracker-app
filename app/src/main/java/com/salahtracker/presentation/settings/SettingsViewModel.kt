package com.salahtracker.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salahtracker.data.backup.ImportResult
import com.salahtracker.domain.model.AppSettings
import com.salahtracker.domain.model.ThemeMode
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.domain.repository.SettingsRepository
import com.salahtracker.domain.usecase.BackupFormat
import com.salahtracker.domain.usecase.ExportPrayerDataUseCase
import com.salahtracker.domain.usecase.ImportOutcome
import com.salahtracker.domain.usecase.ImportPrayerDataUseCase
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

/** One-shot results the screen turns into a snackbar. */
sealed interface SettingsEvent {
    data class ExportReady(val content: String, val format: BackupFormat) : SettingsEvent
    data class Imported(val written: Int, val skipped: Int) : SettingsEvent
    data class ImportFailed(val reason: ImportResult.Reason) : SettingsEvent
    data object ResetCompleted : SettingsEvent
    data object Error : SettingsEvent
}

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val prayerRepository: PrayerRepository,
    private val exportData: ExportPrayerDataUseCase,
    private val importData: ImportPrayerDataUseCase,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = AppSettings(),
    )

    private val _events = MutableSharedFlow<SettingsEvent>(
        replay = 0,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<SettingsEvent> = _events

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setRemindersEnabled(enabled) }
    }

    fun setReminderTime(time: LocalTime) {
        viewModelScope.launch { settingsRepository.setReminderTime(time) }
    }

    fun export(format: BackupFormat) {
        viewModelScope.launch {
            runCatching { exportData(format) }
                .onSuccess { _events.emit(SettingsEvent.ExportReady(it, format)) }
                .onFailure { _events.emit(SettingsEvent.Error) }
        }
    }

    fun import(content: String) {
        viewModelScope.launch {
            runCatching { importData(content) }
                .onSuccess { outcome ->
                    when (outcome) {
                        is ImportOutcome.Imported ->
                            _events.emit(SettingsEvent.Imported(outcome.written, outcome.skipped))

                        is ImportOutcome.Failed ->
                            _events.emit(SettingsEvent.ImportFailed(outcome.reason))
                    }
                }
                .onFailure { _events.emit(SettingsEvent.Error) }
        }
    }

    fun reportUnreadableImport() {
        viewModelScope.launch {
            _events.emit(SettingsEvent.ImportFailed(ImportResult.Reason.UNREADABLE))
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            runCatching { prayerRepository.deleteAll() }
                .onSuccess { _events.emit(SettingsEvent.ResetCompleted) }
                .onFailure { _events.emit(SettingsEvent.Error) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
