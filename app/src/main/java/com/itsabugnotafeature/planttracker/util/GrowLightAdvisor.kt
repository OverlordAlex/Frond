package com.itsabugnotafeature.planttracker.util

import kotlin.math.PI
import kotlin.math.tan

object GrowLightAdvisor {

    data class Recommendation(
        val dliGap: Float,
        val recommendedPpfdRange: IntRange,
        val distanceRange: String,
        val runtimeHours: Int,
        val lightTypeSuggestion: String,
        val suggestedWattageRange: IntRange,
        val purchaseTip: String
    )

    data class RuntimeCalculation(
        val requiredHours: Float,
        val supplementalDli: Float,
        val totalDli: Float
    )

    data class DetailedEstimate(
        val ppfdAtPlant: Float,
        val coverageAreaM2: Float,
        val coverageRadiusM: Float,
        val wattageNeeded: IntRange,
        val runtimeHours: Float,
        val dliDelivered: Float,
        val dliGap: Float,
        val inputSummary: String
    )

    data class UserInputs(
        val distanceM: Float? = null,
        val beamAngleDeg: Float? = null,
        val efficiencyUmolJ: Float? = null,
        val wattage: Float? = null
    )

    private data class PlacementProfile(
        val distanceLabel: String,
        val typicalPpfd: Int,
        val distanceLowM: Float,
        val distanceHighM: Float
    )

    private val PLACEMENT_PROFILES = mapOf(
        "floor" to PlacementProfile("1.0–2.0 m", 150, 1.0f, 2.0f),
        "windowsill" to PlacementProfile("0.2–0.3 m", 300, 0.2f, 0.3f),
        "shelf" to PlacementProfile("0.2–0.5 m", 250, 0.2f, 0.5f),
        "hanging" to PlacementProfile("0.5–1.0 m", 200, 0.5f, 1.0f),
        "desk" to PlacementProfile("0.3–0.5 m", 250, 0.3f, 0.5f),
        "bookcase" to PlacementProfile("0.2–0.5 m", 250, 0.2f, 0.5f),
        "other" to PlacementProfile("0.3–0.5 m", 250, 0.3f, 0.5f)
    )

    private val DEFAULT_PROFILE = PlacementProfile("0.3–0.5 m", 250, 0.3f, 0.5f)

    private const val DEFAULT_RUNTIME_HOURS = 12
    private const val PPFD_TO_DLI_FACTOR = 3600.0 / 1_000_000.0

    private const val DEFAULT_BEAM_ANGLE = 60f
    private const val EFFICIENCY_LOW = 1.5f
    private const val EFFICIENCY_MID = 2.0f
    private const val EFFICIENCY_HIGH = 2.5f

    fun recommend(
        dliGap: Float,
        placement: String?,
        speciesLightCategory: String?
    ): Recommendation {
        val profile = PLACEMENT_PROFILES[placement] ?: DEFAULT_PROFILE

        val neededDli = dliGap.coerceAtLeast(0.5f)
        val ppfdNeeded = (neededDli / (DEFAULT_RUNTIME_HOURS * PPFD_TO_DLI_FACTOR)).toInt()

        val ppfdLow = (ppfdNeeded * 0.8).toInt().coerceAtLeast(30)
        val ppfdHigh = (ppfdNeeded * 1.3).toInt().coerceAtLeast(50)

        val lightType = when {
            speciesLightCategory == "low" || neededDli < 3f -> "LED panel (low output)"
            speciesLightCategory == "high" || neededDli > 8f -> "Full-spectrum LED bar"
            placement == "desk" -> "LED desk lamp with grow bulb"
            placement == "shelf" || placement == "bookcase" -> "LED strip or clip lamp"
            placement == "hanging" -> "Pendant grow light"
            else -> "Full-spectrum LED panel"
        }

        val wattageRange = estimateWattageRange(ppfdLow, ppfdHigh, profile)

        val purchaseTip = when {
            neededDli < 3f -> "A small LED bulb (E27 grow bulb) at close range is sufficient for low-light plants."
            neededDli > 8f -> "Look for a full-spectrum LED with listed PPFD values and high efficacy (2.0+ µmol/J)."
            else -> "Choose a full-spectrum LED rated for the PPFD range above at your mounting distance."
        }

        return Recommendation(
            dliGap = neededDli,
            recommendedPpfdRange = ppfdLow..ppfdHigh,
            distanceRange = profile.distanceLabel,
            runtimeHours = DEFAULT_RUNTIME_HOURS,
            lightTypeSuggestion = lightType,
            suggestedWattageRange = wattageRange,
            purchaseTip = purchaseTip
        )
    }

