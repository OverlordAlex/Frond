package com.itsabugnotafeature.planttracker.ui.insights

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.ai.GeminiNanoHelper
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.data.api.OpenMeteoClient
import com.itsabugnotafeature.planttracker.data.api.WateringWeatherNotes
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.OccupantEvent
import com.itsabugnotafeature.planttracker.data.entity.PlantOccupant
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.entity.Toxicity
import com.itsabugnotafeature.planttracker.data.entity.Fertilizer
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import com.itsabugnotafeature.planttracker.ui.achievements.MilestoneDefs
import com.itsabugnotafeature.planttracker.util.LightCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

// --- Tab enum ---

enum class InsightsTab { OVERVIEW, ROOMS, TRENDS, PROJECTIONS }

// --- Overview data models ---

data class BreakdownItem(val label: String, val count: Int, val plantDetails: List<Pair<String, String?>> = emptyList())

data class CareActual(
    val speciesName: String,
    val moistureRange: Pair<Float, Float>?,
    val moistureActual: Float?,
    val lightRange: Pair<Float, Float>?,
    val lightActual: Float?,
    val tempRange: Pair<Float, Float>?,
    val tempActual: Float?,
    val phRange: Pair<Float, Float>?,
    val phActual: Float?
)

data class WateringDisciplineItem(
    val plantName: String,
    val avgDaysBetween: Float,
    val eventCount: Int,
    val consistencyScore: Float
)

data class SeasonalItem(
    val speciesName: String,
    val months: Set<Int>,
    val needsRepot: Boolean,
    val lastRepottedLabel: String?
)

data class RepottingPlanItem(
    val plantName: String,
    val potDiameterCm: Float?,
    val daysSinceRepot: Long?,
    val urgency: RepotUrgency
)

enum class RepotUrgency { OK, DUE_SOON, OVERDUE, UNKNOWN }

data class DiversityStats(
    val uniqueSpecies: Int,
    val uniqueFamilies: Int,
    val uniqueRegions: Int,
    val growthRates: Map<String, Int>,
    val categories: Map<String, Int>
)

data class DirectionCount(val direction: String, val count: Int)

data class SeasonalCareSummary(
    val seasonName: String,
    val totalWaterings: Int,
    val totalFertilizations: Int,
    val totalMeasurements: Int,
    val newPlants: Int,
    val archivedPlants: Int,
    val bloomEvents: Int,
    val repottingEvents: Int,
    val lastYearComparison: SeasonalCareSummary? = null
)

data class OverviewData(
    val totalPlants: Int = 0,
    val healthScore: Float? = null,
    val inRangeCount: Int = 0,
    val totalReadings: Int = 0,
    val toxicity: List<BreakdownItem> = emptyList(),
    val soilType: List<BreakdownItem> = emptyList(),
    val potDiameter: List<BreakdownItem> = emptyList(),
    val repotting: List<BreakdownItem> = emptyList(),
    val wateringDiscipline: List<WateringDisciplineItem> = emptyList(),
    val seasonal: List<SeasonalItem> = emptyList(),
    val diversity: DiversityStats? = null,
    val directionCounts: List<DirectionCount> = emptyList(),
    val roomHighlights: List<RoomHighlight> = emptyList(),
    val trendHighlights: List<TrendHighlight> = emptyList(),
    val seasonalCareSummary: SeasonalCareSummary? = null
)

data class RoomHighlight(val room: String, val suitabilityPct: Int, val plantCount: Int)
data class TrendHighlight(val label: String, val description: String, val isPositive: Boolean)

// --- Rooms tab data ---

data class ReadingBreakdown(
    val type: String,
    val inRange: Int,
    val total: Int,
    val outOfRangePlants: List<String>
)

data class SpotClimate(
    val spot: String,
    val plantCount: Int,
    val avgLight: Float?,
    val avgMoisture: Float?,
    val issues: List<String>
)

data class MonthlyClimateSnapshot(
    val yearMonth: String,
    val avgTemp: Float?,
    val avgHumidity: Float?,
    val avgLight: Float?
)

data class RoomClimate(
    val room: String,
    val plantCount: Int,
    val avgTemp: Float?,
    val avgHumidity: Float?,
    val avgLight: Float?,
    val avgMoisture: Float?,
    val suitabilityPct: Int,
    val inRangeCount: Int,
    val totalChecks: Int,
    val windowDirections: Map<String, Int>,
    val isOutdoors: Boolean,
    val readingBreakdowns: List<ReadingBreakdown> = emptyList(),
    val spots: List<SpotClimate> = emptyList(),
    val climateHistory: List<MonthlyClimateSnapshot> = emptyList()
)

data class RoomMoveSuggestion(
    val plantName: String,
    val currentRoom: String,
    val suggestedRoom: String,
    val reason: String
)

data class RoomsData(
    val rooms: List<RoomClimate> = emptyList(),
    val moveSuggestions: List<RoomMoveSuggestion> = emptyList(),
    val roomComparison: Map<String, Map<String, Float>> = emptyMap(),
    val indoorOutdoorDelta: Map<String, Float>? = null
)

// --- Trends tab data ---

data class DataPoint(val timestamp: Long, val value: Float)

data class WateringTrend(
    val plantName: String,
    val intervalPoints: List<DataPoint>,
    val currentAvgDays: Float,
    val previousAvgDays: Float?,
    val trendPctChange: Float?
)

data class MoistureTrend(
    val plantName: String,
    val points: List<DataPoint>,
    val speciesMin: Float?,
    val speciesMax: Float?
)

data class GrowthTrend(
    val occupantName: String,
    val points: List<DataPoint>,
    val velocityCmPerMonth: Float?,
    val maxHeightCm: Int?,
    val currentHeightCm: Float?
)

data class BloomRecord(
    val occupantName: String,
    val budTimestamp: Long?,
    val bloomTimestamp: Long?,
    val endTimestamp: Long?,
    val budToBloomDays: Int?,
    val bloomDurationDays: Int?
)

data class MonthlyActivity(val yearMonth: String, val measurementCount: Int, val wateringCount: Int)

data class MoistureDecayCurve(
    val plantName: String,
    val decayRate: Float,
    val dataPoints: List<DataPoint>
)

data class SeasonalWaterDemand(
    val yearMonth: String,
    val totalWaterings: Int,
    val totalFertilizations: Int
)

data class OverUnderWateringAlert(
    val plantName: String,
    val type: String,
    val avgMoisture: Float,
    val speciesMin: Float?,
    val speciesMax: Float?
)

data class PotSizeWaterCorrelation(
    val label: String,
    val avgDiameterCm: Float,
    val avgWateringIntervalDays: Float,
    val plantCount: Int
)

data class SoilMoistureRetention(
    val soilType: String,
    val avgDecayRatePerDay: Float,
    val plantCount: Int
)

data class FertilizationCadence(
    val plantName: String,
    val avgDaysBetween: Float?,
    val totalEvents: Int,
    val lastFertilized: Long?
)

data class FertilizerCompositionInsight(
    val plantName: String,
    val productName: String,
    val npk: String,
    val lastUsedAt: Long?,
    val usageCount: Int,
    val qualitativeAlert: String? = null
)

data class FertilizerProductUsage(
    val productName: String,
    val npk: String,
    val totalUses: Int
)

data class GrowthPhase(
    val occupantName: String,
    val phases: List<PhaseSegment>
)

data class PhaseSegment(
    val startMonth: Int,
    val endMonth: Int,
    val type: String
)

data class GrowthProjection(
    val occupantName: String,
    val currentHeightCm: Float,
    val maxHeightCm: Int,
    val velocityCmPerMonth: Float,
    val estimatedMonthsToMax: Float?
)

data class BloomCalendarEntry(
    val speciesName: String,
    val expectedMonths: Set<Int>,
    val actualMonths: Set<Int>,
    val hasBloomedBefore: Boolean
)

data class EnvironmentalTrend(
    val label: String,
    val room: String?,
    val points: List<DataPoint>,
    val speciesMin: Float? = null,
    val speciesMax: Float? = null
)

data class CorrelationInsight(
    val title: String,
    val description: String,
    val factor1Label: String,
    val factor2Label: String,
    val correlationStrength: Float
)

data class HealthScoreSnapshot(
    val yearMonth: String,
    val score: Float
)

data class CareIntensityItem(
    val plantName: String,
    val score: Float,
    val wateringsPerWeek: Float,
    val measurementsPerWeek: Float,
    val outOfRangeCount: Int
)

data class DayOfWeekPattern(
    val dayOfWeek: Int,
    val dayName: String,
    val wateringCount: Int,
    val measurementCount: Int
)

data class TimeOfDayPattern(
    val hour: Int,
    val wateringCount: Int,
    val measurementCount: Int
)

data class NeglectAlert(
    val plantName: String,
    val daysSinceLastWatering: Long,
    val expectedIntervalDays: Long
)

data class CollectionTimelineEvent(
    val timestamp: Long,
    val type: String,
    val plantName: String
)

data class SpeciesPerformance(
    val speciesName: String,
    val inRangePct: Float,
    val growthRate: Float?,
    val bloomCount: Int,
    val survivalRate: Float,
    val compositeScore: Float
)

data class PhotoStats(
    val plantName: String,
    val photoCount: Int,
    val bloomPhotoCount: Int
)

data class LightGapAlert(
    val plantId: Long,
    val plantName: String,
    val deficientMonths: List<Int>,
    val currentDli: Float?,
    val requiredDli: Float?
)

data class GrowthVsPotBucket(
    val potSizeLabel: String,
    val avgGrowthVelocity: Float,
    val plantCount: Int
)

data class BloomFrequencyTrend(
    val speciesName: String,
    val yearlyBlooms: List<Pair<Int, Int>>,
    val trend: String
)

data class LightSeasonalPattern(
    val roomName: String,
    val monthlyAvgLux: List<Float?>,
    val speciesMinDli: Float? = null
)

data class TrendsData(
    val wateringTrends: List<WateringTrend> = emptyList(),
    val moistureTrends: List<MoistureTrend> = emptyList(),
    val growthTrends: List<GrowthTrend> = emptyList(),
    val bloomRecords: List<BloomRecord> = emptyList(),
    val monthlyActivity: List<MonthlyActivity> = emptyList(),
    val careStreak: Int = 0,
    val bestCareStreak: Int = 0,
    val survivalRate: Float? = null,
    val activePlants: Int = 0,
    val archivedPlants: Int = 0,
    val seasonalWaterDemand: List<SeasonalWaterDemand> = emptyList(),
    val overUnderAlerts: List<OverUnderWateringAlert> = emptyList(),
    val moistureDecayCurves: List<MoistureDecayCurve> = emptyList(),
    val potSizeCorrelation: List<PotSizeWaterCorrelation> = emptyList(),
    val soilRetention: List<SoilMoistureRetention> = emptyList(),
    val fertilizationCadence: List<FertilizationCadence> = emptyList(),
    val fertilizerComposition: List<FertilizerCompositionInsight> = emptyList(),
    val fertilizerProductOverview: List<FertilizerProductUsage> = emptyList(),
    val growthPhases: List<GrowthPhase> = emptyList(),
    val growthProjections: List<GrowthProjection> = emptyList(),
    val bloomCalendar: List<BloomCalendarEntry> = emptyList(),
    val environmentalTrends: List<EnvironmentalTrend> = emptyList(),
    val correlations: List<CorrelationInsight> = emptyList(),
    val healthScoreHistory: List<HealthScoreSnapshot> = emptyList(),
    val careIntensity: List<CareIntensityItem> = emptyList(),
    val dayOfWeekPatterns: List<DayOfWeekPattern> = emptyList(),
    val timeOfDayPatterns: List<TimeOfDayPattern> = emptyList(),
    val neglectAlerts: List<NeglectAlert> = emptyList(),
    val collectionTimeline: List<CollectionTimelineEvent> = emptyList(),
    val speciesPerformance: List<SpeciesPerformance> = emptyList(),
    val photoStats: List<PhotoStats> = emptyList(),
    val bloomCalendarActualVsExpected: List<BloomCalendarEntry> = emptyList(),
    val growthVsPotSize: List<GrowthVsPotBucket> = emptyList(),
    val bloomFrequencyTrends: List<BloomFrequencyTrend> = emptyList(),
    val lightSeasonalPatterns: List<LightSeasonalPattern> = emptyList()
)

// --- Projections tab data ---

data class WateringForecastItem(
    val plantName: String,
    val estimatedNextWatering: Long?,
    val avgIntervalDays: Float?,
    val weatherNote: String? = null
)

