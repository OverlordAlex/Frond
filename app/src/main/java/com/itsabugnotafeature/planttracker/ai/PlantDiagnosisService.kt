package com.itsabugnotafeature.planttracker.ai

import android.graphics.Bitmap
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.entity.Species
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DiagnosisResult(
    val summary: String,
    val diagnosis: String,
    val pass2Prompt: String,
    val hadImage: Boolean
)

object PlantDiagnosisService {

    private val dateFormat = SimpleDateFormat("MMM d", Locale.US)

    fun buildPass1Prompt(
        plantWithPhotos: PlantWithPhotos,
        recentMeasurements: List<Measurement>,
        recentWateringEvents: List<WateringEvent>,
        nextWateringEstimate: Long?,
        locationName: String?
    ): String {
        val plant = plantWithPhotos.plant
        val species = plantWithPhotos.species
        val now = System.currentTimeMillis()

        return buildString {
            appendLine("Summarize the current health status of this plant based on the following data. Be concise.")
            appendLine()
            appendLine("Species: ${species.scientificName} (${species.commonName})")
            locationName?.let { appendLine("Location: $it") }
            plant.soilType?.let { appendLine("Soil type: $it") }

            appendCareRanges(species)

            appendLine()
            appendLine("--- Current State ---")
            plant.lastWateredAt?.let {
                val days = TimeUnit.MILLISECONDS.toDays(now - it)
                appendLine("Last watered: ${dateFormat.format(Date(it))} ($days days ago)")
            } ?: appendLine("Last watered: never recorded")

            plant.lastFertilizedAt?.let {
                val days = TimeUnit.MILLISECONDS.toDays(now - it)
                appendLine("Last fertilized: ${dateFormat.format(Date(it))} ($days days ago)")
            }

            nextWateringEstimate?.let {
                val daysUntil = TimeUnit.MILLISECONDS.toDays(it - now)
                if (daysUntil < 0) {
                    appendLine("Watering: OVERDUE by ${-daysUntil} days")
                } else {
                    appendLine("Next watering expected in $daysUntil days")
                }
            }

            if (recentMeasurements.isNotEmpty()) {
                appendLine()
                appendLine("--- Recent Measurements (last 7 days) ---")
                recentMeasurements.forEach { m ->
                    val parts = mutableListOf<String>()
                    m.soilMoisture?.let { parts.add("moisture=$it") }
                    m.light?.let { parts.add("light=$it") }
                    m.ph?.let { parts.add("pH=$it") }
                    m.airTemperature?.let { parts.add("airTemp=${it}°C") }
                    m.soilTemperature?.let { parts.add("soilTemp=${it}°C") }
                    if (parts.isNotEmpty()) {
                        appendLine("${dateFormat.format(Date(m.measuredAt))}: ${parts.joinToString(", ")}")
                    }
                    m.notes?.let { appendLine("  Note: $it") }
                }
            }

            if (recentWateringEvents.isNotEmpty()) {
                appendLine()
                appendLine("--- Recent Watering Events (last 7 days) ---")
                recentWateringEvents.forEach { e ->
                    appendLine("${dateFormat.format(Date(e.timestamp))}: ${e.type}")
                }
            }
        }
    }

    fun buildPass2Prompt(
        species: Species,
        summary: String,
        hasImage: Boolean
    ): String {
        return buildString {
            append("Based on this status summary for a ${species.scientificName} (${species.commonName}), ")
            appendLine("identify any potential health concerns and suggest specific actions the owner should take.")
            appendLine()
            if (hasImage) {
                appendLine("An image of the plant is attached. Look for visible signs of stress: discoloration, wilting, spots, pests, leggy growth, or root issues.")
                appendLine()
            }
            appendLine("Consider whether watering schedule, light, soil moisture, or pH may be off from recommended ranges.")
            appendCareRanges(species)
            appendLine()
            appendLine("--- Plant Status Summary ---")
            appendLine(summary)
            appendLine()
            appendLine("Provide your response as:")
            appendLine("1. Overall assessment (1 sentence)")
            appendLine("2. Potential concerns (bullet points)")
            appendLine("3. Recommended actions (bullet points)")
        }
    }

    suspend fun runDiagnosis(
        plantWithPhotos: PlantWithPhotos,
        recentMeasurements: List<Measurement>,
        recentWateringEvents: List<WateringEvent>,
        nextWateringEstimate: Long?,
        locationName: String?,
        photo: Bitmap? = null
    ): DiagnosisResult? {
        val pass1Prompt = buildPass1Prompt(
            plantWithPhotos, recentMeasurements, recentWateringEvents,
            nextWateringEstimate, locationName
        )

        val summary = GeminiNanoHelper.generateText(pass1Prompt) ?: return null

        val hasImage = photo != null
        val pass2Prompt = buildPass2Prompt(plantWithPhotos.species, summary, hasImage)

        val diagnosis = if (photo != null) {
            GeminiNanoHelper.generateWithImage(pass2Prompt, photo)
        } else {
            GeminiNanoHelper.generateText(pass2Prompt)
        } ?: return null

        return DiagnosisResult(
            summary = summary,
            diagnosis = diagnosis,
            pass2Prompt = pass2Prompt,
            hadImage = hasImage
        )
    }

    private fun StringBuilder.appendCareRanges(species: Species) {
        val hasAny = species.minLightLux != null || species.minTempC != null ||
            species.minSoilMoisture != null || species.minPh != null
        if (!hasAny) return

        appendLine()
        appendLine("--- Recommended Care Ranges ---")
        if (species.minLightLux != null || species.maxLightLux != null) {
            appendLine("Light: ${species.minLightLux ?: "?"}-${species.maxLightLux ?: "?"} lux")
        }
        if (species.minTempC != null || species.maxTempC != null) {
            appendLine("Temperature: ${species.minTempC ?: "?"}–${species.maxTempC ?: "?"}°C")
        }
        if (species.minHumidity != null || species.maxHumidity != null) {
            appendLine("Humidity: ${species.minHumidity ?: "?"}–${species.maxHumidity ?: "?"}%")
        }
        if (species.minSoilMoisture != null || species.maxSoilMoisture != null) {
            appendLine("Soil moisture: ${species.minSoilMoisture ?: "?"}–${species.maxSoilMoisture ?: "?"}%")
        }
        if (species.minPh != null || species.maxPh != null) {
            appendLine("pH: ${species.minPh ?: "?"}–${species.maxPh ?: "?"}")
        }
    }
}
