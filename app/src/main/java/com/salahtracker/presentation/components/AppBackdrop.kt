package com.salahtracker.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.salahtracker.ui.theme.SalahTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The ambient layer every screen sits on.
 *
 * Four stacked layers, all purely decorative and all held at very low alpha so
 * text contrast is never affected:
 *  1. a vertical gradient wash,
 *  2. a radial bloom behind the header,
 *  3. a girih-style eight-point star lattice,
 *  4. a mosque skyline fading in at the bottom, with a crescent and stars above.
 *
 * The whole thing is marked as a single empty accessibility node, so screen
 * readers skip it entirely rather than announcing decoration.
 */
@Composable
fun AppBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val gradients = SalahTheme.gradients

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clearAndSetSemantics {},
        ) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = gradients.backdrop,
                    startY = 0f,
                    endY = size.height,
                ),
            )

            // Bloom behind the header, offset to the top-left so it reads as light
            // falling into the screen rather than a centred vignette.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(gradients.backdropGlow, Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.06f),
                    radius = size.minDimension * 0.85f,
                ),
                radius = size.minDimension * 0.85f,
                center = Offset(size.width * 0.22f, size.height * 0.06f),
            )

            drawStarLattice(
                color = gradients.pattern,
                tile = LatticeTile.toPx(),
                strokeWidth = 1.dp.toPx(),
            )
        }

        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .height(CrescentBand)
                .fillMaxWidth()
                .clearAndSetSemantics {},
        ) {
            drawCrescentAndStars(gradients.silhouette.copy(alpha = gradients.silhouette.alpha * 1.6f))
        }

        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .height(SkylineBand)
                .fillMaxWidth()
                .clearAndSetSemantics {},
        ) {
            drawMosqueSkyline(gradients.silhouette)
        }

        content()
    }
}

private val LatticeTile = 68.dp
private val SkylineBand = 168.dp
private val CrescentBand = 150.dp

/**
 * Eight-point star (khatim) lattice on a half-offset grid, which is how the motif
 * is laid out in traditional tilework.
 */
private fun DrawScope.drawStarLattice(color: Color, tile: Float, strokeWidth: Float) {
    if (tile <= 0f) return
    val cols = (size.width / tile).toInt() + 2
    val rows = (size.height / tile).toInt() + 2
    val outer = tile * 0.30f
    val inner = tile * 0.145f
    val stroke = Stroke(width = strokeWidth)

    for (row in -1..rows) {
        for (col in -1..cols) {
            val shift = if (row % 2 == 0) 0f else tile / 2f
            val center = Offset(col * tile + shift, row * tile)
            drawPath(
                path = eightPointStarPath(center, outer, inner),
                color = color,
                style = stroke,
            )
        }
    }
}

