package com.itsabugnotafeature.planttracker.ui.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import com.itsabugnotafeature.planttracker.ui.speciesexplorer.extractContinent
import com.itsabugnotafeature.planttracker.ui.theme.currentSeason
import com.itsabugnotafeature.planttracker.ui.theme.seasonColorScheme
import com.itsabugnotafeature.planttracker.util.BirthdayHelper
import kotlinx.coroutines.flow.first
import java.util.Calendar
import kotlin.random.Random

data class SeasonalWidgetColors(
    val bg: Color,
    val primary: Color,
    val accent: Color,
    val subtle: Color
)

data class WidgetData(
    val plantsNeedingWater: Int,
    val daysToNextWatering: Int?,
    val needWaterRooms: List<String>,
    val plantOfDay: PlantOfDayData?,
    val colors: SeasonalWidgetColors
)

data class PlantOfDayData(
    val plantId: Long,
    val commonName: String,
    val scientificName: String,
    val photoPath: String?,
    val locationLabel: String?,
    val daysSinceWatered: Int?,
    val origin: String?,
    val careSummary: String?,
    val careTips: String? = null,
    val isBirthday: Boolean = false
)

object WidgetDataProvider {

    suspend fun getWidgetData(context: Context): WidgetData {
        val db = PlantDatabase.getInstance(context)
        val repository = PlantRepository(db)
        val plants = repository.getActivePlantsWithPhotos().first()
        val locations = repository.getLocations().first().associateBy { it.id }

        val todayStart = todayStartMillis()
        val needWater = mutableListOf<PlantWithPhotos>()
        var nearestFutureDays: Int? = null

        for (pw in plants) {
            val nextMs = repository.getNextWateringEstimate(pw.plant.id)
            if (nextMs == null) {
                if (pw.plant.lastWateredAt == null) {
                    needWater.add(pw)
                }
                continue
            }
            val nextDay = toStartOfDay(nextMs)
            if (nextDay <= todayStart) {
                needWater.add(pw)
            } else {
                val daysUntil = ((nextDay - todayStart) / DAY_MS).toInt()
                if (nearestFutureDays == null || daysUntil < nearestFutureDays) {
                    nearestFutureDays = daysUntil
                }
            }
        }

        val rooms = needWater.mapNotNull { pw ->
            pw.plant.locationId?.let { locations[it]?.room }
        }.distinct().sorted()

        val plantOfDay = pickPlantOfDay(context, plants, locations, repository)

        val hemisphere = ApiKeyStore.getUserHemisphere(context)
        val season = currentSeason(hemisphere)
        val scheme = seasonColorScheme(season, false)
        val colors = SeasonalWidgetColors(
            bg = scheme.surfaceContainerHigh,
            primary = scheme.primary,
            accent = scheme.tertiary,
            subtle = scheme.onSurfaceVariant
        )

        return WidgetData(
            plantsNeedingWater = needWater.size,
            daysToNextWatering = if (needWater.isEmpty()) nearestFutureDays else null,
            needWaterRooms = rooms,
            plantOfDay = plantOfDay,
            colors = colors
        )
    }

    private suspend fun pickPlantOfDay(
        context: Context,
        plants: List<PlantWithPhotos>,
        locations: Map<Long, com.itsabugnotafeature.planttracker.data.entity.Location>,
        repository: PlantRepository
    ): PlantOfDayData? {
        if (plants.isEmpty()) return null
        val customSeed = ApiKeyStore.getPlantOfDaySeed(context)
        val seed = if (customSeed > 0L) customSeed else (System.currentTimeMillis() / DAY_MS)
        val rng = Random(seed)

        val birthdayPlants = plants.filter {
            BirthdayHelper.isBirthdayToday(it.plant.acquiredAt, it.plant.createdAt)
        }
        val (pw, isBirthday) = if (birthdayPlants.isNotEmpty()) {
            birthdayPlants.minBy { it.plant.acquiredAt ?: it.plant.createdAt } to true
        } else {
            plants[rng.nextInt(plants.size)] to false
        }
        val photoPath = if (pw.photos.isNotEmpty()) {
            pw.photos[rng.nextInt(pw.photos.size)].uri
        } else null

        val daysSinceWatered = pw.plant.lastWateredAt?.let {
            ((todayStartMillis() - toStartOfDay(it)) / DAY_MS).toInt()
        }

        val sp = pw.species
        val careParts = mutableListOf<String>()
        sp.minTempC?.let { lo -> sp.maxTempC?.let { hi -> careParts.add("${lo.toInt()}–${hi.toInt()}°C") } }
        sp.minHumidity?.let { lo -> sp.maxHumidity?.let { hi -> careParts.add("${lo}–${hi}% humidity") } }
        when (sp.growthRate?.lowercase()) {
            "slow" -> careParts.add("Slow grower")
            "moderate", "medium" -> careParts.add("Moderate grower")
            "fast", "rapid" -> careParts.add("Fast grower")
        }

        val tips = mutableListOf<String>()
        sp.wateringNotes?.let { w -> if (w.length <= 60) tips.add("\uD83D\uDCA7 $w") else tips.add("\uD83D\uDCA7 ${w.take(57)}…") }
        sp.sunlightNotes?.let { s -> if (s.length <= 60) tips.add("☀\uFE0F $s") else tips.add("☀\uFE0F ${s.take(57)}…") }
        if (tips.isEmpty()) {
            sp.fertilizationNotes?.let { f -> if (f.length <= 60) tips.add("\uD83C\uDF31 $f") else tips.add("\uD83C\uDF31 ${f.take(57)}…") }
        }
        val latestMeasurement = repository.getLatestMeasurement(pw.plant.id)
        if (latestMeasurement != null) {
            val parts = mutableListOf<String>()
            latestMeasurement.airTemperature?.let { parts.add("${"%.0f".format(it)}°C") }
            latestMeasurement.humidity?.let { parts.add("${"%.0f".format(it)}%") }
            latestMeasurement.light?.let { parts.add("${"%.0f".format(it)} lux") }
            if (parts.isNotEmpty()) {
                val daysAgo = ((System.currentTimeMillis() - latestMeasurement.measuredAt) / DAY_MS).toInt()
                val ago = if (daysAgo == 0) "today" else "${daysAgo}d ago"
                tips.add(0, "\uD83D\uDCCA ${parts.joinToString(" · ")} ($ago)")
            }
        }

        return PlantOfDayData(
            plantId = pw.plant.id,
            commonName = pw.species.commonName,
            scientificName = pw.species.scientificName,
            photoPath = photoPath,
            locationLabel = pw.plant.locationId?.let { locations[it]?.displayName },
            daysSinceWatered = daysSinceWatered,
            origin = sp.nativeRegion?.extractContinent(),
            careSummary = careParts.takeIf { it.isNotEmpty() }?.joinToString(" · "),
            careTips = tips.takeIf { it.isNotEmpty() }?.joinToString("\n"),
            isBirthday = isBirthday
        )
    }

    private const val DAY_MS = 1000L * 60 * 60 * 24

    private fun todayStartMillis(): Long = toStartOfDay(System.currentTimeMillis())

    private fun toStartOfDay(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
