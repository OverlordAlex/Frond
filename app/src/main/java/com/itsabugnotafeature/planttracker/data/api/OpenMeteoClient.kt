package com.itsabugnotafeature.planttracker.data.api

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL

private const val TAG = "OpenMeteo"

data class MonthlyTemp(
    val month: Int,
    val avgMinC: Float,
    val avgMaxC: Float
)

data class MonthlySunshine(
    val month: Int,
    val avgSunshineHours: Float
)

data class WeatherForecast(
    val days: List<ForecastDay>,
    val fetchedAt: Long = System.currentTimeMillis()
)

data class ForecastDay(
    val date: String,
    val tempMax: Float,
    val tempMin: Float,
    val precipMm: Float,
    val humidityMean: Float
)

object WateringWeatherNotes {
    fun note(
        isOutdoor: Boolean,
        speciesMinHumidity: Int?,
        recentHumidityAvg: Float?,
        forecast: WeatherForecast?
    ): String? {
        val days = forecast?.days ?: return null
        if (days.isEmpty()) return null
        val next2 = days.take(2)
        return if (isOutdoor) {
            val parts = mutableListOf<String>()
            if (next2.any { it.precipMm > 2f }) parts.add("Rain expected — skip watering")
            if (days.any { it.tempMax > 32f }) parts.add("Heat wave — may need extra water")
            parts.takeIf { it.isNotEmpty() }?.joinToString("\n")
        } else {
            if (!next2.any { it.tempMin < 5f }) return null
            val minH = speciesMinHumidity ?: return null
            val humidityLow = when {
                recentHumidityAvg != null -> recentHumidityAvg < minH
                else -> next2.map { it.humidityMean }.average().toFloat() < minH
            }
            if (humidityLow) "Dry winter conditions — water and consider humidifying" else null
        }
    }
}

object OpenMeteoClient {

    private const val PREFS_NAME = "monthly_temps"
    private const val KEY_FETCHED_AT = "fetched_at"
    private const val KEY_LATITUDE = "latitude"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private const val FORECAST_PREFS = "open_meteo_forecast"
    private const val KEY_FORECAST_FETCHED_AT = "forecast_fetched_at"
    private const val KEY_FORECAST_JSON = "forecast_json"

