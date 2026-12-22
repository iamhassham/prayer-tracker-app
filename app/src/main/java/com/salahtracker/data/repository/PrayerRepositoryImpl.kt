package com.salahtracker.data.repository

import com.salahtracker.data.local.dao.PrayerRecordDao
import com.salahtracker.data.local.entity.PrayerRecordEntity
import com.salahtracker.data.local.entity.toDomainOrNull
import com.salahtracker.domain.model.DateRange
import com.salahtracker.domain.model.DayRecord
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerRecord
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.domain.model.PrayerStatusResolver
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.utils.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

/**
 * Room-backed implementation.
 *
 * Only [PrayerStatus.COMPLETED] and [PrayerStatus.MISSED] rows are stored;
 * clearing a prayer deletes its row. Reads are resolved through
 * [PrayerStatusResolver] so every consumer sees a complete day.
 */
class PrayerRepositoryImpl(
    private val dao: PrayerRecordDao,
    private val clock: Clock,
    private val ioDispatcher: CoroutineDispatcher,
) : PrayerRepository {

    override fun observeDay(date: LocalDate): Flow<DayRecord> =
        dao.observeByDate(date.toString())
            .map { entities -> resolveDay(date, entities.explicitStatuses()[date].orEmpty()) }
            .flowOn(ioDispatcher)

    override fun observeRange(range: DateRange): Flow<List<DayRecord>> {
        if (range.isEmpty) return kotlinx.coroutines.flow.flowOf(emptyList())
        return dao.observeRange(range.start.toString(), range.end.toString())
            .map { entities ->
                val explicit = entities.explicitStatuses()
                range.dates().map { date -> resolveDay(date, explicit[date].orEmpty()) }
            }
            .flowOn(ioDispatcher)
    }

    override fun observeExplicitStatuses(
        range: DateRange,
    ): Flow<Map<LocalDate, Map<Prayer, PrayerStatus>>> {
        if (range.isEmpty) return kotlinx.coroutines.flow.flowOf(emptyMap())
        return dao.observeRange(range.start.toString(), range.end.toString())
            .map { it.explicitStatuses() }
            .flowOn(ioDispatcher)
    }

    override suspend fun explicitStatuses(
        range: DateRange,
    ): Map<LocalDate, Map<Prayer, PrayerStatus>> = withContext(ioDispatcher) {
        if (range.isEmpty) return@withContext emptyMap()
        dao.range(range.start.toString(), range.end.toString()).explicitStatuses()
    }

    override suspend fun setStatus(date: LocalDate, prayer: Prayer, status: PrayerStatus) {
        withContext(ioDispatcher) {
            if (!status.isExplicit) {
                dao.delete(date.toString(), prayer.name)
                return@withContext
            }
            val now = clock.now()
            dao.upsert(
                PrayerRecordEntity(
                    date = date.toString(),
                    prayer = prayer.name,
                    status = status.name,
                    completedAt = now.toEpochMilli().takeIf { status == PrayerStatus.COMPLETED },
                    createdAt = now.toEpochMilli(),
                    updatedAt = now.toEpochMilli(),
                ),
            )
        }
    }

    override suspend fun toggleCompleted(date: LocalDate, prayer: Prayer) {
        withContext(ioDispatcher) {
            val stored = dao.find(date.toString(), prayer.name)
                ?.let { PrayerStatus.fromKeyOrNull(it.status) }
            val effective = PrayerStatusResolver.resolve(date, clock.today(), stored)
            val next = if (effective == PrayerStatus.COMPLETED) {
                // Undo on a past day means "missed", on today it means "not yet".
                if (date.isBefore(clock.today())) PrayerStatus.MISSED else PrayerStatus.PENDING
            } else {
                PrayerStatus.COMPLETED
            }
            setStatus(date, prayer, next)
        }
    }

    override suspend fun markDayCompleted(date: LocalDate) {
        withContext(ioDispatcher) {
            Prayer.ordered.forEach { setStatus(date, it, PrayerStatus.COMPLETED) }
        }
    }

    override fun observeFirstRecordedDate(): Flow<LocalDate?> =
        dao.observeFirstRecordedDate()
            .map { raw -> raw?.let { runCatching { LocalDate.parse(it) }.getOrNull() } }
            .flowOn(ioDispatcher)

    override suspend fun allRecords(): List<PrayerRecord> = withContext(ioDispatcher) {
        dao.all().mapNotNull { it.toDomainOrNull() }
    }

    override suspend fun importRecords(
        records: List<PrayerRecord>,
        replaceExisting: Boolean,
    ): Int = withContext(ioDispatcher) {
        if (replaceExisting) dao.deleteAll()
        val now = clock.now()
        // Later duplicates for the same (date, prayer) win, matching upsert semantics.
        val deduplicated = records.associateBy { it.date to it.prayer }.values
        val entities = deduplicated
            .filter { it.status.isExplicit }
            .map { record ->
                PrayerRecordEntity(
                    date = record.date.toString(),
                    prayer = record.prayer.name,
                    status = record.status.name,
                    completedAt = record.completedAt?.toEpochMilli()
                        ?: now.toEpochMilli().takeIf { record.status == PrayerStatus.COMPLETED },
                    createdAt = record.createdAt.takeIf { it != Instant.EPOCH }?.toEpochMilli()
                        ?: now.toEpochMilli(),
                    updatedAt = now.toEpochMilli(),
                )
            }
        dao.upsertAll(entities)
        entities.size
    }

    override suspend fun deleteAll() = withContext(ioDispatcher) { dao.deleteAll() }

    private fun resolveDay(date: LocalDate, stored: Map<Prayer, PrayerStatus>): DayRecord =
        DayRecord(date, PrayerStatusResolver.resolveDay(date, clock.today(), stored))

    private fun List<PrayerRecordEntity>.explicitStatuses(): Map<LocalDate, Map<Prayer, PrayerStatus>> =
        mapNotNull { it.toDomainOrNull() }
            .filter { it.status.isExplicit }
            .groupBy { it.date }
            .mapValues { (_, records) -> records.associate { it.prayer to it.status } }
}
