package com.salahtracker.domain.usecase

import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.DayRecord
import com.salahtracker.domain.repository.PrayerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

/** Resolved records for one month, keyed by date for O(1) lookup while drawing the grid. */
data class MonthOverview(
    val yearMonth: YearMonth,
    val days: Map<LocalDate, DayRecord>,
)

class GetMonthOverviewUseCase(private val repository: PrayerRepository) {
    operator fun invoke(yearMonth: YearMonth): Flow<MonthOverview> {
        val range = DateRange(yearMonth.atDay(1), yearMonth.atEndOfMonth())
        return repository.observeRange(range).map { days ->
            MonthOverview(yearMonth, days.associateBy { it.date })
        }
    }
}
