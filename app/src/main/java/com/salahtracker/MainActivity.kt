package com.salahtracker

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.salahtracker.data.backup.ImportResult
import com.salahtracker.domain.usecase.BackupFormat
import com.salahtracker.presentation.SalahViewModelFactory
import com.salahtracker.presentation.calendar.CalendarScreen
import com.salahtracker.presentation.calendar.CalendarViewModel
import com.salahtracker.presentation.home.HomeScreen
import com.salahtracker.presentation.home.HomeViewModel
import com.salahtracker.presentation.navigation.SalahApp
import com.salahtracker.presentation.settings.ReminderTimePickerDialog
import com.salahtracker.presentation.settings.SettingsEvent
import com.salahtracker.presentation.settings.SettingsScreen
import com.salahtracker.presentation.settings.SettingsViewModel
import com.salahtracker.presentation.statistics.StatisticsScreen
import com.salahtracker.presentation.statistics.StatisticsViewModel
import com.salahtracker.notification.ReminderScheduler
import com.salahtracker.ui.theme.SalahTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    /** Pending import target, set just before the document picker is launched. */
    private var onDocumentPicked: ((Uri?) -> Unit)? = null

    private val openDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> onDocumentPicked?.invoke(uri) }

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Reminder simply stays silent if the user declines. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as SalahTrackerApplication).container
        val factory = SalahViewModelFactory(container)

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

            SalahTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
            ) {
                val snackbarHostState = remember { SnackbarHostState() }
                SettingsEventHandler(settingsViewModel, snackbarHostState)

                SalahApp(
                    snackbarHostState = snackbarHostState,
                    homeContent = {
                        val vm: HomeViewModel = viewModel(factory = factory)
                        val state by vm.uiState.collectAsStateWithLifecycle()
                        HomeScreen(
                            state = state,
                            onToggle = vm::togglePrayer,
                            onSetStatus = vm::setStatus,
                            onShiftDay = vm::shiftDay,
                            onGoToToday = vm::goToToday,
                            onMarkAllCompleted = vm::markAllCompleted,
                        )
                    },
                    calendarContent = {
                        val vm: CalendarViewModel = viewModel(factory = factory)
                        val state by vm.uiState.collectAsStateWithLifecycle()
                        CalendarScreen(
                            state = state,
                            onShiftMonth = vm::shiftMonth,
                            onSelectDate = vm::selectDate,
                            onGoToToday = vm::goToToday,
                            onToggle = vm::togglePrayer,
                            onSetStatus = vm::setStatus,
                        )
                    },
                    statisticsContent = {
                        val vm: StatisticsViewModel = viewModel(factory = factory)
                        val state by vm.uiState.collectAsStateWithLifecycle()
                        StatisticsScreen(
                            state = state,
                            onModeChange = vm::setMode,
                            onPage = vm::page,
                            onCustomRange = vm::setCustomRange,
                            onPrayerFilter = vm::setPrayerFilter,
                        )
                    },
                    settingsContent = {
                        var showTimePicker by remember { mutableStateOf(false) }
                        SettingsScreen(
                            settings = settings,
                            appVersion = BuildConfig.VERSION_NAME,
                            supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            onThemeModeChange = settingsViewModel::setThemeMode,
                            onDynamicColorChange = settingsViewModel::setDynamicColor,
                            onRemindersChange = { enabled ->
                                settingsViewModel.setRemindersEnabled(enabled)
                                applyReminder(enabled, settings.reminderTime)
                            },
                            onReminderTimeClick = { showTimePicker = true },
                            onExport = settingsViewModel::export,
                            onImport = { pickBackupDocument(settingsViewModel) },
                            onResetConfirmed = settingsViewModel::resetAllData,
                        )
                        if (showTimePicker) {
                            ReminderTimePickerDialog(
                                initialTime = settings.reminderTime,
                                onConfirm = { time ->
                                    settingsViewModel.setReminderTime(time)
                                    if (settings.remindersEnabled) applyReminder(true, time)
                                    showTimePicker = false
                                },
                                onDismiss = { showTimePicker = false },
                            )
                        }
                    },
                )
            }
        }
    }

    /** Turns one-shot ViewModel events into snackbars and share sheets. */
    @Composable
    private fun SettingsEventHandler(
        viewModel: SettingsViewModel,
        snackbarHostState: SnackbarHostState,
    ) {
        val context = LocalContext.current
        val messages = SettingsMessages(
            exportFailed = stringResource(R.string.toast_export_failed),
            resetDone = stringResource(R.string.toast_reset_done),
            genericError = stringResource(R.string.toast_generic_error),
            malformed = stringResource(R.string.toast_import_malformed),
            empty = stringResource(R.string.toast_import_empty),
            unsupported = stringResource(R.string.toast_import_unsupported),
            unreadable = stringResource(R.string.toast_import_unreadable),
        )
        val shareTitle = stringResource(R.string.share_backup_title)

        LaunchedEffect(viewModel) {
            viewModel.events.collectLatest { event ->
                when (event) {
                    is SettingsEvent.ExportReady -> {
                        val shared = shareBackup(event.content, event.format, shareTitle)
                        if (!shared) {
                            snackbarHostState.showSnackbar(
                                message = messages.exportFailed,
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }

                    is SettingsEvent.Imported -> snackbarHostState.showSnackbar(
                        message = if (event.skipped > 0) {
                            context.getString(
                                R.string.toast_import_success_with_skips,
                                event.written,
                                event.skipped,
                            )
                        } else {
                            context.getString(R.string.toast_import_success, event.written)
                        },
                        duration = SnackbarDuration.Short,
                    )

                    is SettingsEvent.ImportFailed -> snackbarHostState.showSnackbar(
                        message = when (event.reason) {
                            ImportResult.Reason.MALFORMED -> messages.malformed
                            ImportResult.Reason.EMPTY -> messages.empty
                            ImportResult.Reason.UNSUPPORTED_VERSION -> messages.unsupported
                            ImportResult.Reason.UNREADABLE -> messages.unreadable
                        },
                        duration = SnackbarDuration.Short,
                    )

                    SettingsEvent.ResetCompleted -> snackbarHostState.showSnackbar(
                        message = messages.resetDone,
                        duration = SnackbarDuration.Short,
                    )

                    SettingsEvent.Error -> snackbarHostState.showSnackbar(
                        message = messages.genericError,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    private fun pickBackupDocument(viewModel: SettingsViewModel) {
        onDocumentPicked = { uri ->
            // A null uri means the user cancelled the picker, so nothing is reported.
            if (uri != null) {
                val content = runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()

                if (content == null) {
                    viewModel.reportUnreadableImport()
                } else {
                    viewModel.import(content)
                }
            }
        }
        runCatching {
            openDocument.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
        }.onFailure { viewModel.reportUnreadableImport() }
    }

    /**
     * Writes the backup to app-private cache and shares it through a
     * [FileProvider], so no storage permission is needed and the file never
     * leaves the device unless the user picks a target.
     */
    private suspend fun shareBackup(
        content: String,
        format: BackupFormat,
        shareTitle: String,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(cacheDir, "exports").apply { mkdirs() }
            val file = File(exportsDir, "salah-tracker-backup.${format.extension}")
            file.writeText(content)
            val uri = FileProvider.getUriForFile(
                this@MainActivity,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                startActivity(Intent.createChooser(intent, shareTitle))
            }
            true
        }.getOrDefault(false)
    }

    private fun applyReminder(enabled: Boolean, time: java.time.LocalTime) {
        val scheduler = ReminderScheduler(this)
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            scheduler.schedule(time)
        } else {
            scheduler.cancel()
        }
    }

    private data class SettingsMessages(
        val exportFailed: String,
        val resetDone: String,
        val genericError: String,
        val malformed: String,
        val empty: String,
        val unsupported: String,
        val unreadable: String,
    )
}
