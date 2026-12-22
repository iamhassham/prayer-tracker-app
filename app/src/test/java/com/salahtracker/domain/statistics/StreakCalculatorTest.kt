package com.salahtracker.domain.statistics

import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private val today = LocalDate.of(2026, 9, 30)

    private fun allFive(): Set<Prayer> = Prayer.ordered.toSet()

    private fun completions(vararg dates: LocalDate): Map<LocalDate, Set<Prayer>> =
        dates.associateWith { allFive() }

    @Test
    fun `no history means no streak`() {
        val streak = StreakCalculator.fullPrayerStreak(emptyMap(), today)
        assertEquals(0, streak.current)
        assertEquals(0, streak.best)
    }

    @Test
    fun `single completed day today is a one day streak`() {
        val streak = StreakCalculator.fullPrayerStreak(completions(today), today)
        assertEquals(1, streak.current)
        assertEquals(1, streak.best)
    }

    @Test
    fun `consecutive days ending today accumulate`() {
        val dates = (0L until 5L).map { today.minusDays(it) }.toTypedArray()
        val streak = StreakCalculator.fullPrayerStreak(completions(*dates), today)

        assertEquals(5, streak.current)
        assertEquals(5, streak.best)
    }

    @Test
    fun `incomplete today does not break the streak`() {
        // Completed through yesterday, today not finished yet.
        val dates = (1L..4L).map { today.minusDays(it) }.toTypedArray()
        val streak = StreakCalculator.fullPrayerStreak(completions(*dates), today)

        assertEquals(4, streak.current)
        assertEquals(4, streak.best)
    }

    @Test
    fun `a gap before yesterday breaks the current streak`() {
        // Completed up to three days ago, nothing since: the streak is over.
        val dates = (3L..6L).map { today.minusDays(it) }.toTypedArray()
        val streak = StreakCalculator.fullPrayerStreak(completions(*dates), today)

        assertEquals(0, streak.current)
        assertEquals(4, streak.best)
    }

    @Test
    fun `best streak is the longest historical run`() {
        val longRun = (20L..29L).map { today.minusDays(it) }
        val shortRun = (1L..3L).map { today.minusDays(it) }
        val streak = StreakCalculator.fullPrayerStreak(
            completions(*(longRun + shortRun).toTypedArray()),
            today,
        )

        assertEquals(3, streak.current)
        assertEquals(10, streak.best)
    }

    @Test
    fun `partial days do not count towards the full prayer streak`() {
        val partial = mapOf(
            today.minusDays(1) to setOf(Prayer.FAJR, Prayer.DHUHR),
            today.minusDays(2) to allFive(),
        )
        val streak = StreakCalculator.fullPrayerStreak(partial, today)

        assertEquals(0, streak.current)
        assertEquals(1, streak.best)
    }

    @Test
    fun `per prayer streak ignores other prayers`() {
        val completions = (1L..6L).associate { offset ->
            today.minusDays(offset) to setOf(Prayer.FAJR)
        }
        val fajr = StreakCalculator.prayerStreak(Prayer.FAJR, completions, today)
        val isha = StreakCalculator.prayerStreak(Prayer.ISHA, completions, today)

        assertEquals(6, fajr.current)
        assertEquals(6, fajr.best)
        assertEquals(0, isha.current)
        assertEquals(0, isha.best)
    }

    @Test
    fun `streak spans month and year boundaries`() {
        val newYear = LocalDate.of(2026, 1, 2)
        val dates = (0L until 5L).map { newYear.minusDays(it) }.toTypedArray()
        val streak = StreakCalculator.fullPrayerStreak(completions(*dates), newYear)

        assertEquals(5, streak.current)
        assertEquals(5, streak.best)
    }

    @Test
    fun `streak spans a leap day`() {
        val march1 = LocalDate.of(2028, 3, 1)
        val dates = arrayOf(
            march1,
            LocalDate.of(2028, 2, 29),
            LocalDate.of(2028, 2, 28),
        )
        val streak = StreakCalculator.fullPrayerStreak(completions(*dates), march1)

        assertEquals(3, streak.current)
    }

    @Test
    fun `completionsFrom keeps only completed prayers`() {
        val statuses = mapOf(
            today to mapOf(
                Prayer.FAJR to PrayerStatus.COMPLETED,
                Prayer.DHUHR to PrayerStatus.MISSED,
            ),
            today.minusDays(1) to mapOf(Prayer.ASR to PrayerStatus.MISSED),
        )
        val completions = StreakCalculator.completionsFrom(statuses)

        assertEquals(setOf(Prayer.FAJR), completions[today])
        // A day with nothing completed is dropped entirely.
        assertEquals(null, completions[today.minusDays(1)])
    }

    @Test
    fun `best streak is never smaller than the current streak`() {
        val dates = (0L until 3L).map { today.minusDays(it) }.toTypedArray()
        val streak = StreakCalculator.fullPrayerStreak(completions(*dates), today)

        assertEquals(streak.current, streak.best)
    }
}
