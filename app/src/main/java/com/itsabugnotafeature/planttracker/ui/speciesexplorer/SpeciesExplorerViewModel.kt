package com.itsabugnotafeature.planttracker.ui.speciesexplorer

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.ai.GeminiNanoHelper
import com.itsabugnotafeature.planttracker.ai.NanoAvailability
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.data.api.CatalogEntry
import com.itsabugnotafeature.planttracker.data.api.HouseplantCatalog

import com.itsabugnotafeature.planttracker.data.dao.SpeciesWithCount
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import com.itsabugnotafeature.planttracker.util.LightCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ExplorerTab { GALLERY, NEEDS, MAP, DISCOVER }
enum class GroupBy { NONE, REGION, FAMILY }

enum class LightLevel(val label: String, val range: IntRange, val luxRange: IntRange) {
    LOW("Low", 0..3, 0..2500),
    MEDIUM("Medium", 4..6, 2500..15000),
    BRIGHT("Bright", 7..10, 15000..60000)
}

enum class HumidityLevel(val label: String, val range: IntRange, val percentRange: IntRange) {
    DRY("Dry", 0..3, 0..30),
    NORMAL("Normal", 4..6, 30..60),
    HUMID("Humid", 7..10, 60..100)
}

data class DiscoverResult(
    val scientificName: String,
    val commonName: String?,
    val family: String?,
    val familyCommonName: String?,
    val imageUrl: String?,
    val catalog: CatalogEntry? = null,
    val toxicity: String? = null,
    val isOwned: Boolean = false
) {
    val displayName: String get() =
        (commonName ?: scientificName).split(" ").joinToString(" ") {
            it.replaceFirstChar { c -> c.uppercase() }
        }
}

