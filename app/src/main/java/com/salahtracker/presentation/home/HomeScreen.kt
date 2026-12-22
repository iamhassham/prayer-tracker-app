package com.salahtracker.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.presentation.components.CompletionRing
import com.salahtracker.presentation.components.EmptyState
import com.salahtracker.presentation.components.HeroCard
import com.salahtracker.presentation.components.InsightsCard
import com.salahtracker.presentation.components.PrayerChecklistItem
import com.salahtracker.presentation.components.SectionCard
import com.salahtracker.presentation.components.SegmentedProgressBar
import com.salahtracker.presentation.components.StatusPickerSheet
import com.salahtracker.ui.theme.SalahTheme
import com.salahtracker.ui.theme.Spacing
import com.salahtracker.utils.Formatters
import java.time.LocalTime

@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggle: (Prayer) -> Unit,
    onSetStatus: (Prayer, PrayerStatus) -> Unit,
    onShiftDay: (Long) -> Unit,
    onGoToToday: () -> Unit,
    onMarkAllCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<Prayer?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.md,
            bottom = Spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        item(key = "header") {
            DayHeader(
                state = state,
                onShiftDay = onShiftDay,
                onGoToToday = onGoToToday,
            )
        }

        item(key = "progress") {
            ProgressHero(state = state, onMarkAllCompleted = onMarkAllCompleted)
        }

        item(key = "checklist-title") {
            SectionLabel(stringResource(R.string.home_prayers_title))
        }

        items(Prayer.ordered, key = { it.name }) { prayer ->
            PrayerChecklistItem(
                prayer = prayer,
                status = state.day.statusOf(prayer),
                onToggle = { onToggle(prayer) },
                onEditRequest = { editing = prayer },
            )
        }

        if (state.hasAnyHistory) {
            item(key = "streak") { StreakCard(state) }
            if (state.insights.isNotEmpty()) {
                item(key = "insights") { InsightsCard(state.insights) }
            }
        } else {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.empty_home_title),
                    body = stringResource(R.string.empty_home_body),
                )
            }
        }
    }

    editing?.let { prayer ->
        StatusPickerSheet(
            date = state.selectedDate,
            prayer = prayer,
            currentStatus = state.day.statusOf(prayer),
            onSelect = { status ->
                onSetStatus(prayer, status)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

/** Small uppercase label that separates sections without needing a container. */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = Spacing.xs, top = Spacing.xs),
    )
}

@Composable
private fun DayHeader(
    state: HomeUiState,
    onShiftDay: (Long) -> Unit,
    onGoToToday: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (state.isToday) {
            Text(
                text = stringResource(greetingRes()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Formatters.dayOfWeek(state.selectedDate),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = Formatters.longDate(state.selectedDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Formatters.hijriDate(state.selectedDate)?.let { hijri ->
                    Text(
                        text = hijri,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            DayStepper(onShiftDay = onShiftDay)
        }

        AnimatedVisibility(
            visible = !state.isToday,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.home_viewing_past_date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onGoToToday) {
                    Text(stringResource(R.string.home_back_to_today))
                }
            }
        }
    }
}

/** Paired day arrows in one soft container, so they read as a single control. */
@Composable
private fun DayStepper(onShiftDay: (Long) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
    ) {
        Row {
            IconButton(onClick = { onShiftDay(-1) }) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = stringResource(R.string.home_previous_day),
                )
            }
            IconButton(onClick = { onShiftDay(1) }) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.home_next_day),
                )
            }
        }
    }
}

/**
 * The hero: the day's completion as a ring, the countable segments beneath it, and
 * a single action. This is the only gradient-filled card on the screen.
 */
@Composable
private fun ProgressHero(state: HomeUiState, onMarkAllCompleted: () -> Unit) {
    val gradients = SalahTheme.gradients
    val fraction = state.completedCount.toFloat() / Prayer.COUNT

    HeroCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            CompletionRing(
                progress = fraction,
                diameter = 104.dp,
                strokeWidth = 9.dp,
                trackColor = gradients.onHero.copy(alpha = 0.18f),
                progressBrush = androidx.compose.ui.graphics.SolidColor(gradients.onHero),
            ) {
                Text(
                    text = state.completedCount.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    color = gradients.onHero,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.home_today_progress),
                    style = MaterialTheme.typography.titleMedium,
                    color = gradients.onHero,
                )
                Text(
                    text = stringResource(
                        R.string.home_progress_fraction,
                        state.completedCount,
                        Prayer.COUNT,
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = gradients.onHero,
                )
                Text(
                    text = heroSummary(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = gradients.onHeroMuted,
                )
                if (state.completedCount < Prayer.COUNT && !state.isFuture) {
                    HeroAction(
                        label = stringResource(R.string.home_mark_all),
                        onClick = onMarkAllCompleted,
                    )
                }
            }
        }

        SegmentedProgressBar(
            completed = state.completedCount,
            total = Prayer.COUNT,
            activeBrush = androidx.compose.ui.graphics.SolidColor(gradients.onHero),
            inactiveColor = gradients.onHero.copy(alpha = 0.20f),
        )

        AnimatedVisibility(
            visible = state.completedCount == Prayer.COUNT,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Text(
                text = stringResource(R.string.home_all_done),
                style = MaterialTheme.typography.bodyMedium,
                color = gradients.onHero,
                modifier = Modifier.animateContentSize(),
            )
        }
    }
}

@Composable
private fun heroSummary(state: HomeUiState): String = when {
    state.isFuture -> stringResource(R.string.home_hero_future)
    state.missedCount > 0 -> stringResource(
        R.string.home_hero_completed_and_missed,
        state.completedCount,
        state.missedCount,
    )

    state.remainingCount > 0 -> stringResource(
        R.string.home_hero_completed_and_remaining,
        state.completedCount,
        state.remainingCount,
    )

    else -> stringResource(R.string.home_completed_count, state.completedCount)
}

/** A quiet pill button that reads correctly on the gradient. */
@Composable
private fun HeroAction(label: String, onClick: () -> Unit) {
    val gradients = SalahTheme.gradients
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = gradients.onHero.copy(alpha = 0.14f),
        contentColor = gradients.onHero,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Icon(
                imageVector = Icons.Outlined.DoneAll,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun StreakCard(state: HomeUiState) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp),
                )
            }
            StreakColumn(
                label = stringResource(R.string.home_streak_current),
                days = state.fullPrayerStreak.current,
                modifier = Modifier.weight(1f),
            )
            Spacer(
                modifier = Modifier
                    .size(width = 1.dp, height = 34.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            StreakColumn(
                label = stringResource(R.string.home_streak_best),
                days = state.fullPrayerStreak.best,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StreakColumn(label: String, days: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = when (days) {
                0 -> stringResource(R.string.home_streak_none)
                1 -> stringResource(R.string.home_streak_day, days)
                else -> stringResource(R.string.home_streak_days, days)
            },
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

/** Time-of-day greeting, resolved from the device clock. */
private fun greetingRes(now: LocalTime = LocalTime.now()): Int = when (now.hour) {
    in 4..11 -> R.string.greeting_morning
    in 12..16 -> R.string.greeting_afternoon
    in 17..20 -> R.string.greeting_evening
    else -> R.string.greeting_night
}
