package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.itsabugnotafeature.planttracker.data.entity.AiDiagnosisLog
import kotlinx.coroutines.flow.Flow

@Dao
interface AiDiagnosisLogDao {
    @Insert
    suspend fun insert(log: AiDiagnosisLog): Long

    @Query("SELECT * FROM ai_diagnosis_logs WHERE plantId = :plantId ORDER BY createdAt DESC")
    fun getLogsForPlant(plantId: Long): Flow<List<AiDiagnosisLog>>

    @Query("SELECT * FROM ai_diagnosis_logs WHERE plantId = :plantId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestForPlant(plantId: Long): AiDiagnosisLog?

    @Query("SELECT * FROM ai_diagnosis_logs ORDER BY createdAt DESC")
    fun getAll(): Flow<List<AiDiagnosisLog>>
}
