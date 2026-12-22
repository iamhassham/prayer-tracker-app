package com.salahtracker.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salahtracker.domain.insight.Insight
import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.DayRecord
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.model.StreakInfo
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.domain.usecase.GenerateInsightsUseCase
import com.salahtracker.domain.usecase.GetStatisticsUseCase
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

data class HomeUiState(
    val selectedDate: LocalDate = EpochDate,
    val today: LocalDate = EpochDate,
    val day: DayRecord = DayRecord.empty(EpochDate),
    val fullPrayerStreak: StreakInfo = StreakInfo.NONE,
    val insights: List<Insight> = emptyList(),
    val hasAnyHistory: Boolean = false,
    val isLoading: Boolean = true,
) {
    val isToday: Boolean get() = selectedDate == today
    val isFuture: Boolean get() = selectedDate.isAfter(today)
    val completedCount: Int get() = day.completedCount
    val missedCount: Int get() = day.missedCount
    val remainingCount: Int get() = day.pendingCount
}

/**
 * Drives the home screen: the selected day's checklist, the current streak and
 * Smart Insights. Date selection is state, so navigating to a previous day simply
 * re-subscribes the day flow rather than reloading the screen.
 */
class HomeViewModel(
    private val repository: PrayerRepository,
    private val getStatistics: GetStatisticsUseCase,
    generateInsights: GenerateInsightsUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(clock.today())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dayRecord = selectedDate.flatMapLatest { repository.observeDay(it) }

    // Re-derived from the selected date so the streak is recomputed against the
    // current day even if the app stays open across midnight.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val statistics = selectedDate.flatMapLatest {
        getStatistics(DateRange(clock.today(), clock.today()))
    }

    val uiState: StateFlow<HomeUiState> = combine(
        selectedDate,
        dayRecord,
        statistics,
        generateInsights(),
    ) { date, day, stats, insights ->
        HomeUiState(
            selectedDate = date,
            today = clock.today(),
            day = day,
            fullPrayerStreak = stats.fullPrayerStreak,
            insights = insights,
            hasAnyHistory = stats.hasAnyHistory || day.hasAnyRecord,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = HomeUiState(
            selectedDate = clock.today(),
            today = clock.today(),
            day = DayRecord.empty(clock.today()),
        ),
    )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun goToToday() {
        selectedDate.value = clock.today()
    }

    fun shiftDay(days: Long) {
        selectedDate.value = selectedDate.value.plusDays(days)
    }

    fun togglePrayer(prayer: Prayer) {
        viewModelScope.launch {
            repository.toggleCompleted(selectedDate.value, prayer)
        }
    }

    fun setStatus(prayer: Prayer, status: PrayerStatus) {
        viewModelScope.launch {
            repository.setStatus(selectedDate.value, prayer, status)
        }
    }

    fun markAllCompleted() {
        viewModelScope.launch {
            repository.markDayCompleted(selectedDate.value)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
