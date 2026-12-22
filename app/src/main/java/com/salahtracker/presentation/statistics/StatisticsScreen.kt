package com.salahtracker.presentation.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.domain.model.PeriodStatistics
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerBreakdown
import com.salahtracker.domain.model.StreakInfo
import com.salahtracker.presentation.components.CompletionRing
import com.salahtracker.presentation.components.EmptyState
import com.salahtracker.presentation.components.HeroCard
import com.salahtracker.presentation.components.SectionCard
import com.salahtracker.presentation.components.label
import com.salahtracker.ui.theme.SalahTheme
import com.salahtracker.ui.theme.Spacing
import com.salahtracker.utils.Formatters
import java.time.LocalDate

@Composable
fun StatisticsScreen(
    state: StatisticsUiState,
    onModeChange: (PeriodMode) -> Unit,
    onPage: (Long) -> Unit,
    onCustomRange: (LocalDate, LocalDate) -> Unit,
    onPrayerFilter: (Prayer?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showRangePicker by remember { mutableStateOf(false) }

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
        item(key = "period") {
            PeriodSelectorCard(
                state = state,
                onModeChange = onModeChange,
                onPage = onPage,
                onOpenRangePicker = { showRangePicker = true },
            )
        }

        item(key = "filter") {
            PrayerFilterRow(selected = state.prayerFilter, onSelect = onPrayerFilter)
        }

        if (!state.hasData) {
            item(key = "empty") {
                if (state.snapshot.hasAnyHistory) {
                    EmptyState(
                        title = stringResource(R.string.empty_range_title),
                        body = stringResource(R.string.empty_range_body),
                        icon = Icons.Outlined.DateRange,
                    )
                } else {
                    EmptyState(
                        title = stringResource(R.string.empty_statistics_title),
                        body = stringResource(R.string.empty_statistics_body),
                        icon = Icons.Outlined.QueryStats,
                    )
                }
            }
            return@LazyColumn
        }

        val filter = state.prayerFilter
        if (filter == null) {
            item(key = "summary") { OverallSummaryCard(state.snapshot.statistics) }
            item(key = "details") { DetailStatsCard(state.snapshot.statistics) }
            item(key = "chart") {
                SectionCard(
                    title = stringResource(R.string.statistics_trend_title),
                ) {
                    DailyCompletionChart(state.dailyCompletion)
                }
            }
            item(key = "per-prayer") {
                PerPrayerCard(
                    breakdowns = state.snapshot.statistics.perPrayer,
                    onSelect = onPrayerFilter,
                )
            }
            item(key = "streaks") {
                StreakCard(
                    title = stringResource(R.string.statistics_streak_full),
                    streak = state.snapshot.fullPrayerStreak,
                    showDefinition = true,
                )
            }
        } else {
            item(key = "prayer-summary") {
                PrayerSummaryCard(
                    prayer = filter,
                    breakdown = state.snapshot.statistics.breakdownFor(filter),
                )
            }
            item(key = "prayer-streaks") {
                StreakCard(
                    title = stringResource(
                        R.string.statistics_streak_prayer,
                        filter.label(),
                    ),
                    streak = state.snapshot.streakFor(filter),
                    showDefinition = false,
                )
            }
        }
    }

    if (showRangePicker) {
        DateRangePickerDialog(
            initialStart = state.range.start,
            initialEnd = state.range.end,
            onConfirm = { start, end ->
                onCustomRange(start, end)
                showRangePicker = false
            },
            onDismiss = { showRangePicker = false },
        )
    }
}

@Composable
private fun PeriodSelectorCard(
    state: StatisticsUiState,
    onModeChange: (PeriodMode) -> Unit,
    onPage: (Long) -> Unit,
    onOpenRangePicker: () -> Unit,
) {
    SectionCard {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            PeriodMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = state.selection.mode == mode,
                    onClick = {
                        if (mode == PeriodMode.CUSTOM) onOpenRangePicker() else onModeChange(mode)
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = PeriodMode.entries.size,
                    ),
                    label = { Text(stringResource(mode.labelRes())) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.canPage) {
                IconButton(onClick = { onPage(-1) }) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronLeft,
                        contentDescription = stringResource(R.string.statistics_previous_period),
                    )
                }
            }
            Text(
                text = state.periodLabel(),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            if (state.canPage) {
                IconButton(onClick = { onPage(1) }) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = stringResource(R.string.statistics_next_period),
                    )
                }
            }
        }

        if (state.selection.mode == PeriodMode.CUSTOM) {
            TextButton(onClick = onOpenRangePicker, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.statistics_select_range))
            }
        }
    }
}

@Composable
private fun StatisticsUiState.periodLabel(): String = when (selection.mode) {
    PeriodMode.MONTH -> Formatters.monthAndYear(selection.anchor)
    PeriodMode.YEAR -> selection.anchor.year.toString()
    PeriodMode.CUSTOM -> "${Formatters.mediumDate(range.start)} → ${Formatters.mediumDate(range.end)}"
}

