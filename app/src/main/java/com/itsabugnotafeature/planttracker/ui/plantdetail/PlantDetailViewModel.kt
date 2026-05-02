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
import com.itsabugnotafeature.planttracker.data.entity.Species
import com.itsabugnotafeature.planttracker.data.entity.Toxicity
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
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

    // Species form fields
    var commonName by mutableStateOf("")
    var scientificName by mutableStateOf("")
    var selectedToxicity by mutableStateOf(Toxicity.UNKNOWN)
    var fetchedLocalNames by mutableStateOf<Map<String, String>>(emptyMap())
    private var selectedSpeciesId by mutableStateOf<Long?>(null)

    // Plant form fields
    var selectedLocationId by mutableStateOf<Long?>(null)
    var soilType by mutableStateOf("")
    var potDiameterCm by mutableStateOf("")
    var potDepthCm by mutableStateOf("")
    var outerPotDescription by mutableStateOf("")
    var lastRepottedAt by mutableStateOf<Long?>(null)
    var notes by mutableStateOf("")

    var isLookingUp by mutableStateOf(false)
        private set

    var lookupFailed by mutableStateOf(false)

    private val _pendingPhotoPaths = mutableStateListOf<String>()
    val pendingPhotoPaths: List<String> get() = _pendingPhotoPaths

    val isArchived: Boolean get() = plantWithPhotos.value?.plant?.archivedAt != null

    val hasUnsavedData: Boolean get() =
        scientificName.isNotBlank() || commonName.isNotBlank() ||
        selectedLocationId != null || soilType.isNotBlank() || notes.isNotBlank() ||
        potDiameterCm.isNotBlank() || potDepthCm.isNotBlank() ||
        outerPotDescription.isNotBlank() || _pendingPhotoPaths.isNotEmpty()

    val hasChanges: Boolean get() {
        val pw = plantWithPhotos.value ?: return false
        val plant = pw.plant
        val species = pw.species
        return commonName != species.commonName ||
            scientificName != species.scientificName ||
            selectedToxicity != Toxicity.fromDbValue(species.toxicity) ||
            selectedLocationId != plant.locationId ||
            soilType != (plant.soilType ?: "") ||
            potDiameterCm != (plant.potDiameterCm?.toString() ?: "") ||
            potDepthCm != (plant.potDepthCm?.toString() ?: "") ||
            outerPotDescription != (plant.outerPotDescription ?: "") ||
            lastRepottedAt != plant.lastRepottedAt ||
            notes != (plant.notes ?: "") ||
            _pendingPhotoPaths.isNotEmpty()
    }

    // Species autocomplete
    private val _commonNameQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val speciesSuggestions: StateFlow<List<Species>> = _commonNameQuery
        .flatMapLatest { query ->
            if (query.length >= 2) repository.searchSpecies(query) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onCommonNameChanged(value: String) {
        commonName = value
        _commonNameQuery.value = value
    }

    fun selectSpecies(species: Species) {
        selectedSpeciesId = species.id
        commonName = species.commonName
        scientificName = species.scientificName
        selectedToxicity = Toxicity.fromDbValue(species.toxicity)
        fetchedLocalNames = species.localNames
        _commonNameQuery.value = ""
    }

    init {
        if (!isNewPlant) {
            viewModelScope.launch {
                plantWithPhotos.filterNotNull().first().let { pw ->
                    prefillForm(pw)
                }
            }
        }
    }

    private fun prefillForm(pw: PlantWithPhotos) {
        val plant = pw.plant
        val species = pw.species
        commonName = species.commonName
        scientificName = species.scientificName
        selectedToxicity = Toxicity.fromDbValue(species.toxicity)
        fetchedLocalNames = species.localNames
        selectedSpeciesId = species.id
        selectedLocationId = plant.locationId
        soilType = plant.soilType ?: ""
        potDiameterCm = plant.potDiameterCm?.toString() ?: ""
        potDepthCm = plant.potDepthCm?.toString() ?: ""
        outerPotDescription = plant.outerPotDescription ?: ""
        lastRepottedAt = plant.lastRepottedAt
        notes = plant.notes ?: ""
    }

    fun startEditing() {
        plantWithPhotos.value?.let { prefillForm(it) }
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
            val speciesId = repository.findOrCreateSpecies(
                scientificName = scientificName,
                commonName = commonName,
                toxicity = selectedToxicity.name,
                localNames = fetchedLocalNames
            )

            val diameter = potDiameterCm.toFloatOrNull()
            val depth = potDepthCm.toFloatOrNull()
            var repottedAt = lastRepottedAt

            if (isNewPlant) {
                if (diameter != null || depth != null) repottedAt = repottedAt ?: System.currentTimeMillis()
                val plant = Plant(
                    speciesId = speciesId,
                    locationId = selectedLocationId,
                    soilType = soilType.ifBlank { null },
                    potDiameterCm = diameter,
                    potDepthCm = depth,
                    outerPotDescription = outerPotDescription.ifBlank { null },
                    lastRepottedAt = repottedAt,
                    notes = notes.ifBlank { null }
                )
                val newId = repository.addPlant(plant, "${scientificName.trim()} (${commonName.trim()})")
                _pendingPhotoPaths.forEach { repository.addPhoto(PlantPhoto(plantId = newId, uri = it)) }
            } else {
                val existing = plantWithPhotos.value?.plant ?: return@launch
                val potChanged = existing.potDiameterCm != diameter || existing.potDepthCm != depth
                if (potChanged && (diameter != null || depth != null)) {
                    repottedAt = System.currentTimeMillis()
                }
                val updated = existing.copy(
                    speciesId = speciesId,
                    locationId = selectedLocationId,
                    soilType = soilType.ifBlank { null },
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

    fun lookupLocalNames() {
        val name = scientificName.trim()
        if (name.isBlank()) return
        isLookingUp = true
        viewModelScope.launch {
            try {
                val names = withContext(Dispatchers.IO) {
                    val encoded = URLEncoder.encode(name, "UTF-8")
                    val searchUrl = "https://www.wikidata.org/w/api.php" +
                        "?action=wbsearchentities&search=$encoded&language=en&format=json&type=item"
                    val searchJson = JSONObject(URL(searchUrl).readText())
                    val results = searchJson.getJSONArray("search")
                    if (results.length() == 0) return@withContext null
                    val entityId = results.getJSONObject(0).getString("id")

                    val entityUrl = "https://www.wikidata.org/w/api.php" +
                        "?action=wbgetentities&ids=$entityId&props=labels&format=json"
                    val entityJson = JSONObject(URL(entityUrl).readText())
                    val labels = entityJson.getJSONObject("entities")
                        .getJSONObject(entityId).getJSONObject("labels")
                    val nameMap = mutableMapOf<String, String>()
                    labels.keys().forEach { lang ->
                        nameMap[lang] = labels.getJSONObject(lang).getString("value")
                    }
                    nameMap
                }
                if (!names.isNullOrEmpty()) {
                    fetchedLocalNames = names
                    selectedSpeciesId?.let { id ->
                        repository.updateSpeciesLocalNames(id, names)
                    }
                } else {
                    lookupFailed = true
                }
            } catch (_: Exception) {
                lookupFailed = true
            } finally {
                isLookingUp = false
            }
        }
    }

    fun addLocation(room: String, spot: String?) {
        viewModelScope.launch {
            val id = repository.addLocation(room, spot)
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
