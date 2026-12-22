package com.salahtracker.presentation.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.salahtracker.R
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.ui.theme.SalahTheme

/** String resources for prayer names, so no user-visible text is hardcoded in composables. */
@StringRes
fun Prayer.labelRes(): Int = when (this) {
    Prayer.FAJR -> R.string.prayer_fajr
    Prayer.DHUHR -> R.string.prayer_dhuhr
    Prayer.ASR -> R.string.prayer_asr
    Prayer.MAGHRIB -> R.string.prayer_maghrib
    Prayer.ISHA -> R.string.prayer_isha
}

@Composable
fun Prayer.label(): String = stringResource(labelRes())

/** Arabic name, shown as a secondary label beside the transliteration. */
@StringRes
fun Prayer.arabicNameRes(): Int = when (this) {
    Prayer.FAJR -> R.string.prayer_fajr_arabic
    Prayer.DHUHR -> R.string.prayer_dhuhr_arabic
    Prayer.ASR -> R.string.prayer_asr_arabic
    Prayer.MAGHRIB -> R.string.prayer_maghrib_arabic
    Prayer.ISHA -> R.string.prayer_isha_arabic
}

@StringRes
fun PrayerStatus.labelRes(): Int = when (this) {
    PrayerStatus.COMPLETED -> R.string.status_completed
    PrayerStatus.PENDING -> R.string.status_pending
    PrayerStatus.MISSED -> R.string.status_missed
}

@Composable
fun PrayerStatus.label(): String = stringResource(labelRes())

/**
 * Status is always communicated by icon **and** text, never colour alone, so the
 * checklist stays readable for colour-blind users and screen readers.
 */
val PrayerStatus.icon: ImageVector
    get() = when (this) {
        PrayerStatus.COMPLETED -> Icons.Filled.CheckCircle
        PrayerStatus.PENDING -> Icons.Outlined.RadioButtonUnchecked
        PrayerStatus.MISSED -> Icons.Outlined.Cancel
    }

@Composable
fun PrayerStatus.accentColor(): Color = with(SalahTheme.statusColors) {
    when (this@accentColor) {
        PrayerStatus.COMPLETED -> completed
        PrayerStatus.PENDING -> pending
        PrayerStatus.MISSED -> missed
    }
}

@Composable
fun PrayerStatus.containerColor(): Color = with(SalahTheme.statusColors) {
    when (this@containerColor) {
        PrayerStatus.COMPLETED -> completedContainer
        PrayerStatus.PENDING -> pendingContainer
        PrayerStatus.MISSED -> missedContainer
    }
}
