package com.salahtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.salahtracker.data.local.entity.PrayerRecordEntity
import kotlinx.coroutines.flow.Flow

/**
 * All queries are bounded by a date range so the app never loads the full
 * history to render one screen. `date` is ISO-8601 text, so `BETWEEN` works
 * correctly as a chronological comparison.
 */
@Dao
interface PrayerRecordDao {

    @Query("SELECT * FROM prayer_records WHERE date = :date")
    fun observeByDate(date: String): Flow<List<PrayerRecordEntity>>

    @Query("SELECT * FROM prayer_records WHERE date BETWEEN :start AND :end ORDER BY date")
    fun observeRange(start: String, end: String): Flow<List<PrayerRecordEntity>>

    @Query("SELECT * FROM prayer_records WHERE date BETWEEN :start AND :end ORDER BY date")
    suspend fun range(start: String, end: String): List<PrayerRecordEntity>

    @Query("SELECT * FROM prayer_records ORDER BY date, prayer")
    suspend fun all(): List<PrayerRecordEntity>

    @Query("SELECT * FROM prayer_records WHERE date = :date AND prayer = :prayer LIMIT 1")
    suspend fun find(date: String, prayer: String): PrayerRecordEntity?

    @Query("SELECT MIN(date) FROM prayer_records")
    fun observeFirstRecordedDate(): Flow<String?>

    @Query("SELECT COUNT(*) FROM prayer_records")
    fun observeRecordCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: PrayerRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<PrayerRecordEntity>): List<Long>

    @Query("DELETE FROM prayer_records WHERE date = :date AND prayer = :prayer")
    suspend fun delete(date: String, prayer: String)

    @Query("DELETE FROM prayer_records")
    suspend fun deleteAll()

    /**
     * Writes a record, reusing the existing row id so the unique (date, prayer)
     * index is respected and `created_at` is preserved.
     */
    @Transaction
    suspend fun upsert(record: PrayerRecordEntity) {
        val existing = find(record.date, record.prayer)
        if (existing == null) {
            insert(record.copy(id = 0L))
        } else {
            insert(record.copy(id = existing.id, createdAt = existing.createdAt))
        }
    }

    @Transaction
    suspend fun upsertAll(records: List<PrayerRecordEntity>) {
        records.forEach { upsert(it) }
    }
}
