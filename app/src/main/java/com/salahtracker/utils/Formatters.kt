package com.salahtracker.utils

import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Locale-aware formatting helpers.
 *
 * Dates are only ever formatted for display — storage always uses ISO-8601 — and
 * all formatters resolve the locale at call time so the app follows a system
 * language change without restarting.
 */
object Formatters {

    fun longDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(date)

    fun mediumDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)

    fun dayOfWeek(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofPattern("EEEE", locale).format(date)

    fun monthAndYear(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(date)

    fun time(time: LocalTime, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time)

    /**
     * The Hijri date for a Gregorian one, shown as a secondary label.
     *
     * Uses the platform's [HijrahChronology], which is the tabular Umm al-Qura
     * calendar. That can differ by a day from a local moon sighting, so this is
     * only ever displayed alongside the Gregorian date, never used for any
     * calculation or record keeping. Returns null rather than throwing if the date
     * falls outside the range the platform's Hijri calendar supports.
     */
    fun hijriDate(date: LocalDate, locale: Locale = Locale.getDefault()): String? = runCatching {
        DateTimeFormatter.ofPattern("d MMMM y", locale)
            .withChronology(HijrahChronology.INSTANCE)
            .format(HijrahDate.from(date))
    }.getOrNull()

    fun count(value: Int, locale: Locale = Locale.getDefault()): String =
        java.text.NumberFormat.getIntegerInstance(locale).format(value)

    /** Formats a 0f..1f rate as a locale-aware percentage with one decimal place. */
    fun percent(rate: Float?, locale: Locale = Locale.getDefault()): String? {
        if (rate == null) return null
        val format = java.text.NumberFormat.getPercentInstance(locale).apply {
            maximumFractionDigits = 1
            minimumFractionDigits = if (rate * 100 % 1f == 0f) 0 else 1
        }
        return format.format(rate)
    }

    fun percentWhole(rate: Float?, locale: Locale = Locale.getDefault()): String? {
        if (rate == null) return null
        val format = java.text.NumberFormat.getPercentInstance(locale).apply {
            maximumFractionDigits = 0
        }
        return format.format(rate)
    }

    fun decimal(value: Float?, locale: Locale = Locale.getDefault()): String? {
        if (value == null) return null
        return java.text.NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 1
            minimumFractionDigits = 1
        }.format(value)
    }
}
