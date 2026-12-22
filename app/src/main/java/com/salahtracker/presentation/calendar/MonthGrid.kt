package com.salahtracker.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.domain.model.DayRecord
import com.salahtracker.domain.model.DayState
import com.salahtracker.ui.theme.SalahTheme
import com.salahtracker.ui.theme.Spacing
import com.salahtracker.utils.Formatters
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Month grid.
 *
 * Each cell shows the day number plus a small completion dial, and the tooltip /
 * accessibility label spells out the counts — so status is never communicated by
 * colour alone. The first day of the week follows the device locale.
 */
@Composable
fun MonthGrid(
    month: YearMonth,
    days: Map<LocalDate, DayRecord>,
    selectedDate: LocalDate,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault(),
) {
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weekDays = remember(firstDayOfWeek) {
        (0L until 7L).map { firstDayOfWeek.plus(it) }
    }
    val cells = remember(month, firstDayOfWeek) { monthCells(month, firstDayOfWeek) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekDays.forEach { dayOfWeek ->
                Text(
                    text = dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = Spacing.xs),
                )
            }
        }

        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
            ) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f)) {
                        if (date == null) {
                            Box(modifier = Modifier.aspectRatio(1f))
                        } else {
                            DayCell(
                                date = date,
                                record = days[date],
                                isSelected = date == selectedDate,
                                isToday = date == today,
                                isFuture = date.isAfter(today),
                                onClick = { onSelectDate(date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    record: DayRecord?,
    isSelected: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit,
) {
    val statusColors = SalahTheme.statusColors
    val state = record?.state ?: DayState.UNTRACKED
    val accent = when (state) {
        DayState.COMPLETE -> statusColors.completed
        DayState.IN_PROGRESS -> statusColors.pending
        DayState.PARTIAL -> statusColors.pending
        DayState.ALL_MISSED -> statusColors.missed
        DayState.UNTRACKED -> statusColors.untracked
    }
    // Untracked days get no wash at all, so a month with little data reads as
    // sparse rather than as a grid of grey tiles.
    val fillAlpha = if (state == DayState.UNTRACKED) 0f else if (isFuture) 0.06f else 0.14f
    val shape = MaterialTheme.shapes.small

    val description = stringResource(
        R.string.calendar_day_accessibility,
        Formatters.mediumDate(date),
        record?.completedCount ?: 0,
        record?.missedCount ?: 0,
    )

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(shape)
            .background(accent.copy(alpha = fillAlpha))
            .then(
                when {
                    isSelected -> Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = shape,
                    )

                    isToday -> Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        shape = shape,
                    )

                    else -> Modifier
                },
            )
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = when {
                    isToday -> FontWeight.Bold
                    isSelected -> FontWeight.SemiBold
                    else -> FontWeight.Normal
                },
                color = when {
                    isToday -> MaterialTheme.colorScheme.primary
                    isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            DayIndicator(
                completed = record?.completedCount ?: 0,
                missed = record?.missedCount ?: 0,
                accent = accent,
                isUntracked = state == DayState.UNTRACKED,
            )
        }
    }
}

/**
 * Compact indicator: a filled pip per completed prayer, a hollow pip per missed
 * one. Countable at a glance and independent of hue.
 */
@Composable
private fun DayIndicator(
    completed: Int,
    missed: Int,
    accent: Color,
    isUntracked: Boolean,
) {
    if (isUntracked) {
        Box(
            modifier = Modifier
                .size(width = 12.dp, height = 3.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(accent.copy(alpha = 0.45f)),
        )
        return
    }

    Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
        repeat(completed) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
        repeat(missed) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .border(1.dp, SalahTheme.statusColors.missed, CircleShape),
            )
        }
    }
}

/** Builds a 7-column grid with leading/trailing nulls for padding cells. */
internal fun monthCells(month: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate?> {
    val firstOfMonth = month.atDay(1)
    val leading = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
    val length = month.lengthOfMonth()
    val cells = buildList<LocalDate?> {
        repeat(leading) { add(null) }
        for (day in 1..length) add(month.atDay(day))
    }
    val trailing = (7 - cells.size % 7) % 7
    return cells + List(trailing) { null }
}
