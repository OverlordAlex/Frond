package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "occupant_events",
    foreignKeys = [
        ForeignKey(
            entity = PlantOccupant::class,
            parentColumns = ["id"],
            childColumns = ["occupantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("occupantId")]
)
data class OccupantEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val occupantId: Long,
    val type: String,
    val timestamp: Long = System.currentTimeMillis(),
    val value: Float? = null,
    val notes: String? = null
) {
    companion object {
        const val TYPE_HEIGHT = "HEIGHT"
        const val TYPE_BUD_APPEARED = "BUD_APPEARED"
        const val TYPE_BLOOMED = "BLOOMED"
        const val TYPE_FLOWER_ENDED = "FLOWER_ENDED"
        const val TYPE_NOTE = "NOTE"

        val FLOWERING_TYPES = setOf(TYPE_BUD_APPEARED, TYPE_BLOOMED, TYPE_FLOWER_ENDED)
    }
}
