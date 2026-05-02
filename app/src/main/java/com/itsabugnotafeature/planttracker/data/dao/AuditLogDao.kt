package com.itsabugnotafeature.planttracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import kotlinx.coroutines.flow.Flow

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_log WHERE plantId = :plantId ORDER BY timestamp DESC")
    fun getAuditLogForPlant(plantId: Long): Flow<List<AuditLog>>

    @Insert
    suspend fun insertAuditLog(auditLog: AuditLog)

    @Query("SELECT * FROM audit_log ORDER BY timestamp DESC")
    fun getAllAuditLogs(): Flow<List<AuditLog>>
}
