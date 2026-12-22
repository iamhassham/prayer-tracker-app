package com.salahtracker.presentation.statistics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Custom date-range picker.
 *
 * Material's picker works in UTC millis, so conversion goes through
 * [ZoneOffset.UTC] on both sides — the selected calendar day is therefore exactly
 * the day the user tapped, regardless of the device timezone. Confirm is disabled
 * until both ends are chosen, which removes the invalid-range case entirely.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangePickerDialog(
    initialStart: LocalDate,
    initialEnd: LocalDate,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStart.toUtcMillis(),
        initialSelectedEndDateMillis = initialEnd.toUtcMillis(),
    )

    val startMillis = state.selectedStartDateMillis
    val endMillis = state.selectedEndDateMillis
    val canConfirm = startMillis != null && endMillis != null

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val start = startMillis?.toLocalDateUtc()
                    val end = endMillis?.toLocalDateUtc()
                    if (start != null && end != null) {
                        // Guard against a reversed selection reaching the ViewModel.
                        if (start.isAfter(end)) onConfirm(end, start) else onConfirm(start, end)
                    }
                },
                enabled = canConfirm,
            ) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        Column {
            DateRangePicker(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                title = {
                    Text(
                        text = stringResource(R.string.statistics_select_range),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(
                            start = Spacing.xl,
                            end = Spacing.lg,
                            top = Spacing.lg,
                        ),
                    )
                },
                colors = DatePickerDefaults.colors(),
            )
            if (!canConfirm) {
                Text(
                    text = stringResource(R.string.statistics_range_invalid),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.sm),
                )
            }
        }
    }
}

private fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDateUtc(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
