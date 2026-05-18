package com.itsabugnotafeature.planttracker.ui.speciesexplorer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.itsabugnotafeature.planttracker.data.api.CatalogEntry
import com.itsabugnotafeature.planttracker.data.api.HouseplantCatalog
import com.itsabugnotafeature.planttracker.data.dao.SpeciesWithCount

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpeciesExplorerScreen(
    viewModel: SpeciesExplorerViewModel,
    onNavigateBack: () -> Unit
) {
    val stats by viewModel.stats.collectAsState()
    val grouped by viewModel.groupedSpecies.collectAsState()
    var showGroupMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Species Explorer") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    if (viewModel.selectedTab == ExplorerTab.GALLERY) {
                        Box {
                            IconButton(onClick = { showGroupMenu = true }) {
                                Icon(Icons.Default.FilterList, contentDescription = "Group by")
                            }
                            DropdownMenu(
                                expanded = showGroupMenu,
                                onDismissRequest = { showGroupMenu = false }
                            ) {
                                GroupBy.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                when (option) {
                                                    GroupBy.NONE -> "No grouping"
                                                    GroupBy.REGION -> "Group by region"
                                                    GroupBy.FAMILY -> "Group by family"
                                                }
                                            )
                                        },
                                        onClick = {
                                            viewModel.groupBy = option
                                            showGroupMenu = false
                                        }
                                    )
                                }
                            }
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
        ) {
            StatsBar(stats)

            val tabIndex = ExplorerTab.entries.indexOf(viewModel.selectedTab)
            PrimaryScrollableTabRow(
                selectedTabIndex = tabIndex,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {}
            ) {
                ExplorerTab.entries.forEach { tab ->
                    val label = when (tab) {
                        ExplorerTab.GALLERY -> "Gallery"
                        ExplorerTab.NEEDS -> "Care"
                        ExplorerTab.MAP -> "Map"
                        ExplorerTab.DISCOVER -> "Discover"
                    }
                    val icon = when (tab) {
                        ExplorerTab.GALLERY -> Icons.Default.Park
                        ExplorerTab.NEEDS -> Icons.Default.Thermostat
                        ExplorerTab.MAP -> Icons.Default.WbSunny
                        ExplorerTab.DISCOVER -> Icons.Default.Search
                    }
                    Tab(
                        selected = viewModel.selectedTab == tab,
                        onClick = { viewModel.selectedTab = tab },
                        text = { Text(label, maxLines = 1) },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp)) }
                    )
                }
            }

            when (viewModel.selectedTab) {
                ExplorerTab.GALLERY -> GalleryView(grouped, viewModel)
                ExplorerTab.NEEDS -> {
                    val actuals by viewModel.speciesActuals.collectAsState()
                    NeedsComparisonView(grouped, actuals)
                }
                ExplorerTab.DISCOVER -> {
                    val results by viewModel.discoverResults.collectAsState()
                    val rooms by viewModel.availableRooms.collectAsState()
                    DiscoverView(
                        viewModel = viewModel,
                        results = results,
                        rooms = rooms
                    )
                }
                ExplorerTab.MAP -> {
                    val regionCounts by viewModel.regionCounts.collectAsState()
                    val allSpecies by viewModel.speciesList.collectAsState()
                    OriginsMapView(
                        regionCounts = regionCounts,
                        selectedRegion = viewModel.selectedMapRegion,
                        onRegionClick = { viewModel.selectedMapRegion = it },
                        allSpecies = allSpecies,
                        selectedSpeciesId = viewModel.selectedMapSpeciesId,
                        onSpeciesClick = { id ->
                            viewModel.selectedMapSpeciesId = if (viewModel.selectedMapSpeciesId == id) null else id
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsBar(stats: ExplorerStats) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(stats.totalSpecies.toString(), "species")
            StatItem(stats.totalPlants.toString(), "plants")
            StatItem(stats.regions.toString(), "regions")
            StatItem(stats.families.toString(), "families")
        }
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalleryView(grouped: Map<String, List<SpeciesWithCount>>, viewModel: SpeciesExplorerViewModel) {
    var selectedSpecies by remember { mutableStateOf<SpeciesWithCount?>(null) }

    selectedSpecies?.let { sp ->
        SpeciesInfoSheet(
            species = sp,
            onDismiss = {
                selectedSpecies = null
                viewModel.clearCareDataFetchResult()
            },
            isFetching = viewModel.isFetchingCareData,
            fetchResult = viewModel.careDataFetchResult,
            onFetchCareData = { viewModel.fetchCareDataForSpecies(sp.id) }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        grouped.forEach { (group, species) ->
            if (group.isNotEmpty()) {
                item(key = "header_$group") {
                    Text(
                        group,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
            }
            items(species, key = { it.id }) { sp ->
                SpeciesCard(sp, onClick = { selectedSpecies = sp })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeciesCard(species: SpeciesWithCount, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val context = LocalContext.current
            val imageModel: Any? = when {
                species.imageUrl != null -> species.imageUrl
                species.firstPhotoUri != null -> java.io.File(species.firstPhotoUri)
                else -> null
            }
            val genusThumb = if (imageModel == null) {
                remember(species.scientificName) {
                    HouseplantCatalog.getInstance(context).findThumbByGenus(species.scientificName)
                }
            } else null

            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = species.commonName,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else if (genusThumb != null) {
                Box(modifier = Modifier.size(80.dp)) {
                    AsyncImage(
                        model = genusThumb,
                        contentDescription = "${species.commonName} (genus)",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Icon(
                        Icons.Default.Park,
                        contentDescription = "Genus photo, not exact species",
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = (-2).dp, y = (-2).dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(2.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Park,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        species.commonName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (species.plantCount > 1) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "×${species.plantCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Text(
                    species.scientificName,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (species.nativeRegion != null || species.family != null) {
                    Spacer(Modifier.height(4.dp))
                    val subtitle = listOfNotNull(
                        species.nativeRegion?.extractContinent(),
                        species.familyCommonName ?: species.family
                    ).joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (species.minLightLux != null || species.maxLightLux != null) {
                        NeedBadge(Icons.Default.LightMode,
                            "${(species.minLightLux ?: 0) / 1000}–${(species.maxLightLux ?: 0) / 1000}k lux",
                            "Light")
                    } else species.lightLevel?.let {
                        NeedBadge(Icons.Default.LightMode, "$it/10", "Light")
                    }
                    if (species.minHumidity != null || species.maxHumidity != null) {
                        NeedBadge(Icons.Default.Opacity,
                            "${species.minHumidity ?: "?"}–${species.maxHumidity ?: "?"}%",
                            "Humidity")
                    } else species.atmosphericHumidity?.let {
                        NeedBadge(Icons.Default.Opacity, "$it/10", "Humidity")
                    }
                    if (species.minTempC != null || species.maxTempC != null) {
                        val tempStr = "${species.minTempC?.toInt() ?: "?"}–${species.maxTempC?.toInt() ?: "?"}°"
                        NeedBadge(Icons.Default.Thermostat, tempStr, "Temperature")
                    }
                    if (species.minSoilMoisture != null || species.maxSoilMoisture != null) {
                        NeedBadge(Icons.Default.WaterDrop,
                            "${species.minSoilMoisture ?: "?"}–${species.maxSoilMoisture ?: "?"}%",
                            "Soil moisture")
                    }
                    species.duration?.let {
                        NeedBadge(Icons.Default.Grass, it.replaceFirstChar { c -> c.uppercase() }, "Duration")
                    }
                }
            }
        }
    }
}

@Composable
private fun NeedBadge(icon: ImageVector, text: String, description: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.labelSmall)
        }
    }
}

// --- Needs Comparison View ---

@Composable
private fun NeedsComparisonView(
    grouped: Map<String, List<SpeciesWithCount>>,
    actuals: Map<Long, SpeciesActuals>
) {
    val allSpecies = grouped.values.flatten()
    if (allSpecies.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No species data yet", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "light_chart") {
            val lightMax = allSpecies.mapNotNull { sp ->
                sp.maxLightLux?.toFloat() ?: sp.lightLevel?.let { it * 3000f }
            }.maxOrNull()?.let { maxOf(it * 1.1f, 5000f) } ?: 30000f
            NeedsSection(
                title = "Light",
                icon = Icons.Default.LightMode,
                species = allSpecies,
                getValue = null,
                getRange = { sp ->
                    sp.minLightLux?.let { min -> sp.maxLightLux?.let { max -> min.toFloat() to max.toFloat() } }
                        ?: sp.lightLevel?.let { l -> l * 3000f to l * 3000f }
                },
                getActual = { sp -> actuals[sp.id]?.light },
                maxValue = lightMax,
                formatValue = { "${(it / 1000).toInt()}k lux" },
                formatRange = { lo, hi -> "${(lo / 1000).toInt()}–${(hi / 1000).toInt()}k lux" }
            )
        }
        item(key = "dli_chart") {
            val dliMax = allSpecies.mapNotNull { it.maxDli }
                .maxOrNull()?.let { maxOf(it * 1.1f, 5f) } ?: 30f
            NeedsSection(
                title = "Daily Light Integral",
                icon = Icons.Default.WbSunny,
                species = allSpecies,
                getValue = null,
                getRange = { sp ->
                    sp.minDli?.let { min -> sp.maxDli?.let { max -> min to max } }
                },
                getActual = { sp -> actuals[sp.id]?.dli },
                maxValue = dliMax,
                formatValue = { "%.1f mol/m²/d".format(it) },
                formatRange = { lo, hi -> "%.1f–%.1f mol/m²/d".format(lo, hi) }
            )
        }
        item(key = "temp_chart") {
            NeedsSection(
                title = "Temperature",
                icon = Icons.Default.Thermostat,
                species = allSpecies,
                getValue = null,
                getRange = { sp -> sp.minTempC?.let { min -> sp.maxTempC?.let { max -> min to max } } },
                getActual = { sp -> actuals[sp.id]?.temp },
                maxValue = 45f,
                formatValue = { "${it.toInt()}°C" },
                formatRange = { lo, hi -> "${lo.toInt()}–${hi.toInt()}°C" },
                minPossible = -5f
            )
        }
        item(key = "humidity_chart") {
            NeedsSection(
                title = "Humidity",
                icon = Icons.Default.Opacity,
                species = allSpecies,
                getValue = null,
                getRange = { sp ->
                    sp.minHumidity?.let { min -> sp.maxHumidity?.let { max -> min.toFloat() to max.toFloat() } }
                        ?: sp.atmosphericHumidity?.let { h -> h * 10f to h * 10f }
                },
                getActual = { sp -> actuals[sp.id]?.humidity },
                maxValue = 100f,
                formatValue = { "${it.toInt()}%" },
                formatRange = { lo, hi -> "${lo.toInt()}–${hi.toInt()}%" }
            )
        }
        item(key = "soil_chart") {
            NeedsSection(
                title = "Soil Moisture",
                icon = Icons.Default.WaterDrop,
                species = allSpecies,
                getValue = null,
                getRange = { sp ->
                    sp.minSoilMoisture?.let { min ->
                        sp.maxSoilMoisture?.let { max -> min.toFloat() to max.toFloat() }
                    }
                },
                getActual = { sp -> actuals[sp.id]?.moisture },
                maxValue = 100f,
                formatValue = { "${it.toInt()}%" },
                formatRange = { lo, hi -> "${lo.toInt()}–${hi.toInt()}%" }
            )
        }
        item(key = "ph_chart") {
            NeedsSection(
                title = "Soil pH",
                icon = Icons.Default.Grass,
                species = allSpecies,
                getValue = null,
                getRange = { sp -> sp.minPh?.let { min -> sp.maxPh?.let { max -> min to max } } },
                getActual = { sp -> actuals[sp.id]?.ph },
                maxValue = 9f,
                formatValue = { "%.1f".format(it) },
                formatRange = { lo, hi -> "%.1f–%.1f".format(lo, hi) },
                minPossible = 3f
            )
        }
        item(key = "bloom_chart") {
            BloomCalendarSection(allSpecies)
        }
    }
}

@Composable
private fun NeedsSection(
    title: String,
    icon: ImageVector,
    species: List<SpeciesWithCount>,
    getValue: ((SpeciesWithCount) -> Float?)?,
    getRange: ((SpeciesWithCount) -> Pair<Float, Float>?)?,
    getActual: ((SpeciesWithCount) -> Float?)? = null,
    maxValue: Float,
    formatValue: (Float) -> String,
    formatRange: ((Float, Float) -> String)? = null,
    minPossible: Float = 0f
) {
    val relevant = if (getValue != null) {
        species.filter { getValue(it) != null }.sortedByDescending { getValue(it)!! }
    } else if (getRange != null) {
        species.filter { getRange(it) != null }.sortedByDescending { getRange(it)!!.second }
    } else emptyList()

    if (relevant.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Text("${relevant.size} species", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                relevant.forEach { sp ->
                    val actual = getActual?.invoke(sp)
                    if (getValue != null) {
                        val v = getValue(sp) ?: return@forEach
                        BarRow(
                            label = sp.commonName,
                            startFraction = 0f,
                            endFraction = (v - minPossible) / (maxValue - minPossible),
                            valueText = formatValue(v)
                        )
                    } else if (getRange != null) {
                        val (lo, hi) = getRange(sp) ?: return@forEach
                        val rangeText = formatRange?.invoke(lo, hi)
                            ?: "${formatValue(lo)}–${formatValue(hi)}"
                        BarRow(
                            label = sp.commonName,
                            startFraction = (lo - minPossible) / (maxValue - minPossible),
                            endFraction = (hi - minPossible) / (maxValue - minPossible),
                            valueText = rangeText,
                            actual = actual,
                            actualFraction = actual?.let { (it - minPossible) / (maxValue - minPossible) },
                            formatActual = formatValue,
                            range = lo to hi
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarRow(
    label: String,
    startFraction: Float,
    endFraction: Float,
    valueText: String,
    actual: Float? = null,
    actualFraction: Float? = null,
    formatActual: ((Float) -> String)? = null,
    range: Pair<Float, Float>? = null
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                if (actual != null && formatActual != null) {
                    Spacer(Modifier.width(6.dp))
                    val inRange = range?.let { actual in it.first..it.second }
                    Text(
                        formatActual(actual),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (inRange == false) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(valueText, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(2.dp))
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            val totalWidth = maxWidth
            val clampedStart = startFraction.coerceIn(0f, 1f)
            val clampedEnd = endFraction.coerceIn(clampedStart, 1f)
            val barWidth = totalWidth * (clampedEnd - clampedStart)
            val barOffset = totalWidth * clampedStart
            val barShape = RoundedCornerShape(
                topStart = if (clampedStart <= 0.01f) 0.dp else 5.dp,
                bottomStart = if (clampedStart <= 0.01f) 0.dp else 5.dp,
                topEnd = if (clampedEnd >= 0.99f) 0.dp else 5.dp,
                bottomEnd = if (clampedEnd >= 0.99f) 0.dp else 5.dp
            )
            Box(
                modifier = Modifier
                    .padding(start = barOffset)
                    .width(barWidth.coerceAtLeast(2.dp))
                    .height(10.dp)
                    .clip(barShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            )

            if (actualFraction != null && actual != null && range != null) {
                val dotFrac = actualFraction.coerceIn(0f, 1f)
                val dotOffset = totalWidth * dotFrac - 5.dp
                val inRange = actual in range.first..range.second
                Box(
                    modifier = Modifier
                        .offset(x = dotOffset)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (inRange) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                )
            }
        }
    }
}

private val MONTH_ABBREVS = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")

private fun parseBloomMonths(raw: String?): Set<Int> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw.split(",").mapNotNull { token ->
        val t = token.trim().lowercase()
        MONTH_ABBREVS.indexOfFirst { t.startsWith(it.lowercase()) }.takeIf { it >= 0 }
            ?: t.toIntOrNull()?.let { (it - 1).coerceIn(0, 11) }
    }.toSet()
}

@Composable
private fun BloomCalendarSection(allSpecies: List<SpeciesWithCount>) {
    val blooming = allSpecies.filter { !it.bloomMonths.isNullOrBlank() }
        .map { it to parseBloomMonths(it.bloomMonths) }
        .filter { it.second.isNotEmpty() }
        .sortedBy { it.second.min() }
    if (blooming.isEmpty()) return

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Icon(Icons.Default.LocalFlorist, contentDescription = null,
                    modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Bloom Calendar", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${blooming.size} species", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MONTH_ABBREVS.forEach { m ->
                    Text(m.take(1), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(4.dp))

            blooming.forEach { (sp, months) ->
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(sp.commonName, style = MaterialTheme.typography.labelSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(1.dp))
                    Row(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                        for (m in 0..11) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 0.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (m in months) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- Origins Map View ---

@Composable
private fun OriginsMapView(
    regionCounts: Map<String, Int>,
    selectedRegion: String?,
    onRegionClick: (String?) -> Unit,
    allSpecies: List<SpeciesWithCount>,
    selectedSpeciesId: Long?,
    onSpeciesClick: (Long) -> Unit
) {
    val selectedSpecies = remember(allSpecies, selectedSpeciesId) {
        allSpecies.find { it.id == selectedSpeciesId }
    }

    val highlightedRegions = remember(selectedSpecies) {
        selectedSpecies?.nativeRegion?.extractContinent()?.split(", ")?.toSet() ?: emptySet()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WorldMap(
            regionCounts = regionCounts,
            selectedRegion = selectedRegion,
            onRegionClick = onRegionClick,
            highlightedRegions = highlightedRegions,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        )

        if (selectedRegion != null) {
            Text(
                selectedRegion,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        val filtered = remember(allSpecies, selectedRegion) {
            if (selectedRegion == null) {
                allSpecies.filter { it.nativeRegion != null }
                    .sortedBy { it.nativeRegion?.extractContinent() }
            } else {
                allSpecies.filter { sp ->
                    sp.nativeRegion?.extractContinent()?.let { continent ->
                        selectedRegion in continent.split(", ")
                    } == true
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (selectedRegion != null) "No species from $selectedRegion"
                    else "No origin data available yet.\nFetch care data for your plants to see their origins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { sp ->
                    val isSelected = sp.id == selectedSpeciesId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSpeciesClick(sp.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected)
                                MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = if (isSelected)
                            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        else null,
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    sp.commonName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    sp.scientificName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            sp.nativeRegion?.extractContinent()?.let { region ->
                                Text(
                                    region,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Discover Tab ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscoverView(
    viewModel: SpeciesExplorerViewModel,
    results: List<DiscoverResult>,
    rooms: List<String>
) {
    val selectedResult = results.find { it.scientificName == viewModel.selectedPlantPid }

    if (selectedResult?.catalog != null) {
        PlantDetailSheet(
            entry = selectedResult.catalog,
            commonName = selectedResult.commonName,
            imageUrl = selectedResult.imageUrl,
            isOwned = selectedResult.isOwned,
            onDismiss = { viewModel.selectPlant(null) }
        )
    }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { DiscoverInputControls(viewModel, rooms) }

        item {
            Button(
                onClick = {
                    if (viewModel.discoverMode == 0) viewModel.searchByName()
                    else viewModel.searchRecommendations()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Find Plants")
            }
        }

        if (viewModel.discoverTopPickName != null) {
            item { TopPickCard(viewModel, results) }
        } else if (viewModel.isGeneratingPick) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("AI is picking the best match...",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else if (viewModel.topPickError != null) {
            item {
                Text(viewModel.topPickError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 4.dp))
            }
        }

        if (viewModel.isSearchingWeb) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Searching the web...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (results.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Showing ${results.size} of ${viewModel.totalMatches} matches",
                        style = MaterialTheme.typography.titleSmall)
                    if (viewModel.discoverMode == 0) {
                        OutlinedButton(
                            onClick = { viewModel.searchWeb() },
                            enabled = !viewModel.isSearchingWeb
                        ) {
                            Icon(Icons.Default.TravelExplore, contentDescription = null,
                                modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Search the web")
                        }
                    } else if (viewModel.totalMatches > results.size) {
                        OutlinedButton(onClick = { viewModel.refreshResults() }) {
                            Icon(Icons.Default.Refresh, contentDescription = null,
                                modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Shuffle")
                        }
                    }
                }
            }
        } else if (viewModel.hasSearched) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("No plants found",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        if (viewModel.discoverMode == 0) {
                            Text("No matches in the local catalog. Try searching online databases.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { viewModel.searchWeb() },
                                enabled = !viewModel.isSearchingWeb,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.TravelExplore, contentDescription = null,
                                    modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Search the web")
                            }
                        } else {
                            Text("Try widening your criteria — expand the light or humidity range, " +
                                "increase the temperature tolerance, or disable the pet-safe filter.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (viewModel.searchDebugInfo.isNotEmpty()) {
            item {
                Text(viewModel.searchDebugInfo,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(top = 4.dp))
            }
        }

        items(results, key = { it.scientificName }) { dr ->
            DiscoverResultCard(
                dr = dr,
                onSelect = { viewModel.selectPlant(dr.scientificName) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscoverInputControls(
    viewModel: SpeciesExplorerViewModel,
    rooms: List<String>
) {
    val mode = viewModel.discoverMode

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val tabCount = if (rooms.isNotEmpty()) 3 else 2
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { viewModel.discoverMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, tabCount)
                ) { Text("By Name", maxLines = 1) }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { viewModel.discoverMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(if (rooms.isNotEmpty()) 1 else tabCount - 1, tabCount)
                ) { Text("By Parameter", maxLines = 1) }
                if (rooms.isNotEmpty()) {
                    SegmentedButton(
                        selected = mode == 2,
                        onClick = { viewModel.discoverMode = 2 },
                        shape = SegmentedButtonDefaults.itemShape(tabCount - 1, tabCount)
                    ) { Text("By Room", maxLines = 1) }
                }
            }

            when (mode) {
                0 -> {
                    OutlinedTextField(
                        value = viewModel.nameSearchQuery,
                        onValueChange = { viewModel.nameSearchQuery = it },
                        label = { Text("Plant name") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                2 -> {
                    var roomExpanded by remember { mutableStateOf(false) }
                    Text("Find plants that match the conditions in an existing room",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ExposedDropdownMenuBox(expanded = roomExpanded,
                        onExpandedChange = { roomExpanded = it }) {
                        OutlinedTextField(
                            value = viewModel.discoverSelectedRoom ?: "Select a room...",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Room") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roomExpanded) },
                            modifier = Modifier.fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                            singleLine = true
                        )
                        ExposedDropdownMenu(expanded = roomExpanded, onDismissRequest = { roomExpanded = false }) {
                            rooms.forEach { room ->
                                DropdownMenuItem(
                                    text = { Text(room) },
                                    onClick = {
                                        viewModel.discoverSelectedRoom = room
                                        viewModel.fillFromRoom(room)
                                        roomExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                else -> {
                    val lightLabels = LightLevel.entries.map { it.label }
                    val lightFrom = viewModel.discoverLightFrom
                    val lightTo = viewModel.discoverLightTo
                    val lightRangeLabel = if (lightFrom == lightTo) lightLabels[lightFrom]
                        else "${lightLabels[lightFrom]} \u2013 ${lightLabels[lightTo]}"
                    Text("Light: $lightRangeLabel", style = MaterialTheme.typography.labelMedium)
                    RangeSlider(
                        value = lightFrom.toFloat()..lightTo.toFloat(),
                        onValueChange = { range ->
                            viewModel.discoverLightFrom = range.start.toInt()
                            viewModel.discoverLightTo = range.endInclusive.toInt()
                        },
                        valueRange = 0f..2f,
                        steps = 1
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        lightLabels.forEach { Text(it, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }

                    Spacer(Modifier.height(4.dp))

                    val humidLabels = HumidityLevel.entries.map { it.label }
                    val humidFrom = viewModel.discoverHumidityFrom
                    val humidTo = viewModel.discoverHumidityTo
                    val humidRangeLabel = if (humidFrom == humidTo) humidLabels[humidFrom]
                        else "${humidLabels[humidFrom]} \u2013 ${humidLabels[humidTo]}"
                    Text("Humidity: $humidRangeLabel", style = MaterialTheme.typography.labelMedium)
                    RangeSlider(
                        value = humidFrom.toFloat()..humidTo.toFloat(),
                        onValueChange = { range ->
                            viewModel.discoverHumidityFrom = range.start.toInt()
                            viewModel.discoverHumidityTo = range.endInclusive.toInt()
                        },
                        valueRange = 0f..2f,
                        steps = 1
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        humidLabels.forEach { Text(it, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text("Min temperature: ${viewModel.discoverMinTemp.toInt()}\u00B0C",
                        style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = viewModel.discoverMinTemp,
                        onValueChange = { viewModel.discoverMinTemp = it },
                        valueRange = 0f..30f,
                        steps = 29
                    )
                }
            }

            if (mode != 2) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Pets, contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Prefer pet-safe", style = MaterialTheme.typography.bodyMedium)
                        Text("Influences AI top pick only", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = viewModel.discoverPetSafe,
                        onCheckedChange = { viewModel.discoverPetSafe = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopPickCard(viewModel: SpeciesExplorerViewModel, results: List<DiscoverResult>) {
    val pickName = viewModel.discoverTopPickName ?: return
    val pickResult = results.find { it.scientificName.equals(pickName, ignoreCase = true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Top Pick", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                pickResult?.imageUrl?.let { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(pickResult?.commonName ?: pickName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold)
                    Text(pickName,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                    pickResult?.family?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f))
                    }
                }
            }
            viewModel.discoverTopPick?.let { reasoning ->
                Spacer(Modifier.height(6.dp))
                Text(reasoning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoverResultCard(
    dr: DiscoverResult,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
        colors = CardDefaults.cardColors(
            containerColor = if (dr.isOwned)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surface
        ),
        border = if (dr.isOwned) BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val imageUrl = dr.imageUrl
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(10.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.LocalFlorist, contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(dr.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    dr.catalog?.let { entry ->
                        if (entry.variants > 1) {
                            Spacer(Modifier.width(6.dp))
                            Text("${entry.variants} var.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                    }
                    when (dr.toxicity) {
                        "TOXIC", "DO_NOT_INGEST" -> {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.Warning, contentDescription = "Toxic",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                            Spacer(Modifier.width(2.dp))
                            Text("Toxic", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                        }
                        "NON_TOXIC" -> {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.Verified, contentDescription = "Pet-safe",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                            Spacer(Modifier.width(2.dp))
                            Text("Non-toxic", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                        }
                        null, "" -> {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.Warning, contentDescription = "Unknown toxicity",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            Spacer(Modifier.width(2.dp))
                            Text("Unknown", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        }
                    }
                }
                if (dr.commonName != null) {
                    Text(dr.scientificName,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1)
                }
                dr.catalog?.let { entry ->
                    Spacer(Modifier.height(2.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        entry.minLight?.let { lo -> entry.maxLight?.let { hi ->
                            CareChip(Icons.Default.WbSunny, "${lo / 1000}–${hi / 1000}k lux")
                        }}
                        entry.minTemp?.let { lo -> entry.maxTemp?.let { hi ->
                            CareChip(Icons.Default.Thermostat, "$lo–$hi°C")
                        }}
                        if (entry.origin.isNotBlank()) {
                            CareChip(Icons.Default.Park, entry.origin)
                        }
                        if (entry.petToxic == true && entry.toxicAnimals.isNotEmpty()) {
                            CareChip(Icons.Default.Pets,
                                "Toxic to ${entry.toxicAnimals.joinToString(", ")}",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlantDetailSheet(
    entry: CatalogEntry,
    commonName: String? = null,
    imageUrl: String?,
    isOwned: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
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
                if (imageUrl != null) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(14.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    val rawName = if (entry.name.lowercase() != entry.pid.lowercase()) entry.name
                        else commonName ?: entry.name
                    val displayName = rawName.split(" ").joinToString(" ") {
                        it.replaceFirstChar { c -> c.uppercase() }
                    }
                    Text(displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Plant name", displayName))
                            Toast.makeText(context, "Copied \"$displayName\"", Toast.LENGTH_SHORT).show()
                        })
                    if (displayName.lowercase() != entry.pid.lowercase()) {
                        Text(entry.pid,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(entry.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (isOwned) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text("In your collection",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                entry.minLight?.let { lo -> entry.maxLight?.let { hi ->
                    CareChip(Icons.Default.WbSunny, "${lo / 1000}–${hi / 1000}k lux")
                }}
                entry.minTemp?.let { lo -> entry.maxTemp?.let { hi ->
                    CareChip(Icons.Default.Thermostat, "$lo–$hi°C")
                }}
                entry.minHumid?.let { lo -> entry.maxHumid?.let { hi ->
                    CareChip(Icons.Default.Opacity, "$lo–$hi% humidity")
                }}
                entry.minSoilMoist?.let { lo -> entry.maxSoilMoist?.let { hi ->
                    CareChip(Icons.Default.WaterDrop, "$lo–$hi% soil")
                }}
                if (entry.origin.isNotBlank()) {
                    CareChip(Icons.Default.Park, entry.origin)
                }
                if (entry.variants > 1) {
                    CareChip(Icons.Default.LocalFlorist, "${entry.variants} varieties")
                }
                if (entry.petToxic == true && entry.toxicAnimals.isNotEmpty()) {
                    CareChip(Icons.Default.Pets,
                        "Toxic to ${entry.toxicAnimals.joinToString(", ")}",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                }
            }

            if (entry.petToxic == true) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Pets, contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text("Pet Toxicity", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error)
                        }
                        entry.toxicitySeverity?.let {
                            Text("Severity: ${it.replaceFirstChar { c -> c.uppercase() }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        if (entry.toxicAnimals.isNotEmpty()) {
                            Text("Toxic to: ${entry.toxicAnimals.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        if (entry.toxicitySymptoms.isNotEmpty()) {
                            Text("Symptoms: ${entry.toxicitySymptoms.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            entry.blooming?.let { DetailRow(Icons.Default.LocalFlorist, "Blooming", it) }
            entry.color?.let { DetailRow(Icons.Default.LocalFlorist, "Colors", it) }
            entry.size?.let { DetailRow(Icons.Default.Grass, "Size", it) }
            entry.sunlight?.let { DetailRow(Icons.Default.WbSunny, "Sunlight", it) }
            entry.watering?.let { DetailRow(Icons.Default.WaterDrop, "Watering", it) }
            entry.soil?.let { DetailRow(Icons.Default.Park, "Soil", it) }
            entry.fertilization?.let { DetailRow(Icons.Default.Grass, "Fertilization", it) }
            entry.pruning?.let { DetailRow(Icons.Default.ContentCut, "Pruning", it) }

            if (entry.variantNames.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text("Varieties (${entry.variantNames.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    entry.variantNames.forEach { name ->
                        val titleName = name.split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Variety name", titleName))
                                android.widget.Toast.makeText(context, "Copied \"$titleName\"", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(
                                titleName,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    val query = Uri.encode(entry.name + " houseplant")
                    val intent = Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/search?q=$query&tbm=isch"))
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null,
                    modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Search images online")
            }

            if (entry.variants > 1) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val query = Uri.encode(entry.name + " varieties houseplant")
                        val intent = Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://www.google.com/search?q=$query&tbm=isch"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.LocalFlorist, contentDescription = null,
                        modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Browse ${entry.variants} varieties online")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
            tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun CareChip(icon: ImageVector, text: String, tint: androidx.compose.ui.graphics.Color? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 1.dp)
    ) {
        Icon(icon, contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = tint ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        Spacer(Modifier.width(2.dp))
        Text(text, style = MaterialTheme.typography.labelSmall,
            color = tint ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpeciesInfoSheet(
    species: SpeciesWithCount,
    onDismiss: () -> Unit,
    isFetching: Boolean = false,
    fetchResult: String? = null,
    onFetchCareData: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val catalog = remember { com.itsabugnotafeature.planttracker.data.api.HouseplantCatalog.getInstance(context) }
    val baseName = remember(species.scientificName) {
        com.itsabugnotafeature.planttracker.data.api.stripVariety(species.scientificName)
    }
    val entry = remember(species.scientificName) {
        catalog.findByPid(species.scientificName)
            ?: baseName?.let { catalog.findByPid(it) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val imageModel: Any? = when {
                    species.imageUrl != null -> species.imageUrl
                    species.firstPhotoUri != null -> java.io.File(species.firstPhotoUri)
                    else -> null
                }
                val sheetGenusThumb = if (imageModel == null) {
                    remember(species.scientificName) {
                        catalog.findThumbByGenus(species.scientificName)
                    }
                } else null

                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(14.dp))
                } else if (sheetGenusThumb != null) {
                    Box(modifier = Modifier.size(80.dp)) {
                        AsyncImage(
                            model = sheetGenusThumb,
                            contentDescription = "${species.commonName} (genus)",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Icon(
                            Icons.Default.Park,
                            contentDescription = "Genus photo",
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = (-2).dp, y = (-2).dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(2.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Park,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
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
                    CareChip(Icons.Default.WbSunny,
                        "${(species.minLightLux ?: 0) / 1000}–${(species.maxLightLux ?: 0) / 1000}k lux")
                } else entry?.minLight?.let { lo -> entry.maxLight?.let { hi ->
                    CareChip(Icons.Default.WbSunny, "${lo / 1000}–${hi / 1000}k lux")
                }}
                if (species.minTempC != null || species.maxTempC != null) {
                    CareChip(Icons.Default.Thermostat,
                        "${species.minTempC?.toInt() ?: "?"}–${species.maxTempC?.toInt() ?: "?"}°C")
                } else entry?.minTemp?.let { lo -> entry.maxTemp?.let { hi ->
                    CareChip(Icons.Default.Thermostat, "$lo–$hi°C")
                }}
                if (species.minHumidity != null || species.maxHumidity != null) {
                    CareChip(Icons.Default.Opacity,
                        "${species.minHumidity ?: "?"}–${species.maxHumidity ?: "?"}% humidity")
                } else entry?.minHumid?.let { lo -> entry.maxHumid?.let { hi ->
                    CareChip(Icons.Default.Opacity, "$lo–$hi% humidity")
                }}
                if (species.minSoilMoisture != null || species.maxSoilMoisture != null) {
                    CareChip(Icons.Default.WaterDrop,
                        "${species.minSoilMoisture ?: "?"}–${species.maxSoilMoisture ?: "?"}% soil")
                } else entry?.minSoilMoist?.let { lo -> entry.maxSoilMoist?.let { hi ->
                    CareChip(Icons.Default.WaterDrop, "$lo–$hi% soil")
                }}
                if (species.minPh != null || species.maxPh != null) {
                    CareChip(Icons.Default.Grass,
                        "pH ${"%.1f".format(species.minPh ?: 0f)}–${"%.1f".format(species.maxPh ?: 0f)}")
                }
                if (species.minDli != null || species.maxDli != null) {
                    CareChip(Icons.Default.WbSunny,
                        "${"%.1f".format(species.minDli ?: 0f)}–${"%.1f".format(species.maxDli ?: 0f)} mol/m²/d")
                }
                val origin = species.nativeRegion ?: entry?.origin?.takeIf { it.isNotBlank() }
                origin?.let { CareChip(Icons.Default.Park, it.extractContinent()) }
                species.toxicity?.let { tox ->
                    val label = when (tox) {
                        "TOXIC" -> "Toxic"
                        "DO_NOT_INGEST" -> "Do not ingest"
                        "NON_TOXIC" -> "Non-toxic"
                        else -> tox.replaceFirstChar { it.uppercase() }
                    }
                    val icon = if (tox == "NON_TOXIC") Icons.Default.Verified else Icons.Default.Warning
                    CareChip(icon, label)
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            // Catalog descriptive fields (rich care instructions)
            entry?.blooming?.let { DetailRow(Icons.Default.LocalFlorist, "Blooming", it) }
            entry?.color?.let { DetailRow(Icons.Default.LocalFlorist, "Colors", it) }
            entry?.size?.let { DetailRow(Icons.Default.Grass, "Size", it) }
            entry?.sunlight?.let { DetailRow(Icons.Default.WbSunny, "Sunlight", it) }
            entry?.watering?.let { DetailRow(Icons.Default.WaterDrop, "Watering", it) }
            entry?.soil?.let { DetailRow(Icons.Default.Park, "Soil", it) }
            entry?.fertilization?.let { DetailRow(Icons.Default.Grass, "Fertilization", it) }
            entry?.pruning?.let { DetailRow(Icons.Default.ContentCut, "Pruning", it) }

            // DB-only species metadata
            (species.nativeRegion ?: entry?.origin?.takeIf { it.isNotBlank() })?.let {
                DetailRow(Icons.Default.Park, "Origin", it)
            }
            species.category?.let { DetailRow(Icons.Default.Grass, "Category",
                it.replaceFirstChar { c -> c.uppercase() }) }
            species.duration?.let { DetailRow(Icons.Default.Grass, "Duration",
                it.replaceFirstChar { c -> c.uppercase() }) }
            species.growthRate?.let { DetailRow(Icons.Default.Grass, "Growth Rate",
                it.replaceFirstChar { c -> c.uppercase() }) }
            species.maxHeightCm?.let { DetailRow(Icons.Default.Grass, "Max Height", "${it} cm") }
            species.flowerColor?.let { DetailRow(Icons.Default.LocalFlorist, "Flower Color", it) }
            species.foliageColor?.let { DetailRow(Icons.Default.Park, "Foliage Color", it) }
            species.leafRetention?.let { DetailRow(Icons.Default.Park, "Evergreen", if (it) "Yes" else "No") }
            species.ligneousType?.let { DetailRow(Icons.Default.Park, "Type",
                it.replaceFirstChar { c -> c.uppercase() }) }
            species.bloomMonths?.let { DetailRow(Icons.Default.LocalFlorist, "Bloom Months", it) }

            Spacer(Modifier.height(16.dp))

            if (onFetchCareData != null) {
                val succeeded = fetchResult == "Care data updated"
                OutlinedButton(
                    onClick = onFetchCareData,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isFetching && !succeeded
                ) {
                    if (isFetching) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Fetching care data…")
                    } else if (succeeded) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Care data updated")
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fetch care data")
                    }
                }
                fetchResult?.takeIf { !succeeded }?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp))
                }
                Spacer(Modifier.height(8.dp))
            }

            OutlinedButton(
                onClick = {
                    val query = Uri.encode(species.commonName + " " + species.scientificName + " houseplant")
                    val intent = Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/search?q=$query&tbm=isch"))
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
