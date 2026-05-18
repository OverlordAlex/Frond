package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements WHERE plantId = :plantId ORDER BY measuredAt DESC")
    fun getMeasurementsForPlant(plantId: Long): Flow<List<Measurement>>

    @Insert
    suspend fun insertMeasurement(measurement: Measurement): Long

    @Query("SELECT * FROM measurements WHERE plantId = :plantId AND measuredAt >= :since ORDER BY measuredAt DESC")
    suspend fun getRecentMeasurements(plantId: Long, since: Long): List<Measurement>

    @Delete
    suspend fun deleteMeasurement(measurement: Measurement)

    @androidx.room.Update
    suspend fun updateMeasurement(measurement: Measurement)

    @Query("SELECT * FROM measurements WHERE id = :id")
    suspend fun getMeasurementById(id: Long): Measurement?

    @Query("SELECT * FROM measurements WHERE plantId IN (SELECT id FROM plants WHERE archivedAt IS NULL) ORDER BY measuredAt DESC")
    suspend fun getAllActivePlantMeasurements(): List<Measurement>

    @Query("SELECT * FROM measurements WHERE plantId = :plantId AND measuredAt >= :dayStart AND measuredAt < :dayEnd ORDER BY measuredAt DESC LIMIT 1")
    suspend fun getLatestMeasurementForDay(plantId: Long, dayStart: Long, dayEnd: Long): Measurement?

    @Query("SELECT * FROM measurements WHERE plantId = :plantId ORDER BY measuredAt DESC LIMIT 1")
    suspend fun getLatestMeasurementForPlant(plantId: Long): Measurement?
}
