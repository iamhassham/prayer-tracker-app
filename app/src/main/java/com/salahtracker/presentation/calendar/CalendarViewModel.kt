package com.salahtracker.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.DayRecord
import com.salahtracker.domain.model.PeriodStatistics
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.domain.statistics.StatisticsCalculator
import com.salahtracker.domain.usecase.GetMonthOverviewUseCase
import com.salahtracker.utils.Clock
import com.salahtracker.utils.EpochDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val visibleMonth: YearMonth = YearMonth.of(2000, 1),
    val selectedDate: LocalDate = EpochDate,
    val today: LocalDate = EpochDate,
    val days: Map<LocalDate, DayRecord> = emptyMap(),
    val monthStatistics: PeriodStatistics? = null,
) {
    val selectedDay: DayRecord
        get() = days[selectedDate] ?: DayRecord.empty(selectedDate)
}

/**
 * Backs the calendar. Only the visible month is queried, so scrolling years of
 * history never loads more than 31 days of records at a time.
 */
class CalendarViewModel(
    private val repository: PrayerRepository,
    getMonthOverview: GetMonthOverviewUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val visibleMonth = MutableStateFlow(YearMonth.from(clock.today()))
    private val selectedDate = MutableStateFlow(clock.today())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val overview = visibleMonth.flatMapLatest { getMonthOverview(it) }

    val uiState: StateFlow<CalendarUiState> = combine(
        visibleMonth,
        selectedDate,
        overview,
    ) { month, selected, monthOverview ->
        val range = DateRange(month.atDay(1), month.atEndOfMonth())
        CalendarUiState(
            visibleMonth = month,
            selectedDate = selected,
            today = clock.today(),
            days = monthOverview.days,
            monthStatistics = StatisticsCalculator.fromDayRecords(
                range = range,
                days = monthOverview.days.values,
                today = clock.today(),
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = CalendarUiState(
            visibleMonth = YearMonth.from(clock.today()),
            selectedDate = clock.today(),
            today = clock.today(),
        ),
    )

    fun showMonth(month: YearMonth) {
        visibleMonth.value = month
    }

    fun shiftMonth(months: Long) {
        visibleMonth.value = visibleMonth.value.plusMonths(months)
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        if (YearMonth.from(date) != visibleMonth.value) {
            visibleMonth.value = YearMonth.from(date)
        }
    }

    fun goToToday() {
        selectDate(clock.today())
    }

    fun togglePrayer(prayer: Prayer) {
        viewModelScope.launch { repository.toggleCompleted(selectedDate.value, prayer) }
    }

    fun setStatus(prayer: Prayer, status: PrayerStatus) {
        viewModelScope.launch { repository.setStatus(selectedDate.value, prayer, status) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
