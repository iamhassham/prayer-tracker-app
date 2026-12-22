package com.salahtracker.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerRecord
import com.salahtracker.domain.model.PrayerStatus
import java.time.Instant
import java.time.LocalDate

/**
 * One row per (date, prayer) the user has explicitly recorded.
 *
 * - `date` is stored as an ISO-8601 string (`2026-09-30`), which sorts and
 *   range-compares lexicographically in SQLite — never as a formatted UI string.
 * - `prayer` and `status` are stored as enum names, so reordering the enums is safe.
 * - The unique index on (date, prayer) makes duplicate records impossible at the
 *   database level, and upserts rely on it.
 */
@Entity(
    tableName = "prayer_records",
    indices = [
        Index(value = ["date", "prayer"], unique = true),
        Index(value = ["date"]),
        Index(value = ["prayer"]),
    ],
)
data class PrayerRecordEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "date")
    val date: String,

    @ColumnInfo(name = "prayer")
    val prayer: String,

    @ColumnInfo(name = "status")
    val status: String,

    @ColumnInfo(name = "completed_at")
    val completedAt: Long? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

/** Maps to the domain model, ignoring rows whose enum names are unknown. */
fun PrayerRecordEntity.toDomainOrNull(): PrayerRecord? {
    val prayer = Prayer.fromKeyOrNull(prayer) ?: return null
    val status = PrayerStatus.fromKeyOrNull(status) ?: return null
    val localDate = runCatching { LocalDate.parse(date) }.getOrNull() ?: return null
    return PrayerRecord(
        date = localDate,
        prayer = prayer,
        status = status,
        completedAt = completedAt?.let(Instant::ofEpochMilli),
        createdAt = Instant.ofEpochMilli(createdAt),
        updatedAt = Instant.ofEpochMilli(updatedAt),
    )
}

fun PrayerRecord.toEntity(id: Long = 0L): PrayerRecordEntity = PrayerRecordEntity(
    id = id,
    date = date.toString(),
    prayer = prayer.name,
    status = status.name,
    completedAt = completedAt?.toEpochMilli(),
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
)
