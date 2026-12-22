package com.salahtracker.domain.statistics

import com.salahtracker.domain.model.DayRecord
import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.PeriodStatistics
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerBreakdown
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.model.PrayerStatusResolver
import java.time.LocalDate

/**
 * Pure aggregation of resolved day records into [PeriodStatistics].
 *
 * Deliberately has no Android or Room dependency so the whole statistics surface
 * is unit-testable on the JVM. Callers pass the explicit records they already
 * loaded for the range; the calculator fills the gaps using
 * [PrayerStatusResolver], which is what makes partial months, leap years and
 * in-progress days behave correctly without special cases.
 */
object StatisticsCalculator {

    /**
     * @param range inclusive range to aggregate. Ranges whose start is after the
     *   end are treated as empty rather than throwing.
     * @param explicitStatuses statuses the user actually recorded, keyed by date.
     * @param today the device's current local date, used to distinguish missed
     *   from pending.
     */
    fun calculate(
        range: DateRange,
        explicitStatuses: Map<LocalDate, Map<Prayer, PrayerStatus>>,
        today: LocalDate,
    ): PeriodStatistics {
        if (range.isEmpty) return PeriodStatistics.empty(range)

        var completed = 0
        var missed = 0
        var pending = 0
        var perfectDays = 0
        var daysWithMissed = 0
        var elapsedDays = 0

        val perPrayerCompleted = IntArray(Prayer.COUNT)
        val perPrayerMissed = IntArray(Prayer.COUNT)
        val perPrayerPending = IntArray(Prayer.COUNT)

        var date = range.start
        while (!date.isAfter(range.end)) {
            val hasElapsed = !date.isAfter(today)
            if (hasElapsed) elapsedDays++

            var dayCompleted = 0
            var dayMissed = 0
            val stored = explicitStatuses[date]

            for (prayer in Prayer.ordered) {
                when (PrayerStatusResolver.resolve(date, today, stored?.get(prayer))) {
                    PrayerStatus.COMPLETED -> {
                        completed++
                        dayCompleted++
                        perPrayerCompleted[prayer.order]++
                    }

                    PrayerStatus.MISSED -> {
                        missed++
                        dayMissed++
                        perPrayerMissed[prayer.order]++
                    }

                    PrayerStatus.PENDING -> {
                        pending++
                        perPrayerPending[prayer.order]++
                    }
                }
            }

            if (dayCompleted == Prayer.COUNT) perfectDays++
            if (dayMissed > 0) daysWithMissed++

            date = date.plusDays(1)
        }

        return PeriodStatistics(
            range = range,
            expected = elapsedDays * Prayer.COUNT,
            completed = completed,
            missed = missed,
            pending = pending,
            perfectDays = perfectDays,
            daysWithMissed = daysWithMissed,
            elapsedDays = elapsedDays,
            perPrayer = Prayer.ordered.map { prayer ->
                PrayerBreakdown(
                    prayer = prayer,
                    completed = perPrayerCompleted[prayer.order],
                    missed = perPrayerMissed[prayer.order],
                    pending = perPrayerPending[prayer.order],
                )
            },
        )
    }

    /** Convenience overload for already-resolved day records (used by the calendar). */
    fun fromDayRecords(
        range: DateRange,
        days: Collection<DayRecord>,
        today: LocalDate,
    ): PeriodStatistics = calculate(
        range = range,
        explicitStatuses = days.associate { day ->
            day.date to day.statuses.filterValues { it.isExplicit }
        },
        today = today,
    )
}
