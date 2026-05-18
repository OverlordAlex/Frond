package com.itsabugnotafeature.planttracker.util

import java.util.Calendar
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

object LightCalculator {

    /** Indoor windows transmit ~50% of outdoor light. */
    private const val WINDOW_TRANSMISSION = 0.5

    /** Lux to PPFD conversion factor for sunlight spectrum. */
    private const val LUX_TO_PPFD = 0.0185

    /** Peak indoor direct sunlight lux through glass. */
    private const val PEAK_INDOOR_DIRECT_LUX = 40000f

    enum class SunState { SHADE, PARTIAL, FULL }

    fun parseSunExposure(encoded: String?): List<SunState>? {
        if (encoded == null || encoded.length != 24) return null
        return encoded.map { ch ->
            when (ch) {
                '1' -> SunState.PARTIAL
                '2' -> SunState.FULL
                else -> SunState.SHADE
            }
        }
    }

    fun sunExposureSummary(encoded: String?, latitudeDeg: Float? = null): String? {
        val states = parseSunExposure(encoded) ?: return null
        val fullHours = states.count { it == SunState.FULL }
        val partialHours = states.count { it == SunState.PARTIAL }
        if (fullHours == 0 && partialHours == 0) return "No direct sun"

        val parts = mutableListOf<String>()
        if (fullHours > 0) parts.add("${fullHours}h full sun")
        if (partialHours > 0) parts.add("${partialHours}h partial")

        val firstLit = states.indexOfFirst { it != SunState.SHADE }
        val lastLit = states.indexOfLast { it != SunState.SHADE }
        if (firstLit >= 0 && lastLit > firstLit) {
            parts.add("${firstLit}:00–${lastLit + 1}:00")
        }
        return parts.joinToString(", ")
    }

    fun daylightHours(latitudeDeg: Float, dayOfYear: Int): Double {
        val latRad = Math.toRadians(latitudeDeg.toDouble())
        val declination = -23.45 * cos(Math.toRadians(360.0 / 365.0 * (dayOfYear + 10)))
        val declRad = Math.toRadians(declination)
        val cosHourAngle = -tan(latRad) * tan(declRad)
        return when {
            cosHourAngle > 1.0 -> 0.0
            cosHourAngle < -1.0 -> 24.0
            else -> 2.0 * acos(cosHourAngle) * 12.0 / Math.PI
        }
    }

    fun daylightHoursToday(latitudeDeg: Float): Double {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return daylightHours(latitudeDeg, dayOfYear)
    }

    // ========================================================================
    // Directional light curves
    // ========================================================================
    //
    // Model the relative light intensity at a window as a function of
    // fractional position through the daylight period (0 = sunrise, 1 = sunset).
    // Each cardinal direction has its own curve shape; intercardinal directions
    // are the average of their two adjacent cardinals.
    //
    // Curves return values in [0, 1] relative to that direction's own peak.

    /**
     * Peak scale factors relative to south-facing = 1.0.
     * These represent the peak-to-south ratio when the sun is at the
     * optimal angle for that direction.
     */
    private val PEAK_FACTORS = mapOf(
        "S" to 1.00, "N" to 0.25,
        "E" to 0.65, "W" to 0.65,
        "SE" to 0.85, "SW" to 0.85,
        "NE" to 0.40, "NW" to 0.40,
        "" to 0.60
    )

    /**
     * South: symmetric sine curve peaking at solar noon (t=0.5).
     * N(t) = sin(π·t), peak at midday.
     */
    private fun curveSouth(t: Double): Double = sin(PI * t)

    /**
     * North: mostly diffuse ambient, slight midday bump from skylight.
     * Flat baseline with a shallow sine.
     */
    private fun curveNorth(t: Double): Double = 0.6 + 0.4 * sin(PI * t)

    /**
     * East: peaks in the morning (~t=0.25), drops sharply after noon.
     * Modelled as sin(π·t) shifted left: sin(π · (t + 0.25)) clamped to [0,1],
     * renormalized so the peak is 1.0.
     */
    private fun curveEast(t: Double): Double {
        val raw = sin(PI * (t + 0.25))
        return max(0.0, raw)
    }

