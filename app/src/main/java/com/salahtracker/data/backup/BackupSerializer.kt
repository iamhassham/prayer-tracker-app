package com.salahtracker.data.backup

import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerRecord
import com.salahtracker.domain.model.PrayerStatus
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate

/** Outcome of parsing a backup file. */
sealed interface ImportResult {
    data class Success(val records: List<PrayerRecord>, val skipped: Int) : ImportResult

    /** [reason] is a machine-readable cause the UI maps to a localised message. */
    data class Failure(val reason: Reason) : ImportResult

    enum class Reason { MALFORMED, EMPTY, UNSUPPORTED_VERSION, UNREADABLE }
}

/**
 * Converts prayer history to/from JSON and CSV.
 *
 * Import is deliberately lenient about individual rows (unparseable rows are
 * counted as `skipped`) and strict about the file as a whole, so a partially
 * corrupt file still restores what it can instead of failing outright.
 */
object BackupSerializer {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    const val CSV_HEADER = "date,prayer,status,completed_at"

    fun toJson(records: List<PrayerRecord>, exportedAt: Instant): String {
        val days = records
            .filter { it.status.isExplicit }
            .groupBy { it.date }
            .toSortedMap()
            .map { (date, dayRecords) ->
                BackupDay(
                    date = date.toString(),
                    prayers = dayRecords
                        .sortedBy { it.prayer.order }
                        .associate { it.prayer.name.lowercase() to it.status.name.lowercase() },
                )
            }
        return json.encodeToString(
            BackupFile.serializer(),
            BackupFile(exportedAt = exportedAt.toString(), days = days),
        )
    }

    fun toCsv(records: List<PrayerRecord>): String = buildString {
        appendLine(CSV_HEADER)
        records
            .filter { it.status.isExplicit }
            .sortedWith(compareBy({ it.date }, { it.prayer.order }))
            .forEach { record ->
                append(record.date).append(',')
                append(record.prayer.name.lowercase()).append(',')
                append(record.status.name.lowercase()).append(',')
                appendLine(record.completedAt?.toString().orEmpty())
            }
    }

    /** Detects the format from the content and parses accordingly. */
    fun parse(content: String): ImportResult {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return ImportResult.Failure(ImportResult.Reason.EMPTY)
        return if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            parseJson(trimmed)
        } else {
            parseCsv(trimmed)
        }
    }

    private fun parseJson(content: String): ImportResult {
        val backup = runCatching { json.decodeFromString(BackupFile.serializer(), content) }
            .getOrNull()
            ?: return ImportResult.Failure(ImportResult.Reason.MALFORMED)

        if (backup.formatVersion > BackupFile.FORMAT_VERSION) {
            return ImportResult.Failure(ImportResult.Reason.UNSUPPORTED_VERSION)
        }

        var skipped = 0
        val records = mutableListOf<PrayerRecord>()
        for (day in backup.days) {
            val date = runCatching { LocalDate.parse(day.date) }.getOrNull()
            if (date == null) {
                skipped += day.prayers.size.coerceAtLeast(1)
                continue
            }
            for ((prayerKey, statusKey) in day.prayers) {
                val record = buildRecord(date, prayerKey, statusKey, completedAtRaw = null)
                if (record == null) skipped++ else records += record
            }
        }
        if (records.isEmpty()) {
            return if (skipped > 0) {
                ImportResult.Failure(ImportResult.Reason.MALFORMED)
            } else {
                ImportResult.Failure(ImportResult.Reason.EMPTY)
            }
        }
        return ImportResult.Success(records, skipped)
    }

    private fun parseCsv(content: String): ImportResult {
        val lines = content.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return ImportResult.Failure(ImportResult.Reason.EMPTY)

        val body = if (lines.first().startsWith("date,", ignoreCase = true)) lines.drop(1) else lines
        if (body.isEmpty()) return ImportResult.Failure(ImportResult.Reason.EMPTY)

        var skipped = 0
        val records = mutableListOf<PrayerRecord>()
        for (line in body) {
            val columns = line.split(',').map { it.trim() }
            if (columns.size < 3) {
                skipped++
                continue
            }
            val date = runCatching { LocalDate.parse(columns[0]) }.getOrNull()
            if (date == null) {
                skipped++
                continue
            }
            val record = buildRecord(
                date = date,
                prayerKey = columns[1],
                statusKey = columns[2],
                completedAtRaw = columns.getOrNull(3),
            )
            if (record == null) skipped++ else records += record
        }
        if (records.isEmpty()) return ImportResult.Failure(ImportResult.Reason.MALFORMED)
        return ImportResult.Success(records, skipped)
    }

    private fun buildRecord(
        date: LocalDate,
        prayerKey: String,
        statusKey: String,
        completedAtRaw: String?,
    ): PrayerRecord? {
        val prayer = Prayer.fromKeyOrNull(prayerKey) ?: return null
        val status = PrayerStatus.fromKeyOrNull(statusKey) ?: return null
        if (!status.isExplicit) return null
        val completedAt = completedAtRaw
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Instant.parse(it) }.getOrNull() }
        return PrayerRecord(date = date, prayer = prayer, status = status, completedAt = completedAt)
    }
}
