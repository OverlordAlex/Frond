package com.itsabugnotafeature.planttracker.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.foundation.layout.size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.foundation.clickable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import com.itsabugnotafeature.planttracker.data.entity.Fertilizer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

private val LANGUAGES = listOf(
    "en" to "English",
    "de" to "German",
    "fr" to "French",
    "es" to "Spanish",
    "it" to "Italian",
    "pt" to "Portuguese",
    "nl" to "Dutch",
    "pl" to "Polish",
    "cs" to "Czech",
    "ja" to "Japanese",
    "zh" to "Chinese",
    "ko" to "Korean",
    "ru" to "Russian",
    "sv" to "Swedish",
    "da" to "Danish",
    "fi" to "Finnish",
    "nb" to "Norwegian",
    "hu" to "Hungarian",
    "tr" to "Turkish",
    "ar" to "Arabic"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var showNukeDialog by remember { mutableStateOf(false) }
    var showFertilizerDialog by remember { mutableStateOf<Fertilizer?>(null) }
    val fertilizers by viewModel.fertilizers.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    viewModel.fertilizerDeleteResult?.let { msg ->
        LaunchedEffect(msg) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFertilizerDeleteResult()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- Location ---
            SectionHeader("Location")

            OutlinedTextField(
                value = viewModel.userCity,
                onValueChange = { viewModel.setCity(it) },
                label = { Text("City") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = viewModel.locationError != null,
                supportingText = viewModel.locationError?.let { err ->
                    { Text(err) }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (viewModel.userHemisphere == "south") "Southern Hemisphere" else "Northern Hemisphere",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = { viewModel.detectFromTimezone() }) {
                    Text("Detect from timezone")
                }
            }

            viewModel.monthlyTemps?.let { temps ->
                var tempsExpanded by remember { mutableStateOf(false) }
                val monthNames = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
                val currentMonth = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { tempsExpanded = !tempsExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Monthly temperature averages",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        if (tempsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (tempsExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedVisibility(visible = tempsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        temps.forEach { m ->
                            val name = monthNames.getOrElse(m.month - 1) { "?" }
                            val isCurrent = (m.month - 1) == currentMonth
                            Text(
                                "$name: %.0f–%.0f°C".format(m.avgMinC, m.avgMaxC),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isCurrent) androidx.compose.ui.text.font.FontWeight.Bold
                                    else androidx.compose.ui.text.font.FontWeight.Normal,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            WindowDirectionDropdown(
                selected = viewModel.windowDirection,
                onSelect = { viewModel.setWindowDir(it) }
            )

            OutlinedTextField(
                value = viewModel.lightCalibrationText,
                onValueChange = { viewModel.updateLightCalibration(it) },
                label = { Text("Light Meter Calibration Factor") },
                supportingText = { Text("Multiplier for lux readings (e.g. 4.0 if meter reads ¼ of actual lux)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            OutlinedButton(
                onClick = { viewModel.randomizePlantOfDay() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Randomize plant of the day")
            }

            HorizontalDivider()

            // --- Fertilizers ---
            SectionHeader("Fertilizers")
            fertilizers.forEach { fert ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFertilizerDialog = fert },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.setDefaultFertilizer(fert.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                if (fert.isDefault) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (fert.isDefault) "Default" else "Set as default",
                                tint = if (fert.isDefault) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fert.displayName, style = MaterialTheme.typography.bodyMedium)
                            fert.extras?.takeIf { it.isNotEmpty() }?.let { extras ->
                                Text(
                                    extras.entries.joinToString(", ") { "${it.key}: ${it.value}%" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { showFertilizerDialog = Fertilizer(name = "", nitrogen = 0f, phosphorus = 0f, potassium = 0f) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add fertilizer")
            }

            showFertilizerDialog?.let { initial ->
                FertilizerDialog(
                    initial = initial,
                    isNew = initial.id == 0L,
                    onDismiss = { showFertilizerDialog = null },
                    onSave = { fert ->
                        viewModel.saveFertilizer(fert)
                        showFertilizerDialog = null
                    },
                    onDelete = { fert ->
                        viewModel.deleteFertilizer(fert)
                        showFertilizerDialog = null
                    }
                )
            }

            HorizontalDivider()

            // --- Appearance ---
            SectionHeader("Appearance")

            SeasonDropdown(
                selected = viewModel.seasonMode,
                onSelect = { viewModel.setSeason(it) }
            )

            ThemeModeDropdown(
                selected = viewModel.themeMode,
                onSelect = { viewModel.setThemeMode(it) }
            )

            HorizontalDivider()

            // --- Languages ---
            SectionHeader("Languages")

            LanguageDropdown(
                label = "Common Name Language",
                selectedCode = viewModel.mainLanguage,
                onSelect = { viewModel.setMainLang(it) }
            )

            LanguageDropdown(
                label = "Local Name Language",
                selectedCode = viewModel.localLanguage,
                onSelect = { viewModel.setLocalLang(it) }
            )

            HorizontalDivider()

            // --- API Keys ---
            SectionHeader("Plant Care APIs")
            Text(
                "Register at open.plantbook.io and trefle.io to get API keys for plant care data lookup.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = viewModel.plantbookApiKey,
                onValueChange = { viewModel.setPlantbookKey(it) },
                label = { Text("Plantbook API Key") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            OutlinedTextField(
                value = viewModel.trefleApiKey,
                onValueChange = { viewModel.setTrefleKey(it) },
                label = { Text("Trefle API Key") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )

            Button(
                onClick = { viewModel.refetchAllCareData() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !viewModel.isRefetching
            ) {
                if (viewModel.isRefetching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (viewModel.isRefetching) "Fetching..." else "Refresh All Care Data")
            }
            if (viewModel.isRefetching && viewModel.refetchTotal > 0) {
                LinearProgressIndicator(
                    progress = { viewModel.refetchCurrent.toFloat() / viewModel.refetchTotal },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (viewModel.refetchProgress.isNotEmpty()) {
                Text(
                    viewModel.refetchProgress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // --- Data ---
            SectionHeader("Data")

            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/octet-stream")
            ) { uri -> uri?.let { viewModel.exportDatabase(it) } }

            Button(
                onClick = {
                    val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US)
                        .format(java.util.Date())
                    exportLauncher.launch("plant_tracker_backup_$timestamp.db")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Export Database Backup")
            }
            if (viewModel.exportStatus.isNotEmpty()) {
                Text(
                    viewModel.exportStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri -> uri?.let { viewModel.importDatabase(it) } }

            var showImportConfirm by remember { mutableStateOf(false) }

            OutlinedButton(
                onClick = { showImportConfirm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Import Database Backup")
            }
            if (viewModel.importStatus.isNotEmpty()) {
                Text(
                    viewModel.importStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showImportConfirm) {
                AlertDialog(
                    onDismissRequest = { showImportConfirm = false },
                    title = { Text("Restore from backup?") },
                    text = { Text("This will replace all current data. The app will need to be restarted. This cannot be undone.") },
                    confirmButton = {
                        TextButton(onClick = {
                            showImportConfirm = false
                            importLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        }) { Text("Restore") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showImportConfirm = false }) { Text("Cancel") }
                    }
                )
            }

            HorizontalDivider()

            // --- Debug ---
            SectionHeader("Developer")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Debug Mode", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Enables debug logs screen via title tap on the plant list",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(16.dp))
                Switch(
                    checked = viewModel.debugMode,
                    onCheckedChange = { viewModel.setDebug(it) }
                )
            }

            if (viewModel.debugMode) {
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = viewModel.skippedCount > 0
                ) {
                    Text("Reset Skipped Care Data (${viewModel.skippedCount} species)")
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = { showNukeDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null,
                        modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete All Data")
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Skipped Care Data?") },
            text = { Text("This will allow care data to be fetched again for all ${viewModel.skippedCount} species that were previously skipped.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetSkippedCareData()
                    showResetDialog = false
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNukeDialog) {
        AlertDialog(
            onDismissRequest = { showNukeDialog = false },
            title = { Text("Delete All Data?") },
            text = {
                Text("This will permanently delete all plants, measurements, photos, and care data. " +
                    "Your API keys and settings will be kept. This cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNukeDialog = false
                        viewModel.nukeAllData()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showNukeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    label: String,
    selectedCode: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = LANGUAGES.find { it.first == selectedCode }?.second ?: selectedCode

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            LANGUAGES.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(code)
                        expanded = false
                    }
                )
            }
        }
    }
}

private val SEASON_OPTIONS = listOf(
    "auto" to "Auto (follows seasons)",
    "spring" to "Spring",
    "summer" to "Summer",
    "autumn" to "Autumn",
    "winter" to "Winter"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeasonDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = SEASON_OPTIONS.find { it.first == selected }?.second ?: "Auto (follows seasons)"

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = label, onValueChange = {}, readOnly = true,
            label = { Text("Season") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SEASON_OPTIONS.forEach { (code, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    onSelect(code); expanded = false
                })
            }
        }
    }
}

private val THEME_MODE_OPTIONS = listOf(
    "auto" to "Auto (system)",
    "light" to "Light",
    "dark" to "Dark"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeModeDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = THEME_MODE_OPTIONS.find { it.first == selected }?.second ?: "Auto (system)"

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = label, onValueChange = {}, readOnly = true,
            label = { Text("Theme") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            THEME_MODE_OPTIONS.forEach { (code, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    onSelect(code); expanded = false
                })
            }
        }
    }
}

private val DIRECTIONS = listOf("" to "Not set", "N" to "North", "NE" to "Northeast",
    "E" to "East", "SE" to "Southeast", "S" to "South", "SW" to "Southwest",
    "W" to "West", "NW" to "Northwest")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WindowDirectionDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = DIRECTIONS.find { it.first == selected }?.second ?: "Not set"

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = label, onValueChange = {}, readOnly = true,
            label = { Text("Primary Window Direction") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DIRECTIONS.forEach { (code, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    onSelect(code); expanded = false
                })
            }
        }
    }
}

@Composable
private fun FertilizerDialog(
    initial: Fertilizer,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (Fertilizer) -> Unit,
    onDelete: (Fertilizer) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var nitrogen by remember { mutableStateOf(if (isNew) "" else initial.nitrogen.let { if (it % 1 == 0f) it.toInt().toString() else it.toString() }) }
    var phosphorus by remember { mutableStateOf(if (isNew) "" else initial.phosphorus.let { if (it % 1 == 0f) it.toInt().toString() else it.toString() }) }
    var potassium by remember { mutableStateOf(if (isNew) "" else initial.potassium.let { if (it % 1 == 0f) it.toInt().toString() else it.toString() }) }
    var isDefault by remember { mutableStateOf(initial.isDefault) }
    val extras = remember {
        (initial.extras?.entries?.map { it.key to it.value.let { v -> if (v % 1 == 0f) v.toInt().toString() else v.toString() } }
            ?: emptyList()).toMutableStateList()
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete fertilizer?") },
            text = { Text("Are you sure you want to delete ${initial.displayName}?") },
            confirmButton = {
                TextButton(onClick = { onDelete(initial) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Add Fertilizer" else "Edit Fertilizer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nitrogen, onValueChange = { nitrogen = it },
                        label = { Text("N %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phosphorus, onValueChange = { phosphorus = it },
                        label = { Text("P %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = potassium, onValueChange = { potassium = it },
                        label = { Text("K %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                extras.forEachIndexed { idx, (eName, eValue) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = eName, onValueChange = { extras[idx] = it to eValue },
                            label = { Text("Element") },
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = eValue, onValueChange = { extras[idx] = eName to it },
                            label = { Text("%") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { extras.removeAt(idx) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove",
                                modifier = Modifier.size(18.dp))
                        }
                    }
                }
                TextButton(onClick = { extras.add("" to "") }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add extra nutrient")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Default fertilizer", modifier = Modifier.weight(1f))
                    Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                }
                if (!isNew) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete fertilizer", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            val valid = name.isNotBlank() && nitrogen.toFloatOrNull() != null &&
                    phosphorus.toFloatOrNull() != null && potassium.toFloatOrNull() != null
            TextButton(
                onClick = {
                    val extrasMap = extras
                        .filter { it.first.isNotBlank() && it.second.toFloatOrNull() != null }
                        .associate { it.first to it.second.toFloat() }
                        .takeIf { it.isNotEmpty() }
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            nitrogen = nitrogen.toFloat(),
                            phosphorus = phosphorus.toFloat(),
                            potassium = potassium.toFloat(),
                            extras = extrasMap,
                            isDefault = isDefault
                        )
                    )
                },
                enabled = valid
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
