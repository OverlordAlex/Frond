package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audit_log")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long? = null,
    val action: String,
    val details: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
