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
}
