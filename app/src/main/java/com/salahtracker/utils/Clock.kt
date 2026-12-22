package com.salahtracker.utils

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Indirection over "now" so date-dependent logic is testable and so the zone is
 * read on every call — the app therefore follows the device timezone even if it
 * changes while the process is alive.
 */
interface Clock {
    fun today(): LocalDate
    fun now(): Instant
    fun zone(): ZoneId
}

class SystemClock(private val zoneProvider: () -> ZoneId = ZoneId::systemDefault) : Clock {
    override fun today(): LocalDate = LocalDate.now(zoneProvider())
    override fun now(): Instant = Instant.now()
    override fun zone(): ZoneId = zoneProvider()
}

/**
 * 1970-01-01, used only as a non-null placeholder in initial UI state before the
 * first emission from the database.
 *
 * `LocalDate.EPOCH` is deliberately not used: that constant was added in Java 9 and
 * requires API 34, so referencing it would crash on the Android 8–13 devices this
 * app supports.
 */
val EpochDate: LocalDate = LocalDate.ofEpochDay(0)

/** Fixed clock for tests and previews. */
class FixedClock(
    private val date: LocalDate,
    private val instant: Instant = date.atStartOfDay(ZoneId.of("UTC")).toInstant(),
    private val zone: ZoneId = ZoneId.of("UTC"),
) : Clock {
    override fun today(): LocalDate = date
    override fun now(): Instant = instant
    override fun zone(): ZoneId = zone
}