    /**
     * West: mirror of east — peaks in afternoon (~t=0.75).
     */
    private fun curveWest(t: Double): Double {
        val raw = sin(PI * (t - 0.25))
        return max(0.0, raw)
    }

    /** Get the normalized curve value for a cardinal direction at fractional daylight time t. */
    fun cardinalCurve(dir: String, t: Double): Double = when (dir) {
        "S" -> curveSouth(t)
        "N" -> curveNorth(t)
        "E" -> curveEast(t)
        "W" -> curveWest(t)
        else -> curveSouth(t)
    }

    /**
     * Returns the normalized light curve value (0-1) for any of the 8 compass
     * directions at fractional daylight time t (0=sunrise, 1=sunset).
     * Intercardinal = average of the two adjacent cardinals.
     */
    fun directionCurve(dir: String, t: Double): Double = when (dir) {
        "S", "N", "E", "W" -> cardinalCurve(dir, t)
        "SE" -> (cardinalCurve("S", t) + cardinalCurve("E", t)) / 2.0
        "SW" -> (cardinalCurve("S", t) + cardinalCurve("W", t)) / 2.0
        "NE" -> (cardinalCurve("N", t) + cardinalCurve("E", t)) / 2.0
        "NW" -> (cardinalCurve("N", t) + cardinalCurve("W", t)) / 2.0
        else -> curveSouth(t)
    }

    /**
     * Returns the normalized solar radiance (0-1) at a given clock hour for
     * the specified window direction and latitude.
     * Returns 0 outside daylight hours.
     */
    fun solarRadianceAtHour(
        hour: Float,
        windowDirection: String?,
        latitudeDeg: Float?
    ): Float {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val lat = latitudeDeg ?: 45f
        val hours = daylightHours(lat, dayOfYear)
        if (hours <= 0) return 0f

        val solarNoon = 12.0
        val sunrise = solarNoon - hours / 2.0
        val sunset = solarNoon + hours / 2.0

        if (hour < sunrise || hour > sunset) return 0f
        val t = (hour - sunrise) / (sunset - sunrise)
        val dir = windowDirection ?: "S"
        val peakFactor = PEAK_FACTORS[dir] ?: PEAK_FACTORS[""] ?: 0.6
        return (directionCurve(dir, t) * peakFactor).toFloat()
    }

    /**
     * Given a lux reading taken at a specific hour of the day, estimates the
     * peak lux and daily minimum lux for the plant's window direction.
     *
     * @param luxReading The instantaneous lux measured by the user
     * @param readingHour Hour of day (0-23) when the reading was taken
     * @param latitudeDeg User's latitude (for sunrise/sunset calculation)
     * @param windowDirection One of S, N, E, W, SE, SW, NE, NW
     * @return LightProfile with estimated peak, daily min, and the curve fraction,
     *         or null if we can't compute (e.g. reading taken outside daylight hours)
     */
    data class LightProfile(
        val estimatedPeakLux: Int,
        val estimatedMinLux: Int,
        val curveFractionAtReading: Double
    )

    fun estimateLightProfile(
        luxReading: Float,
        readingHour: Int,
        latitudeDeg: Float,
        windowDirection: String
    ): LightProfile? {
        if (latitudeDeg.isNaN()) return null

        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val hours = daylightHours(latitudeDeg, dayOfYear)
        if (hours <= 0) return null

        val solarNoon = 12.0
        val sunrise = solarNoon - hours / 2.0
        val sunset = solarNoon + hours / 2.0

        if (readingHour < sunrise || readingHour > sunset) return null

        val t = (readingHour - sunrise) / (sunset - sunrise)
        val curveAtReading = directionCurve(windowDirection, t)

        if (curveAtReading < 0.05) return null

        val peakLux = luxReading / curveAtReading

        // Find the minimum by sampling the curve over daylight hours
        val samples = 100
        var minCurve = 1.0
        for (i in 0..samples) {
            val ti = i.toDouble() / samples
            val v = directionCurve(windowDirection, ti)
            if (v > 0.01) {
                minCurve = min(minCurve, v)
            }
        }
        val minLux = peakLux * minCurve

        return LightProfile(
            estimatedPeakLux = peakLux.toInt(),
            estimatedMinLux = minLux.toInt(),
            curveFractionAtReading = curveAtReading
        )
    }

