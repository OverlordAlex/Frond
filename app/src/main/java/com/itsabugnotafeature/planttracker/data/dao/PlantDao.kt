package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.itsabugnotafeature.planttracker.data.entity.Location
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import kotlinx.coroutines.flow.Flow

@Dao
interface PlantDao {
    @Transaction
    @Query("SELECT * FROM plants WHERE archivedAt IS NULL ORDER BY createdAt DESC")
    fun getActivePlantsWithPhotos(): Flow<List<PlantWithPhotos>>

    @Transaction
    @Query("SELECT * FROM plants WHERE archivedAt IS NOT NULL ORDER BY archivedAt DESC")
    fun getArchivedPlantsWithPhotos(): Flow<List<PlantWithPhotos>>

    @Transaction
    @Query("SELECT * FROM plants WHERE id = :plantId")
    fun getPlantWithPhotos(plantId: Long): Flow<PlantWithPhotos?>

    @Insert
    suspend fun insertPlant(plant: Plant): Long

    @Update
    suspend fun updatePlant(plant: Plant)

    @Query("UPDATE plants SET lastWateredAt = :timestamp, updatedAt = :timestamp WHERE id = :plantId")
    suspend fun markWatered(plantId: Long, timestamp: Long)

    @Query("UPDATE plants SET lastWateredAt = :timestamp, updatedAt = :now WHERE id = :plantId")
    suspend fun setLastWatered(plantId: Long, timestamp: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE plants SET lastFertilizedAt = :timestamp, updatedAt = :timestamp WHERE id = :plantId")
    suspend fun markFertilized(plantId: Long, timestamp: Long)

    @Query("UPDATE plants SET lastFertilizedAt = :timestamp, updatedAt = :now WHERE id = :plantId")
    suspend fun setLastFertilized(plantId: Long, timestamp: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE plants SET archivedAt = :archivedAt, archiveReason = :reason, archiveCause = :cause, updatedAt = :archivedAt WHERE id = :plantId")
    suspend fun archivePlant(plantId: Long, archivedAt: Long, reason: String, cause: String?)

    @Query("UPDATE plants SET archivedAt = NULL, archiveReason = NULL, archiveCause = NULL, updatedAt = :timestamp WHERE id = :plantId")
    suspend fun unarchivePlant(plantId: Long, timestamp: Long)

    @Query("UPDATE plants SET updatedAt = :now WHERE id = :plantId")
    suspend fun touchUpdatedAt(plantId: Long, now: Long = System.currentTimeMillis())

    @Insert
    suspend fun insertPhoto(photo: PlantPhoto): Long

    @Delete
    suspend fun deletePhoto(photo: PlantPhoto)

    @Query("SELECT * FROM locations ORDER BY room ASC, spot ASC")
    fun getAllLocations(): Flow<List<Location>>

    @Query("SELECT * FROM locations ORDER BY room ASC, spot ASC")
    suspend fun getAllLocationsSnapshot(): List<Location>

    @Insert
    suspend fun insertLocation(location: Location): Long

    @androidx.room.Update
    suspend fun updateLocation(location: Location)

    @Query("SELECT DISTINCT soilType FROM plants WHERE soilType IS NOT NULL ORDER BY soilType ASC")
    suspend fun getDistinctSoilTypes(): List<String>

    @Query("SELECT DISTINCT outerPotDescription FROM plants WHERE outerPotDescription IS NOT NULL ORDER BY outerPotDescription ASC")
    suspend fun getDistinctOuterPotDescriptions(): List<String>

    @Query("SELECT * FROM plants WHERE soilType IS NOT NULL")
    suspend fun getPlantsWithSoilType(): List<Plant>

    @Query("SELECT * FROM plants WHERE outerPotDescription IS NOT NULL")
    suspend fun getPlantsWithOuterPot(): List<Plant>

    @Query("SELECT DISTINCT potGroupId FROM plants WHERE potGroupId IS NOT NULL ORDER BY potGroupId ASC")
    suspend fun getDistinctPotGroupIds(): List<String>

    @Query("SELECT * FROM plants WHERE potGroupId = :groupId LIMIT 1")
    suspend fun getFirstPlantByPotGroup(groupId: String): Plant?

    @Query("SELECT DISTINCT potName FROM plants WHERE potName IS NOT NULL ORDER BY potName ASC")
    suspend fun getDistinctPotNames(): List<String>

    @Query("SELECT * FROM plants WHERE potName = :potName LIMIT 1")
    suspend fun getFirstPlantByPotName(potName: String): Plant?

    @Query("SELECT * FROM plants WHERE id = :plantId")
    suspend fun getPlantById(plantId: Long): Plant?

    @Query("UPDATE locations SET lastRoomMeasuredAt = :timestamp WHERE id = :locationId")
    suspend fun updateLastRoomMeasuredAt(locationId: Long, timestamp: Long)

    @Query("UPDATE locations SET lastRoomMeasuredAt = :timestamp WHERE room = :room")
    suspend fun updateLastRoomMeasuredAtByRoom(room: String, timestamp: Long)
}
