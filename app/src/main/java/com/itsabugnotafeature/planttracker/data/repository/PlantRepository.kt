package com.itsabugnotafeature.planttracker.data.repository

import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import com.itsabugnotafeature.planttracker.data.entity.Location
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent

class PlantRepository(db: PlantDatabase) {
    private val plantDao = db.plantDao()
    private val measurementDao = db.measurementDao()
    private val auditLogDao = db.auditLogDao()
    private val wateringEventDao = db.wateringEventDao()

    fun getActivePlantsWithPhotos() = plantDao.getActivePlantsWithPhotos()
    fun getArchivedPlantsWithPhotos() = plantDao.getArchivedPlantsWithPhotos()
    fun getPlantWithPhotos(id: Long) = plantDao.getPlantWithPhotos(id)
    fun getMeasurements(plantId: Long) = measurementDao.getMeasurementsForPlant(plantId)
    fun getAuditLog(plantId: Long) = auditLogDao.getAuditLogForPlant(plantId)
    fun getWateringEvents(plantId: Long) = wateringEventDao.getEventsForPlant(plantId)
    fun getLocations() = plantDao.getAllLocations()

    suspend fun addPlant(plant: Plant): Long {
        val id = plantDao.insertPlant(plant)
        auditLogDao.insertAuditLog(
            AuditLog(plantId = id, action = "PLANT_CREATED",
                details = "${plant.scientificName} (${plant.commonName})")
        )
        return id
    }

    suspend fun updatePlant(plant: Plant) {
        plantDao.updatePlant(plant.copy(updatedAt = System.currentTimeMillis()))
        auditLogDao.insertAuditLog(
            AuditLog(plantId = plant.id, action = "PLANT_UPDATED",
                details = "Updated ${plant.scientificName}")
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

    suspend fun fertilizePlant(plantId: Long) {
        val now = System.currentTimeMillis()
        plantDao.markFertilized(plantId, now)
        wateringEventDao.insertEvent(
            WateringEvent(plantId = plantId, type = WateringEvent.TYPE_FERTILIZED, timestamp = now)
        )
    }

    suspend fun addMeasurement(measurement: Measurement): Long {
        val id = measurementDao.insertMeasurement(measurement)
        auditLogDao.insertAuditLog(
            AuditLog(plantId = measurement.plantId, action = "MEASUREMENT_ADDED",
                details = buildMeasurementSummary(measurement))
        )
        return id
    }

    suspend fun deleteMeasurement(measurement: Measurement) {
        measurementDao.deleteMeasurement(measurement)
    }

    suspend fun deleteWateringEvent(event: WateringEvent) {
        wateringEventDao.deleteEvent(event)
        val latestTs = wateringEventDao.getLatestTimestamp(event.plantId, event.type)
        when (event.type) {
            WateringEvent.TYPE_WATERED -> plantDao.setLastWatered(event.plantId, latestTs)
            WateringEvent.TYPE_FERTILIZED -> plantDao.setLastFertilized(event.plantId, latestTs)
        }
    }

    suspend fun addPhoto(photo: PlantPhoto): Long {
        return plantDao.insertPhoto(photo)
    }

    suspend fun deletePhoto(photo: PlantPhoto) {
        plantDao.deletePhoto(photo)
    }

    suspend fun addLocation(name: String): Long {
        return plantDao.insertLocation(Location(name = name))
    }

    private fun buildMeasurementSummary(m: Measurement): String {
        val parts = mutableListOf<String>()
        m.soilMoisture?.let { parts.add("moisture=$it%") }
        m.light?.let { parts.add("light=$it lux") }
        m.ph?.let { parts.add("pH=$it") }
        m.height?.let { parts.add("height=${it}cm") }
        m.airTemperature?.let { parts.add("air=${it}°C") }
        m.soilTemperature?.let { parts.add("soil=${it}°C") }
        m.notes?.let { parts.add("note: $it") }
        return parts.joinToString(", ")
    }
}
