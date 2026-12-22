package com.salahtracker.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.salahtracker.ui.theme.SalahTheme
import com.salahtracker.ui.theme.Spacing

/**
 * The single card container used across screens.
 *
 * Deliberately translucent: the backdrop gradient and its motifs stay faintly
 * visible through every card, which is what ties the screens together. A hairline
 * border does the separating work instead of heavy elevation, and the shadow is
 * soft and wide rather than tight and dark.
 */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.lg),
    shape: Shape = MaterialTheme.shapes.large,
    elevation: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val gradients = SalahTheme.gradients

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.10f),
            )
            .clip(shape)
            .background(gradients.cardScrim)
            .border(1.dp, gradients.cardStroke, shape)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (title != null || subtitle != null) {
            CardHeader(title = title, subtitle = subtitle, icon = icon)
        }
        content()
    }
}

@Composable
private fun CardHeader(title: String?, subtitle: String?, icon: ImageVector?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            title?.let {
                Text(text = it, style = MaterialTheme.typography.titleMedium)
            }
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * The one saturated element per screen: a gradient-filled card used for the piece
 * of information the screen exists to show. Restricting the gradient fill to a
 * single card per screen is what keeps the rest of the interface calm.
 */
@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    contentPadding: PaddingValues = PaddingValues(Spacing.xl),
    content: @Composable ColumnScope.() -> Unit,
) {
    val gradients = SalahTheme.gradients

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.18f),
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = gradients.hero,
                    start = Offset.Zero,
                    end = Offset.Infinite,
                ),
            ),
    ) {
        HeroOrnament()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            content = content,
        )
    }
}

/**
 * Light falling into the hero card from its top-right corner, plus a faint star
 * outline. Drawn behind the content so it never competes with the numbers.
 */
@Composable
private fun BoxScope.HeroOrnament() {
    val gradients = SalahTheme.gradients
    Canvas(modifier = Modifier.matchParentSize()) {
        val bloom = size.minDimension * 0.9f
        val corner = Offset(size.width * 0.94f, 0f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(gradients.onHero.copy(alpha = 0.12f), Color.Transparent),
                center = corner,
                radius = bloom,
            ),
            radius = bloom,
            center = corner,
        )
        drawPath(
            path = eightPointStarPath(
                center = Offset(size.width * 0.88f, size.height * 0.24f),
                outer = size.minDimension * 0.30f,
                inner = size.minDimension * 0.145f,
            ),
            color = gradients.onHero.copy(alpha = 0.10f),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}
