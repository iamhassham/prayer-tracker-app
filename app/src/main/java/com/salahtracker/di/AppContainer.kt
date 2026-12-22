package com.salahtracker.di

import android.content.Context
import com.salahtracker.data.local.database.SalahDatabase
import com.salahtracker.data.preferences.SettingsRepositoryImpl
import com.salahtracker.data.repository.PrayerRepositoryImpl
import com.salahtracker.domain.insight.InsightEngine
import com.salahtracker.domain.insight.LocalInsightEngine
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.domain.repository.SettingsRepository
import com.salahtracker.domain.usecase.ExportPrayerDataUseCase
import com.salahtracker.domain.usecase.GenerateInsightsUseCase
import com.salahtracker.domain.usecase.GetMonthOverviewUseCase
import com.salahtracker.domain.usecase.GetStatisticsUseCase
import com.salahtracker.domain.usecase.ImportPrayerDataUseCase
import com.salahtracker.utils.Clock
import com.salahtracker.utils.SystemClock
import kotlinx.coroutines.Dispatchers

/**
 * Manual dependency container.
 *
 * The graph is small and entirely local, so a hand-written container is clearer
 * (and adds less build complexity) than pulling in a DI framework. Everything is
 * lazy, keeping cold start cheap: the database is only opened on first use.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val clock: Clock = SystemClock()

    private val database: SalahDatabase by lazy { SalahDatabase.build(appContext) }

    val prayerRepository: PrayerRepository by lazy {
        PrayerRepositoryImpl(
            dao = database.prayerRecordDao(),
            clock = clock,
            ioDispatcher = Dispatchers.IO,
        )
    }

    val settingsRepository: SettingsRepository by lazy { SettingsRepositoryImpl(appContext) }

    private val insightEngine: InsightEngine by lazy { LocalInsightEngine() }

    val getStatistics: GetStatisticsUseCase by lazy {
        GetStatisticsUseCase(prayerRepository, clock)
    }

    val getMonthOverview: GetMonthOverviewUseCase by lazy {
        GetMonthOverviewUseCase(prayerRepository)
    }

    val generateInsights: GenerateInsightsUseCase by lazy {
        GenerateInsightsUseCase(prayerRepository, insightEngine, clock)
    }

    val exportPrayerData: ExportPrayerDataUseCase by lazy {
        ExportPrayerDataUseCase(prayerRepository, clock)
    }

    val importPrayerData: ImportPrayerDataUseCase by lazy {
        ImportPrayerDataUseCase(prayerRepository)
    }
}
