package com.salahtracker.domain.usecase

import com.salahtracker.data.backup.BackupSerializer
import com.salahtracker.data.backup.ImportResult
import com.salahtracker.domain.repository.PrayerRepository
import com.salahtracker.utils.Clock

enum class BackupFormat(val extension: String, val mimeType: String) {
    JSON("json", "application/json"),
    CSV("csv", "text/csv"),
}

/** Serialises the whole local history into a portable document. */
class ExportPrayerDataUseCase(
    private val repository: PrayerRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(format: BackupFormat): String {
        val records = repository.allRecords()
        return when (format) {
            BackupFormat.JSON -> BackupSerializer.toJson(records, clock.now())
            BackupFormat.CSV -> BackupSerializer.toCsv(records)
        }
    }
}

sealed interface ImportOutcome {
    data class Imported(val written: Int, val skipped: Int) : ImportOutcome
    data class Failed(val reason: ImportResult.Reason) : ImportOutcome
}

/**
 * Parses and applies a backup document.
 *
 * Merging (rather than replacing) is the default so importing on a device that
 * already has history cannot silently destroy it; duplicate (date, prayer) pairs
 * are resolved by the repository's upsert.
 */
class ImportPrayerDataUseCase(private val repository: PrayerRepository) {
    suspend operator fun invoke(content: String, replaceExisting: Boolean = false): ImportOutcome =
        when (val result = BackupSerializer.parse(content)) {
            is ImportResult.Failure -> ImportOutcome.Failed(result.reason)
            is ImportResult.Success -> ImportOutcome.Imported(
                written = repository.importRecords(result.records, replaceExisting),
                skipped = result.skipped,
            )
        }
}
