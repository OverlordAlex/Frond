package com.itsabugnotafeature.planttracker.data.api

import android.util.Log
import com.itsabugnotafeature.planttracker.data.entity.Species

private const val TAG = "CareDataService"

class RateLimitException(message: String) : Exception(message)

/** Strips cultivar ('Vittatum'), variety (var. xxx), and subspecies (subsp. xxx) from a scientific name. */
fun stripVariety(name: String): String? {
    val base = name
        .replace(Regex("\\s*'[^']*'"), "")       // 'Vittatum'
        .replace(Regex("\\s*\"[^\"]*\""), "")     // "Vittatum"
        .replace(Regex("\\s+(var|subsp|ssp|f)\\..*", RegexOption.IGNORE_CASE), "")
        .trim()
    return base.takeIf { it != name.trim() && it.contains(' ') }
}

class CareDataService(
    private val plantbook: PlantbookApiClient?,
    private val trefle: TrefleApiClient?
) {
    suspend fun fetchAndMerge(species: Species): Species {
        var updated = species
        val lookupName = species.careAliasName ?: species.scientificName
        val baseName = stripVariety(lookupName)

        if (plantbook != null) {
            try {
                val pb = plantbook.getCareData(lookupName)
                    ?: baseName?.let { plantbook.getCareData(it) }
                if (pb != null) {
                    Log.d(TAG, "Plantbook returned data for '$lookupName'")
                    updated = updated.copy(
                        minLightLux = pb.minLightLux ?: updated.minLightLux,
                        maxLightLux = pb.maxLightLux ?: updated.maxLightLux,
                        minDli = pb.minDli ?: updated.minDli,
                        maxDli = pb.maxDli ?: updated.maxDli,
                        minTempC = pb.minTempC ?: updated.minTempC,
                        maxTempC = pb.maxTempC ?: updated.maxTempC,
                        minHumidity = pb.minHumidity ?: updated.minHumidity,
                        maxHumidity = pb.maxHumidity ?: updated.maxHumidity,
                        minSoilMoisture = pb.minSoilMoisture ?: updated.minSoilMoisture,
                        maxSoilMoisture = pb.maxSoilMoisture ?: updated.maxSoilMoisture,
                        category = pb.category ?: updated.category,
                        imageUrl = pb.imageUrl ?: updated.imageUrl,
                        nativeRegion = updated.nativeRegion ?: pb.origin
                    )
                }
            } catch (e: RateLimitException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Plantbook fetch failed for '$lookupName': ${e.message}")
            }
        }

        if (trefle != null) {
            try {
                val tr = trefle.getCareData(lookupName)
                    ?: baseName?.let { trefle.getCareData(it) }
                if (tr != null) {
                    Log.d(TAG, "Trefle returned data for '$lookupName'")
                    val mappedToxicity = when (tr.toxicity?.lowercase()) {
                        "none" -> "NON_TOXIC"
                        "low" -> "DO_NOT_INGEST"
                        "medium", "high" -> "TOXIC"
                        else -> null
                    }
                    updated = updated.copy(
                        minPh = tr.minPh ?: updated.minPh,
                        maxPh = tr.maxPh ?: updated.maxPh,
                        growthRate = tr.growthRate ?: updated.growthRate,
                        maxHeightCm = tr.maxHeightCm ?: updated.maxHeightCm,
                        bloomMonths = tr.bloomMonths ?: updated.bloomMonths,
                        growthDescription = tr.growthDescription ?: updated.growthDescription,
                        family = tr.family ?: updated.family,
                        familyCommonName = tr.familyCommonName ?: updated.familyCommonName,
                        duration = tr.duration ?: updated.duration,
                        nativeRegion = updated.nativeRegion ?: tr.nativeRegion,
                        flowerColor = tr.flowerColor ?: updated.flowerColor,
                        foliageColor = tr.foliageColor ?: updated.foliageColor,
                        leafRetention = tr.leafRetention ?: updated.leafRetention,
                        ligneousType = tr.ligneousType ?: updated.ligneousType,
                        lightLevel = tr.lightLevel ?: updated.lightLevel,
                        atmosphericHumidity = tr.atmosphericHumidity ?: updated.atmosphericHumidity,
                        imageUrl = updated.imageUrl ?: tr.imageUrl,
                        toxicity = updated.toxicity ?: mappedToxicity
                    )
                }
            } catch (e: RateLimitException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Trefle fetch failed for '$lookupName': ${e.message}")
            }
        }

        updated = updated.copy(careDataFetchedAt = System.currentTimeMillis())
        return updated
    }

    companion object {
        fun prefillFromCatalog(species: Species, entry: CatalogEntry, generalToxicity: String? = null): Species {
            val thumbUri = entry.thumbFile?.let { "file:///android_asset/thumbs/$it" }
            val parts = entry.category.split(",")
            return species.copy(
                family = species.family ?: parts.firstOrNull()?.trim(),
                familyCommonName = species.familyCommonName ?: parts.getOrNull(1)?.trim(),
                nativeRegion = species.nativeRegion ?: entry.origin.ifBlank { null },
                flowerColor = species.flowerColor ?: entry.color?.let { c ->
                    c.replace(Regex("(?i)flower color\\s*"), "")
                        .replace(Regex("(?i)leaf color\\s*"), "").trim().ifBlank { null }
                },
                imageUrl = species.imageUrl ?: thumbUri,
                minLightLux = species.minLightLux ?: entry.minLight,
                maxLightLux = species.maxLightLux ?: entry.maxLight,
                minTempC = species.minTempC ?: entry.minTemp?.toFloat(),
                maxTempC = species.maxTempC ?: entry.maxTemp?.toFloat(),
                minHumidity = species.minHumidity ?: entry.minHumid,
                maxHumidity = species.maxHumidity ?: entry.maxHumid,
                minSoilMoisture = species.minSoilMoisture ?: entry.minSoilMoist,
                maxSoilMoisture = species.maxSoilMoisture ?: entry.maxSoilMoist,
                bloomingInfo = species.bloomingInfo ?: entry.blooming,
                colorInfo = species.colorInfo ?: entry.color,
                sizeInfo = species.sizeInfo ?: entry.size,
                sunlightNotes = species.sunlightNotes ?: entry.sunlight,
                wateringNotes = species.wateringNotes ?: entry.watering,
                soilNotes = species.soilNotes ?: entry.soil,
                fertilizationNotes = species.fertilizationNotes ?: entry.fertilization,
                pruningNotes = species.pruningNotes ?: entry.pruning,
                autoDescription = species.autoDescription ?: buildDescription(entry),
                toxicity = species.toxicity ?: generalToxicity,
                petToxicAnimals = species.petToxicAnimals ?: entry.toxicAnimals.takeIf { it.isNotEmpty() }?.joinToString(","),
                toxicitySeverity = species.toxicitySeverity ?: entry.toxicitySeverity,
                toxicitySymptoms = species.toxicitySymptoms ?: entry.toxicitySymptoms.takeIf { it.isNotEmpty() }?.joinToString(",")
            )
        }

        fun buildDescription(entry: CatalogEntry): String? {
            val parts = mutableListOf<String>()

            entry.color?.let { c ->
                val cleaned = c.trim().replaceFirstChar { it.uppercase() }
                if (cleaned.isNotBlank()) parts.add("$cleaned.")
            }

            entry.blooming?.let { b ->
                val cleaned = b.trim().replaceFirstChar { it.uppercase() }
                if (cleaned.isNotBlank()) parts.add(cleaned.removeSuffix(".") + ".")
            }

            entry.size?.let { s ->
                val cleaned = s.trim().replaceFirstChar { it.uppercase() }
                if (cleaned.isNotBlank()) parts.add(cleaned.removeSuffix(".") + ".")
            }

            entry.sunlight?.let { s ->
                val cleaned = s.trim().replaceFirstChar { it.uppercase() }
                if (cleaned.isNotBlank()) parts.add(cleaned.removeSuffix(".") + ".")
            }

            entry.watering?.let { w ->
                val cleaned = w.trim().replaceFirstChar { it.uppercase() }
                if (cleaned.isNotBlank()) parts.add(cleaned.removeSuffix(".") + ".")
            }

            return parts.joinToString(" ").ifBlank { null }
        }
    }
}
