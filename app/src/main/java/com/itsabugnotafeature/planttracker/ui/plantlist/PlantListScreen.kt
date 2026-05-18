package com.itsabugnotafeature.planttracker.ui.plantlist

import android.graphics.ColorMatrix
import android.graphics.RenderEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.toMutableStateList
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.itsabugnotafeature.planttracker.R
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
private const val COOLDOWN_MS = 10 * 60 * 1000L
private const val LONG_PRESS_FILL_MS = 600
private const val DAY_MS = 1000L * 60 * 60 * 24

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantListScreen(
    viewModel: PlantListViewModel,
    onPlantClick: (Long) -> Unit,
    onAddPlant: () -> Unit,
    onTitleClick: () -> Unit = {},
    onSettings: () -> Unit = {},
    onSpeciesExplorer: () -> Unit = {},
    onInsights: () -> Unit = {},
    scrollToTop: Boolean = false
) {
    val allRoomGroups by viewModel.roomGroups.collectAsState()
    val allActivePlants by viewModel.activePlants.collectAsState()
    val allArchivedPlants by viewModel.archivedPlants.collectAsState()
    val rooms by viewModel.rooms.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(scrollToTop) {
        if (scrollToTop) {
            listState.animateScrollToItem(0)
        }
    }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showReorderSheet by remember { mutableStateOf(false) }
    var showRoomMeasurementDialog by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var batchMeasurementSession by remember { mutableStateOf<Pair<List<PlantUiState>, Long>?>(null) }
    val scope = rememberCoroutineScope()
    val collapsedRooms = viewModel.collapsedRooms

    val roomGroups = remember(allRoomGroups, viewModel.selectedRoom) {
        val room = viewModel.selectedRoom
        if (room == null) allRoomGroups
        else allRoomGroups.filter { it.roomKey == room }
    }

    val activePlants = remember(allActivePlants, viewModel.selectedRoom) {
        val room = viewModel.selectedRoom
        if (room == null) allActivePlants
        else allActivePlants.filter { it.room == room }
    }

    val archivedPlants = remember(allArchivedPlants, viewModel.selectedRoom) {
        val room = viewModel.selectedRoom
        if (room == null) allArchivedPlants
        else allArchivedPlants.filter { it.room == room }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    viewModel.roomMeasurementResult?.let { msg ->
        LaunchedEffect(msg) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearRoomMeasurementResult()
        }
    }
    viewModel.fertilizeError?.let { msg ->
        LaunchedEffect(msg) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFertilizeError()
        }
    }

    if (showReorderSheet) {
        RoomReorderSheet(
            rooms = rooms,
            onDismiss = { showReorderSheet = false },
            onSave = { newOrder ->
                viewModel.saveRoomOrder(newOrder)
                showReorderSheet = false
            }
        )
    }

    showRoomMeasurementDialog?.let { (room, spots) ->
        RoomMeasurementDialog(
            room = room,
            spots = spots,
            onDismiss = { showRoomMeasurementDialog = null },
            onSave = { spot, temp, humidity ->
                viewModel.addRoomMeasurement(room, spot, temp, humidity)
                showRoomMeasurementDialog = null
            },
            onSaveAndBatchMeasure = { spot, temp, humidity ->
                scope.launch {
                    val plants = viewModel.saveRoomMeasurementForBatch(room, spot, temp, humidity)
                    if (plants.isNotEmpty()) {
                        showRoomMeasurementDialog = null
                        batchMeasurementSession = plants to System.currentTimeMillis()
                    }
                }
            }
        )
    }

    batchMeasurementSession?.let { (plants, measuredAt) ->
        BatchMeasurementDialog(
            plants = plants,
            measuredAt = measuredAt,
            viewModel = viewModel,
            onDismiss = { batchMeasurementSession = null }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        viewModel.selectedRoom?.let { "Frond · $it" } ?: "Frond",
                        modifier = Modifier.clickable(onClick = onTitleClick)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    Box {
                        IconButton(onClick = { showFilterMenu = true }) {
                            Icon(
                                Icons.Default.FilterList,
                                contentDescription = "Filter by room",
                                tint = if (viewModel.selectedRoom != null)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        DropdownMenu(
                            expanded = showFilterMenu,
                            onDismissRequest = { showFilterMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All rooms") },
                                onClick = {
                                    viewModel.selectedRoom = null
                                    showFilterMenu = false
                                },
                                leadingIcon = if (viewModel.selectedRoom == null) {
                                    { Icon(Icons.Default.Check, contentDescription = null,
                                        modifier = Modifier.size(18.dp)) }
                                } else null
                            )
                            if (rooms.size >= 2) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Reorder rooms") },
                                    onClick = {
                                        showFilterMenu = false
                                        showReorderSheet = true
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.SwapVert, contentDescription = null,
                                            modifier = Modifier.size(18.dp))
                                    }
                                )
                                HorizontalDivider()
                            }
                            rooms.forEach { room ->
                                DropdownMenuItem(
                                    text = { Text(room) },
                                    onClick = {
                                        viewModel.selectedRoom = room
                                        showFilterMenu = false
                                    },
                                    leadingIcon = if (viewModel.selectedRoom == room) {
                                        { Icon(Icons.Default.Check, contentDescription = null,
                                            modifier = Modifier.size(18.dp)) }
                                    } else null
                                )
                            }
                        }
                    }
                    IconButton(onClick = onSpeciesExplorer) {
                        Icon(Icons.Default.Park, contentDescription = "Species Explorer")
                    }
                    IconButton(onClick = onInsights) {
                        Icon(Icons.Default.Assessment, contentDescription = "Collection Report")
                    }
                    IconButton(onClick = onAddPlant) {
                        Icon(Icons.Default.Add, contentDescription = "Add plant")
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        val hasAnyPlants = allActivePlants.isNotEmpty() || allArchivedPlants.isNotEmpty()
        if (!hasAnyPlants && viewModel.selectedRoom == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Text(
                        text = "Welcome to Frond",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Your personal plant tracker. Tap + to add your first plant.\n\n" +
                            "Get started:\n" +
                            "\u2022 Open Settings and add your OpenPlantbook and/or Trefle API keys for richer care data and web search\n" +
                            "\u2022 For AI features (health diagnosis, smart recommendations), enable Gemini Nano in your device's " +
                            "Settings \u2192 Developer Options \u2192 AICore, then visit Health Check in-app to download the model\n\n" +
                            "Things to know:\n" +
                            "\u2022 Tap the water drop to water; long-press it to fertilize\n" +
                            "\u2022 Measurements like soil moisture and light use real lux and percentage ranges \u2014 " +
                            "Frond will tell you if your readings are in or out of your plant's comfort zone\n" +
                            "\u2022 Care data is fetched automatically when you add a plant from the built-in catalog of 3000+ species\n" +
                            "\u2022 Explore the Species Explorer (leaf icon) to discover new plants that match your home's conditions",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Start,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.2
                    )
                }
            }
        } else if (activePlants.isEmpty() && archivedPlants.isEmpty() && viewModel.selectedRoom != null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "No plants in ${viewModel.selectedRoom}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { viewModel.selectedRoom = null }) {
                        Text("Clear filter")
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(roomGroups, key = { "room_${it.roomKey ?: "none"}" }) { group ->
                    val expanded = collapsedRooms[group.roomKey] != true
                    RoomContainerCard(
                        roomGroup = group,
                        expanded = expanded,
                        onToggleExpanded = {
                            collapsedRooms[group.roomKey] = expanded
                        },
                        onPlantClick = onPlantClick,
                        onWater = { viewModel.waterPlant(it) },
                        onFertilize = { viewModel.fertilizePlant(it) },
                        onRecordMeasurement = {
                            showRoomMeasurementDialog = (group.roomKey ?: group.room) to group.spots
                        }
                    )
                }
                if (archivedPlants.isNotEmpty()) {
                    item(key = "divider_archived") {
                        SectionDivider("Former Plants")
                    }
                    items(archivedPlants, key = { it.plantWithPhotos.plant.id }) { archived ->
                        ArchivedPlantCard(
                            plantWithPhotos = archived.plantWithPhotos,
                            onCardClick = { onPlantClick(archived.plantWithPhotos.plant.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomContainerCard(
    roomGroup: RoomGroup,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onPlantClick: (Long) -> Unit,
    onWater: (Long) -> Unit,
    onFertilize: (Long) -> Unit,
    onRecordMeasurement: () -> Unit
) {
    val borderColor = if (roomGroup.hasThirstyPlant)
        MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(onClick = onToggleExpanded)
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${roomGroup.plants.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = roomGroup.room,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (roomGroup.spots.size > 1) {
                    Text(
                        text = " · ${roomGroup.spots.size} spots",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (roomGroup.measuredToday) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer
                        )
                        .clickable(onClick = onRecordMeasurement),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (roomGroup.measuredToday) Icons.Default.Check else Icons.Default.Thermostat,
                        contentDescription = "Record measurement for ${roomGroup.room}",
                        modifier = Modifier.size(16.dp),
                        tint = if (roomGroup.measuredToday) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    val potGroups = remember(roomGroup.plants) {
                        val result = mutableListOf<List<PlantUiState>>()
                        val byPot = roomGroup.plants.groupBy { it.potName }
                        byPot.forEach { (potName, plants) ->
                            if (potName != null && plants.size > 1) {
                                result.add(plants)
                            } else {
                                plants.forEach { result.add(listOf(it)) }
                            }
                        }
                        result.sortedWith(
                            compareByDescending<List<PlantUiState>> { group -> group.any { it.needsWater } }
                                .thenBy { group -> group.first().spot ?: "" }
                                .thenBy { group -> group.first().placement ?: "" }
                                .thenBy { group -> group.first().speciesName ?: "" }
                        )
                    }

                    potGroups.forEachIndexed { groupIdx, group ->
                        if (groupIdx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                        }
                        if (group.size > 1 && group.first().potName != null) {
                            PotGroupSection(
                                potName = group.first().potName!!,
                                plants = group,
                                onPlantClick = onPlantClick,
                                onWater = onWater,
                                onFertilize = onFertilize
                            )
                        } else {
                            PlantRow(
                                uiState = group.first(),
                                onCardClick = { onPlantClick(group.first().plantWithPhotos.plant.id) },
                                onWater = { onWater(group.first().plantWithPhotos.plant.id) },
                                onFertilize = { onFertilize(group.first().plantWithPhotos.plant.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PotGroupSection(
    potName: String,
    plants: List<PlantUiState>,
    onPlantClick: (Long) -> Unit,
    onWater: (Long) -> Unit,
    onFertilize: (Long) -> Unit
) {
    val primary = plants.first()
    val primaryPlant = primary.plantWithPhotos.plant
    val showBirthdayHat = plants.any { it.isBirthday }
    val allPhotos = plants.flatMap { it.plantWithPhotos.photos }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isWaterCooldown by remember { mutableStateOf(false) }
    LaunchedEffect(primaryPlant.lastWateredAt) {
        primaryPlant.lastWateredAt?.let { ts ->
            val remaining = (ts + COOLDOWN_MS) - System.currentTimeMillis()
            if (remaining > 0) { isWaterCooldown = true; delay(remaining); isWaterCooldown = false }
            else isWaterCooldown = false
        }
    }
    var isFertCooldown by remember { mutableStateOf(false) }
    LaunchedEffect(primaryPlant.lastFertilizedAt) {
        primaryPlant.lastFertilizedAt?.let { ts ->
            val remaining = (ts + COOLDOWN_MS) - System.currentTimeMillis()
            if (remaining > 0) { isFertCooldown = true; delay(remaining); isFertCooldown = false }
            else isFertCooldown = false
        }
    }
    val fillProgress = remember { Animatable(0f) }
    var didFertilize by remember { mutableStateOf(false) }
    LaunchedEffect(isWaterCooldown, isFertCooldown) { fillProgress.snapTo(0f) }

    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val cooldownColor = MaterialTheme.colorScheme.secondaryContainer
    val fillColor = MaterialTheme.colorScheme.tertiary
    val iconTint = MaterialTheme.colorScheme.onPrimaryContainer
    val cooldownIconTint = MaterialTheme.colorScheme.onSecondaryContainer
    val showCheck = isWaterCooldown && isFertCooldown

    val accentColor = if (primary.needsWater) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerLow

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accentColor)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box {
                    PhotoGrid(photos = allPhotos, modifier = Modifier.size(72.dp), tileMultiple = true)
                    if (showBirthdayHat) {
                        Image(
                            painter = painterResource(R.drawable.ic_party_hat),
                            contentDescription = "Birthday!",
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "\uD83E\uDEB4 $potName",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    val now = System.currentTimeMillis()
                    val daysSinceWatered = primaryPlant.lastWateredAt?.let {
                        ((now - it) / DAY_MS).toInt()
                    }
                    val waterText = when {
                        daysSinceWatered == null -> "Never watered"
                        daysSinceWatered == 0 -> "Watered today"
                        daysSinceWatered == 1 -> "Watered yesterday"
                        else -> "Watered $daysSinceWatered days ago"
                    }
                    val todayStart = toStartOfDay(now)
                    val predictionText = primary.nextWateringMs?.let { nextMs ->
                        val nextDay = toStartOfDay(nextMs)
                        val calendarDaysAway = ((nextDay - todayStart) / DAY_MS).toInt()
                        when {
                            calendarDaysAway < -1 -> "Overdue by ${-calendarDaysAway}d"
                            calendarDaysAway < 0 -> "Overdue"
                            calendarDaysAway == 0 -> "Due today"
                            calendarDaysAway == 1 -> "Due tomorrow"
                            else -> "Next in ~${calendarDaysAway}d"
                        }
                    }
                    val statusParts = mutableListOf(waterText)
                    predictionText?.let { statusParts.add(it) }
                    Text(
                        text = statusParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (showCheck) cooldownColor else containerColor)
                        .drawBehind {
                            if (fillProgress.value > 0f) {
                                val fillHeight = size.height * fillProgress.value
                                drawRect(fillColor, Offset(0f, size.height - fillHeight), Size(size.width, fillHeight))
                            }
                        }
                        .then(
                            if (showCheck) Modifier
                            else Modifier.pointerInput(isWaterCooldown, isFertCooldown) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        didFertilize = false
                                        val pressStartNanos = System.nanoTime()
                                        val fillJob = scope.launch {
                                            fillProgress.snapTo(0f)
                                            fillProgress.animateTo(1f, tween(LONG_PRESS_FILL_MS))
                                        }
                                        val up = waitForUpOrCancellation()
                                        up?.consume()
                                        fillJob.cancel()
                                        val heldMs = (System.nanoTime() - pressStartNanos) / 1_000_000
                                        if (up != null && heldMs >= LONG_PRESS_FILL_MS && !isFertCooldown) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onFertilize(primaryPlant.id)
                                            didFertilize = true
                                        } else if (up != null && !didFertilize && !isWaterCooldown) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onWater(primaryPlant.id)
                                        }
                                        scope.launch { fillProgress.animateTo(0f, tween(200)) }
                                    }
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            showCheck -> Icons.Default.Check
                            isWaterCooldown -> Icons.Default.Eco
                            else -> Icons.Default.WaterDrop
                        },
                        contentDescription = when {
                            showCheck -> "On cooldown"
                            isWaterCooldown -> "Tap to fertilize"
                            else -> "Tap to water, hold to fertilize"
                        },
                        tint = if (showCheck) cooldownIconTint else iconTint
                    )
                }
            }
            plants.forEach { uiState ->
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp, end = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlantClick(uiState.plantWithPhotos.plant.id) }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.plantWithPhotos.species.scientificName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = uiState.plantWithPhotos.species.commonName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PlantRow(
    uiState: PlantUiState,
    onCardClick: () -> Unit,
    onWater: () -> Unit,
    onFertilize: () -> Unit
) {
    val plant = uiState.plantWithPhotos.plant
    val plantWithPhotos = uiState.plantWithPhotos
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isWaterCooldown by remember { mutableStateOf(false) }
    LaunchedEffect(plant.lastWateredAt) {
        plant.lastWateredAt?.let { ts ->
            val remaining = (ts + COOLDOWN_MS) - System.currentTimeMillis()
            if (remaining > 0) { isWaterCooldown = true; delay(remaining); isWaterCooldown = false }
            else isWaterCooldown = false
        }
    }

    var isFertCooldown by remember { mutableStateOf(false) }
    LaunchedEffect(plant.lastFertilizedAt) {
        plant.lastFertilizedAt?.let { ts ->
            val remaining = (ts + COOLDOWN_MS) - System.currentTimeMillis()
            if (remaining > 0) { isFertCooldown = true; delay(remaining); isFertCooldown = false }
            else isFertCooldown = false
        }
    }

    val fillProgress = remember { Animatable(0f) }
    var didFertilize by remember { mutableStateOf(false) }

    LaunchedEffect(isWaterCooldown, isFertCooldown) {
        fillProgress.snapTo(0f)
    }

    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val cooldownColor = MaterialTheme.colorScheme.secondaryContainer
    val fillColor = MaterialTheme.colorScheme.tertiary
    val iconTint = MaterialTheme.colorScheme.onPrimaryContainer
    val cooldownIconTint = MaterialTheme.colorScheme.onSecondaryContainer
    val showCheck = isWaterCooldown && isFertCooldown

    val accentColor = if (uiState.needsWater) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerLow

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onCardClick)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accentColor)
        )
        Row(
            modifier = Modifier.padding(12.dp).weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                PhotoGrid(photos = plantWithPhotos.photos, modifier = Modifier.size(72.dp))
                if (uiState.isBirthday) {
                    Image(
                        painter = painterResource(R.drawable.ic_party_hat),
                        contentDescription = "Birthday!",
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(plantWithPhotos.species.scientificName, style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(plantWithPhotos.species.commonName, style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    if (uiState.isOutdoors) {
                        Icon(Icons.Default.WbSunny, contentDescription = "Outdoors",
                            modifier = Modifier.padding(start = 4.dp).size(14.dp),
                            tint = MaterialTheme.colorScheme.tertiary)
                    }
                    uiState.spot?.let { sp ->
                        Text(" · $sp", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!uiState.isMultiOccupant) {
                        uiState.potName?.let { pn ->
                            Text(" · \uD83E\uDEB4 $pn", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                val now = System.currentTimeMillis()
                val daysSinceWatered = plant.lastWateredAt?.let {
                    ((now - it) / DAY_MS).toInt()
                }
                val daysSinceFertilized = plant.lastFertilizedAt?.let {
                    ((now - it) / DAY_MS).toInt()
                }

                val waterText = when {
                    daysSinceWatered == null -> "Never watered"
                    daysSinceWatered == 0 -> "Watered today"
                    daysSinceWatered == 1 -> "Watered yesterday"
                    else -> "Watered $daysSinceWatered days ago"
                }
                val fertText = when {
                    daysSinceFertilized == null -> null
                    daysSinceFertilized == 0 -> "Fed today"
                    daysSinceFertilized == 1 -> "Fed yesterday"
                    else -> "Fed ${daysSinceFertilized}d ago"
                }

                val todayStart = toStartOfDay(now)
                val predictionText = uiState.nextWateringMs?.let { nextMs ->
                    val nextDay = toStartOfDay(nextMs)
                    val calendarDaysAway = ((nextDay - todayStart) / DAY_MS).toInt()
                    when {
                        calendarDaysAway < -1 -> "Overdue by ${-calendarDaysAway}d"
                        calendarDaysAway < 0 -> "Overdue"
                        calendarDaysAway == 0 -> "Due today"
                        calendarDaysAway == 1 -> "Due tomorrow"
                        else -> "Next in ~${calendarDaysAway}d"
                    }
                }

                val statusParts = mutableListOf(waterText)
                predictionText?.let { statusParts.add(it) }
                fertText?.let { statusParts.add(it) }
                val statusText = statusParts.joinToString(" · ")

                val isOverdue = uiState.nextWateringMs?.let { toStartOfDay(it) <= todayStart } ?: false
                val statusColor = when {
                    daysSinceWatered == null -> MaterialTheme.colorScheme.tertiary
                    isOverdue -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = statusColor
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (showCheck) cooldownColor else containerColor)
                    .drawBehind {
                        if (fillProgress.value > 0f) {
                            val fillHeight = size.height * fillProgress.value
                            drawRect(
                                color = fillColor,
                                topLeft = Offset(0f, size.height - fillHeight),
                                size = Size(size.width, fillHeight)
                            )
                        }
                    }
                    .then(
                        if (showCheck) Modifier
                        else Modifier.pointerInput(isWaterCooldown, isFertCooldown) {
                            awaitPointerEventScope {
                                while (true) {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    didFertilize = false
                                    val pressStartNanos = System.nanoTime()

                                    val fillJob = scope.launch {
                                        fillProgress.snapTo(0f)
                                        fillProgress.animateTo(1f, tween(LONG_PRESS_FILL_MS))
                                    }

                                    val up = waitForUpOrCancellation()
                                    up?.consume()
                                    fillJob.cancel()

                                    val heldMs = (System.nanoTime() - pressStartNanos) / 1_000_000

                                    if (up != null && heldMs >= LONG_PRESS_FILL_MS && !isFertCooldown) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onFertilize()
                                        didFertilize = true
                                    } else if (up != null && !didFertilize && !isWaterCooldown) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onWater()
                                    }

                                    scope.launch { fillProgress.animateTo(0f, tween(200)) }
                                }
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        showCheck -> Icons.Default.Check
                        isWaterCooldown -> Icons.Default.Eco
                        else -> Icons.Default.WaterDrop
                    },
                    contentDescription = when {
                        showCheck -> "On cooldown"
                        isWaterCooldown -> "Tap to fertilize"
                        else -> "Tap to water, hold to fertilize"
                    },
                    tint = if (showCheck) cooldownIconTint else iconTint
                )
            }
        }
    }
}

@Composable
private fun ArchivedPlantCard(
    plantWithPhotos: PlantWithPhotos,
    onCardClick: () -> Unit
) {
    val plant = plantWithPhotos.plant
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val greyscaleEffect = remember {
        RenderEffect.createColorFilterEffect(
            android.graphics.ColorMatrixColorFilter(
                ColorMatrix().apply { setSaturation(0f) }
            )
        ).asComposeRenderEffect()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .graphicsLayer { renderEffect = greyscaleEffect }
            .clickable(onClick = onCardClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PhotoGrid(photos = plantWithPhotos.photos, modifier = Modifier.size(80.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(plantWithPhotos.species.scientificName, style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(plantWithPhotos.species.commonName, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = plant.archivedAt?.let { "Removed ${dateFormat.format(Date(it))}" } ?: "Removed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionDivider(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(label, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PhotoGrid(photos: List<PlantPhoto>, modifier: Modifier = Modifier, tileMultiple: Boolean = false) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        when {
            photos.isEmpty() -> {
                Icon(Icons.Default.Eco, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
            }
            !tileMultiple || photos.size == 1 -> {
                val pick = photos.sortedByDescending { it.takenAt ?: it.createdAt }
                    .take(3).random()
                AsyncImage(model = File(pick.uri), contentDescription = null,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            else -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(model = File(photos[0].uri), contentDescription = null,
                        modifier = Modifier.weight(2f).fillMaxHeight(), contentScale = ContentScale.Crop)
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AsyncImage(model = File(photos[1].uri), contentDescription = null,
                            modifier = Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Crop)
                        if (photos.size >= 3) {
                            AsyncImage(model = File(photos[2].uri), contentDescription = null,
                                modifier = Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Crop)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomMeasurementDialog(
    room: String,
    spots: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (spot: String?, temperature: Float?, humidity: Float?) -> Unit,
    onSaveAndBatchMeasure: (spot: String?, temperature: Float?, humidity: Float?) -> Unit
) {
    var temperature by remember { mutableStateOf("") }
    var humidity by remember { mutableStateOf("") }
    var selectedSpot by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record for $room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (spots.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = selectedSpot == null,
                            onClick = { selectedSpot = null },
                            label = { Text("All spots") }
                        )
                        spots.forEach { spot ->
                            FilterChip(
                                selected = selectedSpot == spot,
                                onClick = { selectedSpot = spot },
                                label = { Text(spot) }
                            )
                        }
                    }
                } else {
                    Text(
                        "Applies to all plants in this room",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = temperature,
                    onValueChange = { temperature = it },
                    label = { Text("Air Temperature (°C)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = humidity,
                    onValueChange = { humidity = it },
                    label = { Text("Humidity (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val hasValues = temperature.toFloatOrNull() != null || humidity.toFloatOrNull() != null
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasValues) {
                    TextButton(
                        onClick = {
                            onSaveAndBatchMeasure(selectedSpot, temperature.toFloatOrNull(), humidity.toFloatOrNull())
                        }
                    ) { Text("Save & Batch Measure") }
                }
                TextButton(
                    onClick = {
                        if (hasValues) {
                            onSave(selectedSpot, temperature.toFloatOrNull(), humidity.toFloatOrNull())
                        } else {
                            onDismiss()
                        }
                    }
                ) { Text(if (hasValues) "Save" else "Dismiss") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private data class BatchPlantFields(
    val soilMoisture: String = "",
    val light: String = "",
    val ph: String = "",
    val height: String = "",
    val airTemperature: String = "",
    val soilTemperature: String = "",
    val humidity: String = "",
    val floweringEvent: String? = null,
    val notes: String = ""
) {
    fun hasAnyReading(): Boolean =
        soilMoisture.toFloatOrNull() != null ||
            light.toFloatOrNull() != null ||
            ph.toFloatOrNull() != null ||
            height.toFloatOrNull() != null ||
            airTemperature.toFloatOrNull() != null ||
            soilTemperature.toFloatOrNull() != null ||
            humidity.toFloatOrNull() != null ||
            floweringEvent != null ||
            notes.isNotBlank()
}

@Composable
private fun BatchMeasurementDialog(
    plants: List<PlantUiState>,
    measuredAt: Long,
    viewModel: PlantListViewModel,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val fieldsByPlant = remember(plants, measuredAt) { mutableStateMapOf<Long, BatchPlantFields>() }
    var currentIndex by remember(plants, measuredAt) { mutableIntStateOf(0) }
    var showSummary by remember(plants, measuredAt) { mutableStateOf(false) }
    var savedCount by remember(plants, measuredAt) { mutableIntStateOf(0) }

    fun fieldsFor(plantId: Long): BatchPlantFields =
        fieldsByPlant[plantId] ?: BatchPlantFields()

    fun updateFields(plantId: Long, transform: (BatchPlantFields) -> BatchPlantFields) {
        fieldsByPlant[plantId] = transform(fieldsFor(plantId))
    }

    if (showSummary) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Batch complete") },
            text = {
                Text("$savedCount measurements saved out of ${plants.size} plants")
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        )
    } else {
        val uiState = plants[currentIndex]
        val plantId = uiState.plantWithPhotos.plant.id
        val pw = uiState.plantWithPhotos
        val fields = fieldsFor(plantId)

        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val photo = pw.photos.firstOrNull()
                    if (photo != null) {
                        AsyncImage(
                            model = File(photo.uri),
                            contentDescription = null,
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pw.species.commonName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${currentIndex + 1} of ${plants.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BatchField("Soil Moisture (1–10, dry → wet)", fields.soilMoisture) { v ->
                        updateFields(plantId) { it.copy(soilMoisture = v) }
                    }
                    BatchField("Light (0–2000, dark → bright)", fields.light) { v ->
                        updateFields(plantId) { it.copy(light = v) }
                    }
                    BatchField("pH (3.5–8, acidic → alkaline)", fields.ph) { v ->
                        updateFields(plantId) { it.copy(ph = v) }
                    }
                    BatchField("Height (cm)", fields.height) { v ->
                        updateFields(plantId) { it.copy(height = v) }
                    }
                    BatchField("Air Temperature (°C)", fields.airTemperature) { v ->
                        updateFields(plantId) { it.copy(airTemperature = v) }
                    }
                    BatchField("Soil Temperature (°C)", fields.soilTemperature) { v ->
                        updateFields(plantId) { it.copy(soilTemperature = v) }
                    }
                    BatchField("Humidity (0–100%)", fields.humidity) { v ->
                        updateFields(plantId) { it.copy(humidity = v) }
                    }
                    BatchFloweringField(
                        currentState = fields.floweringEvent,
                        onStateChange = { v -> updateFields(plantId) { it.copy(floweringEvent = v) } }
                    )
                    OutlinedTextField(
                        value = fields.notes,
                        onValueChange = { v -> updateFields(plantId) { it.copy(notes = v) } },
                        label = { Text("Notes") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        scope.launch {
                            val f = fieldsFor(plantId)
                            if (f.hasAnyReading()) {
                                viewModel.saveBatchMeasurement(
                                    plantId = plantId,
                                    measuredAt = measuredAt,
                                    soilMoisture = f.soilMoisture.toFloatOrNull(),
                                    light = f.light.toFloatOrNull(),
                                    ph = f.ph.toFloatOrNull(),
                                    height = f.height.toFloatOrNull(),
                                    airTemperature = f.airTemperature.toFloatOrNull(),
                                    soilTemperature = f.soilTemperature.toFloatOrNull(),
                                    humidity = f.humidity.toFloatOrNull(),
                                    floweringEvent = f.floweringEvent,
                                    notes = f.notes.takeIf { it.isNotBlank() }
                                )
                                savedCount++
                            }
                            if (currentIndex >= plants.lastIndex) {
                                showSummary = true
                            } else {
                                currentIndex++
                            }
                        }
                    }) {
                        Text(if (currentIndex >= plants.lastIndex) "Save" else "Next")
                    }
                    TextButton(onClick = {
                        if (currentIndex >= plants.lastIndex) {
                            showSummary = true
                        } else {
                            currentIndex++
                        }
                    }) { Text("Skip") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSummary = true }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun BatchField(label: String, value: String, onValueChange: (String) -> Unit) {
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
private fun BatchFloweringField(currentState: String?, onStateChange: (String?) -> Unit) {
    val displayValue = when (currentState) {
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BUD_APPEARED -> "\uD83C\uDF31 Bud appeared"
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BLOOMED -> "\uD83C\uDF38 Blooming"
        com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_FLOWER_ENDED -> "\uD83C\uDF42 Flower ended"
        else -> "None"
    }
    fun cycleState() {
        val next = when (currentState) {
            null -> com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BUD_APPEARED
            com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BUD_APPEARED -> com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BLOOMED
            com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_BLOOMED -> com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_FLOWER_ENDED
            com.itsabugnotafeature.planttracker.data.entity.OccupantEvent.TYPE_FLOWER_ENDED -> null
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomReorderSheet(
    rooms: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val order = remember(rooms) { rooms.toMutableStateList() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(
                "Reorder rooms",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            order.forEachIndexed { index, room ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(vertical = 4.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val item = order.removeAt(index)
                                    order.add(index - 1, item)
                                }
                            },
                            enabled = index > 0,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up",
                                modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = {
                                if (index < order.lastIndex) {
                                    val item = order.removeAt(index)
                                    order.add(index + 1, item)
                                }
                            },
                            enabled = index < order.lastIndex,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down",
                                modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(room, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onSave(order.toList()) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Done") }
        }
    }
}
