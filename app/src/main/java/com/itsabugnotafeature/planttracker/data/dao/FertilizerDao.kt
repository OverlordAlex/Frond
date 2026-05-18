package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.itsabugnotafeature.planttracker.data.entity.Fertilizer
import kotlinx.coroutines.flow.Flow

@Dao
interface FertilizerDao {
    @Query("SELECT * FROM fertilizers WHERE isArchived = 0 ORDER BY name ASC")
    fun getAll(): Flow<List<Fertilizer>>

    @Query("SELECT * FROM fertilizers ORDER BY name ASC")
    fun getAllIncludingArchived(): Flow<List<Fertilizer>>

    @Query("SELECT * FROM fertilizers WHERE isArchived = 0 ORDER BY name ASC")
    suspend fun getAllSnapshot(): List<Fertilizer>

    @Query("SELECT * FROM fertilizers ORDER BY name ASC")
    suspend fun getAllIncludingArchivedSnapshot(): List<Fertilizer>

    @Query("SELECT * FROM fertilizers WHERE id = :id")
    suspend fun getById(id: Long): Fertilizer?

    @Query("SELECT * FROM fertilizers WHERE isDefault = 1 AND isArchived = 0 LIMIT 1")
    suspend fun getDefault(): Fertilizer?

    @Insert
    suspend fun insert(fertilizer: Fertilizer): Long

    @Update
    suspend fun update(fertilizer: Fertilizer)

    @Delete
    suspend fun delete(fertilizer: Fertilizer)

    @Query("UPDATE fertilizers SET isDefault = 0")
    suspend fun clearDefault()

    @Query("SELECT COUNT(*) FROM watering_events WHERE fertilizerId = :fertilizerId")
    suspend fun countEventsUsing(fertilizerId: Long): Int
}
