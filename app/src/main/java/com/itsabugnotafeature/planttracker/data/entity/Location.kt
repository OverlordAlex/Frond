package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "locations")
data class Location(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val room: String,
    val spot: String? = null
) {
    val displayName: String get() = if (spot.isNullOrBlank()) room else "$room · $spot"
}
