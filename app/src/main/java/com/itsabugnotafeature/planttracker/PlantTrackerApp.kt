package com.itsabugnotafeature.planttracker

import android.app.Application
import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository

class PlantTrackerApp : Application() {
    val database: PlantDatabase by lazy { PlantDatabase.getInstance(this) }
    val repository: PlantRepository by lazy { PlantRepository(database) }
}
