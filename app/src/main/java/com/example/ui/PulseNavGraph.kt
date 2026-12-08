package com.example.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.activity.ActivityRoute
import com.example.ui.components.BottomNavTab
import com.example.ui.components.BottomPillNav
import com.example.ui.insights.InsightsRoute
import com.example.ui.onboarding.OnboardingRoute
import com.example.ui.profile.ProfileRoute
import com.example.ui.theme.rememberReducedMotion
import com.example.ui.today.TodayRoute
import kotlinx.serialization.Serializable

@Serializable
sealed interface PulseDestination {
    @Serializable
    data object Onboarding : PulseDestination

    @Serializable
    data object Today : PulseDestination

    @Serializable
    data object Activity : PulseDestination

    @Serializable
    data object Insights : PulseDestination

    @Serializable
    data object Profile : PulseDestination
}

@Composable
fun PulseAppRoot(
    onboardingCompleted: Boolean,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val reducedMotion = rememberReducedMotion()

    val tabs = listOf<BottomNavTab<PulseDestination>>(
        BottomNavTab(
            route = PulseDestination.Today,
            label = stringResource(R.string.nav_today),
            icon = Icons.Outlined.Home,
            selectedIcon = Icons.Rounded.Home,
            testTag = "nav_tab_today",
        ),
        BottomNavTab(
            route = PulseDestination.Activity,
            label = stringResource(R.string.nav_activity),
            icon = Icons.Outlined.BarChart,
            selectedIcon = Icons.Rounded.BarChart,
            testTag = "nav_tab_activity",
        ),
        BottomNavTab(
            route = PulseDestination.Insights,
            label = stringResource(R.string.nav_insights),
            icon = Icons.Outlined.Insights,
            selectedIcon = Icons.Rounded.Insights,
            testTag = "nav_tab_insights",
        ),
        BottomNavTab(
            route = PulseDestination.Profile,
            label = stringResource(R.string.nav_profile),
            icon = Icons.Outlined.Person,
            selectedIcon = Icons.Rounded.Person,
            testTag = "nav_tab_profile",
        ),
    )

    val selectedTabRoute: PulseDestination = when {
        currentDest?.hasRoute(PulseDestination.Activity::class) == true -> PulseDestination.Activity
        currentDest?.hasRoute(PulseDestination.Insights::class) == true -> PulseDestination.Insights
        currentDest?.hasRoute(PulseDestination.Profile::class) == true -> PulseDestination.Profile
        else -> PulseDestination.Today
    }

    val showBottomBar = currentDest != null &&
        !currentDest.hasRoute(PulseDestination.Onboarding::class)

    val startDestination: PulseDestination = if (onboardingCompleted) {
        PulseDestination.Today
    } else {
        PulseDestination.Onboarding
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            if (showBottomBar) {
                BottomPillNav(
                    tabs = tabs,
                    selectedRoute = selectedTabRoute,
                    onTabSelected = { target ->
                        navController.navigate(target) {
                            popUpTo(PulseDestination.Today) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding: PaddingValues ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (reducedMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(animationSpec = tween(220)) +
                        slideInHorizontally(animationSpec = tween(220)) { it / 16 }
                }
            },
            exitTransition = {
                if (reducedMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(animationSpec = tween(180)) +
                        slideOutHorizontally(animationSpec = tween(180)) { -it / 16 }
                }
            },
            popEnterTransition = {
                if (reducedMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(animationSpec = tween(220)) +
                        slideInHorizontally(animationSpec = tween(220)) { -it / 16 }
                }
            },
            popExitTransition = {
                if (reducedMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(animationSpec = tween(180)) +
                        slideOutHorizontally(animationSpec = tween(180)) { it / 16 }
                }
            },
        ) {
            composable<PulseDestination.Onboarding> {
                OnboardingRoute(
                    onFinished = {
                        navController.navigate(PulseDestination.Today) {
                            popUpTo(PulseDestination.Onboarding) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable<PulseDestination.Today> {
                TodayRoute(contentPadding = innerPadding)
            }
            composable<PulseDestination.Activity> {
                ActivityRoute(contentPadding = innerPadding)
            }
            composable<PulseDestination.Insights> {
                InsightsRoute(contentPadding = innerPadding)
            }
            composable<PulseDestination.Profile> {
                ProfileRoute(contentPadding = innerPadding)
            }
        }
    }
}
