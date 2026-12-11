package com.blueprintdesign.prayerreminder.ui.navigation

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.blueprintdesign.prayerreminder.ui.home.HomeScreen
import com.blueprintdesign.prayerreminder.ui.location.LocationPickerScreen
import com.blueprintdesign.prayerreminder.ui.onboarding.OnboardingScreen
import com.blueprintdesign.prayerreminder.ui.qibla.QiblaScreen
import com.blueprintdesign.prayerreminder.ui.reliability.ReliabilityScreen
import com.blueprintdesign.prayerreminder.ui.settings.SettingsScreen
import com.blueprintdesign.prayerreminder.ui.timetable.TimetableScreen
import com.blueprintdesign.prayerreminder.ui.theme.LocalReduceMotion
import kotlinx.serialization.Serializable

@Serializable object OnboardingRoute
@Serializable object HomeRoute
@Serializable object TimetableRoute
@Serializable object SettingsRoute
@Serializable object LocationRoute
@Serializable object ReliabilityRoute
@Serializable object QiblaRoute

@Composable
fun AppNavHost(onboardingDone: Boolean, navController: NavHostController = rememberNavController()) {
    // Decided once; finishing onboarding then navigates explicitly.
    val start: Any = remember { if (onboardingDone) HomeRoute else OnboardingRoute }
    LaunchedEffect(onboardingDone) {
        if (onboardingDone && navController.currentDestination?.hasRouteCompat(OnboardingRoute) == true) {
            navController.navigate(HomeRoute) { popUpTo(OnboardingRoute) { inclusive = true } }
        }
    }
    val reduceMotion = LocalReduceMotion.current
    NavHost(
        navController = navController,
        startDestination = start,
        enterTransition = { if (reduceMotion) fadeIn(snap()) else fadeIn(tween(250)) },
        exitTransition = { if (reduceMotion) fadeOut(snap()) else fadeOut(tween(200)) },
    ) {
        composable<OnboardingRoute> {
            OnboardingScreen(onChangeLocation = { navController.navigate(LocationRoute) })
        }
        composable<HomeRoute> {
            HomeScreen(
                onOpenTimetable = { navController.navigate(TimetableRoute) },
                onOpenQibla = { navController.navigate(QiblaRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onOpenReliability = { navController.navigate(ReliabilityRoute) },
            )
        }
        composable<TimetableRoute> { TimetableScreen(onBack = navController::popBackStack) }
        composable<SettingsRoute> {
            SettingsScreen(
                onBack = navController::popBackStack,
                onOpenLocation = { navController.navigate(LocationRoute) },
                onOpenReliability = { navController.navigate(ReliabilityRoute) },
            )
        }
        composable<LocationRoute> { LocationPickerScreen(onBack = navController::popBackStack) }
        composable<ReliabilityRoute> { ReliabilityScreen(onBack = navController::popBackStack) }
        composable<QiblaRoute> { QiblaScreen(onBack = navController::popBackStack) }
    }
}

private fun androidx.navigation.NavDestination.hasRouteCompat(route: Any): Boolean =
    hasRoute(route::class)
