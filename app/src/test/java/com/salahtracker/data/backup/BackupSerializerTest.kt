package com.salahtracker.data.backup

import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerRecord
import com.salahtracker.domain.model.PrayerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class BackupSerializerTest {

    private val exportedAt = Instant.parse("2026-09-30T18:20:00Z")
    private val date = LocalDate.of(2026, 9, 30)

    private val records = listOf(
        PrayerRecord(date, Prayer.FAJR, PrayerStatus.COMPLETED),
        PrayerRecord(date, Prayer.DHUHR, PrayerStatus.COMPLETED),
        PrayerRecord(date, Prayer.ASR, PrayerStatus.MISSED),
    )

    @Test
    fun `json round trips every record`() {
        val json = BackupSerializer.toJson(records, exportedAt)
        val result = BackupSerializer.parse(json)

        assertTrue(result is ImportResult.Success)
        val parsed = (result as ImportResult.Success).records
        assertEquals(3, parsed.size)
        assertEquals(0, result.skipped)
        assertEquals(
            records.map { it.date to it.prayer to it.status }.toSet(),
            parsed.map { it.date to it.prayer to it.status }.toSet(),
        )
    }

    @Test
    fun `csv round trips every record`() {
        val csv = BackupSerializer.toCsv(records)
        assertTrue(csv.startsWith(BackupSerializer.CSV_HEADER))

        val result = BackupSerializer.parse(csv)
        assertTrue(result is ImportResult.Success)
        assertEquals(3, (result as ImportResult.Success).records.size)
    }

    @Test
    fun `exported json uses lowercase keys grouped by day`() {
        val json = BackupSerializer.toJson(records, exportedAt)

        assertTrue(json.contains("\"2026-09-30\""))
        assertTrue(json.contains("\"fajr\": \"completed\""))
        assertTrue(json.contains("\"asr\": \"missed\""))
        assertTrue(json.contains("\"formatVersion\": 1"))
    }

    @Test
    fun `pending records are not exported`() {
        val withPending = records + PrayerRecord(date, Prayer.ISHA, PrayerStatus.PENDING)
        val json = BackupSerializer.toJson(withPending, exportedAt)

        assertTrue(!json.contains("pending"))
    }

    @Test
    fun `malformed json fails gracefully`() {
        val result = BackupSerializer.parse("{ this is not json")
        assertEquals(ImportResult.Failure(ImportResult.Reason.MALFORMED), result)
    }

    @Test
    fun `empty content fails with the empty reason`() {
        assertEquals(ImportResult.Failure(ImportResult.Reason.EMPTY), BackupSerializer.parse("   "))
    }

    @Test
    fun `a newer format version is rejected explicitly`() {
        val json = """
            { "formatVersion": 99, "app": "SalahTracker", "exportedAt": "2026-09-30T00:00:00Z",
              "days": [ { "date": "2026-09-30", "prayers": { "fajr": "completed" } } ] }
        """.trimIndent()

        assertEquals(
            ImportResult.Failure(ImportResult.Reason.UNSUPPORTED_VERSION),
            BackupSerializer.parse(json),
        )
    }

    @Test
    fun `unknown json fields are ignored`() {
        val json = """
            { "formatVersion": 1, "app": "SalahTracker", "exportedAt": "2026-09-30T00:00:00Z",
              "somethingNew": true,
              "days": [ { "date": "2026-09-30", "prayers": { "fajr": "completed" } } ] }
        """.trimIndent()

        val result = BackupSerializer.parse(json)
        assertTrue(result is ImportResult.Success)
        assertEquals(1, (result as ImportResult.Success).records.size)
    }

    @Test
    fun `partially corrupt json imports the readable rows and counts the rest`() {
        val json = """
            { "formatVersion": 1, "app": "SalahTracker", "exportedAt": "2026-09-30T00:00:00Z",
              "days": [
                { "date": "2026-09-30", "prayers": { "fajr": "completed", "tahajjud": "completed" } },
                { "date": "not-a-date", "prayers": { "asr": "missed" } }
              ] }
        """.trimIndent()

        val result = BackupSerializer.parse(json)
        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(1, success.records.size)
        assertEquals(2, success.skipped)
    }

    @Test
    fun `csv without a header is still parsed`() {
        val csv = "2026-09-30,fajr,completed\n2026-09-29,isha,missed"
        val result = BackupSerializer.parse(csv)

        assertTrue(result is ImportResult.Success)
        assertEquals(2, (result as ImportResult.Success).records.size)
    }

    @Test
    fun `csv rows with too few columns are skipped`() {
        val csv = "${BackupSerializer.CSV_HEADER}\n2026-09-30,fajr\n2026-09-30,asr,missed"
        val result = BackupSerializer.parse(csv)

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(1, success.records.size)
        assertEquals(1, success.skipped)
    }

    @Test
    fun `entirely unreadable csv fails rather than importing nothing silently`() {
        val csv = "${BackupSerializer.CSV_HEADER}\nnonsense,rows,here"
        assertEquals(
            ImportResult.Failure(ImportResult.Reason.MALFORMED),
            BackupSerializer.parse(csv),
        )
    }

    @Test
    fun `csv preserves the completion timestamp when present`() {
        val completedAt = Instant.parse("2026-09-30T05:15:00Z")
        val csv = BackupSerializer.toCsv(
            listOf(PrayerRecord(date, Prayer.FAJR, PrayerStatus.COMPLETED, completedAt)),
        )

        val result = BackupSerializer.parse(csv) as ImportResult.Success
        assertEquals(completedAt, result.records.single().completedAt)
    }

    @Test
    fun `status and prayer keys are case insensitive`() {
        val csv = "2026-09-30,FAJR,Completed"
        val result = BackupSerializer.parse(csv) as ImportResult.Success

        assertEquals(Prayer.FAJR, result.records.single().prayer)
        assertEquals(PrayerStatus.COMPLETED, result.records.single().status)
    }
}
