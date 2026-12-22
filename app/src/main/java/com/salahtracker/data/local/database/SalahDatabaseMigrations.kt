package com.salahtracker.data.local.database

import androidx.room.migration.Migration

/**
 * Registry of schema migrations.
 *
 * Empty at version 1. Every future schema change adds a `Migration(n, n + 1)`
 * here; destructive fallback is intentionally never enabled because prayer
 * history is irreplaceable user data.
 */
object SalahDatabaseMigrations {
    val ALL: Array<Migration> = emptyArray()
}
