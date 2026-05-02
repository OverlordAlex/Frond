package com.itsabugnotafeature.planttracker.ui.plantlist

import android.graphics.ColorMatrix
import android.graphics.RenderEffect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val WATER_COOLDOWN_MS = 10 * 60 * 1000L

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
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddPlant) {
                Icon(Icons.Default.Add, contentDescription = "Add plant")
            }
        }
    ) { padding ->
        if (activePlants.isEmpty() && archivedPlants.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No plants yet.\nTap + to add your first plant!",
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
                items(activePlants, key = { it.plant.id }) { plantWithPhotos ->
                    ActivePlantCard(
                        plantWithPhotos = plantWithPhotos,
                        onCardClick = { onPlantClick(plantWithPhotos.plant.id) },
                        onWater = { viewModel.waterPlant(plantWithPhotos.plant.id) },
                        onFertilize = { viewModel.fertilizePlant(plantWithPhotos.plant.id) }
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
                            Text("Removed Plants", style = MaterialTheme.typography.labelMedium,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActivePlantCard(
    plantWithPhotos: PlantWithPhotos,
    onCardClick: () -> Unit,
    onWater: () -> Unit,
    onFertilize: () -> Unit
) {
    val plant = plantWithPhotos.plant
    val haptic = LocalHapticFeedback.current

    var isOnCooldown by remember { mutableStateOf(false) }
    LaunchedEffect(plant.lastWateredAt) {
        plant.lastWateredAt?.let { lastWatered ->
            val remaining = (lastWatered + WATER_COOLDOWN_MS) - System.currentTimeMillis()
            if (remaining > 0) {
                isOnCooldown = true
                delay(remaining)
                isOnCooldown = false
            } else {
                isOnCooldown = false
            }
        }
    }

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
                Text(plant.scientificName, style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(plant.commonName, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                val daysSinceWatered = plant.lastWateredAt?.let {
                    ((System.currentTimeMillis() - it) / (1000L * 60 * 60 * 24)).toInt()
                }
                Text(
                    text = when {
                        daysSinceWatered == null -> "Never watered"
                        daysSinceWatered == 0 -> "Watered today"
                        daysSinceWatered == 1 -> "Watered yesterday"
                        else -> "Watered $daysSinceWatered days ago"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        daysSinceWatered == null || daysSinceWatered > 7 -> MaterialTheme.colorScheme.error
                        daysSinceWatered > 3 -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = {
                            if (!isOnCooldown) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onWater()
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onFertilize()
                        }
                    )
                    .background(
                        if (isOnCooldown) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    )
                    .padding(10.dp)
            ) {
                Icon(
                    imageVector = if (isOnCooldown) Icons.Default.Check else Icons.Default.WaterDrop,
                    contentDescription = if (isOnCooldown) "Recently watered" else "Water (long-press to fertilize)",
                    tint = if (isOnCooldown) MaterialTheme.colorScheme.onSecondaryContainer
                           else MaterialTheme.colorScheme.onPrimaryContainer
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
                Text(plant.scientificName, style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(plant.commonName, style = MaterialTheme.typography.bodyMedium,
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
