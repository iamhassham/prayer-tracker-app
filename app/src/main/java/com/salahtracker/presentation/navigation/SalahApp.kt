package com.salahtracker.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.salahtracker.presentation.components.AppBackdrop
import com.salahtracker.ui.theme.SalahTheme

/**
 * App shell: the ambient backdrop, the nav graph on top of it, and a translucent
 * bottom bar.
 *
 * Every destination is one tap away, and switching tabs pops back to the start
 * destination while saving each tab's state, so the user never accumulates a deep
 * back stack. The Scaffold itself is transparent — the backdrop behind it is what
 * paints the screen, which is how the gradient stays continuous under the bar.
 */
@Composable
fun SalahApp(
    snackbarHostState: SnackbarHostState,
    navController: NavHostController = rememberNavController(),
    homeContent: @Composable () -> Unit,
    calendarContent: @Composable () -> Unit,
    statisticsContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = Destination.fromRoute(backStackEntry?.destination?.route) ?: Destination.START

    AppBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = { SalahNavigationBar(current = current, navController = navController) },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Destination.START.route,
                    // A short cross-fade keeps tab switches calm; no sliding, which
                    // would fight the bottom bar's implied hierarchy.
                    enterTransition = { fadeIn(tween(FADE_MS)) },
                    exitTransition = { fadeOut(tween(FADE_MS)) },
                    popEnterTransition = { fadeIn(tween(FADE_MS)) },
                    popExitTransition = { fadeOut(tween(FADE_MS)) },
                ) {
                    composable(Destination.HOME.route) { homeContent() }
                    composable(Destination.CALENDAR.route) { calendarContent() }
                    composable(Destination.STATISTICS.route) { statisticsContent() }
                    composable(Destination.SETTINGS.route) { settingsContent() }
                }
            }
        }
    }
}

@Composable
private fun SalahNavigationBar(current: Destination, navController: NavHostController) {
    val gradients = SalahTheme.gradients

    Box {
        // Hairline that separates the bar from the content without a hard edge.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(gradients.cardStroke)
                .align(Alignment.TopCenter),
        )
        NavigationBar(
            containerColor = gradients.cardScrim,
            tonalElevation = 0.dp,
            windowInsets = NavigationBarDefaults.windowInsets,
        ) {
            Destination.entries.forEach { destination ->
                val selected = destination == current
                NavigationBarItem(
                    selected = selected,
                    onClick = { if (!selected) navController.navigateToTab(destination) },
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(destination.labelRes)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

private fun NavHostController.navigateToTab(destination: Destination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private const val FADE_MS = 180
