package com.itsabugnotafeature.planttracker.data.api

import android.content.Context
import android.util.Log
import org.json.JSONArray

private const val TAG = "HouseplantCatalog"

data class CatalogEntry(
    val pid: String,
    val name: String,
    val category: String,
    val origin: String,
    val minLight: Int?,
    val maxLight: Int?,
    val minTemp: Int?,
    val maxTemp: Int?,
    val minHumid: Int?,
    val maxHumid: Int?,
    val minSoilMoist: Int?,
    val maxSoilMoist: Int?,
    val thumbFile: String?,
    val variants: Int,
    val variantNames: List<String>,
    val blooming: String?,
    val color: String?,
    val size: String?,
    val soil: String?,
    val sunlight: String?,
    val watering: String?,
    val fertilization: String?,
    val pruning: String?,
    // PlantSmart pet toxicity
    val petToxic: Boolean? = null,
    val toxicAnimals: List<String> = emptyList(),
    val toxicitySeverity: String? = null,
    val toxicitySymptoms: List<String> = emptyList()
)

class HouseplantCatalog private constructor(
    private val entries: List<CatalogEntry>,
    private val toxicityMap: Map<String, String>,
    private val commonNameMap: Map<String, String>
) {

    val size: Int get() = entries.size

    fun getToxicity(pid: String): String? =
        toxicityMap[pid.lowercase()]

    fun getCommonName(pid: String): String? =
        commonNameMap[pid.lowercase()]

    fun findByPid(pid: String): CatalogEntry? =
        entries.find { it.pid.equals(pid, ignoreCase = true) }

    fun findThumbByGenus(scientificName: String): String? {
        val genus = scientificName.trim().split("\\s+".toRegex()).firstOrNull()
            ?.lowercase() ?: return null
        return entries.firstOrNull { entry ->
            entry.thumbFile != null &&
            entry.pid.lowercase().startsWith("$genus ")
        }?.thumbFile?.let { "file:///android_asset/thumbs/$it" }
    }

    fun searchByName(query: String, limit: Int = 10): List<CatalogEntry> {
        if (query.length < 2) return emptyList()
        val q = query.lowercase()

        val directMatches = entries.filter { entry ->
            entry.name.lowercase().contains(q) ||
            entry.pid.lowercase().contains(q) ||
            entry.category.lowercase().contains(q) ||
            commonNameMap[entry.pid.lowercase()]?.lowercase()?.contains(q) == true
        }

        // Also find catalog entries via common name -> scientific name from houseplants.json
        val commonNameHits = commonNameMap.entries
            .filter { it.value.lowercase().contains(q) }
            .mapNotNull { (sci, _) -> findByPid(sci) }
            .filter { hit -> directMatches.none { it.pid.equals(hit.pid, ignoreCase = true) } }

        return (directMatches + commonNameHits).sortedBy { entry ->
            val entryCommon = commonNameMap[entry.pid.lowercase()]?.lowercase()
            when {
                entry.name.lowercase().startsWith(q) -> 0
                entryCommon?.startsWith(q) == true -> 0
                entry.pid.lowercase().startsWith(q) -> 1
                entry.name.lowercase().contains(q) -> 2
                entryCommon?.contains(q) == true -> 2
                else -> 3
            }
        }.take(limit)
    }

    fun search(
        lightLuxRange: IntRange?,
        humidityRange: IntRange?,
        minTempC: Float?,
        excludePids: Set<String> = emptySet(),
        limit: Int = 10
    ): List<CatalogEntry> {
        return matchingEntries(lightLuxRange, humidityRange, minTempC, excludePids)
            .shuffled().take(limit)
    }

    fun countMatches(
        lightLuxRange: IntRange?,
        humidityRange: IntRange?,
        minTempC: Float?,
        excludePids: Set<String> = emptySet()
    ): Int = matchingEntries(lightLuxRange, humidityRange, minTempC, excludePids).size

    private fun matchingEntries(
        lightLuxRange: IntRange?,
        humidityRange: IntRange?,
        minTempC: Float?,
        excludePids: Set<String>
    ): List<CatalogEntry> {
        return entries.filter { entry ->
            if (entry.pid.lowercase() in excludePids) return@filter false
            val lightOk = lightLuxRange == null || rangesOverlap(
                entry.minLight, entry.maxLight, lightLuxRange.first, lightLuxRange.last
            )
            val humidityOk = humidityRange == null || rangesOverlap(
                entry.minHumid, entry.maxHumid, humidityRange.first, humidityRange.last
            )
            val tempOk = minTempC == null || entry.minTemp == null || entry.minTemp <= minTempC
            lightOk && humidityOk && tempOk
        }
    }

    companion object {
        @Volatile
        private var instance: HouseplantCatalog? = null

        fun getInstance(context: Context): HouseplantCatalog {
            return instance ?: synchronized(this) {
                instance ?: load(context).also { instance = it }
            }
        }

        private fun load(context: Context): HouseplantCatalog {
            val json = context.assets.open("houseplant_catalog.json")
                .bufferedReader().readText()
            val arr = JSONArray(json)
            val entries = mutableListOf<CatalogEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                entries.add(CatalogEntry(
                    pid = obj.getString("pid"),
                    name = obj.optString("name", obj.getString("pid")),
                    category = obj.optString("category", ""),
                    origin = obj.optString("origin", ""),
                    minLight = obj.optIntOrNull("minLight"),
                    maxLight = obj.optIntOrNull("maxLight"),
                    minTemp = obj.optIntOrNull("minTemp"),
                    maxTemp = obj.optIntOrNull("maxTemp"),
                    minHumid = obj.optIntOrNull("minHumid"),
                    maxHumid = obj.optIntOrNull("maxHumid"),
                    minSoilMoist = obj.optIntOrNull("minSoilMoist"),
                    maxSoilMoist = obj.optIntOrNull("maxSoilMoist"),
                    thumbFile = if (obj.has("thumb")) obj.getString("thumb") else null,
                    variants = obj.optInt("variants", 1),
                    variantNames = obj.optJSONArray("variantNames")?.let { arr ->
                        (0 until arr.length()).map { arr.getString(it) }
                    } ?: emptyList(),
                    blooming = obj.optStringOrNull("blooming"),
                    color = obj.optStringOrNull("color"),
                    size = obj.optStringOrNull("size"),
                    soil = obj.optStringOrNull("soil"),
                    sunlight = obj.optStringOrNull("sunlight"),
                    watering = obj.optStringOrNull("watering"),
                    fertilization = obj.optStringOrNull("fertilization"),
                    pruning = obj.optStringOrNull("pruning")
                ))
            }
            Log.d(TAG, "Loaded ${entries.size} houseplant species from bundled catalog")

            val toxMap = mutableMapOf<String, String>()
            val commonNames = mutableMapOf<String, String>()
            try {
                val seedJson = context.assets.open("houseplants.json")
                    .bufferedReader().readText()
                val seedArr = JSONArray(seedJson)
                for (i in 0 until seedArr.length()) {
                    val obj = seedArr.getJSONObject(i)
                    val sci = obj.optString("scientificName").lowercase()
                    val tox = obj.optString("toxicity")
                    val common = obj.optString("commonName")
                    if (sci.isNotBlank() && tox.isNotBlank()) {
                        toxMap[sci] = tox
                    }
                    if (sci.isNotBlank() && common.isNotBlank()) {
                        commonNames[sci] = common
                    }
                }
                Log.d(TAG, "Loaded toxicity data for ${toxMap.size} species, ${commonNames.size} common names")
            } catch (e: Exception) {
                Log.w(TAG, "Could not load supplementary data: ${e.message}")
            }

            // Load PlantSmart pet toxicity data if available
            val petToxMap = mutableMapOf<String, PetToxData>()
            try {
                val petJson = context.assets.open("plantsmart_toxicity.json")
                    .bufferedReader().readText()
                val petArr = JSONArray(petJson)
                for (i in 0 until petArr.length()) {
                    try {
                        val obj = petArr.getJSONObject(i)
                        val sci = obj.optString("pid").lowercase()
                        if (sci.isBlank()) continue
                        val animals = obj.optJSONArray("toxicAnimals")?.let { a ->
                            (0 until a.length()).mapNotNull { idx ->
                                runCatching { a.getString(idx) }.getOrNull()
                            }
                        } ?: emptyList()
                        val symptoms = obj.optJSONArray("symptoms")?.let { a ->
                            (0 until a.length()).mapNotNull { idx ->
                                runCatching { a.getString(idx) }.getOrNull()
                            }
                        } ?: emptyList()
                        petToxMap[sci] = PetToxData(
                            toxic = obj.optBoolean("toxic", false),
                            animals = animals,
                            severity = obj.optStringOrNull("severity"),
                            symptoms = symptoms
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "Skipping PlantSmart toxicity row $i: ${e.message}")
                    }
                }
                Log.d(TAG, "Loaded PlantSmart pet toxicity for ${petToxMap.size} species")
            } catch (e: Exception) {
                Log.d(TAG, "No PlantSmart toxicity data: ${e.message}")
            }

            val enrichedEntries = entries.map { entry ->
                val tox = petToxMap[entry.pid.lowercase()]
                if (tox != null) {
                    entry.copy(
                        petToxic = tox.toxic,
                        toxicAnimals = tox.animals,
                        toxicitySeverity = tox.severity,
                        toxicitySymptoms = tox.symptoms
                    )
                } else entry
            }

            return HouseplantCatalog(enrichedEntries, toxMap, commonNames)
        }

        private data class PetToxData(
            val toxic: Boolean,
            val animals: List<String>,
            val severity: String?,
            val symptoms: List<String>
        )

        private fun org.json.JSONObject.optIntOrNull(key: String): Int? =
            if (has(key) && !isNull(key)) optInt(key) else null

        private fun org.json.JSONObject.optStringOrNull(key: String): String? =
            if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null

        private fun rangesOverlap(
            entryMin: Int?, entryMax: Int?,
            queryMin: Int, queryMax: Int
        ): Boolean {
            if (entryMin == null && entryMax == null) return true
            val eMin = entryMin ?: Int.MIN_VALUE
            val eMax = entryMax ?: Int.MAX_VALUE
            return eMin <= queryMax && eMax >= queryMin
        }
    }
}
