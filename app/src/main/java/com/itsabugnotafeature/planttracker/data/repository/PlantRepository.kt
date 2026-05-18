package com.itsabugnotafeature.planttracker.data.repository

import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.entity.AiDiagnosisLog
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import com.itsabugnotafeature.planttracker.data.entity.Fertilizer
import com.itsabugnotafeature.planttracker.data.entity.Location
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.OccupantEvent
import com.itsabugnotafeature.planttracker.data.entity.OccupantWithDetails
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantOccupant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.Species
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import kotlinx.coroutines.flow.Flow

class PlantRepository(db: PlantDatabase) {
    private val speciesDao = db.speciesDao()
    private val plantDao = db.plantDao()
    private val measurementDao = db.measurementDao()
    private val auditLogDao = db.auditLogDao()
    private val wateringEventDao = db.wateringEventDao()
    private val aiDiagnosisLogDao = db.aiDiagnosisLogDao()
    private val occupantDao = db.occupantDao()
    private val fertilizerDao = db.fertilizerDao()

    fun getActivePlantsWithPhotos() = plantDao.getActivePlantsWithPhotos()
    fun getArchivedPlantsWithPhotos() = plantDao.getArchivedPlantsWithPhotos()
    fun getPlantWithPhotos(id: Long) = plantDao.getPlantWithPhotos(id)
    fun getMeasurements(plantId: Long) = measurementDao.getMeasurementsForPlant(plantId)
    fun getAuditLog(plantId: Long) = auditLogDao.getAuditLogForPlant(plantId)
    fun getWateringEvents(plantId: Long) = wateringEventDao.getEventsForPlant(plantId)
    fun getLocations() = plantDao.getAllLocations()

    suspend fun getLocationsSnapshot() = plantDao.getAllLocationsSnapshot()

    fun searchSpecies(query: String) = speciesDao.searchByCommonName(query)
    fun getAllSpecies() = speciesDao.getAll()
    fun getSpeciesWithPlantCounts() = speciesDao.getSpeciesWithPlantCounts()

    suspend fun findOrCreateSpecies(
        scientificName: String,
        commonName: String,
        toxicity: String?,
        localNames: Map<String, String>
    ): Long {
        val existing = speciesDao.getByScientificName(scientificName.trim())
        return if (existing != null) {
            val merged = if (localNames.isNotEmpty()) existing.localNames + localNames else existing.localNames
            val updated = existing.copy(
                commonName = commonName.trim(),
                toxicity = toxicity,
                localNames = merged
            )
            if (updated != existing) speciesDao.updateSpecies(updated)
            existing.id
        } else {
            speciesDao.insertSpecies(
                Species(
                    scientificName = scientificName.trim(),
                    commonName = commonName.trim(),
                    toxicity = toxicity,
                    localNames = localNames
                )
            )
        }
    }

    suspend fun updateSpeciesLocalNames(speciesId: Long, localNames: Map<String, String>) {
        val species = speciesDao.getById(speciesId) ?: return
        speciesDao.updateSpecies(species.copy(localNames = species.localNames + localNames))
    }

    suspend fun addPlant(plant: Plant, speciesInfo: String): Long {
        val id = plantDao.insertPlant(plant)
        auditLogDao.insertAuditLog(
            AuditLog(plantId = id, action = "PLANT_CREATED", details = speciesInfo)
        )
        return id
    }

    suspend fun updatePlant(plant: Plant, details: String? = null) {
        plantDao.updatePlant(plant.copy(updatedAt = System.currentTimeMillis()))
        auditLogDao.insertAuditLog(
            AuditLog(plantId = plant.id, action = "PLANT_UPDATED", details = details)
        )
    }

    suspend fun archivePlant(plantId: Long, reason: String, cause: String?) {
        val now = System.currentTimeMillis()
        plantDao.archivePlant(plantId, now, reason, cause)
        auditLogDao.insertAuditLog(
            AuditLog(plantId = plantId, action = "PLANT_ARCHIVED",
                details = buildString {
                    append(reason)
                    cause?.let { append(": $it") }
                })
        )
    }

    suspend fun unarchivePlant(plantId: Long) {
        val now = System.currentTimeMillis()
        plantDao.unarchivePlant(plantId, now)
        auditLogDao.insertAuditLog(
            AuditLog(plantId = plantId, action = "PLANT_UNARCHIVED")
        )
    }

