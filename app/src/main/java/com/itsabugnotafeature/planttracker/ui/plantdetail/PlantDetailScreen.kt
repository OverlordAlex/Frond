package com.itsabugnotafeature.planttracker.ui.plantdetail

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.itsabugnotafeature.planttracker.R
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.Toxicity
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent
import com.itsabugnotafeature.planttracker.util.copyPhotoToInternalStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DISPLAY_LANGUAGES = mapOf(
    "de" to "German", "fr" to "French", "es" to "Spanish", "it" to "Italian",
    "pt" to "Portuguese", "nl" to "Dutch", "pl" to "Polish", "cs" to "Czech",
    "ja" to "Japanese", "zh" to "Chinese", "ko" to "Korean", "ru" to "Russian",
    "ar" to "Arabic", "sv" to "Swedish", "da" to "Danish", "fi" to "Finnish",
    "nb" to "Norwegian", "hu" to "Hungarian", "tr" to "Turkish"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlantDetailScreen(
    viewModel: PlantDetailViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToMeasurements: (Long) -> Unit
) {
    val plantWithPhotos by viewModel.plantWithPhotos.collectAsState()
    val measurements by viewModel.measurements.collectAsState()
    val wateringEvents by viewModel.wateringEvents.collectAsState()
    val locations by viewModel.locations.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        scope.launch(Dispatchers.IO) {
            val paths = uris.mapNotNull { uri -> copyPhotoToInternalStorage(context, uri) }
            if (viewModel.isNewPlant) {
                paths.forEach { viewModel.addPendingPhoto(it) }
            } else {
                viewModel.addPhotosToExistingPlant(paths)
            }
        }
    }

    val title = when {
        viewModel.isNewPlant -> "New Plant"
        viewModel.isEditing -> "Edit Plant"
        else -> plantWithPhotos?.species?.commonName ?: "Plant"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            viewModel.isEditing && !viewModel.isNewPlant -> {
                                if (viewModel.hasChanges) showDiscardDialog = true
                                else viewModel.cancelEditing()
                            }
                            viewModel.isNewPlant && viewModel.hasUnsavedData -> showDiscardDialog = true
                            else -> onNavigateBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (viewModel.isEditing) {
                        IconButton(onClick = {
                            viewModel.savePlant { if (viewModel.isNewPlant) onNavigateBack() }
                        }) { Icon(Icons.Default.Save, contentDescription = "Save") }
                    } else if (viewModel.isArchived) {
                        IconButton(onClick = { viewModel.unarchivePlant() }) {
                            Icon(Icons.Default.RestoreFromTrash, contentDescription = "Undelete")
                        }
                    } else {
                        IconButton(onClick = { viewModel.startEditing() }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { showArchiveDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove plant")
                        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (viewModel.isEditing) {
                EditModeContent(
                    viewModel = viewModel,
                    photos = if (viewModel.isNewPlant) emptyList()
                             else plantWithPhotos?.photos ?: emptyList(),
                    onAddPhotos = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            } else {
                ReadOnlyContent(
                    plantWithPhotos = plantWithPhotos,
                    locationName = locations.find { it.id == plantWithPhotos?.plant?.locationId }?.displayName,
                    measurements = measurements,
                    wateringEvents = wateringEvents,
                    isArchived = viewModel.isArchived,
                    onMeasurements = { plantWithPhotos?.plant?.id?.let { onNavigateToMeasurements(it) } },
                    onDeleteMeasurement = { viewModel.deleteMeasurement(it) },
                    onDeleteWateringEvent = { viewModel.deleteWateringEvent(it) },
                    onAddPhotos = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        }
    }

    if (showArchiveDialog) {
        ArchiveDialog(
            onDismiss = { showArchiveDialog = false },
            onConfirm = { reason, cause ->
                viewModel.archivePlant(reason, cause) { onNavigateBack() }
                showArchiveDialog = false
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Going back will discard them.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    if (viewModel.isNewPlant) onNavigateBack()
                    else viewModel.cancelEditing()
                }) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep editing") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditModeContent(
    viewModel: PlantDetailViewModel,
    photos: List<PlantPhoto>,
    onAddPhotos: () -> Unit
) {
    val locations by viewModel.locations.collectAsState()
    val speciesSuggestions by viewModel.speciesSuggestions.collectAsState()
    var locationExpanded by remember { mutableStateOf(false) }
    var showAddLocationDialog by remember { mutableStateOf(false) }
    var toxicityExpanded by remember { mutableStateOf(false) }
    var showSuggestions by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Text("Photos", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        photos.forEach { photo ->
            Box(modifier = Modifier.size(72.dp)) {
                AsyncImage(model = File(photo.uri), contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop)
                IconButton(onClick = { viewModel.deleteExistingPhoto(photo) },
                    modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
                        .background(MaterialTheme.colorScheme.errorContainer, CircleShape)) {
                    Icon(Icons.Default.Close, contentDescription = "Remove",
                        modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
        viewModel.pendingPhotoPaths.forEach { path ->
            Box(modifier = Modifier.size(72.dp)) {
                AsyncImage(model = File(path), contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop)
                IconButton(onClick = { viewModel.removePendingPhoto(path) },
                    modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
                        .background(MaterialTheme.colorScheme.errorContainer, CircleShape)) {
                    Icon(Icons.Default.Close, contentDescription = "Remove",
                        modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
        Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onAddPhotos),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Default.AddAPhoto, contentDescription = "Add photos")
        }
    }

    // Common name with autocomplete suggestions + Wikipedia search
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = viewModel.commonName,
                onValueChange = {
                    viewModel.onCommonNameChanged(it)
                    showSuggestions = true
                },
                label = { Text("Common Name *") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                isError = viewModel.showValidationErrors && viewModel.commonName.isBlank(),
                supportingText = if (viewModel.showValidationErrors && viewModel.commonName.isBlank())
                    {{ Text("Required") }} else null
            )
            IconButton(onClick = {
                val query = java.net.URLEncoder.encode(
                    viewModel.commonName.ifBlank { "plant" } + " plant scientific name", "UTF-8")
                context.startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://en.wikipedia.org/w/index.php?search=$query")))
            }, modifier = Modifier.align(Alignment.CenterVertically)) {
                Icon(Icons.Default.TravelExplore, contentDescription = "Look up scientific name")
            }
        }
        if (showSuggestions && speciesSuggestions.isNotEmpty() && viewModel.commonName.length >= 2) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column {
                    speciesSuggestions.take(5).forEach { species ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectSpecies(species)
                                    showSuggestions = false
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Column {
                                Text(species.commonName, style = MaterialTheme.typography.bodyMedium)
                                Text(species.scientificName, style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    // Scientific name with Wikidata local name lookup
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = viewModel.scientificName,
            onValueChange = { viewModel.scientificName = it; viewModel.lookupFailed = false },
            label = { Text("Scientific Name *") }, modifier = Modifier.weight(1f), singleLine = true,
            isError = viewModel.showValidationErrors && viewModel.scientificName.isBlank(),
            supportingText = if (viewModel.showValidationErrors && viewModel.scientificName.isBlank())
                {{ Text("Required") }} else null
        )
        if (viewModel.isLookingUp) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp).align(Alignment.CenterVertically),
                strokeWidth = 2.dp)
        } else {
            IconButton(onClick = { viewModel.lookupLocalNames() },
                modifier = Modifier.align(Alignment.CenterVertically),
                enabled = viewModel.scientificName.isNotBlank() && !viewModel.lookupFailed) {
                Icon(Icons.Default.Translate, contentDescription = "Fetch local names from Wikidata")
            }
        }
    }
    if (viewModel.scientificName.isNotBlank()) {
        Row(modifier = Modifier.clickable {
            val wikiTitle = viewModel.scientificName.trim().replace(' ', '_')
            context.startActivity(Intent(Intent.ACTION_VIEW,
                Uri.parse("https://en.wikipedia.org/wiki/$wikiTitle")))
        }, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null,
                modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(4.dp))
            Text("Verify on Wikipedia", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary)
        }
    }

    // Local names display
    if (viewModel.fetchedLocalNames.isNotEmpty()) {
        LocalNamesSection(viewModel.fetchedLocalNames, viewModel.scientificName)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(expanded = locationExpanded,
            onExpandedChange = { locationExpanded = it }, modifier = Modifier.weight(1f)) {
            OutlinedTextField(
                value = locations.find { it.id == viewModel.selectedLocationId }?.displayName ?: "",
                onValueChange = {}, readOnly = true, label = { Text("Location") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true))
            ExposedDropdownMenu(expanded = locationExpanded, onDismissRequest = { locationExpanded = false }) {
                DropdownMenuItem(text = { Text("None") }, onClick = {
                    viewModel.selectedLocationId = null; locationExpanded = false })
                locations.forEach { location ->
                    DropdownMenuItem(text = { Text(location.displayName) }, onClick = {
                        viewModel.selectedLocationId = location.id; locationExpanded = false })
                }
            }
        }
        IconButton(onClick = { showAddLocationDialog = true },
            modifier = Modifier.align(Alignment.CenterVertically)) {
            Icon(Icons.Default.Add, contentDescription = "Add location")
        }
    }

    OutlinedTextField(
        value = viewModel.soilType, onValueChange = { viewModel.soilType = it },
        label = { Text("Soil Type") }, modifier = Modifier.fillMaxWidth(), singleLine = true
    )

    ExposedDropdownMenuBox(expanded = toxicityExpanded,
        onExpandedChange = { toxicityExpanded = it }) {
        OutlinedTextField(
            value = stringResource(viewModel.selectedToxicity.labelResId),
            onValueChange = {}, readOnly = true, label = { Text("Toxicity") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toxicityExpanded) },
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true))
        ExposedDropdownMenu(expanded = toxicityExpanded, onDismissRequest = { toxicityExpanded = false }) {
            Toxicity.entries.forEach { tox ->
                DropdownMenuItem(text = { Text(stringResource(tox.labelResId)) }, onClick = {
                    viewModel.selectedToxicity = tox; toxicityExpanded = false })
            }
        }
    }

    OutlinedTextField(
        value = viewModel.potDiameterCm, onValueChange = { viewModel.potDiameterCm = it },
        label = { Text("Pot Diameter (cm)") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
    OutlinedTextField(
        value = viewModel.potDepthCm, onValueChange = { viewModel.potDepthCm = it },
        label = { Text("Pot Depth (cm)") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
    OutlinedTextField(
        value = viewModel.outerPotDescription, onValueChange = { viewModel.outerPotDescription = it },
        label = { Text("Outer Pot / Cover") }, modifier = Modifier.fillMaxWidth(), singleLine = true
    )

    var showRepottedDatePicker by remember { mutableStateOf(false) }
    val repottedDateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    OutlinedTextField(
        value = viewModel.lastRepottedAt?.let { repottedDateFormat.format(Date(it)) } ?: "",
        onValueChange = {}, readOnly = true,
        label = { Text("Last Repotted") },
        modifier = Modifier.fillMaxWidth().clickable { showRepottedDatePicker = true },
        singleLine = true,
        trailingIcon = {
            if (viewModel.lastRepottedAt != null) {
                IconButton(onClick = { viewModel.lastRepottedAt = null }) {
                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                }
            }
        }
    )
    if (showRepottedDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = viewModel.lastRepottedAt ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showRepottedDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { viewModel.lastRepottedAt = it }
                    showRepottedDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showRepottedDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = dateState) }
    }

    OutlinedTextField(
        value = viewModel.notes, onValueChange = { viewModel.notes = it },
        label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 3
    )

    if (showAddLocationDialog) {
        AddLocationDialog(onDismiss = { showAddLocationDialog = false },
            onAdd = { room, spot -> viewModel.addLocation(room, spot); showAddLocationDialog = false })
    }
}

@Composable
private fun LocalNamesSection(localNames: Map<String, String>, scientificName: String = "") {
    val filtered = localNames.filterKeys { it != "en" }
        .filter { (_, name) -> !name.equals(scientificName.trim(), ignoreCase = true) }
    if (filtered.isEmpty()) return

    val germanName = filtered["de"]
    val otherNames = filtered.filterKeys { it != "de" }

    // Group languages that share the same name
    val grouped = otherNames.entries
        .groupBy({ it.value }, { DISPLAY_LANGUAGES[it.key] ?: it.key })
        .entries.sortedBy { it.value.first() }

    var showAll by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Local Names", style = MaterialTheme.typography.labelLarge)
        germanName?.let {
            Row {
                Text("German: ", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (grouped.isNotEmpty()) {
            TextButton(onClick = { showAll = !showAll }) {
                Text(if (showAll) "Hide other languages" else "Show ${grouped.size} more")
            }
            AnimatedVisibility(visible = showAll) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    grouped.forEach { (name, languages) ->
                        Row {
                            Text("${languages.joinToString(", ")}: ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(120.dp))
                            Text(name, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadOnlyContent(
    plantWithPhotos: com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos?,
    locationName: String?,
    measurements: List<Measurement>,
    wateringEvents: List<WateringEvent>,
    isArchived: Boolean,
    onMeasurements: () -> Unit,
    onDeleteMeasurement: (Measurement) -> Unit,
    onDeleteWateringEvent: (WateringEvent) -> Unit,
    onAddPhotos: () -> Unit
) {
    val plant = plantWithPhotos?.plant ?: return
    val species = plantWithPhotos.species
    val photos = plantWithPhotos.photos
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()) }

    if (photos.isNotEmpty() || !isArchived) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            photos.take(4).forEach { photo ->
                AsyncImage(model = File(photo.uri), contentDescription = null,
                    modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop)
            }
            if (!isArchived) {
                Box(modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onAddPhotos),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = "Add photos",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    Text(species.scientificName, style = MaterialTheme.typography.headlineSmall, fontStyle = FontStyle.Italic)
    Text(species.commonName, style = MaterialTheme.typography.titleLarge)

    if (species.localNames.isNotEmpty()) {
        LocalNamesSection(species.localNames, species.scientificName)
    }

    Spacer(Modifier.height(4.dp))

    InfoRow("Location", locationName ?: "—")
    InfoRow("Soil Type", plant.soilType ?: "—")
    InfoRow("Toxicity", species.toxicity?.let {
        Toxicity.fromDbValue(it).let { tox -> stringResource(tox.labelResId) }
    } ?: "—")
    InfoRow("Pot Diameter", plant.potDiameterCm?.let { "${it} cm" } ?: "—")
    plant.potDepthCm?.let { InfoRow("Pot Depth", "${it} cm") }
    plant.outerPotDescription?.let { InfoRow("Outer Pot", it) }
    plant.lastRepottedAt?.let { InfoRow("Last Repotted", dateFormat.format(Date(it))) }
    plant.lastWateredAt?.let { InfoRow("Last Watered", dateFormat.format(Date(it))) }
    plant.lastFertilizedAt?.let { InfoRow("Last Fertilized", dateFormat.format(Date(it))) }

    plant.notes?.let {
        Spacer(Modifier.height(4.dp))
        Text("Notes", style = MaterialTheme.typography.labelLarge)
        Text(it, style = MaterialTheme.typography.bodyMedium)
    }

    if (isArchived) {
        Spacer(Modifier.height(4.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Removed", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                plant.archivedAt?.let { Text("Date: ${dateFormat.format(Date(it))}", style = MaterialTheme.typography.bodySmall) }
                plant.archiveReason?.let { Text("Reason: $it", style = MaterialTheme.typography.bodySmall) }
                plant.archiveCause?.let { Text("Cause: $it", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }

    if (!isArchived) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onMeasurements, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Science, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add Note")
        }
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    Text("Timeline", style = MaterialTheme.typography.titleMedium)

    val timeline = buildTimeline(measurements, wateringEvents)
    if (timeline.isEmpty()) {
        Text("No entries yet.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        timeline.forEach { entry ->
            TimelineItem(entry, dateFormat, onDeleteMeasurement, onDeleteWateringEvent)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(120.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private sealed class TimelineEntry(val timestamp: Long, val text: String)
private class MeasurementTimelineEntry(val measurement: Measurement) : TimelineEntry(measurement.measuredAt, buildString {
    val parts = mutableListOf<String>()
    measurement.soilMoisture?.let { parts.add("Moisture: $it%") }
    measurement.light?.let { parts.add("Light: $it lux") }
    measurement.ph?.let { parts.add("pH: $it") }
    measurement.height?.let { parts.add("Height: ${it}cm") }
    measurement.airTemperature?.let { parts.add("Air: ${it}°C") }
    measurement.soilTemperature?.let { parts.add("Soil: ${it}°C") }
    measurement.notes?.let { parts.add(it) }
    append(parts.joinToString(" · "))
})
private class WateringTimelineEntry(val event: WateringEvent) : TimelineEntry(event.timestamp,
    when (event.type) {
        WateringEvent.TYPE_WATERED -> "Watered"
        WateringEvent.TYPE_FERTILIZED -> "Fertilized"
        else -> event.type
    }
)

private fun buildTimeline(measurements: List<Measurement>, wateringEvents: List<WateringEvent>): List<TimelineEntry> {
    val entries = mutableListOf<TimelineEntry>()
    measurements.forEach { entries.add(MeasurementTimelineEntry(it)) }
    wateringEvents.forEach { entries.add(WateringTimelineEntry(it)) }
    return entries.sortedByDescending { it.timestamp }
}

@Composable
private fun TimelineItem(
    entry: TimelineEntry,
    dateFormat: SimpleDateFormat,
    onDeleteMeasurement: (Measurement) -> Unit,
    onDeleteWateringEvent: (WateringEvent) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
        .clickable { expanded = !expanded }) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(dateFormat.format(Date(entry.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(entry.text, style = MaterialTheme.typography.bodyMedium)
            AnimatedVisibility(visible = expanded) {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        when (entry) {
                            is MeasurementTimelineEntry -> onDeleteMeasurement(entry.measurement)
                            is WateringTimelineEntry -> onDeleteWateringEvent(entry.event)
                        }
                        expanded = false
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = null,
                            modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArchiveDialog(onDismiss: () -> Unit, onConfirm: (reason: String, cause: String?) -> Unit) {
    var selectedReason by remember { mutableStateOf("") }
    var cause by remember { mutableStateOf("") }
    var reasonExpanded by remember { mutableStateOf(false) }
    val reasons = listOf(
        stringResource(R.string.archive_given_away),
        stringResource(R.string.archive_died),
        stringResource(R.string.archive_other)
    )
    val diedLabel = stringResource(R.string.archive_died)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove Plant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(expanded = reasonExpanded,
                    onExpandedChange = { reasonExpanded = it }) {
                    OutlinedTextField(
                        value = selectedReason, onValueChange = {}, readOnly = true,
                        label = { Text("Reason") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = reasonExpanded) },
                        modifier = Modifier.fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true))
                    ExposedDropdownMenu(expanded = reasonExpanded,
                        onDismissRequest = { reasonExpanded = false }) {
                        reasons.forEach { reason ->
                            DropdownMenuItem(text = { Text(reason) }, onClick = {
                                selectedReason = reason; reasonExpanded = false })
                        }
                    }
                }
                if (selectedReason == diedLabel) {
                    OutlinedTextField(
                        value = cause, onValueChange = { cause = it },
                        label = { Text("Suspected Cause") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (selectedReason.isNotBlank()) onConfirm(selectedReason, cause.ifBlank { null }) },
                enabled = selectedReason.isNotBlank()
            ) { Text("Remove") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddLocationDialog(onDismiss: () -> Unit, onAdd: (room: String, spot: String?) -> Unit) {
    var room by remember { mutableStateOf("") }
    var spot by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = room, onValueChange = { room = it },
                    label = { Text("Room *") }, singleLine = true,
                    placeholder = { Text("e.g. Office, Bedroom") })
                OutlinedTextField(value = spot, onValueChange = { spot = it },
                    label = { Text("Spot") }, singleLine = true,
                    placeholder = { Text("e.g. Windowsill, Bookshelf") })
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (room.isNotBlank()) onAdd(room.trim(), spot.trim().ifBlank { null }) },
                enabled = room.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