    private fun forecastPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FORECAST_PREFS, Context.MODE_PRIVATE)

    private fun isForecastCacheFreshForToday(context: Context): Boolean {
        val p = forecastPrefs(context)
        if (!p.contains(KEY_FORECAST_FETCHED_AT)) return false
        val fetched = p.getLong(KEY_FORECAST_FETCHED_AT, 0L)
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = fetched
        val y1 = cal.get(java.util.Calendar.YEAR)
        val d1 = cal.get(java.util.Calendar.DAY_OF_YEAR)
        cal.timeInMillis = System.currentTimeMillis()
        val y2 = cal.get(java.util.Calendar.YEAR)
        val d2 = cal.get(java.util.Calendar.DAY_OF_YEAR)
        return y1 == y2 && d1 == d2
    }

    fun getStoredForecast(context: Context): WeatherForecast? {
        val raw = forecastPrefs(context).getString(KEY_FORECAST_JSON, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val fetchedAt = root.optLong("fetchedAt", forecastPrefs(context).getLong(KEY_FORECAST_FETCHED_AT, 0L))
            val arr = root.getJSONArray("days")
            val days = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ForecastDay(
                            date = o.getString("date"),
                            tempMax = o.getDouble("tempMax").toFloat(),
                            tempMin = o.getDouble("tempMin").toFloat(),
                            precipMm = o.getDouble("precipMm").toFloat(),
                            humidityMean = o.getDouble("humidityMean").toFloat()
                        )
                    )
                }
            }
            WeatherForecast(days = days, fetchedAt = fetchedAt)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read stored forecast", e)
            null
        }
    }

    fun storeForecast(context: Context, forecast: WeatherForecast) {
        val arr = JSONArray()
        forecast.days.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("date", d.date)
                    put("tempMax", d.tempMax.toDouble())
                    put("tempMin", d.tempMin.toDouble())
                    put("precipMm", d.precipMm.toDouble())
                    put("humidityMean", d.humidityMean.toDouble())
                }
            )
        }
        val root = JSONObject().apply {
            put("fetchedAt", forecast.fetchedAt)
            put("days", arr)
        }
        forecastPrefs(context).edit()
            .putLong(KEY_FORECAST_FETCHED_AT, forecast.fetchedAt)
            .putString(KEY_FORECAST_JSON, root.toString())
            .apply()
    }

    suspend fun fetchForecast(context: Context): WeatherForecast? {
        return withContext(Dispatchers.IO) {
            val lat = ApiKeyStore.getUserLatitude(context)
            val lng = ApiKeyStore.getUserLongitude(context)
            if (!lat.isNaN() && !lng.isNaN() && isForecastCacheFreshForToday(context)) {
                return@withContext getStoredForecast(context)
            }
            if (lat.isNaN() || lng.isNaN()) {
                return@withContext getStoredForecast(context)
            }
            try {
                val url = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lng" +
                    "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,relative_humidity_2m_mean" +
                    "&forecast_days=7&timezone=auto"
                val json = URL(url).readText()
                val root = JSONObject(json)
                val daily = root.getJSONObject("daily")
                val times = daily.getJSONArray("time")
                val maxTemps = daily.getJSONArray("temperature_2m_max")
                val minTemps = daily.getJSONArray("temperature_2m_min")
                val precip = daily.getJSONArray("precipitation_sum")
                val humidity = daily.getJSONArray("relative_humidity_2m_mean")
                val dayList = mutableListOf<ForecastDay>()
                for (i in 0 until times.length()) {
                    val dateStr = times.getString(i)
                    if (maxTemps.isNull(i) || minTemps.isNull(i) || precip.isNull(i) || humidity.isNull(i)) continue
                    dayList.add(
                        ForecastDay(
                            date = dateStr,
                            tempMax = maxTemps.getDouble(i).toFloat(),
                            tempMin = minTemps.getDouble(i).toFloat(),
                            precipMm = precip.getDouble(i).toFloat(),
                            humidityMean = humidity.getDouble(i).toFloat()
                        )
                    )
                }
                if (dayList.isEmpty()) return@withContext getStoredForecast(context)
                val forecast = WeatherForecast(days = dayList, fetchedAt = System.currentTimeMillis())
                storeForecast(context, forecast)
                Log.d(TAG, "Stored 7-day forecast for lat=$lat lng=$lng")
                forecast
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch forecast", e)
                getStoredForecast(context)
            }
        }
    }

    fun getStoredMonthlyTemps(context: Context): List<MonthlyTemp>? {
        val p = prefs(context)
        if (!p.contains(KEY_FETCHED_AT)) return null
        return (1..12).map { month ->
            MonthlyTemp(
                month = month,
                avgMinC = p.getFloat("min_$month", 0f),
                avgMaxC = p.getFloat("max_$month", 0f)
            )
        }
    }

    fun getStoredMonthlySunshine(context: Context): List<MonthlySunshine>? {
        val p = prefs(context)
        if (!p.contains("sunshine_1")) return null
        return (1..12).map { month ->
            MonthlySunshine(
                month = month,
                avgSunshineHours = p.getFloat("sunshine_$month", 0f)
            )
        }
    }

    suspend fun fetchAndStore(context: Context, latitude: Float, longitude: Float): List<MonthlyTemp>? {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://archive-api.open-meteo.com/v1/archive" +
                    "?latitude=$latitude&longitude=$longitude" +
                    "&start_date=2024-01-01&end_date=2024-12-31" +
                    "&daily=temperature_2m_max,temperature_2m_min,sunshine_duration" +
                    "&timezone=auto"

                val json = URL(url).readText()
                val root = JSONObject(json)
                val daily = root.getJSONObject("daily")
                val times = daily.getJSONArray("time")
                val maxTemps = daily.getJSONArray("temperature_2m_max")
                val minTemps = daily.getJSONArray("temperature_2m_min")
                val sunshineDurations = daily.getJSONArray("sunshine_duration")

                data class DayData(val month: Int, val min: Float, val max: Float, val sunshineSeconds: Float)

                val days = mutableListOf<DayData>()
                for (i in 0 until times.length()) {
                    val dateStr = times.getString(i)
                    val month = dateStr.substring(5, 7).toIntOrNull() ?: continue
                    if (maxTemps.isNull(i) || minTemps.isNull(i)) continue
                    val sunshine = if (sunshineDurations.isNull(i)) 0f
                        else sunshineDurations.getDouble(i).toFloat()
                    days.add(DayData(month, minTemps.getDouble(i).toFloat(), maxTemps.getDouble(i).toFloat(), sunshine))
                }

                val monthly = (1..12).map { month ->
                    val monthDays = days.filter { it.month == month }
                    MonthlyTemp(
                        month = month,
                        avgMinC = if (monthDays.isNotEmpty()) monthDays.map { it.min }.average().toFloat() else 0f,
                        avgMaxC = if (monthDays.isNotEmpty()) monthDays.map { it.max }.average().toFloat() else 0f
                    )
                }

                val monthlySunshine = (1..12).map { month ->
                    val monthDays = days.filter { it.month == month }
                    val avgSunshineHours = if (monthDays.isNotEmpty())
                        (monthDays.map { it.sunshineSeconds }.average() / 3600.0).toFloat()
                    else 0f
                    MonthlySunshine(month = month, avgSunshineHours = avgSunshineHours)
                }

                val editor = prefs(context).edit()
                editor.putLong(KEY_FETCHED_AT, System.currentTimeMillis())
                editor.putFloat(KEY_LATITUDE, latitude)
                monthly.forEach { m ->
                    editor.putFloat("min_${m.month}", m.avgMinC)
                    editor.putFloat("max_${m.month}", m.avgMaxC)
                }
                monthlySunshine.forEach { s ->
                    editor.putFloat("sunshine_${s.month}", s.avgSunshineHours)
                }
                editor.apply()

                Log.d(TAG, "Stored monthly temps + sunshine for lat=$latitude")
                monthly
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch monthly temps", e)
                null
            }
        }
    }
}
