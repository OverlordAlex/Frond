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
import com.itsabugnotafeature.planttracker.data.entity.Toxicity
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

class PlantDetailViewModel(
    private val repository: PlantRepository,
    private val plantId: Long
) : ViewModel() {

    val isNewPlant = plantId == 0L

    var isEditing by mutableStateOf(isNewPlant)
        private set

    var showValidationErrors by mutableStateOf(false)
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

    var scientificName by mutableStateOf("")
    var commonName by mutableStateOf("")
    var localName by mutableStateOf("")
    var selectedLocationId by mutableStateOf<Long?>(null)
    var soilType by mutableStateOf("")
    var selectedToxicity by mutableStateOf(Toxicity.UNKNOWN)
    var potDiameterCm by mutableStateOf("")
    var potDepthCm by mutableStateOf("")
    var outerPotDescription by mutableStateOf("")
    var lastRepottedAt by mutableStateOf<Long?>(null)
    var notes by mutableStateOf("")

    var isLookingUp by mutableStateOf(false)
        private set

    private val _pendingPhotoPaths = mutableStateListOf<String>()
    val pendingPhotoPaths: List<String> get() = _pendingPhotoPaths

    val isArchived: Boolean get() = plantWithPhotos.value?.plant?.archivedAt != null

    val hasUnsavedData: Boolean get() =
        scientificName.isNotBlank() || commonName.isNotBlank() || localName.isNotBlank() ||
        selectedLocationId != null || soilType.isNotBlank() || notes.isNotBlank() ||
        potDiameterCm.isNotBlank() || potDepthCm.isNotBlank() ||
        outerPotDescription.isNotBlank() || _pendingPhotoPaths.isNotEmpty()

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
        selectedToxicity = Toxicity.fromDbValue(plant.toxicity)
        potDiameterCm = plant.potDiameterCm?.toString() ?: ""
        potDepthCm = plant.potDepthCm?.toString() ?: ""
        outerPotDescription = plant.outerPotDescription ?: ""
        lastRepottedAt = plant.lastRepottedAt
        notes = plant.notes ?: ""
    }

    fun startEditing() {
        plantWithPhotos.value?.let { prefillForm(it.plant) }
        showValidationErrors = false
        isEditing = true
    }

    fun cancelEditing() {
        isEditing = false
        showValidationErrors = false
        _pendingPhotoPaths.clear()
    }

    fun addPendingPhoto(path: String) { _pendingPhotoPaths.add(path) }
    fun removePendingPhoto(path: String) { _pendingPhotoPaths.remove(path) }

    fun addPhotosToExistingPlant(paths: List<String>) {
        viewModelScope.launch {
            paths.forEach { repository.addPhoto(PlantPhoto(plantId = plantId, uri = it)) }
        }
    }

    fun deleteExistingPhoto(photo: PlantPhoto) {
        viewModelScope.launch { repository.deletePhoto(photo) }
    }

    fun deleteMeasurement(measurement: Measurement) {
        viewModelScope.launch { repository.deleteMeasurement(measurement) }
    }

    fun deleteWateringEvent(event: WateringEvent) {
        viewModelScope.launch { repository.deleteWateringEvent(event) }
    }

    fun savePlant(onSaved: () -> Unit) {
        if (scientificName.isBlank() || commonName.isBlank()) {
            showValidationErrors = true
            return
        }
        showValidationErrors = false
        viewModelScope.launch {
            val diameter = potDiameterCm.toFloatOrNull()
            val depth = potDepthCm.toFloatOrNull()
            var repottedAt = lastRepottedAt
            if (isNewPlant) {
                if (diameter != null || depth != null) repottedAt = repottedAt ?: System.currentTimeMillis()
                val plant = Plant(
                    scientificName = scientificName.trim(),
                    commonName = commonName.trim(),
                    localName = localName.ifBlank { null },
                    locationId = selectedLocationId,
                    soilType = soilType.ifBlank { null },
                    toxicity = selectedToxicity.name,
                    potDiameterCm = diameter,
                    potDepthCm = depth,
                    outerPotDescription = outerPotDescription.ifBlank { null },
                    lastRepottedAt = repottedAt,
                    notes = notes.ifBlank { null }
                )
                val newId = repository.addPlant(plant)
                _pendingPhotoPaths.forEach { repository.addPhoto(PlantPhoto(plantId = newId, uri = it)) }
            } else {
                val existing = plantWithPhotos.value?.plant ?: return@launch
                val potChanged = existing.potDiameterCm != diameter || existing.potDepthCm != depth
                if (potChanged && (diameter != null || depth != null)) {
                    repottedAt = System.currentTimeMillis()
                }
                val updated = existing.copy(
                    scientificName = scientificName.trim(),
                    commonName = commonName.trim(),
                    localName = localName.ifBlank { null },
                    locationId = selectedLocationId,
                    soilType = soilType.ifBlank { null },
                    toxicity = selectedToxicity.name,
                    potDiameterCm = diameter,
                    potDepthCm = depth,
                    outerPotDescription = outerPotDescription.ifBlank { null },
                    lastRepottedAt = repottedAt,
                    notes = notes.ifBlank { null }
                )
                repository.updatePlant(updated)
                _pendingPhotoPaths.forEach { repository.addPhoto(PlantPhoto(plantId = plantId, uri = it)) }
                _pendingPhotoPaths.clear()
                isEditing = false
            }
            onSaved()
        }
    }

    fun lookupLocalName() {
        val name = scientificName.trim()
        if (name.isBlank()) return
        isLookingUp = true
        viewModelScope.launch {
            try {
                val deLabel = withContext(Dispatchers.IO) {
                    val encoded = URLEncoder.encode(name, "UTF-8")
                    val searchUrl = "https://www.wikidata.org/w/api.php" +
                        "?action=wbsearchentities&search=$encoded&language=en&format=json&type=item"
                    val searchJson = JSONObject(URL(searchUrl).readText())
                    val results = searchJson.getJSONArray("search")
                    if (results.length() == 0) return@withContext null
                    val entityId = results.getJSONObject(0).getString("id")

                    val entityUrl = "https://www.wikidata.org/w/api.php" +
                        "?action=wbgetentities&ids=$entityId&languages=de&props=labels&format=json"
                    val entityJson = JSONObject(URL(entityUrl).readText())
                    val labels = entityJson.getJSONObject("entities")
                        .getJSONObject(entityId).getJSONObject("labels")
                    if (labels.has("de")) labels.getJSONObject("de").getString("value") else null
                }
                if (deLabel != null) localName = deLabel
            } catch (_: Exception) {
            } finally {
                isLookingUp = false
            }
        }
    }

    fun addLocation(name: String) {
        viewModelScope.launch {
            val id = repository.addLocation(name)
            selectedLocationId = id
        }
    }

    fun archivePlant(reason: String, cause: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.archivePlant(plantId, reason, cause)
            onDone()
        }
    }

    fun unarchivePlant() {
        viewModelScope.launch { repository.unarchivePlant(plantId) }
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