    /**
     * Detailed estimate using whatever values the user provides.
     * Fills in defaults for anything not supplied.
     *
     * "Help me buy" mode: wattage is null, we calculate it.
     * "Check my light" mode: wattage is provided, we calculate PPFD and runtime.
     */
    fun detailedEstimate(
        dliGap: Float,
        placement: String?,
        inputs: UserInputs,
        runtimeHours: Float = DEFAULT_RUNTIME_HOURS.toFloat()
    ): DetailedEstimate {
        val profile = PLACEMENT_PROFILES[placement] ?: DEFAULT_PROFILE
        val distance = inputs.distanceM
            ?: (profile.distanceLowM + profile.distanceHighM) / 2f
        val beamAngle = inputs.beamAngleDeg ?: DEFAULT_BEAM_ANGLE
        val efficiency = inputs.efficiencyUmolJ ?: EFFICIENCY_MID

        val coverageRadius = coverageRadius(distance, beamAngle)
        val coverageArea = (PI * coverageRadius * coverageRadius).toFloat()

        val neededDli = dliGap.coerceAtLeast(0f)

        if (inputs.wattage != null) {
            // "Check my light": user has a light, calculate what it delivers
            val totalUmolPerSec = inputs.wattage * efficiency
            val ppfd = if (coverageArea > 0) totalUmolPerSec / coverageArea else 0f
            val dliPerHour = (ppfd * PPFD_TO_DLI_FACTOR).toFloat()
            val hours = if (dliPerHour > 0 && neededDli > 0) neededDli / dliPerHour else 0f
            val deliveredDli = dliPerHour * runtimeHours

            val parts = mutableListOf<String>()
            if (inputs.distanceM != null) parts.add("distance")
            if (inputs.beamAngleDeg != null) parts.add("beam angle")
            if (inputs.efficiencyUmolJ != null) parts.add("efficiency")
            parts.add("wattage")
            val summary = "Using your ${parts.joinToString(", ")}; defaults for the rest"

            return DetailedEstimate(
                ppfdAtPlant = ppfd,
                coverageAreaM2 = coverageArea,
                coverageRadiusM = coverageRadius,
                wattageNeeded = inputs.wattage.toInt()..inputs.wattage.toInt(),
                runtimeHours = hours,
                dliDelivered = deliveredDli,
                dliGap = neededDli,
                inputSummary = summary
            )
        } else {
            // "Help me buy": calculate wattage needed
            val ppfdNeeded = if (runtimeHours > 0)
                (neededDli / (runtimeHours * PPFD_TO_DLI_FACTOR)).toFloat()
            else 0f

            val umolNeeded = ppfdNeeded * coverageArea
            val wattLow = (umolNeeded / EFFICIENCY_HIGH).toInt().coerceAtLeast(5)
            val wattHigh = (umolNeeded / EFFICIENCY_LOW).toInt().coerceAtLeast(10)
            val roundedLow = roundToIncrement(wattLow)
            val roundedHigh = roundToIncrement(wattHigh)

            val parts = mutableListOf<String>()
            if (inputs.distanceM != null) parts.add("distance")
            if (inputs.beamAngleDeg != null) parts.add("beam angle")
            if (inputs.efficiencyUmolJ != null) parts.add("efficiency")
            val summary = if (parts.isEmpty()) "Using defaults from placement"
            else "Using your ${parts.joinToString(", ")}; defaults for the rest"

            return DetailedEstimate(
                ppfdAtPlant = ppfdNeeded,
                coverageAreaM2 = coverageArea,
                coverageRadiusM = coverageRadius,
                wattageNeeded = roundedLow..roundedHigh,
                runtimeHours = runtimeHours,
                dliDelivered = neededDli,
                dliGap = neededDli,
                inputSummary = summary
            )
        }
    }

    private fun coverageRadius(distanceM: Float, beamAngleDeg: Float): Float {
        val halfAngleRad = Math.toRadians((beamAngleDeg / 2f).toDouble())
        return distanceM * tan(halfAngleRad).toFloat()
    }

    private fun estimateWattageRange(ppfdLow: Int, ppfdHigh: Int, profile: PlacementProfile): IntRange {
        val distMid = (profile.distanceLowM + profile.distanceHighM) / 2f
        val radius = coverageRadius(distMid, DEFAULT_BEAM_ANGLE)
        val area = (PI * radius * radius).toFloat()

        val umolLow = ppfdLow * area
        val umolHigh = ppfdHigh * area

        val wattLow = (umolLow / EFFICIENCY_HIGH).toInt().coerceAtLeast(5)
        val wattHigh = (umolHigh / EFFICIENCY_LOW).toInt().coerceAtLeast(10)

        return roundToIncrement(wattLow)..roundToIncrement(wattHigh)
    }

    private fun roundToIncrement(watts: Int): Int = when {
        watts <= 10 -> ((watts + 2) / 5) * 5
        watts <= 50 -> ((watts + 4) / 5) * 5
        else -> ((watts + 9) / 10) * 10
    }.coerceAtLeast(5)

    fun calculateRuntime(
        dliGap: Float,
        userPpfd: Float
    ): RuntimeCalculation? {
        if (userPpfd <= 0f || dliGap <= 0f) return null
        val dliPerHour = (userPpfd * PPFD_TO_DLI_FACTOR).toFloat()
        if (dliPerHour <= 0f) return null
        val hours = dliGap / dliPerHour
        return RuntimeCalculation(
            requiredHours = hours,
            supplementalDli = dliGap,
            totalDli = dliGap
        )
    }

    fun speciesLightCategory(minDli: Float?): String? = when {
        minDli == null -> null
        minDli < 4f -> "low"
        minDli <= 8f -> "medium"
        else -> "high"
    }
}