class SpeciesExplorerViewModel(
    val application: Application,
    private val repository: PlantRepository
) : ViewModel() {

    var selectedTab by mutableStateOf(ExplorerTab.GALLERY)
    var selectedMapRegion by mutableStateOf<String?>(null)
    var selectedMapSpeciesId by mutableStateOf<Long?>(null)

    private val _groupBy = MutableStateFlow(GroupBy.NONE)
    var groupBy: GroupBy
        get() = _groupBy.value
        set(value) { _groupBy.value = value }

    val speciesList: StateFlow<List<SpeciesWithCount>> =
        repository.getSpeciesWithPlantCounts()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val groupedSpecies: StateFlow<Map<String, List<SpeciesWithCount>>> =
        combine(speciesList, _groupBy) { list, group ->
            when (group) {
                GroupBy.NONE -> mapOf("" to list)
                GroupBy.REGION -> list.groupBy { it.nativeRegion?.extractContinent() ?: "Unknown" }
                    .toSortedMap()
                GroupBy.FAMILY -> list.groupBy {
                    it.familyCommonName ?: it.family ?: "Unknown"
                }.toSortedMap()
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val regionCounts: StateFlow<Map<String, Int>> = speciesList.map { list ->
        val counts = mutableMapOf<String, Int>()
        list.forEach { sp ->
            val region = sp.nativeRegion?.extractContinent() ?: return@forEach
            region.split(", ").forEach { r ->
                counts[r] = (counts[r] ?: 0) + 1
            }
        }
        counts
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val stats: StateFlow<ExplorerStats> = speciesList.map { list ->
        val regions = list.mapNotNull { it.nativeRegion?.extractContinent() }.distinct()
        val families = list.mapNotNull { it.family }.distinct()
        ExplorerStats(
            totalSpecies = list.size,
            totalPlants = list.sumOf { it.plantCount },
            regions = regions.size,
            families = families.size
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ExplorerStats())

    // Actual measurement averages per species (keyed by species ID)
    private val _speciesActuals = MutableStateFlow<Map<Long, SpeciesActuals>>(emptyMap())
    val speciesActuals: StateFlow<Map<Long, SpeciesActuals>> = _speciesActuals.asStateFlow()

    init {
        viewModelScope.launch {
            val plants = repository.getActivePlantsWithPhotos().first()
            val measurements = repository.getAllActivePlantMeasurements()
            val byPlant = measurements.groupBy { it.plantId }
            val latitude = ApiKeyStore.getUserLatitude(application)
            val windowDir = ApiKeyStore.getWindowDirection(application)

            val actuals = mutableMapOf<Long, SpeciesActuals>()
            plants.groupBy { it.species.id }.forEach { (speciesId, speciesPlants) ->
                val allVals = speciesPlants.flatMap { pwp ->
                    byPlant[pwp.plant.id]
                        ?.sortedByDescending { it.measuredAt }
                        ?.take(5) ?: emptyList()
                }
                if (allVals.isEmpty()) return@forEach
                val avgLight = allVals.mapNotNull { it.light }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                val estimatedDli = if (avgLight != null && !latitude.isNaN() && windowDir.isNotEmpty()) {
                    LightCalculator.estimateDli(avgLight, latitude, windowDir)
                        ?.let { (lo, hi) -> (lo + hi) / 2f }
                } else null
                actuals[speciesId] = SpeciesActuals(
                    moisture = allVals.mapNotNull { it.soilMoisture }.takeIf { it.isNotEmpty() }?.average()?.let { it * 10f }?.toFloat(),
                    light = avgLight,
                    temp = allVals.mapNotNull { it.airTemperature }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                    ph = allVals.mapNotNull { it.ph }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                    humidity = allVals.mapNotNull { it.humidity }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                    dli = estimatedDli
                )
            }
            _speciesActuals.value = actuals
        }
    }

    // --- Discover tab state ---
    var discoverMode by mutableIntStateOf(0) // 0=By Name, 1=By Parameter, 2=By Room
    var discoverLightFrom by mutableIntStateOf(1)
    var discoverLightTo by mutableIntStateOf(1)
    var discoverHumidityFrom by mutableIntStateOf(1)
    var discoverHumidityTo by mutableIntStateOf(1)
    var discoverMinTemp by mutableFloatStateOf(10f)
    var discoverPetSafe by mutableStateOf(false)
    var discoverSelectedRoom by mutableStateOf<String?>(null)
    var nameSearchQuery by mutableStateOf("")
    var isSearchingWeb by mutableStateOf(false)
        private set

    private val _discoverResults = MutableStateFlow<List<DiscoverResult>>(emptyList())
    val discoverResults: StateFlow<List<DiscoverResult>> = _discoverResults.asStateFlow()

    var selectedPlantPid by mutableStateOf<String?>(null)
        private set

    var hasSearched by mutableStateOf(false)
        private set

    var searchDebugInfo by mutableStateOf("")
        private set

    var discoverTopPick by mutableStateOf<String?>(null)
        private set
    var discoverTopPickName by mutableStateOf<String?>(null)
        private set
    var isGeneratingPick by mutableStateOf(false)
        private set
    var topPickError by mutableStateOf<String?>(null)
        private set

    var totalMatches by mutableIntStateOf(0)
        private set

    val availableRooms: StateFlow<List<String>> = repository.getLocations().map { locs ->
        locs.map { it.room }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun fillFromRoom(room: String) {
        viewModelScope.launch {
            val plants = repository.getActivePlantsWithPhotos().first()
            val locations = repository.getLocations().first().associateBy { it.id }
            val roomPlants = plants.filter { pw ->
                pw.plant.locationId?.let { locations[it]?.room } == room
            }
            if (roomPlants.isEmpty()) return@launch

            val measurements = repository.getAllActivePlantMeasurements()
            val roomMeasurements = measurements.filter { m ->
                roomPlants.any { it.plant.id == m.plantId }
            }

            val avgLight = roomMeasurements.mapNotNull { it.light }.takeIf { it.isNotEmpty() }?.average()
            val avgHumidity = roomMeasurements.mapNotNull { it.humidity }.takeIf { it.isNotEmpty() }?.average()
            val avgTemp = roomMeasurements.mapNotNull { it.airTemperature }.takeIf { it.isNotEmpty() }?.average()

            if (avgLight != null) {
                val idx = when {
                    avgLight <= 2500 -> 0
                    avgLight <= 15000 -> 1
                    else -> 2
                }
                discoverLightFrom = idx
                discoverLightTo = idx
            }
            if (avgHumidity != null) {
                val idx = when {
                    avgHumidity <= 30 -> 0
                    avgHumidity <= 60 -> 1
                    else -> 2
                }
                discoverHumidityFrom = idx
                discoverHumidityTo = idx
            }
            if (avgTemp != null) {
                discoverMinTemp = avgTemp.toFloat().coerceIn(5f, 30f)
            }
        }
    }

    private fun runSearch(resetTopPick: Boolean = true) {
        if (resetTopPick) {
            discoverTopPick = null
            discoverTopPickName = null
        }
        selectedPlantPid = null
        _discoverResults.value = emptyList()

        val lightLevels = LightLevel.entries
        val humidLevels = HumidityLevel.entries
        val luxRange = lightLevels[discoverLightFrom].luxRange.first..lightLevels[discoverLightTo].luxRange.last
        val humidPercent = humidLevels[discoverHumidityFrom].percentRange.first..humidLevels[discoverHumidityTo].percentRange.last
        val lightLabel = if (discoverLightFrom == discoverLightTo) lightLevels[discoverLightFrom].label
            else "${lightLevels[discoverLightFrom].label}–${lightLevels[discoverLightTo].label}"
        val humidLabel = if (discoverHumidityFrom == discoverHumidityTo) humidLevels[discoverHumidityFrom].label
            else "${humidLevels[discoverHumidityFrom].label}–${humidLevels[discoverHumidityTo].label}"

        searchDebugInfo = "Light: $lightLabel (${luxRange.first}–${luxRange.last} lux), " +
            "Humidity: $humidLabel (${humidPercent.first}–${humidPercent.last}%), " +
            "Temp ≤${discoverMinTemp.toInt()}°C"

        viewModelScope.launch(Dispatchers.IO) {
            val catalog = HouseplantCatalog.getInstance(application)
            val ownedNames = speciesList.value.map { it.scientificName.lowercase() }.toSet()
            val shownPids = _discoverResults.value.map { it.scientificName.lowercase() }.toSet()

            val localMatches = catalog.search(
                lightLuxRange = luxRange,
                humidityRange = humidPercent,
                minTempC = discoverMinTemp,
                excludePids = ownedNames + shownPids,
                limit = 10
            )

            totalMatches = catalog.countMatches(
                lightLuxRange = luxRange,
                humidityRange = humidPercent,
                minTempC = discoverMinTemp,
                excludePids = ownedNames
            )

            searchDebugInfo += "\n${localMatches.size} of $totalMatches matching species"

            val dbToxicity = speciesList.value
                .filter { it.toxicity != null }
                .associate { it.scientificName.lowercase() to it.toxicity!! }

            val results = localMatches.map { entry ->
                val thumbUri = entry.thumbFile?.let { "file:///android_asset/thumbs/$it" }
                val tox = catalog.getToxicity(entry.pid)
                    ?: dbToxicity[entry.pid.lowercase()]
                DiscoverResult(
                    scientificName = entry.pid,
                    commonName = entry.name.takeIf { it != entry.pid },
                    family = entry.category.split(",").firstOrNull()?.trim(),
                    familyCommonName = entry.category.split(",").getOrNull(1)?.trim(),
                    imageUrl = thumbUri,
                    catalog = entry,
                    toxicity = tox
                )
            }
            _discoverResults.value = results
            hasSearched = true

            if (resetTopPick) generateTopPick(results)
        }
    }

    fun searchRecommendations() = runSearch(resetTopPick = true)

    fun refreshResults() = runSearch(resetTopPick = false)

    fun searchByName() {
        val query = nameSearchQuery.trim()
        if (query.length < 2) return
        selectedPlantPid = null
        discoverTopPick = null
        discoverTopPickName = null
        topPickError = null

        viewModelScope.launch(Dispatchers.IO) {
            val catalog = HouseplantCatalog.getInstance(application)
            val ownedNames = speciesList.value.map { it.scientificName.lowercase() }.toSet()
            val matches = catalog.searchByName(query, limit = 20)

            val dbToxicity = speciesList.value
                .filter { it.toxicity != null }
                .associate { it.scientificName.lowercase() to it.toxicity!! }

            val results = matches.map { entry ->
                val thumbUri = entry.thumbFile?.let { "file:///android_asset/thumbs/$it" }
                DiscoverResult(
                    scientificName = entry.pid,
                    commonName = entry.name.takeIf { it != entry.pid },
                    family = entry.category.split(",").firstOrNull()?.trim(),
                    familyCommonName = entry.category.split(",").getOrNull(1)?.trim(),
                    imageUrl = thumbUri,
                    catalog = entry,
                    toxicity = catalog.getToxicity(entry.pid) ?: dbToxicity[entry.pid.lowercase()],
                    isOwned = entry.pid.lowercase() in ownedNames
                )
            }
            totalMatches = results.size
            _discoverResults.value = results
            hasSearched = true
        }
    }

    fun searchWeb() {
        val query = nameSearchQuery.trim()
        if (query.length < 2) return
        isSearchingWeb = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val existing = _discoverResults.value.map { it.scientificName.lowercase() }.toSet()
                val webResults = mutableListOf<DiscoverResult>()

                if (ApiKeyStore.hasPlantbookKeys(application)) {
                    val pbClient = ApiKeyStore.buildPlantbookClient(application)
                    if (pbClient != null) {
                        val pbResults = pbClient.searchPlants(query)
                        pbResults.forEach { pb ->
                            if (pb.pid.lowercase() !in existing &&
                                webResults.none { it.scientificName.equals(pb.pid, ignoreCase = true) }) {
                                webResults.add(DiscoverResult(
                                    scientificName = pb.pid,
                                    commonName = pb.displayName?.takeIf { it != pb.pid },
                                    family = pb.category,
                                    familyCommonName = null,
                                    imageUrl = null,
                                    catalog = null,
                                    toxicity = null
                                ))
                            }
                        }
                    }
                }

                if (ApiKeyStore.hasTrefleKey(application)) {
                    val trefleClient = ApiKeyStore.buildTrefleClient(application)
                    if (trefleClient != null) {
                        val trResults = trefleClient.searchPlants(query)
                        trResults.forEach { tr ->
                            if (tr.scientificName.lowercase() !in existing) {
                                val existingWeb = webResults.indexOfFirst {
                                    it.scientificName.equals(tr.scientificName, ignoreCase = true)
                                }
                                if (existingWeb >= 0) {
                                    val merged = webResults[existingWeb]
                                    webResults[existingWeb] = merged.copy(
                                        commonName = merged.commonName ?: tr.commonName,
                                        family = merged.family ?: tr.family,
                                        imageUrl = merged.imageUrl ?: tr.imageUrl
                                    )
                                } else {
                                    webResults.add(DiscoverResult(
                                        scientificName = tr.scientificName,
                                        commonName = tr.commonName,
                                        family = tr.family,
                                        familyCommonName = null,
                                        imageUrl = tr.imageUrl,
                                        catalog = null,
                                        toxicity = null
                                    ))
                                }
                            }
                        }
                    }
                }

                _discoverResults.value = _discoverResults.value + webResults
                totalMatches = _discoverResults.value.size
                hasSearched = true
            } catch (e: Exception) {
                Log.e("SpeciesExplorer", "Web search failed", e)
            } finally {
                isSearchingWeb = false
            }
        }
    }

    fun selectPlant(pid: String?) {
        selectedPlantPid = if (selectedPlantPid == pid) null else pid
    }

    var isFetchingCareData by mutableStateOf(false)
        private set
    var careDataFetchResult by mutableStateOf<String?>(null)
        private set

    fun clearCareDataFetchResult() { careDataFetchResult = null }

    fun fetchCareDataForSpecies(speciesId: Long) {
        if (isFetchingCareData) return
        isFetchingCareData = true
        careDataFetchResult = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                var species = repository.getSpeciesById(speciesId) ?: run {
                    careDataFetchResult = "Species not found"
                    return@launch
                }

                val catalog = HouseplantCatalog.getInstance(application)
                val baseName = com.itsabugnotafeature.planttracker.data.api.stripVariety(species.scientificName)
                val catalogEntry = catalog.findByPid(species.scientificName)
                    ?: baseName?.let { catalog.findByPid(it) }
                if (catalogEntry != null) {
                    species = com.itsabugnotafeature.planttracker.data.api.CareDataService
                        .prefillFromCatalog(species, catalogEntry, catalog.getToxicity(catalogEntry.pid))
                }

                if (ApiKeyStore.hasAnyKeys(application)) {
                    val careService = ApiKeyStore.buildCareDataService(application)
                    species = careService.fetchAndMerge(species)
                } else {
                    species = species.copy(careDataFetchedAt = System.currentTimeMillis())
                }

                val original = repository.getSpeciesById(speciesId)
                val hasNewData = species.copy(careDataFetchedAt = original?.careDataFetchedAt) != original
                if (hasNewData) {
                    repository.updateSpecies(species)
                    careDataFetchResult = "Care data updated"
                } else {
                    careDataFetchResult = "No new data found"
                }
            } catch (e: com.itsabugnotafeature.planttracker.data.api.RateLimitException) {
                careDataFetchResult = e.message
            } catch (e: Exception) {
                Log.e("SpeciesExplorer", "Care data fetch failed for species $speciesId", e)
                careDataFetchResult = "Fetch failed. Check API keys in Settings."
            } finally {
                isFetchingCareData = false
            }
        }
    }

    private suspend fun generateTopPick(results: List<DiscoverResult>) {
        if (results.isEmpty()) return
        topPickError = null
        if (!GeminiNanoHelper.ensureAvailable()) {
            topPickError = "On-device AI not available on this device"
            return
        }
        isGeneratingPick = true
        try {
            val roomOrigins = discoverSelectedRoom?.let { room ->
                val plants = repository.getActivePlantsWithPhotos().first()
                val locations = repository.getLocations().first().associateBy { it.id }
                plants.filter { pw -> pw.plant.locationId?.let { locations[it]?.room } == room }
                    .mapNotNull { it.species.nativeRegion?.extractContinent() }
            } ?: emptyList()

            val originHint = if (roomOrigins.isNotEmpty()) {
                val distinct = roomOrigins.toSet()
                if (distinct.size <= 2) {
                    "The user's existing plants in this room are mostly from ${distinct.joinToString(" and ")}. " +
                        "Prefer suggestions from the same region if possible."
                } else ""
            } else ""

            val topCandidates = results.take(8)
            if (topCandidates.isEmpty()) return

            val prompt = buildString {
                append("You are a friendly plant advisor. Pick the single best houseplant recommendation from this list. ")
                val ll = LightLevel.entries
                val hl = HumidityLevel.entries
                val lightLabel = if (discoverLightFrom == discoverLightTo) ll[discoverLightFrom].label.lowercase()
                    else "${ll[discoverLightFrom].label.lowercase()} to ${ll[discoverLightTo].label.lowercase()}"
                val humidityLabel = if (discoverHumidityFrom == discoverHumidityTo) hl[discoverHumidityFrom].label.lowercase()
                    else "${hl[discoverHumidityFrom].label.lowercase()} to ${hl[discoverHumidityTo].label.lowercase()}"
                append("The user wants: $lightLabel light, ")
                append("$humidityLabel humidity, ")
                append("tolerates ${discoverMinTemp.toInt()}°C minimum. ")
                if (discoverPetSafe) append("Must be pet-safe. ")
                if (originHint.isNotEmpty()) append(originHint)
                append("\n\nCandidates:\n")
                topCandidates.forEach { dr ->
                    append("- ${dr.scientificName}")
                    dr.commonName?.let { append(" ($it)") }
                    dr.family?.let { append(", family: $it") }
                    dr.catalog?.let { cat ->
                        cat.minTemp?.let { append(", min temp: ${it}°C") }
                        cat.minHumid?.let { lo -> cat.maxHumid?.let { hi -> append(", humidity: $lo–$hi%") } }
                        if (cat.origin.isNotBlank()) append(", origin: ${cat.origin.take(40)}")
                        cat.blooming?.let { append(", blooming: ${it.take(40)}") }
                    }
                    append("\n")
                }
                append("\nRespond with ONLY the scientific name on the first line, then 1-2 sentences explaining why.")
            }

            val response = GeminiNanoHelper.generateText(prompt)
            if (response != null) {
                val lines = response.trim().lines()
                val pickName = lines.firstOrNull()?.trim()
                val reasoning = lines.drop(1).joinToString(" ").trim()
                if (pickName != null && topCandidates.any {
                    it.scientificName.equals(pickName, ignoreCase = true)
                }) {
                    discoverTopPickName = pickName
                    discoverTopPick = reasoning.ifEmpty { "A great match for your conditions." }
                }
            }
        } catch (e: Exception) {
            Log.e("Discover", "Nano top pick failed", e)
            topPickError = "AI recommendation failed"
        } finally {
            isGeneratingPick = false
        }
    }

    companion object {
        fun factory(application: Application, repository: PlantRepository) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SpeciesExplorerViewModel(application, repository) as T
                }
            }
    }
}