private fun PeriodMode.labelRes(): Int = when (this) {
    PeriodMode.MONTH -> R.string.statistics_period_month
    PeriodMode.YEAR -> R.string.statistics_period_year
    PeriodMode.CUSTOM -> R.string.statistics_period_custom
}

@Composable
private fun PrayerFilterRow(selected: Prayer?, onSelect: (Prayer?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.prayer_all)) },
        )
        Prayer.ordered.forEach { prayer ->
            FilterChip(
                selected = selected == prayer,
                onClick = { onSelect(prayer) },
                label = { Text(prayer.label()) },
            )
        }
    }
}

@Composable
private fun OverallSummaryCard(statistics: PeriodStatistics) {
    val gradients = SalahTheme.gradients

    HeroCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            CompletionRing(
                progress = statistics.completionRate,
                diameter = 104.dp,
                strokeWidth = 9.dp,
                trackColor = gradients.onHero.copy(alpha = 0.18f),
                progressBrush = SolidColor(gradients.onHero),
            ) {
                Text(
                    text = Formatters.percentWhole(statistics.completionRate)
                        ?: stringResource(R.string.statistics_no_percentage),
                    style = MaterialTheme.typography.headlineSmall,
                    color = gradients.onHero,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    text = stringResource(R.string.statistics_selected_period),
                    style = MaterialTheme.typography.titleMedium,
                    color = gradients.onHero,
                )
                HeroStatLine(
                    label = stringResource(R.string.statistics_completed),
                    value = Formatters.count(statistics.completed),
                )
                HeroStatLine(
                    label = stringResource(R.string.statistics_missed),
                    value = Formatters.count(statistics.missed),
                )
                HeroStatLine(
                    label = stringResource(R.string.statistics_expected),
                    value = Formatters.count(statistics.expected),
                )
            }
        }
    }
}

@Composable
private fun HeroStatLine(label: String, value: String) {
    val gradients = SalahTheme.gradients
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = gradients.onHeroMuted,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = gradients.onHero,
        )
    }
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .background(accent, RoundedCornerShape(2.dp)),
        )
        Column(modifier = Modifier.padding(start = Spacing.sm)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun DetailStatsCard(statistics: PeriodStatistics) {
    SectionCard {
        DetailRow(
            label = stringResource(R.string.statistics_average_per_day),
            value = Formatters.decimal(statistics.averageCompletedPerDay)
                ?: stringResource(R.string.statistics_no_percentage),
        )
        DetailRow(
            label = stringResource(R.string.statistics_perfect_days),
            value = Formatters.count(statistics.perfectDays),
        )
        DetailRow(
            label = stringResource(R.string.statistics_days_with_missed),
            value = Formatters.count(statistics.daysWithMissed),
        )
        DetailRow(
            label = stringResource(R.string.statistics_pending),
            value = Formatters.count(statistics.pending),
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun PerPrayerCard(
    breakdowns: List<PrayerBreakdown>,
    onSelect: (Prayer) -> Unit,
) {
    SectionCard(title = stringResource(R.string.statistics_per_prayer)) {
        breakdowns.forEach { breakdown ->
            PrayerRateRow(breakdown = breakdown, onClick = { onSelect(breakdown.prayer) })
        }
    }
}

@Composable
private fun PrayerRateRow(breakdown: PrayerBreakdown, onClick: () -> Unit) {
    val rate = breakdown.completionRate
    val percentText = Formatters.percentWhole(rate)
        ?: stringResource(R.string.statistics_no_percentage)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = breakdown.prayer.label(),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(text = percentText, style = MaterialTheme.typography.titleSmall)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .padding(top = 2.dp)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(3.dp),
                ),
        ) {
            if (rate != null && rate > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(rate)
                        .height(4.dp)
                        .background(SalahTheme.statusColors.completed, RoundedCornerShape(3.dp)),
                )
            }
        }
    }
}

@Composable
private fun PrayerSummaryCard(prayer: Prayer, breakdown: PrayerBreakdown) {
    SectionCard(title = prayer.label()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            CompletionRing(progress = breakdown.completionRate) {
                Text(
                    text = Formatters.percentWhole(breakdown.completionRate)
                        ?: stringResource(R.string.statistics_no_percentage),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                StatLine(
                    label = stringResource(R.string.statistics_completed),
                    value = Formatters.count(breakdown.completed),
                    accent = SalahTheme.statusColors.completed,
                )
                StatLine(
                    label = stringResource(R.string.statistics_missed),
                    value = Formatters.count(breakdown.missed),
                    accent = SalahTheme.statusColors.missed,
                )
            }
        }
    }
}

@Composable
private fun StreakCard(title: String, streak: StreakInfo, showDefinition: Boolean) {
    SectionCard(title = stringResource(R.string.statistics_streak_section)) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_streak_current),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.home_streak_days, streak.current),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_streak_best),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.home_streak_days, streak.best),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        if (showDefinition) {
            Text(
                text = stringResource(R.string.statistics_streak_definition),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