    suspend fun waterPlant(plantId: Long) {
        val now = System.currentTimeMillis()
        plantDao.markWatered(plantId, now)
        wateringEventDao.insertEvent(
            WateringEvent(plantId = plantId, type = WateringEvent.TYPE_WATERED, timestamp = now)
        )
    }

    suspend fun fertilizePlant(plantId: Long, fertilizerId: Long? = null) {
        val now = System.currentTimeMillis()
        plantDao.markFertilized(plantId, now)
        wateringEventDao.insertEvent(
            WateringEvent(plantId = plantId, type = WateringEvent.TYPE_FERTILIZED, timestamp = now, fertilizerId = fertilizerId)
        )
    }

    suspend fun getLatestFloweringEvent(occupantId: Long): OccupantEvent? =
        occupantDao.getLatestFloweringEvent(occupantId)

    suspend fun getFloweringEventNearTimestamp(occupantId: Long, timestamp: Long): OccupantEvent? =
        occupantDao.getFloweringEventNearTimestamp(occupantId, timestamp)

    suspend fun logFloweringEvent(occupantId: Long, eventType: String, timestamp: Long = System.currentTimeMillis()) {
        occupantDao.insertEvent(
            OccupantEvent(occupantId = occupantId, type = eventType, timestamp = timestamp)
        )
    }

    suspend fun logOccupantEvent(event: OccupantEvent): Long =
        occupantDao.insertEvent(event)

    suspend fun getFirstOccupantId(plantId: Long): Long? =
        occupantDao.getFirstOccupantId(plantId)

    suspend fun addOccupant(occupant: PlantOccupant): Long =
        occupantDao.insertOccupant(occupant)

    suspend fun updateOccupant(occupant: PlantOccupant) =
        occupantDao.updateOccupant(occupant)

    suspend fun deleteOccupantEvent(event: OccupantEvent) =
        occupantDao.deleteEvent(event)

    suspend fun deleteOccupant(occupant: PlantOccupant) =
        occupantDao.deleteOccupant(occupant)

    suspend fun getOccupantsForPlant(plantId: Long): List<PlantOccupant> =
        occupantDao.getOccupantsForPlant(plantId)

    suspend fun getOccupantsWithDetails(plantId: Long): List<OccupantWithDetails> =
        occupantDao.getOccupantsWithDetails(plantId)

    suspend fun getOccupantWithDetails(occupantId: Long): OccupantWithDetails? =
        occupantDao.getOccupantWithDetails(occupantId)

    suspend fun getOccupantById(occupantId: Long): PlantOccupant? =
        occupantDao.getOccupantById(occupantId)

    suspend fun getOccupantCount(plantId: Long): Int =
        occupantDao.getOccupantCount(plantId)

    suspend fun getOccupantCommonNames(plantId: Long): List<String> =
        occupantDao.getOccupantCommonNames(plantId)

    suspend fun getEventsForOccupant(occupantId: Long): List<OccupantEvent> =
        occupantDao.getEventsForOccupant(occupantId)

    fun getFloweringEventsForPlant(plantId: Long): Flow<List<OccupantEvent>> =
        occupantDao.getFloweringEventsForPlant(plantId)

    suspend fun getLatestHeight(occupantId: Long): OccupantEvent? =
        occupantDao.getLatestHeight(occupantId)

    suspend fun getPlantById(plantId: Long): Plant? =
        plantDao.getPlantById(plantId)

    suspend fun getDistinctPotNames(): List<String> = plantDao.getDistinctPotNames()

    suspend fun getFirstPlantByPotName(potName: String): Plant? = plantDao.getFirstPlantByPotName(potName)

    suspend fun addMeasurement(measurement: Measurement): Long {
        val id = measurementDao.insertMeasurement(measurement)
        auditLogDao.insertAuditLog(
            AuditLog(plantId = measurement.plantId, action = "MEASUREMENT_ADDED",
                details = buildMeasurementSummary(measurement))
        )
        return id
    }

    suspend fun getLatestMeasurementForDay(plantId: Long, dayStart: Long, dayEnd: Long): Measurement? =
        measurementDao.getLatestMeasurementForDay(plantId, dayStart, dayEnd)

    suspend fun deleteMeasurement(measurement: Measurement) {
        measurementDao.deleteMeasurement(measurement)
    }

    suspend fun updateMeasurement(measurement: Measurement) {
        measurementDao.updateMeasurement(measurement)
    }

    suspend fun getMeasurementById(id: Long): Measurement? = measurementDao.getMeasurementById(id)

