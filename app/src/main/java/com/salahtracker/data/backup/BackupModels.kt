package com.salahtracker.data.backup

import kotlinx.serialization.Serializable

/**
 * Portable backup format. Grouped by day so the file stays small and readable:
 *
 * ```json
 * {
 *   "formatVersion": 1,
 *   "app": "SalahTracker",
 *   "exportedAt": "2026-09-30T18:20:00Z",
 *   "days": [
 *     { "date": "2026-09-30",
 *       "prayers": { "fajr": "completed", "asr": "missed" } }
 *   ]
 * }
 * ```
 *
 * Prayers that were never recorded are simply absent, matching the sparse
 * storage model. Unknown keys are ignored on import so a newer export can still
 * be read by an older build.
 */
@Serializable
data class BackupFile(
    val formatVersion: Int = FORMAT_VERSION,
    val app: String = APP_NAME,
    val exportedAt: String,
    val days: List<BackupDay>,
) {
    companion object {
        const val FORMAT_VERSION = 1
        const val APP_NAME = "SalahTracker"
    }
}

@Serializable
data class BackupDay(
    val date: String,
    val prayers: Map<String, String>,
)
