package com.salahtracker.domain.model

import java.time.LocalDate

/**
 * Single source of truth for turning stored records into *effective* statuses.
 *
 * Rules, in priority order:
 *  1. An explicit stored record always wins (this is what makes historical
 *     editing possible, and lets a user mark today's prayer as missed).
 *  2. With no record, a prayer on a future date is [PrayerStatus.PENDING].
 *  3. With no record, a prayer on today is [PrayerStatus.PENDING] — the day is
 *     not over, so nothing is assumed.
 *  4. With no record, a prayer on a past date is [PrayerStatus.MISSED].
 *
 * Only past days can therefore contribute missed prayers implicitly, which is
 * why statistics never punish the user for a day still in progress.
 */
object PrayerStatusResolver {

    fun resolve(
        date: LocalDate,
        today: LocalDate,
        storedStatus: PrayerStatus?,
    ): PrayerStatus = when {
        storedStatus != null && storedStatus.isExplicit -> storedStatus
        date.isBefore(today) -> PrayerStatus.MISSED
        else -> PrayerStatus.PENDING
    }

    /** Resolves every prayer for [date] given the explicit records for that date. */
    fun resolveDay(
        date: LocalDate,
        today: LocalDate,
        storedStatuses: Map<Prayer, PrayerStatus>,
    ): Map<Prayer, PrayerStatus> = Prayer.ordered.associateWith { prayer ->
        resolve(date, today, storedStatuses[prayer])
    }
}
