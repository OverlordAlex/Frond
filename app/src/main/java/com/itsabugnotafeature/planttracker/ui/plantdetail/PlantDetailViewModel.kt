package com.itsabugnotafeature.planttracker.ui.plantdetail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlantDetailViewModel(
    private val repository: PlantRepository,
    private val plantId: Long
) : ViewModel() {

    val isNewPlant = plantId == 0L

    var isEditing by mutableStateOf(isNewPlant)
        private set

    val plantWithPhotos: StateFlow<PlantWithPhotos?> = if (isNewPlant) {
        MutableStateFlow(null)
    } else {
        repository.getPlantWithPhotos(plantId)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    }

    val measurements: StateFlow<List<Measurement>> = if (isNewPlant) {
        MutableStateFlow(emptyList())
    } else {
        repository.getMeasurements(plantId)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    }

    val wateringEvents: StateFlow<List<WateringEvent>> = if (isNewPlant) {
        MutableStateFlow(emptyList())
    } else {
        repository.getWateringEvents(plantId)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    }

    val locations = repository.getLocations()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Form fields
    var scientificName by mutableStateOf("")
    var commonName by mutableStateOf("")
    var localName by mutableStateOf("")
    var selectedLocationId by mutableStateOf<Long?>(null)
    var soilType by mutableStateOf("")
    var toxicity by mutableStateOf("")
    var potSizeCm by mutableStateOf("")
    var notes by mutableStateOf("")

    private val _pendingPhotoPaths = mutableStateListOf<String>()
    val pendingPhotoPaths: List<String> get() = _pendingPhotoPaths

    init {
        if (!isNewPlant) {
            viewModelScope.launch {
                plantWithPhotos.filterNotNull().first().let { pw ->
                    prefillForm(pw.plant)
                }
            }
        }
    }

    private fun prefillForm(plant: Plant) {
        scientificName = plant.scientificName
        commonName = plant.commonName
        localName = plant.localName ?: ""
        selectedLocationId = plant.locationId
        soilType = plant.soilType ?: ""
        toxicity = plant.toxicity ?: ""
        potSizeCm = plant.potSizeCm?.toString() ?: ""
        notes = plant.notes ?: ""
    }

    fun startEditing() {
        plantWithPhotos.value?.let { prefillForm(it.plant) }
        isEditing = true
    }

    fun cancelEditing() {
        isEditing = false
        _pendingPhotoPaths.clear()
    }

    fun addPendingPhoto(path: String) {
        _pendingPhotoPaths.add(path)
    }

    fun removePendingPhoto(path: String) {
        _pendingPhotoPaths.remove(path)
    }

    fun addPhotosToExistingPlant(paths: List<String>) {
        viewModelScope.launch {
            paths.forEach { path ->
                repository.addPhoto(PlantPhoto(plantId = plantId, uri = path))
            }
        }
    }

    fun deleteExistingPhoto(photo: PlantPhoto) {
        viewModelScope.launch { repository.deletePhoto(photo) }
    }

    fun savePlant(onSaved: () -> Unit) {
        viewModelScope.launch {
            val potSize = potSizeCm.toFloatOrNull()
            if (isNewPlant) {
                val plant = Plant(
                    scientificName = scientificName,
                    commonName = commonName,
                    localName = localName.ifBlank { null },
                    locationId = selectedLocationId,
                    soilType = soilType.ifBlank { null },
                    toxicity = toxicity.ifBlank { null },
                    potSizeCm = potSize,
                    notes = notes.ifBlank { null }
                )
                val newId = repository.addPlant(plant)
                _pendingPhotoPaths.forEach { path ->
                    repository.addPhoto(PlantPhoto(plantId = newId, uri = path))
                }
            } else {
                val existing = plantWithPhotos.value?.plant ?: return@launch
                val updated = existing.copy(
                    scientificName = scientificName,
                    commonName = commonName,
                    localName = localName.ifBlank { null },
                    locationId = selectedLocationId,
                    soilType = soilType.ifBlank { null },
                    toxicity = toxicity.ifBlank { null },
                    potSizeCm = potSize,
                    notes = notes.ifBlank { null }
                )
                repository.updatePlant(updated)
                _pendingPhotoPaths.forEach { path ->
                    repository.addPhoto(PlantPhoto(plantId = plantId, uri = path))
                }
                _pendingPhotoPaths.clear()
                isEditing = false
            }
            onSaved()
        }
    }

    fun addLocation(name: String) {
        viewModelScope.launch { repository.addLocation(name) }
    }

    companion object {
        fun factory(repository: PlantRepository, plantId: Long) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PlantDetailViewModel(repository, plantId) as T
                }
            }
    }
}
