package com.itsabugnotafeature.planttracker.ui.plantdetail

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.CameraAlt

import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

import com.itsabugnotafeature.planttracker.util.CompassReader
import com.itsabugnotafeature.planttracker.util.BirthdayHelper
import com.itsabugnotafeature.planttracker.util.LightCalculator.SunState
import kotlinx.coroutines.flow.collectLatest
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
    onNavigateToMeasurements: (Long) -> Unit,
    onNavigateToHealthCheck: (Long) -> Unit = {},
    onEditMeasurement: (plantId: Long, measurementId: Long) -> Unit = { _, _ -> }
) {
    val plantWithPhotos by viewModel.plantWithPhotos.collectAsState()
    val measurements by viewModel.measurements.collectAsState()
    val wateringEvents by viewModel.wateringEvents.collectAsState()
    val floweringEvents by viewModel.floweringEvents.collectAsState()
    val fertNames by viewModel.fertilizerNames.collectAsState()
    val availableFertilizers by viewModel.availableFertilizers.collectAsState()
    val latestOccupantHeight by viewModel.latestOccupantHeight.collectAsState()
    val occupantsWithDetails by viewModel.occupantsWithDetails.collectAsState()
    val locations by viewModel.locations.collectAsState()
    val seasonalSchedule by viewModel.seasonalSchedule.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var cameraPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraPhotoUri?.let { uri ->
                val path = uri.path
                if (path != null) {
                    if (viewModel.isNewPlant) {
                        viewModel.addPendingPhoto(path)
                    } else {
                        viewModel.addPhotosToExistingPlant(listOf(path))
                    }
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        scope.launch(Dispatchers.IO) {
            val paths = uris.mapNotNull { uri -> copyPhotoToInternalStorage(context, uri) }
            val failed = uris.size - paths.size
            if (viewModel.isNewPlant) {
                paths.forEach { viewModel.addPendingPhoto(it) }
            } else {
                viewModel.addPhotosToExistingPlant(paths)
            }
            if (failed > 0) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    android.widget.Toast.makeText(context,
                        "Could not import $failed photo${if (failed > 1) "s" else ""}",
                        android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchCamera() {
        val photosDir = File(context.filesDir, "photos")
        photosDir.mkdirs()
        val photoFile = File(photosDir, "photo_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context,
            "${context.packageName}.fileprovider", photoFile)
        cameraPhotoUri = Uri.parse(photoFile.absolutePath)
        cameraLauncher.launch(uri)
    }

    val title = when {
        viewModel.isNewPlant -> {
            val name = viewModel.commonName.trim()
            if (name.isNotEmpty()) "Add $name" else "New Plant"
        }
        viewModel.isEditing -> "Edit Plant"
        else -> plantWithPhotos?.species?.commonName ?: "Plant"
    }

    BackHandler {
        when {
            viewModel.isEditing && !viewModel.isNewPlant -> {
                if (viewModel.hasChanges) showDiscardDialog = true
                else viewModel.cancelEditing()
            }
            viewModel.isNewPlant && viewModel.hasUnsavedData -> showDiscardDialog = true
            else -> onNavigateBack()
        }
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
                        IconButton(onClick = {
                            plantWithPhotos?.plant?.id?.let { onNavigateToHealthCheck(it) }
                        }) {
                            Icon(Icons.Default.LocalHospital, contentDescription = "Health Check")
                        }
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
        val scrollState = rememberScrollState()
        val measurementCount = measurements.size
        val initialMeasurementCount = remember { measurementCount }
        androidx.compose.runtime.LaunchedEffect(measurementCount) {
            if (measurementCount > initialMeasurementCount) {
                scrollState.animateScrollTo(0)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (viewModel.isEditing) {
                EditModeContent(
                    viewModel = viewModel,
                    photos = if (viewModel.isNewPlant) emptyList()
                             else plantWithPhotos?.photos ?: emptyList(),
                    onTakePhoto = { launchCamera() },
                    onPickGallery = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            } else {
                val plantLocation = locations.find { it.id == plantWithPhotos?.plant?.locationId }
                ReadOnlyContent(
                    plantWithPhotos = plantWithPhotos,
                    locationName = plantLocation?.displayName,
                    isOutdoors = plantLocation?.isOutdoors == true,
                    measurements = measurements,
                    wateringEvents = wateringEvents,
                    floweringEvents = floweringEvents,
                    latestOccupantHeight = latestOccupantHeight,
                    occupantsWithDetails = occupantsWithDetails,
                    plantLocation = plantLocation,
                    seasonalSchedule = seasonalSchedule,
                    isArchived = viewModel.isArchived,
                    onMeasurements = { plantWithPhotos?.plant?.id?.let { onNavigateToMeasurements(it) } },
                    onDeleteMeasurement = { viewModel.deleteMeasurement(it) },
                    onDeleteWateringEvent = { viewModel.deleteWateringEvent(it) },
                    onDeleteFloweringEvent = { viewModel.deleteFloweringEvent(it) },
                    onEditMeasurement = { m -> plantWithPhotos?.plant?.id?.let { pid -> onEditMeasurement(pid, m.id) } },
                    onEditLocation = { viewModel.updateLocation(it) },
                    onTakePhoto = { launchCamera() },
                    onPickGallery = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    fertNames = fertNames,
                    availableFertilizers = availableFertilizers,
                    onUpdateEventFertilizer = { eventId, fertId -> viewModel.updateEventFertilizer(eventId, fertId) }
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
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit
) {
    val locations by viewModel.locations.collectAsState()
    val speciesSuggestions by viewModel.speciesSuggestions.collectAsState()
    val catalogSuggestions by viewModel.catalogSuggestions.collectAsState()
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
        var showMenu by remember { mutableStateOf(false) }
        Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).clickable { showMenu = true },
            contentAlignment = Alignment.Center) {
            Icon(Icons.Default.AddAPhoto, contentDescription = "Add photos")
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Take photo") },
                    leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                    onClick = { showMenu = false; onTakePhoto() }
                )
                DropdownMenuItem(
                    text = { Text("Choose from gallery") },
                    leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                    onClick = { showMenu = false; onPickGallery() }
                )
            }
        }
    }

    if (!viewModel.isNewPlant) {
        OutlinedButton(
            onClick = { viewModel.fetchCareData() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isFetchingCareData && !viewModel.careDataFetchSucceeded
        ) {
            if (viewModel.isFetchingCareData) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(6.dp))
                Text("Fetching care data…")
            } else if (viewModel.careDataFetchSucceeded) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Care data updated")
            } else {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Refresh care data")
            }
        }
        viewModel.careDataFetchError?.let { error ->
            Text(error, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 4.dp))
        }
        if (viewModel.careDataFetchFailed) {
            Text(
                "No new care data found. Check API keys in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 4.dp)
            )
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
                modifier = Modifier.weight(1f)
                    .onFocusChanged { if (!it.isFocused) showSuggestions = false },
                singleLine = true,
                isError = viewModel.showValidationErrors && viewModel.commonName.isBlank(),
                supportingText = if (viewModel.showValidationErrors && viewModel.commonName.isBlank())
                    { { Text("Required") } } else null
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
        val hasSuggestions = showSuggestions && viewModel.commonName.length >= 2 &&
            (speciesSuggestions.isNotEmpty() || catalogSuggestions.isNotEmpty())
        if (hasSuggestions) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column {
                    if (speciesSuggestions.isNotEmpty()) {
                        Text("Your plants",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
                        speciesSuggestions.take(3).forEach { species ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectSpecies(species)
                                        showSuggestions = false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Column {
                                    Text(species.commonName, style = MaterialTheme.typography.bodyMedium)
                                    Text(species.scientificName, style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    val filteredCatalog = catalogSuggestions.filter { cat ->
                        speciesSuggestions.none { it.scientificName.equals(cat.pid, ignoreCase = true) }
                    }
                    if (filteredCatalog.isNotEmpty()) {
                        if (speciesSuggestions.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                        }
                        Text("Plant database",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
                        filteredCatalog.take(5).forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectCatalogEntry(entry)
                                        showSuggestions = false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                entry.thumbFile?.let { thumb ->
                                    AsyncImage(
                                        model = "file:///android_asset/thumbs/$thumb",
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp).clip(RoundedCornerShape(4.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column {
                                    val catalog = com.itsabugnotafeature.planttracker.data.api.HouseplantCatalog.getInstance(context)
                                    val displayName = if (entry.name.equals(entry.pid, ignoreCase = true))
                                        catalog.getCommonName(entry.pid) ?: entry.name
                                    else entry.name
                                    Text(displayName, style = MaterialTheme.typography.bodyMedium)
                                    if (!displayName.equals(entry.pid, ignoreCase = true)) {
                                        Text(entry.pid, style = MaterialTheme.typography.bodySmall,
                                            fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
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
            isError = (viewModel.showValidationErrors && viewModel.scientificName.isBlank()) || viewModel.lookupFailed,
            supportingText = when {
                viewModel.showValidationErrors && viewModel.scientificName.isBlank() -> { { Text("Required") } }
                viewModel.lookupFailed -> { { Text("Could not find local names on Wikidata") } }
                else -> null
            }
        )
        IconButton(
            onClick = { if (!viewModel.isLookingUp) viewModel.lookupLocalNames() },
            modifier = Modifier.align(Alignment.CenterVertically),
            enabled = !viewModel.isLookingUp && viewModel.scientificName.isNotBlank() && !viewModel.lookupFailed
        ) {
            if (viewModel.isLookingUp) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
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

    if (!viewModel.isNewPlant) {
        OutlinedTextField(
            value = viewModel.careAliasName,
            onValueChange = { viewModel.careAliasName = it },
            label = { Text("Care Data Alias") },
            placeholder = { Text("Alternative name for care lookups") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }

    var potNameExpanded by remember { mutableStateOf(false) }
    val potNameFiltered = remember(viewModel.potName, viewModel.potNameSuggestions) {
        if (viewModel.potName.isBlank()) viewModel.potNameSuggestions
        else viewModel.potNameSuggestions.filter {
            it.contains(viewModel.potName, ignoreCase = true) && !it.equals(viewModel.potName, ignoreCase = true)
        }
    }
    ExposedDropdownMenuBox(
        expanded = potNameExpanded && potNameFiltered.isNotEmpty(),
        onExpandedChange = { potNameExpanded = it }
    ) {
        OutlinedTextField(
            value = viewModel.potName,
            onValueChange = { viewModel.potName = it; potNameExpanded = true; viewModel.potNameRequiredError = false },
            label = { Text("Pot Name") },
            placeholder = { Text("e.g. \"Living Room Planter\"") },
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true),
            singleLine = true,
            isError = viewModel.potNameRequiredError,
            supportingText = if (viewModel.potNameRequiredError) {
                { Text("Required for multi-species pots") }
            } else null
        )
        ExposedDropdownMenu(
            expanded = potNameExpanded && potNameFiltered.isNotEmpty(),
            onDismissRequest = { potNameExpanded = false }
        ) {
            potNameFiltered.forEach { suggestion ->
                DropdownMenuItem(text = { Text(suggestion) }, onClick = {
                    viewModel.potName = suggestion
                    potNameExpanded = false
                    viewModel.autofillFromPotName(suggestion)
                })
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(expanded = locationExpanded,
            onExpandedChange = { locationExpanded = it }, modifier = Modifier.weight(1f)) {
            val selectedLoc = locations.find { it.id == viewModel.selectedLocationId }
            OutlinedTextField(
                value = selectedLoc?.displayName ?: "",
                onValueChange = {}, readOnly = true, label = { Text("Location") },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selectedLoc?.isOutdoors == true) {
                            Icon(Icons.Default.WbSunny, contentDescription = "Outdoors",
                                modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                        }
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded)
                    }
                },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true))
            ExposedDropdownMenu(expanded = locationExpanded, onDismissRequest = { locationExpanded = false }) {
                DropdownMenuItem(text = { Text("None") }, onClick = {
                    viewModel.selectedLocationId = null; locationExpanded = false })
                locations.forEach { location ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(location.displayName)
                                if (location.isOutdoors) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.WbSunny, contentDescription = "Outdoors",
                                        modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        },
                        onClick = { viewModel.selectedLocationId = location.id; locationExpanded = false })
                }
            }
        }
        IconButton(onClick = { showAddLocationDialog = true },
            modifier = Modifier.align(Alignment.CenterVertically)) {
            Icon(Icons.Default.Add, contentDescription = "Add location")
        }
    }

    // Placement dropdown
    val placementOptions = listOf(
        null to "None",
        "floor" to "Floor / Stand",
        "windowsill" to "Windowsill",
        "shelf" to "Shelf",
        "hanging" to "Hanging / Trailing",
        "desk" to "Desk"
    )
    var placementExpanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = placementExpanded,
        onExpandedChange = { placementExpanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        val placementLabel = placementOptions.find { it.first == viewModel.selectedPlacement }?.second ?: "None"
        OutlinedTextField(
            value = placementLabel,
            onValueChange = {}, readOnly = true, label = { Text("Placement") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = placementExpanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
        )
        ExposedDropdownMenu(expanded = placementExpanded, onDismissRequest = { placementExpanded = false }) {
            placementOptions.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = { viewModel.selectedPlacement = value; placementExpanded = false }
                )
            }
        }
    }

    OutlinedTextField(
        value = viewModel.notes, onValueChange = { viewModel.notes = it },
        label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), minLines = 3
    )

    var soilDropdownExpanded by remember { mutableStateOf(false) }
    val soilFiltered = remember(viewModel.soilType, viewModel.soilTypeSuggestions) {
        if (viewModel.soilType.isBlank()) viewModel.soilTypeSuggestions
        else viewModel.soilTypeSuggestions.filter {
            it.contains(viewModel.soilType, ignoreCase = true) && !it.equals(viewModel.soilType, ignoreCase = true)
        }
    }
    ExposedDropdownMenuBox(
        expanded = soilDropdownExpanded && soilFiltered.isNotEmpty(),
        onExpandedChange = { soilDropdownExpanded = it }
    ) {
        OutlinedTextField(
            value = viewModel.soilType, onValueChange = { viewModel.soilType = it; soilDropdownExpanded = true },
            label = { Text("Soil Type") }, modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true),
            singleLine = true
        )
        ExposedDropdownMenu(
            expanded = soilDropdownExpanded && soilFiltered.isNotEmpty(),
            onDismissRequest = { soilDropdownExpanded = false }
        ) {
            soilFiltered.forEach { suggestion ->
                DropdownMenuItem(text = { Text(suggestion) }, onClick = {
                    viewModel.soilType = suggestion; soilDropdownExpanded = false
                })
            }
        }
    }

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
    var outerPotDropdownExpanded by remember { mutableStateOf(false) }
    val outerPotFiltered = remember(viewModel.outerPotDescription, viewModel.outerPotSuggestions) {
        if (viewModel.outerPotDescription.isBlank()) viewModel.outerPotSuggestions
        else viewModel.outerPotSuggestions.filter {
            it.contains(viewModel.outerPotDescription, ignoreCase = true) && !it.equals(viewModel.outerPotDescription, ignoreCase = true)
        }
    }
    ExposedDropdownMenuBox(
        expanded = outerPotDropdownExpanded && outerPotFiltered.isNotEmpty(),
        onExpandedChange = { outerPotDropdownExpanded = it }
    ) {
        OutlinedTextField(
            value = viewModel.outerPotDescription, onValueChange = { viewModel.outerPotDescription = it; outerPotDropdownExpanded = true },
            label = { Text("Outer Pot / Cover") }, modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true),
            singleLine = true
        )
        ExposedDropdownMenu(
            expanded = outerPotDropdownExpanded && outerPotFiltered.isNotEmpty(),
            onDismissRequest = { outerPotDropdownExpanded = false }
        ) {
            outerPotFiltered.forEach { suggestion ->
                DropdownMenuItem(text = { Text(suggestion) }, onClick = {
                    viewModel.outerPotDescription = suggestion; outerPotDropdownExpanded = false
                })
            }
        }
    }

    val monthNames = remember { java.text.DateFormatSymbols.getInstance().months.filter { it.isNotEmpty() } }
    var showRepottedPicker by remember { mutableStateOf(false) }
    var showAcquiredPicker by remember { mutableStateOf(false) }

    MonthYearField(
        label = "Last Repotted",
        month = viewModel.repottedMonth,
        year = viewModel.repottedYear,
        monthNames = monthNames,
        onClick = { showRepottedPicker = true },
        onClear = { viewModel.repottedMonth = null; viewModel.repottedYear = null }
    )
    if (showRepottedPicker) {
        MonthYearPickerDialog(
            title = "Last Repotted",
            initialMonth = viewModel.repottedMonth,
            initialYear = viewModel.repottedYear,
            monthNames = monthNames,
            onConfirm = { m, y -> viewModel.repottedMonth = m; viewModel.repottedYear = y; showRepottedPicker = false },
            onDismiss = { showRepottedPicker = false }
        )
    }

    // Acquired (month + year)
    MonthYearField(
        label = "Acquired",
        month = viewModel.acquiredMonth,
        year = viewModel.acquiredYear,
        monthNames = monthNames,
        onClick = { showAcquiredPicker = true },
        onClear = { viewModel.acquiredMonth = null; viewModel.acquiredYear = null }
    )
    if (showAcquiredPicker) {
        MonthYearPickerDialog(
            title = "Acquired",
            initialMonth = viewModel.acquiredMonth,
            initialYear = viewModel.acquiredYear,
            monthNames = monthNames,
            onConfirm = { m, y -> viewModel.acquiredMonth = m; viewModel.acquiredYear = y; showAcquiredPicker = false },
            onDismiss = { showAcquiredPicker = false }
        )
    }

    if (showAddLocationDialog) {
        AddLocationDialog(
            onDismiss = { showAddLocationDialog = false },
            onAdd = { room, spot, outdoors, sunExposure, windowDir ->
                viewModel.addLocation(room, spot, outdoors, sunExposure, windowDir)
                showAddLocationDialog = false
            }
        )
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

private data class FieldReading(val value: Float, val measuredAt: Long)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadOnlyContent(
    plantWithPhotos: com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos?,
    locationName: String?,
    isOutdoors: Boolean,
    measurements: List<Measurement>,
    wateringEvents: List<WateringEvent>,
    floweringEvents: List<com.itsabugnotafeature.planttracker.data.entity.OccupantEvent> = emptyList(),
    latestOccupantHeight: com.itsabugnotafeature.planttracker.data.entity.OccupantEvent? = null,
    occupantsWithDetails: List<com.itsabugnotafeature.planttracker.data.entity.OccupantWithDetails> = emptyList(),
    plantLocation: com.itsabugnotafeature.planttracker.data.entity.Location? = null,
    seasonalSchedule: SeasonalSchedule? = null,
    isArchived: Boolean,
    onMeasurements: () -> Unit,
    onDeleteMeasurement: (Measurement) -> Unit,
    onDeleteWateringEvent: (WateringEvent) -> Unit,
    onDeleteFloweringEvent: (com.itsabugnotafeature.planttracker.data.entity.OccupantEvent) -> Unit = {},
    onEditMeasurement: (Measurement) -> Unit = {},
    onEditLocation: (com.itsabugnotafeature.planttracker.data.entity.Location) -> Unit = {},
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    fertNames: Map<Long, String> = emptyMap(),
    availableFertilizers: List<com.itsabugnotafeature.planttracker.data.entity.Fertilizer> = emptyList(),
    onUpdateEventFertilizer: (Long, Long) -> Unit = { _, _ -> }
) {
    if (plantWithPhotos == null) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Plant not found", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val plant = plantWithPhotos.plant
    val species = plantWithPhotos.species
    val photos = remember(plantWithPhotos.photos) {
        plantWithPhotos.photos.sortedByDescending { it.takenAt ?: it.createdAt }
    }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()) }
    val shortDateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    var fullScreenPhotoIndex by remember { mutableStateOf(-1) }

    // --- Photos ---
    if (photos.isNotEmpty() || !isArchived) {
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!isArchived) {
                item(key = "add_photo") {
                    var showMenu by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { showMenu = true },
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Add photos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Take photo") },
                                leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                                onClick = { showMenu = false; onTakePhoto() }
                            )
                            DropdownMenuItem(
                                text = { Text("Choose from gallery") },
                                leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                                onClick = { showMenu = false; onPickGallery() }
                            )
                        }
                    }
                }
            }
            itemsIndexed(photos, key = { _, p -> p.id }) { index, photo ->
                AsyncImage(model = File(photo.uri), contentDescription = null,
                    modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp))
                        .clickable { fullScreenPhotoIndex = index },
                    contentScale = ContentScale.Crop)
            }
        }
    }

    if (fullScreenPhotoIndex >= 0 && photos.isNotEmpty()) {
        FullScreenPhotoViewer(
            photos = photos,
            initialIndex = fullScreenPhotoIndex,
            onDismiss = { fullScreenPhotoIndex = -1 }
        )
    }

    // --- Names + Location ---
    var showEditLocationDialog by remember { mutableStateOf(false) }
    Text(species.scientificName, style = MaterialTheme.typography.headlineSmall, fontStyle = FontStyle.Italic)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(species.commonName, style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f, fill = false))
        if (locationName != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable(enabled = plantLocation != null) { showEditLocationDialog = true }
            ) {
                if (isOutdoors) {
                    Icon(Icons.Default.WbSunny, contentDescription = "Outdoors",
                        modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                }
                Text(locationName, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (plantLocation != null && !isArchived) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit location",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
            }
        } else {
            Text("No location set", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        }
    }

    if (BirthdayHelper.isBirthdayToday(plant.acquiredAt, plant.createdAt)) {
        val years = BirthdayHelper.yearsInCollection(plant.acquiredAt, plant.createdAt)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .background(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_party_hat),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(
                "$years ${if (years == 1) "year" else "years"} today!",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }

    if (showEditLocationDialog && plantLocation != null) {
        EditLocationDialog(
            location = plantLocation,
            onDismiss = { showEditLocationDialog = false },
            onSave = { updated ->
                onEditLocation(updated)
                showEditLocationDialog = false
            }
        )
    }

    // --- Sun exposure summary strip ---
    plantLocation?.sunExposure?.let { exposure ->
        val summary = com.itsabugnotafeature.planttracker.util.LightCalculator.sunExposureSummary(exposure)
        if (summary != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.WbSunny, contentDescription = null,
                    modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                Text(summary, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    // --- Occupant Roster (multi-occupant pots) ---
    if (occupantsWithDetails.size > 1) {
        val rosterDateFormat = remember { SimpleDateFormat("MMM yyyy", Locale.getDefault()) }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Occupants", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                occupantsWithDetails.filter { it.occupant.archivedAt == null }.forEach { occ ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(occ.species.commonName, style = MaterialTheme.typography.bodyMedium)
                            Text(occ.species.scientificName, style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        occ.occupant.acquiredAt?.let { ts ->
                            Text(rosterDateFormat.format(Date(ts)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // --- Latest free-form note (pinned at top) ---
    val latestNote = remember(measurements) {
        measurements.filter { !it.notes.isNullOrBlank() }
            .maxByOrNull { it.measuredAt }
    }
    latestNote?.let { m ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Latest Note", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f))
                    Text(shortDateFormat.format(Date(m.measuredAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.5f))
                }
                Spacer(Modifier.height(2.dp))
                Text(m.notes!!, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }
    }

    // --- Add Note button (frequent action, kept visible) ---
    if (!isArchived) {
        OutlinedButton(onClick = onMeasurements, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Note")
        }
    }

    // --- Latest readings per field ---
    val context = LocalContext.current
    val latestPerField = remember(measurements, latestOccupantHeight) {
        var moisture: FieldReading? = null
        var light: FieldReading? = null
        var ph: FieldReading? = null
        var airTemp: FieldReading? = null
        var soilTemp: FieldReading? = null
        var height: FieldReading? = null
        var humidity: FieldReading? = null
        measurements.sortedByDescending { it.measuredAt }.forEach { m ->
            if (moisture == null && m.soilMoisture != null) moisture = FieldReading(m.soilMoisture, m.measuredAt)
            if (light == null && m.light != null) light = FieldReading(m.light, m.measuredAt)
            if (ph == null && m.ph != null) ph = FieldReading(m.ph, m.measuredAt)
            if (airTemp == null && m.airTemperature != null) airTemp = FieldReading(m.airTemperature, m.measuredAt)
            if (soilTemp == null && m.soilTemperature != null) soilTemp = FieldReading(m.soilTemperature, m.measuredAt)
            if (humidity == null && m.humidity != null) humidity = FieldReading(m.humidity, m.measuredAt)
        }
        latestOccupantHeight?.let { h ->
            height = FieldReading(h.value ?: 0f, h.timestamp)
        }
        mapOf(
            "moisture" to moisture, "light" to light, "ph" to ph,
            "airTemp" to airTemp, "soilTemp" to soilTemp, "height" to height,
            "humidity" to humidity
        ).filterValues { it != null }.mapValues { it.value!! }
    }
    val hasWateringInfo = plant.lastWateredAt != null || plant.lastFertilizedAt != null
    val latitude = com.itsabugnotafeature.planttracker.data.api.ApiKeyStore.getUserLatitude(context)
    val windowDir = com.itsabugnotafeature.planttracker.data.api.ApiKeyStore.getWindowDirection(context)
    if (latestPerField.isNotEmpty() || hasWateringInfo) {
        LatestReadingsCard(latestPerField, species, plant, shortDateFormat)
    }

    latestPerField["light"]?.let { lightReading ->
        LightAnalysisCard(
            lightReading = lightReading,
            species = species,
            latitude = latitude,
            windowDirection = windowDir,
            isOutdoors = isOutdoors,
            dateFormat = shortDateFormat,
            plantLocation = plantLocation,
            placement = plant.placement
        )
    }

    // --- Cold warning for outdoor plants ---
    if (isOutdoors && species.minTempC != null) {
        val coldWarning = remember(species.minTempC) {
            val temps = com.itsabugnotafeature.planttracker.data.api.OpenMeteoClient
                .getStoredMonthlyTemps(context) ?: return@remember null
            val cal = java.util.Calendar.getInstance()
            val currentMonth = cal.get(java.util.Calendar.MONTH) + 1
            val nextMonth = if (currentMonth == 12) 1 else currentMonth + 1
            val currentLow = temps.find { it.month == currentMonth }?.avgMinC
            val nextLow = temps.find { it.month == nextMonth }?.avgMinC
            val monthNames = java.text.DateFormatSymbols.getInstance().months
            when {
                currentLow != null && currentLow < species.minTempC ->
                    "Current month avg low is %.0f°C (needs ≥%.0f°C)".format(currentLow, species.minTempC)
                nextLow != null && nextLow < species.minTempC ->
                    "${monthNames[nextMonth - 1]} avg low is %.0f°C (needs ≥%.0f°C)".format(nextLow, species.minTempC)
                else -> null
            }
        }
        coldWarning?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null,
                        tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Consider moving indoors",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(msg, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }
    }

    // --- Plant details (always visible) ---
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        plant.notes?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
        }
        plant.soilType?.let { InfoRow("Soil Type", it) }
        InfoRow("Toxicity", species.toxicity?.let {
            Toxicity.fromDbValue(it).let { tox -> stringResource(tox.labelResId) }
        } ?: "—")
        plant.potDiameterCm?.let { InfoRow("Pot Diameter", "${it} cm") }
        plant.potDepthCm?.let { InfoRow("Pot Depth", "${it} cm") }
        plant.outerPotDescription?.let { InfoRow("Outer Pot", it) }
        plant.potName?.let { InfoRow("Pot Name", it) }
        plant.lastRepottedAt?.let {
            val repotFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
            InfoRow("Last Repotted", repotFormat.format(Date(it)))
        }
        plant.acquiredAt?.let {
            val acqFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
            InfoRow("Acquired", acqFormat.format(Date(it)))
        }
    }

    // --- Care data / Species info (expandable) ---
    if (species.careDataFetchedAt != null) {
        CareRangesSection(species)
    }

    // --- Pet toxicity info ---
    if (species.petToxicAnimals != null) {
        PetToxicityCard(species)
    }

    // --- Seasonal care schedule ---
    seasonalSchedule?.let { schedule ->
        if (schedule.spring.isNotEmpty() || schedule.summer.isNotEmpty() ||
            schedule.autumn.isNotEmpty() || schedule.winter.isNotEmpty()) {
            SeasonalScheduleCard(schedule)
        }
    }

    // --- Local names (expandable) ---
    if (species.localNames.isNotEmpty()) {
        LocalNamesSection(species.localNames, species.scientificName)
    }

    // --- Archived info ---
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

    // --- Timeline ---
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    Text("Timeline", style = MaterialTheme.typography.titleMedium)

    val timeline = buildTimeline(measurements, wateringEvents, floweringEvents, fertNames)
    var editFertEvent by remember { mutableStateOf<WateringEvent?>(null) }

    if (timeline.isEmpty()) {
        Text("No entries yet.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        timeline.forEach { entry ->
            TimelineItem(entry, dateFormat, onDeleteMeasurement, onDeleteWateringEvent, onDeleteFloweringEvent, onEditMeasurement,
                onEditFertilizer = { editFertEvent = it })
        }
    }

    editFertEvent?.let { event ->
        EditFertilizerDialog(
            fertilizers = availableFertilizers,
            currentFertilizerId = event.fertilizerId,
            fertNames = fertNames,
            onDismiss = { editFertEvent = null },
            onSelect = { newId ->
                onUpdateEventFertilizer(event.id, newId)
                editFertEvent = null
            }
        )
    }
}

@Composable
private fun LightAnalysisCard(
    lightReading: FieldReading,
    species: com.itsabugnotafeature.planttracker.data.entity.Species,
    latitude: Float,
    windowDirection: String,
    isOutdoors: Boolean,
    dateFormat: SimpleDateFormat,
    plantLocation: com.itsabugnotafeature.planttracker.data.entity.Location? = null,
    placement: String? = null
) {
    val lux = lightReading.value
    val readingHour = remember(lightReading.measuredAt) {
        java.util.Calendar.getInstance().apply { timeInMillis = lightReading.measuredAt }
            .get(java.util.Calendar.HOUR_OF_DAY)
    }
    val profile = remember(lux, readingHour, latitude, windowDirection) {
        com.itsabugnotafeature.planttracker.util.LightCalculator
            .estimateLightProfile(lux, readingHour, latitude, windowDirection)
    }
    val lightSunExposure = plantLocation?.sunExposure
    val dliEstimate = remember(lux, latitude, windowDirection, isOutdoors, lightSunExposure) {
        com.itsabugnotafeature.planttracker.util.LightCalculator
            .estimateDli(lux, latitude, windowDirection, isOutdoors, lightSunExposure)
    }
    val currentMonth = remember { java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1 }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.LightMode, contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
                    Text("Light Analysis", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${lux.toInt()} lux", style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(dateFormat.format(java.util.Date(lightReading.measuredAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.4f))
                }
            }

            // --- Lux Bar ---
            val minLux = species.minLightLux
            val maxLux = species.maxLightLux
            val peakLux = profile?.estimatedPeakLux?.toFloat()
            val luxMax = maxOf(
                maxLux?.toFloat() ?: 0f,
                peakLux ?: 0f,
                lux,
                2000f
            ) * 1.15f
            if (minLux != null && maxLux != null) {
                LightBar(
                    label = "Lux Range",
                    scaleMax = luxMax,
                    rangeStart = minLux.toFloat(),
                    rangeEnd = maxLux.toFloat(),
                    rangeLabel = "$minLux–$maxLux",
                    estimatedPeak = peakLux,
                    isPeakInRange = profile?.let { it.estimatedPeakLux >= minLux && it.estimatedPeakLux <= maxLux }
                )
            } else {
                LightBar(
                    label = "Lux",
                    scaleMax = luxMax,
                    rangeStart = null,
                    rangeEnd = null,
                    rangeLabel = null,
                    estimatedPeak = peakLux,
                    isPeakInRange = true
                )
            }

            // --- DLI Bar ---
            if (dliEstimate != null) {
                val dliMid = (dliEstimate.first + dliEstimate.second) / 2f
                val dliMax = 20f
                val minDli = species.minDli
                val maxDli = species.maxDli
                val typicalRange = com.itsabugnotafeature.planttracker.util.LightCalculator.typicalDliRange(minDli)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DLI (mol/m²/d)", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
                        val dliStr = "%.1f–%.1f".format(dliEstimate.first, dliEstimate.second)
                        val rangeStr = if (minDli != null) {
                            val hi = maxDli?.let { "%.1f".format(it) } ?: "∞"
                            " (need %.1f–$hi)".format(minDli)
                        } else ""
                        Text("$dliStr$rangeStr", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(2.dp))
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        val totalWidth = maxWidth

                        // Typical houseplant reference band (lighter)
                        val typStart = (typicalRange.first / dliMax).coerceIn(0f, 1f)
                        val typEnd = (typicalRange.second / dliMax).coerceIn(typStart, 1f)
                        Box(
                            modifier = Modifier
                                .offset(x = totalWidth * typStart)
                                .width((totalWidth * (typEnd - typStart)).coerceAtLeast(2.dp))
                                .height(14.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f))
                        )

                        // Species DLI range
                        if (minDli != null) {
                            val sStart = (minDli / dliMax).coerceIn(0f, 1f)
                            val sEnd = ((maxDli ?: dliMax) / dliMax).coerceIn(sStart, 1f)
                            Box(
                                modifier = Modifier
                                    .offset(x = totalWidth * sStart)
                                    .width((totalWidth * (sEnd - sStart)).coerceAtLeast(2.dp))
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            )
                        }

                        // Estimated DLI dot with whiskers
                        val midFrac = (dliMid / dliMax).coerceIn(0f, 1f)
                        val lowFrac = (dliEstimate.first / dliMax).coerceIn(0f, 1f)
                        val hiFrac = (dliEstimate.second / dliMax).coerceIn(0f, 1f)
                        val inRange = if (minDli != null) {
                            dliMid >= minDli && (maxDli == null || dliMid <= maxDli)
                        } else true
                        val dotColor = if (inRange) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error

                        // Whiskers (4dp tall, centered in 14dp bar)
                        Box(
                            modifier = Modifier
                                .offset(x = totalWidth * lowFrac, y = 5.dp)
                                .width(totalWidth * (hiFrac - lowFrac))
                                .height(4.dp)
                                .background(dotColor.copy(alpha = 0.5f))
                        )
                        // Center dot (10dp, centered in 14dp bar)
                        Box(
                            modifier = Modifier
                                .offset(x = totalWidth * midFrac - 5.dp, y = 2.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }

                    // Legend row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LegendItem(
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
                            text = "Typical range"
                        )
                        if (minDli != null) {
                            LegendItem(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                text = "Species range"
                            )
                        }
                        val inRange = if (minDli != null) {
                            dliMid >= minDli && (maxDli == null || dliMid <= maxDli)
                        } else true
                        LegendItem(
                            color = if (inRange) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                            text = "Est. %.1f mol".format(dliMid)
                        )
                    }
                }
            }

            // --- Monthly DLI projection strip ---
            if (species.minDli != null && !latitude.isNaN()) {
                val sunshineContext = LocalContext.current
                val monthlySunshine = remember {
                    com.itsabugnotafeature.planttracker.data.api.OpenMeteoClient
                        .getStoredMonthlySunshine(sunshineContext)
                        ?.associate { it.month to it.avgSunshineHours }
                }
                val locSunExposure = plantLocation?.sunExposure
                val monthlyDli = remember(lux, latitude, windowDirection, isOutdoors, species.minDli, monthlySunshine, locSunExposure) {
                    com.itsabugnotafeature.planttracker.util.LightCalculator.classifyMonthlyDli(
                        lux, latitude, windowDirection, isOutdoors, species.minDli,
                        monthlySunshineHours = monthlySunshine,
                        sunExposure = locSunExposure
                    )
                }
                if (monthlyDli.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Monthly DLI Projection", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))

                        val monthAbbrevs = remember { java.text.DateFormatSymbols.getInstance().shortMonths }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            monthlyDli.forEach { md ->
                                val bgColor = when (md.status) {
                                    com.itsabugnotafeature.planttracker.util.LightCalculator.DliStatus.ADEQUATE ->
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                    com.itsabugnotafeature.planttracker.util.LightCalculator.DliStatus.MARGINAL ->
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
                                    com.itsabugnotafeature.planttracker.util.LightCalculator.DliStatus.INSUFFICIENT ->
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                }
                                val isCurrentMonth = md.month == currentMonth
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(bgColor)
                                        .then(
                                            if (isCurrentMonth) Modifier.border(
                                                2.dp, MaterialTheme.colorScheme.onSecondaryContainer,
                                                RoundedCornerShape(4.dp)
                                            ) else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        monthAbbrevs[md.month - 1].take(1),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isCurrentMonth) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        // Summary text for problem months
                        val problemMonths = monthlyDli.filter {
                            it.status != com.itsabugnotafeature.planttracker.util.LightCalculator.DliStatus.ADEQUATE
                        }
                        if (problemMonths.isNotEmpty()) {
                            val insufficientMonths = monthlyDli.filter {
                                it.status == com.itsabugnotafeature.planttracker.util.LightCalculator.DliStatus.INSUFFICIENT
                            }
                            val marginalMonths = monthlyDli.filter {
                                it.status == com.itsabugnotafeature.planttracker.util.LightCalculator.DliStatus.MARGINAL
                            }

                            val summary = buildString {
                                if (insufficientMonths.isNotEmpty()) {
                                    val range = monthRangeStr(insufficientMonths.map { it.month }, monthAbbrevs)
                                    append("Low light $range")
                                }
                                if (marginalMonths.isNotEmpty()) {
                                    if (isNotEmpty()) append(" · ")
                                    val range = monthRangeStr(marginalMonths.map { it.month }, monthAbbrevs)
                                    append("Marginal $range")
                                }
                            }

                            val isCurrentlyBad = currentMonth in problemMonths.map { it.month }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isCurrentlyBad) {
                                    Icon(Icons.Default.Warning, contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.error)
                                }
                                Text(summary, style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrentlyBad) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f))
                            }

                            // Grow-light advisor
                            var showAdvisor by remember { mutableStateOf(false) }
                            OutlinedButton(
                                onClick = { showAdvisor = !showAdvisor },
                                modifier = Modifier.padding(top = 4.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (showAdvisor) "Hide advisor" else "Grow-light advisor",
                                    style = MaterialTheme.typography.labelSmall)
                            }

                            if (showAdvisor) {
                                GrowLightAdvisorSection(
                                    currentDli = monthlyDli.find { it.month == currentMonth }?.estimatedDli ?: 0f,
                                    requiredDli = species.minDli ?: 0f,
                                    placement = placement,
                                    speciesMinDli = species.minDli
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrowLightAdvisorSection(
    currentDli: Float,
    requiredDli: Float,
    placement: String?,
    speciesMinDli: Float?
) {
    val dliGap = (requiredDli - currentDli).coerceAtLeast(0f)
    val lightCategory = com.itsabugnotafeature.planttracker.util.GrowLightAdvisor.speciesLightCategory(speciesMinDli)
    val recommendation = remember(dliGap, placement, lightCategory) {
        com.itsabugnotafeature.planttracker.util.GrowLightAdvisor.recommend(dliGap, placement, lightCategory)
    }

    var haveLight by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var userDistance by remember { mutableStateOf("") }
    var userBeamAngle by remember { mutableStateOf("") }
    var userEfficiency by remember { mutableStateOf("") }
    var userWattage by remember { mutableStateOf("") }
    var userPpfd by remember { mutableStateOf("") }

    val textColor = MaterialTheme.colorScheme.onTertiaryContainer

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Grow-Light Advisor", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold, color = textColor)

            Text("DLI gap: %.1f mol/m²/d (need %.1f, getting ~%.1f)".format(dliGap, requiredDli, currentDli),
                style = MaterialTheme.typography.bodySmall, color = textColor)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !haveLight,
                    onClick = { haveLight = false },
                    label = { Text("Help me buy", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = haveLight,
                    onClick = { haveLight = true },
                    label = { Text("Check my light", style = MaterialTheme.typography.labelSmall) }
                )
            }

            val hasAdvancedInputs = userDistance.isNotBlank() || userBeamAngle.isNotBlank() ||
                userEfficiency.isNotBlank() || (haveLight && userWattage.isNotBlank())

            val inputs = com.itsabugnotafeature.planttracker.util.GrowLightAdvisor.UserInputs(
                distanceM = userDistance.toFloatOrNull(),
                beamAngleDeg = userBeamAngle.toFloatOrNull(),
                efficiencyUmolJ = userEfficiency.toFloatOrNull(),
                wattage = if (haveLight) userWattage.toFloatOrNull() else null
            )

            if (!haveLight) {
                Text("Suggested: ${recommendation.lightTypeSuggestion}",
                    style = MaterialTheme.typography.bodySmall, color = textColor)

                if (hasAdvancedInputs) {
                    val estimate = remember(dliGap, placement, inputs) {
                        com.itsabugnotafeature.planttracker.util.GrowLightAdvisor.detailedEstimate(dliGap, placement, inputs)
                    }
                    Text("PPFD needed: %.0f µmol/m²/s".format(estimate.ppfdAtPlant),
                        style = MaterialTheme.typography.bodySmall, color = textColor)
                    Text("Coverage: %.2f m² (%.0f cm radius)".format(estimate.coverageAreaM2, estimate.coverageRadiusM * 100),
                        style = MaterialTheme.typography.bodySmall, color = textColor)
                    Text("Wattage needed: ${estimate.wattageNeeded.first}–${estimate.wattageNeeded.last}W",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold, color = textColor)
                    Text("Runtime: ~%.0fh/day".format(estimate.runtimeHours),
                        style = MaterialTheme.typography.bodySmall, color = textColor)
                    Text(estimate.inputSummary,
                        style = MaterialTheme.typography.labelSmall,
                        fontStyle = FontStyle.Italic,
                        color = textColor.copy(alpha = 0.7f))
                } else {
                    Text("PPFD needed: ${recommendation.recommendedPpfdRange.first}–${recommendation.recommendedPpfdRange.last} µmol/m²/s at ${recommendation.distanceRange}",
                        style = MaterialTheme.typography.bodySmall, color = textColor)
                    Text("Approx. wattage: ${recommendation.suggestedWattageRange.first}–${recommendation.suggestedWattageRange.last}W",
                        style = MaterialTheme.typography.bodySmall, color = textColor)
                    Text("Runtime: ~${recommendation.runtimeHours}h/day",
                        style = MaterialTheme.typography.bodySmall, color = textColor)
                }
                Text(recommendation.purchaseTip,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = textColor.copy(alpha = 0.8f))
            }

            if (haveLight) {
                val knowPpfd = userPpfd.toFloatOrNull() != null && userPpfd.toFloatOrNull()!! > 0
                val knowWattage = userWattage.toFloatOrNull() != null && userWattage.toFloatOrNull()!! > 0

                if (knowPpfd) {
                    val ppfdVal = userPpfd.toFloatOrNull()!!
                    val calc = remember(dliGap, ppfdVal) {
                        com.itsabugnotafeature.planttracker.util.GrowLightAdvisor.calculateRuntime(dliGap, ppfdVal)
                    }
                    calc?.let {
                        Text("Required runtime: %.1fh/day (%.0f min)".format(it.requiredHours, it.requiredHours * 60),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold, color = textColor)
                        if (it.requiredHours > 16) {
                            Text("Very long runtime — consider a stronger light or moving plant closer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error)
                        }
                    }
                } else if (knowWattage) {
                    val estimate = remember(dliGap, placement, inputs) {
                        com.itsabugnotafeature.planttracker.util.GrowLightAdvisor.detailedEstimate(dliGap, placement, inputs)
                    }
                    Text("Estimated PPFD at plant: %.0f µmol/m²/s".format(estimate.ppfdAtPlant),
                        style = MaterialTheme.typography.bodySmall, color = textColor)
                    Text("Coverage: %.2f m² (%.0f cm radius)".format(estimate.coverageAreaM2, estimate.coverageRadiusM * 100),
                        style = MaterialTheme.typography.bodySmall, color = textColor)
                    Text("Required runtime: %.1fh/day".format(estimate.runtimeHours),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold, color = textColor)
                    if (estimate.runtimeHours > 16) {
                        Text("Very long runtime — consider a stronger light or moving plant closer",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error)
                    }
                    Text(estimate.inputSummary,
                        style = MaterialTheme.typography.labelSmall,
                        fontStyle = FontStyle.Italic,
                        color = textColor.copy(alpha = 0.7f))
                } else {
                    Text("Enter your light's PPFD or wattage below",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor.copy(alpha = 0.7f))
                }

                OutlinedTextField(
                    value = userPpfd,
                    onValueChange = { userPpfd = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("PPFD at plant (µmol/m²/s)") },
                    placeholder = { Text("From spec sheet") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall
                )

                if (userPpfd.isBlank()) {
                    Text("Don't know your PPFD? Enter wattage and distance below instead.",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.6f))
                }
            }

            Text(
                if (showAdvanced) "Hide advanced" else "Advanced options",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(top = 2.dp)
            )

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = userDistance,
                            onValueChange = { userDistance = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Distance (m)") },
                            placeholder = { Text(recommendation.distanceRange) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = userBeamAngle,
                            onValueChange = { userBeamAngle = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Beam angle (°)") },
                            placeholder = { Text("60") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = userEfficiency,
                            onValueChange = { userEfficiency = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Efficacy (µmol/J)") },
                            placeholder = { Text("2.0") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        if (haveLight) {
                            OutlinedTextField(
                                value = userWattage,
                                onValueChange = { userWattage = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Wattage (W)") },
                                placeholder = { Text("e.g. 30") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Text(
                        "Efficacy (µmol/J) is sometimes listed as PPE. Budget LEDs ~1.5, mid-range ~2.0, high-end ~2.5+. " +
                            "Beam angle is usually on the box — most panels are 60–120°.",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun LightBar(
    label: String,
    scaleMax: Float,
    rangeStart: Float?,
    rangeEnd: Float?,
    rangeLabel: String?,
    estimatedPeak: Float?,
    isPeakInRange: Boolean?
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
            rangeLabel?.let {
                Text(it, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(2.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            val totalWidth = maxWidth

            // Species range band
            if (rangeStart != null && rangeEnd != null) {
                val startFrac = (rangeStart / scaleMax).coerceIn(0f, 1f)
                val endFrac = (rangeEnd / scaleMax).coerceIn(startFrac, 1f)
                Box(
                    modifier = Modifier
                        .offset(x = totalWidth * startFrac)
                        .width((totalWidth * (endFrac - startFrac)).coerceAtLeast(2.dp))
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                )
            }

            // Estimated peak dot
            if (estimatedPeak != null) {
                val peakFrac = (estimatedPeak / scaleMax).coerceIn(0f, 1f)
                val peakInRange = isPeakInRange ?: true
                Box(
                    modifier = Modifier
                        .offset(x = totalWidth * peakFrac - 5.dp, y = 2.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (peakInRange) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                )
            }
        }

        // Lux bar legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estimatedPeak != null) {
                LegendItem(
                    color = if (isPeakInRange != false) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    text = "Est. peak ~${estimatedPeak.toInt()}"
                )
            }
            if (rangeStart != null) {
                LegendItem(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    text = "Species range"
                )
            }
        }
    }
}

@Composable
private fun LegendItem(
    color: androidx.compose.ui.graphics.Color,
    text: String,
    isLine: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = if (isLine) {
                Modifier.width(10.dp).height(2.dp).background(color)
            } else {
                Modifier.size(8.dp).clip(CircleShape).background(color)
            }
        )
        Text(text, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f))
    }
}

private fun monthRangeStr(months: List<Int>, abbrevs: Array<String>): String {
    if (months.isEmpty()) return ""
    val sorted = months.sorted()
    if (sorted.size == 12) return "all year"
    if (sorted.size == 1) return abbrevs[sorted.first() - 1]
    return "${abbrevs[sorted.first() - 1]}–${abbrevs[sorted.last() - 1]}"
}

@Composable
private fun LatestReadingsCard(
    readings: Map<String, FieldReading>,
    species: com.itsabugnotafeature.planttracker.data.entity.Species,
    plant: com.itsabugnotafeature.planttracker.data.entity.Plant,
    dateFormat: SimpleDateFormat
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Latest Readings", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))

            plant.lastWateredAt?.let { ts ->
                TimestampRow("Last Watered", ts, dateFormat)
            }
            plant.lastFertilizedAt?.let { ts ->
                TimestampRow("Last Fed", ts, dateFormat)
            }

            readings["moisture"]?.let { r ->
                val scaledMoisture = r.value * 10f
                val moistureLabel = when {
                    r.value <= 3f -> "dry"
                    r.value <= 6f -> "moist"
                    else -> "wet"
                }
                val displayValue = if (r.value == r.value.toInt().toFloat()) "${r.value.toInt()}" else "%.1f".format(r.value)
                ReadingRow("Moisture", "$displayValue ($moistureLabel)", r.measuredAt, dateFormat,
                    isOutOfRange = isOutOfRange(scaledMoisture, species.minSoilMoisture?.toFloat(), species.maxSoilMoisture?.toFloat()),
                    range = species.minSoilMoisture?.let { lo -> species.maxSoilMoisture?.let { hi -> "$lo–$hi%" } })
            }
            readings["ph"]?.let { r ->
                ReadingRow("pH", "%.1f".format(r.value), r.measuredAt, dateFormat,
                    isOutOfRange = isOutOfRange(r.value, species.minPh, species.maxPh),
                    range = species.minPh?.let { lo -> species.maxPh?.let { hi -> "%.1f–%.1f".format(lo, hi) } })
            }
            readings["humidity"]?.let { r ->
                ReadingRow("Humidity", "${r.value.toInt()}%", r.measuredAt, dateFormat,
                    isOutOfRange = isOutOfRange(r.value, species.minHumidity?.toFloat(), species.maxHumidity?.toFloat()),
                    range = species.minHumidity?.let { lo -> species.maxHumidity?.let { hi -> "$lo–$hi%" } })
            }
            readings["airTemp"]?.let { r ->
                ReadingRow("Air Temp", "${r.value}°C", r.measuredAt, dateFormat,
                    isOutOfRange = isOutOfRange(r.value, species.minTempC, species.maxTempC),
                    range = species.minTempC?.let { lo -> species.maxTempC?.let { hi -> "${lo}–${hi}°C" } })
            }
            readings["soilTemp"]?.let { r ->
                ReadingRow("Soil Temp", "${r.value}°C", r.measuredAt, dateFormat)
            }
            readings["height"]?.let { r ->
                ReadingRow("Height", "${r.value} cm", r.measuredAt, dateFormat)
            }
        }
    }
}

@Composable
private fun TimestampRow(label: String, timestamp: Long, dateFormat: SimpleDateFormat) {
    val days = ((System.currentTimeMillis() - timestamp) / (1000 * 60 * 60 * 24)).toInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.width(70.dp).padding(top = 2.dp))
        if (days == 0) {
            Text("Today", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
        } else {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
            val dayMonth = "%d %s".format(
                cal.get(java.util.Calendar.DAY_OF_MONTH),
                java.text.DateFormatSymbols.getInstance().shortMonths[cal.get(java.util.Calendar.MONTH)]
            )
            val year = cal.get(java.util.Calendar.YEAR).toString()
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                Text(dayMonth, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(year, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.4f))
            }
        }
    }
}

private fun isOutOfRange(value: Float, min: Float?, max: Float?): Boolean {
    if (min == null && max == null) return false
    if (min != null && value < min) return true
    if (max != null && value > max) return true
    return false
}

@Composable
private fun ReadingRow(
    label: String,
    value: String,
    measuredAt: Long,
    dateFormat: SimpleDateFormat,
    isOutOfRange: Boolean = false,
    range: String? = null,
    showTimestamp: Boolean = true
) {
    val valueColor = when {
        isOutOfRange -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val rangeColor = if (isOutOfRange) MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.width(66.dp).padding(top = 2.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isOutOfRange) FontWeight.Bold else FontWeight.Normal,
            color = valueColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(60.dp))
        Text(
            range?.let { if (isOutOfRange) "⚠ $it" else it } ?: "",
            style = MaterialTheme.typography.labelSmall,
            color = rangeColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).padding(top = 3.dp)
        )
        if (showTimestamp) {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = measuredAt }
            val dayMonth = "%d %s".format(
                cal.get(java.util.Calendar.DAY_OF_MONTH),
                java.text.DateFormatSymbols.getInstance().shortMonths[cal.get(java.util.Calendar.MONTH)]
            )
            val year = cal.get(java.util.Calendar.YEAR).toString()
            Column(horizontalAlignment = Alignment.End) {
                Text(dayMonth,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.4f))
                Text(year,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.3f))
            }
        }
    }
}

@Composable
private fun PetToxicityCard(species: com.itsabugnotafeature.planttracker.data.entity.Species) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Pets, contentDescription = null,
                    modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                Text("Pet Toxicity", style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
            }
            Text("Toxic to: ${species.petToxicAnimals?.replace(",", ", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer)
            species.toxicitySeverity?.let {
                Text("Severity: ${it.replaceFirstChar { c -> c.uppercase() }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer)
            }
            species.toxicitySymptoms?.let {
                Text("Symptoms: ${it.replace(",", ", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeasonalScheduleCard(schedule: SeasonalSchedule) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Seasonal Care Schedule",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SeasonalScheduleRow("Spring", schedule.spring, MaterialTheme.colorScheme.tertiary)
                    SeasonalScheduleRow("Summer", schedule.summer, MaterialTheme.colorScheme.primary)
                    SeasonalScheduleRow("Autumn", schedule.autumn, MaterialTheme.colorScheme.secondary)
                    SeasonalScheduleRow(
                        "Winter",
                        schedule.winter,
                        MaterialTheme.colorScheme.inversePrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeasonalScheduleRow(title: String, actions: List<SeasonalCareAction>, accent: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = accent
        )
        if (actions.isEmpty()) {
            Text(
                "—",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        } else {
            FlowRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actions.forEach { action ->
                    SeasonalCareChip(action, accent)
                }
            }
        }
    }
}

@Composable
private fun SeasonalCareChip(action: SeasonalCareAction, accent: Color) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                seasonalCareActionIcon(action.icon),
                contentDescription = action.label,
                modifier = Modifier.size(18.dp),
                tint = accent
            )
            Column {
                Text(
                    action.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                action.detail?.let { d ->
                    Text(
                        d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun seasonalCareActionIcon(key: String): ImageVector = when (key) {
    "water" -> Icons.Default.WaterDrop
    "fertilize" -> Icons.Default.Grass
    "bloom" -> Icons.Default.LocalFlorist
    "repot" -> Icons.Default.Park
    "prune" -> Icons.Default.ContentCut
    else -> Icons.Default.SwapHoriz
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CareRangesSection(species: com.itsabugnotafeature.planttracker.data.entity.Species) {
    var showSpeciesSheet by remember { mutableStateOf(false) }

    if (showSpeciesSheet) {
        SpeciesDetailSheet(species = species, onDismiss = { showSpeciesSheet = false })
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Care Ranges", style = MaterialTheme.typography.labelLarge)

        if (species.minLightLux != null || species.maxLightLux != null)
            InfoRow("Light", "${species.minLightLux ?: "?"}–${species.maxLightLux ?: "?"} lux")
        else species.lightLevel?.let { InfoRow("Light Level", "$it/10") }
        if (species.minDli != null || species.maxDli != null)
            InfoRow("DLI", "${species.minDli?.let { "%.1f".format(it) } ?: "?"}–${species.maxDli?.let { "%.1f".format(it) } ?: "?"} mol/m²/d")
        if (species.minTempC != null || species.maxTempC != null)
            InfoRow("Temperature", "${species.minTempC ?: "?"}–${species.maxTempC ?: "?"}°C")
        if (species.minSoilMoisture != null || species.maxSoilMoisture != null)
            InfoRow("Soil Moisture", "${species.minSoilMoisture ?: "?"}–${species.maxSoilMoisture ?: "?"}%")
        if (species.minPh != null || species.maxPh != null)
            InfoRow("pH", "${species.minPh ?: "?"}–${species.maxPh ?: "?"}")
        if (species.minHumidity != null || species.maxHumidity != null)
            InfoRow("Humidity", "${species.minHumidity ?: "?"}–${species.maxHumidity ?: "?"}%")
        else species.atmosphericHumidity?.let { InfoRow("Humidity Level", "$it/10") }

        val hasExtras = species.nativeRegion != null || species.family != null ||
            species.duration != null || species.category != null ||
            species.growthRate != null || species.maxHeightCm != null ||
            species.bloomMonths != null || species.growthDescription != null ||
            species.flowerColor != null || species.foliageColor != null ||
            species.leafRetention != null || species.ligneousType != null
        if (hasExtras) {
            TextButton(onClick = { showSpeciesSheet = true }) {
                Text("Species info")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SpeciesDetailSheet(
    species: com.itsabugnotafeature.planttracker.data.entity.Species,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val catalog = remember { com.itsabugnotafeature.planttracker.data.api.HouseplantCatalog.getInstance(context) }
    val baseName = remember(species.scientificName) {
        com.itsabugnotafeature.planttracker.data.api.stripVariety(species.scientificName)
    }
    val entry = remember(species.scientificName) {
        catalog.findByPid(species.scientificName)
            ?: baseName?.let { catalog.findByPid(it) }
    }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                species.imageUrl?.let { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(14.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(species.commonName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    Text(species.scientificName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val familyOrCategory = species.family?.let { fam ->
                        species.familyCommonName?.let { "$it ($fam)" } ?: fam
                    } ?: entry?.category
                    familyOrCategory?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (species.minLightLux != null || species.maxLightLux != null) {
                    SheetChip(Icons.Default.LightMode,
                        "${(species.minLightLux ?: 0) / 1000}–${(species.maxLightLux ?: 0) / 1000}k lux")
                } else entry?.minLight?.let { lo -> entry.maxLight?.let { hi ->
                    SheetChip(Icons.Default.LightMode, "${lo / 1000}–${hi / 1000}k lux")
                }}
                if (species.minTempC != null || species.maxTempC != null) {
                    SheetChip(Icons.Default.Warning,
                        "${species.minTempC?.toInt() ?: "?"}–${species.maxTempC?.toInt() ?: "?"}°C")
                } else entry?.minTemp?.let { lo -> entry.maxTemp?.let { hi ->
                    SheetChip(Icons.Default.Warning, "$lo–$hi°C")
                }}
                if (species.minHumidity != null || species.maxHumidity != null) {
                    SheetChip(Icons.Default.Warning,
                        "${species.minHumidity ?: "?"}–${species.maxHumidity ?: "?"}% humidity")
                } else entry?.minHumid?.let { lo -> entry.maxHumid?.let { hi ->
                    SheetChip(Icons.Default.Warning, "$lo–$hi% humidity")
                }}
                if (species.minSoilMoisture != null || species.maxSoilMoisture != null) {
                    SheetChip(Icons.Default.Warning,
                        "${species.minSoilMoisture ?: "?"}–${species.maxSoilMoisture ?: "?"}% soil")
                } else entry?.minSoilMoist?.let { lo -> entry.maxSoilMoist?.let { hi ->
                    SheetChip(Icons.Default.Warning, "$lo–$hi% soil")
                }}
                species.toxicity?.let { tox ->
                    val label = when (tox) {
                        "TOXIC" -> "Toxic"
                        "DO_NOT_INGEST" -> "Do not ingest"
                        "NON_TOXIC" -> "Non-toxic"
                        else -> tox.replaceFirstChar { it.uppercase() }
                    }
                    SheetChip(Icons.Default.Warning, label)
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            // Catalog descriptive fields (rich care instructions)
            entry?.blooming?.let { SheetDetailRow("Blooming", it) }
            entry?.color?.let { SheetDetailRow("Colors", it) }
            entry?.size?.let { SheetDetailRow("Size", it) }
            entry?.sunlight?.let { SheetDetailRow("Sunlight", it) }
            entry?.watering?.let { SheetDetailRow("Watering", it) }
            entry?.soil?.let { SheetDetailRow("Soil", it) }
            entry?.fertilization?.let { SheetDetailRow("Fertilization", it) }
            entry?.pruning?.let { SheetDetailRow("Pruning", it) }

            // DB-only species metadata
            (species.nativeRegion ?: entry?.origin?.takeIf { it.isNotBlank() })?.let {
                SheetDetailRow("Origin", it)
            }
            species.family?.let { f ->
                val display = species.familyCommonName?.let { "$it ($f)" } ?: f
                SheetDetailRow("Family", display)
            }
            species.duration?.let { SheetDetailRow("Duration", it.replaceFirstChar { c -> c.uppercase() }) }
            species.category?.let { SheetDetailRow("Category", it) }
            species.ligneousType?.let { SheetDetailRow("Type", it.replaceFirstChar { c -> c.uppercase() }) }
            species.growthRate?.let { SheetDetailRow("Growth Rate", it) }
            species.maxHeightCm?.let { SheetDetailRow("Max Height", "${it} cm") }
            species.flowerColor?.let { SheetDetailRow("Flower Color", it) }
            species.foliageColor?.let { SheetDetailRow("Foliage Color", it) }
            species.leafRetention?.let { SheetDetailRow("Evergreen", if (it) "Yes" else "No") }
            species.bloomMonths?.let { SheetDetailRow("Bloom Months", it) }
            species.growthDescription?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    val query = android.net.Uri.encode(species.commonName + " " + species.scientificName + " houseplant")
                    val intent = Intent(Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://www.google.com/search?q=$query&tbm=isch"))
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null,
                    modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Search images online")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SheetChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 1.dp)) {
        Icon(icon, contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        Spacer(Modifier.width(2.dp))
        Text(text, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
    }
}

@Composable
private fun SheetDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top) {
        Text(label, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(120.dp))
        Text(value, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface)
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
private class MeasurementTimelineEntry(
    val measurement: Measurement,
    val floweringLabel: String? = null
) : TimelineEntry(measurement.measuredAt, buildString {
    val parts = mutableListOf<String>()
    floweringLabel?.let { parts.add(it) }
    measurement.soilMoisture?.let { parts.add("Moisture: $it%") }
    measurement.light?.let { parts.add("Light: $it lux") }
    measurement.ph?.let { parts.add("pH: $it") }
    measurement.airTemperature?.let { parts.add("Air: ${it}°C") }
    measurement.soilTemperature?.let { parts.add("Soil: ${it}°C") }
    measurement.humidity?.let { parts.add("Humidity: ${it.toInt()}%") }
    measurement.notes?.let { parts.add(it) }
    append(parts.joinToString(" · "))
})
private class WateringTimelineEntry(
    val event: WateringEvent,
    fertNames: Map<Long, String> = emptyMap()
) : TimelineEntry(event.timestamp,
    when (event.type) {
        WateringEvent.TYPE_WATERED -> "Watered"
        WateringEvent.TYPE_FERTILIZED -> {
            val fertName = event.fertilizerId?.let { fertNames[it] }
            if (fertName != null) "Fertilized · $fertName" else "Fertilized"
        }
        else -> event.type
    }
)
private class GroupedWateringEntry(
    val events: List<WateringEvent>,
    ts: Long,
    fertNames: Map<Long, String> = emptyMap()
) : TimelineEntry(ts, buildString {
    val waterCount = events.count { it.type == WateringEvent.TYPE_WATERED }
    val fertEvents = events.filter { it.type == WateringEvent.TYPE_FERTILIZED }
    val fertCount = fertEvents.size
    val parts = mutableListOf<String>()
    if (waterCount > 0) parts.add("Watered ×$waterCount")
    if (fertCount > 0) {
        val distinctFerts = fertEvents.mapNotNull { it.fertilizerId?.let { id -> fertNames[id] } }.distinct()
        val fertLabel = if (distinctFerts.size == 1) "Fertilized ×$fertCount · ${distinctFerts[0]}"
                        else "Fertilized ×$fertCount"
        parts.add(fertLabel)
    }
    append(parts.joinToString(" · "))
})
private class FloweringTimelineEntry(val event: com.itsabugnotafeature.planttracker.data.entity.OccupantEvent) : TimelineEntry(event.timestamp,
    when (event.type) {
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BUD_APPEARED -> "Bud appeared"
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BLOOMED -> "Blooming"
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_FLOWER_ENDED -> "Flower ended"
        else -> event.type
    }
)
private class DayGroupEntry(
    val date: Long,
    val children: List<TimelineEntry>
) : TimelineEntry(date, "${children.size} entries")

private fun buildTimeline(
    measurements: List<Measurement>,
    wateringEvents: List<WateringEvent>,
    floweringOccupantEvents: List<com.itsabugnotafeature.planttracker.data.entity.OccupantEvent> = emptyList(),
    fertNames: Map<Long, String> = emptyMap()
): List<TimelineEntry> {
    val cal = java.util.Calendar.getInstance()
    fun dayKey(ts: Long): Long {
        cal.timeInMillis = ts
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    val floweringLabelMap = mapOf(
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BUD_APPEARED to "🌱 Bud appeared",
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BLOOMED to "🌸 Blooming",
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_FLOWER_ENDED to "🍂 Flower ended"
    )

    // Merge flowering events that share a timestamp with a measurement
    val usedFloweringIds = mutableSetOf<Long>()
    val measurementEntries = measurements.map { m ->
        val matchingFlowering = floweringOccupantEvents.find { fe ->
            kotlin.math.abs(fe.timestamp - m.measuredAt) < 2000 && fe.id !in usedFloweringIds
        }
        if (matchingFlowering != null) usedFloweringIds.add(matchingFlowering.id)
        MeasurementTimelineEntry(m, matchingFlowering?.let { floweringLabelMap[it.type] ?: it.type })
    }

    val rawEntries = mutableListOf<TimelineEntry>()
    measurementEntries.forEach { rawEntries.add(it) }
    wateringEvents.forEach { rawEntries.add(WateringTimelineEntry(it, fertNames)) }
    floweringOccupantEvents.filter { it.id !in usedFloweringIds }.forEach { rawEntries.add(FloweringTimelineEntry(it)) }

    val byDay = rawEntries.groupBy { dayKey(it.timestamp) }.toSortedMap(compareByDescending { it })

    val result = mutableListOf<TimelineEntry>()
    for ((_, dayEntries) in byDay) {
        val allWatering = dayEntries.filterIsInstance<WateringTimelineEntry>()
        val careEvents = allWatering.filter { it.event.type in setOf(WateringEvent.TYPE_WATERED, WateringEvent.TYPE_FERTILIZED) }
        val floweringEvents = dayEntries.filterIsInstance<FloweringTimelineEntry>()
        val measurementsInDay = dayEntries.filterIsInstance<MeasurementTimelineEntry>()

        if (measurementsInDay.size > 1) {
            measurementsInDay.sortedByDescending { it.timestamp }.forEach { result.add(it) }
        } else {
            measurementsInDay.forEach { result.add(it) }
        }

        floweringEvents.sortedByDescending { it.timestamp }.forEach { result.add(it) }

        if (careEvents.size > 2) {
            result.add(GroupedWateringEntry(careEvents.map { it.event }, careEvents.maxOf { it.timestamp }, fertNames))
        } else {
            careEvents.sortedByDescending { it.timestamp }.forEach { result.add(it) }
        }
    }

    return result
}

@Composable
private fun TimelineItem(
    entry: TimelineEntry,
    dateFormat: SimpleDateFormat,
    onDeleteMeasurement: (Measurement) -> Unit,
    onDeleteWateringEvent: (WateringEvent) -> Unit,
    onDeleteFloweringEvent: (com.itsabugnotafeature.planttracker.data.entity.OccupantEvent) -> Unit = {},
    onEditMeasurement: (Measurement) -> Unit = {},
    onEditFertilizer: (WateringEvent) -> Unit = {}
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
                    if (entry is MeasurementTimelineEntry) {
                        TextButton(onClick = {
                            onEditMeasurement(entry.measurement)
                            expanded = false
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = null,
                                modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    if (entry is WateringTimelineEntry && entry.event.type == WateringEvent.TYPE_FERTILIZED) {
                        TextButton(onClick = {
                            onEditFertilizer(entry.event)
                            expanded = false
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = null,
                                modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    if (entry !is GroupedWateringEntry) {
                        TextButton(onClick = {
                            when (entry) {
                                is MeasurementTimelineEntry -> onDeleteMeasurement(entry.measurement)
                                is WateringTimelineEntry -> onDeleteWateringEvent(entry.event)
                                is FloweringTimelineEntry -> onDeleteFloweringEvent(entry.event)
                                else -> {}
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
        stringResource(R.string.archive_never_had),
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
private fun MonthYearField(
    label: String,
    month: Int?,
    year: Int?,
    monthNames: List<String>,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    val displayText = if (month != null && year != null) {
        "${monthNames.getOrElse(month - 1) { "" }} $year"
    } else ""
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = displayText.ifBlank { "Tap to set" },
            onValueChange = {}, readOnly = true, enabled = false,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            trailingIcon = {
                if (month != null || year != null) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                    }
                }
            }
        )
        Box(modifier = Modifier.matchParentSize().clickable(onClick = onClick))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthYearPickerDialog(
    title: String,
    initialMonth: Int?,
    initialYear: Int?,
    monthNames: List<String>,
    onConfirm: (month: Int, year: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val currentYear = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    val yearRange = remember { (currentYear downTo currentYear - 30).toList() }
    var selectedMonth by remember { mutableStateOf(initialMonth ?: (java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1)) }
    var selectedYear by remember { mutableStateOf(initialYear ?: currentYear) }
    var monthExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ExposedDropdownMenuBox(expanded = monthExpanded,
                    onExpandedChange = { monthExpanded = it }, modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = monthNames.getOrElse(selectedMonth - 1) { "" },
                        onValueChange = {}, readOnly = true, label = { Text("Month") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true))
                    ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                        monthNames.forEachIndexed { idx, name ->
                            DropdownMenuItem(text = { Text(name) }, onClick = {
                                selectedMonth = idx + 1; monthExpanded = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = yearExpanded,
                    onExpandedChange = { yearExpanded = it }, modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = selectedYear.toString(),
                        onValueChange = {}, readOnly = true, label = { Text("Year") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true))
                    ExposedDropdownMenu(expanded = yearExpanded, onDismissRequest = { yearExpanded = false }) {
                        yearRange.forEach { yr ->
                            DropdownMenuItem(text = { Text(yr.toString()) }, onClick = {
                                selectedYear = yr; yearExpanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selectedMonth, selectedYear) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddLocationDialog(
    onDismiss: () -> Unit,
    onAdd: (room: String, spot: String?, isOutdoors: Boolean, sunExposure: String?, windowDirection: String?) -> Unit
) {
    LocationDialog(
        title = "Add Location",
        confirmLabel = "Add",
        showSunProfile = true,
        onDismiss = onDismiss,
        onConfirm = { room, spot, outdoors, sunExposure, windowDir ->
            val exposure = if (sunExposure == "000000000000000000000000") null else sunExposure
            onAdd(room, spot, outdoors, exposure, windowDir)
        }
    )
}

@Composable
private fun EditLocationDialog(
    location: com.itsabugnotafeature.planttracker.data.entity.Location,
    onDismiss: () -> Unit,
    onSave: (com.itsabugnotafeature.planttracker.data.entity.Location) -> Unit
) {
    LocationDialog(
        title = "Edit Location",
        confirmLabel = "Save",
        initialRoom = location.room,
        initialSpot = location.spot ?: "",
        initialOutdoors = location.isOutdoors,
        initialSunExposure = location.sunExposure ?: "000000000000000000000000",
        initialWindowDirection = location.windowDirection,
        showSunProfile = true,
        onDismiss = onDismiss,
        onConfirm = { room, spot, outdoors, sunExposure, windowDir ->
            val exposure = if (sunExposure == "000000000000000000000000") null else sunExposure
            onSave(location.copy(room = room, spot = spot, isOutdoors = outdoors, sunExposure = exposure, windowDirection = windowDir))
        }
    )
}

@Composable
private fun LocationDialog(
    title: String,
    confirmLabel: String,
    initialRoom: String = "",
    initialSpot: String = "",
    initialOutdoors: Boolean = false,
    initialSunExposure: String = "000000000000000000000000",
    initialWindowDirection: String? = null,
    showSunProfile: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (room: String, spot: String?, isOutdoors: Boolean, sunExposure: String, windowDirection: String?) -> Unit
) {
    var room by remember { mutableStateOf(initialRoom) }
    var spot by remember { mutableStateOf(initialSpot) }
    var outdoors by remember { mutableStateOf(initialOutdoors) }
    var sunExposure by remember { mutableStateOf(initialSunExposure.padEnd(24, '0').take(24)) }
    var windowDirection by remember { mutableStateOf(initialWindowDirection) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = room, onValueChange = { room = it },
                    label = { Text("Room *") }, singleLine = true,
                    placeholder = { Text("e.g. Office, Bedroom") })
                OutlinedTextField(value = spot, onValueChange = { spot = it },
                    label = { Text("Spot") }, singleLine = true,
                    placeholder = { Text("e.g. Windowsill, Bookshelf") })
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WbSunny, contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Text("Outdoors", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = outdoors, onCheckedChange = { outdoors = it })
                }
                Text(
                    if (outdoors) "Sun direction" else "Window facing",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                CompassRosePicker(
                    selected = windowDirection,
                    onSelected = { windowDirection = it }
                )
                if (showSunProfile || initialSunExposure != "000000000000000000000000") {
                    HorizontalDivider()
                    SunlightProfileEditor(
                        sunExposure = sunExposure,
                        onChanged = { sunExposure = it },
                        windowDirection = windowDirection
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (room.isNotBlank()) onConfirm(room.trim(), spot.trim().ifBlank { null }, outdoors, sunExposure, windowDirection) },
                enabled = room.isNotBlank()
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CompassRosePicker(
    selected: String?,
    onSelected: (String?) -> Unit
) {
    val context = LocalContext.current
    val compassReader = remember { CompassReader(context) }
    var showCompassOverlay by remember { mutableStateOf(false) }

    val directions = listOf(
        "N" to 0f, "NE" to 45f, "E" to 90f, "SE" to 135f,
        "S" to 180f, "SW" to 225f, "W" to 270f, "NW" to 315f
    )
    val roseSize = 110.dp
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(roseSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(roseSize),
            contentAlignment = Alignment.Center
        ) {
            if (compassReader.isAvailable) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                        .clickable { showCompassOverlay = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Explore,
                        contentDescription = "Use device compass",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
            directions.forEach { (dir, angleDeg) ->
                val angleRad = Math.toRadians(angleDeg.toDouble() - 90)
                val isCardinal = dir.length == 1
                val radius = if (isCardinal) 42f else 40f
                val chipSize = if (isCardinal) 30.dp else 28.dp
                val xOff = (radius * kotlin.math.cos(angleRad)).toFloat()
                val yOff = (radius * kotlin.math.sin(angleRad)).toFloat()
                val isSelected = selected == dir

                Box(
                    modifier = Modifier
                        .offset(x = xOff.dp, y = yOff.dp)
                        .size(chipSize)
                        .clip(CircleShape)
                        .background(if (isSelected) primaryColor else surfaceColor)
                        .clickable { onSelected(if (isSelected) null else dir) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dir,
                        style = if (isCardinal) MaterialTheme.typography.labelMedium
                            else MaterialTheme.typography.labelSmall,
                        color = if (isSelected) onPrimaryColor else textColor,
                        fontSize = if (isCardinal) 11.sp else 9.sp
                    )
                }
            }
        }
    }

    if (showCompassOverlay) {
        CompassOverlay(
            compassReader = compassReader,
            onDismiss = { showCompassOverlay = false },
            onConfirm = { direction ->
                onSelected(direction)
                showCompassOverlay = false
            }
        )
    }
}

@Composable
private fun CompassOverlay(
    compassReader: CompassReader,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var currentAzimuth by remember { mutableFloatStateOf(0f) }
    var currentAccuracy by remember { mutableIntStateOf(android.hardware.SensorManager.SENSOR_STATUS_UNRELIABLE) }
    var detectedDirection by remember { mutableStateOf("N") }

    val needsCalibration = currentAccuracy <= android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_LOW

    LaunchedEffect(Unit) {
        compassReader.readCompass().collectLatest { reading ->
            currentAzimuth = reading.azimuth
            currentAccuracy = reading.accuracy
            detectedDirection = reading.direction
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (needsCalibration) "Calibrate Compass" else "Point at Window")
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (needsCalibration) {
                    Text(
                        "Wave your phone in a figure-8 pattern to calibrate the compass.",
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "\u221E",
                        fontSize = 64.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Accuracy: ${CompassReader.accuracyDescription(currentAccuracy)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "Point the top of your phone toward the window.",
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier.size(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Explore,
                            contentDescription = null,
                            modifier = Modifier
                                .size(80.dp)
                                .rotate(-currentAzimuth),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        "${((currentAzimuth % 360 + 360) % 360).toInt()}° $detectedDirection",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(detectedDirection) },
                enabled = !needsCalibration
            ) {
                Text("Use $detectedDirection")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SunlightProfileEditor(
    sunExposure: String,
    onChanged: (String) -> Unit,
    windowDirection: String? = null
) {
    val context = LocalContext.current
    val latitude = remember {
        com.itsabugnotafeature.planttracker.data.api.ApiKeyStore.getUserLatitude(context)
    }

    val states = remember(sunExposure) {
        sunExposure.padEnd(24, '0').take(24).map { ch ->
            when (ch) {
                '1' -> SunState.PARTIAL
                '2' -> SunState.FULL
                else -> SunState.SHADE
            }
        }
    }

    val displayStart = 4
    val displayEnd = 22
    val slotCount = displayEnd - displayStart

    @Suppress("UNUSED_VARIABLE")
    var paintMode by remember { mutableStateOf<Char?>(null) }
    val currentExposure by rememberUpdatedState(sunExposure)
    val currentOnChanged by rememberUpdatedState(onChanged)

    val shadeColor = MaterialTheme.colorScheme.surfaceVariant
    val partialColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
    val fullColor = MaterialTheme.colorScheme.tertiary
    val labelDim = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val labelBright = MaterialTheme.colorScheme.onTertiary
    val curveColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)

    val radianceValues = remember(windowDirection, latitude) {
        val lc = com.itsabugnotafeature.planttracker.util.LightCalculator
        (displayStart until displayEnd).map { hour ->
            lc.solarRadianceAtHour(hour.toFloat() + 0.5f, windowDirection, latitude)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Sunlight Profile", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tap or drag: shade \u2192 partial \u2192 full",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            windowDirection?.let { dir ->
                Spacer(Modifier.width(8.dp))
                Text("($dir-facing)", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            val totalWidth = constraints.maxWidth.toFloat()

            fun hourForX(x: Float): Int {
                val raw = (x / totalWidth * slotCount).toInt()
                return (raw + displayStart).coerceIn(displayStart, displayEnd - 1)
            }

            androidx.compose.foundation.Canvas(
                modifier = Modifier.matchParentSize()
            ) {
                val w = size.width
                val h = size.height
                val path = androidx.compose.ui.graphics.Path()
                val steps = 100
                val lc = com.itsabugnotafeature.planttracker.util.LightCalculator
                for (i in 0..steps) {
                    val frac = i.toFloat() / steps
                    val hourF = displayStart + frac * (displayEnd - displayStart)
                    val v = lc.solarRadianceAtHour(hourF, windowDirection, latitude)
                    val x = frac * w
                    val y = h - v * h * 0.9f
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.lineTo(w, h)
                path.lineTo(0f, h)
                path.close()
                drawPath(path, curveColor)
            }

            Row(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startHour = hourForX(down.position.x)
                                val snap = currentExposure
                                val statesNow = snap.padEnd(24, '0').take(24).map { ch ->
                                    when (ch) { '1' -> SunState.PARTIAL; '2' -> SunState.FULL; else -> SunState.SHADE }
                                }
                                val currentState = statesNow[startHour]
                                val nextChar = when (currentState) {
                                    SunState.SHADE -> '1'
                                    SunState.PARTIAL -> '2'
                                    SunState.FULL -> '0'
                                }
                                paintMode = nextChar
                                val arr = snap.toCharArray()
                                arr[startHour] = nextChar
                                currentOnChanged(String(arr))

                                var lastHour = startHour
                                var lastStr = String(arr)
                                do {
                                    val event = awaitPointerEvent()
                                    val pos = event.changes.firstOrNull()?.position ?: break
                                    event.changes.forEach { it.consume() }
                                    val hour = hourForX(pos.x)
                                    if (hour != lastHour) {
                                        val latest = lastStr.toCharArray()
                                        latest[hour] = nextChar
                                        lastStr = String(latest)
                                        currentOnChanged(lastStr)
                                        lastHour = hour
                                    }
                                } while (event.changes.any { it.pressed })
                                paintMode = null
                            }
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                for (idx in 0 until slotCount) {
                    val hour = displayStart + idx
                    val state = states[hour]
                    val bgColor = when (state) {
                        SunState.SHADE -> shadeColor.copy(alpha = 0.6f)
                        SunState.PARTIAL -> partialColor
                        SunState.FULL -> fullColor
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(bgColor),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (hour % 2 == 0) {
                            Text(
                                text = "$hour",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state == SunState.SHADE) labelDim else labelBright,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        val summary = com.itsabugnotafeature.planttracker.util.LightCalculator.sunExposureSummary(sunExposure)
        if (summary != null) {
            Text(summary, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FullScreenPhotoViewer(
    photos: List<PlantPhoto>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, photos.lastIndex)) { photos.size }
        val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault()) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                Box(
                    modifier = Modifier.fillMaxSize().clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = File(photos[page].uri),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close",
                    tint = androidx.compose.ui.graphics.Color.White)
            }

            val currentPhoto = photos.getOrNull(pagerState.currentPage)
            if (currentPhoto != null) {
                val dateText = (currentPhoto.takenAt ?: currentPhoto.createdAt).let { dateFormat.format(java.util.Date(it)) }
                Text(
                    "${pagerState.currentPage + 1} / ${photos.size}  ·  $dateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditFertilizerDialog(
    fertilizers: List<com.itsabugnotafeature.planttracker.data.entity.Fertilizer>,
    currentFertilizerId: Long?,
    fertNames: Map<Long, String>,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf(currentFertilizerId) }
    val currentLabel = selectedId?.let { fertNames[it] } ?: "None"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Fertilizer") },
        text = {
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = currentLabel, onValueChange = {}, readOnly = true,
                    label = { Text("Fertilizer") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    fertilizers.forEach { fert ->
                        DropdownMenuItem(
                            text = { Text(fert.displayName) },
                            onClick = {
                                selectedId = fert.id
                                expanded = false
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selectedId?.let { onSelect(it) } },
                enabled = selectedId != null && selectedId != currentFertilizerId
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
