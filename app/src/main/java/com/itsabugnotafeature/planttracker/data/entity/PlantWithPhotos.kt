package com.itsabugnotafeature.planttracker.data.entity

import androidx.room.Embedded
import androidx.room.Relation

data class PlantWithPhotos(
    @Embedded val plant: Plant,
    @Relation(parentColumn = "speciesId", entityColumn = "id")
    val species: Species,
    @Relation(parentColumn = "id", entityColumn = "plantId")
    val photos: List<PlantPhoto>,
    @Relation(parentColumn = "id", entityColumn = "plantId")
    val occupants: List<PlantOccupant>
)
