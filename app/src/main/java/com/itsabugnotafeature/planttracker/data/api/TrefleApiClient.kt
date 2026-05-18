package com.itsabugnotafeature.planttracker.data.api

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TAG = "TrefleApi"

data class TrefleCareData(
    val minPh: Float?,
    val maxPh: Float?,
    val growthRate: String?,
    val maxHeightCm: Int?,
    val bloomMonths: String?,
    val growthDescription: String?,
    val family: String?,
    val familyCommonName: String?,
    val duration: String?,
    val nativeRegion: String?,
    val flowerColor: String?,
    val foliageColor: String?,
    val leafRetention: Boolean?,
    val ligneousType: String?,
    val lightLevel: Int?,
    val atmosphericHumidity: Int?,
    val imageUrl: String?,
    val toxicity: String?
)

data class TrefleSearchResult(
    val scientificName: String,
    val commonName: String?,
    val family: String?,
    val imageUrl: String?
)

class TrefleApiClient(private val apiKey: String) {

    private val careCache = mutableMapOf<String, TrefleCareData?>()

    private fun doGet(url: URL): String? {
        val conn = url.openConnection() as HttpURLConnection
        try {
            return when (conn.responseCode) {
                200 -> conn.inputStream.bufferedReader().readText()
                429 -> throw RateLimitException(
                    "Trefle rate limit reached. Please wait before retrying."
                )
                else -> {
                    Log.w(TAG, "HTTP ${conn.responseCode} for ${url.path}")
                    null
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun searchPlants(query: String, limit: Int = 10): List<TrefleSearchResult> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = URL("https://trefle.io/api/v1/plants/search?token=$apiKey&q=$encoded")
            val conn = url.openConnection() as HttpURLConnection
            try {
                if (conn.responseCode != 200) {
                    Log.w(TAG, "Search for '$query' returned HTTP ${conn.responseCode}")
                    return@withContext emptyList()
                }
                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                val data = json.optJSONArray("data") ?: return@withContext emptyList()
                (0 until minOf(data.length(), limit)).mapNotNull { i ->
                    val obj = data.getJSONObject(i)
                    val sci = obj.optString("scientific_name")
                    if (sci.isNullOrBlank()) null
                    else TrefleSearchResult(
                        scientificName = sci,
                        commonName = obj.optStringOrNull("common_name"),
                        family = obj.optStringOrNull("family"),
                        imageUrl = obj.optStringOrNull("image_url")
                    )
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.e(TAG, "searchPlants failed for '$query'", e)
            emptyList()
        }
    }

    suspend fun getCareData(scientificName: String): TrefleCareData? = withContext(Dispatchers.IO) {
        val cacheKey = scientificName.trim().lowercase()
        careCache[cacheKey]?.let { return@withContext it }
        if (cacheKey in careCache) return@withContext null
        try {
            val encoded = URLEncoder.encode(scientificName.trim(), "UTF-8")
            val searchUrl = URL("https://trefle.io/api/v1/plants/search?token=$apiKey&q=$encoded")
            val searchBody = doGet(searchUrl) ?: return@withContext null
            val searchJson = JSONObject(searchBody)
            val data = searchJson.optJSONArray("data")
            if (data == null || data.length() == 0) {
                Log.d(TAG, "No results found for '$scientificName'")
                return@withContext null
            }
            val firstResult = data.getJSONObject(0)
            Log.d(TAG, "Search hit: '${firstResult.optString("scientific_name")}' (id=${firstResult.optInt("id")})")

            val speciesPath = firstResult.optJSONObject("links")?.optString("self")
                ?: run {
                    Log.w(TAG, "No self link in search result")
                    return@withContext null
                }

            val detailUrl = URL("https://trefle.io$speciesPath?token=$apiKey")
            Log.d(TAG, "Fetching detail from: $speciesPath")
            val detailBody = doGet(detailUrl) ?: return@withContext null
            val detailJson = JSONObject(detailBody)
            val plantData = detailJson.optJSONObject("data") ?: return@withContext null
            val mainSpecies = plantData.optJSONObject("main_species")

            val growth = plantData.optJSONObject("growth")
                ?: mainSpecies?.optJSONObject("growth")
            val specifications = plantData.optJSONObject("specifications")
                ?: mainSpecies?.optJSONObject("specifications")
            val flower = mainSpecies?.optJSONObject("flower")
                ?: plantData.optJSONObject("flower")
            val foliage = mainSpecies?.optJSONObject("foliage")
                ?: plantData.optJSONObject("foliage")
            val distributions = mainSpecies?.optJSONObject("distributions")
                ?: plantData.optJSONObject("distributions")

            val nativeRegion = distributions?.optJSONArray("native")?.let { zones ->
                extractRegionNames(zones)
            }

            val result = TrefleCareData(
                minPh = growth?.optFloatOrNull("ph_minimum"),
                maxPh = growth?.optFloatOrNull("ph_maximum"),
                growthRate = growth?.optStringOrNull("growth_rate"),
                maxHeightCm = specifications?.optJSONObject("maximum_height")?.optIntOrNull("cm"),
                bloomMonths = growth?.optJSONArray("bloom_months")?.toStringList()
                    ?.takeIf { it.isNotEmpty() }?.joinToString(", "),
                growthDescription = mainSpecies?.optStringOrNull("growth_description"),
                family = plantData.optStringOrNull("family")
                    ?: mainSpecies?.optStringOrNull("family"),
                familyCommonName = plantData.optStringOrNull("family_common_name")
                    ?: mainSpecies?.optStringOrNull("family_common_name"),
                duration = plantData.optJSONArray("duration")?.toStringList()
                    ?.joinToString(", ")
                    ?: mainSpecies?.optJSONArray("duration")?.toStringList()?.joinToString(", "),
                nativeRegion = nativeRegion,
                flowerColor = flower?.optJSONArray("color")?.toStringList()?.joinToString(", "),
                foliageColor = foliage?.optJSONArray("color")?.toStringList()?.joinToString(", "),
                leafRetention = foliage?.let {
                    if (it.has("leaf_retention") && !it.isNull("leaf_retention"))
                        it.optBoolean("leaf_retention") else null
                },
                ligneousType = specifications?.optStringOrNull("ligneous_type"),
                lightLevel = growth?.optIntOrNull("light"),
                atmosphericHumidity = growth?.optIntOrNull("atmospheric_humidity"),
                imageUrl = plantData.optStringOrNull("image_url")
                    ?: mainSpecies?.optStringOrNull("image_url"),
                toxicity = specifications?.optStringOrNull("toxicity")
            )
            Log.d(TAG, "Parsed: ph=${result.minPh}–${result.maxPh}, rate=${result.growthRate}, " +
                "height=${result.maxHeightCm}cm, family=${result.family}, " +
                "origin=${result.nativeRegion?.take(60)}, light=${result.lightLevel}/10")
            careCache[cacheKey] = result
            result
        } catch (e: RateLimitException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "getCareData failed for '$scientificName'", e)
            null
        }.also { careCache[cacheKey] = it }
    }
}

private val TDWG_LEVEL1_CONTINENTS = mapOf(
    1 to "Europe", 2 to "Africa", 3 to "Asia", 4 to "Asia",
    5 to "Oceania", 6 to "Oceania", 7 to "North America",
    8 to "South America", 9 to "Antarctica"
)

private fun extractRegionNames(zones: JSONArray): String? {
    val names = mutableSetOf<String>()
    val continents = mutableSetOf<String>()
    for (i in 0 until zones.length()) {
        val zone = zones.optJSONObject(i) ?: continue
        val name = zone.optString("name")
        if (name.isNotBlank()) names.add(name)

        val tdwgLevel = zone.optIntOrNull("tdwg_level")
        val tdwgCode = zone.optStringOrNull("tdwg_code")
        if (tdwgLevel == 1 && tdwgCode != null) {
            tdwgCode.toIntOrNull()?.let { TDWG_LEVEL1_CONTINENTS[it] }?.let { continents.add(it) }
        } else if (tdwgLevel == 2 && tdwgCode != null && tdwgCode.length == 2) {
            tdwgCode[0].digitToIntOrNull()?.let { TDWG_LEVEL1_CONTINENTS[it] }?.let { continents.add(it) }
        }
    }
    if (continents.isNotEmpty()) {
        return continents.sorted().joinToString(", ") + "|" +
            names.takeIf { it.isNotEmpty() }?.sorted()?.joinToString(", ").orEmpty()
    }
    return names.takeIf { it.isNotEmpty() }?.sorted()?.joinToString(", ")
}

private fun JSONArray.toStringList(): List<String> {
    val list = mutableListOf<String>()
    for (i in 0 until length()) {
        val s = optString(i)
        if (!s.isNullOrBlank() && s != "null") list.add(s)
    }
    return list
}

private fun JSONObject.optIntOrNull(key: String): Int? =
    if (has(key) && !isNull(key)) optInt(key).takeIf { it != 0 || getString(key) == "0" } else null

private fun JSONObject.optFloatOrNull(key: String): Float? =
    if (has(key) && !isNull(key)) optDouble(key).takeIf { !it.isNaN() }?.toFloat() else null

private fun JSONObject.optStringOrNull(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val value = optString(key)
    return value.takeIf { it != "null" && it.isNotBlank() }
}
