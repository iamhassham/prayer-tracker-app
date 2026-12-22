package com.salahtracker.domain.model

/**
 * The five daily obligatory prayers, in chronological order.
 *
 * [order] is persisted-agnostic and only used for sorting/ordering in the UI;
 * persistence uses [name] so that reordering the enum can never corrupt data.
 */
enum class Prayer(val order: Int) {
    FAJR(0),
    DHUHR(1),
    ASR(2),
    MAGHRIB(3),
    ISHA(4),
    ;

    companion object {
        /** All prayers in chronological order. Cached to avoid repeated array copies. */
        val ordered: List<Prayer> = entries.sortedBy { it.order }

        const val COUNT: Int = 5

        fun fromKeyOrNull(key: String): Prayer? =
            entries.firstOrNull { it.name.equals(key.trim(), ignoreCase = true) }
    }
}
