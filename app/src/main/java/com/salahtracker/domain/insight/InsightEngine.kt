package com.salahtracker.domain.insight

import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import java.time.LocalDate

/** Input snapshot an [InsightEngine] reasons about. Plain data, no I/O. */
data class InsightInput(
    val today: LocalDate,
    /** Preferred analysis window length; the engine may analyse fewer days. */
    val windowDays: Int,
    /** Explicit statuses for the current window *and* the preceding comparison window. */
    val statuses: Map<LocalDate, Map<Prayer, PrayerStatus>>,
    val fullPrayerStreak: Int,
    /**
     * First day the user ever recorded anything, or null for an empty history.
     *
     * Analysis never reaches back past this date. Without it, days from before the
     * user started tracking would be counted as missed and a brand-new user would
     * be told their completion rate is 0%.
     */
    val firstRecordedDate: LocalDate?,
)

/**
 * Abstraction over insight generation.
 *
 * The app ships with [LocalInsightEngine], a deterministic rule/statistics based
 * implementation that runs entirely on-device with no API key, no network and no
 * model file. The interface exists so an alternative implementation (for example
 * an on-device ML model) could be swapped in later without touching the UI or
 * the ViewModels — but nothing in the app depends on that ever happening.
 */
interface InsightEngine {
    fun generate(input: InsightInput): List<Insight>
}
