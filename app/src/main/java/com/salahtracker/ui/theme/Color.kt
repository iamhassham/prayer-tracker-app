package com.salahtracker.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette: "dusk over the masjid".
 *
 * Three families, all desaturated so nothing shouts:
 *  - **Teal-green** carries the Islamic identity and acts as the primary.
 *  - **Indigo** is the night sky the gradients fall towards.
 *  - **Antique gold** appears only as a small accent, the way brass does on a
 *    mosque door — never as a fill.
 *
 * Status colours stay distinguishable for the common forms of colour vision
 * deficiency and are always paired with an icon and a text label, never used as
 * the only signal.
 */
internal object Palette {
    // Primary — teal-green
    val Teal05 = Color(0xFF02120F)
    val Teal10 = Color(0xFF032A23)
    val Teal20 = Color(0xFF074237)
    val Teal30 = Color(0xFF0B5145)
    val Teal40 = Color(0xFF0F5B4F)
    val Teal50 = Color(0xFF1A7867)
    val Teal60 = Color(0xFF38A189)
    val Teal70 = Color(0xFF5FC0A6)
    val Teal80 = Color(0xFF7ED3BC)
    val Teal90 = Color(0xFFC9E9DF)
    val Teal95 = Color(0xFFE2F3ED)

    // Secondary — antique gold, used sparingly for accents
    val Gold20 = Color(0xFF3A2C10)
    val Gold30 = Color(0xFF4A3B1B)
    val Gold40 = Color(0xFF8A6A2E)
    val Gold60 = Color(0xFFBE9B55)
    val Gold80 = Color(0xFFE5C88C)
    val Gold90 = Color(0xFFF5E6C8)

    // Tertiary — dusk indigo
    val Indigo20 = Color(0xFF16233A)
    val Indigo30 = Color(0xFF2A3A57)
    val Indigo40 = Color(0xFF445C8C)
    val Indigo80 = Color(0xFFA9C0EA)
    val Indigo90 = Color(0xFFDEE5F4)

    // Neutrals — cool-warm hybrids that sit calmly under both gradients
    val Neutral04 = Color(0xFF070C10)
    val Neutral08 = Color(0xFF0E151B)
    val Neutral12 = Color(0xFF141D24)
    val Neutral16 = Color(0xFF1B2530)
    val Neutral22 = Color(0xFF26313B)
    val Neutral30 = Color(0xFF3A464F)
    val Neutral50 = Color(0xFF6C7880)
    val Neutral60 = Color(0xFF8A959C)
    val Neutral80 = Color(0xFFC4CCCF)
    val Neutral90 = Color(0xFFE0E5E3)
    val Neutral94 = Color(0xFFECEFE9)
    val Neutral96 = Color(0xFFF2F1EA)
    val Neutral98 = Color(0xFFFAF8F3)

    // Status — muted rather than signal-bright
    val CompletedLight = Color(0xFF12664C)
    val CompletedDark = Color(0xFF7FD9B6)
    val MissedLight = Color(0xFF9E3B3B)
    val MissedDark = Color(0xFFF0AFAF)
    val PendingLight = Color(0xFF8A6A2E)
    val PendingDark = Color(0xFFE3C88A)

    val ErrorLight = Color(0xFF9E3B3B)
    val ErrorDark = Color(0xFFF0AFAF)
    val ErrorContainerLight = Color(0xFFF7E0DF)
    val ErrorContainerDark = Color(0xFF5B2222)
}

/**
 * Status colours are theme-dependent but not part of the Material scheme, so they
 * live in their own [androidx.compose.runtime.staticCompositionLocalOf]-backed
 * holder exposed via [SalahTheme].
 */
data class StatusColors(
    val completed: Color,
    val completedContainer: Color,
    val missed: Color,
    val missedContainer: Color,
    val pending: Color,
    val pendingContainer: Color,
    val untracked: Color,
)

internal val LightStatusColors = StatusColors(
    completed = Palette.CompletedLight,
    completedContainer = Color(0xFFDFF0E8),
    missed = Palette.MissedLight,
    missedContainer = Color(0xFFF8E3E2),
    pending = Palette.PendingLight,
    pendingContainer = Color(0xFFF7EDD8),
    untracked = Color(0xFFCBD4D2),
)

internal val DarkStatusColors = StatusColors(
    completed = Palette.CompletedDark,
    completedContainer = Color(0xFF103F33),
    missed = Palette.MissedDark,
    missedContainer = Color(0xFF452222),
    pending = Palette.PendingDark,
    pendingContainer = Color(0xFF3E3218),
    untracked = Palette.Neutral30,
)

/**
 * Gradients and decorative alphas for the ambient layers.
 *
 * These are brand colours rather than scheme colours: they stay fixed even when
 * Material You dynamic colour is enabled, so the app keeps one identity while
 * buttons and chips still follow the wallpaper.
 *
 * @param backdrop the full-screen wash, top to bottom
 * @param backdropGlow the soft radial bloom sitting behind the header
 * @param hero the filled gradient used on the single hero card per screen
 * @param onHero text and icon colour that stays legible on [hero]
 * @param onHeroMuted secondary text on [hero]
 * @param accent a short gradient for progress fills and rings
 * @param pattern stroke colour of the geometric lattice
 * @param silhouette fill colour of the skyline motif
 * @param cardScrim translucent card fill so the backdrop stays faintly visible
 * @param cardStroke hairline border that separates cards from the wash
 */
data class SalahGradients(
    val backdrop: List<Color>,
    val backdropGlow: Color,
    val hero: List<Color>,
    val onHero: Color,
    val onHeroMuted: Color,
    val accent: List<Color>,
    val pattern: Color,
    val silhouette: Color,
    val cardScrim: Color,
    val cardStroke: Color,
)

internal val LightGradients = SalahGradients(
    backdrop = listOf(
        Color(0xFFFBF9F4),
        Color(0xFFEFF6F2),
        Color(0xFFE8EDF7),
    ),
    backdropGlow = Palette.Teal60.copy(alpha = 0.10f),
    hero = listOf(
        Color(0xFF0F5B4F),
        Color(0xFF176B62),
        Color(0xFF2A5D7C),
    ),
    onHero = Color(0xFFF4FBF8),
    onHeroMuted = Color(0xFFBEDCD4),
    accent = listOf(Palette.Teal50, Palette.Teal60),
    pattern = Palette.Teal40.copy(alpha = 0.055f),
    silhouette = Palette.Indigo40.copy(alpha = 0.07f),
    cardScrim = Color.White.copy(alpha = 0.82f),
    cardStroke = Palette.Teal40.copy(alpha = 0.08f),
)

internal val DarkGradients = SalahGradients(
    backdrop = listOf(
        Color(0xFF070C10),
        Color(0xFF0B1620),
        Color(0xFF101C2B),
    ),
    backdropGlow = Palette.Teal60.copy(alpha = 0.14f),
    hero = listOf(
        Color(0xFF0B3B34),
        Color(0xFF0F4A48),
        Color(0xFF153651),
    ),
    onHero = Color(0xFFE6F4EF),
    onHeroMuted = Color(0xFF9CC2B8),
    accent = listOf(Palette.Teal70, Palette.Teal80),
    pattern = Palette.Teal80.copy(alpha = 0.06f),
    silhouette = Palette.Indigo80.copy(alpha = 0.06f),
    cardScrim = Color(0xFF111B23).copy(alpha = 0.80f),
    cardStroke = Palette.Teal80.copy(alpha = 0.09f),
)
