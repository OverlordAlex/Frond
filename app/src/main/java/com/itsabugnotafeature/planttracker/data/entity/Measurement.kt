package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "measurements",
    foreignKeys = [
        ForeignKey(
            entity = Plant::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("measuredAt")]
)
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val measuredAt: Long = System.currentTimeMillis(),
    val soilMoisture: Float? = null,
    val light: Float? = null,
    val ph: Float? = null,
    val airTemperature: Float? = null,
    val soilTemperature: Float? = null,
    val humidity: Float? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isRawLightReading: Boolean = false
)
