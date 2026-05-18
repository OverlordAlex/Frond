package com.itsabugnotafeature.planttracker.ui.measurement

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.itsabugnotafeature.planttracker.util.LightSensorReader
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.itsabugnotafeature.planttracker.data.entity.OccupantEvent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementScreen(
    viewModel: MeasurementViewModel,
    onNavigateBack: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.showEmptyError) {
        if (viewModel.showEmptyError) {
            snackbarHostState.showSnackbar("Enter at least one value")
            viewModel.clearEmptyError()
        }
    }
    viewModel.fertilizeError?.let { msg ->
        LaunchedEffect(msg) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFertilizeError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.isEditing) "Edit Measurement" else "New Measurement") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.save(onNavigateBack) }) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f).clickable { showDatePicker = true }) {
                    Text("Date", style = MaterialTheme.typography.labelMedium)
                    Text(dateFormat.format(Date(viewModel.selectedTimestamp)),
                        style = MaterialTheme.typography.bodyLarge)
                }
                Column(modifier = Modifier.weight(1f).clickable { showTimePicker = true }) {
                    Text("Time", style = MaterialTheme.typography.labelMedium)
                    Text(timeFormat.format(Date(viewModel.selectedTimestamp)),
                        style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (!viewModel.isEditing) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ActionToggle(
                        toggled = viewModel.markWatered,
                        onToggle = { viewModel.markWatered = !viewModel.markWatered },
                        icon = Icons.Default.WaterDrop,
                        label = "Watered",
                        activeColor = MaterialTheme.colorScheme.primary
                    )
                    ActionToggle(
                        toggled = viewModel.markFertilized,
                        onToggle = { viewModel.markFertilized = !viewModel.markFertilized },
                        icon = Icons.Default.Eco,
                        label = "Fertilized",
                        activeColor = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            MeasurementField("Soil Moisture (1–10, dry → wet)", viewModel.soilMoisture) { viewModel.soilMoisture = it }
            LightMeasurementField(
                value = viewModel.light,
                onValueChange = {
                    viewModel.light = it
                    viewModel.isRawLightReading = false
                },
                isRawReading = viewModel.isRawLightReading,
                onSensorReading = { viewModel.setLightFromSensor(it) }
            )
            MeasurementField("pH (3.5–8, acidic → alkaline)", viewModel.ph) { viewModel.ph = it }
            MeasurementField("Height (cm)", viewModel.height) { viewModel.height = it }
            MeasurementField("Air Temperature (°C)", viewModel.airTemperature) { viewModel.airTemperature = it }
            MeasurementField("Soil Temperature (°C)", viewModel.soilTemperature) { viewModel.soilTemperature = it }
            MeasurementField("Humidity (0–100%)", viewModel.humidity) { viewModel.humidity = it }

            FloweringField(
                currentState = viewModel.selectedFloweringEvent,
                onStateChange = { viewModel.selectedFloweringEvent = it }
            )

            OutlinedTextField(
                value = viewModel.notes,
                onValueChange = { viewModel.notes = it },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = viewModel.selectedTimestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateMillis ->
                        val cal = Calendar.getInstance()
                        val oldCal = Calendar.getInstance().apply { timeInMillis = viewModel.selectedTimestamp }
                        cal.timeInMillis = dateMillis
                        cal.set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                        cal.set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                        viewModel.selectedTimestamp = cal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = viewModel.selectedTimestamp }
        val state = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE)
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val newCal = Calendar.getInstance().apply {
                        timeInMillis = viewModel.selectedTimestamp
                        set(Calendar.HOUR_OF_DAY, state.hour)
                        set(Calendar.MINUTE, state.minute)
                    }
                    viewModel.selectedTimestamp = newCal.timeInMillis
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = state) }
        )
    }
}

@Composable
private fun ActionToggle(
    toggled: Boolean,
    onToggle: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    activeColor: androidx.compose.ui.graphics.Color
) {
    val bg = if (toggled) activeColor.copy(alpha = 0.15f)
        else MaterialTheme.colorScheme.surfaceVariant
    val tint = if (toggled) activeColor
        else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable(onClick = onToggle)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            if (toggled) {
                Icon(Icons.Default.Check, contentDescription = null,
                    tint = activeColor, modifier = Modifier.size(24.dp))
            } else {
                Icon(icon, contentDescription = null,
                    tint = tint, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tint)
    }
}

@Composable
private fun FloweringField(
    currentState: String?,
    onStateChange: (String?) -> Unit
) {
    val displayValue = when (currentState) {
        OccupantEvent.TYPE_BUD_APPEARED -> "\uD83C\uDF31 Bud appeared"
        OccupantEvent.TYPE_BLOOMED -> "\uD83C\uDF38 Blooming"
        OccupantEvent.TYPE_FLOWER_ENDED -> "\uD83C\uDF42 Flower ended"
        else -> "None"
    }

    fun cycleState() {
        val next = when (currentState) {
            null -> OccupantEvent.TYPE_BUD_APPEARED
            OccupantEvent.TYPE_BUD_APPEARED -> OccupantEvent.TYPE_BLOOMED
            OccupantEvent.TYPE_BLOOMED -> OccupantEvent.TYPE_FLOWER_ENDED
            OccupantEvent.TYPE_FLOWER_ENDED -> null
            else -> null
        }
        onStateChange(next)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            label = { Text("Flowering") },
            modifier = Modifier.fillMaxWidth(),
            readOnly = true
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { cycleState() }
        )
    }
}

@Composable
private fun MeasurementField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

@Composable
private fun LightMeasurementField(
    value: String,
    onValueChange: (String) -> Unit,
    isRawReading: Boolean,
    onSensorReading: (Float) -> Unit
) {
    val context = LocalContext.current
    val lightSensor = remember { LightSensorReader(context) }
    var isReading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    Column {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    when {
                        isReading -> "Measuring light..."
                        isRawReading -> "Light (lux) — sensor"
                        else -> "Light (lux)"
                    }
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            trailingIcon = {
                if (lightSensor.isAvailable) {
                    IconButton(
                        onClick = { isReading = !isReading }
                    ) {
                        Icon(
                            Icons.Default.Sensors,
                            contentDescription = if (isReading) "Cancel sensor reading" else "Read from device sensor",
                            tint = when {
                                isReading -> MaterialTheme.colorScheme.tertiary
                                isRawReading -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        )

        AnimatedVisibility(visible = isReading) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }

    if (isReading) {
        LaunchedEffect(Unit) {
            lightSensor.readMaxOverTime().collect { state ->
                progress = state.elapsedMs.toFloat() / state.durationMs
                onSensorReading(state.currentMax)
                if (state.isComplete) {
                    isReading = false
                }
            }
        }
    }
}
