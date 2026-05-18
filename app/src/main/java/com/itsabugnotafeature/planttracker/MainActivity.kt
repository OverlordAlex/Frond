package com.itsabugnotafeature.planttracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.ui.navigation.PlantTrackerNavGraph
import com.itsabugnotafeature.planttracker.ui.theme.PlantTrackerTheme
import com.itsabugnotafeature.planttracker.ui.theme.Season
import com.itsabugnotafeature.planttracker.ui.theme.currentSeason

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PLANT_ID = "plant_id"
        val seasonOverride = mutableStateOf<String?>(null)
        var themeOverride by mutableStateOf("auto")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermission()
        val app = application as PlantTrackerApp
        val deepLinkPlantId = intent.getLongExtra(EXTRA_PLANT_ID, -1L)
            .takeIf { it > 0 }

        val initialMode = ApiKeyStore.getSeasonMode(this)
        seasonOverride.value = initialMode
        themeOverride = ApiKeyStore.getThemeMode(this)

        setContent {
            val seasonMode = seasonOverride.value ?: "auto"
            val hemisphere = ApiKeyStore.getUserHemisphere(this@MainActivity)
            val season = when (seasonMode) {
                "spring" -> Season.SPRING
                "summer" -> Season.SUMMER
                "autumn" -> Season.AUTUMN
                "winter" -> Season.WINTER
                else -> currentSeason(hemisphere)
            }
            val themeMode = themeOverride
            val darkTheme = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            PlantTrackerTheme(darkTheme = darkTheme, season = season) {
                PlantTrackerNavGraph(
                    repository = app.repository,
                    deepLinkPlantId = deepLinkPlantId
                )
            }
        }
    }

    private fun requestNotificationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
    }
}
