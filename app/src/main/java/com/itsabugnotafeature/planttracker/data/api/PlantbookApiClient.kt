package com.itsabugnotafeature.planttracker.data.api

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TAG = "PlantbookApi"

data class PlantbookCareData(
    val minLightLux: Int?,
    val maxLightLux: Int?,
    val minDli: Float?,
    val maxDli: Float?,
    val minTempC: Float?,
    val maxTempC: Float?,
    val minHumidity: Int?,
    val maxHumidity: Int?,
    val minSoilMoisture: Int?,
    val maxSoilMoisture: Int?,
    val category: String?,
    val imageUrl: String?,
    val origin: String?
)

class PlantbookApiClient(
    private val apiKey: String
) {
    private val careCache = mutableMapOf<String, PlantbookCareData?>()

    private fun doAuthGet(url: URL): String? {
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.setRequestProperty("Authorization", "Token $apiKey")
            return when (conn.responseCode) {
                200 -> conn.inputStream.bufferedReader().readText()
                429 -> throw RateLimitException(
                    "Open Plantbook rate limit reached. Please wait before retrying."
                )
                else -> {
                    Log.w(TAG, "HTTP ${conn.responseCode} for $url")
                    null
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    data class PlantbookSearchResult(val pid: String, val displayName: String?, val category: String?)

    suspend fun searchPlants(query: String, limit: Int = 10): List<PlantbookSearchResult> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = URL("https://open.plantbook.io/api/v1/plant/search?alias=$encoded&limit=$limit")
        try {
            val body = doAuthGet(url) ?: return@withContext emptyList()
            val json = JSONObject(body)
            val results = json.optJSONArray("results") ?: return@withContext emptyList()
            (0 until minOf(results.length(), limit)).mapNotNull { i ->
                val obj = results.getJSONObject(i)
                val pid = obj.optString("pid")
                if (pid.isNullOrBlank()) null
                else PlantbookSearchResult(
                    pid = pid,
                    displayName = obj.optStringOrNull("display_pid") ?: obj.optStringOrNull("alias"),
                    category = obj.optStringOrNull("category")
                )
            }
        } catch (e: RateLimitException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "searchPlants failed for '$query'", e)
            emptyList()
        }
    }

    private suspend fun searchPid(scientificName: String): String? = withContext(Dispatchers.IO) {
        val query = URLEncoder.encode(scientificName.trim(), "UTF-8")
        val url = URL("https://open.plantbook.io/api/v1/plant/search?alias=$query")
        val body = doAuthGet(url) ?: return@withContext null
        val json = JSONObject(body)
        val results = json.optJSONArray("results")
        if (results == null || results.length() == 0) {
            Log.d(TAG, "No search results for '$scientificName'")
            return@withContext null
        }
        val first = results.getJSONObject(0)
        val pid = first.optString("pid")
        if (pid.isNullOrBlank()) null
        else {
            Log.d(TAG, "Found pid '$pid' for '$scientificName' (category=${first.optString("category")})")
            pid
        }
    }

    suspend fun getCareData(scientificName: String): PlantbookCareData? = withContext(Dispatchers.IO) {
        val cacheKey = scientificName.trim().lowercase()
        careCache[cacheKey]?.let { cached ->
            Log.d(TAG, "Cache hit for '$scientificName'")
            return@withContext cached
        }
        if (cacheKey in careCache) {
            Log.d(TAG, "Cache hit (null) for '$scientificName'")
            return@withContext null
        }
        try {
            val pid = searchPid(scientificName) ?: run {
                careCache[cacheKey] = null
                return@withContext null
            }
            val encodedPid = URLEncoder.encode(pid, "UTF-8").replace("+", "%20")
            val url = URL("https://open.plantbook.io/api/v1/plant/detail/$encodedPid/")
            val detailBody = doAuthGet(url) ?: return@withContext null
            val json = JSONObject(detailBody)
            Log.d(TAG, "Got detail data for pid '$pid' (keys: ${json.keys().asSequence().toList()})")
            val minMmol = json.optFloatOrNull("min_light_mmol")
            val maxMmol = json.optFloatOrNull("max_light_mmol")
            val minLux = json.optIntOrNull("min_light_lux")
            val maxLux = json.optIntOrNull("max_light_lux")

            val minDli = mmolToDli(minMmol, minLux)
            val maxDli = mmolToDli(maxMmol, maxLux)

            val result = PlantbookCareData(
                minLightLux = minLux,
                maxLightLux = maxLux,
                minDli = minDli,
                maxDli = maxDli,
                minTempC = json.optFloatOrNull("min_temp"),
                maxTempC = json.optFloatOrNull("max_temp"),
                minHumidity = json.optIntOrNull("min_env_humid"),
                maxHumidity = json.optIntOrNull("max_env_humid"),
                minSoilMoisture = json.optIntOrNull("min_soil_moist"),
                maxSoilMoisture = json.optIntOrNull("max_soil_moist"),
                category = json.optStringOrNull("category"),
                imageUrl = json.optStringOrNull("image_url"),
                origin = json.optStringOrNull("origin")
            )
            careCache[cacheKey] = result
            result
        } catch (e: RateLimitException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "getCareData failed for '$scientificName'", e)
            null
        }
    }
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

/**
 * Converts OPB mmol values to DLI (mol/m²/d).
 * Uses the mmol/lux ratio heuristic from HA openplantbook PR #65:
 * - Ratio 0.02–0.5: mmol encodes PPFD × photoperiod → × 0.0036
 * - Ratio > 0.5: mmol is already a daily integral → / 1000
 */
private fun mmolToDli(mmol: Float?, lux: Int?): Float? {
    if (mmol == null || mmol <= 0) return null
    if (lux == null || lux <= 0) return mmol * 0.0036f
    val ratio = mmol / lux
    return when {
        ratio in 0.02f..0.5f -> mmol * 0.0036f
        ratio > 0.5f -> mmol / 1000f
        else -> mmol * 0.0036f
    }
}
