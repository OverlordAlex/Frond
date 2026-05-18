package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "watering_events",
    foreignKeys = [
        ForeignKey(
            entity = Plant::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("fertilizerId"), Index("type")]
)
data class WateringEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val type: String,
    val timestamp: Long = System.currentTimeMillis(),
    val fertilizerId: Long? = null
) {
    companion object {
        const val TYPE_WATERED = "WATERED"
        const val TYPE_FERTILIZED = "FERTILIZED"
        const val TYPE_REPOTTED = "REPOTTED"
    }
}
