package com.salahtracker.domain.model

import java.time.LocalDate

/** Overall visual/semantic state of a single day. */
enum class DayState {
    /** All five prayers completed. */
    COMPLETE,

    /** Some completed, nothing missed yet (day still in progress). */
    IN_PROGRESS,

    /** At least one completed and at least one missed. */
    PARTIAL,

    /** Every prayer of a past day is missed. */
    ALL_MISSED,

    /** Nothing recorded and nothing can be missed yet (today/future). */
    UNTRACKED,
}

/**
 * A fully resolved day: every prayer has an effective status.
 *
 * Instances are produced by the data layer via [PrayerStatusResolver], so the UI
 * never has to reason about "missing row means missed".
 */
data class DayRecord(
    val date: LocalDate,
    val statuses: Map<Prayer, PrayerStatus>,
) {
    fun statusOf(prayer: Prayer): PrayerStatus = statuses[prayer] ?: PrayerStatus.PENDING

    val completedCount: Int get() = statuses.values.count { it == PrayerStatus.COMPLETED }
    val missedCount: Int get() = statuses.values.count { it == PrayerStatus.MISSED }
    val pendingCount: Int get() = statuses.values.count { it == PrayerStatus.PENDING }

    val isFullyCompleted: Boolean get() = completedCount == Prayer.COUNT
    val hasAnyRecord: Boolean get() = statuses.values.any { it.isExplicit }

    val state: DayState
        get() = when {
            isFullyCompleted -> DayState.COMPLETE
            missedCount == Prayer.COUNT -> DayState.ALL_MISSED
            completedCount > 0 && missedCount > 0 -> DayState.PARTIAL
            completedCount > 0 -> DayState.IN_PROGRESS
            missedCount > 0 -> DayState.PARTIAL
            else -> DayState.UNTRACKED
        }

    companion object {
        fun empty(date: LocalDate): DayRecord =
            DayRecord(date, Prayer.ordered.associateWith { PrayerStatus.PENDING })
    }
}
