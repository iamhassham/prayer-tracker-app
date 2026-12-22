package com.salahtracker.domain.statistics

import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.model.StreakInfo
import java.time.LocalDate

/**
 * Streak rules
 * ------------
 * A **full-prayer streak** counts consecutive days on which all five prayers are
 * completed. A **per-prayer streak** counts consecutive days on which that one
 * prayer is completed.
 *
 * The *current* streak is measured backwards from today. Today is treated as a
 * grace day: if today does not qualify yet, the streak is measured from
 * yesterday instead, so an unfinished day never appears to break a streak. Once
 * the day has passed without qualifying, the streak is broken.
 *
 * The *best* streak is the longest qualifying run anywhere in the supplied data.
 */
object StreakCalculator {

    fun fullPrayerStreak(
        completions: Map<LocalDate, Set<Prayer>>,
        today: LocalDate,
    ): StreakInfo = streak(
        qualifyingDays = completions.filterValues { it.size == Prayer.COUNT }.keys,
        today = today,
    )

    fun prayerStreak(
        prayer: Prayer,
        completions: Map<LocalDate, Set<Prayer>>,
        today: LocalDate,
    ): StreakInfo = streak(
        qualifyingDays = completions.filterValues { prayer in it }.keys,
        today = today,
    )

    /** Builds the `date -> completed prayers` map the streak functions expect. */
    fun completionsFrom(
        statuses: Map<LocalDate, Map<Prayer, PrayerStatus>>,
    ): Map<LocalDate, Set<Prayer>> = statuses.mapValues { (_, dayStatuses) ->
        dayStatuses.filterValues { it == PrayerStatus.COMPLETED }.keys
    }.filterValues { it.isNotEmpty() }

    private fun streak(qualifyingDays: Set<LocalDate>, today: LocalDate): StreakInfo {
        if (qualifyingDays.isEmpty()) return StreakInfo.NONE

        val current = currentStreak(qualifyingDays, today)
        val best = maxOf(bestStreak(qualifyingDays), current)
        return StreakInfo(current = current, best = best)
    }

    private fun currentStreak(qualifyingDays: Set<LocalDate>, today: LocalDate): Int {
        // Today still in progress must not break the streak, so fall back to yesterday.
        var cursor = if (today in qualifyingDays) today else today.minusDays(1)
        var length = 0
        while (cursor in qualifyingDays) {
            length++
            cursor = cursor.minusDays(1)
        }
        return length
    }

    private fun bestStreak(qualifyingDays: Set<LocalDate>): Int {
        val sorted = qualifyingDays.sorted()
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        for (date in sorted) {
            run = if (previous != null && previous.plusDays(1) == date) run + 1 else 1
            if (run > best) best = run
            previous = date
        }
        return best
    }
}
