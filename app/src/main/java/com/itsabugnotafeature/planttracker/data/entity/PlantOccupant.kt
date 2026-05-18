package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plant_occupants",
    foreignKeys = [
        ForeignKey(
            entity = Plant::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Species::class,
            parentColumns = ["id"],
            childColumns = ["speciesId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("speciesId")]
)
data class PlantOccupant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val speciesId: Long,
    val acquiredAt: Long? = null,
    val archivedAt: Long? = null,
    val archiveReason: String? = null,
    val archiveCause: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
