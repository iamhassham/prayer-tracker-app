package com.salahtracker.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.salahtracker.domain.model.Prayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A small hand-drawn glyph per prayer, tracking the sun through the day: dawn for
 * Fajr, the high sun for Dhuhr, the descending sun for Asr, sunset for Maghrib and
 * a crescent for Isha.
 *
 * Drawn rather than taken from an icon set so the five read as one family, and so
 * the stroke weight stays right at the small sizes the checklist uses. Purely
 * decorative — the prayer's name is always rendered as text beside it, so this is
 * hidden from screen readers.
 */
@Composable
fun PrayerGlyph(
    prayer: Prayer,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val stroke = Stroke(width = size.minDimension * 0.075f, cap = StrokeCap.Round)
        when (prayer) {
            Prayer.FAJR -> drawFajr(tint, stroke)
            Prayer.DHUHR -> drawDhuhr(tint, stroke)
            Prayer.ASR -> drawAsr(tint, stroke)
            Prayer.MAGHRIB -> drawMaghrib(tint, stroke)
            Prayer.ISHA -> drawIsha(tint)
        }
    }
}

/** Sun breaking the horizon, with a rising chevron above it. */
private fun DrawScope.drawFajr(tint: Color, stroke: Stroke) {
    val horizon = 0.70f
    drawHalfSun(tint, stroke, centerY = horizon, radius = 0.19f)
    drawRays(tint, stroke, center = point(0.5f, horizon), from = 0.26f, to = 0.36f, angles = UpwardRays)
    drawLine(tint, point(0.10f, horizon), point(0.90f, horizon), stroke.width, stroke.cap)
    drawLine(tint, point(0.40f, 0.24f), point(0.50f, 0.15f), stroke.width, stroke.cap)
    drawLine(tint, point(0.50f, 0.15f), point(0.60f, 0.24f), stroke.width, stroke.cap)
}

/** The sun at its highest: full disc, rays all round. */
private fun DrawScope.drawDhuhr(tint: Color, stroke: Stroke) {
    val center = point(0.5f, 0.5f)
    drawCircle(tint, radius = 0.19f * size.minDimension, center = center, style = stroke)
    drawRays(tint, stroke, center = center, from = 0.27f, to = 0.38f, angles = AllRays)
}

/** The sun past its peak: disc high, long rays, ground line below. */
private fun DrawScope.drawAsr(tint: Color, stroke: Stroke) {
    val center = point(0.5f, 0.42f)
    drawCircle(tint, radius = 0.17f * size.minDimension, center = center, style = stroke)
    drawRays(tint, stroke, center = center, from = 0.25f, to = 0.40f, angles = UpwardRays)
    drawLine(tint, point(0.16f, 0.82f), point(0.84f, 0.82f), stroke.width, stroke.cap)
}

/** Sun settling on the horizon, with its reflection below. */
private fun DrawScope.drawMaghrib(tint: Color, stroke: Stroke) {
    val horizon = 0.60f
    drawHalfSun(tint, stroke, centerY = horizon, radius = 0.21f)
    drawLine(tint, point(0.08f, horizon), point(0.92f, horizon), stroke.width, stroke.cap)
    drawLine(tint, point(0.26f, 0.76f), point(0.74f, 0.76f), stroke.width, stroke.cap)
    drawLine(tint, point(0.38f, 0.89f), point(0.62f, 0.89f), stroke.width, stroke.cap)
}

/** Night: a waxing crescent and a single star, both filled rather than stroked. */
private fun DrawScope.drawIsha(tint: Color) {
    val outer = Path().apply { addOval(ovalAt(point(0.44f, 0.48f), 0.27f)) }
    val bite = Path().apply { addOval(ovalAt(point(0.59f, 0.40f), 0.245f)) }
    drawPath(Path().apply { op(outer, bite, PathOperation.Difference) }, tint)
    drawPath(
        path = eightPointStarPath(
            center = point(0.76f, 0.76f),
            outer = 0.10f * size.minDimension,
            inner = 0.038f * size.minDimension,
        ),
        color = tint,
    )
}

private fun DrawScope.drawHalfSun(tint: Color, stroke: Stroke, centerY: Float, radius: Float) {
    val r = radius * size.minDimension
    val center = point(0.5f, centerY)
    drawArc(
        color = tint,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - r, center.y - r),
        size = Size(r * 2, r * 2),
        style = stroke,
    )
}

private fun DrawScope.drawRays(
    tint: Color,
    stroke: Stroke,
    center: Offset,
    from: Float,
    to: Float,
    angles: List<Float>,
) {
    val inner = from * size.minDimension
    val outer = to * size.minDimension
    angles.forEach { degrees ->
        val radians = degrees * PI.toFloat() / 180f
        val dx = cos(radians)
        val dy = sin(radians)
        drawLine(
            color = tint,
            start = Offset(center.x + dx * inner, center.y + dy * inner),
            end = Offset(center.x + dx * outer, center.y + dy * outer),
            strokeWidth = stroke.width,
            cap = stroke.cap,
        )
    }
}

/** Angles measured clockwise from three o'clock, matching canvas convention. */
private val UpwardRays = listOf(-160f, -125f, -90f, -55f, -20f)
private val AllRays = listOf(-90f, -45f, 0f, 45f, 90f, 135f, 180f, -135f)

private fun DrawScope.point(x: Float, y: Float) = Offset(x * size.width, y * size.height)

private fun DrawScope.ovalAt(center: Offset, radius: Float): Rect {
    val r = radius * size.minDimension
    return Rect(offset = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2))
}
