package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.itsabugnotafeature.planttracker.data.entity.OccupantEvent
import com.itsabugnotafeature.planttracker.data.entity.OccupantWithDetails
import com.itsabugnotafeature.planttracker.data.entity.PlantOccupant
import kotlinx.coroutines.flow.Flow

@Dao
interface OccupantDao {
    @Insert
    suspend fun insertOccupant(occupant: PlantOccupant): Long

    @Update
    suspend fun updateOccupant(occupant: PlantOccupant)

    @Delete
    suspend fun deleteOccupant(occupant: PlantOccupant)

    @Query("SELECT * FROM plant_occupants WHERE plantId = :plantId ORDER BY createdAt ASC")
    suspend fun getOccupantsForPlant(plantId: Long): List<PlantOccupant>

    @Query("SELECT * FROM plant_occupants WHERE id = :occupantId")
    suspend fun getOccupantById(occupantId: Long): PlantOccupant?

    @Query("SELECT * FROM plant_occupants WHERE plantId = :plantId AND archivedAt IS NULL ORDER BY createdAt ASC LIMIT 1")
    suspend fun getFirstActiveOccupant(plantId: Long): PlantOccupant?

    @Transaction
    @Query("SELECT * FROM plant_occupants WHERE plantId = :plantId ORDER BY createdAt ASC")
    suspend fun getOccupantsWithDetails(plantId: Long): List<OccupantWithDetails>

    @Transaction
    @Query("SELECT * FROM plant_occupants WHERE id = :occupantId")
    suspend fun getOccupantWithDetails(occupantId: Long): OccupantWithDetails?

    @Insert
    suspend fun insertEvent(event: OccupantEvent): Long

    @Delete
    suspend fun deleteEvent(event: OccupantEvent)

    @Query("SELECT * FROM occupant_events WHERE occupantId = :occupantId ORDER BY timestamp DESC")
    suspend fun getEventsForOccupant(occupantId: Long): List<OccupantEvent>

    @Query("SELECT * FROM occupant_events WHERE occupantId = :occupantId AND type IN ('BUD_APPEARED', 'BLOOMED', 'FLOWER_ENDED') ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestFloweringEvent(occupantId: Long): OccupantEvent?

    @Query("SELECT * FROM occupant_events WHERE occupantId = :occupantId AND type IN ('BUD_APPEARED', 'BLOOMED', 'FLOWER_ENDED') AND ABS(timestamp - :timestamp) < 2000 LIMIT 1")
    suspend fun getFloweringEventNearTimestamp(occupantId: Long, timestamp: Long): OccupantEvent?

    @Query("SELECT * FROM occupant_events WHERE occupantId = :occupantId AND type = 'HEIGHT' ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestHeight(occupantId: Long): OccupantEvent?

    @Query("SELECT * FROM occupant_events WHERE occupantId = :occupantId AND type = 'HEIGHT' ORDER BY timestamp ASC")
    suspend fun getHeightHistory(occupantId: Long): List<OccupantEvent>

    @Query("SELECT COUNT(*) FROM plant_occupants WHERE plantId = :plantId")
    suspend fun getOccupantCount(plantId: Long): Int

    @Query("SELECT po.id FROM plant_occupants po WHERE po.plantId = :plantId ORDER BY (CASE WHEN po.archivedAt IS NULL THEN 0 ELSE 1 END) ASC, po.createdAt ASC LIMIT 1")
    suspend fun getFirstOccupantId(plantId: Long): Long?

    @Query("SELECT oe.* FROM occupant_events oe INNER JOIN plant_occupants po ON oe.occupantId = po.id WHERE po.plantId = :plantId AND oe.type IN ('BUD_APPEARED', 'BLOOMED', 'FLOWER_ENDED') ORDER BY oe.timestamp DESC")
    fun getFloweringEventsForPlant(plantId: Long): Flow<List<OccupantEvent>>

    @Query("SELECT s.commonName FROM plant_occupants po INNER JOIN species s ON po.speciesId = s.id WHERE po.plantId = :plantId AND po.archivedAt IS NULL ORDER BY po.createdAt ASC")
    suspend fun getOccupantCommonNames(plantId: Long): List<String>

    @Query("""
        SELECT oe.* FROM occupant_events oe
        INNER JOIN plant_occupants po ON oe.occupantId = po.id
        INNER JOIN plants p ON po.plantId = p.id
        WHERE p.archivedAt IS NULL AND oe.type = 'HEIGHT'
        ORDER BY oe.timestamp ASC
    """)
    suspend fun getAllActiveHeightEvents(): List<OccupantEvent>

    @Query("""
        SELECT oe.* FROM occupant_events oe
        INNER JOIN plant_occupants po ON oe.occupantId = po.id
        INNER JOIN plants p ON po.plantId = p.id
        WHERE p.archivedAt IS NULL AND oe.type IN ('BUD_APPEARED', 'BLOOMED', 'FLOWER_ENDED')
        ORDER BY oe.timestamp ASC
    """)
    suspend fun getAllActiveFloweringEvents(): List<OccupantEvent>

    @Query("""
        SELECT po.* FROM plant_occupants po
        INNER JOIN plants p ON po.plantId = p.id
        WHERE p.archivedAt IS NULL
    """)
    suspend fun getAllActiveOccupants(): List<PlantOccupant>
}
