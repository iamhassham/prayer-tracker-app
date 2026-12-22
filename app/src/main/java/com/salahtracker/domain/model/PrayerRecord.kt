package com.salahtracker.domain.model

import java.time.Instant
import java.time.LocalDate

/** A single explicitly recorded prayer entry. */
data class PrayerRecord(
    val date: LocalDate,
    val prayer: Prayer,
    val status: PrayerStatus,
    val completedAt: Instant? = null,
    val createdAt: Instant = Instant.EPOCH,
    val updatedAt: Instant = Instant.EPOCH,
)
