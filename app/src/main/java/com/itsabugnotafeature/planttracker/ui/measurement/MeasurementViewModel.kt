package com.itsabugnotafeature.planttracker.ui.measurement

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.launch

class MeasurementViewModel(
    private val repository: PlantRepository,
    private val plantId: Long
) : ViewModel() {

    var selectedTimestamp by mutableLongStateOf(System.currentTimeMillis())
    var soilMoisture by mutableStateOf("")
    var light by mutableStateOf("")
    var ph by mutableStateOf("")
    var height by mutableStateOf("")
    var airTemperature by mutableStateOf("")
    var soilTemperature by mutableStateOf("")
    var notes by mutableStateOf("")

    var showEmptyError by mutableStateOf(false)
        private set

    val hasAnyValue: Boolean get() =
        soilMoisture.toFloatOrNull() != null ||
        light.toFloatOrNull() != null ||
        ph.toFloatOrNull() != null ||
        height.toFloatOrNull() != null ||
        airTemperature.toFloatOrNull() != null ||
        soilTemperature.toFloatOrNull() != null ||
        notes.isNotBlank()

    fun save(onSaved: () -> Unit) {
        if (!hasAnyValue) {
            showEmptyError = true
            return
        }
        showEmptyError = false
        viewModelScope.launch {
            val measurement = Measurement(
                plantId = plantId,
                measuredAt = selectedTimestamp,
                soilMoisture = soilMoisture.toFloatOrNull(),
                light = light.toFloatOrNull(),
                ph = ph.toFloatOrNull(),
                height = height.toFloatOrNull(),
                airTemperature = airTemperature.toFloatOrNull(),
                soilTemperature = soilTemperature.toFloatOrNull(),
                notes = notes.ifBlank { null }
            )
            repository.addMeasurement(measurement)
            onSaved()
        }
    }

    companion object {
        fun factory(repository: PlantRepository, plantId: Long) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MeasurementViewModel(repository, plantId) as T
                }
            }
    }
}
