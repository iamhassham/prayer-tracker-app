package com.salahtracker.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.salahtracker.di.AppContainer
import com.salahtracker.presentation.calendar.CalendarViewModel
import com.salahtracker.presentation.home.HomeViewModel
import com.salahtracker.presentation.settings.SettingsViewModel
import com.salahtracker.presentation.statistics.StatisticsViewModel

/**
 * Single factory for every ViewModel, backed by the manual [AppContainer].
 *
 * One factory keeps construction in one readable place; `viewModel(factory = ...)`
 * then works from any composable without a DI framework.
 */
@Suppress("UNCHECKED_CAST")
class SalahViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(
            repository = container.prayerRepository,
            getStatistics = container.getStatistics,
            generateInsights = container.generateInsights,
            clock = container.clock,
        )

        modelClass.isAssignableFrom(CalendarViewModel::class.java) -> CalendarViewModel(
            repository = container.prayerRepository,
            getMonthOverview = container.getMonthOverview,
            clock = container.clock,
        )

        modelClass.isAssignableFrom(StatisticsViewModel::class.java) -> StatisticsViewModel(
            getStatistics = container.getStatistics,
            repository = container.prayerRepository,
            clock = container.clock,
        )

        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(
            settingsRepository = container.settingsRepository,
            prayerRepository = container.prayerRepository,
            exportData = container.exportPrayerData,
            importData = container.importPrayerData,
        )

        else -> error("Unknown ViewModel class: ${modelClass.name}")
    } as T
}
