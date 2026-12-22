package com.salahtracker.domain.usecase

import com.salahtracker.domain.insight.DEFAULT_INSIGHT_WINDOW_DAYS
import com.salahtracker.domain.insight.Insight
import com.salahtracker.domain.insight.InsightEngine
import com.salahtracker.domain.insight.InsightInput
import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.domain.statistics.StreakCalculator
import com.salahtracker.utils.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Feeds the local [InsightEngine] with the current window plus the preceding
 * window (needed for the trend comparison) and the first recorded date (which
 * bounds how far back the analysis may reach) — all from the local database.
 */
class GenerateInsightsUseCase(
    private val repository: PrayerRepository,
    private val engine: InsightEngine,
    private val clock: Clock,
    private val windowDays: Int = DEFAULT_INSIGHT_WINDOW_DAYS,
) {
    operator fun invoke(): Flow<List<Insight>> {
        val today = clock.today()
        val analysisRange = DateRange.lastDays(windowDays * 2, today)
        return combine(
            repository.observeExplicitStatuses(analysisRange),
            repository.observeFirstRecordedDate(),
        ) { statuses, firstRecorded ->
            val completions = StreakCalculator.completionsFrom(statuses)
            engine.generate(
                InsightInput(
                    today = today,
                    windowDays = windowDays,
                    statuses = statuses,
                    fullPrayerStreak = StreakCalculator
                        .fullPrayerStreak(completions, today)
                        .current,
                    firstRecordedDate = firstRecorded,
                ),
            )
        }
    }
}
