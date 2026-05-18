package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface WateringEventDao {
    @Query("SELECT * FROM watering_events WHERE plantId = :plantId ORDER BY timestamp DESC")
    fun getEventsForPlant(plantId: Long): Flow<List<WateringEvent>>

    @Insert
    suspend fun insertEvent(event: WateringEvent): Long

    @Delete
    suspend fun deleteEvent(event: WateringEvent)

    @Query("SELECT timestamp FROM watering_events WHERE plantId = :plantId AND type = :type ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestTimestamp(plantId: Long, type: String): Long?

    @Query("SELECT timestamp FROM watering_events WHERE plantId = :plantId AND type = 'WATERED' ORDER BY timestamp ASC")
    suspend fun getWateringTimestamps(plantId: Long): List<Long>

    @Query("SELECT * FROM watering_events WHERE plantId = :plantId AND timestamp >= :since ORDER BY timestamp DESC")
    suspend fun getRecentEvents(plantId: Long, since: Long): List<WateringEvent>

    @Query("SELECT * FROM watering_events WHERE type = 'WATERED' AND plantId IN (SELECT id FROM plants WHERE archivedAt IS NULL) ORDER BY timestamp ASC")
    suspend fun getAllActiveWateringEvents(): List<WateringEvent>

    @Query("SELECT COUNT(*) FROM watering_events WHERE plantId = :plantId AND type = :type AND timestamp >= :dayStart AND timestamp < :dayEnd")
    suspend fun countEventsForDay(plantId: Long, type: String, dayStart: Long, dayEnd: Long): Int

    @Query("UPDATE watering_events SET fertilizerId = :fertilizerId WHERE id = :eventId")
    suspend fun updateFertilizer(eventId: Long, fertilizerId: Long)

    @Query("UPDATE watering_events SET fertilizerId = :fertilizerId WHERE type = 'FERTILIZED' AND fertilizerId IS NULL")
    suspend fun applyFertilizerToUnassigned(fertilizerId: Long)

    @Query("SELECT * FROM watering_events WHERE type = 'FERTILIZED' AND plantId IN (SELECT id FROM plants WHERE archivedAt IS NULL) ORDER BY timestamp ASC")
    suspend fun getAllActiveFertilizationEvents(): List<WateringEvent>
}