    // ========================================================================
    // DLI estimation
    // ========================================================================

    /**
     * Estimates daily light integral (DLI, mol/m²/d) from an instantaneous lux reading.
     *
     * The lux reading is taken indoors at the plant, so it already reflects window
     * transmission loss. We estimate where on the directional light curve the reading
     * was taken (defaulting to near-peak if unknown), derive the daily peak from that,
     * then integrate the curve to get daily average PPFD → DLI.
     */
    fun estimateDli(
        luxReading: Float,
        latitudeDeg: Float,
        windowDirection: String,
        isOutdoors: Boolean = false,
        sunExposure: String? = null
    ): Pair<Float, Float>? {
        if (latitudeDeg.isNaN()) return null

        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val hours = daylightHours(latitudeDeg, dayOfYear)
        if (hours <= 0) return null

        val sunStates = parseSunExposure(sunExposure)

        if (sunStates != null) {
            val dli = estimateDliWithExposure(luxReading, latitudeDeg, windowDirection, sunStates, dayOfYear)
            val dliLow = (dli * 0.85f)
            val dliHigh = (dli * 1.15f)
            return dliLow to dliHigh
        }

        val daylightSeconds = hours * 3600

        val samples = 100
        var curveSum = 0.0
        for (i in 0..samples) {
            curveSum += directionCurve(windowDirection, i.toDouble() / samples)
        }
        val avgCurveFraction = curveSum / (samples + 1)

        val avgLux = luxReading * avgCurveFraction
        val avgPpfd = avgLux * LUX_TO_PPFD

        val baseDli = avgPpfd * daylightSeconds / 1_000_000
        val dliLow = (baseDli * 0.85).toFloat()
        val dliHigh = (baseDli * 1.15).toFloat()

        return dliLow to dliHigh
    }

    /**
     * Estimate DLI using per-hour sun exposure profile.
     * Each daylight hour's contribution depends on the SunState:
     * - SHADE: ambient lux * direction curve fraction
     * - PARTIAL: ambient + 50% of peak direct * curve
     * - FULL: peak direct lux * curve
     */
    private fun estimateDliWithExposure(
        ambientLux: Float,
        latitudeDeg: Float,
        windowDirection: String,
        sunStates: List<SunState>,
        dayOfYear: Int
    ): Float {
        val hours = daylightHours(latitudeDeg, dayOfYear)
        if (hours <= 0) return 0f

        val solarNoon = 12.0
        val sunrise = solarNoon - hours / 2.0
        val sunset = solarNoon + hours / 2.0

        var totalPpfdSeconds = 0.0
        for (hour in 0..23) {
            val hourMid = hour + 0.5
            if (hourMid < sunrise || hourMid > sunset) continue

            val t = (hourMid - sunrise) / (sunset - sunrise)
            val curve = directionCurve(windowDirection, t)
            val state = sunStates.getOrElse(hour) { SunState.SHADE }

            val lux = when (state) {
                SunState.SHADE -> ambientLux * curve
                SunState.PARTIAL -> ambientLux * curve + 0.5 * PEAK_INDOOR_DIRECT_LUX * curve
                SunState.FULL -> PEAK_INDOOR_DIRECT_LUX * curve
            }
            totalPpfdSeconds += lux * LUX_TO_PPFD * 3600
        }
        return (totalPpfdSeconds / 1_000_000).toFloat()
    }

    // ========================================================================
    // Monthly DLI projection & classification
    // ========================================================================

    enum class DliStatus { ADEQUATE, MARGINAL, INSUFFICIENT }

    data class MonthlyDli(
        val month: Int,
        val estimatedDli: Float,
        val status: DliStatus
    )