data class BloomForecastItem(
    val speciesName: String,
    val expectedMonths: Set<Int>,
    val hasBloomedBefore: Boolean,
    val lastBloomTimestamp: Long?
)

data class RepottingForecastItem(
    val plantName: String,
    val daysSinceRepot: Long?,
    val estimatedDaysUntilDue: Long?,
    val urgency: RepotUrgency
)

data class ProjectionsData(
    val wateringForecast: List<WateringForecastItem> = emptyList(),
    val bloomForecast: List<BloomForecastItem> = emptyList(),
    val repottingForecast: List<RepottingForecastItem> = emptyList(),
    val repottingPlan: List<RepottingPlanItem> = emptyList(),
    val weeklyWateringDays: Int = 0,
    val typicalWateringDays: List<String> = emptyList(),
    val monthlyMeasurementAvg: Float = 0f,
    val lightGapAlerts: List<LightGapAlert> = emptyList(),
    val projectedWateringDaysPerWeek: Float = 0f
)

// --- ViewModel ---

class InsightsViewModel(
    private val application: Application,
    private val repository: PlantRepository
) : ViewModel() {

    var selectedTab by mutableStateOf(InsightsTab.OVERVIEW)

    private val _overview = MutableStateFlow(OverviewData())
    val overview: StateFlow<OverviewData> = _overview.asStateFlow()

    private val _rooms = MutableStateFlow(RoomsData())
    val rooms: StateFlow<RoomsData> = _rooms.asStateFlow()

    private val _trends = MutableStateFlow(TrendsData())
    val trends: StateFlow<TrendsData> = _trends.asStateFlow()

    private val _projections = MutableStateFlow(ProjectionsData())
    val projections: StateFlow<ProjectionsData> = _projections.asStateFlow()

    private val _flavorText = MutableStateFlow<String?>(null)
    val flavorText: StateFlow<String?> = _flavorText.asStateFlow()

    private val _isGeneratingFlavor = MutableStateFlow(false)
    val isGeneratingFlavor: StateFlow<Boolean> = _isGeneratingFlavor.asStateFlow()

    val milestoneTiersReached: StateFlow<Int> =
        repository.getActivePlantsWithPhotos()
            .map { plants ->
                if (plants.isEmpty()) return@map 0
                val archived = repository.getArchivedPlantsWithPhotos().first()
                val measurements = repository.getAllActivePlantMeasurements()
                val watering = repository.getAllActiveWateringEvents()
                val milestones = MilestoneDefs.computeAll(plants, measurements, watering, archived)
                milestones.maxOfOrNull { it.tier } ?: 0
            }
            .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    private var flavorAttempted = false

    init {
        viewModelScope.launch {
            repository.getActivePlantsWithPhotos().collect { plants ->
                if (plants.isEmpty()) {
                    _overview.value = OverviewData()
                    _rooms.value = RoomsData()
                    _trends.value = TrendsData()
                    _projections.value = ProjectionsData()
                    _flavorText.value = null
                    _isGeneratingFlavor.value = false
                    flavorAttempted = false
                    return@collect
                }

                val archived = repository.getArchivedPlantsWithPhotos().first()
                val fertilizers = repository.getFertilizersIncludingArchived().first()
                val allMeasurements = repository.getAllActivePlantMeasurements()
                val allWatering = repository.getAllActiveWateringEvents()
                val allHeightEvents = repository.getAllActiveHeightEvents()
                val allFloweringEvents = repository.getAllActiveFloweringEvents()
                val allOccupants = repository.getAllActiveOccupants()
                val locations = repository.getLocationsSnapshot()

                withContext(Dispatchers.Default) {
                    val locationMap = locations.associateBy { it.id }
                    val measurementsByPlant = allMeasurements.groupBy { it.plantId }
                    val wateringByPlant = allWatering.groupBy { it.plantId }
                    fun plantLabel(pwp: PlantWithPhotos): String {
                        val loc = pwp.plant.locationId?.let { locationMap[it]?.displayName }
                        return if (loc != null) "${pwp.species.commonName} · $loc" else pwp.species.commonName
                    }
                    val plantNameMap = plants.associate { it.plant.id to plantLabel(it) }
                    val speciesPlants = plants.groupBy { it.species.id }

                    val roomsResult = buildRoomsData(plants, measurementsByPlant, locationMap, speciesPlants, plantNameMap)
                    _rooms.value = roomsResult

                    val trendsResult = buildTrendsData(
                        plants, archived, measurementsByPlant, wateringByPlant,
                        allHeightEvents, allFloweringEvents, allOccupants,
                        plantNameMap, allMeasurements, allWatering,
                        locationMap, fertilizers
                    )
                    _trends.value = trendsResult

                    val projectionsResult = buildProjectionsData(
                        plants, wateringByPlant, plantNameMap, allFloweringEvents, allOccupants,
                        allWatering, allMeasurements, locationMap
                    )
                    _projections.value = projectionsResult

                    val overviewResult = buildOverviewData(
                        plants, archived, allMeasurements, allWatering, allFloweringEvents,
                        measurementsByPlant, wateringByPlant, plantNameMap,
                        speciesPlants, locationMap, roomsResult, trendsResult
                    )
                    _overview.value = overviewResult
                }

                if (!flavorAttempted && _flavorText.value == null && !_isGeneratingFlavor.value) {
                    generateFlavorText(_overview.value)
                }
            }
        }
    }

    private suspend fun generateFlavorText(data: OverviewData) {
        if (data.totalPlants == 0) return
        flavorAttempted = true
        if (!GeminiNanoHelper.ensureAvailable()) return
        _isGeneratingFlavor.value = true
        try {
            val prompt = buildString {
                append("You are a friendly botanist. In 2-3 sentences, describe this plant collection's personality. ")
                append("Be warm and observational. ")
                append("Collection: ${data.totalPlants} plants, ")
                data.diversity?.let { d ->
                    append("${d.uniqueSpecies} species, ${d.uniqueFamilies} families, ")
                    append("${d.uniqueRegions} regions of origin. ")
                    if (d.growthRates.isNotEmpty()) append("Growth rates: ${d.growthRates.entries.joinToString { "${it.key}(${it.value})" }}. ")
                }
                data.healthScore?.let { append("Overall care score: ${(it * 100).toInt()}%. ") }
                val toxicCount = data.toxicity.find { it.label == "Toxic" || it.label == "Do not ingest" }?.count ?: 0
                if (toxicCount > 0) append("$toxicCount plants with toxicity concerns. ")
                val bloomers = data.seasonal.count { it.months.isNotEmpty() }
                if (bloomers > 0) append("$bloomers species with known bloom periods. ")
            }
            _flavorText.value = GeminiNanoHelper.generateText(prompt)
        } finally {
            _isGeneratingFlavor.value = false
        }
    }

    // ============================================================
    // Overview (inherits existing Collection Report logic)
    // ============================================================

    private fun buildOverviewData(
        plants: List<PlantWithPhotos>,
        archivedPlants: List<PlantWithPhotos>,
        allMeasurements: List<Measurement>,
        allWatering: List<WateringEvent>,
        allFloweringEvents: List<OccupantEvent>,
        measurementsByPlant: Map<Long, List<Measurement>>,
        wateringByPlant: Map<Long, List<WateringEvent>>,
        plantNameMap: Map<Long, String>,
        speciesPlants: Map<Long, List<PlantWithPhotos>>,
        locationMap: Map<Long, com.itsabugnotafeature.planttracker.data.entity.Location>,
        roomsResult: RoomsData,
        trendsResult: TrendsData
    ): OverviewData {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        fun plantDetails(list: List<PlantWithPhotos>): List<Pair<String, String?>> =
            list.map { pwp ->
                val loc = pwp.plant.locationId?.let { locationMap[it]?.displayName }
                pwp.species.commonName to loc
            }.sortedBy { it.first }

        val toxicity = plants
            .groupBy { Toxicity.fromDbValue(it.species.toxicity).name }
            .map { (key, list) ->
                val label = when (key) {
                    "NON_TOXIC" -> "Non-toxic"
                    "TOXIC" -> "Toxic"
                    "DO_NOT_INGEST" -> "Do not ingest"
                    else -> "Unknown"
                }
                BreakdownItem(label, list.size, plantDetails(list))
            }
            .sortedByDescending { it.count }

        val soilType = plants
            .groupBy { it.plant.soilType ?: "Not set" }
            .map { (key, list) -> BreakdownItem(key, list.size, plantDetails(list)) }
            .sortedByDescending { it.count }

        val potSizeOrder = listOf("Small (<10 cm)", "Medium (10–20 cm)", "Large (20–30 cm)", "XL (30+ cm)", "Not set")
        val potDiameter = plants
            .groupBy { p ->
                p.plant.potDiameterCm?.let { d ->
                    when {
                        d < 10 -> "Small (<10 cm)"
                        d < 20 -> "Medium (10–20 cm)"
                        d < 30 -> "Large (20–30 cm)"
                        else -> "XL (30+ cm)"
                    }
                } ?: "Not set"
            }
            .map { (key, list) -> BreakdownItem(key, list.size, plantDetails(list)) }
            .sortedBy { potSizeOrder.indexOf(it.label).let { idx -> if (idx < 0) potSizeOrder.size else idx } }

        val repotting = plants
            .groupBy { p ->
                p.plant.lastRepottedAt?.let { ts ->
                    val daysSince = (now - ts) / dayMs
                    when {
                        daysSince < 90 -> "< 3 months"
                        daysSince < 180 -> "3–6 months"
                        daysSince < 365 -> "6–12 months"
                        daysSince < 730 -> "1–2 years"
                        else -> "2+ years"
                    }
                } ?: "Never repotted"
            }
            .map { (key, list) -> BreakdownItem(key, list.size, plantDetails(list)) }
            .sortedByDescending { it.count }

        val wateringDiscipline = wateringByPlant.mapNotNull { (plantId, events) ->
            if (events.size < 2) return@mapNotNull null
            val sorted = events.sortedBy { it.timestamp }
            val intervals = sorted.zipWithNext { a, b -> (b.timestamp - a.timestamp).toFloat() / dayMs }
            val avg = intervals.average().toFloat()
            val stdDev = if (intervals.size > 1) {
                sqrt(intervals.map { (it - avg) * (it - avg) }.average()).toFloat()
            } else 0f
            val consistency = if (avg > 0) (1f - (stdDev / avg)).coerceIn(0f, 1f) else 0f
            WateringDisciplineItem(
                plantName = plantNameMap[plantId] ?: "Plant #$plantId",
                avgDaysBetween = avg,
                eventCount = events.size,
                consistencyScore = consistency
            )
        }.sortedBy { it.avgDaysBetween }

        var inRange = 0
        var totalReadings = 0

        speciesPlants.forEach { (_, speciesPlantList) ->
            val species = speciesPlantList.first().species
            val plantAvgs = speciesPlantList.mapNotNull { pwp ->
                val last5 = measurementsByPlant[pwp.plant.id]
                    ?.sortedByDescending { it.measuredAt }
                    ?.take(5)
                    ?: return@mapNotNull null
                if (last5.isEmpty()) return@mapNotNull null
                CareAvg(
                    moisture = last5.mapNotNull { it.soilMoisture }.takeIf { it.isNotEmpty() }?.average()?.let { it * 10.0 }?.toFloat(),
                    light = last5.mapNotNull { it.light }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                    temp = last5.mapNotNull { it.airTemperature }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                    ph = last5.mapNotNull { it.ph }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                )
            }
            if (plantAvgs.isEmpty()) return@forEach

            fun avgField(extract: (CareAvg) -> Float?): Float? {
                val vals = plantAvgs.mapNotNull(extract)
                return if (vals.isNotEmpty()) vals.average().toFloat() else null
            }

            fun checkRange(actual: Float?, min: Number?, max: Number?) {
                if (actual != null && min != null && max != null) {
                    totalReadings++
                    if (actual in min.toFloat()..max.toFloat()) inRange++
                }
            }

            checkRange(avgField { it.moisture }, species.minSoilMoisture, species.maxSoilMoisture)
            checkRange(avgField { it.light }, species.minLightLux, species.maxLightLux)
            checkRange(avgField { it.temp }, species.minTempC, species.maxTempC)
            checkRange(avgField { it.ph }, species.minPh, species.maxPh)
        }

        val healthScore = if (totalReadings > 0) inRange.toFloat() / totalReadings else null

        val monthNames = listOf("jan","feb","mar","apr","may","jun","jul","aug","sep","oct","nov","dec")
        val seasonal = speciesPlants.mapNotNull { (_, speciesPlantList) ->
            val species = speciesPlantList.first().species
            val bloomMonths = species.bloomMonths?.split(",")?.mapNotNull { token ->
                val t = token.trim().lowercase()
                monthNames.indexOfFirst { t.startsWith(it) }.takeIf { it >= 0 }
                    ?: t.toIntOrNull()?.let { (it - 1).coerceIn(0, 11) }
            }?.toSet() ?: emptySet()
            val oldestRepot = speciesPlantList.mapNotNull { it.plant.lastRepottedAt }.minOrNull()
            val needsRepot = oldestRepot?.let { (now - it) / dayMs > 365 } ?: false
            val repotLabel = oldestRepot?.let { ts ->
                val months = ((now - ts) / (dayMs * 30)).toInt()
                when {
                    months < 1 -> "< 1 month ago"
                    months < 12 -> "$months months ago"
                    else -> "${months / 12} year${if (months / 12 > 1) "s" else ""} ago"
                }
            }
            if (bloomMonths.isEmpty() && !needsRepot) return@mapNotNull null
            SeasonalItem(speciesName = species.commonName, months = bloomMonths, needsRepot = needsRepot, lastRepottedLabel = repotLabel)
        }.sortedBy { it.months.minOrNull() ?: 12 }

        val uniqueSpecies = speciesPlants.size
        val uniqueFamilies = plants.mapNotNull { it.species.family }.distinct().size
        val uniqueRegions = plants.mapNotNull { it.species.nativeRegion }.distinct().size
        val growthRates = plants.mapNotNull { it.species.growthRate }
            .groupBy { it.replaceFirstChar { c -> c.uppercase() } }
            .mapValues { it.value.size }
        val categories = plants.mapNotNull { it.species.category }
            .groupBy { it.replaceFirstChar { c -> c.uppercase() } }
            .mapValues { it.value.size }

        val diversity = DiversityStats(uniqueSpecies, uniqueFamilies, uniqueRegions, growthRates, categories)

        val directionCounts = plants
            .mapNotNull { pwp -> pwp.plant.locationId?.let { locationMap[it]?.windowDirection } }
            .filter { it.isNotBlank() }
            .groupBy { it }
            .map { (dir, list) -> DirectionCount(dir, list.size) }
            .sortedByDescending { it.count }

        val roomHighlights = roomsResult.rooms
            .sortedByDescending { it.suitabilityPct }
            .take(3)
            .map { RoomHighlight(it.room, it.suitabilityPct, it.plantCount) }

        val trendHighlights = buildTrendHighlights(trendsResult)

        val validArchived = archivedPlants.filter { it.plant.archiveReason != "Was never in collection" }
        val seasonalCareSummary = buildSeasonalCareSummary(
            now = now,
            plants = plants,
            archivedPlants = validArchived,
            allMeasurements = allMeasurements,
            allWatering = allWatering,
            allFloweringEvents = allFloweringEvents
        )

        return OverviewData(
            totalPlants = plants.size, healthScore = healthScore,
            inRangeCount = inRange, totalReadings = totalReadings,
            toxicity = toxicity, soilType = soilType, potDiameter = potDiameter,
            repotting = repotting, wateringDiscipline = wateringDiscipline,
            seasonal = seasonal, diversity = diversity,
            directionCounts = directionCounts,
            roomHighlights = roomHighlights, trendHighlights = trendHighlights,
            seasonalCareSummary = seasonalCareSummary
        )
    }

    private fun seasonBoundsContaining(dateMs: Long): Triple<String, Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMs }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH)

        fun atDayStart(year: Int, month: Int, day: Int): Long =
            Calendar.getInstance().run {
                set(year, month, day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                timeInMillis
            }

        fun endOfMonth(year: Int, month: Int, day: Int): Long =
            Calendar.getInstance().run {
                set(year, month, day, 23, 59, 59)
                set(Calendar.MILLISECOND, 999)
                timeInMillis
            }

        fun winterEndFeb(year: Int): Long =
            Calendar.getInstance().run {
                set(year, Calendar.FEBRUARY, 1)
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
                timeInMillis
            }

        return when (m) {
            Calendar.MARCH, Calendar.APRIL, Calendar.MAY ->
                Triple("Spring", atDayStart(y, Calendar.MARCH, 1), endOfMonth(y, Calendar.MAY, 31))
            Calendar.JUNE, Calendar.JULY, Calendar.AUGUST ->
                Triple("Summer", atDayStart(y, Calendar.JUNE, 1), endOfMonth(y, Calendar.AUGUST, 31))
            Calendar.SEPTEMBER, Calendar.OCTOBER, Calendar.NOVEMBER ->
                Triple("Autumn", atDayStart(y, Calendar.SEPTEMBER, 1), endOfMonth(y, Calendar.NOVEMBER, 30))
            Calendar.DECEMBER ->
                Triple("Winter", atDayStart(y, Calendar.DECEMBER, 1), winterEndFeb(y + 1))
            else ->
                Triple("Winter", atDayStart(y - 1, Calendar.DECEMBER, 1), winterEndFeb(y))
        }
    }

    private fun seasonalMetricsForRange(
        seasonName: String,
        rangeStart: Long,
        rangeEnd: Long,
        plants: List<PlantWithPhotos>,
        archivedPlants: List<PlantWithPhotos>,
        allMeasurements: List<Measurement>,
        allWatering: List<WateringEvent>,
        allFloweringEvents: List<OccupantEvent>
    ): SeasonalCareSummary {
        fun inSeason(ts: Long) = ts in rangeStart..rangeEnd
        val waterings = allWatering.count { it.type == WateringEvent.TYPE_WATERED && inSeason(it.timestamp) }
        val fertilizations = allWatering.count { it.type == WateringEvent.TYPE_FERTILIZED && inSeason(it.timestamp) }
        val repotting = allWatering.count { it.type == WateringEvent.TYPE_REPOTTED && inSeason(it.timestamp) }
        val measurements = allMeasurements.count { inSeason(it.measuredAt) }
        val newPlants = plants.count { inSeason(it.plant.createdAt) }
        val archivedCount = archivedPlants.count { it.plant.archivedAt?.let { ts -> inSeason(ts) } == true }
        val blooms = allFloweringEvents.count {
            it.type == OccupantEvent.TYPE_BLOOMED && inSeason(it.timestamp)
        }
        return SeasonalCareSummary(
            seasonName = seasonName,
            totalWaterings = waterings,
            totalFertilizations = fertilizations,
            totalMeasurements = measurements,
            newPlants = newPlants,
            archivedPlants = archivedCount,
            bloomEvents = blooms,
            repottingEvents = repotting,
            lastYearComparison = null
        )
    }

    private fun buildSeasonalCareSummary(
        now: Long,
        plants: List<PlantWithPhotos>,
        archivedPlants: List<PlantWithPhotos>,
        allMeasurements: List<Measurement>,
        allWatering: List<WateringEvent>,
        allFloweringEvents: List<OccupantEvent>
    ): SeasonalCareSummary {
        val (seasonName, curStart, curEnd) = seasonBoundsContaining(now)
        val current = seasonalMetricsForRange(
            seasonName, curStart, curEnd, plants, archivedPlants,
            allMeasurements, allWatering, allFloweringEvents
        )
        val midSeason = (curStart + curEnd) / 2
        val prevAnchor = Calendar.getInstance().apply {
            timeInMillis = midSeason
            add(Calendar.YEAR, -1)
        }
        val (prevSeasonName, prevStart, prevEnd) = seasonBoundsContaining(prevAnchor.timeInMillis)
        val previousYear = seasonalMetricsForRange(
            prevSeasonName, prevStart, prevEnd, plants, archivedPlants,
            allMeasurements, allWatering, allFloweringEvents
        )
        val prevHasData = previousYear.totalWaterings + previousYear.totalFertilizations +
            previousYear.totalMeasurements + previousYear.newPlants + previousYear.archivedPlants +
            previousYear.bloomEvents + previousYear.repottingEvents > 0
        return current.copy(lastYearComparison = if (prevHasData) previousYear else null)
    }

    private fun buildTrendHighlights(trends: TrendsData): List<TrendHighlight> {
        val highlights = mutableListOf<TrendHighlight>()
        trends.wateringTrends.filter { it.trendPctChange != null }.let { wt ->
            val thirstier = wt.filter { (it.trendPctChange ?: 0f) < -15f }
            if (thirstier.isNotEmpty()) {
                highlights.add(TrendHighlight(
                    "Water demand rising",
                    "${thirstier.size} plant${if (thirstier.size > 1) "s" else ""} needing water more often",
                    isPositive = false
                ))
            }
        }
        trends.growthTrends.filter { (it.velocityCmPerMonth ?: 0f) > 0f }.let { gt ->
            val fastest = gt.maxByOrNull { it.velocityCmPerMonth ?: 0f }
            if (fastest != null) {
                val v = fastest.velocityCmPerMonth ?: 0f
                highlights.add(TrendHighlight(
                    "Active growth",
                    "${fastest.occupantName} growing ${"%.1f".format(v)} cm/mo",
                    isPositive = true
                ))
            }
        }
        if (trends.careStreak > 7) {
            highlights.add(TrendHighlight(
                "Care streak",
                "${trends.careStreak}-day streak of plant care activity",
                isPositive = true
            ))
        }
        trends.survivalRate?.let { rate ->
            if (rate >= 0.9f && trends.archivedPlants > 0) {
                highlights.add(TrendHighlight(
                    "High survival",
                    "${(rate * 100).roundToInt()}% survival rate across ${trends.activePlants + trends.archivedPlants} plants",
                    isPositive = true
                ))
            }
        }
        return highlights.take(4)
    }

    // ============================================================
    // Rooms tab
    // ============================================================

    private fun buildRoomsData(
        plants: List<PlantWithPhotos>,
        measurementsByPlant: Map<Long, List<Measurement>>,
        locationMap: Map<Long, com.itsabugnotafeature.planttracker.data.entity.Location>,
        speciesPlants: Map<Long, List<PlantWithPhotos>>,
        plantNameMap: Map<Long, String>
    ): RoomsData {
        val plantsByRoom = plants.groupBy { pwp ->
            pwp.plant.locationId?.let { locationMap[it]?.room } ?: "No Room"
        }

        val roomClimates = plantsByRoom.map { (room, roomPlants) ->
            val allRoomMeasurements = roomPlants.flatMap { pwp ->
                measurementsByPlant[pwp.plant.id] ?: emptyList()
            }
            val recentMeasurements = allRoomMeasurements
                .sortedByDescending { it.measuredAt }
                .take(roomPlants.size * 5)

            val avgTemp = recentMeasurements.mapNotNull { it.airTemperature }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
            val avgHumidity = recentMeasurements.mapNotNull { it.humidity }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
            val avgLight = recentMeasurements.mapNotNull { it.light }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
            val avgMoisture = recentMeasurements.mapNotNull { it.soilMoisture }.takeIf { it.isNotEmpty() }?.average()?.toFloat()

            val calHistory = Calendar.getInstance()
            val historyByMonth = mutableMapOf<String, Triple<MutableList<Float>, MutableList<Float>, MutableList<Float>>>()
            allRoomMeasurements.forEach { m ->
                calHistory.timeInMillis = m.measuredAt
                val ym = "${calHistory.get(Calendar.YEAR)}-${(calHistory.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
                val t = historyByMonth.getOrPut(ym) { Triple(mutableListOf(), mutableListOf(), mutableListOf()) }
                m.airTemperature?.let { t.first.add(it) }
                m.humidity?.let { t.second.add(it.toFloat()) }
                m.light?.let { t.third.add(it) }
            }
            val climateHistory = historyByMonth.entries
                .sortedBy { it.key }
                .map { (ym, triple) ->
                    MonthlyClimateSnapshot(
                        yearMonth = ym,
                        avgTemp = triple.first.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                        avgHumidity = triple.second.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                        avgLight = triple.third.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                    )
                }

            var inRangeCount = 0
            var totalChecks = 0
            val typeCounters = mutableMapOf<String, Pair<Int, Int>>()
            val typeOutOfRange = mutableMapOf<String, MutableList<String>>()

            roomPlants.forEach { pwp ->
                val species = pwp.species
                val plantName = plantNameMap[pwp.plant.id] ?: (species.commonName ?: species.scientificName)
                val last5 = measurementsByPlant[pwp.plant.id]
                    ?.sortedByDescending { it.measuredAt }
                    ?.take(5)
                    ?: return@forEach
                if (last5.isEmpty()) return@forEach

                fun check(type: String, values: List<Float>, min: Number?, max: Number?) {
                    if (values.isNotEmpty() && min != null && max != null) {
                        totalChecks++
                        val avg = values.average().toFloat()
                        val inRange = avg in min.toFloat()..max.toFloat()
                        if (inRange) inRangeCount++
                        val (prevIn, prevTotal) = typeCounters[type] ?: (0 to 0)
                        typeCounters[type] = (prevIn + if (inRange) 1 else 0) to (prevTotal + 1)
                        if (!inRange) {
                            typeOutOfRange.getOrPut(type) { mutableListOf() }.add(plantName)
                        }
                    }
                }
                check("Moisture", last5.mapNotNull { it.soilMoisture?.let { m -> m * 10f } }, species.minSoilMoisture, species.maxSoilMoisture)
                check("Light", last5.mapNotNull { it.light }, species.minLightLux, species.maxLightLux)
                check("Temperature", last5.mapNotNull { it.airTemperature }, species.minTempC, species.maxTempC)
                check("Humidity", last5.mapNotNull { it.humidity?.toFloat() }, species.minHumidity, species.maxHumidity)
            }

            val readingBreakdowns = typeCounters.map { (type, pair) ->
                ReadingBreakdown(type, pair.first, pair.second, typeOutOfRange[type] ?: emptyList())
            }.sortedBy { it.type }

            val spotClimates = roomPlants
                .groupBy { pwp ->
                    pwp.plant.locationId?.let { locationMap[it]?.spot }?.takeIf { it.isNotBlank() } ?: "General"
                }
                .map { (spot, spotPlants) ->
                    val spotMeasurements = spotPlants.flatMap { measurementsByPlant[it.plant.id] ?: emptyList() }
                        .sortedByDescending { it.measuredAt }
                        .take(spotPlants.size * 5)
                    val spotLight = spotMeasurements.mapNotNull { it.light }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                    val spotMoist = spotMeasurements.mapNotNull { it.soilMoisture }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                    val issues = mutableListOf<String>()
                    spotPlants.forEach { pwp ->
                        val sp = pwp.species
                        val last = measurementsByPlant[pwp.plant.id]?.sortedByDescending { it.measuredAt }?.take(3) ?: return@forEach
                        val avgL = last.mapNotNull { it.light }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                        val pName = plantNameMap[pwp.plant.id] ?: (sp.commonName ?: sp.scientificName)
                        if (avgL != null && sp.minLightLux != null && avgL < sp.minLightLux.toFloat()) {
                            issues.add("$pName: low light")
                        }
                        if (avgL != null && sp.maxLightLux != null && avgL > sp.maxLightLux.toFloat()) {
                            issues.add("$pName: too much light")
                        }
                    }
                    SpotClimate(spot, spotPlants.size, spotLight, spotMoist, issues)
                }

            val suitability = if (totalChecks > 0) ((inRangeCount.toFloat() / totalChecks) * 100).roundToInt() else 0
            val directions = roomPlants
                .mapNotNull { pwp -> pwp.plant.locationId?.let { locationMap[it]?.windowDirection } }
                .filter { it.isNotBlank() }
                .groupBy { it }
                .mapValues { it.value.size }
            val isOutdoors = roomPlants.any { pwp -> pwp.plant.locationId?.let { locationMap[it]?.isOutdoors } == true }

            RoomClimate(room, roomPlants.size, avgTemp, avgHumidity, avgLight, avgMoisture,
                suitability, inRangeCount, totalChecks, directions, isOutdoors, readingBreakdowns, spotClimates, climateHistory)
        }.sortedByDescending { it.suitabilityPct }

        val comparisonMap = roomClimates.associate { rc ->
            rc.room to mapOf(
                "Temperature" to (rc.avgTemp ?: 0f),
                "Humidity" to (rc.avgHumidity ?: 0f),
                "Light" to (rc.avgLight ?: 0f),
                "Moisture" to (rc.avgMoisture ?: 0f),
                "Suitability" to rc.suitabilityPct.toFloat()
            )
        }

        val indoorRooms = roomClimates.filter { !it.isOutdoors && it.plantCount > 0 }
        val outdoorRooms = roomClimates.filter { it.isOutdoors && it.plantCount > 0 }
        val indoorOutdoorDelta = if (indoorRooms.isNotEmpty() && outdoorRooms.isNotEmpty()) {
            fun avgOf(selector: (RoomClimate) -> Float?): Float {
                val vals = indoorRooms.mapNotNull(selector)
                return if (vals.isNotEmpty()) vals.average().toFloat() else 0f
            }
            fun outAvg(selector: (RoomClimate) -> Float?): Float {
                val vals = outdoorRooms.mapNotNull(selector)
                return if (vals.isNotEmpty()) vals.average().toFloat() else 0f
            }
            val it = avgOf { it.avgTemp }
            val ot = outAvg { it.avgTemp }
            val ih = avgOf { it.avgHumidity }
            val oh = outAvg { it.avgHumidity }
            val il = avgOf { it.avgLight }
            val ol = outAvg { it.avgLight }
            mapOf(
                "Temperature" to (ot - it),
                "Humidity" to (oh - ih),
                "Light" to (ol - il)
            )
        } else null

        val moveSuggestions = buildMoveSuggestions(plants, measurementsByPlant, locationMap, roomClimates, plantNameMap)

        return RoomsData(roomClimates, moveSuggestions, comparisonMap, indoorOutdoorDelta)
    }

    private fun buildMoveSuggestions(
        plants: List<PlantWithPhotos>,
        measurementsByPlant: Map<Long, List<Measurement>>,
        locationMap: Map<Long, com.itsabugnotafeature.planttracker.data.entity.Location>,
        roomClimates: List<RoomClimate>,
        plantNameMap: Map<Long, String>
    ): List<RoomMoveSuggestion> {
        if (roomClimates.size < 2) return emptyList()

        val suggestions = mutableListOf<RoomMoveSuggestion>()
        for (pwp in plants) {
            val species = pwp.species
            val currentRoom = pwp.plant.locationId?.let { locationMap[it]?.room } ?: continue
            val last5 = measurementsByPlant[pwp.plant.id]
                ?.sortedByDescending { it.measuredAt }
                ?.take(5)
                ?: continue
            if (last5.isEmpty()) continue

            val avgLight = last5.mapNotNull { it.light }.takeIf { it.isNotEmpty() }?.average()?.toFloat() ?: continue
            val minLight = species.minLightLux?.toFloat() ?: continue
            val maxLight = species.maxLightLux?.toFloat() ?: continue

            if (avgLight in minLight..maxLight) continue

            val needsBrighter = avgLight < minLight
            val betterRoom = roomClimates
                .filter { it.room != currentRoom && it.avgLight != null }
                .let { rooms ->
                    if (needsBrighter) rooms.maxByOrNull { it.avgLight!! }
                    else rooms.minByOrNull { it.avgLight!! }
                }
                ?: continue

            if (betterRoom.avgLight != null) {
                val wouldBeInRange = betterRoom.avgLight in minLight..maxLight
                if (wouldBeInRange) {
                    val reason = if (needsBrighter) "needs more light" else "getting too much light"
                    suggestions.add(RoomMoveSuggestion(plantNameMap[pwp.plant.id] ?: species.commonName, currentRoom, betterRoom.room, reason))
                }
            }
        }
        return suggestions.take(5)
    }

    // ============================================================
    // Trends tab
    // ============================================================

    private fun buildTrendsData(
        plants: List<PlantWithPhotos>,
        archivedPlants: List<PlantWithPhotos>,
        measurementsByPlant: Map<Long, List<Measurement>>,
        wateringByPlant: Map<Long, List<WateringEvent>>,
        allHeightEvents: List<OccupantEvent>,
        allFloweringEvents: List<OccupantEvent>,
        allOccupants: List<PlantOccupant>,
        plantNameMap: Map<Long, String>,
        allMeasurements: List<Measurement>,
        allWatering: List<WateringEvent>,
        locationMap: Map<Long, com.itsabugnotafeature.planttracker.data.entity.Location>,
        fertilizers: List<Fertilizer>
    ): TrendsData {
        val dayMs = 86_400_000L
        val now = System.currentTimeMillis()

        val wateringTrends = wateringByPlant.mapNotNull { (plantId, events) ->
            if (events.size < 4) return@mapNotNull null
            val sorted = events.sortedBy { it.timestamp }
            val intervals = sorted.zipWithNext { a, b ->
                DataPoint(b.timestamp, (b.timestamp - a.timestamp).toFloat() / dayMs)
            }
            val currentAvg = intervals.takeLast(3).map { it.value }.average().toFloat()
            val prevAvg = if (intervals.size >= 6) {
                intervals.dropLast(3).takeLast(3).map { it.value }.average().toFloat()
            } else null
            val trendPct = prevAvg?.takeIf { kotlin.math.abs(it) > 1e-3f }?.let { ((currentAvg - it) / it) * 100f }

            WateringTrend(
                plantName = plantNameMap[plantId] ?: "Plant #$plantId",
                intervalPoints = intervals,
                currentAvgDays = currentAvg,
                previousAvgDays = prevAvg,
                trendPctChange = trendPct
            )
        }.sortedBy { it.trendPctChange ?: 0f }

        val moistureTrends = plants.mapNotNull { pwp ->
            val measurements = measurementsByPlant[pwp.plant.id]
                ?.filter { it.soilMoisture != null }
                ?.sortedBy { it.measuredAt }
                ?: return@mapNotNull null
            if (measurements.size < 3) return@mapNotNull null
            MoistureTrend(
                plantName = plantNameMap[pwp.plant.id] ?: pwp.species.commonName,
                points = measurements.map { DataPoint(it.measuredAt, it.soilMoisture!! * 10f) },
                speciesMin = pwp.species.minSoilMoisture?.toFloat(),
                speciesMax = pwp.species.maxSoilMoisture?.toFloat()
            )
        }

        val occupantNameMap = mutableMapOf<Long, String>()
        val occupantSpeciesMap = mutableMapOf<Long, Long>()
        allOccupants.forEach { occ ->
            val plant = plants.find { it.plant.id == occ.plantId }
            occupantNameMap[occ.id] = plant?.let { plantNameMap[it.plant.id] } ?: "Unknown"
            occupantSpeciesMap[occ.id] = occ.speciesId
        }

        val heightsByOccupant = allHeightEvents.groupBy { it.occupantId }
        val growthTrends = heightsByOccupant.mapNotNull { (occupantId, events) ->
            if (events.size < 2) return@mapNotNull null
            val sorted = events.sortedBy { it.timestamp }
            val points = sorted.mapNotNull { e -> e.value?.let { DataPoint(e.timestamp, it) } }
            if (points.size < 2) return@mapNotNull null

            val firstPt = points.first()
            val lastPt = points.last()
            val monthsElapsed = (lastPt.timestamp - firstPt.timestamp).toFloat() / (dayMs * 30.44f)
            val velocity = if (monthsElapsed > 0.5f) (lastPt.value - firstPt.value) / monthsElapsed else null

            val speciesId = occupantSpeciesMap[occupantId]
            val maxHeight = speciesId?.let { sid -> plants.find { it.species.id == sid }?.species?.maxHeightCm }

            GrowthTrend(
                occupantName = occupantNameMap[occupantId] ?: "Unknown",
                points = points,
                velocityCmPerMonth = velocity,
                maxHeightCm = maxHeight,
                currentHeightCm = lastPt.value
            )
        }.sortedByDescending { it.velocityCmPerMonth ?: 0f }

        fun growthPotBucketLabel(d: Float): String = when {
            d <= 12f -> "Small (≤12cm)"
            d <= 20f -> "Medium (13-20cm)"
            else -> "Large (>20cm)"
        }
        val velocitiesByPotBucket = mutableMapOf<String, MutableList<Float>>()
        heightsByOccupant.forEach { (occupantId, rawEvents) ->
            if (rawEvents.size < 2) return@forEach
            val sorted = rawEvents.sortedBy { it.timestamp }
            val points = sorted.mapNotNull { e -> e.value?.let { DataPoint(e.timestamp, it) } }
            if (points.size < 2) return@forEach
            val plantId = allOccupants.find { it.id == occupantId }?.plantId ?: return@forEach
            val potCm = plants.find { it.plant.id == plantId }?.plant?.potDiameterCm ?: return@forEach
            val bucketLabel = growthPotBucketLabel(potCm)
            val firstPt = points.first()
            val lastPt = points.last()
            val monthsElapsed = (lastPt.timestamp - firstPt.timestamp).toFloat() / (dayMs * 30.44f)
            if (monthsElapsed <= 0.5f) return@forEach
            val vel = (lastPt.value - firstPt.value) / monthsElapsed
            velocitiesByPotBucket.getOrPut(bucketLabel) { mutableListOf() }.add(vel)
        }
        val growthPotBucketOrder = listOf("Small (≤12cm)", "Medium (13-20cm)", "Large (>20cm)")
        val growthVsPotSize = growthPotBucketOrder.mapNotNull { label ->
            val velList = velocitiesByPotBucket[label] ?: return@mapNotNull null
            if (velList.isEmpty()) return@mapNotNull null
            GrowthVsPotBucket(label, velList.average().toFloat(), velList.size)
        }

        val floweringByOccupant = allFloweringEvents.groupBy { it.occupantId }
        val bloomRecords = floweringByOccupant.flatMap { (occupantId, events) ->
            val sorted = events.sortedBy { it.timestamp }
            val records = mutableListOf<BloomRecord>()
            var budTs: Long? = null
            var bloomTs: Long? = null

            for (event in sorted) {
                when (event.type) {
                    OccupantEvent.TYPE_BUD_APPEARED -> {
                        budTs = event.timestamp
                        bloomTs = null
                    }
                    OccupantEvent.TYPE_BLOOMED -> bloomTs = event.timestamp
                    OccupantEvent.TYPE_FLOWER_ENDED -> {
                        records.add(BloomRecord(
                            occupantName = occupantNameMap[occupantId] ?: "Unknown",
                            budTimestamp = budTs,
                            bloomTimestamp = bloomTs,
                            endTimestamp = event.timestamp,
                            budToBloomDays = if (budTs != null && bloomTs != null) ((bloomTs - budTs) / dayMs).toInt() else null,
                            bloomDurationDays = if (bloomTs != null) ((event.timestamp - bloomTs) / dayMs).toInt() else null
                        ))
                        budTs = null
                        bloomTs = null
                    }
                }
            }
            if (budTs != null || bloomTs != null) {
                records.add(BloomRecord(
                    occupantName = occupantNameMap[occupantId] ?: "Unknown",
                    budTimestamp = budTs, bloomTimestamp = bloomTs,
                    endTimestamp = null, budToBloomDays = null, bloomDurationDays = null
                ))
            }
            records
        }

        val cal = Calendar.getInstance()
        val activityByMonth = mutableMapOf<String, Pair<Int, Int>>()
        allMeasurements.forEach { m ->
            cal.timeInMillis = m.measuredAt
            val key = "${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
            val (mc, wc) = activityByMonth.getOrDefault(key, 0 to 0)
            activityByMonth[key] = (mc + 1) to wc
        }
        allWatering.forEach { w ->
            cal.timeInMillis = w.timestamp
            val key = "${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
            val (mc, wc) = activityByMonth.getOrDefault(key, 0 to 0)
            activityByMonth[key] = mc to (wc + 1)
        }
        val monthlyActivity = activityByMonth.entries
            .sortedBy { it.key }
            .map { (key, counts) -> MonthlyActivity(key, counts.first, counts.second) }

        val allActionDays = mutableSetOf<Long>()
        allMeasurements.forEach { allActionDays.add(it.measuredAt / dayMs) }
        allWatering.forEach { allActionDays.add(it.timestamp / dayMs) }
        val sortedDays = allActionDays.sorted()
        val today = now / dayMs
        var currentStreak = 0
        var bestStreak = 0
        var streak = 0
        for (i in sortedDays.indices) {
            if (i == 0 || sortedDays[i] == sortedDays[i - 1] + 1) {
                streak++
            } else {
                bestStreak = maxOf(bestStreak, streak)
                streak = 1
            }
            if (sortedDays[i] == today || sortedDays[i] == today - 1) {
                currentStreak = streak
            }
        }
        bestStreak = maxOf(bestStreak, streak)

        val validArchived = archivedPlants.filter { it.plant.archiveReason != "Was never in collection" }
        val totalEver = plants.size + validArchived.size
        val survivalRate = if (totalEver > 0) plants.size.toFloat() / totalEver else null

        val seasonalWaterMap = mutableMapOf<String, Pair<Int, Int>>()
        allWatering.forEach { w ->
            cal.timeInMillis = w.timestamp
            val key = "${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
            val p = seasonalWaterMap.getOrDefault(key, 0 to 0)
            seasonalWaterMap[key] = when (w.type) {
                WateringEvent.TYPE_FERTILIZED -> p.first to (p.second + 1)
                else -> (p.first + 1) to p.second
            }
        }
        val seasonalWaterDemand = seasonalWaterMap.entries
            .sortedBy { it.key }
            .map { SeasonalWaterDemand(it.key, it.value.first, it.value.second) }

        val overUnderAlerts = plants.mapNotNull { pwp ->
            val last5 = measurementsByPlant[pwp.plant.id]
                ?.sortedByDescending { it.measuredAt }
                ?.take(5)
                ?: return@mapNotNull null
            if (last5.size < 5) return@mapNotNull null
            val vals = last5.mapNotNull { it.soilMoisture?.times(10f) }
            if (vals.size < 5) return@mapNotNull null
            val minF = pwp.species.minSoilMoisture?.toFloat()
            val maxF = pwp.species.maxSoilMoisture?.toFloat()
            val avg = vals.average().toFloat()
            when {
                minF != null && maxF != null && vals.all { it < minF } ->
                    OverUnderWateringAlert(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, "underwatered", avg, minF, maxF)
                minF != null && maxF != null && vals.all { it > maxF } ->
                    OverUnderWateringAlert(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, "overwatered", avg, minF, maxF)
                else -> null
            }
        }

        val decayByPlant = mutableMapOf<Long, Float>()
        val moistureDecayCurves = plants.mapNotNull { pwp ->
            val (rate, pts) = moistureDecayForPlant(pwp.plant.id, measurementsByPlant, wateringByPlant, dayMs)
            if (rate == null || pts.size < 2) return@mapNotNull null
            decayByPlant[pwp.plant.id] = rate
            MoistureDecayCurve(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, rate, pts)
        }

        val potSizeCorrelation = plants
            .groupBy { potSizeLabel(it.plant.potDiameterCm) }
            .mapNotNull { (label, list) ->
                val intervalsAll = list.flatMap { pwp ->
                    val ev = wateringByPlant[pwp.plant.id]
                        ?.filter { it.type == WateringEvent.TYPE_WATERED }
                        ?.sortedBy { it.timestamp } ?: emptyList()
                    ev.zipWithNext { a, b -> (b.timestamp - a.timestamp).toFloat() / dayMs }
                }
                val avgInt = intervalsAll.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                    ?: return@mapNotNull null
                val avgDiam = list.mapNotNull { it.plant.potDiameterCm }
                    .takeIf { it.isNotEmpty() }
                    ?.average()
                    ?.toFloat() ?: 0f
                PotSizeWaterCorrelation(label, avgDiam, avgInt, list.size)
            }
            .sortedBy { it.label }

        val soilRetention = plants
            .groupBy { it.plant.soilType ?: "Not set" }
            .mapNotNull { (soil, list) ->
                val rates = list.mapNotNull { pwp -> decayByPlant[pwp.plant.id] }
                if (rates.isEmpty()) return@mapNotNull null
                SoilMoistureRetention(soil, rates.average().toFloat(), list.size)
            }
            .sortedByDescending { it.avgDecayRatePerDay }

        val fertilizationCadence = plants.mapNotNull { pwp ->
            val ferts = (wateringByPlant[pwp.plant.id] ?: emptyList())
                .filter { it.type == WateringEvent.TYPE_FERTILIZED }
                .sortedBy { it.timestamp }
            if (ferts.isEmpty()) return@mapNotNull null
            val intervals = ferts.zipWithNext { a, b -> (b.timestamp - a.timestamp).toFloat() / dayMs }
            val avg = intervals.takeIf { it.isNotEmpty() }?.average()?.toFloat()
            FertilizationCadence(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, avg, ferts.size, ferts.last().timestamp)
        }

        val fertilizerById = fertilizers.associateBy { it.id }
        val fertilizerComposition = plants.flatMap { pwp ->
            val pid = pwp.plant.id
            val byFertId = (wateringByPlant[pid] ?: emptyList())
                .filter { it.type == WateringEvent.TYPE_FERTILIZED && it.fertilizerId != null }
                .groupBy { it.fertilizerId!! }
            byFertId.map { (fertId, evs) ->
                val fert = fertilizerById[fertId]
                val lastTs = evs.maxOf { it.timestamp }
                FertilizerCompositionInsight(
                    plantName = plantNameMap[pid] ?: pwp.species.commonName,
                    productName = fert?.name ?: "Unknown product",
                    npk = formatFertilizerNpk(fert),
                    lastUsedAt = lastTs,
                    usageCount = evs.size,
                    qualitativeAlert = seasonalFertilizationMismatchAlert(
                        plantNameMap[pid] ?: pwp.species.commonName,
                        pwp.species.fertilizationNotes,
                        lastTs,
                        cal
                    )
                )
            }
        }.sortedWith(compareBy({ it.plantName }, { it.productName }))

        val fertilizerProductOverview = allWatering
            .filter { it.type == WateringEvent.TYPE_FERTILIZED && it.fertilizerId != null }
            .groupBy { it.fertilizerId!! }
            .map { (fertId, evs) ->
                val fert = fertilizerById[fertId]
                FertilizerProductUsage(
                    productName = fert?.name ?: "Unknown product",
                    npk = formatFertilizerNpk(fert),
                    totalUses = evs.size
                )
            }
            .sortedByDescending { it.totalUses }

        val calPhase = Calendar.getInstance()
        val growthPhases = heightsByOccupant.mapNotNull { (occupantId, rawEvents) ->
            if (rawEvents.size < 2) return@mapNotNull null
            val byMonth = rawEvents.groupBy { e ->
                calPhase.timeInMillis = e.timestamp
                calPhase.get(Calendar.MONTH)
            }
            val typed = byMonth.mapNotNull { (month, events) ->
                val sortedE = events.sortedBy { it.timestamp }
                val vals = sortedE.mapNotNull { it.value }
                if (vals.size < 2) return@mapNotNull null
                val days = (sortedE.last().timestamp - sortedE.first().timestamp).toFloat() / dayMs
                if (days < 2f) return@mapNotNull null
                val vel = (vals.last() - vals.first()) / (days / 30.44f).coerceAtLeast(0.01f)
                val typ = if (kotlin.math.abs(vel) < 0.35f) "dormant" else "active"
                month to typ
            }
            if (typed.isEmpty()) return@mapNotNull null
            GrowthPhase(occupantNameMap[occupantId] ?: "Unknown", mergeMonthPhases(typed))
        }

        val growthProjections = growthTrends.mapNotNull { gt ->
            val max = gt.maxHeightCm ?: return@mapNotNull null
            val vel = gt.velocityCmPerMonth ?: return@mapNotNull null
            val cur = gt.currentHeightCm ?: return@mapNotNull null
            if (vel <= 0f) return@mapNotNull null
            val est = (max - cur) / vel
            val months = if (est.isFinite() && est > 0f) est else null
            GrowthProjection(gt.occupantName, cur, max, vel, months)
        }

        val speciesIdsInCollection = plants.map { it.species.id }.distinct()
        val calBloom = Calendar.getInstance()
        val bloomCalendar = speciesIdsInCollection.mapNotNull { sid ->
            val spec = plants.firstOrNull { it.species.id == sid }?.species ?: return@mapNotNull null
            val expected = parseBloomMonthSet(spec.bloomMonths)
            if (expected.isEmpty()) return@mapNotNull null
            val occIds = allOccupants.filter { it.speciesId == sid }.map { it.id }.toSet()
            val bloomMonthsActual = allFloweringEvents
                .filter { it.occupantId in occIds && it.type == OccupantEvent.TYPE_BLOOMED }
                .mapTo(mutableSetOf()) { e ->
                    calBloom.timeInMillis = e.timestamp
                    calBloom.get(Calendar.MONTH)
                }
            val hasBloomed = bloomMonthsActual.isNotEmpty()
            BloomCalendarEntry(spec.commonName, expected, bloomMonthsActual, hasBloomed)
        }
        val bloomCalendarActualVsExpected = bloomCalendar.filter { e ->
            e.expectedMonths.isNotEmpty() &&
                (
                    e.actualMonths.any { it !in e.expectedMonths } ||
                        (e.hasBloomedBefore && e.actualMonths.isEmpty())
                    )
        }

        val calBloomFreq = Calendar.getInstance()
        val speciesIdToName = plants.groupBy { it.species.id }.mapValues { it.value.first().species.commonName }
        val bloomTimestampsBySpecies = allFloweringEvents
            .filter { it.type == OccupantEvent.TYPE_BLOOMED }
            .mapNotNull { ev ->
                val sid = allOccupants.find { it.id == ev.occupantId }?.speciesId ?: return@mapNotNull null
                sid to ev.timestamp
            }
            .groupBy({ it.first }, { it.second })
        val bloomFrequencyTrends = bloomTimestampsBySpecies.mapNotNull { (sid, timestamps) ->
            val speciesName = speciesIdToName[sid] ?: return@mapNotNull null
            val byYear = timestamps.groupBy { ts ->
                calBloomFreq.timeInMillis = ts
                calBloomFreq.get(Calendar.YEAR)
            }.mapValues { it.value.size }.toSortedMap()
            if (byYear.isEmpty()) return@mapNotNull null
            val yearlyBlooms = byYear.map { it.key to it.value }
            val yearKeys = byYear.keys.toList()
            val trend = if (yearKeys.size < 2) {
                "stable"
            } else {
                val lastC = byYear[yearKeys.last()]!!
                val prevC = byYear[yearKeys[yearKeys.size - 2]]!!
                when {
                    lastC > prevC -> "increasing"
                    lastC < prevC -> "decreasing"
                    else -> "stable"
                }
            }
            BloomFrequencyTrend(speciesName, yearlyBlooms, trend)
        }.sortedBy { it.speciesName }

        val envAcc = mutableMapOf<Pair<String, String>, MutableMap<String, MutableList<Float>>>()
        fun addEnv(room: String, ym: String, metric: String, v: Float) {
            envAcc.getOrPut(room to metric) { mutableMapOf() }.getOrPut(ym) { mutableListOf() }.add(v)
        }
        allMeasurements.forEach { m ->
            val pwp = plants.find { it.plant.id == m.plantId } ?: return@forEach
            val room = pwp.plant.locationId?.let { locationMap[it]?.room } ?: "No Room"
            cal.timeInMillis = m.measuredAt
            val ym = "${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
            m.airTemperature?.let { addEnv(room, ym, "Temperature", it) }
            m.humidity?.let { addEnv(room, ym, "Humidity", it.toFloat()) }
            m.light?.let { addEnv(room, ym, "Light", it) }
        }
        fun ymMillis(ym: String): Long {
            val p = ym.split("-")
            val y = p.getOrNull(0)?.toIntOrNull() ?: return 0L
            val mo = p.getOrNull(1)?.toIntOrNull() ?: return 0L
            val c = Calendar.getInstance()
            c.set(y, (mo - 1).coerceIn(0, 11), 1, 0, 0, 0)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }
        val environmentalTrendsRoom = envAcc.flatMap { (roomMetric, byMonth) ->
            val (room, metric) = roomMetric
            val points = byMonth.entries.sortedBy { it.key }.map { (ym, vs) ->
                DataPoint(ymMillis(ym), vs.average().toFloat())
            }
            if (points.size < 2) emptyList()
            else listOf(EnvironmentalTrend("$metric · $room", room, points))
        }
        val phByPlantMonth = mutableMapOf<Long, MutableMap<String, MutableList<Float>>>()
        allMeasurements.forEach { m ->
            val phVal = m.ph ?: return@forEach
            cal.timeInMillis = m.measuredAt
            val ym = "${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
            phByPlantMonth.getOrPut(m.plantId) { mutableMapOf() }.getOrPut(ym) { mutableListOf() }.add(phVal)
        }
        val phTrends = phByPlantMonth.mapNotNull { (plantId, byMonth) ->
            val pwp = plants.find { it.plant.id == plantId } ?: return@mapNotNull null
            val room = pwp.plant.locationId?.let { locationMap[it]?.room }
            val points = byMonth.entries.sortedBy { it.key }.map { (ym, vs) ->
                DataPoint(ymMillis(ym), vs.average().toFloat())
            }
            if (points.size < 2) return@mapNotNull null
            EnvironmentalTrend("pH · ${plantNameMap[pwp.plant.id] ?: pwp.species.commonName}", room, points, pwp.species.minPh, pwp.species.maxPh)
        }
        val environmentalTrends = environmentalTrendsRoom + phTrends

        val luxByRoomMonth = mutableMapOf<String, Array<MutableList<Float>>>()
        allMeasurements.forEach { m ->
            val lux = m.light ?: return@forEach
            val pwp = plants.find { it.plant.id == m.plantId } ?: return@forEach
            val room = pwp.plant.locationId?.let { locationMap[it]?.room } ?: "No Room"
            cal.timeInMillis = m.measuredAt
            val monthIx = cal.get(Calendar.MONTH)
            luxByRoomMonth.getOrPut(room) { Array(12) { mutableListOf() } }[monthIx].add(lux)
        }
        val plantsByRoomName = plants.groupBy { pwp ->
            pwp.plant.locationId?.let { locationMap[it]?.room } ?: "No Room"
        }
        val lightSeasonalPatterns = luxByRoomMonth.mapNotNull { (roomName, monthBuckets) ->
            val monthAvgs = monthBuckets.map { vals ->
                if (vals.isEmpty()) null else vals.average().toFloat()
            }
            if (monthAvgs.all { it == null }) return@mapNotNull null
            val minDlis = plantsByRoomName[roomName]?.mapNotNull { it.species.minDli }
            val refDli = minDlis?.minOrNull()
            LightSeasonalPattern(roomName, monthAvgs, refDli)
        }.sortedBy { it.roomName }

        val correlations = buildList {
            val lx = mutableListOf<Float>()
            val ly = mutableListOf<Float>()
            heightsByOccupant.forEach { (occId, evs) ->
                if (evs.size < 2) return@forEach
                val plantId = allOccupants.find { it.id == occId }?.plantId ?: return@forEach
                val avgLight = measurementsByPlant[plantId]
                    ?.sortedByDescending { it.measuredAt }
                    ?.take(5)
                    ?.mapNotNull { it.light }
                    ?.takeIf { it.isNotEmpty() }
                    ?.average()
                    ?.toFloat() ?: return@forEach
                val sorted = evs.sortedBy { it.timestamp }
                val pts = sorted.mapNotNull { it.value }
                if (pts.size < 2) return@forEach
                val monthsElapsed = (sorted.last().timestamp - sorted.first().timestamp).toFloat() / (dayMs * 30.44f)
                if (monthsElapsed < 0.5f) return@forEach
                val vel = (pts.last() - pts.first()) / monthsElapsed
                lx.add(avgLight)
                ly.add(vel)
            }
            pearsonCorrelation(lx, ly)?.let { r ->
                add(
                    CorrelationInsight(
                        title = "Light vs growth",
                        description = "Average recent light vs height velocity",
                        factor1Label = "Light (lux)",
                        factor2Label = "Growth (cm/mo)",
                        correlationStrength = r
                    )
                )
            }

            val tx = mutableListOf<Float>()
            val wy = mutableListOf<Float>()
            val threeMo = 90L * dayMs
            plants.forEach { pwp ->
                val avgT = measurementsByPlant[pwp.plant.id]
                    ?.sortedByDescending { it.measuredAt }
                    ?.take(5)
                    ?.mapNotNull { it.airTemperature }
                    ?.takeIf { it.isNotEmpty() }
                    ?.average()
                    ?.toFloat() ?: return@forEach
                val wPerMo = allWatering.count {
                    it.plantId == pwp.plant.id && it.timestamp > now - threeMo &&
                        it.type == WateringEvent.TYPE_WATERED
                } / 3f
                tx.add(avgT)
                wy.add(wPerMo)
            }
            pearsonCorrelation(tx, wy)?.let { r ->
                add(
                    CorrelationInsight(
                        title = "Temperature vs watering",
                        description = "Recent temperature vs waterings per month",
                        factor1Label = "Temperature (°C)",
                        factor2Label = "Waterings / month",
                        correlationStrength = r
                    )
                )
            }

            val hx = mutableListOf<Float>()
            val dr = mutableListOf<Float>()
            plants.forEach { pwp ->
                val decay = decayByPlant[pwp.plant.id] ?: return@forEach
                val avgH = measurementsByPlant[pwp.plant.id]
                    ?.sortedByDescending { it.measuredAt }
                    ?.take(5)
                    ?.mapNotNull { it.humidity }
                    ?.takeIf { it.isNotEmpty() }
                    ?.average()
                    ?.toFloat() ?: return@forEach
                hx.add(avgH)
                dr.add(decay)
            }
            pearsonCorrelation(hx, dr)?.let { r ->
                add(
                    CorrelationInsight(
                        title = "Humidity vs moisture loss",
                        description = "Humidity vs estimated soil dry-down rate",
                        factor1Label = "Humidity (%)",
                        factor2Label = "Moisture loss / day",
                        correlationStrength = r
                    )
                )
            }
        }

        val measurementsByMonth = allMeasurements.groupBy { m ->
            cal.timeInMillis = m.measuredAt
            "${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
        }
        val healthScoreHistory = measurementsByMonth.mapNotNull { (ym, ms) ->
            var inR = 0
            var tot = 0
            ms.forEach { measurement ->
                val pwp = plants.find { it.plant.id == measurement.plantId } ?: return@forEach
                val sp = pwp.species
                fun ck(x: Float?, min: Number?, max: Number?) {
                    if (x != null && min != null && max != null) {
                        tot++
                        if (x in min.toFloat()..max.toFloat()) inR++
                    }
                }
                ck(measurement.soilMoisture?.times(10f), sp.minSoilMoisture, sp.maxSoilMoisture)
                ck(measurement.light, sp.minLightLux, sp.maxLightLux)
                ck(measurement.airTemperature, sp.minTempC, sp.maxTempC)
                ck(measurement.ph, sp.minPh, sp.maxPh)
            }
            if (tot == 0) return@mapNotNull null
            HealthScoreSnapshot(ym, inR.toFloat() / tot)
        }.sortedBy { it.yearMonth }

        val threeMoMs = 90L * dayMs
        val weeksInWindow = 90f / 7f
        val rawCare = plants.map { pwp ->
            val pid = pwp.plant.id
            val wpm = allWatering.count {
                it.plantId == pid && it.timestamp > now - threeMoMs && it.type == WateringEvent.TYPE_WATERED
            } / weeksInWindow
            val mpm = allMeasurements.count { it.plantId == pid && it.measuredAt > now - threeMoMs } / weeksInWindow
            val last10 = measurementsByPlant[pid]?.sortedByDescending { it.measuredAt }?.take(10) ?: emptyList()
            val sp = pwp.species
            var oor = 0
            last10.forEach { m ->
                fun o(x: Float?, min: Number?, max: Number?): Boolean =
                    x != null && min != null && max != null && x !in min.toFloat()..max.toFloat()
                if (o(m.soilMoisture?.times(10f), sp.minSoilMoisture, sp.maxSoilMoisture)) oor++
                if (o(m.light, sp.minLightLux, sp.maxLightLux)) oor++
                if (o(m.airTemperature, sp.minTempC, sp.maxTempC)) oor++
            }
            val raw = wpm * 0.15f + mpm * 0.08f + oor * 0.35f
            Triple(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, raw, Triple(wpm, mpm, oor))
        }
        val maxRawCare = rawCare.maxOfOrNull { it.second }?.takeIf { it > 0f } ?: 1f
        val careIntensity = rawCare.map { (name, raw, t) ->
            CareIntensityItem(name, (raw / maxRawCare).coerceIn(0f, 1f), t.first, t.second, t.third)
        }.sortedByDescending { it.score }

        val dowWater = IntArray(8)
        val dowMeas = IntArray(8)
        allWatering.forEach { w ->
            cal.timeInMillis = w.timestamp
            dowWater[cal.get(Calendar.DAY_OF_WEEK)]++
        }
        allMeasurements.forEach { m ->
            cal.timeInMillis = m.measuredAt
            dowMeas[cal.get(Calendar.DAY_OF_WEEK)]++
        }
        val dayNameLookup = mapOf(
            Calendar.SUNDAY to "Sunday",
            Calendar.MONDAY to "Monday",
            Calendar.TUESDAY to "Tuesday",
            Calendar.WEDNESDAY to "Wednesday",
            Calendar.THURSDAY to "Thursday",
            Calendar.FRIDAY to "Friday",
            Calendar.SATURDAY to "Saturday"
        )
        val dayOfWeekPatterns = (Calendar.SUNDAY..Calendar.SATURDAY).map { d ->
            DayOfWeekPattern(d, dayNameLookup[d] ?: "", dowWater[d], dowMeas[d])
        }

        val hourWater = IntArray(24)
        val hourMeas = IntArray(24)
        allWatering.forEach { w ->
            cal.timeInMillis = w.timestamp
            hourWater[cal.get(Calendar.HOUR_OF_DAY)]++
        }
        allMeasurements.forEach { m ->
            cal.timeInMillis = m.measuredAt
            hourMeas[cal.get(Calendar.HOUR_OF_DAY)]++
        }
        val timeOfDayPatterns = (0..23).map { h ->
            TimeOfDayPattern(h, hourWater[h], hourMeas[h])
        }

        val neglectAlerts = plants.mapNotNull { pwp ->
            val pid = pwp.plant.id
            val waterEv = wateringByPlant[pid]
                ?.filter { it.type == WateringEvent.TYPE_WATERED }
                ?.sortedBy { it.timestamp } ?: emptyList()
            if (waterEv.size < 2) return@mapNotNull null
            val lastW = waterEv.maxOf { it.timestamp }
            val daysW = (now - lastW) / dayMs
            val intervals = waterEv.zipWithNext { a, b -> (b.timestamp - a.timestamp).toFloat() / dayMs }
            val avgInt = intervals.average()
            val thresholdW = maxOf(14L, (avgInt * 1.5).toLong())
            if (daysW > thresholdW) {
                NeglectAlert(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, daysW, avgInt.toLong())
            } else null
        }

        val timelineEvents = mutableListOf<CollectionTimelineEvent>()
        plants.forEach { pwp ->
            val n = plantNameMap[pwp.plant.id] ?: pwp.species.commonName
            pwp.plant.acquiredAt?.let { timelineEvents.add(CollectionTimelineEvent(it, "acquired", n)) }
            pwp.plant.lastRepottedAt?.let { timelineEvents.add(CollectionTimelineEvent(it, "repotted", n)) }
        }
        validArchived.forEach { pwp ->
            pwp.plant.archivedAt?.let {
                timelineEvents.add(CollectionTimelineEvent(it, "archived", pwp.species.commonName))
            }
        }
        val occPlantIds = allOccupants.associate { it.id to it.plantId }
        val firstBloomByPlant = allFloweringEvents
            .filter { it.type == OccupantEvent.TYPE_BLOOMED }
            .groupBy { occPlantIds[it.occupantId] }
            .mapNotNull { (pid, evs) ->
                val id = pid ?: return@mapNotNull null
                id to evs.minOf { it.timestamp }
            }
            .toMap()
        firstBloomByPlant.forEach { (pid, ts) ->
            val name = plantNameMap[pid] ?: return@forEach
            timelineEvents.add(CollectionTimelineEvent(ts, "first_bloom", name))
        }
        val collectionTimeline = timelineEvents.sortedBy { it.timestamp }

        val speciesPlantsMap = plants.groupBy { it.species.id }
        val archivedBySpecies = validArchived.groupBy { it.species.id }
        val bloomCountBySpecies = allFloweringEvents
            .filter { it.type == OccupantEvent.TYPE_BLOOMED }
            .mapNotNull { ev -> allOccupants.find { o -> o.id == ev.occupantId }?.speciesId }
            .groupingBy { it }
            .eachCount()
        val speciesPerformance = speciesPlantsMap.mapNotNull { (sid, activeList) ->
            val spec = activeList.first().species
            var inR = 0
            var tot = 0
            activeList.forEach { pwp ->
                val last5 = measurementsByPlant[pwp.plant.id]
                    ?.sortedByDescending { it.measuredAt }
                    ?.take(5) ?: return@forEach
                if (last5.isEmpty()) return@forEach
                val sp = pwp.species
                fun ck(vals: List<Float>, min: Number?, max: Number?) {
                    if (vals.isNotEmpty() && min != null && max != null) {
                        tot++
                        val a = vals.average().toFloat()
                        if (a in min.toFloat()..max.toFloat()) inR++
                    }
                }
                ck(last5.mapNotNull { it.soilMoisture?.times(10f) }, sp.minSoilMoisture, sp.maxSoilMoisture)
                ck(last5.mapNotNull { it.light }, sp.minLightLux, sp.maxLightLux)
                ck(last5.mapNotNull { it.airTemperature }, sp.minTempC, sp.maxTempC)
            }
            val inRangePct = if (tot > 0) inR.toFloat() / tot else 0f
            val vols = allOccupants.filter { it.speciesId == sid }.mapNotNull { occ ->
                val evs = heightsByOccupant[occ.id] ?: return@mapNotNull null
                if (evs.size < 2) return@mapNotNull null
                val sorted = evs.sortedBy { it.timestamp }
                val pts = sorted.mapNotNull { it.value }
                if (pts.size < 2) return@mapNotNull null
                val mo = (sorted.last().timestamp - sorted.first().timestamp).toFloat() / (dayMs * 30.44f)
                if (mo < 0.5f) return@mapNotNull null
                (pts.last() - pts.first()) / mo
            }
            val growthAvg = vols.takeIf { it.isNotEmpty() }?.average()?.toFloat()
            val blooms = bloomCountBySpecies[sid] ?: 0
            val arch = archivedBySpecies[sid].orEmpty().size
            val surv = if (activeList.size + arch > 0) {
                activeList.size.toFloat() / (activeList.size + arch)
            } else 1f
            val gN = ((growthAvg ?: 0f).coerceAtLeast(0f) / 10f).coerceIn(0f, 1f)
            val bN = (blooms / activeList.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val composite = (
                inRangePct * 0.4f + surv * 0.25f + gN * 0.2f + bN * 0.15f
                ).coerceIn(0f, 1f)
            SpeciesPerformance(spec.commonName, inRangePct, growthAvg, blooms, surv, composite)
        }.sortedByDescending { it.compositeScore }

        val bloomedOccupants = allFloweringEvents
            .filter { it.type == OccupantEvent.TYPE_BLOOMED }
            .map { it.occupantId }
            .toSet()
        val photoStats = plants.map { pwp ->
            val bloomPhoto = pwp.photos.count { it.occupantId != null && bloomedOccupants.contains(it.occupantId) }
            PhotoStats(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, pwp.photos.size, bloomPhoto)
        }

        return TrendsData(
            wateringTrends = wateringTrends,
            moistureTrends = moistureTrends,
            growthTrends = growthTrends,
            bloomRecords = bloomRecords,
            monthlyActivity = monthlyActivity,
            careStreak = currentStreak,
            bestCareStreak = bestStreak,
            survivalRate = survivalRate,
            activePlants = plants.size,
            archivedPlants = validArchived.size,
            seasonalWaterDemand = seasonalWaterDemand,
            overUnderAlerts = overUnderAlerts,
            moistureDecayCurves = moistureDecayCurves,
            potSizeCorrelation = potSizeCorrelation,
            soilRetention = soilRetention,
            fertilizationCadence = fertilizationCadence,
            fertilizerComposition = fertilizerComposition,
            fertilizerProductOverview = fertilizerProductOverview,
            growthPhases = growthPhases,
            growthProjections = growthProjections,
            bloomCalendar = bloomCalendar,
            environmentalTrends = environmentalTrends,
            correlations = correlations,
            healthScoreHistory = healthScoreHistory,
            careIntensity = careIntensity,
            dayOfWeekPatterns = dayOfWeekPatterns,
            timeOfDayPatterns = timeOfDayPatterns,
            neglectAlerts = neglectAlerts,
            collectionTimeline = collectionTimeline,
            speciesPerformance = speciesPerformance,
            photoStats = photoStats,
            bloomCalendarActualVsExpected = bloomCalendarActualVsExpected,
            growthVsPotSize = growthVsPotSize,
            bloomFrequencyTrends = bloomFrequencyTrends,
            lightSeasonalPatterns = lightSeasonalPatterns
        )
    }

    // ============================================================
    // Projections tab
    // ============================================================

    private suspend fun buildProjectionsData(
        plants: List<PlantWithPhotos>,
        wateringByPlant: Map<Long, List<WateringEvent>>,
        plantNameMap: Map<Long, String>,
        allFloweringEvents: List<OccupantEvent>,
        allOccupants: List<PlantOccupant>,
        allWatering: List<WateringEvent>,
        allMeasurements: List<Measurement>,
        locationMap: Map<Long, com.itsabugnotafeature.planttracker.data.entity.Location>
    ): ProjectionsData {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val latitude = ApiKeyStore.getUserLatitude(application)
        OpenMeteoClient.fetchForecast(application)
        val wxForecast = OpenMeteoClient.getStoredForecast(application)
        val measurementsByPlant = allMeasurements.groupBy { it.plantId }

        val wateringForecast = plants.mapNotNull { pwp ->
            val events = wateringByPlant[pwp.plant.id] ?: return@mapNotNull null
            if (events.size < 3) return@mapNotNull null
            val sorted = events.sortedBy { it.timestamp }
            val intervals = sorted.zipWithNext { a, b -> b.timestamp - a.timestamp }
            var weightedSum = 0.0
            var weightTotal = 0.0
            intervals.forEachIndexed { index, interval ->
                val weight = (index + 1).toDouble()
                weightedSum += weight * interval
                weightTotal += weight
            }
            if (weightTotal <= 0.0) return@mapNotNull null
            val avgInterval = (weightedSum / weightTotal).toLong()
            val nextEstimate = sorted.last().timestamp + avgInterval

            val loc = pwp.plant.locationId?.let { locationMap[it] }
            val isOutdoor = loc?.isOutdoors == true
            val recentHumidity = measurementsByPlant[pwp.plant.id]
                ?.sortedByDescending { it.measuredAt }
                ?.take(5)
                ?.mapNotNull { it.humidity }
                ?.takeIf { it.isNotEmpty() }
                ?.average()
                ?.toFloat()
            val weatherNote = WateringWeatherNotes.note(isOutdoor, pwp.species.minHumidity, recentHumidity, wxForecast)

            WateringForecastItem(
                plantName = plantNameMap[pwp.plant.id] ?: pwp.species.commonName,
                estimatedNextWatering = nextEstimate,
                avgIntervalDays = avgInterval.toFloat() / dayMs,
                weatherNote = weatherNote
            )
        }.sortedBy { it.estimatedNextWatering }

        val monthNames = listOf("jan","feb","mar","apr","may","jun","jul","aug","sep","oct","nov","dec")
        val occupantsBySpecies = allOccupants.groupBy { it.speciesId }
        val bloomedOccupantIds = allFloweringEvents
            .filter { it.type == OccupantEvent.TYPE_BLOOMED }
            .map { it.occupantId }
            .toSet()
        val lastBloomBySpecies = allFloweringEvents
            .filter { it.type == OccupantEvent.TYPE_BLOOMED }
            .groupBy { event -> allOccupants.find { it.id == event.occupantId }?.speciesId }
            .mapValues { (_, events) -> events.maxByOrNull { it.timestamp }?.timestamp }

        val bloomForecast = plants.map { it.species }.distinctBy { it.id }.mapNotNull { species ->
            val bloomMonths = species.bloomMonths?.split(",")?.mapNotNull { token ->
                val t = token.trim().lowercase()
                monthNames.indexOfFirst { t.startsWith(it) }.takeIf { it >= 0 }
                    ?: t.toIntOrNull()?.let { (it - 1).coerceIn(0, 11) }
            }?.toSet()
            if (bloomMonths.isNullOrEmpty()) return@mapNotNull null

            val speciesOccupants = occupantsBySpecies[species.id] ?: emptyList()
            val hasBloomedBefore = speciesOccupants.any { it.id in bloomedOccupantIds }

            BloomForecastItem(
                speciesName = species.commonName,
                expectedMonths = bloomMonths,
                hasBloomedBefore = hasBloomedBefore,
                lastBloomTimestamp = lastBloomBySpecies[species.id]
            )
        }.sortedBy { forecast ->
            val cal = Calendar.getInstance()
            val currentMonth = cal.get(Calendar.MONTH)
            forecast.expectedMonths.minByOrNull { month ->
                val diff = month - currentMonth
                if (diff >= 0) diff else diff + 12
            } ?: 12
        }

        val repottingForecast = plants.map { pwp ->
            val daysSince = pwp.plant.lastRepottedAt?.let { (now - it) / dayMs }
            val estimatedDaysUntil = daysSince?.let { (365 - it).coerceAtLeast(0) }
            val urgency = when {
                daysSince == null -> RepotUrgency.UNKNOWN
                daysSince > 730 -> RepotUrgency.OVERDUE
                daysSince > 365 -> RepotUrgency.DUE_SOON
                else -> RepotUrgency.OK
            }
            RepottingForecastItem(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, daysSince, estimatedDaysUntil, urgency)
        }.sortedBy { it.estimatedDaysUntilDue ?: Long.MAX_VALUE }

        val repottingPlan = plants.map { pwp ->
            val ds = pwp.plant.lastRepottedAt?.let { (now - it) / dayMs }
            val u = when {
                ds == null -> RepotUrgency.UNKNOWN
                ds > 730 -> RepotUrgency.OVERDUE
                ds > 365 -> RepotUrgency.DUE_SOON
                else -> RepotUrgency.OK
            }
            RepottingPlanItem(plantNameMap[pwp.plant.id] ?: pwp.species.commonName, pwp.plant.potDiameterCm, ds, u)
        }.sortedWith(
            compareBy<RepottingPlanItem> { it.urgency.ordinal }.reversed()
                .thenByDescending { it.daysSinceRepot ?: Long.MAX_VALUE }
        )

        val cal = Calendar.getInstance()
        val recentWeekEvents = allWatering.filter { it.timestamp > now - 7 * dayMs }
        val weeklyWateringDays = recentWeekEvents
            .map { e -> cal.apply { timeInMillis = e.timestamp }; Triple(cal.get(Calendar.YEAR), cal.get(Calendar.DAY_OF_YEAR), cal.get(Calendar.DAY_OF_WEEK)) }
            .distinctBy { it.first to it.second }
            .size

        val dayNames = mapOf(
            Calendar.SUNDAY to "Sun", Calendar.MONDAY to "Mon", Calendar.TUESDAY to "Tue",
            Calendar.WEDNESDAY to "Wed", Calendar.THURSDAY to "Thu", Calendar.FRIDAY to "Fri",
            Calendar.SATURDAY to "Sat"
        )
        val last4Weeks = allWatering.filter { it.timestamp > now - 28 * dayMs }
        val dayOfWeekCounts = last4Weeks
            .map { e -> cal.apply { timeInMillis = e.timestamp }; Triple(cal.get(Calendar.YEAR), cal.get(Calendar.DAY_OF_YEAR), cal.get(Calendar.DAY_OF_WEEK)) }
            .distinctBy { it.first to it.second }
            .groupBy { it.third }
            .mapValues { it.value.size }
        val avgDaysPerWeek = if (dayOfWeekCounts.isNotEmpty()) dayOfWeekCounts.values.sum() / 4f else 0f
        val threshold = avgDaysPerWeek * 0.5f
        val typicalWateringDays = dayOfWeekCounts
            .filter { it.value >= threshold.coerceAtLeast(1f) }
            .keys
            .sorted()
            .mapNotNull { dayNames[it] }

        val monthlyMeasurements = allMeasurements
            .groupBy { m ->
                cal.timeInMillis = m.measuredAt
                "${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
            }
        val monthlyMeasurementAvg = if (monthlyMeasurements.isNotEmpty()) {
            monthlyMeasurements.values.map { it.size }.average().toFloat()
        } else 0f

        val lightGapAlerts = plants.mapNotNull { pwp ->
            val minDli = pwp.species.minDli ?: return@mapNotNull null
            val loc = pwp.plant.locationId?.let { locationMap[it] } ?: return@mapNotNull null
            val windowDir = (loc.windowDirection ?: "S").ifBlank { "S" }
            val avgLux = measurementsByPlant[pwp.plant.id]
                ?.sortedByDescending { it.measuredAt }
                ?.take(5)
                ?.mapNotNull { it.light }
                ?.takeIf { it.isNotEmpty() }
                ?.average()
                ?.toFloat() ?: return@mapNotNull null

            if (latitude.isNaN()) {
                val minLux = pwp.species.minLightLux ?: return@mapNotNull null
                return@mapNotNull if (avgLux < minLux) {
                    LightGapAlert(
                        plantId = pwp.plant.id,
                        plantName = plantNameMap[pwp.plant.id] ?: pwp.species.commonName,
                        deficientMonths = (0..11).toList(),
                        currentDli = null,
                        requiredDli = minDli
                    )
                } else null
            }

            val monthly = LightCalculator.classifyMonthlyDli(
                peakLux = avgLux,
                latitudeDeg = latitude,
                windowDirection = windowDir,
                isOutdoors = loc.isOutdoors,
                minDli = minDli,
                monthlySunshineHours = null,
                sunExposure = loc.sunExposure
            )
            val deficient = monthly.filter { it.status != LightCalculator.DliStatus.ADEQUATE }.map { it.month - 1 }
            if (deficient.isEmpty()) return@mapNotNull null
            val currentDli = LightCalculator.estimateDli(avgLux, latitude, windowDir, loc.isOutdoors, loc.sunExposure)?.first
            LightGapAlert(
                plantId = pwp.plant.id,
                plantName = plantNameMap[pwp.plant.id] ?: pwp.species.commonName,
                deficientMonths = deficient,
                currentDli = currentDli,
                requiredDli = minDli
            )
        }

        val projectedWateringDaysPerWeek = if (dayOfWeekCounts.isNotEmpty()) {
            dayOfWeekCounts.values.sum() / 4f
        } else 0f

        return ProjectionsData(
            wateringForecast = wateringForecast,
            bloomForecast = bloomForecast,
            repottingForecast = repottingForecast,
            repottingPlan = repottingPlan,
            weeklyWateringDays = weeklyWateringDays,
            typicalWateringDays = typicalWateringDays,
            monthlyMeasurementAvg = monthlyMeasurementAvg,
            lightGapAlerts = lightGapAlerts,
            projectedWateringDaysPerWeek = projectedWateringDaysPerWeek
        )
    }

    private fun parseBloomMonthSet(bloomMonths: String?): Set<Int> {
        val monthNames = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
        return bloomMonths?.split(",")?.mapNotNull { token ->
            val t = token.trim().lowercase()
            monthNames.indexOfFirst { t.startsWith(it) }.takeIf { it >= 0 }
                ?: t.toIntOrNull()?.let { (it - 1).coerceIn(0, 11) }
        }?.toSet() ?: emptySet()
    }

    private fun potSizeLabel(diameter: Float?): String = when {
        diameter == null -> "Not set"
        diameter < 10f -> "Small (<10 cm)"
        diameter < 20f -> "Medium (10–20 cm)"
        diameter < 30f -> "Large (20–30 cm)"
        else -> "XL (30+ cm)"
    }

    private fun mergeMonthPhases(months: List<Pair<Int, String>>): List<PhaseSegment> {
        if (months.isEmpty()) return emptyList()
        val sorted = months.sortedBy { it.first }
        val out = mutableListOf<PhaseSegment>()
        var s = sorted[0].first
        var e = sorted[0].first
        var t = sorted[0].second
        for (i in 1 until sorted.size) {
            val (m, ty) = sorted[i]
            if (ty == t && m == e + 1) e = m
            else {
                out.add(PhaseSegment(s, e, t))
                s = m
                e = m
                t = ty
            }
        }
        out.add(PhaseSegment(s, e, t))
        return out
    }

    private fun pearsonCorrelation(xs: List<Float>, ys: List<Float>): Float? {
        if (xs.size != ys.size || xs.size < 3) return null
        val mx = xs.average().toFloat()
        val my = ys.average().toFloat()
        var num = 0f
        var dx = 0f
        var dy = 0f
        for (i in xs.indices) {
            val vx = xs[i] - mx
            val vy = ys[i] - my
            num += vx * vy
            dx += vx * vx
            dy += vy * vy
        }
        val den = sqrt(dx * dy)
        return if (den > 1e-6f) (num / den).coerceIn(-1f, 1f) else null
    }

    private fun formatFertilizerNpk(f: Fertilizer?): String {
        if (f == null) return "—"
        fun fmt(v: Float) = if (kotlin.math.abs(v % 1f) < 1e-4f) v.toInt().toString() else "%.1f".format(v)
        return "${fmt(f.nitrogen)}-${fmt(f.phosphorus)}-${fmt(f.potassium)}"
    }

    /**
     * Calendar.MONTH values (0–11) when fertilization is suggested by free-text species notes.
     */
    private fun fertilizeRecommendedMonthsFromNotes(notes: String?): Set<Int>? {
        if (notes.isNullOrBlank()) return null
        val l = notes.lowercase()
        if (!l.contains("fertil")) return null
        if ("year-round" in l || "year round" in l || "throughout the year" in l) return null

        val springFallPhrase =
            ("spring" in l && ("fall" in l || "autumn" in l)) ||
                Regex("""spring\s*(through|to|-|–|—)\s*(fall|autumn)""").containsMatchIn(l)

        if (springFallPhrase) {
            return (Calendar.MARCH..Calendar.OCTOBER).toSet()
        }

        val months = mutableSetOf<Int>()
        if ("spring" in l) months.addAll(listOf(Calendar.MARCH, Calendar.APRIL, Calendar.MAY))
        if ("summer" in l) months.addAll(listOf(Calendar.JUNE, Calendar.JULY, Calendar.AUGUST))
        if ("fall" in l || "autumn" in l) {
            months.addAll(listOf(Calendar.SEPTEMBER, Calendar.OCTOBER, Calendar.NOVEMBER))
        }
        if ("winter" in l) months.addAll(listOf(Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY))

        return months.takeIf { it.isNotEmpty() }
    }

    private fun seasonalFertilizationMismatchAlert(
        plantName: String,
        notes: String?,
        lastUsedMillis: Long,
        cal: Calendar
    ): String? {
        val recommended = fertilizeRecommendedMonthsFromNotes(notes) ?: return null
        cal.timeInMillis = lastUsedMillis
        val lastMonth = cal.get(Calendar.MONTH)
        if (lastMonth in recommended) return null
        val winterMonths = setOf(Calendar.NOVEMBER, Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY)
        if (lastMonth !in winterMonths) return null
        val nl = notes!!.lowercase()
        val guideline = when {
            ("spring" in nl && ("fall" in nl || "autumn" in nl)) ||
                Regex("""spring\s*(through|to|-|–|—)\s*(fall|autumn)""").containsMatchIn(notes) -> "spring–fall"
            else -> "noted seasons"
        }
        val monthName = SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(lastUsedMillis))
        return "$plantName: Species notes say fertilize $guideline; last fertilization was in $monthName"
    }

    private fun moistureDecayForPlant(
        plantId: Long,
        measurementsByPlant: Map<Long, List<Measurement>>,
        wateringByPlant: Map<Long, List<WateringEvent>>,
        dayMs: Long
    ): Pair<Float?, List<DataPoint>> {
        val waterTimes = (wateringByPlant[plantId] ?: emptyList())
            .filter { it.type == WateringEvent.TYPE_WATERED }
            .sortedBy { it.timestamp }
        val meas = measurementsByPlant[plantId]
            ?.filter { it.soilMoisture != null }
            ?.sortedBy { it.measuredAt }
            ?: return null to emptyList()
        val rates = mutableListOf<Float>()
        val pts = mutableListOf<DataPoint>()
        for (i in 0 until waterTimes.lastIndex) {
            val t0 = waterTimes[i].timestamp
            val t1 = waterTimes[i + 1].timestamp
            val between = meas.filter { it.measuredAt > t0 && it.measuredAt < t1 }
            if (between.size < 2) continue
            for (j in 0 until between.lastIndex) {
                val a = between[j]
                val b = between[j + 1]
                val days = (b.measuredAt - a.measuredAt).toFloat() / dayMs
                if (days < 0.5f) continue
                val delta = a.soilMoisture!! - b.soilMoisture!!
                val rate = delta / days
                if (rate > 0f) rates.add(rate)
                pts.add(DataPoint(a.measuredAt, a.soilMoisture!!))
                pts.add(DataPoint(b.measuredAt, b.soilMoisture!!))
            }
        }
        val distinctPts = pts.distinctBy { it.timestamp }.sortedBy { it.timestamp }
        val avgRate = rates.takeIf { it.isNotEmpty() }?.average()?.toFloat()
        return avgRate to distinctPts
    }

    private data class CareAvg(val moisture: Float?, val light: Float?, val temp: Float?, val ph: Float?)

    companion object {
        fun factory(application: Application, repository: PlantRepository) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return InsightsViewModel(application, repository) as T
                }
            }
    }
}