    suspend fun hasWateringEventForDay(plantId: Long, type: String, dayStart: Long, dayEnd: Long): Boolean =
        wateringEventDao.countEventsForDay(plantId, type, dayStart, dayEnd) > 0

    suspend fun deleteWateringEvent(event: WateringEvent) {
        wateringEventDao.deleteEvent(event)
        val latestTs = wateringEventDao.getLatestTimestamp(event.plantId, event.type)
        when (event.type) {
            WateringEvent.TYPE_WATERED -> plantDao.setLastWatered(event.plantId, latestTs)
            WateringEvent.TYPE_FERTILIZED -> plantDao.setLastFertilized(event.plantId, latestTs)
        }
    }

    suspend fun getNextWateringEstimate(plantId: Long): Long? {
        val rawTimestamps = wateringEventDao.getWateringTimestamps(plantId)
        val timestamps = deduplicateByDay(rawTimestamps)
        if (timestamps.size < 3) return null
        val intervals = timestamps.zipWithNext { a, b -> b - a }
        var weightedSum = 0.0
        var weightTotal = 0.0
        intervals.forEachIndexed { index, interval ->
            val weight = (index + 1).toDouble()
            weightedSum += weight * interval
            weightTotal += weight
        }
        val avgInterval = (weightedSum / weightTotal).toLong()
        return timestamps.last() + avgInterval
    }

    private fun deduplicateByDay(timestamps: List<Long>): List<Long> {
        if (timestamps.isEmpty()) return timestamps
        val cal = java.util.Calendar.getInstance()
        var prevDay = Long.MIN_VALUE
        return timestamps.filter { ts ->
            cal.timeInMillis = ts
            cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
            cal.set(java.util.Calendar.MINUTE, 0)
            cal.set(java.util.Calendar.SECOND, 0)
            cal.set(java.util.Calendar.MILLISECOND, 0)
            val dayStart = cal.timeInMillis
            if (dayStart == prevDay) false
            else { prevDay = dayStart; true }
        }
    }

    suspend fun addPhoto(photo: PlantPhoto): Long {
        return plantDao.insertPhoto(photo)
    }

    suspend fun deletePhoto(photo: PlantPhoto) {
        plantDao.deletePhoto(photo)
    }

    suspend fun addLocation(room: String, spot: String?, isOutdoors: Boolean = false, sunExposure: String? = null, windowDirection: String? = null): Long {
        return plantDao.insertLocation(Location(room = room, spot = spot?.ifBlank { null }, isOutdoors = isOutdoors, sunExposure = sunExposure, windowDirection = windowDirection))
    }

    suspend fun updateLastRoomMeasuredAtByRoom(room: String, timestamp: Long) =
        plantDao.updateLastRoomMeasuredAtByRoom(room, timestamp)

    suspend fun updateLocation(location: Location) = plantDao.updateLocation(location)

    suspend fun getSpeciesById(id: Long): Species? = speciesDao.getById(id)

    suspend fun getAllSpeciesMissingToxicity(): List<Species> = speciesDao.getAllMissingToxicity()

    suspend fun updateSpecies(species: Species) = speciesDao.updateSpecies(species)

    suspend fun touchPlant(plantId: Long) = plantDao.touchUpdatedAt(plantId)

    suspend fun getRecentMeasurements(plantId: Long, since: Long): List<Measurement> =
        measurementDao.getRecentMeasurements(plantId, since)

    suspend fun getAllActivePlantMeasurements() = measurementDao.getAllActivePlantMeasurements()

    suspend fun getLatestMeasurement(plantId: Long): Measurement? =
        measurementDao.getLatestMeasurementForPlant(plantId)
    suspend fun getAllActiveWateringEvents() = wateringEventDao.getAllActiveWateringEvents()
    suspend fun getAllActiveHeightEvents() = occupantDao.getAllActiveHeightEvents()
    suspend fun getAllActiveFloweringEvents() = occupantDao.getAllActiveFloweringEvents()
    suspend fun getAllActiveOccupants() = occupantDao.getAllActiveOccupants()

    suspend fun getRecentWateringEvents(plantId: Long, since: Long): List<WateringEvent> =
        wateringEventDao.getRecentEvents(plantId, since)

    suspend fun insertDiagnosisLog(log: AiDiagnosisLog): Long =
        aiDiagnosisLogDao.insert(log)

