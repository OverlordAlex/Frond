package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "locations",
    indices = [Index("room")]
)
data class Location(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val room: String,
    val spot: String? = null,
    val isOutdoors: Boolean = false,
    val sunExposure: String? = null,
    val windowDirection: String? = null,
    val lastRoomMeasuredAt: Long? = null
) {
    val displayName: String get() = if (spot.isNullOrBlank()) room else "$room · $spot"
}