data class ExplorerStats(
    val totalSpecies: Int = 0,
    val totalPlants: Int = 0,
    val regions: Int = 0,
    val families: Int = 0
)

data class SpeciesActuals(
    val moisture: Float?,
    val light: Float?,
    val temp: Float?,
    val ph: Float?,
    val humidity: Float?,
    val dli: Float? = null
)

private val CONTINENT_KEYWORDS = mapOf(
    "Africa" to listOf("africa", "madagascar", "morocco", "egypt", "kenya", "tanzania", "ethiopia",
        "nigeria", "ghana", "cameroon", "congo", "angola", "mozambique", "zimbabwe", "south africa",
        "namibia", "senegal", "mali", "ivory coast", "sahara", "sahel", "horn of africa",
        "macaronesia", "cape verde", "reunion", "mauritius", "seychelles", "comoros",
        "west tropical africa", "east tropical africa", "northeast tropical africa",
        "west-central tropical africa", "south tropical africa", "southern africa",
        "western indian ocean", "middle atlantic ocean",
        "cape provinces", "cape", "natal", "transvaal", "kwazulu", "gauteng", "limpopo",
        "mpumalanga", "free state", "north west province",
        "uganda", "rwanda", "burundi", "malawi", "zambia", "botswana", "lesotho", "swaziland",
        "eswatini", "eritrea", "djibouti", "somalia", "sudan", "south sudan", "chad", "niger",
        "burkina faso", "guinea", "sierra leone", "liberia", "togo", "benin", "gabon",
        "equatorial guinea", "central african", "tunisia", "algeria", "libya",
        "fynbos", "highveld", "lowveld", "karoo", "drakensberg"),
    "Asia" to listOf("asia", "china", "japan", "india", "korea", "vietnam", "thailand", "indonesia",
        "malaysia", "philippines", "taiwan", "myanmar", "nepal", "sri lanka", "pakistan", "bangladesh",
        "cambodia", "laos", "iran", "iraq", "saudi", "arabian", "siberia", "caucasus", "mongolia",
        "afghanistan", "borneo", "sumatra", "java", "sulawesi", "malesia", "papuasia",
        "western asia", "eastern asia", "southeastern asia", "south-central asia",
        "indian subcontinent", "indo-china", "middle asia", "arabian peninsula",
        "socotra"),
    "Europe" to listOf("europe", "france", "germany", "spain", "italy", "portugal", "greece",
        "turkey", "britain", "ireland", "scandinavia", "poland", "romania", "austria",
        "switzerland", "czech", "hungary", "belgium", "netherlands", "mediterranean",
        "northern europe", "middle europe", "southwestern europe", "southeastern europe",
        "eastern europe", "south europe", "baltic", "iberian", "balkan", "carpathian",
        "macaronesian", "canary", "azores", "madeira", "anatolia"),
    "North America" to listOf("north america", "central america", "united states", "canada",
        "mexico", "caribbean", "cuba", "jamaica", "haiti", "puerto rico", "guatemala",
        "honduras", "costa rica", "panama", "belize", "nicaragua", "el salvador",
        "subarctic america", "northwestern u.s.a.", "north-central u.s.a.",
        "northeastern u.s.a.", "southwestern u.s.a.", "south-central u.s.a.",
        "southeastern u.s.a.", "western canada", "eastern canada", "mexico gulf",
        "mexican pacific", "leeward is.", "windward is.", "bahamas", "west indies"),
    "South America" to listOf("south america", "brazil", "peru", "colombia", "argentina",
        "chile", "venezuela", "ecuador", "bolivia", "paraguay", "uruguay", "guyana",
        "suriname", "western south america", "northern south america", "southern south america",
        "brazil northeast", "brazil southeast", "brazil south", "brazil west-central",
        "brazil north", "patagonia", "galapagos", "falkland", "juan fernández"),
    "Oceania" to listOf("australia", "new zealand", "oceania", "pacific", "fiji", "papua",
        "polynesia", "melanesia", "micronesia", "hawaii", "australasia", "new guinea",
        "new caledonia", "samoa", "tonga", "vanuatu", "solomon", "south-west pacific",
        "north-central pacific", "south-central pacific", "northwestern pacific",
        "queensland", "new south wales", "victoria", "tasmania", "western australia"),
)

fun String.extractContinent(): String {
    // If nativeRegion has pipe-separated TDWG continent prefix (e.g. "Asia, Europe|zone1, zone2")
    if (contains('|')) {
        val continentPart = substringBefore('|').trim()
        if (continentPart.isNotBlank()) return continentPart
    }

    val lower = lowercase()
    val matched = CONTINENT_KEYWORDS.entries
        .filter { (_, keywords) -> keywords.any { lower.contains(it) } }
        .map { it.key }
    return when {
        matched.isEmpty() -> split(",").firstOrNull()?.trim() ?: this
        matched.size == 1 -> matched.first()
        else -> matched.distinct().joinToString(", ")
    }
}