    fun getAllAuditLogs() = auditLogDao.getAllAuditLogs()
    fun getAllDiagnosisLogs() = aiDiagnosisLogDao.getAll()

    suspend fun logAuditEvent(plantId: Long, action: String, details: String? = null) {
        auditLogDao.insertAuditLog(AuditLog(plantId = plantId, action = action, details = details))
    }

    suspend fun getDistinctSoilTypes(): List<String> = plantDao.getDistinctSoilTypes()
    suspend fun getDistinctOuterPotDescriptions(): List<String> = plantDao.getDistinctOuterPotDescriptions()

    suspend fun getDistinctPotGroupIds(): List<String> = plantDao.getDistinctPotGroupIds()

    suspend fun getFirstPlantByPotGroup(groupId: String): Plant? = plantDao.getFirstPlantByPotGroup(groupId)

    suspend fun skipCareData(speciesId: Long) {
        val species = speciesDao.getById(speciesId) ?: return
        speciesDao.updateSpecies(species.copy(careDataSkipped = true))
    }

    suspend fun resetAllSkippedCareData() = speciesDao.resetAllSkippedCareData()
    suspend fun countSkippedCareData() = speciesDao.countSkippedCareData()

    private fun buildMeasurementSummary(m: Measurement): String {
        val parts = mutableListOf<String>()
        m.soilMoisture?.let { parts.add("moisture=$it") }
        m.light?.let { parts.add("light=$it lux") }
        m.ph?.let { parts.add("pH=$it") }
        m.airTemperature?.let { parts.add("air=${it}°C") }
        m.soilTemperature?.let { parts.add("soil=${it}°C") }
        m.humidity?.let { parts.add("humidity=${it.toInt()}%") }
        m.notes?.let { parts.add("note: $it") }
        return parts.joinToString(", ")
    }

    // --- Fertilizer ---

    fun getFertilizers(): Flow<List<Fertilizer>> = fertilizerDao.getAll()
    fun getFertilizersIncludingArchived(): Flow<List<Fertilizer>> = fertilizerDao.getAllIncludingArchived()
    suspend fun getFertilizersSnapshot(): List<Fertilizer> = fertilizerDao.getAllSnapshot()
    suspend fun getFertilizersIncludingArchivedSnapshot(): List<Fertilizer> = fertilizerDao.getAllIncludingArchivedSnapshot()
    suspend fun getFertilizerById(id: Long): Fertilizer? = fertilizerDao.getById(id)
    suspend fun getDefaultFertilizer(): Fertilizer? = fertilizerDao.getDefault()

    suspend fun insertFertilizer(fertilizer: Fertilizer): Long {
        val isFirst = fertilizerDao.getAllSnapshot().isEmpty()
        if (isFirst || fertilizer.isDefault) {
            fertilizerDao.clearDefault()
        }
        val toInsert = if (isFirst) fertilizer.copy(isDefault = true) else fertilizer
        val id = fertilizerDao.insert(toInsert)
        if (isFirst) {
            wateringEventDao.applyFertilizerToUnassigned(id)
        }
        return id
    }

    suspend fun updateFertilizer(fertilizer: Fertilizer) {
        if (fertilizer.isDefault) {
            fertilizerDao.clearDefault()
        }
        fertilizerDao.update(fertilizer)
    }

    suspend fun setDefaultFertilizer(id: Long) {
        fertilizerDao.clearDefault()
        fertilizerDao.getById(id)?.let {
            fertilizerDao.update(it.copy(isDefault = true))
        }
    }

    suspend fun deleteFertilizer(fertilizer: Fertilizer): Boolean {
        val usageCount = fertilizerDao.countEventsUsing(fertilizer.id)
        return if (usageCount == 0) {
            fertilizerDao.delete(fertilizer)
            if (fertilizer.isDefault) promoteNextDefault()
            true
        } else {
            fertilizerDao.update(fertilizer.copy(isArchived = true))
            if (fertilizer.isDefault) promoteNextDefault()
            false
        }
    }

    private suspend fun promoteNextDefault() {
        val remaining = fertilizerDao.getAllSnapshot()
        remaining.firstOrNull()?.let {
            fertilizerDao.update(it.copy(isDefault = true))
        }
    }

    suspend fun countFertilizerUsage(fertilizerId: Long): Int =
        fertilizerDao.countEventsUsing(fertilizerId)

    suspend fun updateEventFertilizer(eventId: Long, fertilizerId: Long) =
        wateringEventDao.updateFertilizer(eventId, fertilizerId)
}
