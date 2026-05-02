package com.itsabugnotafeature.planttracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import com.itsabugnotafeature.planttracker.ui.measurement.MeasurementScreen
import com.itsabugnotafeature.planttracker.ui.measurement.MeasurementViewModel
import com.itsabugnotafeature.planttracker.ui.plantdetail.PlantDetailScreen
import com.itsabugnotafeature.planttracker.ui.plantdetail.PlantDetailViewModel
import com.itsabugnotafeature.planttracker.ui.plantlist.PlantListScreen
import com.itsabugnotafeature.planttracker.ui.plantlist.PlantListViewModel

@Composable
fun PlantTrackerNavGraph(
    navController: NavHostController = rememberNavController(),
    repository: PlantRepository
) {
    NavHost(navController = navController, startDestination = PlantListRoute) {
        composable<PlantListRoute> {
            val vm: PlantListViewModel = viewModel(
                factory = PlantListViewModel.factory(repository)
            )
            PlantListScreen(
                viewModel = vm,
                onPlantClick = { plantId ->
                    navController.navigate(PlantDetailRoute(plantId = plantId))
                },
                onAddPlant = {
                    navController.navigate(PlantDetailRoute())
                }
            )
        }
        composable<PlantDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PlantDetailRoute>()
            val vm: PlantDetailViewModel = viewModel(
                factory = PlantDetailViewModel.factory(repository, route.plantId)
            )
            PlantDetailScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMeasurements = { plantId ->
                    navController.navigate(MeasurementEntryRoute(plantId = plantId))
                }
            )
        }
        composable<MeasurementEntryRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<MeasurementEntryRoute>()
            val vm: MeasurementViewModel = viewModel(
                factory = MeasurementViewModel.factory(repository, route.plantId)
            )
            MeasurementScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
