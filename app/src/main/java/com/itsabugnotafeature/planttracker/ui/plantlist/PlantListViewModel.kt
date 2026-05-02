package com.itsabugnotafeature.planttracker.ui.plantlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlantListViewModel(private val repository: PlantRepository) : ViewModel() {

    val activePlants = repository.getActivePlantsWithPhotos()
        .map { list -> list.sortedBy { it.species.commonName.lowercase() } }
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
