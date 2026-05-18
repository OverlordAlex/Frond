package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plants",
    foreignKeys = [
        ForeignKey(
            entity = Species::class,
            parentColumns = ["id"],
            childColumns = ["speciesId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Location::class,
            parentColumns = ["id"],
            childColumns = ["locationId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("speciesId"), Index("locationId")]
)
data class Plant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val speciesId: Long,
    val locationId: Long? = null,
    val soilType: String? = null,
    val potDiameterCm: Float? = null,
    val potDepthCm: Float? = null,
    val outerPotDescription: String? = null,
    val lastRepottedAt: Long? = null,
    val notes: String? = null,
    val lastWateredAt: Long? = null,
    val lastFertilizedAt: Long? = null,
    val archivedAt: Long? = null,
    val archiveReason: String? = null,
    val archiveCause: String? = null,
    val acquiredAt: Long? = null,
    val potGroupId: String? = null,
    val potName: String? = null,
    val placement: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
