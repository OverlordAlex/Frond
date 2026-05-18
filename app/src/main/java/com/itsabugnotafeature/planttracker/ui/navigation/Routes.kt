package com.itsabugnotafeature.planttracker.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object PlantListRoute

@Serializable
data class PlantDetailRoute(val plantId: Long = 0L)

@Serializable
data class MeasurementEntryRoute(val plantId: Long, val measurementId: Long = 0L)

@Serializable
data class HealthCheckRoute(val plantId: Long)

@Serializable
object DebugLogRoute

@Serializable
object SettingsRoute

@Serializable
object SpeciesExplorerRoute

@Serializable
object InsightsRoute

@Serializable
object AchievementsRoute
