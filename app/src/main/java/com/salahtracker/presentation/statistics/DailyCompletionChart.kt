package com.salahtracker.presentation.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.domain.model.Prayer
import com.salahtracker.ui.theme.SalahTheme
import com.salahtracker.utils.Formatters

/**
 * One bar per day, height proportional to prayers completed.
 *
 * Deliberately a single un-labelled canvas: the numbers live in the stat cards,
 * so the chart only has to show shape. The whole chart is one accessibility node
 * with a summary rather than hundreds of unreadable bars.
 */
@Composable
fun DailyCompletionChart(
    data: List<DailyCompletion>,
    modifier: Modifier = Modifier,
) {
    if (data.isEmpty()) return

    val completedColor = SalahTheme.statusColors.completed
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val totalCompleted = data.sumOf { it.completed }
    val summary = stringResource(
        R.string.cd_chart_summary,
        Formatters.count(totalCompleted),
        data.size,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clearAndSetSemantics { contentDescription = summary },
        ) {
            val count = data.size
            val gap = if (count > 60) 0.5.dp.toPx() else 2.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
            val radius = CornerRadius(minOf(barWidth / 2, 3.dp.toPx()))

            data.forEachIndexed { index, day ->
                val x = index * (barWidth + gap)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = radius,
                )
                if (day.completed > 0) {
                    val fraction = day.completed.toFloat() / Prayer.COUNT
                    val barHeight = size.height * fraction
                    drawRoundRect(
                        color = completedColor,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = radius,
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.statistics_trend_caption),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
