package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "species")
data class Species(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scientificName: String,
    val commonName: String,
    val toxicity: String? = null,
    val localNames: Map<String, String> = emptyMap()
)