/** Shared by the backdrop lattice and the hero card ornament. */
internal fun eightPointStarPath(center: Offset, outer: Float, inner: Float): Path {
    val path = Path()
    val points = 8
    val step = PI / points // half turn between an outer and an inner vertex
    for (index in 0 until points * 2) {
        val radius = if (index % 2 == 0) outer else inner
        val angle = index * step - PI / 2
        val x = center.x + (radius * cos(angle)).toFloat()
        val y = center.y + (radius * sin(angle)).toFloat()
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** Waxing crescent with three small stars, top-right of the screen. */
private fun DrawScope.drawCrescentAndStars(color: Color) {
    val radius = size.minDimension * 0.30f
    val center = Offset(size.width - radius * 1.5f, radius * 1.25f)

    val outer = Path().apply { addOval(circleRect(center, radius)) }
    val bite = Path().apply {
        addOval(circleRect(center.copy(x = center.x + radius * 0.42f), radius * 0.92f))
    }
    drawPath(
        path = Path().apply { op(outer, bite, PathOperation.Difference) },
        color = color,
    )

    val starColor = color.copy(alpha = color.alpha * 0.8f)
    listOf(
        Offset(center.x - radius * 1.5f, center.y + radius * 0.75f) to radius * 0.16f,
        Offset(center.x - radius * 0.9f, center.y + radius * 1.6f) to radius * 0.11f,
        Offset(center.x - radius * 2.1f, center.y - radius * 0.35f) to radius * 0.09f,
    ).forEach { (position, starRadius) ->
        drawPath(
            path = eightPointStarPath(position, starRadius, starRadius * 0.38f),
            color = starColor,
        )
    }
}

private fun circleRect(center: Offset, radius: Float) =
    androidx.compose.ui.geometry.Rect(
        offset = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2, radius * 2),
    )

/**
 * Masjid silhouette: a central onion dome flanked by two smaller ones, two
 * minarets, and an arcade whose arches are cut out of the base band so the
 * gradient shows through them.
 */
private fun DrawScope.drawMosqueSkyline(color: Color) {
    val w = size.width
    val h = size.height
    val arcadeTop = h * 0.62f

    val skyline = Path()
    skyline.addPath(minaret(x = w * 0.085f, shaftWidth = w * 0.020f, top = h * 0.06f, bottom = h))
    skyline.addPath(minaret(x = w * 0.915f, shaftWidth = w * 0.020f, top = h * 0.06f, bottom = h))
    skyline.addPath(onionDome(centerX = w * 0.295f, baseY = arcadeTop, radius = w * 0.058f))
    skyline.addPath(onionDome(centerX = w * 0.705f, baseY = arcadeTop, radius = w * 0.058f))
    skyline.addPath(onionDome(centerX = w * 0.5f, baseY = arcadeTop, radius = w * 0.100f))

    val arcade = Path().apply {
        addRect(
            androidx.compose.ui.geometry.Rect(
                offset = Offset(w * 0.055f, arcadeTop),
                size = Size(w * 0.89f, h - arcadeTop),
            ),
        )
    }
    val arches = Path()
    val archCount = 7
    val bay = (w * 0.89f) / archCount
    val archWidth = bay * 0.52f
    for (index in 0 until archCount) {
        val centerX = w * 0.055f + bay * (index + 0.5f)
        arches.addPath(
            pointedArch(
                centerX = centerX,
                baseY = h,
                halfWidth = archWidth / 2,
                height = (h - arcadeTop) * 0.74f,
            ),
        )
    }

    drawPath(
        path = Path().apply { op(arcade, arches, PathOperation.Difference) },
        color = color,
    )
    drawPath(path = skyline, color = color)
}

private fun onionDome(centerX: Float, baseY: Float, radius: Float): Path = Path().apply {
    // Drum, then the onion curve, then a finial — the profile that reads as a
    // dome even at a few pixels tall.
    val drumHeight = radius * 0.18f
    addRect(
        androidx.compose.ui.geometry.Rect(
            offset = Offset(centerX - radius * 0.92f, baseY - drumHeight),
            size = Size(radius * 1.84f, drumHeight * 2),
        ),
    )
    moveTo(centerX - radius, baseY - drumHeight)
    cubicTo(
        centerX - radius, baseY - drumHeight - radius * 0.98f,
        centerX - radius * 0.70f, baseY - drumHeight - radius * 1.30f,
        centerX, baseY - drumHeight - radius * 2.00f,
    )
    cubicTo(
        centerX + radius * 0.70f, baseY - drumHeight - radius * 1.30f,
        centerX + radius, baseY - drumHeight - radius * 0.98f,
        centerX + radius, baseY - drumHeight,
    )
    close()
    addRect(
        androidx.compose.ui.geometry.Rect(
            offset = Offset(centerX - radius * 0.045f, baseY - drumHeight - radius * 2.42f),
            size = Size(radius * 0.09f, radius * 0.45f),
        ),
    )
}

private fun minaret(x: Float, shaftWidth: Float, top: Float, bottom: Float): Path = Path().apply {
    val half = shaftWidth / 2
    addRect(
        androidx.compose.ui.geometry.Rect(
            offset = Offset(x - half, top + shaftWidth * 2.4f),
            size = Size(shaftWidth, bottom - top - shaftWidth * 2.4f),
        ),
    )
    // Balcony ring two thirds of the way up.
    val balconyY = top + (bottom - top) * 0.34f
    addRect(
        androidx.compose.ui.geometry.Rect(
            offset = Offset(x - half * 2.1f, balconyY),
            size = Size(shaftWidth * 2.1f, shaftWidth * 0.75f),
        ),
    )
    addPath(onionDome(centerX = x, baseY = top + shaftWidth * 2.4f, radius = shaftWidth * 0.85f))
}

/** Two-centred pointed arch, the standard opening of a mosque arcade. */
private fun pointedArch(centerX: Float, baseY: Float, halfWidth: Float, height: Float): Path =
    Path().apply {
        val springLine = baseY - height * 0.55f
        moveTo(centerX - halfWidth, baseY)
        lineTo(centerX - halfWidth, springLine)
        cubicTo(
            centerX - halfWidth, springLine - height * 0.30f,
            centerX - halfWidth * 0.34f, springLine - height * 0.36f,
            centerX, baseY - height,
        )
        cubicTo(
            centerX + halfWidth * 0.34f, springLine - height * 0.36f,
            centerX + halfWidth, springLine - height * 0.30f,
            centerX + halfWidth, springLine,
        )
        lineTo(centerX + halfWidth, baseY)
        close()
    }
