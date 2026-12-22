package com.salahtracker.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.presentation.components.PrayerChecklistItem
import com.salahtracker.presentation.components.SectionCard
import com.salahtracker.presentation.components.StatusPickerSheet
import com.salahtracker.ui.theme.SalahTheme
import com.salahtracker.ui.theme.Spacing
import com.salahtracker.utils.Formatters
import java.time.YearMonth

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onShiftMonth: (Long) -> Unit,
    onSelectDate: (java.time.LocalDate) -> Unit,
    onGoToToday: () -> Unit,
    onToggle: (Prayer) -> Unit,
    onSetStatus: (Prayer, PrayerStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<Prayer?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.sm,
            bottom = Spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        item(key = "month") {
            SectionCard(contentPadding = PaddingValues(Spacing.md)) {
                MonthHeader(
                    month = state.visibleMonth,
                    isCurrentMonth = state.visibleMonth == YearMonth.from(state.today),
                    onShiftMonth = onShiftMonth,
                    onGoToToday = onGoToToday,
                )
                MonthGrid(
                    month = state.visibleMonth,
                    days = state.days,
                    selectedDate = state.selectedDate,
                    today = state.today,
                    onSelectDate = onSelectDate,
                )
                state.monthStatistics?.let { stats ->
                    if (stats.hasData) {
                        Text(
                            text = stringResource(
                                R.string.calendar_month_summary,
                                stats.completed,
                                stats.expected,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Legend()
            }
        }

        item(key = "selected-date") {
            Column(
                modifier = Modifier.padding(start = Spacing.xs, top = Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = Formatters.longDate(state.selectedDate),
                    style = MaterialTheme.typography.titleLarge,
                )
                Formatters.hijriDate(state.selectedDate)?.let { hijri ->
                    Text(
                        text = hijri,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Text(
                    text = stringResource(R.string.calendar_edit_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(Prayer.ordered, key = { it.name }) { prayer ->
            PrayerChecklistItem(
                prayer = prayer,
                status = state.selectedDay.statusOf(prayer),
                onToggle = { onToggle(prayer) },
                onEditRequest = { editing = prayer },
            )
        }
    }

    editing?.let { prayer ->
        StatusPickerSheet(
            date = state.selectedDate,
            prayer = prayer,
            currentStatus = state.selectedDay.statusOf(prayer),
            onSelect = { status ->
                onSetStatus(prayer, status)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    isCurrentMonth: Boolean,
    onShiftMonth: (Long) -> Unit,
    onGoToToday: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MonthArrow(
            icon = Icons.Outlined.ChevronLeft,
            description = stringResource(R.string.calendar_previous_month),
            onClick = { onShiftMonth(-1) },
        )
        Text(
            text = Formatters.monthAndYear(month.atDay(1)),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        MonthArrow(
            icon = Icons.Outlined.ChevronRight,
            description = stringResource(R.string.calendar_next_month),
            onClick = { onShiftMonth(1) },
        )
    }
    if (!isCurrentMonth) {
        TextButton(onClick = onGoToToday, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.calendar_jump_to_today))
        }
    }
}

@Composable
private fun MonthArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun Legend() {
    val colors = SalahTheme.statusColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        LegendItem(colors.completed, stringResource(R.string.calendar_legend_complete), filled = true)
        LegendItem(colors.pending, stringResource(R.string.calendar_legend_partial), filled = true)
        LegendItem(colors.missed, stringResource(R.string.calendar_legend_missed), filled = false)
    }
}

@Composable
private fun LegendItem(color: Color, label: String, filled: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .then(
                    if (filled) {
                        Modifier.background(color, CircleShape)
                    } else {
                        Modifier.border(1.dp, color, CircleShape)
                    },
                ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Spacer(Modifier.size(0.dp))
}
