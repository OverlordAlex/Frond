package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Embedded
import androidx.room.Relation

data class OccupantWithDetails(
    @Embedded val occupant: PlantOccupant,
    @Relation(parentColumn = "speciesId", entityColumn = "id")
    val species: Species,
    @Relation(parentColumn = "id", entityColumn = "occupantId")
    val photos: List<PlantPhoto>,
    @Relation(parentColumn = "id", entityColumn = "occupantId")
    val events: List<OccupantEvent>
)
