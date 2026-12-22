package com.salahtracker.domain.usecase

import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.PeriodStatistics
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.model.StreakInfo
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.domain.statistics.StatisticsCalculator
import com.salahtracker.domain.statistics.StreakCalculator
import com.salahtracker.utils.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/**
 * Everything the statistics screen needs for one range.
 *
 * [fullPrayerStreak] and [prayerStreaks] are intentionally computed over the
 * whole history rather than the selected range — a "current streak" that reset
 * whenever the user changed the range filter would be misleading.
 */
data class StatisticsSnapshot(
    val statistics: PeriodStatistics,
    val fullPrayerStreak: StreakInfo,
    val prayerStreaks: Map<Prayer, StreakInfo>,
    val hasAnyHistory: Boolean,
) {
    fun streakFor(prayer: Prayer): StreakInfo = prayerStreaks[prayer] ?: StreakInfo.NONE

    companion object {
        fun empty(range: DateRange) = StatisticsSnapshot(
            statistics = PeriodStatistics.empty(range),
            fullPrayerStreak = StreakInfo.NONE,
            prayerStreaks = emptyMap(),
            hasAnyHistory = false,
        )
    }
}

class GetStatisticsUseCase(
    private val repository: PrayerRepository,
    private val clock: Clock,
) {
    operator fun invoke(range: DateRange): Flow<StatisticsSnapshot> {
        val normalised = range.normalised()
        val periodStatuses = repository.observeExplicitStatuses(normalised)

        return combine(
            periodStatuses,
            historyStatuses(),
        ) { statuses, history ->
            val today = clock.today()
            val completions = StreakCalculator.completionsFrom(history)
            StatisticsSnapshot(
                statistics = StatisticsCalculator.calculate(normalised, statuses, today),
                fullPrayerStreak = StreakCalculator.fullPrayerStreak(completions, today),
                prayerStreaks = Prayer.ordered.associateWith { prayer ->
                    StreakCalculator.prayerStreak(prayer, completions, today)
                },
                hasAnyHistory = history.isNotEmpty(),
            )
        }
    }

    /** Streak input: every explicit record from the first one ever made up to today. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun historyStatuses(): Flow<Map<LocalDate, Map<Prayer, PrayerStatus>>> =
        repository.observeFirstRecordedDate().flatMapLatest { first ->
            if (first == null) {
                flowOf(emptyMap())
            } else {
                repository.observeExplicitStatuses(DateRange(first, clock.today()))
            }
        }
}
