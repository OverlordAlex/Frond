package com.itsabugnotafeature.planttracker.ui.achievements

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Yard
import androidx.compose.ui.graphics.vector.ImageVector
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import java.util.Calendar
import kotlin.math.min

data class MilestoneProgress(
    val id: String,
    val name: String,
    val description: String,
    val icon: ImageVector,
    val currentValue: Int,
    val targetValue: Int,
    val tier: Int
) {
    val isComplete: Boolean get() = currentValue >= targetValue && tier > 0
    val fraction: Float get() = if (targetValue <= 0) 0f else min(currentValue.toFloat() / targetValue, 1f)
}

data class MilestoneEvent(
    val label: String,
    val timestamp: Long,
    val tierReached: Int? = null
)

private fun nextInSeries(current: Int, base: List<Int>): Int {
    for (m in base) if (current < m) return m
    val last = base.last()
    var next = last
    while (next <= current) next += last
    return next
}

object MilestoneDefs {

    fun computeAll(
        plants: List<PlantWithPhotos>,
        measurements: List<Measurement>,
        wateringEvents: List<WateringEvent>,
        archivedPlants: List<PlantWithPhotos>
    ): List<MilestoneProgress> {
        val activePlants = plants.filter { it.plant.archivedAt == null }
        val all = mutableListOf<MilestoneProgress>()

        all += collectionSize(activePlants)
        all += plantLongevity(activePlants)
        all += totalWaterings(wateringEvents)
        all += totalMeasurements(measurements)
        all += greenThumbDays(activePlants, measurements)
        all += diversityRegions(activePlants)
        all += diversityFamilies(activePlants)
        all += speciesCollector(activePlants)
        all += seasonsCovered(measurements)
        all += repottingCount(activePlants)
        all += photoCollection(plants)
        all += yearlyConsistency(measurements)

        return all
    }

