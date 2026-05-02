package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.itsabugnotafeature.planttracker.data.entity.Species
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeciesDao {
    @Query("SELECT * FROM species WHERE commonName LIKE '%' || :query || '%' ORDER BY commonName ASC")
    fun searchByCommonName(query: String): Flow<List<Species>>

    @Query("SELECT * FROM species WHERE scientificName = :name LIMIT 1")
    suspend fun getByScientificName(name: String): Species?

    @Query("SELECT * FROM species WHERE id = :id")
    suspend fun getById(id: Long): Species?

    @Query("SELECT * FROM species ORDER BY commonName ASC")
    fun getAll(): Flow<List<Species>>

    @Query("SELECT COUNT(*) FROM species")
    suspend fun count(): Int

    @Insert
    suspend fun insertSpecies(species: Species): Long

    @Update
    suspend fun updateSpecies(species: Species)
}
