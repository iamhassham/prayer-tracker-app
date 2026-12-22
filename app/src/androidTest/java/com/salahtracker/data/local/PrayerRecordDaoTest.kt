package com.salahtracker.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.salahtracker.data.local.dao.PrayerRecordDao
import com.salahtracker.data.local.database.SalahDatabase
import com.salahtracker.data.local.entity.PrayerRecordEntity
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PrayerRecordDaoTest {

    private lateinit var database: SalahDatabase
    private lateinit var dao: PrayerRecordDao

    private val date = LocalDate.of(2026, 9, 30)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SalahDatabase::class.java,
        ).build()
        dao = database.prayerRecordDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun entity(
        date: LocalDate,
        prayer: Prayer,
        status: PrayerStatus = PrayerStatus.COMPLETED,
    ) = PrayerRecordEntity(
        date = date.toString(),
        prayer = prayer.name,
        status = status.name,
        completedAt = 1_000L,
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )

    @Test
    fun insertAndRetrieveByDate() = runTest {
        dao.upsert(entity(date, Prayer.FAJR))

        val stored = dao.observeByDate(date.toString()).first()
        assertEquals(1, stored.size)
        assertEquals(Prayer.FAJR.name, stored.single().prayer)
        assertEquals(PrayerStatus.COMPLETED.name, stored.single().status)
    }

    @Test
    fun upsertUpdatesInsteadOfDuplicating() = runTest {
        dao.upsert(entity(date, Prayer.FAJR, PrayerStatus.COMPLETED))
        dao.upsert(entity(date, Prayer.FAJR, PrayerStatus.MISSED))

        val stored = dao.observeByDate(date.toString()).first()
        assertEquals(1, stored.size)
        assertEquals(PrayerStatus.MISSED.name, stored.single().status)
    }

    @Test
    fun upsertPreservesCreatedAt() = runTest {
        dao.upsert(entity(date, Prayer.FAJR).copy(createdAt = 500L))
        dao.upsert(entity(date, Prayer.FAJR).copy(createdAt = 9_999L, updatedAt = 9_999L))

        val stored = dao.find(date.toString(), Prayer.FAJR.name)
        assertNotNull(stored)
        assertEquals(500L, stored!!.createdAt)
        assertEquals(9_999L, stored.updatedAt)
    }

    @Test
    fun uniqueIndexPreventsDuplicateDatePrayerRows() = runTest {
        // REPLACE-on-conflict plus the unique index means a second insert for the
        // same (date, prayer) can only ever replace the first.
        dao.insert(entity(date, Prayer.ASR, PrayerStatus.COMPLETED))
        dao.insert(entity(date, Prayer.ASR, PrayerStatus.MISSED))

        assertEquals(1, dao.all().count { it.prayer == Prayer.ASR.name })
    }

    @Test
    fun differentPrayersOnTheSameDateCoexist() = runTest {
        Prayer.ordered.forEach { dao.upsert(entity(date, it)) }

        assertEquals(Prayer.COUNT, dao.observeByDate(date.toString()).first().size)
    }

    @Test
    fun rangeQueryIsBoundedByDates() = runTest {
        dao.upsert(entity(LocalDate.of(2026, 8, 31), Prayer.FAJR))
        dao.upsert(entity(LocalDate.of(2026, 9, 1), Prayer.FAJR))
        dao.upsert(entity(LocalDate.of(2026, 9, 30), Prayer.FAJR))
        dao.upsert(entity(LocalDate.of(2026, 10, 1), Prayer.FAJR))

        val september = dao.range("2026-09-01", "2026-09-30")
        assertEquals(2, september.size)
    }

    @Test
    fun rangeQueryIsOrderedChronologically() = runTest {
        dao.upsert(entity(LocalDate.of(2026, 9, 30), Prayer.FAJR))
        dao.upsert(entity(LocalDate.of(2026, 9, 1), Prayer.FAJR))
        dao.upsert(entity(LocalDate.of(2026, 9, 15), Prayer.FAJR))

        val dates = dao.range("2026-09-01", "2026-09-30").map { it.date }
        assertEquals(listOf("2026-09-01", "2026-09-15", "2026-09-30"), dates)
    }

    @Test
    fun deleteRemovesOnlyTheTargetedRecord() = runTest {
        dao.upsert(entity(date, Prayer.FAJR))
        dao.upsert(entity(date, Prayer.ISHA))

        dao.delete(date.toString(), Prayer.FAJR.name)

        val stored = dao.observeByDate(date.toString()).first()
        assertEquals(1, stored.size)
        assertEquals(Prayer.ISHA.name, stored.single().prayer)
    }

    @Test
    fun deleteAllClearsEveryRecord() = runTest {
        Prayer.ordered.forEach { dao.upsert(entity(date, it)) }
        dao.upsert(entity(date.minusDays(1), Prayer.FAJR))

        dao.deleteAll()

        assertEquals(0, dao.all().size)
        assertEquals(0, dao.observeRecordCount().first())
    }

    @Test
    fun firstRecordedDateReflectsTheEarliestRow() = runTest {
        assertNull(dao.observeFirstRecordedDate().first())

        dao.upsert(entity(LocalDate.of(2026, 9, 30), Prayer.FAJR))
        dao.upsert(entity(LocalDate.of(2026, 3, 14), Prayer.FAJR))

        assertEquals("2026-03-14", dao.observeFirstRecordedDate().first())
    }

    @Test
    fun upsertAllWritesEveryRecord() = runTest {
        dao.upsertAll(Prayer.ordered.map { entity(date, it) })

        assertEquals(Prayer.COUNT, dao.all().size)
    }
}
