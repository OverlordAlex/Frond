package com.itsabugnotafeature.planttracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.itsabugnotafeature.planttracker.ui.navigation.PlantTrackerNavGraph
import com.itsabugnotafeature.planttracker.ui.theme.PlantTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PlantTrackerApp
        setContent {
            PlantTrackerTheme {
                PlantTrackerNavGraph(repository = app.repository)
            }
        }
    }
}
