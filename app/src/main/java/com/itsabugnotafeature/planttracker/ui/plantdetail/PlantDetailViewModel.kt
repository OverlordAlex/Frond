package com.itsabugnotafeature.planttracker.ui.plantdetail

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.data.api.CareDataService
import com.itsabugnotafeature.planttracker.data.api.CatalogEntry
import com.itsabugnotafeature.planttracker.data.api.HouseplantCatalog
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.OccupantEvent
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantOccupant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.entity.Species
import com.itsabugnotafeature.planttracker.data.entity.Toxicity
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository

import com.itsabugnotafeature.planttracker.ui.widget.updateAllWidgets
import com.itsabugnotafeature.planttracker.util.titleCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import kotlin.math.roundToInt

data class SeasonalCareAction(
    val icon: String,
    val label: String,
    val detail: String? = null
)

data class SeasonalSchedule(
    val spring: List<SeasonalCareAction> = emptyList(),
    val summer: List<SeasonalCareAction> = emptyList(),
    val autumn: List<SeasonalCareAction> = emptyList(),
    val winter: List<SeasonalCareAction> = emptyList()
)

private enum class CareSeason {
    SPRING, SUMMER, AUTUMN, WINTER
}

private fun CareSeason.months(): Set<Int> = when (this) {
    CareSeason.SPRING -> setOf(3, 4, 5)
    CareSeason.SUMMER -> setOf(6, 7, 8)
    CareSeason.AUTUMN -> setOf(9, 10, 11)
    CareSeason.WINTER -> setOf(12, 1, 2)
}

private fun monthToCareSeason(month1Based: Int): CareSeason = when (month1Based) {
    in 3..5 -> CareSeason.SPRING
    in 6..8 -> CareSeason.SUMMER
    in 9..11 -> CareSeason.AUTUMN
    else -> CareSeason.WINTER
}

private fun MutableMap<CareSeason, MutableList<SeasonalCareAction>>.addDistinct(
    season: CareSeason,
    action: SeasonalCareAction
) {
    val list = getOrPut(season) { mutableListOf() }
    if (!list.any { it.icon == action.icon && it.label == action.label }) {
        list.add(action)
    }
}

private fun seasonsFromCareText(text: String?): Set<CareSeason> {
    if (text.isNullOrBlank()) return emptySet()
    val l = text.lowercase()
    val out = mutableSetOf<CareSeason>()
    if ("spring" in l) out.add(CareSeason.SPRING)
    if ("summer" in l) out.add(CareSeason.SUMMER)
    if ("fall" in l || "autumn" in l) out.add(CareSeason.AUTUMN)
    if ("winter" in l) out.add(CareSeason.WINTER)
    return out
}

private fun parseBloomCalendarMonths(raw: String?): Set<Int> {
    val monthNames = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    return raw?.split(",")?.mapNotNull { token ->
        val t = token.trim().lowercase()
        monthNames.indexOfFirst { t.startsWith(it) }.takeIf { it >= 0 }?.plus(1)
            ?: t.toIntOrNull()?.coerceIn(1, 12)
    }?.toSet() ?: emptySet()
}

private fun averageEventGapDays(events: List<WateringEvent>, type: String, seasonMonths: Set<Int>): Int? {
    val cal = Calendar.getInstance()
    val sorted = events.filter { it.type == type }
        .filter {
            cal.timeInMillis = it.timestamp
            seasonMonths.contains(cal.get(Calendar.MONTH) + 1)
        }
        .sortedBy { it.timestamp }
    if (sorted.size < 2) return null
    val gaps = sorted.zipWithNext().map { (a, b) -> (b.timestamp - a.timestamp) / 86400000.0 }
    val avg = gaps.average()
    if (!avg.isFinite() || avg <= 0) return null
    return avg.roundToInt().coerceAtLeast(1)
}

