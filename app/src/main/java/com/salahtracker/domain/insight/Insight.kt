package com.salahtracker.domain.insight

import com.salahtracker.domain.model.Prayer

/** Tone of an insight, used purely to pick an icon/accent in the UI. */
enum class InsightTone { POSITIVE, NEUTRAL, ATTENTION }

/**
 * A single Smart Insight.
 *
 * Insights are described as data rather than pre-formatted strings so that the
 * presentation layer resolves them through Android string resources and stays
 * localisable. [id] is stable, which lets the UI animate/diff the list.
 */
sealed interface Insight {
    val id: String
    val tone: InsightTone

    /** "You completed all five prayers on N of the last M days." */
    data class PerfectDays(val days: Int, val outOf: Int) : Insight {
        override val id = "perfect_days"
        override val tone = if (days * 2 >= outOf) InsightTone.POSITIVE else InsightTone.NEUTRAL
    }

    /** "Fajr is the prayer you miss most often — N% completion over the last M days." */
    data class WeakestPrayer(
        val prayer: Prayer,
        val completionPercent: Int,
        val windowDays: Int,
    ) : Insight {
        override val id = "weakest_prayer"
        override val tone = InsightTone.ATTENTION
    }

    /** "Maghrib is your strongest prayer at N%." */
    data class StrongestPrayer(val prayer: Prayer, val completionPercent: Int) : Insight {
        override val id = "strongest_prayer"
        override val tone = InsightTone.POSITIVE
    }

    /** Comparison against the immediately preceding window of the same length. */
    data class Trend(val deltaPercentPoints: Int, val windowDays: Int) : Insight {
        override val id = "trend"
        override val tone = when {
            deltaPercentPoints > 0 -> InsightTone.POSITIVE
            deltaPercentPoints < 0 -> InsightTone.ATTENTION
            else -> InsightTone.NEUTRAL
        }
    }

    /** "You have kept a full-prayer streak for N days." */
    data class ActiveStreak(val days: Int) : Insight {
        override val id = "active_streak"
        override val tone = InsightTone.POSITIVE
    }

    /** Shown when there is not enough history to say anything meaningful. */
    data object NotEnoughData : Insight {
        override val id = "not_enough_data"
        override val tone = InsightTone.NEUTRAL
    }
}
