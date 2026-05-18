package com.itsabugnotafeature.planttracker.ui.plantlist

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import com.itsabugnotafeature.planttracker.ui.widget.updateAllWidgets
import com.itsabugnotafeature.planttracker.data.api.ApiKeyStore
import com.itsabugnotafeature.planttracker.util.BirthdayHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class PlantUiState(
    val plantWithPhotos: PlantWithPhotos,
    val nextWateringMs: Long? = null,
    val locationLabel: String? = null,
    val room: String? = null,
    val spot: String? = null,
    val needsWater: Boolean = false,
    val isOutdoors: Boolean = false,
    val potName: String? = null,
    val isMultiOccupant: Boolean = false,
    val occupantCommonNames: List<String> = emptyList(),
    val isBirthday: Boolean = false,
    val placement: String? = null,
    val speciesName: String? = null
) {
    val urgencyDay: Long get() = when {
        plantWithPhotos.plant.lastWateredAt == null -> Long.MIN_VALUE
        nextWateringMs != null -> toStartOfDay(nextWateringMs)
        else -> Long.MAX_VALUE
    }
}

data class RoomGroup(
    val room: String,
    val roomKey: String?,
    val hasThirstyPlant: Boolean,
    val plants: List<PlantUiState>,
    val spots: List<String> = emptyList(),
    val measuredToday: Boolean = false
)

