package com.salahtracker.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.salahtracker.data.local.database.SalahDatabase
import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerRecord
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.utils.FixedClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Verifies the repository's status semantics against a real database: sparse
 * storage, derived statuses, toggling and import/reset behaviour.
 */
@RunWith(AndroidJUnit4::class)
class PrayerRepositoryTest {

    private lateinit var database: SalahDatabase
    private lateinit var repository: PrayerRepository

    private val today = LocalDate.of(2026, 9, 30)
    private val yesterday = today.minusDays(1)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SalahDatabase::class.java,
        ).build()
        repository = PrayerRepositoryImpl(
            dao = database.prayerRecordDao(),
            clock = FixedClock(today),
            ioDispatcher = Dispatchers.IO,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun markingAPrayerCompletedPersistsIt() = runTest {
        repository.setStatus(today, Prayer.FAJR, PrayerStatus.COMPLETED)

        val day = repository.observeDay(today).first()
        assertEquals(PrayerStatus.COMPLETED, day.statusOf(Prayer.FAJR))
        assertEquals(1, day.completedCount)
    }

    @Test
    fun unmarkedPrayersTodayArePending() = runTest {
        val day = repository.observeDay(today).first()

        assertEquals(Prayer.COUNT, day.pendingCount)
        assertEquals(0, day.missedCount)
    }

    @Test
    fun unmarkedPrayersOnAPastDayAreMissed() = runTest {
        val day = repository.observeDay(yesterday).first()

        assertEquals(Prayer.COUNT, day.missedCount)
        assertEquals(0, day.pendingCount)
    }

    @Test
    fun clearingAPrayerRemovesItsRow() = runTest {
        repository.setStatus(today, Prayer.ASR, PrayerStatus.COMPLETED)
        repository.setStatus(today, Prayer.ASR, PrayerStatus.PENDING)

        assertEquals(0, repository.allRecords().size)
        assertEquals(PrayerStatus.PENDING, repository.observeDay(today).first().statusOf(Prayer.ASR))
    }

    @Test
    fun togglingTwiceTodayReturnsToPending() = runTest {
        repository.toggleCompleted(today, Prayer.DHUHR)
        assertEquals(
            PrayerStatus.COMPLETED,
            repository.observeDay(today).first().statusOf(Prayer.DHUHR),
        )

        repository.toggleCompleted(today, Prayer.DHUHR)
        assertEquals(
            PrayerStatus.PENDING,
            repository.observeDay(today).first().statusOf(Prayer.DHUHR),
        )
    }

    @Test
    fun togglingOffAPastPrayerMarksItMissed() = runTest {
        repository.toggleCompleted(yesterday, Prayer.MAGHRIB)
        repository.toggleCompleted(yesterday, Prayer.MAGHRIB)

        assertEquals(
            PrayerStatus.MISSED,
            repository.observeDay(yesterday).first().statusOf(Prayer.MAGHRIB),
        )
    }

    @Test
    fun historicalRecordsCanBeEdited() = runTest {
        val pastDate = LocalDate.of(2026, 9, 15)
        repository.setStatus(pastDate, Prayer.FAJR, PrayerStatus.MISSED)
        repository.setStatus(pastDate, Prayer.DHUHR, PrayerStatus.COMPLETED)

        var day = repository.observeDay(pastDate).first()
        assertEquals(PrayerStatus.MISSED, day.statusOf(Prayer.FAJR))

        repository.setStatus(pastDate, Prayer.FAJR, PrayerStatus.COMPLETED)
        day = repository.observeDay(pastDate).first()
        assertEquals(PrayerStatus.COMPLETED, day.statusOf(Prayer.FAJR))
        assertEquals(2, day.completedCount)
    }

    @Test
    fun markDayCompletedSetsAllFive() = runTest {
        repository.markDayCompleted(today)

        val day = repository.observeDay(today).first()
        assertTrue(day.isFullyCompleted)
        assertEquals(Prayer.COUNT, repository.allRecords().size)
    }

    @Test
    fun observeRangeReturnsOneResolvedRecordPerDay() = runTest {
        val range = DateRange(today.minusDays(4), today)
        val days = repository.observeRange(range).first()

        assertEquals(5, days.size)
        assertEquals(range.start, days.first().date)
        assertEquals(today, days.last().date)
    }

    @Test
    fun importMergesWithoutDestroyingExistingHistory() = runTest {
        repository.setStatus(today, Prayer.FAJR, PrayerStatus.COMPLETED)

        val written = repository.importRecords(
            records = listOf(PrayerRecord(today, Prayer.ISHA, PrayerStatus.COMPLETED)),
            replaceExisting = false,
        )

        assertEquals(1, written)
        assertEquals(2, repository.allRecords().size)
    }

    @Test
    fun importWithReplaceClearsPreviousHistory() = runTest {
        repository.markDayCompleted(today)

        repository.importRecords(
            records = listOf(PrayerRecord(yesterday, Prayer.FAJR, PrayerStatus.COMPLETED)),
            replaceExisting = true,
        )

        val records = repository.allRecords()
        assertEquals(1, records.size)
        assertEquals(yesterday, records.single().date)
    }

    @Test
    fun importDeduplicatesRepeatedDatePrayerPairs() = runTest {
        val written = repository.importRecords(
            records = listOf(
                PrayerRecord(today, Prayer.FAJR, PrayerStatus.MISSED),
                PrayerRecord(today, Prayer.FAJR, PrayerStatus.COMPLETED),
            ),
            replaceExisting = false,
        )

        assertEquals(1, written)
        assertEquals(
            PrayerStatus.COMPLETED,
            repository.observeDay(today).first().statusOf(Prayer.FAJR),
        )
    }

    @Test
    fun resetDeletesEverything() = runTest {
        repository.markDayCompleted(today)
        repository.markDayCompleted(yesterday)

        repository.deleteAll()

        assertEquals(0, repository.allRecords().size)
        assertEquals(null, repository.observeFirstRecordedDate().first())
    }

    @Test
    fun firstRecordedDateTracksTheEarliestEntry() = runTest {
        repository.setStatus(today, Prayer.FAJR, PrayerStatus.COMPLETED)
        repository.setStatus(LocalDate.of(2026, 1, 5), Prayer.FAJR, PrayerStatus.COMPLETED)

        assertEquals(
            LocalDate.of(2026, 1, 5),
            repository.observeFirstRecordedDate().first(),
        )
    }

    @Test
    fun explicitStatusesExcludeDerivedValues() = runTest {
        repository.setStatus(yesterday, Prayer.FAJR, PrayerStatus.COMPLETED)

        val statuses = repository.explicitStatuses(DateRange(yesterday, today))

        assertEquals(1, statuses.size)
        assertEquals(mapOf(Prayer.FAJR to PrayerStatus.COMPLETED), statuses[yesterday])
    }
}
