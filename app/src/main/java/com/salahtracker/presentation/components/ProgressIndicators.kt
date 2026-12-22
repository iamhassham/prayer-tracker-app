package com.salahtracker.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.ui.theme.SalahTheme

/**
 * Segmented progress bar: one segment per prayer, so progress is countable at a
 * glance rather than only proportional. Segments fill in sequence with a short
 * stagger, which reads as the day being completed rather than a value changing.
 */
@Composable
fun SegmentedProgressBar(
    completed: Int,
    total: Int,
    modifier: Modifier = Modifier,
    activeBrush: Brush? = null,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
    height: Dp = 10.dp,
) {
    val description = stringResource(R.string.cd_progress, completed, total)
    val fill = activeBrush ?: Brush.horizontalGradient(SalahTheme.gradients.accent)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(total) { index ->
            val filled = index < completed
            val progress by animateFloatAsState(
                targetValue = if (filled) 1f else 0f,
                animationSpec = tween(
                    durationMillis = 340,
                    delayMillis = if (filled) index * 55 else 0,
                    easing = FastOutSlowInEasing,
                ),
                label = "segment$index",
            )
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(height),
            ) {
                val radius = CornerRadius(size.height / 2)
                drawRoundRect(color = inactiveColor, cornerRadius = radius)
                if (progress > 0f) {
                    drawRoundRect(
                        brush = fill,
                        cornerRadius = radius,
                        size = Size(size.width, size.height),
                        alpha = progress,
                    )
                }
            }
        }
    }
}

/**
 * Circular percentage ring used on the statistics and home cards. The sweep is
 * painted with a gradient so it matches the hero card rather than reading as a
 * flat system progress bar.
 */
@Composable
fun CompletionRing(
    progress: Float?,
    modifier: Modifier = Modifier,
    diameter: Dp = 96.dp,
    strokeWidth: Dp = 10.dp,
    trackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    progressBrush: Brush? = null,
    content: @Composable () -> Unit,
) {
    val gradients = SalahTheme.gradients
    val animated by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "completionRing",
    )
    val sweep = progressBrush ?: Brush.sweepGradient(
        gradients.accent + gradients.accent.first(),
    )

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (animated > 0f) {
                drawArc(
                    brush = sweep,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}
