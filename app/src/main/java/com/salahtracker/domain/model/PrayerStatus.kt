package com.salahtracker.domain.model

/**
 * Status of a single prayer on a single day.
 *
 * Persistence rule (see [com.salahtracker.domain.model.PrayerStatusResolver]):
 * only [COMPLETED] and [MISSED] are ever stored. [PENDING] means "no explicit
 * record", so setting a prayer back to [PENDING] deletes its row. This keeps
 * the database sparse and makes the derived-status rules unambiguous.
 */
enum class PrayerStatus {
    PENDING,
    COMPLETED,
    MISSED,
    ;

    val isExplicit: Boolean get() = this != PENDING

    companion object {
        fun fromKeyOrNull(key: String): PrayerStatus? =
            entries.firstOrNull { it.name.equals(key.trim(), ignoreCase = true) }
    }
}
