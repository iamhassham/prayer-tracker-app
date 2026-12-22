package com.salahtracker.domain.model

import java.time.LocalDate

/** Inclusive date range used by every statistics query. */
data class DateRange(val start: LocalDate, val end: LocalDate) {

    /** True when the range is invalid (start after end). */
    val isEmpty: Boolean get() = start.isAfter(end)

    val dayCount: Int
        get() = if (isEmpty) 0 else (end.toEpochDay() - start.toEpochDay() + 1).toInt()

    fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)

    /** Returns a normalised range, swapping the bounds if the user picked them backwards. */
    fun normalised(): DateRange = if (isEmpty) DateRange(end, start) else this

    fun dates(): List<LocalDate> {
        if (isEmpty) return emptyList()
        return (0 until dayCount).map { start.plusDays(it.toLong()) }
    }

    companion object {
        fun month(year: Int, month: Int): DateRange {
            val start = LocalDate.of(year, month, 1)
            return DateRange(start, start.withDayOfMonth(start.lengthOfMonth()))
        }

        fun year(year: Int): DateRange =
            DateRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))

        fun lastDays(count: Int, endingOn: LocalDate): DateRange =
            DateRange(endingOn.minusDays((count - 1).toLong()), endingOn)
    }
}

/** Counts for a single prayer over a range. */
data class PrayerBreakdown(
    val prayer: Prayer,
    val completed: Int,
    val missed: Int,
    val pending: Int,
) {
    /** Prayers whose outcome is already decided. */
    val tracked: Int get() = completed + missed

    /** Completion rate as a fraction 0f..1f, or null when nothing is trackable yet. */
    val completionRate: Float? get() = if (tracked == 0) null else completed.toFloat() / tracked
}

/**
 * Aggregated statistics for a date range.
 *
 * Terminology:
 *  - [expected]  : 5 x number of elapsed days in the range (today counts, future days do not).
 *  - [completed] : prayers explicitly marked completed.
 *  - [missed]    : prayers explicitly marked missed + unmarked prayers on past days.
 *  - [pending]   : prayers that are still undecided (today's unmarked + future days).
 *  - [completionRate] : completed / (completed + missed) — pending prayers are excluded so
 *    that an in-progress day never drags the percentage down.
 */
data class PeriodStatistics(
    val range: DateRange,
    val expected: Int,
    val completed: Int,
    val missed: Int,
    val pending: Int,
    val perfectDays: Int,
    val daysWithMissed: Int,
    val elapsedDays: Int,
    val perPrayer: List<PrayerBreakdown>,
) {
    val tracked: Int get() = completed + missed

    val completionRate: Float? get() = if (tracked == 0) null else completed.toFloat() / tracked

    val averageCompletedPerDay: Float?
        get() = if (elapsedDays == 0) null else completed.toFloat() / elapsedDays

    val hasData: Boolean get() = completed > 0 || missed > 0

    fun breakdownFor(prayer: Prayer): PrayerBreakdown =
        perPrayer.firstOrNull { it.prayer == prayer }
            ?: PrayerBreakdown(prayer, completed = 0, missed = 0, pending = 0)

    companion object {
        fun empty(range: DateRange): PeriodStatistics = PeriodStatistics(
            range = range,
            expected = 0,
            completed = 0,
            missed = 0,
            pending = 0,
            perfectDays = 0,
            daysWithMissed = 0,
            elapsedDays = 0,
            perPrayer = Prayer.ordered.map { PrayerBreakdown(it, 0, 0, 0) },
        )
    }
}

/** Current and best streak lengths, in days. */
data class StreakInfo(val current: Int, val best: Int) {
    companion object {
        val NONE = StreakInfo(current = 0, best = 0)
    }
}
