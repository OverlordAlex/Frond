package com.itsabugnotafeature.planttracker.ui.navigation

import android.app.Application
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import com.itsabugnotafeature.planttracker.ui.debug.DebugLogScreen
import com.itsabugnotafeature.planttracker.ui.debug.DebugLogViewModel
import com.itsabugnotafeature.planttracker.ui.healthcheck.HealthCheckScreen
import com.itsabugnotafeature.planttracker.ui.healthcheck.HealthCheckViewModel
import com.itsabugnotafeature.planttracker.ui.settings.SettingsScreen
import com.itsabugnotafeature.planttracker.ui.settings.SettingsViewModel
import com.itsabugnotafeature.planttracker.ui.measurement.MeasurementScreen
import com.itsabugnotafeature.planttracker.ui.measurement.MeasurementViewModel
import com.itsabugnotafeature.planttracker.ui.plantdetail.PlantDetailScreen
import com.itsabugnotafeature.planttracker.ui.plantdetail.PlantDetailViewModel
import com.itsabugnotafeature.planttracker.ui.plantlist.PlantListScreen
import com.itsabugnotafeature.planttracker.ui.plantlist.PlantListViewModel
import com.itsabugnotafeature.planttracker.ui.insights.InsightsScreen
import com.itsabugnotafeature.planttracker.ui.insights.InsightsViewModel
import com.itsabugnotafeature.planttracker.ui.achievements.MilestonesScreen
import com.itsabugnotafeature.planttracker.ui.achievements.MilestonesViewModel
import com.itsabugnotafeature.planttracker.ui.speciesexplorer.SpeciesExplorerScreen
import com.itsabugnotafeature.planttracker.ui.speciesexplorer.SpeciesExplorerViewModel

private fun NavHostController.safePopBackStack() {
    if (previousBackStackEntry != null) {
        popBackStack()
    }
}

@Composable
fun PlantTrackerNavGraph(
    navController: NavHostController = rememberNavController(),
    repository: PlantRepository,
    deepLinkPlantId: Long? = null
) {
    val application = LocalContext.current.applicationContext as Application

    androidx.compose.runtime.LaunchedEffect(deepLinkPlantId) {
        if (deepLinkPlantId != null) {
            navController.navigate(PlantDetailRoute(plantId = deepLinkPlantId))
        }
    }

    val slideIn = slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(300))
    val slideOut = slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(300))
    val slideInReverse = slideInHorizontally(tween(300)) { -it / 3 } + fadeIn(tween(300))
    val slideOutReverse = slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(300))

    NavHost(
        navController = navController,
        startDestination = PlantListRoute,
        enterTransition = { slideIn },
        exitTransition = { slideOutReverse },
        popEnterTransition = { slideInReverse },
        popExitTransition = { slideOut }
    ) {
        composable<PlantListRoute> { backStackEntry ->
            val scrollToTop = backStackEntry.savedStateHandle.remove<Boolean>("scrollToTop") ?: false
            val vm: PlantListViewModel = viewModel(
                factory = PlantListViewModel.factory(application, repository)
            )
            PlantListScreen(
                viewModel = vm,
                scrollToTop = scrollToTop,
                onPlantClick = { plantId ->
                    navController.navigate(PlantDetailRoute(plantId = plantId))
                },
                onAddPlant = {
                    navController.currentBackStackEntry
                        ?.savedStateHandle?.set("scrollToTop", true)
                    navController.navigate(PlantDetailRoute())
                },
                onTitleClick = {
                    if (ApiKeyStore.isDebugMode(application)) {
                        navController.navigate(DebugLogRoute)
                    }
                },
                onSettings = {
                    navController.navigate(SettingsRoute)
                },
                onSpeciesExplorer = {
                    navController.navigate(SpeciesExplorerRoute)
                },
                onInsights = {
                    navController.navigate(InsightsRoute)
                }
            )
        }
        composable<PlantDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PlantDetailRoute>()
            val vm: PlantDetailViewModel = viewModel(
                factory = PlantDetailViewModel.factory(application, repository, route.plantId)
            )
            PlantDetailScreen(
                viewModel = vm,
                onNavigateBack = { navController.safePopBackStack() },
                onNavigateToMeasurements = { plantId ->
                    navController.navigate(MeasurementEntryRoute(plantId = plantId))
                },
                onNavigateToHealthCheck = { plantId ->
                    navController.navigate(HealthCheckRoute(plantId = plantId))
                },
                onEditMeasurement = { plantId, measurementId ->
                    navController.navigate(MeasurementEntryRoute(plantId = plantId, measurementId = measurementId))
                }
            )
        }
        composable<MeasurementEntryRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<MeasurementEntryRoute>()
            val vm: MeasurementViewModel = viewModel(
                factory = MeasurementViewModel.factory(application, repository, route.plantId, route.measurementId)
            )
            MeasurementScreen(
                viewModel = vm,
                onNavigateBack = { navController.safePopBackStack() }
            )
        }
        composable<HealthCheckRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<HealthCheckRoute>()
            val vm: HealthCheckViewModel = viewModel(
                factory = HealthCheckViewModel.factory(application, repository, route.plantId)
            )
            HealthCheckScreen(
                viewModel = vm,
                onNavigateBack = { navController.safePopBackStack() }
            )
        }
        composable<DebugLogRoute> {
            val vm: DebugLogViewModel = viewModel(
                factory = DebugLogViewModel.factory(repository)
            )
            DebugLogScreen(
                viewModel = vm,
                onNavigateBack = { navController.safePopBackStack() }
            )
        }
        composable<SpeciesExplorerRoute> {
            val vm: SpeciesExplorerViewModel = viewModel(
                factory = SpeciesExplorerViewModel.factory(application, repository)
            )
            SpeciesExplorerScreen(
                viewModel = vm,
                onNavigateBack = { navController.safePopBackStack() }
            )
        }
        composable<InsightsRoute> {
            val vm: InsightsViewModel = viewModel(
                factory = InsightsViewModel.factory(application, repository)
            )
            InsightsScreen(
                viewModel = vm,
                onNavigateBack = { navController.safePopBackStack() },
                onNavigateToAchievements = { navController.navigate(AchievementsRoute) },
                onNavigateToPlant = { plantId -> navController.navigate(PlantDetailRoute(plantId = plantId)) }
            )
        }
        composable<AchievementsRoute> {
            val vm: MilestonesViewModel = viewModel(
                factory = MilestonesViewModel.factory(application, repository)
            )
            MilestonesScreen(
                viewModel = vm,
                onNavigateBack = { navController.safePopBackStack() }
            )
        }
        composable<SettingsRoute> {
            val vm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(application, repository)
            )
            SettingsScreen(
                viewModel = vm,
                onNavigateBack = { navController.safePopBackStack() }
            )
        }
    }
}
