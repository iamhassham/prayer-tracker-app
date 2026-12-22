package com.salahtracker.domain.statistics

import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatisticsCalculatorTest {

    private val today = LocalDate.of(2026, 9, 30)

    private fun allCompleted(): Map<Prayer, PrayerStatus> =
        Prayer.ordered.associateWith { PrayerStatus.COMPLETED }

    @Test
    fun `single fully completed past day counts five completed`() {
        val date = LocalDate.of(2026, 9, 29)
        val stats = StatisticsCalculator.calculate(
            range = DateRange(date, date),
            explicitStatuses = mapOf(date to allCompleted()),
            today = today,
        )

        assertEquals(5, stats.completed)
        assertEquals(0, stats.missed)
        assertEquals(1, stats.perfectDays)
        assertEquals(0, stats.daysWithMissed)
        assertEquals(5, stats.expected)
        assertEquals(1f, stats.completionRate)
    }

    @Test
    fun `unrecorded past days count as missed`() {
        val range = DateRange(LocalDate.of(2026, 9, 25), LocalDate.of(2026, 9, 29))
        val stats = StatisticsCalculator.calculate(range, emptyMap(), today)

        assertEquals(0, stats.completed)
        assertEquals(25, stats.missed)
        assertEquals(25, stats.expected)
        assertEquals(5, stats.daysWithMissed)
        assertEquals(0f, stats.completionRate)
    }

    @Test
    fun `today's unmarked prayers are pending not missed`() {
        val stats = StatisticsCalculator.calculate(
            range = DateRange(today, today),
            explicitStatuses = mapOf(today to mapOf(Prayer.FAJR to PrayerStatus.COMPLETED)),
            today = today,
        )

        assertEquals(1, stats.completed)
        assertEquals(0, stats.missed)
        assertEquals(4, stats.pending)
        // Pending prayers are excluded, so one of one decided prayer is 100%.
        assertEquals(1f, stats.completionRate)
    }

    @Test
    fun `future days add no expected prayers`() {
        val range = DateRange(today.plusDays(1), today.plusDays(10))
        val stats = StatisticsCalculator.calculate(range, emptyMap(), today)

        assertEquals(0, stats.expected)
        assertEquals(0, stats.elapsedDays)
        assertEquals(50, stats.pending)
        assertNull(stats.completionRate)
        assertFalse(stats.hasData)
    }

    @Test
    fun `range spanning today counts elapsed days only up to today`() {
        val range = DateRange(today.minusDays(2), today.plusDays(2))
        val stats = StatisticsCalculator.calculate(range, emptyMap(), today)

        assertEquals(3, stats.elapsedDays)
        assertEquals(15, stats.expected)
        // Two past days are missed; today plus two future days stay pending.
        assertEquals(10, stats.missed)
        assertEquals(15, stats.pending)
    }

    @Test
    fun `monthly totals use real month length`() {
        val february = DateRange.month(2026, 2)
        assertEquals(28, february.dayCount)

        val stats = StatisticsCalculator.calculate(february, emptyMap(), today)
        assertEquals(28 * 5, stats.expected)
        assertEquals(28 * 5, stats.missed)
    }

    @Test
    fun `leap year February has twenty nine days`() {
        val february = DateRange.month(2028, 2)
        assertEquals(29, february.dayCount)

        val statsToday = LocalDate.of(2028, 3, 15)
        val stats = StatisticsCalculator.calculate(february, emptyMap(), statsToday)
        assertEquals(29 * 5, stats.expected)
    }

    @Test
    fun `yearly range covers every day including leap day`() {
        assertEquals(365, DateRange.year(2026).dayCount)
        assertEquals(366, DateRange.year(2028).dayCount)
    }

    @Test
    fun `partial month range respects boundaries`() {
        val range = DateRange(LocalDate.of(2026, 8, 28), LocalDate.of(2026, 9, 3))
        assertEquals(7, range.dayCount)

        val stats = StatisticsCalculator.calculate(range, emptyMap(), today)
        assertEquals(35, stats.expected)
    }

    @Test
    fun `mixed statuses produce correct completion rate`() {
        val start = LocalDate.of(2026, 9, 20)
        val statuses = (0L until 4L).associate { offset ->
            val date = start.plusDays(offset)
            date to mapOf(
                Prayer.FAJR to PrayerStatus.COMPLETED,
                Prayer.DHUHR to PrayerStatus.COMPLETED,
                Prayer.ASR to PrayerStatus.MISSED,
                Prayer.MAGHRIB to PrayerStatus.COMPLETED,
                Prayer.ISHA to PrayerStatus.COMPLETED,
            )
        }
        val stats = StatisticsCalculator.calculate(
            range = DateRange(start, start.plusDays(3)),
            explicitStatuses = statuses,
            today = today,
        )

        assertEquals(16, stats.completed)
        assertEquals(4, stats.missed)
        assertEquals(0.8f, stats.completionRate)
        assertEquals(0, stats.perfectDays)
        assertEquals(4, stats.daysWithMissed)
        assertEquals(4f, stats.averageCompletedPerDay)
    }

    @Test
    fun `per prayer breakdown isolates each prayer`() {
        val start = LocalDate.of(2026, 9, 20)
        val statuses = (0L until 2L).associate { offset ->
            start.plusDays(offset) to mapOf(
                Prayer.FAJR to PrayerStatus.MISSED,
                Prayer.DHUHR to PrayerStatus.COMPLETED,
            )
        }
        val stats = StatisticsCalculator.calculate(
            range = DateRange(start, start.plusDays(1)),
            explicitStatuses = statuses,
            today = today,
        )

        val fajr = stats.breakdownFor(Prayer.FAJR)
        assertEquals(0, fajr.completed)
        assertEquals(2, fajr.missed)
        assertEquals(0f, fajr.completionRate)

        val dhuhr = stats.breakdownFor(Prayer.DHUHR)
        assertEquals(2, dhuhr.completed)
        assertEquals(0, dhuhr.missed)
        assertEquals(1f, dhuhr.completionRate)

        // Unrecorded prayers on past days still count as missed.
        assertEquals(2, stats.breakdownFor(Prayer.ISHA).missed)
    }

    @Test
    fun `empty range returns empty statistics without throwing`() {
        val reversed = DateRange(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 9, 1))
        assertTrue(reversed.isEmpty)

        val stats = StatisticsCalculator.calculate(reversed, emptyMap(), today)
        assertEquals(0, stats.expected)
        assertEquals(0, stats.completed)
        assertNull(stats.completionRate)
        assertNull(stats.averageCompletedPerDay)
        assertFalse(stats.hasData)
    }

    @Test
    fun `reversed range normalises to a valid range`() {
        val reversed = DateRange(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 9, 1))
        val normalised = reversed.normalised()

        assertEquals(LocalDate.of(2026, 9, 1), normalised.start)
        assertEquals(LocalDate.of(2026, 9, 30), normalised.end)
        assertEquals(30, normalised.dayCount)
    }

    @Test
    fun `no recorded data over a future-only range reports no percentage`() {
        val stats = StatisticsCalculator.calculate(
            range = DateRange(today.plusDays(1), today.plusDays(1)),
            explicitStatuses = emptyMap(),
            today = today,
        )
        assertNull(stats.completionRate)
    }

    @Test
    fun `explicit missed today is counted as missed`() {
        val stats = StatisticsCalculator.calculate(
            range = DateRange(today, today),
            explicitStatuses = mapOf(today to mapOf(Prayer.FAJR to PrayerStatus.MISSED)),
            today = today,
        )

        assertEquals(1, stats.missed)
        assertEquals(4, stats.pending)
        assertEquals(1, stats.daysWithMissed)
    }

    @Test
    fun `year boundary range spans both years correctly`() {
        val range = DateRange(LocalDate.of(2025, 12, 30), LocalDate.of(2026, 1, 2))
        assertEquals(4, range.dayCount)

        val stats = StatisticsCalculator.calculate(range, emptyMap(), today)
        assertEquals(20, stats.expected)
        assertEquals(20, stats.missed)
    }
}
