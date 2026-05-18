package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.itsabugnotafeature.planttracker.data.entity.Species
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeciesDao {
    @Query("""
        SELECT * FROM species WHERE
            commonName LIKE '%' || :query || '%' OR
            scientificName LIKE '%' || :query || '%' OR
            familyCommonName LIKE '%' || :query || '%' OR
            family LIKE '%' || :query || '%' OR
            localNames LIKE '%' || :query || '%'
        ORDER BY
            CASE WHEN commonName LIKE :query || '%' THEN 0
                 WHEN scientificName LIKE :query || '%' THEN 1
                 ELSE 2 END,
            commonName ASC
    """)
    fun searchByCommonName(query: String): Flow<List<Species>>

    @Query("SELECT * FROM species WHERE scientificName = :name LIMIT 1")
    suspend fun getByScientificName(name: String): Species?

    @Query("SELECT * FROM species WHERE id = :id")
    suspend fun getById(id: Long): Species?

    @Query("SELECT * FROM species ORDER BY commonName ASC")
    fun getAll(): Flow<List<Species>>

    @Query("SELECT * FROM species WHERE toxicity IS NULL OR petToxicAnimals IS NULL ORDER BY id ASC")
    suspend fun getAllMissingToxicity(): List<Species>

    @Query("SELECT COUNT(*) FROM species")
    suspend fun count(): Int

    @Insert
    suspend fun insertSpecies(species: Species): Long

    @Update
    suspend fun updateSpecies(species: Species)

    @Query("UPDATE species SET careDataSkipped = 0 WHERE careDataSkipped = 1")
    suspend fun resetAllSkippedCareData()

    @Query("SELECT COUNT(*) FROM species WHERE careDataSkipped = 1")
    suspend fun countSkippedCareData(): Int

    @androidx.room.RewriteQueriesToDropUnusedColumns
    @Query("""
        SELECT s.*, COUNT(p.id) as plantCount,
               (SELECT pp.uri FROM plant_photos pp 
                INNER JOIN plants p2 ON pp.plantId = p2.id 
                WHERE p2.speciesId = s.id LIMIT 1) as firstPhotoUri
        FROM species s
        INNER JOIN plants p ON p.speciesId = s.id
        WHERE p.archivedAt IS NULL
        GROUP BY s.id
        ORDER BY s.commonName ASC
    """)
    fun getSpeciesWithPlantCounts(): Flow<List<SpeciesWithCount>>
}

data class SpeciesWithCount(
    val id: Long,
    val scientificName: String,
    val commonName: String,
    val toxicity: String?,
    val family: String?,
    val familyCommonName: String?,
    val category: String?,
    val ligneousType: String?,
    val duration: String?,
    val nativeRegion: String?,
    val flowerColor: String?,
    val foliageColor: String?,
    val leafRetention: Boolean?,
    val imageUrl: String?,
    val minLightLux: Int?,
    val maxLightLux: Int?,
    val minTempC: Float?,
    val maxTempC: Float?,
    val minHumidity: Int?,
    val maxHumidity: Int?,
    val minSoilMoisture: Int?,
    val maxSoilMoisture: Int?,
    val minDli: Float?,
    val maxDli: Float?,
    val minPh: Float?,
    val maxPh: Float?,
    val growthRate: String?,
    val maxHeightCm: Int?,
    val bloomMonths: String?,
    val lightLevel: Int?,
    val atmosphericHumidity: Int?,
    val careDataFetchedAt: Long?,
    val plantCount: Int,
    val firstPhotoUri: String?
)