    private fun collectionSize(plants: List<PlantWithPhotos>): List<MilestoneProgress> {
        val count = plants.size
        val base = listOf(1, 5, 10, 25, 50)
        val tier = base.count { count >= it }
        val next = nextInSeries(count, base)
        return listOf(
            MilestoneProgress(
                id = "collection",
                name = "Growing Collection",
                description = if (tier == 0) "Add your first plant" else "Reach $next plants",
                icon = Icons.Filled.Park,
                currentValue = count,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun plantLongevity(plants: List<PlantWithPhotos>): List<MilestoneProgress> {
        val now = System.currentTimeMillis()
        val longestDays = plants.mapNotNull { p ->
            val acquired = p.plant.acquiredAt ?: p.plant.createdAt
            ((now - acquired) / (1000L * 60 * 60 * 24)).toInt()
        }.maxOrNull() ?: 0

        val base = listOf(180, 365, 730, 1825, 3650)
        val labels = mapOf(180 to "6 months", 365 to "1 year", 730 to "2 years", 1825 to "5 years", 3650 to "10 years")
        val tier = base.count { longestDays >= it }
        val next = nextInSeries(longestDays, base)
        val nextLabel = labels[next] ?: "${next / 365} years"
        return listOf(
            MilestoneProgress(
                id = "longevity",
                name = "Dedicated Keeper",
                description = "Keep a plant for $nextLabel",
                icon = Icons.Filled.Favorite,
                currentValue = longestDays,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun totalWaterings(events: List<WateringEvent>): List<MilestoneProgress> {
        val count = events.count { it.type == WateringEvent.TYPE_WATERED }
        val base = listOf(10, 50, 200, 500, 1000)
        val tier = base.count { count >= it }
        val next = nextInSeries(count, base)
        return listOf(
            MilestoneProgress(
                id = "waterings",
                name = "Hydration Station",
                description = if (tier == 0) "Water your plants $next times" else "Reach $next total waterings",
                icon = Icons.Filled.WaterDrop,
                currentValue = count,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun totalMeasurements(measurements: List<Measurement>): List<MilestoneProgress> {
        val count = measurements.size
        val base = listOf(25, 100, 250, 500, 1000)
        val tier = base.count { count >= it }
        val next = nextInSeries(count, base)
        return listOf(
            MilestoneProgress(
                id = "measurements",
                name = "Data Collector",
                description = if (tier == 0) "Log $next measurements" else "Reach $next total measurements",
                icon = Icons.Filled.Straighten,
                currentValue = count,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun greenThumbDays(
        plants: List<PlantWithPhotos>,
        measurements: List<Measurement>
    ): List<MilestoneProgress> {
        if (plants.isEmpty()) return listOf(
            MilestoneProgress("greenthumb", "Green Thumb", "Have all plants within care ranges for 7 days",
                Icons.Filled.HealthAndSafety, 0, 7, 0)
        )

        val now = System.currentTimeMillis()
        val dayMs = 1000L * 60 * 60 * 24

        val latestByPlant = measurements
            .groupBy { it.plantId }
            .mapValues { (_, ms) -> ms.maxByOrNull { it.measuredAt } }

        var daysInRange = 0
        for (pwp in plants) {
            val m = latestByPlant[pwp.plant.id] ?: continue
            val s = pwp.species
            var ok = true
            m.soilMoisture?.let { v ->
                val scaled = v * 10f
                if (s.minSoilMoisture != null && scaled < s.minSoilMoisture) ok = false
                if (s.maxSoilMoisture != null && scaled > s.maxSoilMoisture) ok = false
            }
            m.ph?.let { v ->
                if (s.minPh != null && v < s.minPh) ok = false
                if (s.maxPh != null && v > s.maxPh) ok = false
            }
            m.humidity?.let { v ->
                if (s.minHumidity != null && v < s.minHumidity) ok = false
                if (s.maxHumidity != null && v > s.maxHumidity) ok = false
            }
            if (ok) {
                val daysSince = ((now - m.measuredAt) / dayMs).toInt()
                daysInRange += daysSince.coerceAtLeast(1)
            }
        }

        val base = listOf(7, 30, 90, 365)
        val labels = mapOf(7 to "7 days", 30 to "30 days", 90 to "90 days", 365 to "1 year")
        val tier = base.count { daysInRange >= it }
        val next = nextInSeries(daysInRange, base)
        val nextLabel = labels[next] ?: "$next days"
        return listOf(
            MilestoneProgress(
                id = "greenthumb",
                name = "Green Thumb",
                description = "Accumulate $nextLabel of in-range readings across your plants",
                icon = Icons.Filled.HealthAndSafety,
                currentValue = daysInRange,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun diversityRegions(plants: List<PlantWithPhotos>): List<MilestoneProgress> {
        val regions = plants.mapNotNull { it.species.nativeRegion }.distinct().size
        val base = listOf(2, 4, 6, 8)
        val tier = base.count { regions >= it }
        val next = nextInSeries(regions, base)
        return listOf(
            MilestoneProgress(
                id = "regions",
                name = "World Gardener",
                description = "Collect plants from $next different regions",
                icon = Icons.Filled.Public,
                currentValue = regions,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun diversityFamilies(plants: List<PlantWithPhotos>): List<MilestoneProgress> {
        val families = plants.mapNotNull { it.species.family }.distinct().size
        val base = listOf(3, 5, 10, 15)
        val tier = base.count { families >= it }
        val next = nextInSeries(families, base)
        return listOf(
            MilestoneProgress(
                id = "families",
                name = "Botanical Diversity",
                description = "Collect $next different plant families",
                icon = Icons.Filled.Forest,
                currentValue = families,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun speciesCollector(plants: List<PlantWithPhotos>): List<MilestoneProgress> {
        val speciesGroups = plants.groupBy { it.species.id }
        val duplicated = speciesGroups.count { it.value.size > 1 }
        val base = listOf(1, 3, 5, 10)
        val tier = base.count { duplicated >= it }
        val next = nextInSeries(duplicated, base)
        return listOf(
            MilestoneProgress(
                id = "species_collector",
                name = "Species Collector",
                description = if (tier == 0) "Own more than one plant of the same species"
                    else "Collect multiples of $next species",
                icon = Icons.Filled.Yard,
                currentValue = duplicated,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun seasonsCovered(measurements: List<Measurement>): List<MilestoneProgress> {
        val cal = Calendar.getInstance()
        val yearSeasons = mutableSetOf<String>()
        measurements.forEach { m ->
            cal.timeInMillis = m.measuredAt
            val year = cal.get(Calendar.YEAR)
            val season = when (cal.get(Calendar.MONTH)) {
                in 2..4 -> "spring"
                in 5..7 -> "summer"
                in 8..10 -> "autumn"
                else -> "winter"
            }
            yearSeasons += "$year-$season"
        }
        val distinctSeasons = yearSeasons.size
        val base = listOf(4, 8, 16, 32)
        val tier = base.count { distinctSeasons >= it }
        val next = nextInSeries(distinctSeasons, base)
        return listOf(
            MilestoneProgress(
                id = "seasonal",
                name = "Seasonal Dedication",
                description = when (tier) {
                    0 -> "Measure in all four seasons"
                    else -> "Measure across $next year-seasons"
                },
                icon = Icons.Filled.FilterVintage,
                currentValue = distinctSeasons,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun repottingCount(plants: List<PlantWithPhotos>): List<MilestoneProgress> {
        val repotted = plants.count { it.plant.lastRepottedAt != null }
        val base = listOf(1, 5, 10, 25)
        val tier = base.count { repotted >= it }
        val next = nextInSeries(repotted, base)
        return listOf(
            MilestoneProgress(
                id = "repotting",
                name = "Repotting Champion",
                description = if (tier == 0) "Repot your first plant" else "Repot $next plants",
                icon = Icons.Filled.Grass,
                currentValue = repotted,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun photoCollection(plants: List<PlantWithPhotos>): List<MilestoneProgress> {
        val totalPhotos = plants.sumOf { it.photos.size }
        val base = listOf(5, 20, 50, 100)
        val tier = base.count { totalPhotos >= it }
        val next = nextInSeries(totalPhotos, base)
        return listOf(
            MilestoneProgress(
                id = "photos",
                name = "Plant Paparazzi",
                description = if (tier == 0) "Take $next plant photos" else "Reach $next total photos",
                icon = Icons.Filled.CalendarMonth,
                currentValue = totalPhotos,
                targetValue = next,
                tier = tier
            )
        )
    }

    private fun yearlyConsistency(measurements: List<Measurement>): List<MilestoneProgress> {
        val cal = Calendar.getInstance()
        val monthsWithMeasurements = measurements.map { m ->
            cal.timeInMillis = m.measuredAt
            "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"
        }.distinct().size

        val base = listOf(6, 12, 24, 48)
        val tier = base.count { monthsWithMeasurements >= it }
        val next = nextInSeries(monthsWithMeasurements, base)
        return listOf(
            MilestoneProgress(
                id = "monthly_consistency",
                name = "Consistent Observer",
                description = when (tier) {
                    0 -> "Log measurements in $next different months"
                    else -> "Reach $next months with measurements"
                },
                icon = Icons.Filled.CalendarMonth,
                currentValue = monthsWithMeasurements,
                targetValue = next,
                tier = tier
            )
        )
    }

    fun computeEvents(
        milestoneId: String,
        plants: List<PlantWithPhotos>,
        measurements: List<Measurement>,
        wateringEvents: List<WateringEvent>
    ): List<MilestoneEvent> {
        val activePlants = plants.filter { it.plant.archivedAt == null }
        val events = mutableListOf<MilestoneEvent>()

        when (milestoneId) {
            "collection" -> {
                activePlants.sortedBy { it.plant.createdAt }.forEach { pwp ->
                    events.add(MilestoneEvent(
                        label = pwp.species.commonName,
                        timestamp = pwp.plant.createdAt
                    ))
                }
                insertTierBreaks(events, listOf(1, 5, 10, 25, 50))
            }
            "waterings" -> {
                wateringEvents
                    .filter { it.type == WateringEvent.TYPE_WATERED }
                    .sortedBy { it.timestamp }
                    .forEach { ev ->
                        events.add(MilestoneEvent(label = "Watered", timestamp = ev.timestamp))
                    }
                insertTierBreaks(events, listOf(10, 50, 200, 500, 1000))
            }
            "measurements" -> {
                measurements.sortedBy { it.measuredAt }.forEach { m ->
                    val parts = mutableListOf<String>()
                    m.soilMoisture?.let { parts.add("moisture") }
                    m.light?.let { parts.add("light") }
                    m.humidity?.let { parts.add("humidity") }
                    m.ph?.let { parts.add("pH") }
                    events.add(MilestoneEvent(
                        label = parts.joinToString(", ").ifEmpty { "Measurement" },
                        timestamp = m.measuredAt
                    ))
                }
                insertTierBreaks(events, listOf(25, 100, 250, 500, 1000))
            }
            "photos" -> {
                plants.flatMap { pwp ->
                    pwp.photos.map { photo ->
                        MilestoneEvent(
                            label = pwp.species.commonName,
                            timestamp = photo.takenAt ?: photo.createdAt
                        )
                    }
                }.sortedBy { it.timestamp }.forEach { events.add(it) }
                insertTierBreaks(events, listOf(5, 20, 50, 100))
            }
            "longevity" -> {
                val now = System.currentTimeMillis()
                activePlants.sortedByDescending {
                    now - (it.plant.acquiredAt ?: it.plant.createdAt)
                }.take(5).forEach { pwp ->
                    val acquired = pwp.plant.acquiredAt ?: pwp.plant.createdAt
                    val days = ((now - acquired) / (1000L * 60 * 60 * 24)).toInt()
                    events.add(MilestoneEvent(
                        label = "${pwp.species.commonName} ($days days)",
                        timestamp = acquired
                    ))
                }
            }
            "regions" -> {
                val seen = mutableSetOf<String>()
                activePlants
                    .filter { it.species.nativeRegion != null }
                    .sortedBy { it.plant.createdAt }
                    .forEach { pwp ->
                        val region = pwp.species.nativeRegion!!
                        if (seen.add(region)) {
                            events.add(MilestoneEvent(
                                label = region,
                                timestamp = pwp.plant.createdAt
                            ))
                        }
                    }
                insertTierBreaks(events, listOf(2, 4, 6, 8))
            }
            "families" -> {
                val seen = mutableSetOf<String>()
                activePlants
                    .filter { it.species.family != null }
                    .sortedBy { it.plant.createdAt }
                    .forEach { pwp ->
                        val family = pwp.species.family!!
                        if (seen.add(family)) {
                            events.add(MilestoneEvent(
                                label = "${pwp.species.familyCommonName ?: family} (${family})",
                                timestamp = pwp.plant.createdAt
                            ))
                        }
                    }
                insertTierBreaks(events, listOf(3, 5, 10, 15))
            }
            "repotting" -> {
                activePlants
                    .filter { it.plant.lastRepottedAt != null }
                    .sortedBy { it.plant.lastRepottedAt }
                    .forEach { pwp ->
                        events.add(MilestoneEvent(
                            label = pwp.species.commonName,
                            timestamp = pwp.plant.lastRepottedAt!!
                        ))
                    }
                insertTierBreaks(events, listOf(1, 5, 10, 25))
            }
            "species_collector" -> {
                activePlants.groupBy { it.species.id }.filter { it.value.size > 1 }
                    .forEach { (_, group) ->
                        val first = group.minByOrNull { it.plant.createdAt } ?: return@forEach
                        events.add(MilestoneEvent(
                            label = "${first.species.commonName} (${group.size})",
                            timestamp = first.plant.createdAt
                        ))
                    }
                events.sortBy { it.timestamp }
                insertTierBreaks(events, listOf(1, 3, 5, 10))
            }
            "seasonal", "monthly_consistency" -> {
                val cal = Calendar.getInstance()
                measurements.sortedBy { it.measuredAt }
                    .take(50)
                    .forEach { m ->
                        cal.timeInMillis = m.measuredAt
                        val month = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, java.util.Locale.getDefault()) ?: ""
                        val year = cal.get(Calendar.YEAR)
                        events.add(MilestoneEvent(
                            label = "$month $year",
                            timestamp = m.measuredAt
                        ))
                    }
            }
            "greenthumb" -> {
                activePlants.take(5).forEach { pwp ->
                    events.add(MilestoneEvent(
                        label = pwp.species.commonName,
                        timestamp = pwp.plant.createdAt
                    ))
                }
            }
        }
        return events
    }

    private fun insertTierBreaks(events: MutableList<MilestoneEvent>, thresholds: List<Int>) {
        thresholds.forEachIndexed { idx, threshold ->
            if (threshold <= events.size) {
                val insertAt = threshold
                if (insertAt <= events.size) {
                    events.add(insertAt, MilestoneEvent(
                        label = "Tier ${idx + 1} reached",
                        timestamp = events.getOrNull(threshold - 1)?.timestamp ?: 0L,
                        tierReached = idx + 1
                    ))
                }
            }
        }
    }
}
