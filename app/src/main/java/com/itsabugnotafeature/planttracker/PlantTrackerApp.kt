package com.itsabugnotafeature.planttracker

import android.app.Application
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.request.CachePolicy
import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PlantTrackerApp : Application(), SingletonImageLoader.Factory {
    val database: PlantDatabase by lazy { PlantDatabase.getInstance(this) }
    val repository: PlantRepository by lazy { PlantRepository(database) }

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch {
            com.itsabugnotafeature.planttracker.ai.GeminiNanoHelper.downloadIfNeeded()
        }
        CoroutineScope(Dispatchers.IO).launch {
            enrichExistingSpeciesToxicity()
        }
        com.itsabugnotafeature.planttracker.notification.WateringReminderWorker.schedule(this)
        com.itsabugnotafeature.planttracker.notification.BirthdayNotificationWorker.schedule(this)
        com.itsabugnotafeature.planttracker.notification.FrostAlertWorker.schedule(this)
        if (!com.itsabugnotafeature.planttracker.data.api.ApiKeyStore.isLocationConfigured(this)) {
            guessLocationFromTimezone()
        }
    }

    private fun guessLocationFromTimezone() {
        val tzId = java.util.TimeZone.getDefault().id
        val cityPart = tzId.substringAfterLast('/').replace('_', ' ')
        if (cityPart.isBlank()) return

        val store = com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
        store.setUserCity(this, cityPart)

        try {
            val geocoder = android.location.Geocoder(this, java.util.Locale.getDefault())
            @Suppress("DEPRECATION")
            val results = geocoder.getFromLocationName(cityPart, 1)
            if (!results.isNullOrEmpty()) {
                val lat = results[0].latitude.toFloat()
                store.setUserLatitude(this, lat)
                store.setUserHemisphere(this, if (lat >= 0) "north" else "south")
            }
        } catch (_: Exception) {
            val rawOffset = java.util.TimeZone.getDefault().rawOffset
            store.setUserHemisphere(this, if (rawOffset >= 0) "north" else "south")
        }
    }

    private suspend fun enrichExistingSpeciesToxicity() {
        try {
            val species = repository.getAllSpeciesMissingToxicity()
            if (species.isEmpty()) return
            val catalog = com.itsabugnotafeature.planttracker.data.api.HouseplantCatalog.getInstance(this)
            var enriched = 0
            for (s in species) {
                val generalTox = if (s.toxicity == null) catalog.getToxicity(s.scientificName) else null
                val entry = catalog.findByPid(s.scientificName)
                val petData = entry?.takeIf { it.toxicAnimals.isNotEmpty() && s.petToxicAnimals == null }
                if (generalTox == null && petData == null) continue
                var updated = s
                if (generalTox != null) {
                    updated = updated.copy(toxicity = generalTox)
                }
                if (petData != null) {
                    updated = updated.copy(
                        petToxicAnimals = petData.toxicAnimals.joinToString(","),
                        toxicitySeverity = petData.toxicitySeverity,
                        toxicitySymptoms = petData.toxicitySymptoms.takeIf { it.isNotEmpty() }?.joinToString(",")
                    )
                }
                repository.updateSpecies(updated)
                enriched++
            }
            if (enriched > 0) {
                android.util.Log.d("PlantTrackerApp", "Enriched $enriched species with toxicity data")
            }
        } catch (e: Exception) {
            android.util.Log.w("PlantTrackerApp", "Toxicity enrichment failed", e)
        }
    }

    override fun newImageLoader(context: android.content.Context): ImageLoader {
        return ImageLoader.Builder(this)
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

}
