package com.salahtracker.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.salahtracker.R

/**
 * The four top-level destinations. Kept as an enum so the bottom bar, the nav
 * graph and the back-stack logic cannot drift apart.
 */
enum class Destination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Outlined.Home),
    CALENDAR("calendar", R.string.nav_calendar, Icons.Outlined.CalendarMonth),
    STATISTICS("statistics", R.string.nav_statistics, Icons.Outlined.QueryStats),
    SETTINGS("settings", R.string.nav_settings, Icons.Outlined.Settings),
    ;

    companion object {
        val START: Destination = HOME

        fun fromRoute(route: String?): Destination? = entries.firstOrNull { it.route == route }
    }
}
