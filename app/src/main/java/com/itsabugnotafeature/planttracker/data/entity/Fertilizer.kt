package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fertilizers")
data class Fertilizer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nitrogen: Float,
    val phosphorus: Float,
    val potassium: Float,
    val extras: Map<String, Float>? = null,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false
) {
    val displayName: String
        get() {
            fun fmt(v: Float) = if (v % 1 == 0f) v.toInt().toString() else "%.1f".format(v)
            return "$name (${fmt(nitrogen)}·${fmt(phosphorus)}·${fmt(potassium)})"
        }
}
