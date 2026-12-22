package com.salahtracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PrayerStatusResolverTest {

    private val today = LocalDate.of(2026, 9, 30)

    @Test
    fun `unrecorded past prayer is missed`() {
        val status = PrayerStatusResolver.resolve(
            date = today.minusDays(1),
            today = today,
            storedStatus = null,
        )
        assertEquals(PrayerStatus.MISSED, status)
    }

    @Test
    fun `unrecorded prayer today stays pending`() {
        val status = PrayerStatusResolver.resolve(date = today, today = today, storedStatus = null)
        assertEquals(PrayerStatus.PENDING, status)
    }

    @Test
    fun `unrecorded future prayer stays pending`() {
        val status = PrayerStatusResolver.resolve(
            date = today.plusDays(5),
            today = today,
            storedStatus = null,
        )
        assertEquals(PrayerStatus.PENDING, status)
    }

    @Test
    fun `explicit record always wins over derivation`() {
        assertEquals(
            PrayerStatus.COMPLETED,
            PrayerStatusResolver.resolve(
                date = today.minusYears(2),
                today = today,
                storedStatus = PrayerStatus.COMPLETED,
            ),
        )
        assertEquals(
            PrayerStatus.MISSED,
            PrayerStatusResolver.resolve(
                date = today,
                today = today,
                storedStatus = PrayerStatus.MISSED,
            ),
        )
    }

    @Test
    fun `stored pending is treated as no record`() {
        val status = PrayerStatusResolver.resolve(
            date = today.minusDays(3),
            today = today,
            storedStatus = PrayerStatus.PENDING,
        )
        assertEquals(PrayerStatus.MISSED, status)
    }

    @Test
    fun `resolveDay fills every prayer`() {
        val resolved = PrayerStatusResolver.resolveDay(
            date = today.minusDays(1),
            today = today,
            storedStatuses = mapOf(Prayer.FAJR to PrayerStatus.COMPLETED),
        )

        assertEquals(Prayer.COUNT, resolved.size)
        assertEquals(PrayerStatus.COMPLETED, resolved[Prayer.FAJR])
        assertEquals(PrayerStatus.MISSED, resolved[Prayer.ISHA])
    }
}