class PlantDetailViewModel(
    application: Application,
    private val repository: PlantRepository,
    private val plantId: Long
) : AndroidViewModel(application) {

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

    private val _seasonalSchedule = MutableStateFlow<SeasonalSchedule?>(null)
    val seasonalSchedule: StateFlow<SeasonalSchedule?> = _seasonalSchedule

    val floweringEvents: StateFlow<List<OccupantEvent>> = if (isNewPlant) {
        MutableStateFlow(emptyList())
    } else {
        repository.getFloweringEventsForPlant(plantId)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    }

    private val _latestOccupantHeight = MutableStateFlow<OccupantEvent?>(null)
    val latestOccupantHeight: StateFlow<OccupantEvent?> = _latestOccupantHeight

    private val _occupantsWithDetails = MutableStateFlow<List<com.itsabugnotafeature.planttracker.data.entity.OccupantWithDetails>>(emptyList())
    val occupantsWithDetails: StateFlow<List<com.itsabugnotafeature.planttracker.data.entity.OccupantWithDetails>> = _occupantsWithDetails

    val locations = repository.getLocations()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Species form fields
    var commonName by mutableStateOf("")
    var scientificName by mutableStateOf("")
    var careAliasName by mutableStateOf("")
    var selectedToxicity by mutableStateOf(Toxicity.UNKNOWN)
    var fetchedLocalNames by mutableStateOf<Map<String, String>>(emptyMap())
    private var selectedSpeciesId by mutableStateOf<Long?>(null)
    private var selectedCatalogEntry: CatalogEntry? = null

    // Plant form fields
    var selectedLocationId by mutableStateOf<Long?>(null)
    var soilType by mutableStateOf("")
    var potDiameterCm by mutableStateOf("")
    var potDepthCm by mutableStateOf("")
    var outerPotDescription by mutableStateOf("")
    var potName by mutableStateOf("")
    var repottedYear by mutableStateOf<Int?>(null)
    var repottedMonth by mutableStateOf<Int?>(null)
    var notes by mutableStateOf("")
    var acquiredYear by mutableStateOf<Int?>(null)
    var acquiredMonth by mutableStateOf<Int?>(null)
    var selectedPlacement by mutableStateOf<String?>(null)

    var soilTypeSuggestions by mutableStateOf<List<String>>(emptyList())
        private set
    var outerPotSuggestions by mutableStateOf<List<String>>(emptyList())
        private set
    var potNameSuggestions by mutableStateOf<List<String>>(emptyList())
        private set

    init {
        viewModelScope.launch {
            soilTypeSuggestions = repository.getDistinctSoilTypes()
            outerPotSuggestions = repository.getDistinctOuterPotDescriptions()
            potNameSuggestions = repository.getDistinctPotNames()
        }
    }

    fun autofillFromPotName(name: String) {
        viewModelScope.launch {
            repository.getFirstPlantByPotName(name)?.let { ref ->
                selectedLocationId = ref.locationId
                soilType = ref.soilType ?: ""
                potDiameterCm = ref.potDiameterCm?.toString() ?: ""
                potDepthCm = ref.potDepthCm?.toString() ?: ""
                outerPotDescription = ref.outerPotDescription ?: ""
            }
        }
    }

    var isLookingUp by mutableStateOf(false)
        private set

    var lookupFailed by mutableStateOf(false)

    var isFetchingCareData by mutableStateOf(false)
        private set
    var careDataFetchFailed by mutableStateOf(false)
        private set
    var careDataFetchError by mutableStateOf<String?>(null)
        private set
    var careDataFetchSucceeded by mutableStateOf(false)
        private set

    private val _pendingPhotoPaths = mutableStateListOf<String>()
    val pendingPhotoPaths: List<String> get() = _pendingPhotoPaths

    val isArchived: Boolean get() = plantWithPhotos.value?.plant?.archivedAt != null

    val hasUnsavedData: Boolean get() =
        scientificName.isNotBlank() || commonName.isNotBlank() ||
        selectedLocationId != null || soilType.isNotBlank() || notes.isNotBlank() ||
        potDiameterCm.isNotBlank() || potDepthCm.isNotBlank() ||
        outerPotDescription.isNotBlank() || potName.isNotBlank() ||
        _pendingPhotoPaths.isNotEmpty()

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
            potName != (plant.potName ?: "") ||
            repottedYear != plant.lastRepottedAt?.let { java.util.Calendar.getInstance().apply { timeInMillis = it }.get(java.util.Calendar.YEAR) } ||
            repottedMonth != plant.lastRepottedAt?.let { java.util.Calendar.getInstance().apply { timeInMillis = it }.get(java.util.Calendar.MONTH) + 1 } ||
            notes != (plant.notes ?: "") ||
            selectedPlacement != plant.placement ||
            _pendingPhotoPaths.isNotEmpty()
    }

    // Species autocomplete from DB + local catalog
    private val _commonNameQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val speciesSuggestions: StateFlow<List<Species>> = _commonNameQuery
        .flatMapLatest { query ->
            if (query.length >= 2) repository.searchSpecies(query) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _catalogSuggestions = MutableStateFlow<List<CatalogEntry>>(emptyList())
    val catalogSuggestions: StateFlow<List<CatalogEntry>> = _catalogSuggestions

    fun onCommonNameChanged(value: String) {
        commonName = value
        _commonNameQuery.value = value
        if (value.length >= 2) {
            val catalog = HouseplantCatalog.getInstance(getApplication())
            _catalogSuggestions.value = catalog.searchByName(value, limit = 5)
        } else {
            _catalogSuggestions.value = emptyList()
        }
    }

    fun selectSpecies(species: Species) {
        selectedSpeciesId = species.id
        commonName = species.commonName
        scientificName = species.scientificName
        selectedToxicity = Toxicity.fromDbValue(species.toxicity)
        fetchedLocalNames = species.localNames
        _commonNameQuery.value = ""
        _catalogSuggestions.value = emptyList()
    }

    fun selectCatalogEntry(entry: CatalogEntry) {
        scientificName = entry.pid
        val catalog = HouseplantCatalog.getInstance(getApplication())
        val knownCommon = catalog.getCommonName(entry.pid)
        commonName = if (entry.name.equals(entry.pid, ignoreCase = true) && knownCommon != null)
            knownCommon else entry.name
        selectedCatalogEntry = entry
        _commonNameQuery.value = ""
        _catalogSuggestions.value = emptyList()
    }

    init {
        if (!isNewPlant) {
            viewModelScope.launch {
                plantWithPhotos.filterNotNull().first().let { pw ->
                    prefillForm(pw)
                }
            }
            viewModelScope.launch {
                val occId = repository.getFirstOccupantId(plantId)
                if (occId != null) {
                    _latestOccupantHeight.value = repository.getLatestHeight(occId)
                }
            }
            viewModelScope.launch {
                _occupantsWithDetails.value = repository.getOccupantsWithDetails(plantId)
            }
            viewModelScope.launch {
                combine(plantWithPhotos, wateringEvents) { pw, events ->
                    if (pw == null) null else buildSeasonalSchedule(pw, events)
                }.collect { _seasonalSchedule.value = it }
            }
        }
    }

    private fun prefillForm(pw: PlantWithPhotos) {
        val plant = pw.plant
        val species = pw.species
        commonName = species.commonName
        scientificName = species.scientificName
        careAliasName = species.careAliasName ?: ""
        selectedToxicity = Toxicity.fromDbValue(species.toxicity)
        fetchedLocalNames = species.localNames
        selectedSpeciesId = species.id
        selectedLocationId = plant.locationId
        soilType = plant.soilType ?: ""
        potDiameterCm = plant.potDiameterCm?.toString() ?: ""
        potDepthCm = plant.potDepthCm?.toString() ?: ""
        outerPotDescription = plant.outerPotDescription ?: ""
        potName = plant.potName ?: ""
        plant.lastRepottedAt?.let { ts ->
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = ts }
            repottedYear = cal.get(java.util.Calendar.YEAR)
            repottedMonth = cal.get(java.util.Calendar.MONTH) + 1
        }
        notes = plant.notes ?: ""
        selectedPlacement = plant.placement
        plant.acquiredAt?.let { ts ->
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = ts }
            acquiredYear = cal.get(java.util.Calendar.YEAR)
            acquiredMonth = cal.get(java.util.Calendar.MONTH) + 1
        }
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
            val occupantId = repository.getFirstOccupantId(plantId)
            paths.forEach {
                val takenAt = com.itsabugnotafeature.planttracker.util.extractExifDateFromFile(it)
                repository.addPhoto(PlantPhoto(plantId = plantId, occupantId = occupantId, uri = it, takenAt = takenAt))
            }
        }
    }

    fun deleteExistingPhoto(photo: PlantPhoto) {
        viewModelScope.launch { repository.deletePhoto(photo) }
    }

    fun deleteMeasurement(measurement: Measurement) {
        viewModelScope.launch { repository.deleteMeasurement(measurement) }
    }

    fun deleteWateringEvent(event: WateringEvent) {
        viewModelScope.launch {
            repository.deleteWateringEvent(event)
            updateAllWidgets(getApplication())
        }
    }

    fun deleteFloweringEvent(event: OccupantEvent) {
        viewModelScope.launch {
            repository.deleteOccupantEvent(event)
        }
    }

    val fertilizerNames: StateFlow<Map<Long, String>> =
        repository.getFertilizersIncludingArchived()
            .map { list -> list.associate { it.id to it.displayName } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val availableFertilizers: StateFlow<List<com.itsabugnotafeature.planttracker.data.entity.Fertilizer>> =
        repository.getFertilizers()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun updateEventFertilizer(eventId: Long, fertilizerId: Long) {
        viewModelScope.launch { repository.updateEventFertilizer(eventId, fertilizerId) }
    }

    var potNameRequiredError by mutableStateOf(false)

    fun savePlant(onSaved: () -> Unit) {
        if (scientificName.isBlank() || commonName.isBlank()) {
            showValidationErrors = true
            return
        }
        showValidationErrors = false
        potNameRequiredError = false
        viewModelScope.launch {
            val speciesId = repository.findOrCreateSpecies(
                scientificName = scientificName.trim().titleCase(),
                commonName = commonName.trim().titleCase(),
                toxicity = selectedToxicity.name,
                localNames = fetchedLocalNames
            )

            selectedCatalogEntry?.let { entry ->
                val species = repository.getSpeciesById(speciesId)
                if (species != null && species.autoDescription == null) {
                    val catalog = HouseplantCatalog.getInstance(getApplication())
                    val prefilled = CareDataService.prefillFromCatalog(species, entry, catalog.getToxicity(entry.pid))
                    repository.updateSpecies(prefilled)
                }
            }

            val aliasValue = careAliasName.trim().ifBlank { null }
            var aliasChanged = false
            repository.getSpeciesById(speciesId)?.let { sp ->
                if (sp.careAliasName != aliasValue) {
                    repository.updateSpecies(sp.copy(
                        careAliasName = aliasValue,
                        careDataFetchedAt = null,
                        minLightLux = null,
                        maxLightLux = null,
                        minTempC = null,
                        maxTempC = null,
                        minHumidity = null,
                        maxHumidity = null,
                        minSoilMoisture = null,
                        maxSoilMoisture = null,
                        autoDescription = null
                    ))
                    aliasChanged = true
                }
            }

            val diameter = potDiameterCm.toFloatOrNull()
            val depth = potDepthCm.toFloatOrNull()
            var repottedAt = repottedYear?.let { y ->
                val m = (repottedMonth ?: 1) - 1
                java.util.Calendar.getInstance().apply {
                    set(y, m, 1, 0, 0, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
            }

            val acquiredAtMs = acquiredYear?.let { y ->
                val m = (acquiredMonth ?: 1) - 1
                java.util.Calendar.getInstance().apply {
                    set(y, m, 1, 0, 0, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
            }

            val normalizedSoil = soilType.ifBlank { null }?.titleCase()
            val normalizedOuterPot = outerPotDescription.ifBlank { null }?.titleCase()

            if (isNewPlant) {
                val plant = Plant(
                    speciesId = speciesId,
                    locationId = selectedLocationId,
                    soilType = normalizedSoil,
                    potDiameterCm = diameter,
                    potDepthCm = depth,
                    outerPotDescription = normalizedOuterPot,
                    lastRepottedAt = repottedAt,
                    notes = notes.ifBlank { null },
                    acquiredAt = acquiredAtMs,
                    potName = potName.ifBlank { null },
                    placement = selectedPlacement
                )
                val newId = repository.addPlant(plant, "${scientificName.trim()} (${commonName.trim()})")
                val occupantId = repository.addOccupant(PlantOccupant(
                    plantId = newId,
                    speciesId = speciesId,
                    acquiredAt = acquiredAtMs
                ))
                _pendingPhotoPaths.forEach {
                    val takenAt = com.itsabugnotafeature.planttracker.util.extractExifDateFromFile(it)
                    repository.addPhoto(PlantPhoto(plantId = newId, occupantId = occupantId, uri = it, takenAt = takenAt))
                }
                backgroundFetchCareData(speciesId, newId)
            } else {
                val existing = plantWithPhotos.value?.plant ?: return@launch
                val occCount = repository.getOccupantCount(plantId)
                if (occCount > 1 && potName.isBlank()) {
                    potNameRequiredError = true
                    return@launch
                }
                val potChanged = existing.potDiameterCm != diameter || existing.potDepthCm != depth
                if (potChanged && (diameter != null || depth != null)) {
                    val now = java.util.Calendar.getInstance()
                    repottedYear = now.get(java.util.Calendar.YEAR)
                    repottedMonth = now.get(java.util.Calendar.MONTH) + 1
                    repottedAt = now.timeInMillis
                }
                val updated = existing.copy(
                    speciesId = speciesId,
                    locationId = selectedLocationId,
                    soilType = normalizedSoil,
                    potDiameterCm = diameter,
                    potDepthCm = depth,
                    outerPotDescription = normalizedOuterPot,
                    lastRepottedAt = repottedAt,
                    notes = notes.ifBlank { null },
                    acquiredAt = acquiredAtMs,
                    potName = potName.ifBlank { null },
                    placement = selectedPlacement
                )
                repository.updatePlant(updated, "${scientificName.trim()} (${commonName.trim().titleCase()})")
                val firstOccupantId = repository.getFirstOccupantId(plantId)
                _pendingPhotoPaths.forEach {
                    val takenAt = com.itsabugnotafeature.planttracker.util.extractExifDateFromFile(it)
                    repository.addPhoto(PlantPhoto(plantId = plantId, occupantId = firstOccupantId, uri = it, takenAt = takenAt))
                }
                _pendingPhotoPaths.clear()
                if (aliasChanged) {
                    backgroundFetchCareData(speciesId, plantId)
                }
                isEditing = false
            }
            updateAllWidgets(getApplication())
            onSaved()
        }
    }

    fun fetchCareData() {
        val speciesId = selectedSpeciesId ?: plantWithPhotos.value?.species?.id ?: return
        val context = getApplication<Application>()
        isFetchingCareData = true
        careDataFetchFailed = false
        careDataFetchError = null
        careDataFetchSucceeded = false
        viewModelScope.launch {
            try {
                var species = repository.getSpeciesById(speciesId) ?: run {
                    Log.w("PlantDetail", "Species $speciesId not found in DB")
                    return@launch
                }

                val catalog = HouseplantCatalog.getInstance(context)
                val lookupName = species.careAliasName ?: species.scientificName
                val baseName = com.itsabugnotafeature.planttracker.data.api.stripVariety(lookupName)
                val catalogEntry = catalog.findByPid(lookupName)
                    ?: baseName?.let { catalog.findByPid(it) }
                    ?: catalog.findByPid(species.scientificName)
                if (catalogEntry != null) {
                    species = CareDataService.prefillFromCatalog(species, catalogEntry, catalog.getToxicity(catalogEntry.pid))
                }

                if (ApiKeyStore.hasAnyKeys(context)) {
                    val careService = ApiKeyStore.buildCareDataService(context)
                    species = careService.fetchAndMerge(species)
                } else {
                    species = species.copy(careDataFetchedAt = System.currentTimeMillis())
                }

                val original = repository.getSpeciesById(speciesId)
                val hasNewData = species.copy(careDataFetchedAt = original?.careDataFetchedAt) != original
                if (hasNewData) {
                    repository.updateSpecies(species)
                    repository.touchPlant(plantId)
                    repository.logAuditEvent(
                        plantId, "CARE_DATA_UPDATED",
                        species.scientificName
                    )
                    careDataFetchSucceeded = true
                } else {
                    careDataFetchFailed = true
                }
            } catch (e: com.itsabugnotafeature.planttracker.data.api.RateLimitException) {
                Log.w("PlantDetail", "Rate limited: ${e.message}")
                careDataFetchError = e.message
            } catch (e: Exception) {
                Log.e("PlantDetail", "Care data fetch failed", e)
                careDataFetchFailed = true
            } finally {
                isFetchingCareData = false
            }
        }
    }

    // GlobalScope intentional: this fetch must survive the user navigating away from
    // the detail screen (e.g. after adding a new plant). viewModelScope would cancel
    // the coroutine when the ViewModel is cleared, losing the care data fetch.
    @OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
    private fun backgroundFetchCareData(speciesId: Long, plantId: Long) {
        val context = getApplication<Application>()
        kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) {
            try {
                var species = repository.getSpeciesById(speciesId) ?: return@launch
                if (species.careDataFetchedAt != null) return@launch

                val catalog = HouseplantCatalog.getInstance(context)
                val lookupName = species.careAliasName ?: species.scientificName
                val baseName = com.itsabugnotafeature.planttracker.data.api.stripVariety(lookupName)
                val catalogEntry = catalog.findByPid(lookupName)
                    ?: baseName?.let { catalog.findByPid(it) }
                    ?: catalog.findByPid(species.scientificName)
                if (catalogEntry != null) {
                    species = CareDataService.prefillFromCatalog(species, catalogEntry, catalog.getToxicity(catalogEntry.pid))
                    Log.d("PlantDetail", "Pre-filled from catalog using '${lookupName}'")
                }

                if (ApiKeyStore.hasAnyKeys(context)) {
                    val careService = ApiKeyStore.buildCareDataService(context)
                    species = careService.fetchAndMerge(species)
                } else {
                    species = species.copy(careDataFetchedAt = System.currentTimeMillis())
                }

                repository.updateSpecies(species)
                repository.touchPlant(plantId)
                repository.logAuditEvent(plantId, "CARE_DATA_UPDATED", species.scientificName)
                Log.d("PlantDetail", "Care data updated for '${species.scientificName}'")
            } catch (e: Exception) {
                Log.d("PlantDetail", "Background care data fetch failed: ${e.message}")
            }
        }
    }

    fun skipCareData() {
        val speciesId = selectedSpeciesId ?: plantWithPhotos.value?.species?.id ?: return
        viewModelScope.launch {
            repository.skipCareData(speciesId)
            Log.d("PlantDetail", "Care data permanently skipped for species $speciesId")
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

    fun addLocation(room: String, spot: String?, isOutdoors: Boolean = false, sunExposure: String? = null, windowDirection: String? = null) {
        viewModelScope.launch {
            val id = repository.addLocation(room.trim().titleCase(), spot?.let { it.trim().titleCase() }, isOutdoors, sunExposure, windowDirection)
            selectedLocationId = id
        }
    }

    fun updateLocation(location: com.itsabugnotafeature.planttracker.data.entity.Location) {
        viewModelScope.launch {
            repository.updateLocation(location)
        }
    }

    fun archivePlant(reason: String, cause: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.archivePlant(plantId, reason, cause)
            updateAllWidgets(getApplication())
            onDone()
        }
    }

    fun unarchivePlant() {
        viewModelScope.launch {
            repository.unarchivePlant(plantId)
            updateAllWidgets(getApplication())
        }
    }

    private fun buildSeasonalSchedule(pw: PlantWithPhotos, events: List<WateringEvent>): SeasonalSchedule {
        val species = pw.species
        val plant = pw.plant
        val ctx = getApplication<Application>()
        val bySeason = mutableMapOf<CareSeason, MutableList<SeasonalCareAction>>()

        for (season in CareSeason.entries) {
            val months = season.months()
            averageEventGapDays(events, WateringEvent.TYPE_WATERED, months)?.let { days ->
                bySeason.addDistinct(
                    season,
                    SeasonalCareAction("water", "Water every ~$days days")
                )
            }
        }

        val fertNoteSeasons = seasonsFromCareText(species.fertilizationNotes)
        for (season in CareSeason.entries) {
            val months = season.months()
            val fertAvg = averageEventGapDays(events, WateringEvent.TYPE_FERTILIZED, months)
            val wantsFertNote = season in fertNoteSeasons
            when {
                fertAvg != null -> bySeason.addDistinct(
                    season,
                    SeasonalCareAction(
                        "fertilize",
                        "Fertilize ~every $fertAvg days",
                        detail = if (wantsFertNote) species.fertilizationNotes?.take(120) else null
                    )
                )
                wantsFertNote -> bySeason.addDistinct(
                    season,
                    SeasonalCareAction(
                        "fertilize",
                        "Fertilize",
                        detail = species.fertilizationNotes?.take(120)
                    )
                )
            }
        }

        val bloomMonths = parseBloomCalendarMonths(species.bloomMonths)
        if (bloomMonths.isNotEmpty()) {
            for (season in CareSeason.entries) {
                if (bloomMonths.any { monthToCareSeason(it) == season }) {
                    bySeason.addDistinct(
                        season,
                        SeasonalCareAction("bloom", "Likely blooming", species.bloomMonths)
                    )
                }
            }
        }

        val growthFast = species.growthRate?.contains("fast", ignoreCase = true) == true
        val twoYearsMs = 2L * 365 * 24 * 60 * 60 * 1000
        val repotStale = plant.lastRepottedAt?.let { System.currentTimeMillis() - it > twoYearsMs } == true
        if (growthFast || repotStale) {
            val detail = buildList {
                if (growthFast) add("Fast-growing species")
                if (repotStale) add("Last repotted over 2 years ago")
            }.joinToString("; ")
            val label = when {
                growthFast && repotStale -> "Repot (spring ideal)"
                growthFast -> "Repot in spring"
                else -> "Consider repotting"
            }
            bySeason.addDistinct(CareSeason.SPRING, SeasonalCareAction("repot", label, detail))
        }

        val pruneNoteSeasons = seasonsFromCareText(species.pruningNotes)
        for (season in CareSeason.entries) {
            if (season in pruneNoteSeasons) {
                bySeason.addDistinct(
                    season,
                    SeasonalCareAction("prune", "Pruning season", species.pruningNotes?.take(120))
                )
            }
        }

        val lat = ApiKeyStore.getUserLatitude(ctx)
        val minTemp = species.minTempC
        if (minTemp != null && minTemp > 5f && !lat.isNaN()) {
            val northern = ApiKeyStore.getUserHemisphere(ctx) != "south"
            val outdoorMonths = if (northern) setOf(5, 6, 7, 8, 9) else setOf(11, 12, 1, 2, 3)
            val detail = if (northern) "Typical frost-free window (May–Sep)"
            else "Warmer months (Nov–Mar)"
            for (season in CareSeason.entries) {
                if (season.months().intersect(outdoorMonths).isNotEmpty()) {
                    bySeason.addDistinct(
                        season,
                        SeasonalCareAction("move", "Outdoor-friendly window", detail)
                    )
                }
            }
        }

        return SeasonalSchedule(
            spring = bySeason[CareSeason.SPRING].orEmpty(),
            summer = bySeason[CareSeason.SUMMER].orEmpty(),
            autumn = bySeason[CareSeason.AUTUMN].orEmpty(),
            winter = bySeason[CareSeason.WINTER].orEmpty()
        )
    }

    companion object {
        fun factory(application: Application, repository: PlantRepository, plantId: Long) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PlantDetailViewModel(application, repository, plantId) as T
                }
            }
    }
}