    /**
     * Classifies each month's projected DLI against the species requirement.
     * - ADEQUATE: estimated DLI >= minDli
     * - MARGINAL: estimated DLI is 30-100% of minDli
     * - INSUFFICIENT: estimated DLI < 30% of minDli (genuine concern for indoor plants)
     *
     * @param monthlySunshineHours optional per-month average sunshine hours from Open-Meteo.
     *        When provided, DLI is scaled by (avgSunshineHours / maxPossibleSunshineHours) to
     *        account for cloud cover variation across the year.
     */
    fun classifyMonthlyDli(
        peakLux: Float,
        latitudeDeg: Float,
        windowDirection: String,
        isOutdoors: Boolean,
        minDli: Float,
        monthlySunshineHours: Map<Int, Float>? = null,
        sunExposure: String? = null
    ): List<MonthlyDli> {
        if (latitudeDeg.isNaN()) return emptyList()

        val sunStates = parseSunExposure(sunExposure)
        val monthDays = intArrayOf(15, 46, 74, 105, 135, 166, 196, 227, 258, 288, 319, 349)
        val threshold = minDli * 0.3f

        if (sunStates != null) {
            return (1..12).map { month ->
                val dayOfYear = monthDays[month - 1]
                val dli = estimateDliWithExposure(peakLux, latitudeDeg, windowDirection, sunStates, dayOfYear)

                val hours = daylightHours(latitudeDeg, dayOfYear)
                val sunshineFraction = monthlySunshineHours?.get(month)?.let { sunHrs ->
                    if (hours > 0) (sunHrs / hours).toFloat().coerceIn(0f, 1f) else 1f
                } ?: 1f

                val adjustedDli = dli * sunshineFraction
                val status = when {
                    adjustedDli >= minDli -> DliStatus.ADEQUATE
                    adjustedDli >= threshold -> DliStatus.MARGINAL
                    else -> DliStatus.INSUFFICIENT
                }
                MonthlyDli(month, adjustedDli, status)
            }
        }

        val samples = 100
        var curveSum = 0.0
        for (i in 0..samples) {
            curveSum += directionCurve(windowDirection, i.toDouble() / samples)
        }
        val avgCurveFraction = curveSum / (samples + 1)
        val avgPpfd = peakLux * LUX_TO_PPFD * avgCurveFraction

        return (1..12).map { month ->
            val hours = daylightHours(latitudeDeg, monthDays[month - 1])
            val baseDli = (avgPpfd * hours * 3600 / 1_000_000).toFloat()

            val sunshineFraction = monthlySunshineHours?.get(month)?.let { sunHrs ->
                if (hours > 0) (sunHrs / hours).toFloat().coerceIn(0f, 1f) else 1f
            } ?: 1f

            val dli = baseDli * sunshineFraction
            val status = when {
                dli >= minDli -> DliStatus.ADEQUATE
                dli >= threshold -> DliStatus.MARGINAL
                else -> DliStatus.INSUFFICIENT
            }
            MonthlyDli(month, dli, status)
        }
    }

    /**
     * Infers a typical houseplant DLI reference range based on the species' DLI requirement.
     * Returns (low, high) in mol/m²/d.
     */
    fun typicalDliRange(minDli: Float?): Pair<Float, Float> = when {
        minDli == null -> 2f to 8f
        minDli < 4f -> 1f to 4f
        minDli <= 8f -> 3f to 8f
        else -> 6f to 14f
    }

    /**
     * Estimates DLI for a specific day of year (not just today).
     */
    fun estimateDliForDay(
        luxReading: Float,
        latitudeDeg: Float,
        windowDirection: String,
        isOutdoors: Boolean,
        dayOfYear: Int
    ): Float? {
        if (latitudeDeg.isNaN()) return null
        val hours = daylightHours(latitudeDeg, dayOfYear)
        if (hours <= 0) return null
        val samples = 100
        var curveSum = 0.0
        for (i in 0..samples) {
            curveSum += directionCurve(windowDirection, i.toDouble() / samples)
        }
        val avgCurveFraction = curveSum / (samples + 1)
        val avgPpfd = luxReading * LUX_TO_PPFD * avgCurveFraction
        return (avgPpfd * hours * 3600 / 1_000_000).toFloat()
    }
}
