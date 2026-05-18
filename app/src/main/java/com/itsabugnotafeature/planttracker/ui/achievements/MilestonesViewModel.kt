package com.itsabugnotafeature.planttracker.ui.achievements

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MilestonesViewModel(
    private val repository: PlantRepository
) : ViewModel() {

    private val _milestones = MutableStateFlow<List<MilestoneProgress>>(emptyList())
    val milestones: StateFlow<List<MilestoneProgress>> = _milestones

    var expandedMilestoneId by mutableStateOf<String?>(null)
        private set

    private val _expandedEvents = MutableStateFlow<List<MilestoneEvent>>(emptyList())
    val expandedEvents: StateFlow<List<MilestoneEvent>> = _expandedEvents

    private var cachedPlants: List<PlantWithPhotos> = emptyList()
    private var cachedMeasurements: List<Measurement> = emptyList()
    private var cachedWatering: List<WateringEvent> = emptyList()

    init {
        viewModelScope.launch {
            cachedPlants = repository.getActivePlantsWithPhotos().first()
            val archived = repository.getArchivedPlantsWithPhotos().first()
            cachedMeasurements = repository.getAllActivePlantMeasurements()
            cachedWatering = repository.getAllActiveWateringEvents()

            val all = MilestoneDefs.computeAll(cachedPlants, cachedMeasurements, cachedWatering, archived)
            _milestones.value = all.sortedWith(
                compareBy<MilestoneProgress> { it.isComplete }
                    .thenByDescending { it.fraction }
            )
        }
    }

    fun toggleExpanded(milestoneId: String) {
        if (expandedMilestoneId == milestoneId) {
            expandedMilestoneId = null
            _expandedEvents.value = emptyList()
        } else {
            expandedMilestoneId = milestoneId
            _expandedEvents.value = MilestoneDefs.computeEvents(
                milestoneId, cachedPlants, cachedMeasurements, cachedWatering
            )
        }
    }

    companion object {
        fun factory(application: Application, repository: PlantRepository) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    MilestonesViewModel(repository) as T
            }
    }
}
