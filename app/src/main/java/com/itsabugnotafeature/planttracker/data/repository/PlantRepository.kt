package com.itsabugnotafeature.planttracker.data.repository

import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import com.itsabugnotafeature.planttracker.data.entity.Location
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto

class PlantRepository(db: PlantDatabase) {
    private val plantDao = db.plantDao()
    private val measurementDao = db.measurementDao()
    private val auditLogDao = db.auditLogDao()

    fun getAllPlantsWithPhotos() = plantDao.getAllPlantsWithPhotos()
    fun getPlantWithPhotos(id: Long) = plantDao.getPlantWithPhotos(id)
    fun getMeasurements(plantId: Long) = measurementDao.getMeasurementsForPlant(plantId)
    fun getAuditLog(plantId: Long) = auditLogDao.getAuditLogForPlant(plantId)
    fun getLocations() = plantDao.getAllLocations()

    suspend fun addPlant(plant: Plant): Long {
        val id = plantDao.insertPlant(plant)
        auditLogDao.insertAuditLog(
            AuditLog(
                plantId = id,
                action = "PLANT_CREATED",
                details = "${plant.scientificName} (${plant.commonName})"
            )
        )
        return id
    }

    suspend fun updatePlant(plant: Plant) {
        plantDao.updatePlant(plant.copy(updatedAt = System.currentTimeMillis()))
        auditLogDao.insertAuditLog(
            AuditLog(
                plantId = plant.id,
                action = "PLANT_UPDATED",
                details = "Updated ${plant.scientificName}"
            )
        )
    }

    suspend fun waterPlant(plantId: Long) {
        val now = System.currentTimeMillis()
        plantDao.markWatered(plantId, now)
        auditLogDao.insertAuditLog(AuditLog(plantId = plantId, action = "WATERED", timestamp = now))
    }

    suspend fun fertilizePlant(plantId: Long) {
        val now = System.currentTimeMillis()
        plantDao.markFertilized(plantId, now)
        auditLogDao.insertAuditLog(AuditLog(plantId = plantId, action = "FERTILIZED", timestamp = now))
    }

    suspend fun addMeasurement(measurement: Measurement): Long {
        val id = measurementDao.insertMeasurement(measurement)
        auditLogDao.insertAuditLog(
            AuditLog(
                plantId = measurement.plantId,
                action = "MEASUREMENT_ADDED",
                details = buildMeasurementSummary(measurement)
            )
        )
        return id
    }

    suspend fun addPhoto(photo: PlantPhoto): Long {
        val id = plantDao.insertPhoto(photo)
        auditLogDao.insertAuditLog(AuditLog(plantId = photo.plantId, action = "PHOTO_ADDED"))
        return id
    }

    suspend fun deletePhoto(photo: PlantPhoto) {
        plantDao.deletePhoto(photo)
        auditLogDao.insertAuditLog(AuditLog(plantId = photo.plantId, action = "PHOTO_DELETED"))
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
