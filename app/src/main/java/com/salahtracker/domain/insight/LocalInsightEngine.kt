package com.salahtracker.domain.insight

import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.statistics.StatisticsCalculator
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Deterministic, fully offline insight generation.
 *
 * Everything below is ordinary arithmetic over the local database: completion
 * rates per prayer, perfect-day counts, and a comparison against the previous
 * window of equal length. No network call, no API key, no model weights — which
 * is why Smart Insights keep working in airplane mode and cost nothing to run.
 *
 * Two guards keep the output honest:
 *  - analysis starts no earlier than the user's first recorded day, so days from
 *    before they started tracking are never held against them;
 *  - a minimum number of explicitly recorded prayers is required, so the app says
 *    "keep logging" instead of inventing conclusions from two data points.
 *
 * At most [MAX_INSIGHTS] insights are returned, most actionable first.
 */
class LocalInsightEngine : InsightEngine {

    override fun generate(input: InsightInput): List<Insight> {
        val firstRecorded = input.firstRecordedDate ?: return listOf(Insight.NotEnoughData)
        if (input.explicitRecordCount() < MIN_EXPLICIT_RECORDS) {
            return listOf(Insight.NotEnoughData)
        }

        val preferredWindow = input.windowDays.coerceAtLeast(1)
        val windowStart = maxOf(
            input.today.minusDays((preferredWindow - 1).toLong()),
            firstRecorded,
        )
        val currentRange = DateRange(windowStart, input.today)
        val analysedDays = currentRange.dayCount
        val stats = StatisticsCalculator.calculate(currentRange, input.statuses, input.today)

        if (stats.tracked < MIN_TRACKED_PRAYERS) return listOf(Insight.NotEnoughData)

        val insights = mutableListOf<Insight>()

        val ranked = stats.perPrayer
            .filter { it.tracked >= MIN_TRACKED_PER_PRAYER }
            .mapNotNull { breakdown -> breakdown.completionRate?.let { breakdown to it } }
            .sortedBy { it.second }

        val weakest = ranked.firstOrNull()
        if (weakest != null && weakest.second < WEAK_THRESHOLD) {
            insights += Insight.WeakestPrayer(
                prayer = weakest.first.prayer,
                completionPercent = weakest.second.toPercent(),
                windowDays = analysedDays,
            )
        }

        if (input.fullPrayerStreak > 0) {
            insights += Insight.ActiveStreak(input.fullPrayerStreak)
        }

        trendInsight(input, currentRange, firstRecorded, stats.completionRate)?.let { insights += it }

        insights += Insight.PerfectDays(days = stats.perfectDays, outOf = analysedDays)

        val strongest = ranked.lastOrNull()
        if (strongest != null &&
            strongest.second >= STRONG_THRESHOLD &&
            strongest.first.prayer != weakest?.first?.prayer
        ) {
            insights += Insight.StrongestPrayer(
                prayer = strongest.first.prayer,
                completionPercent = strongest.second.toPercent(),
            )
        }

        return insights.take(MAX_INSIGHTS).ifEmpty { listOf(Insight.NotEnoughData) }
    }

    /**
     * Compares the current window with the equally long window before it.
     *
     * Skipped unless the previous window is mostly covered by real history —
     * otherwise a user who started tracking recently would see a meaningless
     * "improved by 100 points".
     */
    private fun trendInsight(
        input: InsightInput,
        currentRange: DateRange,
        firstRecorded: LocalDate,
        currentRate: Float?,
    ): Insight.Trend? {
        if (currentRate == null) return null

        val length = currentRange.dayCount.toLong()
        val previousRange = DateRange(
            start = currentRange.start.minusDays(length),
            end = currentRange.start.minusDays(1),
        )
        if (previousRange.isEmpty) return null
        if (firstRecorded.isAfter(previousRange.start)) return null

        val previous = StatisticsCalculator.calculate(previousRange, input.statuses, input.today)
        val previousRate = previous.completionRate ?: return null
        if (previous.tracked < MIN_TRACKED_PRAYERS) return null

        val delta = (currentRate - previousRate).toPercent()
        return if (delta == 0) null else Insight.Trend(delta, currentRange.dayCount)
    }

    private fun InsightInput.explicitRecordCount(): Int =
        statuses.values.sumOf { day -> day.values.count(PrayerStatus::isExplicit) }

    private fun Float.toPercent(): Int = (this * 100).roundToInt()

    private companion object {
        const val MAX_INSIGHTS = 4

        /** Below these thresholds the numbers are noise, not insight. */
        const val MIN_EXPLICIT_RECORDS = 10
        const val MIN_TRACKED_PRAYERS = 10
        const val MIN_TRACKED_PER_PRAYER = 3

        const val WEAK_THRESHOLD = 0.9f
        const val STRONG_THRESHOLD = 0.6f
    }
}

/** Default analysis window for Smart Insights. */
const val DEFAULT_INSIGHT_WINDOW_DAYS: Int = 30
