package com.salahtracker.domain.repository

import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.DayRecord
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerRecord
import com.salahtracker.domain.model.PrayerStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Read/write access to prayer history.
 *
 * All returned [DayRecord]s are already resolved (see
 * [com.salahtracker.domain.model.PrayerStatusResolver]) so callers never deal
 * with "row missing" semantics. Range queries are used everywhere rather than
 * loading the full history.
 */
interface PrayerRepository {

    fun observeDay(date: LocalDate): Flow<DayRecord>

    fun observeRange(range: DateRange): Flow<List<DayRecord>>

    /** Explicit statuses only, keyed by date — the input format the calculators expect. */
    fun observeExplicitStatuses(range: DateRange): Flow<Map<LocalDate, Map<Prayer, PrayerStatus>>>

    suspend fun explicitStatuses(range: DateRange): Map<LocalDate, Map<Prayer, PrayerStatus>>

    /** Sets a prayer's status. Setting [PrayerStatus.PENDING] clears the record. */
    suspend fun setStatus(date: LocalDate, prayer: Prayer, status: PrayerStatus)

    /** Cycles the status for a one-tap interaction on the checklist. */
    suspend fun toggleCompleted(date: LocalDate, prayer: Prayer)

    suspend fun markDayCompleted(date: LocalDate)

    /** Earliest date with any explicit record, or null when the history is empty. */
    fun observeFirstRecordedDate(): Flow<LocalDate?>

    suspend fun allRecords(): List<PrayerRecord>

    /** Replaces or merges imported records. Returns the number of rows written. */
    suspend fun importRecords(records: List<PrayerRecord>, replaceExisting: Boolean): Int

    suspend fun deleteAll()
}
