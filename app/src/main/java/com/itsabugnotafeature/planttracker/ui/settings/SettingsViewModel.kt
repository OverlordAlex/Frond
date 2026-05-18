package com.itsabugnotafeature.planttracker.ui.settings

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.data.entity.Fertilizer
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    application: Application,
    private val repository: PlantRepository
) : AndroidViewModel(application) {

    private val ctx get() = getApplication<Application>()

    var mainLanguage by mutableStateOf(ApiKeyStore.getMainLanguage(ctx))
        private set
    var localLanguage by mutableStateOf(ApiKeyStore.getLocalLanguage(ctx))
        private set
    var debugMode by mutableStateOf(ApiKeyStore.isDebugMode(ctx))
        private set
    var plantbookApiKey by mutableStateOf(ApiKeyStore.getPlantbookApiKeyRaw(ctx))
        private set
    var trefleApiKey by mutableStateOf(ApiKeyStore.getTrefleApiKeyRaw(ctx))
        private set
    var skippedCount by mutableIntStateOf(0)
        private set

    var userCity by mutableStateOf(ApiKeyStore.getUserCity(ctx))
        private set
    var userHemisphere by mutableStateOf(ApiKeyStore.getUserHemisphere(ctx))
        private set
    var seasonMode by mutableStateOf(ApiKeyStore.getSeasonMode(ctx))
        private set
    private var themeModeState by mutableStateOf(ApiKeyStore.getThemeMode(ctx))
    val themeMode: String get() = themeModeState

    var windowDirection by mutableStateOf(ApiKeyStore.getWindowDirection(ctx))
        private set
    var lightCalibrationText by mutableStateOf(ApiKeyStore.getLightCalibrationFactor(ctx).toString())
        private set

    init {
        viewModelScope.launch {
            skippedCount = repository.countSkippedCareData()
        }
    }

    fun setCity(city: String) {
        userCity = city
        ApiKeyStore.setUserCity(ctx, city)
        resolveCity(city)
    }

    fun setHemisphere(hemisphere: String) {
        userHemisphere = hemisphere
        ApiKeyStore.setUserHemisphere(ctx, hemisphere)
    }

    fun setSeason(mode: String) {
        seasonMode = mode
        ApiKeyStore.setSeasonMode(ctx, mode)
        com.itsabugnotafeature.planttracker.MainActivity.seasonOverride.value = mode
    }

    fun setThemeMode(mode: String) {
        themeModeState = mode
        ApiKeyStore.setThemeMode(ctx, mode)
        com.itsabugnotafeature.planttracker.MainActivity.themeOverride = mode
    }

    fun setWindowDir(direction: String) {
        windowDirection = direction
        ApiKeyStore.setWindowDirection(ctx, direction)
    }

    fun updateLightCalibration(value: String) {
        lightCalibrationText = value
        val factor = value.toFloatOrNull() ?: return
        if (factor > 0f) ApiKeyStore.setLightCalibrationFactor(ctx, factor)
    }

    fun detectFromTimezone() {
        val tzId = java.util.TimeZone.getDefault().id
        val cityPart = tzId.substringAfterLast('/').replace('_', ' ')
        if (cityPart.isBlank()) return
        userCity = cityPart
        ApiKeyStore.setUserCity(ctx, cityPart)
        resolveCity(cityPart)
    }

    var monthlyTemps by mutableStateOf(
        com.itsabugnotafeature.planttracker.data.api.OpenMeteoClient.getStoredMonthlyTemps(ctx)
    )
        private set

    var locationError by mutableStateOf<String?>(null)
        private set

    private fun resolveCity(city: String) {
        locationError = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val geocoder = android.location.Geocoder(ctx, java.util.Locale.getDefault())
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocationName(city, 1)
                if (!results.isNullOrEmpty()) {
                    val lat = results[0].latitude.toFloat()
                    val lng = results[0].longitude.toFloat()
                    ApiKeyStore.setUserLatitude(ctx, lat)
                    ApiKeyStore.setUserLongitude(ctx, lng)
                    val hem = if (lat >= 0) "north" else "south"
                    userHemisphere = hem
                    ApiKeyStore.setUserHemisphere(ctx, hem)
                    fetchMonthlyTemps(lat, lng)
                } else {
                    locationError = "Could not find location for \"$city\""
                }
            } catch (e: Exception) {
                locationError = "Location lookup failed: ${e.message?.take(60) ?: "unknown error"}"
            }
        }
    }

    private fun fetchMonthlyTemps(lat: Float, lng: Float) {
        viewModelScope.launch {
            val result = com.itsabugnotafeature.planttracker.data.api.OpenMeteoClient
                .fetchAndStore(ctx, lat, lng)
            if (result != null) {
                monthlyTemps = result
            } else {
                locationError = "Climate data unavailable — frost/warmth alerts may not work"
            }
        }
    }

    fun setMainLang(lang: String) {
        mainLanguage = lang
        ApiKeyStore.setMainLanguage(ctx, lang)
    }

    fun setLocalLang(lang: String) {
        localLanguage = lang
        ApiKeyStore.setLocalLanguage(ctx, lang)
    }

    fun setDebug(enabled: Boolean) {
        debugMode = enabled
        ApiKeyStore.setDebugMode(ctx, enabled)
    }

    fun setPlantbookKey(value: String) {
        plantbookApiKey = value
        ApiKeyStore.setPlantbookApiKey(ctx, value)
    }

    fun setTrefleKey(value: String) {
        trefleApiKey = value
        ApiKeyStore.setTrefleApiKey(ctx, value)
    }

    var isRefetching by mutableStateOf(false)
        private set
    var refetchProgress by mutableStateOf("")
        private set
    var refetchCurrent by mutableIntStateOf(0)
        private set
    var refetchTotal by mutableIntStateOf(0)
        private set

    fun refetchAllCareData() {
        if (isRefetching) return
        if (!ApiKeyStore.hasAnyKeys(ctx)) return
        viewModelScope.launch {
            isRefetching = true
            try {
                val service = ApiKeyStore.buildCareDataService(ctx)
                val catalog = com.itsabugnotafeature.planttracker.data.api.HouseplantCatalog.getInstance(ctx)
                val plants = repository.getActivePlantsWithPhotos().first()
                val speciesIds = plants.map { it.species.id }.distinct()
                val speciesList = speciesIds.mapNotNull { id -> repository.getSpeciesById(id) }

                refetchTotal = speciesList.size
                refetchCurrent = 0
                var succeeded = 0
                var failed = 0
                speciesList.forEachIndexed { index, species ->
                    refetchCurrent = index + 1
                    refetchProgress = "${index + 1}/${speciesList.size}: ${species.commonName}"
                    try {
                        val lookupName = species.careAliasName ?: species.scientificName
                        val baseName = com.itsabugnotafeature.planttracker.data.api.stripVariety(lookupName)
                        val catalogEntry = catalog.findByPid(lookupName)
                            ?: baseName?.let { catalog.findByPid(it) }
                            ?: catalog.findByPid(species.scientificName)
                        var enriched = if (catalogEntry != null) {
                            com.itsabugnotafeature.planttracker.data.api.CareDataService.prefillFromCatalog(
                                species, catalogEntry, catalog.getToxicity(catalogEntry.pid))
                        } else species

                        enriched = service.fetchAndMerge(enriched)
                        repository.updateSpecies(enriched)
                        succeeded++
                    } catch (e: com.itsabugnotafeature.planttracker.data.api.RateLimitException) {
                        Log.w("Settings", "Rate limited: ${e.message}")
                        refetchProgress = e.message ?: "Rate limit reached. Try again later."
                        failed = speciesList.size - succeeded
                        return@launch
                    } catch (e: Exception) {
                        Log.e("Settings", "Failed to fetch care data for ${species.scientificName}", e)
                        failed++
                    }
                    if (index < speciesList.size - 1) {
                        delay(5000)
                    }
                }
                refetchProgress = if (failed == 0) {
                    "Done! Updated $succeeded species."
                } else {
                    "Done. Updated $succeeded, failed $failed species."
                }
            } catch (e: Exception) {
                refetchProgress = "Error: ${e.message}"
                Log.e("Settings", "Bulk refetch failed", e)
            } finally {
                isRefetching = false
                delay(5000)
                refetchProgress = ""
                refetchCurrent = 0
                refetchTotal = 0
            }
        }
    }

    var exportStatus by mutableStateOf("")
        private set

    var importStatus by mutableStateOf("")
        private set

    fun importDatabase(sourceUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                importStatus = "Importing..."
                PlantDatabase.resetInstance()

                val dbFile = ctx.getDatabasePath("plant_tracker.db")
                val walFile = java.io.File(dbFile.path + "-wal")
                val shmFile = java.io.File(dbFile.path + "-shm")

                ctx.contentResolver.openInputStream(sourceUri)?.use { input ->
                    dbFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: run {
                    importStatus = "Error: Could not open backup file"
                    return@launch
                }

                walFile.delete()
                shmFile.delete()

                // Re-open the DB to trigger Room migrations for older schema versions
                try {
                    val migratedDb = PlantDatabase.getInstance(ctx)
                    migratedDb.openHelper.writableDatabase
                    importStatus = "Restored successfully"
                } catch (e: Exception) {
                    Log.e("Settings", "Imported DB failed validation/migration", e)
                    PlantDatabase.resetInstance()
                    importStatus = "Error: backup file is invalid or incompatible"
                    return@launch
                }

            } catch (e: Exception) {
                Log.e("Settings", "Database import failed", e)
                importStatus = "Error: ${e.message}"
            } finally {
                delay(5000)
                importStatus = ""
            }
        }
    }

    fun exportDatabase(destinationUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                exportStatus = "Exporting..."
                val db = PlantDatabase.getInstance(ctx)
                db.runInTransaction {}

                val dbFile = ctx.getDatabasePath("plant_tracker.db")
                if (!dbFile.exists()) {
                    exportStatus = "Error: Database file not found"
                    return@launch
                }

                ctx.contentResolver.openOutputStream(destinationUri)?.use { output ->
                    dbFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                } ?: run {
                    exportStatus = "Error: Could not open output file"
                    return@launch
                }
                exportStatus = "Backup saved successfully"
            } catch (e: Exception) {
                Log.e("Settings", "Database export failed", e)
                exportStatus = "Error: ${e.message}"
            } finally {
                delay(3000)
                exportStatus = ""
            }
        }
    }

    // --- Fertilizers ---

    val fertilizers = repository.getFertilizers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var fertilizerDeleteResult by mutableStateOf<String?>(null)
        private set

    fun clearFertilizerDeleteResult() { fertilizerDeleteResult = null }

    fun saveFertilizer(fertilizer: Fertilizer) {
        viewModelScope.launch {
            if (fertilizer.id == 0L) {
                repository.insertFertilizer(fertilizer)
            } else {
                if (fertilizer.isDefault) {
                    repository.setDefaultFertilizer(fertilizer.id)
                }
                repository.updateFertilizer(fertilizer)
            }
        }
    }

    fun setDefaultFertilizer(id: Long) {
        viewModelScope.launch { repository.setDefaultFertilizer(id) }
    }

    fun deleteFertilizer(fertilizer: Fertilizer) {
        viewModelScope.launch {
            val hardDeleted = repository.deleteFertilizer(fertilizer)
            fertilizerDeleteResult = if (hardDeleted) {
                "Fertilizer deleted"
            } else {
                "Fertilizer hidden; historical records preserved"
            }
        }
    }

    fun randomizePlantOfDay() {
        ApiKeyStore.setPlantOfDaySeed(ctx, System.currentTimeMillis())
        viewModelScope.launch {
            com.itsabugnotafeature.planttracker.ui.widget.updateAllWidgets(ctx)
        }
    }

    fun resetSkippedCareData() {
        viewModelScope.launch {
            repository.resetAllSkippedCareData()
            skippedCount = 0
        }
    }

    fun nukeAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                PlantDatabase.closeAndDestroy(ctx)

                val photosDir = java.io.File(ctx.filesDir, "photos")
                if (photosDir.exists()) photosDir.deleteRecursively()

                // Restart process so DB is recreated fresh on next launch
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    Runtime.getRuntime().exit(0)
                }
            } catch (e: Exception) {
                Log.e("Settings", "Failed to nuke data", e)
            }
        }
    }

    companion object {
        fun factory(application: Application, repository: PlantRepository) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(application, repository) as T
                }
            }
    }
}
