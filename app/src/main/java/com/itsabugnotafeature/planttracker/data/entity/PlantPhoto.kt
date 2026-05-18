package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plant_photos",
    foreignKeys = [
        ForeignKey(
            entity = Plant::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("occupantId")]
)
data class PlantPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val occupantId: Long? = null,
    val uri: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val takenAt: Long? = null
)
