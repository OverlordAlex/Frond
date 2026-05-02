package com.itsabugnotafeature.planttracker.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object PlantListRoute

@Serializable
data class PlantDetailRoute(val plantId: Long = 0L)

@Serializable
data class MeasurementEntryRoute(val plantId: Long)
