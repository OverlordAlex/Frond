package com.itsabugnotafeature.planttracker.ui.measurement

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.OccupantEvent
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.launch

class MeasurementViewModel(
    private val application: Application,
    private val repository: PlantRepository,
    private val plantId: Long,
    private val measurementId: Long = 0L
) : ViewModel() {

    val isEditing = measurementId != 0L
    private var existingMeasurement: Measurement? = null
    private var primaryOccupantId: Long? = null
    private var existingFloweringEvent: OccupantEvent? = null

    var fertilizeError by mutableStateOf<String?>(null)
        private set
    fun clearFertilizeError() { fertilizeError = null }

    var selectedTimestamp by mutableLongStateOf(System.currentTimeMillis())
    var soilMoisture by mutableStateOf("")
    var light by mutableStateOf("")
    var isRawLightReading by mutableStateOf(false)
    var ph by mutableStateOf("")
    var height by mutableStateOf("")
    var airTemperature by mutableStateOf("")
    var soilTemperature by mutableStateOf("")
    var humidity by mutableStateOf("")
    var notes by mutableStateOf("")
    var markWatered by mutableStateOf(false)
    var markFertilized by mutableStateOf(false)
    var selectedFloweringEvent by mutableStateOf<String?>(null)

    var showEmptyError by mutableStateOf(false)
        private set

    init {
        if (isEditing) {
            viewModelScope.launch {
                repository.getMeasurementById(measurementId)?.let { m ->
                    existingMeasurement = m
                    selectedTimestamp = m.measuredAt
                    soilMoisture = m.soilMoisture?.toString() ?: ""
                    light = m.light?.toString() ?: ""
                    ph = m.ph?.toString() ?: ""
                    airTemperature = m.airTemperature?.toString() ?: ""
                    soilTemperature = m.soilTemperature?.toString() ?: ""
                    humidity = m.humidity?.toString() ?: ""
                    notes = m.notes ?: ""
                }
                primaryOccupantId = repository.getFirstOccupantId(plantId)
                primaryOccupantId?.let { occId ->
                    val latestHeight = repository.getLatestHeight(occId)
                    latestHeight?.value?.let { height = it.toString() }
                    existingMeasurement?.let { m ->
                        val fe = repository.getFloweringEventNearTimestamp(occId, m.measuredAt)
                        if (fe != null) {
                            existingFloweringEvent = fe
                            selectedFloweringEvent = fe.type
                        }
                    }
                }
            }
        } else {
            viewModelScope.launch {
                primaryOccupantId = repository.getFirstOccupantId(plantId)
                primaryOccupantId?.let { occId ->
                    val latest = repository.getLatestFloweringEvent(occId)
                    selectedFloweringEvent = when (latest?.type) {
                        OccupantEvent.TYPE_BUD_APPEARED -> OccupantEvent.TYPE_BLOOMED
                        OccupantEvent.TYPE_BLOOMED -> OccupantEvent.TYPE_FLOWER_ENDED
                        else -> null
                    }
                }
            }
        }
    }

    fun clearEmptyError() { showEmptyError = false }

    fun setLightFromSensor(lux: Float) {
        light = lux.toInt().toString()
        isRawLightReading = true
    }

    val hasAnyValue: Boolean get() =
        soilMoisture.toFloatOrNull() != null ||
        light.toFloatOrNull() != null ||
        ph.toFloatOrNull() != null ||
        height.toFloatOrNull() != null ||
        airTemperature.toFloatOrNull() != null ||
        soilTemperature.toFloatOrNull() != null ||
        humidity.toFloatOrNull() != null ||
        notes.isNotBlank() ||
        markWatered || markFertilized ||
        selectedFloweringEvent != null

    fun save(onSaved: () -> Unit) {
        if (!hasAnyValue) {
            showEmptyError = true
            return
        }
        showEmptyError = false
        viewModelScope.launch {
            val calibration = ApiKeyStore.getLightCalibrationFactor(application)
            val calibratedLight = light.toFloatOrNull()?.let {
                if (isEditing || isRawLightReading) it else it * calibration
            }

            if (isEditing && existingMeasurement != null) {
                val updated = existingMeasurement!!.copy(
                    measuredAt = selectedTimestamp,
                    soilMoisture = soilMoisture.toFloatOrNull(),
                    light = calibratedLight,
                    ph = ph.toFloatOrNull(),
                    airTemperature = airTemperature.toFloatOrNull(),
                    soilTemperature = soilTemperature.toFloatOrNull(),
                    humidity = humidity.toFloatOrNull(),
                    notes = notes.ifBlank { null }
                )
                repository.updateMeasurement(updated)
                val heightVal = height.toFloatOrNull()
                if (heightVal != null) {
                    primaryOccupantId?.let { occId ->
                        repository.logOccupantEvent(
                            OccupantEvent(occupantId = occId, type = OccupantEvent.TYPE_HEIGHT,
                                timestamp = selectedTimestamp, value = heightVal)
                        )
                    }
                }
                primaryOccupantId?.let { occId ->
                    if (existingFloweringEvent != null && selectedFloweringEvent == null) {
                        repository.deleteOccupantEvent(existingFloweringEvent!!)
                    } else if (existingFloweringEvent != null && selectedFloweringEvent != null
                        && existingFloweringEvent!!.type != selectedFloweringEvent) {
                        repository.deleteOccupantEvent(existingFloweringEvent!!)
                        repository.logFloweringEvent(occId, selectedFloweringEvent!!, selectedTimestamp)
                    } else if (existingFloweringEvent == null && selectedFloweringEvent != null) {
                        repository.logFloweringEvent(occId, selectedFloweringEvent!!, selectedTimestamp)
                    }
                }
            } else {
                val hasMeasurementData = soilMoisture.toFloatOrNull() != null ||
                    light.toFloatOrNull() != null || ph.toFloatOrNull() != null ||
                    airTemperature.toFloatOrNull() != null ||
                    soilTemperature.toFloatOrNull() != null || humidity.toFloatOrNull() != null ||
                    notes.isNotBlank()

                if (hasMeasurementData) {
                    val cal = java.util.Calendar.getInstance().apply {
                        timeInMillis = selectedTimestamp
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val dayStart = cal.timeInMillis
                    val dayEnd = dayStart + 86_400_000L

                    val existing = repository.getLatestMeasurementForDay(plantId, dayStart, dayEnd)
                    if (existing != null) {
                        val merged = existing.copy(
                            measuredAt = selectedTimestamp,
                            soilMoisture = soilMoisture.toFloatOrNull() ?: existing.soilMoisture,
                            light = calibratedLight ?: existing.light,
                            ph = ph.toFloatOrNull() ?: existing.ph,
                            airTemperature = airTemperature.toFloatOrNull() ?: existing.airTemperature,
                            soilTemperature = soilTemperature.toFloatOrNull() ?: existing.soilTemperature,
                            humidity = humidity.toFloatOrNull() ?: existing.humidity,
                            notes = mergeNotes(existing.notes, notes.ifBlank { null }),
                            isRawLightReading = if (calibratedLight != null) isRawLightReading else existing.isRawLightReading
                        )
                        repository.updateMeasurement(merged)
                    } else {
                        val measurement = Measurement(
                            plantId = plantId,
                            measuredAt = selectedTimestamp,
                            soilMoisture = soilMoisture.toFloatOrNull(),
                            light = calibratedLight,
                            ph = ph.toFloatOrNull(),
                            airTemperature = airTemperature.toFloatOrNull(),
                            soilTemperature = soilTemperature.toFloatOrNull(),
                            humidity = humidity.toFloatOrNull(),
                            notes = notes.ifBlank { null },
                            isRawLightReading = isRawLightReading
                        )
                        repository.addMeasurement(measurement)
                    }
                }

                // Height as occupant event
                val heightVal = height.toFloatOrNull()
                if (heightVal != null) {
                    primaryOccupantId?.let { occId ->
                        repository.logOccupantEvent(
                            OccupantEvent(occupantId = occId, type = OccupantEvent.TYPE_HEIGHT,
                                timestamp = selectedTimestamp, value = heightVal)
                        )
                    }
                }

                val cal = java.util.Calendar.getInstance().apply {
                    timeInMillis = selectedTimestamp
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
                val dayStart = cal.timeInMillis
                val dayEnd = dayStart + 86_400_000L

                if (markWatered && !repository.hasWateringEventForDay(plantId, WateringEvent.TYPE_WATERED, dayStart, dayEnd)) {
                    repository.waterPlant(plantId)
                }
                if (markFertilized && !repository.hasWateringEventForDay(plantId, WateringEvent.TYPE_FERTILIZED, dayStart, dayEnd)) {
                    val defaultFert = repository.getDefaultFertilizer()
                    if (defaultFert != null) {
                        repository.fertilizePlant(plantId, defaultFert.id)
                    } else {
                        fertilizeError = "Set up a fertilizer in Settings first"
                    }
                }
                selectedFloweringEvent?.let { eventType ->
                    primaryOccupantId?.let { occId ->
                        repository.logFloweringEvent(occId, eventType, selectedTimestamp)
                    }
                }
            }
            onSaved()
        }
    }

    private fun mergeNotes(existing: String?, new: String?): String? {
        if (existing == null) return new
        if (new == null) return existing
        if (existing == new) return existing
        return "$existing\n$new"
    }

    companion object {
        fun factory(application: Application, repository: PlantRepository, plantId: Long, measurementId: Long = 0L) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MeasurementViewModel(application, repository, plantId, measurementId) as T
                }
            }
    }
}
