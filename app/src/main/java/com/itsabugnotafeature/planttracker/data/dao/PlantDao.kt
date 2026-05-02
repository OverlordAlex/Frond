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

    @Insert
    suspend fun insertPhoto(photo: PlantPhoto): Long

    @Delete
    suspend fun deletePhoto(photo: PlantPhoto)

    @Query("SELECT * FROM locations ORDER BY room ASC, spot ASC")
    fun getAllLocations(): Flow<List<Location>>

    @Insert
    suspend fun insertLocation(location: Location): Long

    @Delete
    suspend fun deleteLocation(location: Location)
}
