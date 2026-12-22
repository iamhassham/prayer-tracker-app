package com.salahtracker.domain.insight

import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LocalInsightEngineTest {

    private val engine = LocalInsightEngine()
    private val today = LocalDate.of(2026, 9, 30)

    private fun input(
        statuses: Map<LocalDate, Map<Prayer, PrayerStatus>>,
        streak: Int = 0,
        windowDays: Int = 30,
        firstRecorded: LocalDate? = statuses.keys.minOrNull(),
    ) = InsightInput(
        today = today,
        windowDays = windowDays,
        statuses = statuses,
        fullPrayerStreak = streak,
        firstRecordedDate = firstRecorded,
    )

    /** Builds `days` consecutive past days where the listed prayers are completed. */
    private fun history(
        days: Int,
        completed: Set<Prayer>,
        endingDaysAgo: Long = 1,
    ): Map<LocalDate, Map<Prayer, PrayerStatus>> = (0 until days).associate { offset ->
        val date = today.minusDays(endingDaysAgo + offset)
        date to Prayer.ordered.associateWith { prayer ->
            if (prayer in completed) PrayerStatus.COMPLETED else PrayerStatus.MISSED
        }
    }

    @Test
    fun `empty history reports not enough data rather than throwing`() {
        assertEquals(listOf(Insight.NotEnoughData), engine.generate(input(emptyMap())))
    }

    @Test
    fun `a couple of recorded prayers is not enough to draw conclusions`() {
        val statuses = mapOf(
            today.minusDays(1) to mapOf(Prayer.FAJR to PrayerStatus.COMPLETED),
            today to mapOf(Prayer.DHUHR to PrayerStatus.COMPLETED),
        )
        assertEquals(listOf(Insight.NotEnoughData), engine.generate(input(statuses)))
    }

    @Test
    fun `analysis never reaches back before the first recorded day`() {
        // Twenty recorded days where Maghrib was always completed. The ten earlier
        // days of the nominal 30-day window predate any tracking and must be ignored.
        val statuses = (0 until 20).associate { offset ->
            val date = today.minusDays(1L + offset)
            date to mapOf(
                Prayer.FAJR to if (offset % 4 == 0) {
                    PrayerStatus.COMPLETED
                } else {
                    PrayerStatus.MISSED
                },
                Prayer.MAGHRIB to PrayerStatus.COMPLETED,
            )
        }
        val insights = engine.generate(input(statuses))

        val strongest = insights.filterIsInstance<Insight.StrongestPrayer>().single()
        assertEquals(Prayer.MAGHRIB, strongest.prayer)
        assertEquals(100, strongest.completionPercent)
    }

    @Test
    fun `consistently missed prayer surfaces as the weakest`() {
        val statuses = history(days = 20, completed = Prayer.ordered.toSet() - Prayer.FAJR)
        val insights = engine.generate(input(statuses))

        val weakest = insights.filterIsInstance<Insight.WeakestPrayer>().single()
        assertEquals(Prayer.FAJR, weakest.prayer)
        assertEquals(0, weakest.completionPercent)
        // The window reports the days actually analysed, not the nominal 30.
        assertEquals(21, weakest.windowDays)
    }

    @Test
    fun `perfect days are counted within the analysed window`() {
        val statuses = history(days = 7, completed = Prayer.ordered.toSet())
        val insights = engine.generate(input(statuses))

        val perfect = insights.filterIsInstance<Insight.PerfectDays>().single()
        assertEquals(7, perfect.days)
        // Seven recorded days plus today, which is still in progress.
        assertEquals(8, perfect.outOf)
    }

    @Test
    fun `active streak is surfaced`() {
        val statuses = history(days = 12, completed = Prayer.ordered.toSet())
        val insights = engine.generate(input(statuses, streak = 6))

        assertEquals(6, insights.filterIsInstance<Insight.ActiveStreak>().single().days)
    }

    @Test
    fun `improvement against the previous window is reported as a positive trend`() {
        // Previous 30 days: nothing completed. Recent 30 days: everything completed.
        val recent = history(days = 30, completed = Prayer.ordered.toSet(), endingDaysAgo = 0)
        val previous = history(days = 30, completed = emptySet(), endingDaysAgo = 30)
        val insights = engine.generate(input(recent + previous))

        val trend = insights.filterIsInstance<Insight.Trend>().single()
        assertTrue(
            "expected a positive trend, was ${trend.deltaPercentPoints}",
            trend.deltaPercentPoints > 0,
        )
        assertEquals(InsightTone.POSITIVE, trend.tone)
    }

    @Test
    fun `decline against the previous window is reported as attention`() {
        val recent = history(days = 30, completed = emptySet(), endingDaysAgo = 0)
        val previous = history(days = 30, completed = Prayer.ordered.toSet(), endingDaysAgo = 30)
        val insights = engine.generate(input(recent + previous))

        val trend = insights.filterIsInstance<Insight.Trend>().single()
        assertTrue(trend.deltaPercentPoints < 0)
        assertEquals(InsightTone.ATTENTION, trend.tone)
    }

    @Test
    fun `no trend is reported when the previous window predates any tracking`() {
        val statuses = history(days = 15, completed = setOf(Prayer.FAJR, Prayer.DHUHR))
        val insights = engine.generate(input(statuses))

        assertTrue(insights.filterIsInstance<Insight.Trend>().isEmpty())
    }

    @Test
    fun `engine never returns more than four insights`() {
        val recent = history(days = 30, completed = setOf(Prayer.DHUHR, Prayer.MAGHRIB))
        val previous = history(days = 30, completed = emptySet(), endingDaysAgo = 31)
        val insights = engine.generate(input(recent + previous, streak = 3))

        assertTrue(insights.size <= 4)
    }

    @Test
    fun `generation is deterministic for the same input`() {
        val statuses = history(days = 25, completed = setOf(Prayer.FAJR, Prayer.ISHA))
        val first = engine.generate(input(statuses, streak = 2))
        val second = engine.generate(input(statuses, streak = 2))

        assertEquals(first, second)
    }
}
