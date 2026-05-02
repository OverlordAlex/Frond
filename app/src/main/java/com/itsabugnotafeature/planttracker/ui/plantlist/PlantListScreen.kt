package com.itsabugnotafeature.planttracker.ui.plantlist

import android.graphics.ColorMatrix
import android.graphics.RenderEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

private const val COOLDOWN_MS = 10 * 60 * 1000L
private const val LONG_PRESS_FILL_MS = 600
private const val DAY_MS = 1000L * 60 * 60 * 24

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantListScreen(
    viewModel: PlantListViewModel,
    onPlantClick: (Long) -> Unit,
    onAddPlant: () -> Unit
) {
    val activePlants by viewModel.activePlants.collectAsState()
    val archivedPlants by viewModel.archivedPlants.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Plants") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    IconButton(onClick = onAddPlant) {
                        Icon(Icons.Default.Add, contentDescription = "Add plant")
                    }
                }
            )
        }
    ) { padding ->
        if (activePlants.isEmpty() && archivedPlants.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No plants yet.\nTap the + button to add your first plant!",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(activePlants, key = { it.plantWithPhotos.plant.id }) { uiState ->
                    ActivePlantCard(
                        uiState = uiState,
                        onCardClick = { onPlantClick(uiState.plantWithPhotos.plant.id) },
                        onWater = { viewModel.waterPlant(uiState.plantWithPhotos.plant.id) },
                        onFertilize = { viewModel.fertilizePlant(uiState.plantWithPhotos.plant.id) }
                    )
                }
                if (archivedPlants.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f))
                            Text("Former Plants", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider(modifier = Modifier.weight(1f))
                        }
                    }
                    items(archivedPlants, key = { it.plant.id }) { plantWithPhotos ->
                        ArchivedPlantCard(
                            plantWithPhotos = plantWithPhotos,
                            onCardClick = { onPlantClick(plantWithPhotos.plant.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivePlantCard(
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

    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val cooldownColor = MaterialTheme.colorScheme.secondaryContainer
    val fillColor = MaterialTheme.colorScheme.tertiary
    val iconTint = MaterialTheme.colorScheme.onPrimaryContainer
    val cooldownIconTint = MaterialTheme.colorScheme.onSecondaryContainer
    val showCheck = isWaterCooldown && isFertCooldown

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(plantWithPhotos.species.commonName, style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    uiState.locationLabel?.let { loc ->
                        Text(" · $loc", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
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

                val predictionText = uiState.nextWateringMs?.let { nextMs ->
                    val daysUntil = ((nextMs - now) / DAY_MS.toFloat())
                    when {
                        daysUntil < -1 -> "Overdue by ${(-daysUntil).toInt()}d"
                        daysUntil < 0 -> "Due today"
                        daysUntil < 1 -> "Due tomorrow"
                        else -> "Next in ~${daysUntil.toInt()}d"
                    }
                }

                val statusParts = mutableListOf(waterText)
                predictionText?.let { statusParts.add(it) }
                fertText?.let { statusParts.add(it) }
                val statusText = statusParts.joinToString(" · ")

                val isOverdue = uiState.nextWateringMs?.let { it < now } ?: false
                val statusColor = when {
                    daysSinceWatered == null -> MaterialTheme.colorScheme.tertiary
                    isOverdue -> MaterialTheme.colorScheme.tertiary
                    daysSinceWatered > 3 -> MaterialTheme.colorScheme.onSurfaceVariant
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
                    .pointerInput(isWaterCooldown, isFertCooldown) {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                didFertilize = false

                                val fillJob = scope.launch {
                                    fillProgress.snapTo(0f)
                                    fillProgress.animateTo(1f, tween(LONG_PRESS_FILL_MS))
                                    if (!isFertCooldown) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onFertilize()
                                        didFertilize = true
                                    }
                                }

                                val up = waitForUpOrCancellation()
                                up?.consume()
                                fillJob.cancel()

                                if (up != null && !didFertilize && !isWaterCooldown) {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onWater()
                                }

                                scope.launch { fillProgress.animateTo(0f, tween(200)) }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (showCheck) Icons.Default.Check else Icons.Default.WaterDrop,
                    contentDescription = if (showCheck) "On cooldown" else "Tap to water, hold to fertilize",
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
            .padding(horizontal = 16.dp, vertical = 4.dp)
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
private fun PhotoGrid(photos: List<PlantPhoto>, modifier: Modifier = Modifier) {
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
            photos.size == 1 -> {
                AsyncImage(model = File(photos[0].uri), contentDescription = null,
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
