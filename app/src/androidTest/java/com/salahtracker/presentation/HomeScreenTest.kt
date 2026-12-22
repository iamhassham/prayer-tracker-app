package com.salahtracker.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.salahtracker.domain.model.DayRecord
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.model.StreakInfo
import com.salahtracker.presentation.home.HomeScreen
import com.salahtracker.presentation.home.HomeUiState
import com.salahtracker.ui.theme.SalahTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Exercises the checklist against a stateful host, which is the part of the home
 * screen a user actually touches: tap to complete, tap again to undo, and the
 * progress text staying in sync.
 */
@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 9, 30)

    private fun stateWith(statuses: Map<Prayer, PrayerStatus>) = HomeUiState(
        selectedDate = today,
        today = today,
        day = DayRecord(today, Prayer.ordered.associateWith { statuses[it] ?: PrayerStatus.PENDING }),
        fullPrayerStreak = StreakInfo(current = 3, best = 7),
        insights = emptyList(),
        hasAnyHistory = true,
        isLoading = false,
    )

    /**
     * Hosts [HomeScreen] with real state so taps produce actual status changes,
     * mirroring how the ViewModel drives it. The returned accessor exposes the
     * resulting statuses to assertions.
     */
    private fun setUpToggleHost(): () -> Map<Prayer, PrayerStatus> {
        val statusState = mutableStateOf(mapOf<Prayer, PrayerStatus>())

        composeRule.setContent {
            var current by statusState

            SalahTheme {
                HomeScreen(
                    state = stateWith(current),
                    onToggle = { prayer ->
                        current = current + (
                            prayer to if (current[prayer] == PrayerStatus.COMPLETED) {
                                PrayerStatus.PENDING
                            } else {
                                PrayerStatus.COMPLETED
                            }
                            )
                    },
                    onSetStatus = { prayer, status -> current = current + (prayer to status) },
                    onShiftDay = {},
                    onGoToToday = {},
                    onMarkAllCompleted = {
                        current = Prayer.ordered.associateWith { PrayerStatus.COMPLETED }
                    },
                )
            }
        }

        return { statusState.value }
    }

    @Test
    fun everyPrayerIsListed() {
        composeRule.setContent {
            SalahTheme { HomeScreenStatic(stateWith(emptyMap())) }
        }

        listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { name ->
            composeRule.onNodeWithText(name).assertIsDisplayed()
        }
    }

    @Test
    fun progressStartsAtZeroOfFive() {
        composeRule.setContent {
            SalahTheme { HomeScreenStatic(stateWith(emptyMap())) }
        }

        composeRule.onNodeWithText("0 / 5").assertIsDisplayed()
    }

    @Test
    fun tappingAPrayerMarksItCompleted() {
        val statuses = setUpToggleHost()

        composeRule.onNodeWithText("Fajr").performClick()
        composeRule.waitForIdle()

        assertEquals(PrayerStatus.COMPLETED, statuses()[Prayer.FAJR])
        composeRule.onNodeWithText("1 / 5").assertIsDisplayed()
    }

    @Test
    fun tappingACompletedPrayerUndoesIt() {
        val statuses = setUpToggleHost()

        composeRule.onNodeWithText("Dhuhr").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Dhuhr").performClick()
        composeRule.waitForIdle()

        assertEquals(PrayerStatus.PENDING, statuses()[Prayer.DHUHR])
        composeRule.onNodeWithText("0 / 5").assertIsDisplayed()
    }

    @Test
    fun markAllCompletesEveryPrayer() {
        val statuses = setUpToggleHost()

        composeRule.onNodeWithText("Mark all completed").performClick()
        composeRule.waitForIdle()

        assertEquals(Prayer.COUNT, statuses().count { it.value == PrayerStatus.COMPLETED })
        composeRule.onNodeWithText("5 / 5").assertIsDisplayed()
    }

    @Test
    fun completedPrayerShowsATextLabelNotJustColour() {
        val statuses = setUpToggleHost()

        composeRule.onNodeWithText("Asr").performClick()
        composeRule.waitForIdle()

        assertEquals(PrayerStatus.COMPLETED, statuses()[Prayer.ASR])
        composeRule.onNodeWithText("Completed").assertIsDisplayed()
    }

    @androidx.compose.runtime.Composable
    private fun HomeScreenStatic(state: HomeUiState) {
        HomeScreen(
            state = state,
            onToggle = {},
            onSetStatus = { _, _ -> },
            onShiftDay = {},
            onGoToToday = {},
            onMarkAllCompleted = {},
        )
    }
}
