package com.salahtracker.presentation.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.usecase.GetStatisticsUseCase
import com.salahtracker.domain.usecase.StatisticsSnapshot
import com.salahtracker.utils.Clock
import com.salahtracker.utils.EpochDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

/** Which preset drives the range selector. */
enum class PeriodMode { MONTH, YEAR, CUSTOM }

/**
 * The selected period.
 *
 * [MONTH] and [YEAR] are derived from an anchor date so the user can page through
 * them; [CUSTOM] carries an explicit range. Keeping the anchor rather than a
 * materialised range is what makes month lengths and leap years automatic.
 */
data class PeriodSelection(
    val mode: PeriodMode = PeriodMode.MONTH,
    val anchor: LocalDate = EpochDate,
    val customRange: DateRange = DateRange(EpochDate, EpochDate),
) {
    fun toRange(): DateRange = when (mode) {
        PeriodMode.MONTH -> DateRange(
            YearMonth.from(anchor).atDay(1),
            YearMonth.from(anchor).atEndOfMonth(),
        )

        PeriodMode.YEAR -> DateRange.year(anchor.year)
        PeriodMode.CUSTOM -> customRange.normalised()
    }

    fun shifted(steps: Long): PeriodSelection = when (mode) {
        PeriodMode.MONTH -> copy(anchor = anchor.plusMonths(steps))
        PeriodMode.YEAR -> copy(anchor = anchor.plusYears(steps))
        PeriodMode.CUSTOM -> this
    }
}

data class StatisticsUiState(
    val selection: PeriodSelection = PeriodSelection(),
    val prayerFilter: Prayer? = null,
    val snapshot: StatisticsSnapshot = StatisticsSnapshot.empty(
        DateRange(EpochDate, EpochDate),
    ),
    val dailyCompletion: List<DailyCompletion> = emptyList(),
    val isLoading: Boolean = true,
) {
    val range: DateRange get() = selection.toRange()
    val hasData: Boolean get() = snapshot.statistics.hasData
    val canPage: Boolean get() = selection.mode != PeriodMode.CUSTOM
}

/** One bar of the daily chart. */
data class DailyCompletion(val date: LocalDate, val completed: Int, val missed: Int)

class StatisticsViewModel(
    private val getStatistics: GetStatisticsUseCase,
    private val repository: com.salahtracker.domain.repository.PrayerRepository,
    private val clock: Clock,
) : ViewModel() {

    private val selection = MutableStateFlow(
        PeriodSelection(
            mode = PeriodMode.MONTH,
            anchor = clock.today(),
            customRange = DateRange(clock.today().withDayOfMonth(1), clock.today()),
        ),
    )
    private val prayerFilter = MutableStateFlow<Prayer?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val snapshots = selection.flatMapLatest { getStatistics(it.toRange()) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dailySeries = selection.flatMapLatest { current ->
        repository.observeRange(current.toRange())
    }

    val uiState: StateFlow<StatisticsUiState> = combine(
        selection,
        prayerFilter,
        snapshots,
        dailySeries,
    ) { currentSelection, filter, snapshot, days ->
        StatisticsUiState(
            selection = currentSelection,
            prayerFilter = filter,
            snapshot = snapshot,
            dailyCompletion = days.map { day ->
                DailyCompletion(day.date, day.completedCount, day.missedCount)
            },
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = StatisticsUiState(selection = selection.value),
    )

    fun setMode(mode: PeriodMode) {
        selection.value = selection.value.copy(mode = mode)
    }

    fun page(steps: Long) {
        selection.value = selection.value.shifted(steps)
    }

    fun setCustomRange(start: LocalDate, end: LocalDate) {
        selection.value = selection.value.copy(
            mode = PeriodMode.CUSTOM,
            customRange = DateRange(start, end).normalised(),
        )
    }

    fun setPrayerFilter(prayer: Prayer?) {
        prayerFilter.value = prayer
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
