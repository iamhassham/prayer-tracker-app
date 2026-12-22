package com.salahtracker.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.domain.insight.Insight
import com.salahtracker.domain.insight.InsightTone
import com.salahtracker.ui.theme.SalahTheme
import com.salahtracker.ui.theme.Spacing
import kotlin.math.abs

/**
 * Renders locally generated insights.
 *
 * The subtitle deliberately states that the analysis happens on-device: these are
 * statistics, not a remote language model.
 */
@Composable
fun InsightsCard(
    insights: List<Insight>,
    modifier: Modifier = Modifier,
) {
    if (insights.isEmpty()) return

    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.insights_title),
        subtitle = stringResource(R.string.insights_subtitle),
        icon = Icons.Outlined.AutoAwesome,
    ) {
        insights.forEachIndexed { index, insight ->
            if (index > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            InsightRow(insight)
        }
    }
}

@Composable
private fun InsightRow(insight: Insight) {
    val tone = insight.tone.color()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(tone.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = insight.icon(),
                contentDescription = null,
                tint = tone,
                modifier = Modifier.size(17.dp),
            )
        }
        Text(
            text = insight.text(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun InsightTone.color(): Color = when (this) {
    InsightTone.POSITIVE -> SalahTheme.statusColors.completed
    InsightTone.ATTENTION -> SalahTheme.statusColors.missed
    InsightTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun Insight.icon(): ImageVector = when (this) {
    is Insight.PerfectDays -> Icons.Outlined.WorkspacePremium
    is Insight.WeakestPrayer -> Icons.Outlined.WarningAmber
    is Insight.StrongestPrayer -> Icons.Outlined.AutoAwesome
    is Insight.Trend -> if (deltaPercentPoints >= 0) {
        Icons.AutoMirrored.Outlined.TrendingUp
    } else {
        Icons.AutoMirrored.Outlined.TrendingDown
    }

    is Insight.ActiveStreak -> Icons.Outlined.Insights
    Insight.NotEnoughData -> Icons.Outlined.Insights
}

/** Insights are data, not strings, so all wording resolves through resources here. */
@Composable
private fun Insight.text(): String = when (this) {
    is Insight.PerfectDays -> stringResource(R.string.insight_perfect_days, days, outOf)

    is Insight.WeakestPrayer -> stringResource(
        R.string.insight_weakest_prayer,
        stringResource(prayer.labelRes()),
        completionPercent,
        windowDays,
    )

    is Insight.StrongestPrayer -> stringResource(
        R.string.insight_strongest_prayer,
        stringResource(prayer.labelRes()),
        completionPercent,
    )

    is Insight.Trend -> if (deltaPercentPoints >= 0) {
        stringResource(R.string.insight_trend_up, deltaPercentPoints, windowDays)
    } else {
        stringResource(R.string.insight_trend_down, abs(deltaPercentPoints), windowDays)
    }

    is Insight.ActiveStreak -> stringResource(R.string.insight_active_streak, days)

    Insight.NotEnoughData -> stringResource(R.string.insight_not_enough_data)
}
