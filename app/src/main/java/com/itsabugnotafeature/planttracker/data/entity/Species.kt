package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "species")
data class Species(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scientificName: String,
    val commonName: String,
    val toxicity: String? = null,
    val localNames: Map<String, String> = emptyMap(),

    // Classification
    val family: String? = null,
    val familyCommonName: String? = null,
    val category: String? = null,
    val ligneousType: String? = null,
    val duration: String? = null,

    // Origin & distribution
    val nativeRegion: String? = null,

    // Appearance
    val flowerColor: String? = null,
    val foliageColor: String? = null,
    val leafRetention: Boolean? = null,
    val imageUrl: String? = null,

    // Open Plantbook care data
    val minLightLux: Int? = null,
    val maxLightLux: Int? = null,
    val minTempC: Float? = null,
    val maxTempC: Float? = null,
    val minHumidity: Int? = null,
    val maxHumidity: Int? = null,
    val minSoilMoisture: Int? = null,
    val maxSoilMoisture: Int? = null,
    val minDli: Float? = null,
    val maxDli: Float? = null,

    // Trefle supplemental data
    val minPh: Float? = null,
    val maxPh: Float? = null,
    val growthRate: String? = null,
    val maxHeightCm: Int? = null,
    val bloomMonths: String? = null,
    val growthDescription: String? = null,

    // Normalized 0-10 scales (from Trefle)
    val lightLevel: Int? = null,
    val atmosphericHumidity: Int? = null,

    // Catalog care notes (from bundled houseplant database)
    val bloomingInfo: String? = null,
    val colorInfo: String? = null,
    val sizeInfo: String? = null,
    val sunlightNotes: String? = null,
    val wateringNotes: String? = null,
    val soilNotes: String? = null,
    val fertilizationNotes: String? = null,
    val pruningNotes: String? = null,
    val autoDescription: String? = null,

    // Pet toxicity (from PlantSmart)
    val petToxicAnimals: String? = null,
    val toxicitySeverity: String? = null,
    val toxicitySymptoms: String? = null,

    val careDataFetchedAt: Long? = null,
    val careDataSkipped: Boolean = false,
    val careAliasName: String? = null
)
