package com.itsabugnotafeature.planttracker

import android.app.Application
import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.entity.Species
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray

class PlantTrackerApp : Application() {
    val database: PlantDatabase by lazy { PlantDatabase.getInstance(this) }
    val repository: PlantRepository by lazy { PlantRepository(database) }

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch { seedSpeciesIfNeeded() }
    }

    private suspend fun seedSpeciesIfNeeded() {
        val json = assets.open("houseplants.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        val speciesList = (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            Species(
                scientificName = obj.getString("scientificName"),
                commonName = obj.getString("commonName"),
                toxicity = obj.optString("toxicity").ifBlank { null }
            )
        }
        repository.seedSpecies(speciesList)
    }
}
