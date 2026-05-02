package com.itsabugnotafeature.planttracker.ui.plantlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlantUiState(
    val plantWithPhotos: PlantWithPhotos,
    val nextWateringMs: Long? = null,
    val locationLabel: String? = null
) {
    val urgency: Long get() = when {
        plantWithPhotos.plant.lastWateredAt == null -> Long.MIN_VALUE
        nextWateringMs != null -> nextWateringMs
        else -> Long.MAX_VALUE
    }
}

class PlantListViewModel(private val repository: PlantRepository) : ViewModel() {

    val activePlants = repository.getActivePlantsWithPhotos()
        .combine(repository.getLocations()) { plants, locations ->
            val locationMap = locations.associateBy { it.id }
            plants.map { pw ->
                val nextWatering = repository.getNextWateringEstimate(pw.plant.id)
                val location = pw.plant.locationId?.let { locationMap[it] }
                PlantUiState(pw, nextWatering, location?.displayName)
            }.sortedBy { it.urgency }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedPlants = repository.getArchivedPlantsWithPhotos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun waterPlant(plantId: Long) {
        viewModelScope.launch { repository.waterPlant(plantId) }
    }

    fun fertilizePlant(plantId: Long) {
        viewModelScope.launch { repository.fertilizePlant(plantId) }
    }

    companion object {
        fun factory(repository: PlantRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PlantListViewModel(repository) as T
            }
        }
    }
}