internal fun toStartOfDay(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

class PlantListViewModel(
    application: Application,
    private val repository: PlantRepository
) : AndroidViewModel(application) {

    var selectedRoom by mutableStateOf<String?>(null)
    val collapsedRooms = mutableStateMapOf<String?, Boolean>()

    private val _roomOrder = MutableStateFlow(
        ApiKeyStore.getRoomOrder(application)
    )

    fun saveRoomOrder(order: List<String>) {
        ApiKeyStore.setRoomOrder(getApplication(), order)
        _roomOrder.value = order
    }

    private fun <T> sortByRoomOrder(items: List<T>, roomSelector: (T) -> String?): List<T> {
        val order = _roomOrder.value
        return items.sortedWith(Comparator { a, b ->
            val ra = roomSelector(a)
            val rb = roomSelector(b)
            if (ra == null && rb == null) return@Comparator 0
            if (ra == null) return@Comparator 1
            if (rb == null) return@Comparator -1
            val ia = order.indexOf(ra)
            val ib = order.indexOf(rb)
            when {
                ia >= 0 && ib >= 0 -> ia.compareTo(ib)
                ia >= 0 -> -1
                ib >= 0 -> 1
                else -> ra.compareTo(rb)
            }
        })
    }

    val rooms = repository.getLocations()
        .combine(_roomOrder) { locations, order ->
            val distinct = locations.map { it.room }.distinct()
            val ordered = order.filter { it in distinct }
            val rest = distinct.filter { it !in order }.sorted()
            ordered + rest
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePlants = repository.getActivePlantsWithPhotos()
        .combine(repository.getLocations()) { plants, locations ->
            val locationMap = locations.associateBy { it.id }
            val todayStart = toStartOfDay(System.currentTimeMillis())
            plants.map { pw ->
                val nextWatering = repository.getNextWateringEstimate(pw.plant.id)
                val location = pw.plant.locationId?.let { locationMap[it] }
                val needs = when {
                    pw.plant.lastWateredAt == null -> true
                    nextWatering == null -> false
                    toStartOfDay(nextWatering) <= todayStart -> true
                    else -> false
                }
                val isMultiOcc = pw.occupants.size > 1
                val occNames = if (isMultiOcc) repository.getOccupantCommonNames(pw.plant.id) else emptyList()
                PlantUiState(
                    pw,
                    nextWatering,
                    location?.displayName,
                    location?.room,
                    location?.spot,
                    needs,
                    location?.isOutdoors == true,
                    pw.plant.potName,
                    isMultiOcc,
                    occNames,
                    BirthdayHelper.isBirthdayToday(pw.plant.acquiredAt, pw.plant.createdAt),
                    pw.plant.placement,
                    pw.species.commonName
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roomGroups = activePlants
        .combine(repository.getLocations()) { plants, locations ->
            val todayStart = toStartOfDay(System.currentTimeMillis())
            val locationsByRoom = locations.groupBy { it.room }
            plants.groupBy { it.room }
                .map { (room, roomPlants) ->
                    val distinctSpots = roomPlants.mapNotNull { it.spot }.distinct().sorted()
                    val roomLocations = locationsByRoom[room] ?: emptyList()
                    val measured = roomLocations.any { loc ->
                        loc.lastRoomMeasuredAt?.let { toStartOfDay(it) >= todayStart } == true
                    }
                    RoomGroup(
                        room = room ?: "No Room",
                        roomKey = room,
                        hasThirstyPlant = roomPlants.any { it.needsWater },
                        plants = roomPlants.sortedWith(
                            compareByDescending<PlantUiState> { it.needsWater }
                                .thenBy { it.spot ?: "" }
                                .thenBy { it.placement ?: "" }
                                .thenBy { it.speciesName ?: "" }
                        ),
                        spots = distinctSpots,
                        measuredToday = measured
                    )
                }
        }
        .combine(_roomOrder) { groups, _ -> sortByRoomOrder(groups) { it.roomKey } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val neverInCollectionLabel = application.getString(com.itsabugnotafeature.planttracker.R.string.archive_never_had)

    data class ArchivedPlantUiState(
        val plantWithPhotos: PlantWithPhotos,
        val room: String? = null
    )

    val archivedPlants = repository.getArchivedPlantsWithPhotos()
        .combine(repository.getLocations()) { list, locations ->
            val locationMap = locations.associateBy { it.id }
            list.filter { it.plant.archiveReason != neverInCollectionLabel }
                .map { pw ->
                    val room = pw.plant.locationId?.let { locationMap[it]?.room }
                    ArchivedPlantUiState(pw, room)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun waterPlant(plantId: Long) {
        viewModelScope.launch {
            val todayStart = toStartOfDay(System.currentTimeMillis())
            val todayEnd = todayStart + 86_400_000L
            if (repository.hasWateringEventForDay(plantId, "WATERED", todayStart, todayEnd)) return@launch
            repository.waterPlant(plantId)
            updateAllWidgets(getApplication())
        }
    }

    var fertilizeError by mutableStateOf<String?>(null)
        private set
    fun clearFertilizeError() { fertilizeError = null }

    fun fertilizePlant(plantId: Long) {
        viewModelScope.launch {
            val todayStart = toStartOfDay(System.currentTimeMillis())
            val todayEnd = todayStart + 86_400_000L
            if (repository.hasWateringEventForDay(plantId, "FERTILIZED", todayStart, todayEnd)) return@launch
            val defaultFert = repository.getDefaultFertilizer()
            if (defaultFert == null) {
                fertilizeError = "Set up a fertilizer in Settings first"
                return@launch
            }
            repository.fertilizePlant(plantId, defaultFert.id)
            updateAllWidgets(getApplication())
        }
    }

    var roomMeasurementResult by mutableStateOf<String?>(null)
        private set

    private fun plantsInRoomSelection(room: String, spot: String?): Pair<String?, List<PlantUiState>> {
        val roomKey = room.takeIf { it != "No Room" }
        val plants = activePlants.value.filter { uiState ->
            uiState.room == roomKey && (spot == null || uiState.spot == spot)
        }
        return roomKey to plants
    }

    private suspend fun applyRoomMeasurements(
        plants: List<PlantUiState>,
        roomKey: String?,
        temperature: Float?,
        humidity: Float?
    ) {
        if (plants.isEmpty()) return
        val now = System.currentTimeMillis()
        plants.forEach { uiState ->
            val plantId = uiState.plantWithPhotos.plant.id
            repository.addMeasurement(
                Measurement(
                    plantId = plantId,
                    measuredAt = now,
                    airTemperature = temperature,
                    humidity = humidity
                )
            )
        }
        if (roomKey != null) {
            repository.updateLastRoomMeasuredAtByRoom(roomKey, now)
        }
    }

    fun addRoomMeasurement(room: String, spot: String?, temperature: Float?, humidity: Float?) {
        viewModelScope.launch {
            val (roomKey, plants) = plantsInRoomSelection(room, spot)
            if (plants.isEmpty()) {
                roomMeasurementResult = "No plants in ${spot?.let { "$room · $it" } ?: room}"
                return@launch
            }
            applyRoomMeasurements(plants, roomKey, temperature, humidity)
            val label = spot?.let { "$room · $it" } ?: room
            roomMeasurementResult = "Recorded for ${plants.size} plants in $label"
        }
    }

    suspend fun saveRoomMeasurementForBatch(room: String, spot: String?, temperature: Float?, humidity: Float?): List<PlantUiState> {
        val (roomKey, plants) = plantsInRoomSelection(room, spot)
        if (plants.isEmpty()) {
            roomMeasurementResult = "No plants in ${spot?.let { "$room · $it" } ?: room}"
            return emptyList()
        }
        applyRoomMeasurements(plants, roomKey, temperature, humidity)
        return plants
    }

    suspend fun saveBatchMeasurement(
        plantId: Long,
        measuredAt: Long,
        soilMoisture: Float?,
        light: Float?,
        ph: Float?,
        height: Float?,
        airTemperature: Float?,
        soilTemperature: Float?,
        humidity: Float?,
        floweringEvent: String?,
        notes: String?
    ) {
        val hasMeasurementData = soilMoisture != null || light != null || ph != null ||
            airTemperature != null || soilTemperature != null || humidity != null ||
            notes?.isNotBlank() == true
        if (hasMeasurementData) {
            repository.addMeasurement(
                Measurement(
                    plantId = plantId,
                    measuredAt = measuredAt,
                    soilMoisture = soilMoisture,
                    light = light,
                    ph = ph,
                    airTemperature = airTemperature,
                    soilTemperature = soilTemperature,
                    humidity = humidity,
                    notes = notes?.takeIf { it.isNotBlank() }
                )
            )
        }
        val occId = repository.getFirstOccupantId(plantId)
        if (occId != null) {
            if (height != null) {
                repository.logOccupantEvent(
                    com.itsabugnotafeature.planttracker.data.entity.OccupantEvent(
                        occupantId = occId,
                        type = com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_HEIGHT,
                        timestamp = measuredAt,
                        value = height
                    )
                )
            }
            if (floweringEvent != null) {
                repository.logFloweringEvent(occId, floweringEvent, measuredAt)
            }
        }
    }

    fun clearRoomMeasurementResult() { roomMeasurementResult = null }

    companion object {
        fun factory(application: Application, repository: PlantRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PlantListViewModel(application, repository) as T
            }
        }
    }
}
