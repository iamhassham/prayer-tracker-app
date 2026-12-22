package com.salahtracker.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.salahtracker.data.local.dao.PrayerRecordDao
import com.salahtracker.data.local.entity.PrayerRecordEntity

/**
 * Local prayer history database.
 *
 * Schemas are exported to `app/schemas/` so future versions can be migrated with
 * a reviewed [androidx.room.migration.Migration] instead of destructive
 * fallbacks. Version 1 is the initial schema; see [SalahDatabaseMigrations].
 */
@Database(
    entities = [PrayerRecordEntity::class],
    version = SalahDatabase.VERSION,
    exportSchema = true,
)
abstract class SalahDatabase : RoomDatabase() {

    abstract fun prayerRecordDao(): PrayerRecordDao

    companion object {
        const val VERSION = 1
        const val NAME = "salah_tracker.db"

        fun build(context: Context): SalahDatabase =
            Room.databaseBuilder(context, SalahDatabase::class.java, NAME)
                .addMigrations(*SalahDatabaseMigrations.ALL)
                .build()
    }
}
