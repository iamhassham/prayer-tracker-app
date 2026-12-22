package com.salahtracker.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.salahtracker.R
import com.salahtracker.domain.model.Prayer
import com.salahtracker.domain.model.PrayerStatus
import com.salahtracker.ui.theme.SalahTheme
import com.salahtracker.ui.theme.Spacing

/**
 * One row of the prayer checklist.
 *
 * Tapping cycles the status; long-pressing (or the trailing button) opens an
 * explicit status picker, so the common case is one tap while corrections are
 * always available. Status is conveyed by a status rail, an icon, a text label
 * *and* colour, so it never depends on colour alone. The row merges into a single
 * accessibility node announcing prayer plus status.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrayerChecklistItem(
    prayer: Prayer,
    status: PrayerStatus,
    onToggle: () -> Unit,
    onEditRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gradients = SalahTheme.gradients
    val completed = status == PrayerStatus.COMPLETED
    val accent = status.accentColor()
    val animatedAccent by animateColorAsState(accent, tween(260), label = "prayerAccent")
    val tintStrength by animateFloatAsState(
        targetValue = if (completed) 1f else 0f,
        animationSpec = tween(260),
        label = "prayerTint",
    )

    val prayerName = prayer.label()
    val statusLabel = status.label()
    val rowDescription = stringResource(R.string.cd_prayer_toggle, prayerName, statusLabel)
    val shape = MaterialTheme.shapes.medium

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (completed) 8.dp else 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.10f),
            )
            .clip(shape)
            .background(gradients.cardScrim)
            .background(animatedAccent.copy(alpha = 0.10f * tintStrength))
            .border(
                width = 1.dp,
                color = if (completed) animatedAccent.copy(alpha = 0.32f) else gradients.cardStroke,
                shape = shape,
            )
            .combinedClickable(onClick = onToggle, onLongClick = onEditRequest)
            .semantics(mergeDescendants = true) { contentDescription = rowDescription }
            .heightIn(min = 72.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusRail(color = animatedAccent, prominent = completed)

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = Spacing.md, end = Spacing.sm, top = Spacing.md, bottom = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            GlyphBadge(prayer = prayer, accent = animatedAccent, emphasised = completed)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = prayerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(prayer.arabicNameRes()),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
                    )
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = animatedAccent,
                )
            }

            StatusMark(status = status, accent = animatedAccent)

            IconButton(onClick = onEditRequest) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.cd_status_menu, prayerName),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}

/** Colour bar down the leading edge: status readable from the edge of the screen. */
@Composable
private fun StatusRail(color: Color, prominent: Boolean) {
    Box(
        modifier = Modifier
            .width(if (prominent) 5.dp else 3.dp)
            .heightIn(min = 72.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        color.copy(alpha = if (prominent) 0.95f else 0.45f),
                        color.copy(alpha = if (prominent) 0.55f else 0.20f),
                    ),
                ),
            ),
    )
}

@Composable
private fun GlyphBadge(prayer: Prayer, accent: Color, emphasised: Boolean) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(
                color = accent.copy(alpha = if (emphasised) 0.18f else 0.10f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        PrayerGlyph(
            prayer = prayer,
            tint = accent,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** The check / cross / empty ring that confirms the tap landed. */
@Composable
private fun StatusMark(status: PrayerStatus, accent: Color) {
    val scale by animateFloatAsState(
        targetValue = if (status == PrayerStatus.COMPLETED) 1f else 0.86f,
        animationSpec = tween(220),
        label = "statusMarkScale",
    )
    Icon(
        imageVector = status.icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier
            .size(26.dp)
            .scale(scale),
    )
}
