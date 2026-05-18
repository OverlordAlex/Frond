package com.itsabugnotafeature.planttracker.ui.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.MoveDown
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToPlant: (Long) -> Unit = {}
) {
    val overview by viewModel.overview.collectAsState()
    val rooms by viewModel.rooms.collectAsState()
    val trends by viewModel.trends.collectAsState()
    val projections by viewModel.projections.collectAsState()
    val flavorText by viewModel.flavorText.collectAsState()
    val isGeneratingFlavor by viewModel.isGeneratingFlavor.collectAsState()
    val milestoneTiers by viewModel.milestoneTiersReached.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Insights") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        if (overview.totalPlants == 0) {
            EmptyInsightsState(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            val tabIndex = InsightsTab.entries.indexOf(viewModel.selectedTab)
            PrimaryScrollableTabRow(
                selectedTabIndex = tabIndex,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {}
            ) {
                InsightsTab.entries.forEach { tab ->
                    val label = when (tab) {
                        InsightsTab.OVERVIEW -> "Overview"
                        InsightsTab.ROOMS -> "Rooms"
                        InsightsTab.TRENDS -> "Trends"
                        InsightsTab.PROJECTIONS -> "Projections"
                    }
                    val icon = when (tab) {
                        InsightsTab.OVERVIEW -> Icons.AutoMirrored.Filled.ListAlt
                        InsightsTab.ROOMS -> Icons.Default.Home
                        InsightsTab.TRENDS -> Icons.Default.Timeline
                        InsightsTab.PROJECTIONS -> Icons.Default.Schedule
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
                InsightsTab.OVERVIEW -> OverviewTab(overview, flavorText, isGeneratingFlavor, milestoneTiers, onNavigateToAchievements,
                    onNavigateToRooms = { viewModel.selectedTab = InsightsTab.ROOMS })
                InsightsTab.ROOMS -> RoomsTab(rooms)
                InsightsTab.TRENDS -> TrendsTab(trends)
                InsightsTab.PROJECTIONS -> ProjectionsTab(projections, rooms.moveSuggestions, onNavigateToPlant)
            }
        }
    }
}

@Composable
private fun EmptyInsightsState(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ListAlt, contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
            Text("Your plant insights", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Once you add some plants, this page will show room climate profiles, " +
                    "watering trends, growth tracking, bloom forecasts, and more.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

// ================================================================
// Overview Tab
// ================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewTab(
    data: OverviewData,
    flavorText: String?,
    isGeneratingFlavor: Boolean,
    milestoneTiers: Int,
    onNavigateToAchievements: () -> Unit,
    onNavigateToRooms: () -> Unit = {}
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "stats") { OverviewStatsHeader(data, flavorText, isGeneratingFlavor) }

        if (data.trendHighlights.isNotEmpty()) {
            item(key = "highlights") { TrendHighlightsCard(data.trendHighlights) }
        }

        item(key = "milestones") { MilestonesTile(milestoneTiers, onNavigateToAchievements) }

        data.seasonalCareSummary?.let { summary ->
            item(key = "seasonal_care_summary") { SeasonalCareSummaryCard(summary) }
        }

        if (data.roomHighlights.isNotEmpty()) {
            item(key = "room_highlights") { RoomHighlightsCard(data.roomHighlights, onNavigateToRooms) }
        }

        if (data.wateringDiscipline.isNotEmpty()) {
            item(key = "watering") { WateringDisciplineSection(data.wateringDiscipline) }
        }

        if (data.seasonal.isNotEmpty()) {
            item(key = "seasonal") { SeasonalCareSection(data.seasonal) }
        }

        data.diversity?.let { d ->
            item(key = "diversity") { DiversitySection(d) }
        }

        if (data.directionCounts.isNotEmpty()) {
            item(key = "direction_heatmap") { DirectionHeatmapSection(data.directionCounts) }
        }

        item(key = "toxicity") { BreakdownSection("Toxicity", Icons.Default.HealthAndSafety, data.toxicity, data.totalPlants) }
        item(key = "soil") { BreakdownSection("Soil Type", Icons.Default.Grass, data.soilType, data.totalPlants) }
        item(key = "pot") { BreakdownSection("Pot Diameter", Icons.Default.Straighten, data.potDiameter, data.totalPlants) }
        item(key = "repot") { BreakdownSection("Time Since Last Repotting", Icons.Default.History, data.repotting, data.totalPlants) }
    }
}

@Composable
private fun OverviewStatsHeader(data: OverviewData, flavorText: String?, isGeneratingFlavor: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(data.totalPlants.toString(),
                        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("plants", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
                }
                data.healthScore?.let { score ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val pct = (score * 100).roundToInt()
                        val scoreColor = when {
                            pct >= 80 -> MaterialTheme.colorScheme.primary
                            pct >= 60 -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        }
                        Text("$pct%", style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = scoreColor)
                        Text("care score", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
                    }
                }
            }
            data.healthScore?.let {
                Spacer(Modifier.height(4.dp))
                Text("${data.inRangeCount}/${data.totalReadings} readings in range",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f))
            }
            if (isGeneratingFlavor) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    Text("Generating collection personality...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f))
                }
            }
            flavorText?.let { text ->
                Spacer(Modifier.height(8.dp))
                Text(text, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun TrendHighlightsCard(highlights: List<TrendHighlight>) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            highlights.forEach { h ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (h.isPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (h.isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(h.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(h.description, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomHighlightsCard(highlights: List<RoomHighlight>, onTap: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onTap),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.Home, "Room Suitability")
            Spacer(Modifier.height(8.dp))
            highlights.forEach { h ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(h.room, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.width(90.dp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${h.plantCount} plants", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(56.dp),
                        textAlign = TextAlign.End)
                    Spacer(Modifier.width(8.dp))
                    SuitabilityBar(h.suitabilityPct, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text("${h.suitabilityPct}%", style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun MilestonesTile(tiersReached: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Milestones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer)
                Text(
                    if (tiersReached == 0) "No tiers reached yet" else "Highest tier: $tiersReached",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f))
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = "View milestones",
                tint = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun SeasonalCareSummaryCard(summary: SeasonalCareSummary) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.WbSunny, "${summary.seasonName} care snapshot", "this season vs last")
            Spacer(Modifier.height(6.dp))
            SeasonalMetricRow("Waterings", summary.totalWaterings, summary.lastYearComparison?.totalWaterings)
            SeasonalMetricRow("Fertilizations", summary.totalFertilizations, summary.lastYearComparison?.totalFertilizations)
            SeasonalMetricRow("Measurements", summary.totalMeasurements, summary.lastYearComparison?.totalMeasurements)
            SeasonalMetricRow("New plants", summary.newPlants, summary.lastYearComparison?.newPlants)
            SeasonalMetricRow("Archived", summary.archivedPlants, summary.lastYearComparison?.archivedPlants)
            SeasonalMetricRow("Bloom events", summary.bloomEvents, summary.lastYearComparison?.bloomEvents)
            SeasonalMetricRow("Repotting logged", summary.repottingEvents, summary.lastYearComparison?.repottingEvents)
        }
    }
}

@Composable
private fun SeasonalMetricRow(label: String, current: Int, previous: Int?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            current.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        previous?.let { p ->
            Spacer(Modifier.width(8.dp))
            val delta = current - p
            val color = when {
                delta > 0 -> MaterialTheme.colorScheme.primary
                delta < 0 -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val sym = when {
                delta > 0 -> "\u2191"
                delta < 0 -> "\u2193"
                else -> "\u2192"
            }
            Text(
                "$sym ${if (delta > 0) "+$delta" else delta.toString()}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

// --- Watering Discipline (carried from old report) ---

@Composable
private fun WateringDisciplineSection(items: List<WateringDisciplineItem>) {
    val grouped = items.groupBy { "%.0f".format(it.avgDaysBetween) }
        .filter { it.value.size > 1 }
        .mapValues { it.value.map { p -> p.plantName } }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.WaterDrop, "Watering Discipline", "${items.size} plants")
            Spacer(Modifier.height(8.dp))

            if (grouped.isNotEmpty()) {
                grouped.forEach { (days, names) ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Every ~$days days (${names.size} plants)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold)
                            Text(names.joinToString(", "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
            }

            val maxDays = items.maxOfOrNull { it.avgDaysBetween } ?: 1f
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { item ->
                    val fraction = (item.avgDaysBetween / maxDays).coerceIn(0f, 1f)
                    Column {
                        InsightsBreakdownBarRow(
                            label = item.plantName,
                            count = item.eventCount,
                            fraction = fraction,
                            pctText = "every ~${"%.0f".format(item.avgDaysBetween)} days",
                            countLabel = "waterings"
                        )
                        val consistencyLabel = when {
                            item.consistencyScore >= 0.8f -> "Very consistent (±${"%.0f".format((1f - item.consistencyScore) * item.avgDaysBetween)}d)"
                            item.consistencyScore >= 0.5f -> "Somewhat regular (±${"%.0f".format((1f - item.consistencyScore) * item.avgDaysBetween)}d)"
                            else -> "Irregular schedule"
                        }
                        val consistencyColor = when {
                            item.consistencyScore >= 0.8f -> MaterialTheme.colorScheme.primary
                            item.consistencyScore >= 0.5f -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        }
                        Text(
                            consistencyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = consistencyColor,
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

// --- Seasonal Care ---

private val MONTH_LABELS = listOf("J","F","M","A","M","J","J","A","S","O","N","D")

@Composable
private fun SeasonalCareSection(items: List<SeasonalItem>) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.CalendarMonth, "Seasonal Care")
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MONTH_LABELS.forEach { m ->
                    Text(m, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(4.dp))
            items.forEach { item ->
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.speciesName, style = MaterialTheme.typography.labelSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (item.needsRepot) {
                            Spacer(Modifier.width(4.dp))
                            Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.errorContainer) {
                                Text("repot?", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                    }
                    if (item.months.isNotEmpty()) {
                        Spacer(Modifier.height(1.dp))
                        BloomStrip(item.months)
                    }
                    item.lastRepottedLabel?.let {
                        Text("Last repotted: $it", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

// --- Diversity ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiversitySection(stats: DiversityStats) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.Park, "Collection Diversity")
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatChip(stats.uniqueSpecies.toString(), "species")
                StatChip(stats.uniqueFamilies.toString(), "families")
                StatChip(stats.uniqueRegions.toString(), "regions")
            }
            if (stats.growthRates.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Growth rate", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    stats.growthRates.entries.sortedByDescending { it.value }.forEach { (rate, count) ->
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text("$rate ($count)", style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
            if (stats.categories.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Category", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    stats.categories.entries.sortedByDescending { it.value }.forEach { (cat, count) ->
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text("$cat ($count)", style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

// --- Direction Heatmap ---

@Composable
private fun DirectionHeatmapSection(directionCounts: List<DirectionCount>) {
    val directions = listOf(
        "N" to 0f, "NE" to 45f, "E" to 90f, "SE" to 135f,
        "S" to 180f, "SW" to 225f, "W" to 270f, "NW" to 315f
    )
    val countMap = directionCounts.associate { it.direction to it.count }
    val maxCount = countMap.values.maxOrNull() ?: 1
    val total = countMap.values.sum()
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val textColor = MaterialTheme.colorScheme.onSurface

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.Eco, "Window Directions", "$total plants")
            val roseSize = 160.dp
            Box(modifier = Modifier.fillMaxWidth().height(roseSize), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.size(roseSize), contentAlignment = Alignment.Center) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
                    directions.forEach { (dir, angleDeg) ->
                        val count = countMap[dir] ?: 0
                        val angleRad = Math.toRadians(angleDeg.toDouble() - 90)
                        val isCardinal = dir.length == 1
                        val radius = if (isCardinal) 62f else 58f
                        val chipSize = if (count > 0) 36.dp else 28.dp
                        val xOff = (radius * kotlin.math.cos(angleRad)).toFloat()
                        val yOff = (radius * kotlin.math.sin(angleRad)).toFloat()
                        val intensity = if (maxCount > 0 && count > 0) (count.toFloat() / maxCount).coerceIn(0.25f, 1f) else 0f
                        val bgColor = if (count > 0) primaryColor.copy(alpha = intensity) else surfaceColor
                        val fgColor = if (count > 0 && intensity > 0.5f) onPrimaryColor else textColor
                        Box(
                            modifier = Modifier.offset(x = xOff.dp, y = yOff.dp).size(chipSize).clip(CircleShape).background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(dir,
                                    style = if (isCardinal) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
                                    color = fgColor, fontSize = if (isCardinal) 10.sp else 8.sp)
                                if (count > 0) {
                                    Text(count.toString(), style = MaterialTheme.typography.labelSmall,
                                        color = fgColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Repotting Planner ---

@Composable
private fun RepottingPlannerSection(items: List<RepottingPlanItem>) {
    val grouped = items.groupBy { item ->
        item.potDiameterCm?.let { "${it.toInt()} cm" } ?: "No pot size"
    }.toSortedMap(compareBy { it.replace(" cm", "").toIntOrNull() ?: Int.MAX_VALUE })

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.History, "Repotting Planner", "${items.size} plants")
            Spacer(Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                grouped.forEach { (potLabel, groupItems) ->
                    Text(potLabel, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    groupItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            val urgencyColor = when (item.urgency) {
                                RepotUrgency.OVERDUE -> MaterialTheme.colorScheme.error
                                RepotUrgency.DUE_SOON -> MaterialTheme.colorScheme.tertiary
                                RepotUrgency.OK -> MaterialTheme.colorScheme.primary
                                RepotUrgency.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(urgencyColor))
                            Spacer(Modifier.width(8.dp))
                            Text(item.plantName, style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(8.dp))
                            val timeText = when {
                                item.daysSinceRepot == null -> "Never"
                                item.daysSinceRepot == 0L -> "Today"
                                item.daysSinceRepot < 30 -> "${item.daysSinceRepot}d ago"
                                item.daysSinceRepot < 365 -> "${item.daysSinceRepot / 30}mo ago"
                                else -> "${item.daysSinceRepot / 365}y ago"
                            }
                            Text(timeText, style = MaterialTheme.typography.labelSmall, color = urgencyColor,
                                fontWeight = if (item.urgency == RepotUrgency.OVERDUE) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

// --- Breakdowns ---

@Composable
private fun BreakdownSection(title: String, icon: ImageVector, items: List<BreakdownItem>, total: Int) {
    if (items.isEmpty()) return
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(icon, title, "${items.size} categories")
            Spacer(Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { item ->
                    val fraction = if (total > 0) item.count.toFloat() / total else 0f
                    var expanded by remember { mutableStateOf(false) }
                    Column(modifier = if (item.plantDetails.isNotEmpty()) Modifier.clickable { expanded = !expanded } else Modifier) {
                        InsightsBreakdownBarRow(
                            label = item.label, count = item.count,
                            fraction = fraction, pctText = "${(fraction * 100).roundToInt()}%"
                        )
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(start = 12.dp, top = 4.dp)) {
                                item.plantDetails.forEach { (name, location) ->
                                    Row(modifier = Modifier.padding(vertical = 1.dp)) {
                                        Text(name, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f, fill = false))
                                        if (location != null) {
                                            Text(" · $location", style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================================================================
// Rooms Tab
// ================================================================

@Composable
private fun RoomsTab(data: RoomsData) {
    if (data.rooms.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Assign plants to rooms to see climate profiles",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (data.rooms.size > 1 && data.roomComparison.isNotEmpty()) {
            item(key = "room_comparison") {
                RoomComparisonCard(data.rooms.map { it.room }.sorted(), data.roomComparison)
            }
        }
        data.indoorOutdoorDelta?.let { delta ->
            if (delta.isNotEmpty()) {
                item(key = "indoor_outdoor") { IndoorOutdoorDeltaCard(delta) }
            }
        }
        items(data.rooms, key = { it.room }) { room ->
            RoomClimateCard(room)
        }
    }
}

@Composable
private fun RoomClimateCard(room: RoomClimate) {
    var expanded by remember { mutableStateOf(false) }
    var historyExpanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (room.isOutdoors) {
                    Icon(Icons.Default.WbSunny, contentDescription = "Outdoor",
                        modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(4.dp))
                }
                Text(room.room, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Text("${room.plantCount} plant${if (room.plantCount != 1) "s" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(4.dp))
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ClimateGauge("Temp", room.avgTemp, "\u00B0C")
                ClimateGauge("Humidity", room.avgHumidity, "%")
                ClimateGauge("Light", room.avgLight, " lux")
                ClimateGauge("Moisture", room.avgMoisture, "")
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Suitability", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                SuitabilityBar(room.suitabilityPct, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Text("${room.suitabilityPct}%", style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold)
            }

            if (room.totalChecks > 0) {
                Text("${room.inRangeCount}/${room.totalChecks} readings in range",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 2.dp))
            }

            if (room.windowDirections.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Windows:", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    room.windowDirections.forEach { (dir, count) ->
                        Surface(shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primaryContainer) {
                            Text("$dir ($count)", style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    if (room.climateHistory.size >= 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { historyExpanded = !historyExpanded }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Climate history", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Icon(
                                if (historyExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedVisibility(visible = historyExpanded) {
                            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                val sortedHist = room.climateHistory.sortedBy { it.yearMonth }
                                val tempPts = sortedHist.mapNotNull { h ->
                                    h.avgTemp?.let { DataPoint(yearMonthToMillis(h.yearMonth), it) }
                                }
                                val humPts = sortedHist.mapNotNull { h ->
                                    h.avgHumidity?.let { DataPoint(yearMonthToMillis(h.yearMonth), it) }
                                }
                                val lightPts = sortedHist.mapNotNull { h ->
                                    h.avgLight?.let { DataPoint(yearMonthToMillis(h.yearMonth), it) }
                                }
                                if (tempPts.size >= 2) {
                                    Text("Temperature", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Sparkline(tempPts, lineColor = MaterialTheme.colorScheme.error, height = 32.dp)
                                }
                                if (humPts.size >= 2) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Humidity", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Sparkline(humPts, lineColor = MaterialTheme.colorScheme.primary, height = 32.dp)
                                }
                                if (lightPts.size >= 2) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Light", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Sparkline(lightPts, lineColor = MaterialTheme.colorScheme.tertiary, height = 32.dp)
                                }
                            }
                        }
                    }

                    if (room.readingBreakdowns.isNotEmpty()) {
                        Text("Reading Breakdown", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        room.readingBreakdowns.forEach { bd ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(bd.type, style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.width(90.dp))
                                SuitabilityBar(
                                    if (bd.total > 0) ((bd.inRange.toFloat() / bd.total) * 100).roundToInt() else 0,
                                    modifier = Modifier.weight(1f),
                                    height = 6.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("${bd.inRange}/${bd.total}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.width(40.dp),
                                    textAlign = TextAlign.End)
                            }
                            if (bd.outOfRangePlants.isNotEmpty()) {
                                Text(
                                    bd.outOfRangePlants.joinToString(", "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(start = 90.dp, bottom = 2.dp)
                                )
                            }
                        }
                    }

                    if (room.spots.size > 1) {
                        Spacer(Modifier.height(8.dp))
                        Text("Spots", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        room.spots.forEach { spot ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row {
                                        Text(spot.spot, style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f))
                                        Text("${spot.plantCount} plant${if (spot.plantCount != 1) "s" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (spot.avgLight != null || spot.avgMoisture != null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            spot.avgLight?.let { Text("Light: ${"%.0f".format(it)} lux",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                            spot.avgMoisture?.let { Text("Moisture: ${"%.0f".format(it)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        }
                                    }
                                    spot.issues.forEach { issue ->
                                        Text("⚠ $issue",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================================================================
// Trends Tab
// ================================================================

@Composable
private fun TrendsTab(data: TrendsData) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "care_streaks_survival") { CareStreaksAndSurvivalCard(data) }

        if (data.monthlyActivity.isNotEmpty()) {
            item(key = "activity_heatmap") { ActivityHeatmapCard(data.monthlyActivity) }
        }

        if (data.wateringTrends.isNotEmpty() || data.moistureTrends.isNotEmpty()) {
            item(key = "water_moisture_trends") { WaterAndMoistureTrendsCard(data) }
        }

        if (data.growthTrends.isNotEmpty() || data.growthPhases.isNotEmpty() || data.growthProjections.isNotEmpty()) {
            item(key = "growth_section") { GrowthSectionCard(data) }
        }

        if (data.bloomRecords.isNotEmpty() || data.bloomCalendar.isNotEmpty()) {
            item(key = "bloom_section") { BloomSectionCard(data) }
        }

        if (hasWaterAnalysisContent(data)) {
            item(key = "water_analysis") { WaterAnalysisCard(data) }
        }

        if (hasEnvironmentalContent(data)) {
            item(key = "environmental_trends") { EnvironmentalTrendsCard(data) }
        }

        if (data.careIntensity.isNotEmpty() ||
            data.dayOfWeekPatterns.isNotEmpty() ||
            data.timeOfDayPatterns.isNotEmpty()
        ) {
            item(key = "care_patterns") { CarePatternsCard(data) }
        }

        if (data.neglectAlerts.isNotEmpty()) {
            item(key = "neglect_alerts") { NeglectAlertsCard(data.neglectAlerts) }
        }

        if (data.collectionTimeline.isNotEmpty() ||
            data.speciesPerformance.isNotEmpty() ||
            data.photoStats.isNotEmpty()
        ) {
            item(key = "collection_intel") { CollectionIntelligenceCard(data) }
        }
    }
}

@Composable
private fun CareStreaksAndSurvivalCard(data: TrendsData) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        data.careStreak.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "current streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        data.bestCareStreak.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "best streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
            data.survivalRate?.let { sr ->
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatChip(data.activePlants.toString(), "active")
                    StatChip(data.archivedPlants.toString(), "archived")
                    StatChip("${(sr * 100).roundToInt()}%", "survival")
                }
            }
        }
    }
}

@Composable
private fun WaterAndMoistureTrendsCard(data: TrendsData) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.WaterDrop, "Watering & moisture")
            if (data.wateringTrends.isNotEmpty()) {
                Text(
                    "Watering interval",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                data.wateringTrends.take(5).forEach { trend ->
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                trend.plantName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "~${"%.1f".format(trend.currentAvgDays)}d",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            trend.trendPctChange?.let { pct ->
                                Spacer(Modifier.width(4.dp))
                                val (icon, color) = if (pct < 0) {
                                    Icons.AutoMirrored.Filled.TrendingDown to MaterialTheme.colorScheme.error
                                } else {
                                    Icons.AutoMirrored.Filled.TrendingUp to MaterialTheme.colorScheme.primary
                                }
                                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = color)
                                Text(
                                    "${if (pct > 0) "+" else ""}${pct.roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color
                                )
                            }
                        }
                        if (trend.intervalPoints.size >= 2) {
                            Sparkline(trend.intervalPoints, lineColor = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            if (data.moistureTrends.isNotEmpty()) {
                if (data.wateringTrends.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    "Soil moisture vs ideal range",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                data.moistureTrends.take(5).forEach { trend ->
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Text(
                            trend.plantName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Sparkline(
                            trend.points,
                            lineColor = MaterialTheme.colorScheme.tertiary,
                            rangeMin = trend.speciesMin,
                            rangeMax = trend.speciesMax
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrowthSectionCard(data: TrendsData) {
    var expanded by remember { mutableStateOf(false) }
    val currentMonth = remember { Calendar.getInstance().get(Calendar.MONTH) }
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.Height, "Growth")
            if (data.growthTrends.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                data.growthTrends.take(5).forEach { trend ->
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                trend.occupantName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            trend.currentHeightCm?.let { h ->
                                Text(
                                    "${"%.0f".format(h)} cm",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            trend.velocityCmPerMonth?.let { v ->
                                if (v > 0) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "+${"%.1f".format(v)} cm/mo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Sparkline(trend.points, lineColor = MaterialTheme.colorScheme.primary)
                        trend.maxHeightCm?.let { max ->
                            trend.currentHeightCm?.let { current ->
                                val progress = (current / max).coerceIn(0f, 1f)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Maturity",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    SuitabilityBar(
                                        (progress * 100).roundToInt(),
                                        modifier = Modifier.weight(1f),
                                        height = 6.dp
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${(progress * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (data.growthPhases.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Phases (active / dormant)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                data.growthPhases.take(5).forEach { gp ->
                    Text(
                        gp.occupantName,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    GrowthPhaseStrip(gp.phases, currentMonth)
                    Spacer(Modifier.height(6.dp))
                }
            }
            if (data.growthProjections.isNotEmpty() || data.growthVsPotSize.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when {
                            data.growthVsPotSize.isNotEmpty() && data.growthProjections.isNotEmpty() ->
                                "Pot size velocity & projections"
                            data.growthVsPotSize.isNotEmpty() -> "Growth vs pot size"
                            else -> "Height projections"
                        },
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
            }
            AnimatedVisibility(visible = expanded) {
                Column {
                    if (data.growthVsPotSize.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Avg velocity by pot diameter",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        val maxVel = data.growthVsPotSize.maxOfOrNull { kotlin.math.abs(it.avgGrowthVelocity) }
                            ?.takeIf { it > 1e-4f } ?: 1f
                        val barColors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.75f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f)
                        )
                        data.growthVsPotSize.forEachIndexed { i, bucket ->
                            val frac =
                                (kotlin.math.abs(bucket.avgGrowthVelocity) / maxVel).coerceIn(0f, 1f)
                            InsightsBreakdownBarRow(
                                label = bucket.potSizeLabel,
                                count = bucket.plantCount,
                                fraction = frac,
                                pctText = "${"%.1f".format(bucket.avgGrowthVelocity)} cm/mo",
                                countLabel = "plants",
                                barColor = barColors[i % barColors.size]
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    if (data.growthVsPotSize.isNotEmpty() && data.growthProjections.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Spacer(Modifier.height(8.dp))
                    }
                    if (data.growthProjections.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        data.growthProjections.take(6).forEach { p ->
                            val prog = (p.currentHeightCm / p.maxHeightCm.toFloat()).coerceIn(0f, 1f)
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        p.occupantName,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val eta = p.estimatedMonthsToMax?.let { m ->
                                        when {
                                            m >= 24f -> "~${(m / 12f).roundToInt()} yr"
                                            else -> "~${m.roundToInt()} mo"
                                        }
                                    } ?: "—"
                                    Text(
                                        eta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${"%.0f".format(p.currentHeightCm)} / ${p.maxHeightCm} cm",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    SuitabilityBar(
                                        (prog * 100).roundToInt(),
                                        modifier = Modifier.weight(1f),
                                        height = 6.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BloomSectionCard(data: TrendsData) {
    var bloomTrendExpanded by remember { mutableStateOf(false) }
    val currentMonth = remember { Calendar.getInstance().get(Calendar.MONTH) }
    val mismatchSpecies = data.bloomCalendarActualVsExpected.map { it.speciesName }.toSet()
    val calendarEntries = remember(data.bloomCalendar, mismatchSpecies) {
        data.bloomCalendar
            .sortedWith(compareBy({ !mismatchSpecies.contains(it.speciesName) }, { it.speciesName }))
            .take(6)
    }
    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.LocalFlorist, "Bloom history & calendar")
            if (data.bloomRecords.isNotEmpty()) {
                Text(
                    "Recent cycles",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                data.bloomRecords.take(5).forEach { record ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            record.occupantName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            val budDate = record.budTimestamp?.let { dateFormat.format(Date(it)) }
                            val bloomDate = record.bloomTimestamp?.let { dateFormat.format(Date(it)) }
                            if (budDate != null && bloomDate != null) {
                                Text(
                                    "Bud $budDate \u2192 Bloom $bloomDate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (bloomDate != null) {
                                Text(
                                    "Bloomed $bloomDate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (budDate != null) {
                                Text(
                                    "Bud $budDate (in progress)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            record.bloomDurationDays?.let { d ->
                                Text(
                                    "$d days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (calendarEntries.isNotEmpty()) {
                if (data.bloomRecords.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    "Expected vs actual (species)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MONTH_LABELS.forEach { m ->
                        Text(
                            m,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
                        Spacer(Modifier.width(4.dp))
                        Text("Both", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Expected",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.tertiary))
                        Spacer(Modifier.width(4.dp))
                        Text("Actual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(6.dp))
                calendarEntries.forEach { e ->
                    Column(modifier = Modifier.padding(bottom = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                e.speciesName,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (e.hasBloomedBefore) {
                                Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        "bloomed",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        BloomCalendarDualStrip(e.expectedMonths, e.actualMonths, currentMonth = currentMonth)
                    }
                }
            }
            if (data.bloomFrequencyTrends.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { bloomTrendExpanded = !bloomTrendExpanded },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Bloom frequency by year",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        if (bloomTrendExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedVisibility(visible = bloomTrendExpanded) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        data.bloomFrequencyTrends.take(10).forEach { trend ->
                            val trendColor = when (trend.trend) {
                                "increasing" -> MaterialTheme.colorScheme.primary
                                "decreasing" -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val trendArrow = when (trend.trend) {
                                "increasing" -> "\u2191"
                                "decreasing" -> "\u2193"
                                else -> "\u2192"
                            }
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        trend.speciesName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        trendArrow,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = trendColor
                                    )
                                }
                                trend.yearlyBlooms.takeLast(5).forEach { (year, count) ->
                                    Text(
                                        "$count blooms in $year",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityHeatmapCard(activity: List<MonthlyActivity>) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.CalendarMonth, "Care Activity")
            Spacer(Modifier.height(8.dp))
            ActivityHeatmap(activity)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Measurements + waterings per month", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }
        }
    }
}

// ================================================================
// Projections Tab
// ================================================================

@Composable
private fun ProjectionsTab(data: ProjectionsData, moveSuggestions: List<RoomMoveSuggestion>, onNavigateToPlant: (Long) -> Unit = {}) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "workload") { WorkloadSummaryCard(data) }

        if (data.lightGapAlerts.isNotEmpty()) {
            item(key = "light_gaps") { LightGapAlertsCard(data.lightGapAlerts, onNavigateToPlant) }
        }

        if (data.wateringForecast.isNotEmpty()) {
            item(key = "watering_forecast") { WateringForecastCard(data.wateringForecast) }
        }

        if (data.bloomForecast.isNotEmpty()) {
            item(key = "bloom_forecast") { BloomForecastCard(data.bloomForecast) }
        }

        if (data.repottingForecast.isNotEmpty()) {
            item(key = "repotting_forecast") { RepottingForecastCard(data.repottingForecast) }
        }

        if (data.repottingPlan.isNotEmpty()) {
            item(key = "repotting_plan") { RepottingPlannerSection(data.repottingPlan) }
        }

        if (moveSuggestions.isNotEmpty()) {
            item(key = "move_suggestions") {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        SectionHeader(Icons.Default.MoveDown, "Move Suggestions")
                        Spacer(Modifier.height(8.dp))
                        moveSuggestions.forEach { suggestion ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(suggestion.plantName, style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${suggestion.currentRoom} \u2192 ${suggestion.suggestedRoom}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(suggestion.reason, style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkloadSummaryCard(data: ProjectionsData) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(data.weeklyWateringDays.toString(), style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("watering days", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
                    Text("this week", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("~${"%.0f".format(data.monthlyMeasurementAvg)}", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    Text("measurements", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
                    Text("per month", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f))
                }
            }
            if (data.typicalWateringDays.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Typical days: ${data.typicalWateringDays.joinToString(", ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (data.projectedWateringDaysPerWeek > 0f) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.4f))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WaterDrop, contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "~${"%.1f".format(data.projectedWateringDaysPerWeek)} watering days/week",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun WateringForecastCard(forecast: List<WateringForecastItem>) {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.WaterDrop, "Watering Forecast")
            Spacer(Modifier.height(8.dp))
            forecast.take(8).forEach { item ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val daysUntil = item.estimatedNextWatering?.let { ((it - now) / dayMs).toInt() }
                        val urgencyColor = when {
                            daysUntil == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            daysUntil <= 0 -> MaterialTheme.colorScheme.error
                            daysUntil <= 2 -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(urgencyColor))
                        Spacer(Modifier.width(8.dp))
                        Text(item.plantName, style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            item.estimatedNextWatering?.let { ts ->
                                Text(dateFormat.format(Date(ts)), style = MaterialTheme.typography.labelSmall,
                                    color = urgencyColor, fontWeight = FontWeight.SemiBold)
                                daysUntil?.let { d ->
                                    Text(
                                        when {
                                            d < 0 -> "${-d}d overdue"
                                            d == 0 -> "Today"
                                            d == 1 -> "Tomorrow"
                                            else -> "in ${d}d"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } ?: Text("Insufficient data", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item.weatherNote?.let { note ->
                        Text(
                            note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(start = 16.dp, top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BloomForecastCard(forecast: List<BloomForecastItem>) {
    val currentMonth = Calendar.getInstance().get(Calendar.MONTH)

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.LocalFlorist, "Bloom Calendar")
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MONTH_LABELS.forEach { m ->
                    Text(m, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
            forecast.take(8).forEach { item ->
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.speciesName, style = MaterialTheme.typography.labelSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (item.hasBloomedBefore) {
                            Spacer(Modifier.width(4.dp))
                            Surface(shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primaryContainer) {
                                Text("bloomed", style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                    Spacer(Modifier.height(1.dp))
                    BloomStrip(item.expectedMonths, currentMonth = currentMonth)
                }
            }
        }
    }
}

@Composable
private fun RepottingForecastCard(forecast: List<RepottingForecastItem>) {
    val overdueOrSoon = forecast.filter { it.urgency == RepotUrgency.OVERDUE || it.urgency == RepotUrgency.DUE_SOON }
    if (overdueOrSoon.isEmpty()) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                SectionHeader(Icons.Default.History, "Repotting Forecast")
                Spacer(Modifier.height(8.dp))
                Text("No urgent repotting needed", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.History, "Repotting Forecast", "${overdueOrSoon.size} need attention")
            Spacer(Modifier.height(8.dp))
            overdueOrSoon.take(8).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val color = when (item.urgency) {
                        RepotUrgency.OVERDUE -> MaterialTheme.colorScheme.error
                        RepotUrgency.DUE_SOON -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(8.dp))
                    Text(item.plantName, style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when (item.urgency) {
                            RepotUrgency.OVERDUE -> "Overdue"
                            RepotUrgency.DUE_SOON -> "Due soon"
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelSmall, color = color,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LightGapAlertsCard(alerts: List<LightGapAlert>, onNavigateToPlant: (Long) -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.WbSunny, "Light gap alerts", "${alerts.size} plants")
            Spacer(Modifier.height(6.dp))
            alerts.take(6).forEach { a ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(a.plantName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        TextButton(
                            onClick = { onNavigateToPlant(a.plantId) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Advisor", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Low DLI months:", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        a.deficientMonths.take(12).forEach { mi ->
                            val label = MONTH_LABELS.getOrElse(mi.coerceIn(0, 11)) { "?" }
                            Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)) {
                                Text(label, style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    val dliText = when {
                        a.currentDli != null && a.requiredDli != null ->
                            "DLI ~${"%.1f".format(a.currentDli)} vs ${"%.1f".format(a.requiredDli)} needed"
                        a.requiredDli != null -> "Needs ~${"%.1f".format(a.requiredDli)} DLI"
                        else -> null
                    }
                    dliText?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun yearMonthToMillis(ym: String): Long {
    val parts = ym.split("-")
    if (parts.size < 2) return 0L
    val y = parts[0].toIntOrNull() ?: return 0L
    val mo = parts[1].toIntOrNull() ?: return 0L
    val cal = Calendar.getInstance()
    cal.set(y, (mo - 1).coerceIn(0, 11), 1, 0, 0, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun hasWaterAnalysisContent(data: TrendsData): Boolean =
    data.seasonalWaterDemand.isNotEmpty() ||
        data.overUnderAlerts.isNotEmpty() ||
        data.moistureDecayCurves.isNotEmpty() ||
        data.potSizeCorrelation.isNotEmpty() ||
        data.soilRetention.isNotEmpty() ||
        data.fertilizationCadence.isNotEmpty() ||
        data.fertilizerComposition.isNotEmpty() ||
        data.fertilizerProductOverview.isNotEmpty()

private fun hasEnvironmentalContent(data: TrendsData): Boolean =
    data.environmentalTrends.isNotEmpty() ||
        data.correlations.isNotEmpty() ||
        data.healthScoreHistory.size >= 2

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaterAnalysisCard(data: TrendsData) {
    var expanded by remember { mutableStateOf(false) }
    val alertCount = data.overUnderAlerts.size
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Water analysis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (alertCount > 0) {
                        Text("$alertCount alerts", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (data.overUnderAlerts.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    data.overUnderAlerts.take(6).forEach { al ->
                        val over = al.type == "overwatered"
                        val bg = if (over) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.tertiaryContainer
                        val fg = if (over) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onTertiaryContainer
                        Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                            Text(
                                "${al.plantName}: ${al.type}",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    if (data.seasonalWaterDemand.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Seasonal demand", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        SeasonalWaterDemandBars(data.seasonalWaterDemand.takeLast(12))
                    }

                    if (data.moistureDecayCurves.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Dry-down rate", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val sortedDesc = data.moistureDecayCurves.sortedByDescending { it.decayRate }
                        val maxRate = sortedDesc.maxOf { it.decayRate }.coerceAtLeast(0.01f)
                        val fast = sortedDesc.take(3)
                        val slow = data.moistureDecayCurves.sortedBy { it.decayRate }.take(3)
                        Text("Fastest", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        fast.forEach { c ->
                            InsightsBreakdownBarRow(
                                label = c.plantName,
                                count = c.dataPoints.size,
                                fraction = (c.decayRate / maxRate).coerceIn(0f, 1f),
                                pctText = "%.2f/day".format(c.decayRate),
                                countLabel = "pts"
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text("Slowest", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        slow.forEach { c ->
                            InsightsBreakdownBarRow(
                                label = c.plantName,
                                count = c.dataPoints.size,
                                fraction = (c.decayRate / maxRate).coerceIn(0f, 1f),
                                pctText = "%.2f/day".format(c.decayRate),
                                countLabel = "pts",
                                barColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }

                    if (data.potSizeCorrelation.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Pot size vs watering interval", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val maxInt = data.potSizeCorrelation.maxOf { it.avgWateringIntervalDays }.coerceAtLeast(0.01f)
                        data.potSizeCorrelation.take(6).forEach { row ->
                            InsightsBreakdownBarRow(
                                label = row.label,
                                count = row.plantCount,
                                fraction = (row.avgWateringIntervalDays / maxInt).coerceIn(0f, 1f),
                                pctText = "~${"%.0f".format(row.avgWateringIntervalDays)}d · Ø${"%.0f".format(row.avgDiameterCm)} cm",
                                countLabel = "plants"
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }

                    if (data.soilRetention.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Soil vs retention (dry-down)", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val maxR = data.soilRetention.maxOf { it.avgDecayRatePerDay }.coerceAtLeast(0.01f)
                        data.soilRetention.take(6).forEach { s ->
                            InsightsBreakdownBarRow(
                                label = s.soilType,
                                count = s.plantCount,
                                fraction = (s.avgDecayRatePerDay / maxR).coerceIn(0f, 1f),
                                pctText = "%.2f/day".format(s.avgDecayRatePerDay),
                                countLabel = "plants"
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }

                    if (data.fertilizationCadence.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Fertilization cadence", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val fmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
                        data.fertilizationCadence.take(6).forEach { f ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(f.plantName, style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val interval = f.avgDaysBetween?.let { "~${"%.0f".format(it)}d" } ?: "—"
                                Text(interval, style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                f.lastFertilized?.let { ts ->
                                    Text(fmt.format(Date(ts)), style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (data.fertilizerComposition.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Fertilizer by plant", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val fmtComp = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
                        data.fertilizerComposition.take(12).forEach { row ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(
                                    row.plantName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        row.productName,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        row.npk,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    Text(
                                        "${row.usageCount}×",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                row.lastUsedAt?.let { ts ->
                                    Text(
                                        "Last: ${fmtComp.format(Date(ts))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    val fertAlerts = remember(data.fertilizerComposition) {
                        data.fertilizerComposition.mapNotNull { it.qualitativeAlert }.distinct()
                    }
                    if (fertAlerts.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Seasonal fertilizing alerts", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        fertAlerts.forEach { alert ->
                            Text(
                                alert,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }

                    if (data.fertilizerProductOverview.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Product usage (collection)", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val maxUses = data.fertilizerProductOverview.maxOf { it.totalUses }.coerceAtLeast(1)
                        data.fertilizerProductOverview.take(12).forEach { p ->
                            InsightsBreakdownBarRow(
                                label = p.productName,
                                count = p.totalUses,
                                fraction = p.totalUses.toFloat() / maxUses.toFloat(),
                                pctText = "NPK ${p.npk}",
                                countLabel = "uses",
                                barColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f)
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonalWaterDemandBars(rows: List<SeasonalWaterDemand>) {
    if (rows.isEmpty()) return
    val maxW = rows.maxOf { it.totalWaterings + it.totalFertilizations }.coerceAtLeast(1)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        rows.forEach { r ->
            val h = r.totalWaterings + r.totalFertilizations
            val frac = (h.toFloat() / maxW).coerceIn(0f, 1f)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(frac.coerceAtLeast(0.08f))
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f + 0.7f * frac))
                    )
                }
                val monthNum = r.yearMonth.substringAfter("-", "").toIntOrNull()
                val short = if (monthNum != null && monthNum in 1..12) {
                    java.text.DateFormatSymbols.getInstance().shortMonths[monthNum - 1]
                } else r.yearMonth
                Text(short, style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun GrowthPhaseStrip(segments: List<PhaseSegment>, currentMonth: Int) {
    Row(modifier = Modifier.fillMaxWidth().height(8.dp)) {
        for (m in 0..11) {
            val type = segments.firstOrNull { seg ->
                if (seg.startMonth <= seg.endMonth) m in seg.startMonth..seg.endMonth
                else m >= seg.startMonth || m <= seg.endMonth
            }?.type
            val isDormant = type == "dormant"
            val isCurrent = m == currentMonth
            val color = when {
                type != null && !isDormant -> MaterialTheme.colorScheme.primary.copy(alpha = if (isCurrent) 1f else 0.65f)
                type != null && isDormant -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                isCurrent -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 0.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun RoomComparisonCard(roomOrder: List<String>, comparison: Map<String, Map<String, Float>>) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.Home, "Room comparison", "${roomOrder.size} rooms")
            val metrics = listOf("Temperature" to "°C", "Humidity" to "%", "Light" to "lux", "Moisture" to "", "Suitability" to "%")
            metrics.forEach { (key, unit) ->
                Spacer(Modifier.height(8.dp))
                Text(key, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
                val maxV = roomOrder.maxOfOrNull { comparison[it]?.get(key) ?: 0f }?.coerceAtLeast(0.01f) ?: 0.01f
                roomOrder.take(8).forEach { room ->
                    val v = comparison[room]?.get(key) ?: 0f
                    val frac = (v / maxV).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(room, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.width(88.dp))
                        SuitabilityBar((frac * 100).roundToInt().coerceIn(0, 100), modifier = Modifier.weight(1f), height = 6.dp)
                        Spacer(Modifier.width(6.dp))
                        val num = if (key == "Suitability") "${v.roundToInt()}$unit" else "${"%.0f".format(v)}$unit"
                        Text(num, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun IndoorOutdoorDeltaCard(delta: Map<String, Float>) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.Park, "Outdoor − indoor (avg)", "climate delta")
            Spacer(Modifier.height(6.dp))
            val temp = delta["Temperature"]
            val hum = delta["Humidity"]
            val light = delta["Light"]
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                temp?.let {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Temp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val s = (if (it >= 0) "+" else "") + "%.1f".format(it) + "°C"
                        Text(s, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                hum?.let {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Humidity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val s = (if (it >= 0) "+" else "") + "%.0f".format(it) + "%"
                        Text(s, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                light?.let {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Light", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val s = (if (it >= 0) "+" else "") + "%.0f".format(it) + " lux"
                        Text(s, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvironmentalTrendsCard(data: TrendsData) {
    var expanded by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Thermostat, contentDescription = null, modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Environmental trends", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val temps = data.environmentalTrends.filter { it.label.startsWith("Temperature ·") }.take(3)
            val hums = data.environmentalTrends.filter { it.label.startsWith("Humidity ·") }.take(3)
            val phs = data.environmentalTrends.filter { it.label.startsWith("pH ·") }.take(3)

            if (temps.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Temperature", style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                temps.forEach { t ->
                    Text(t.label.removePrefix("Temperature · "), style = MaterialTheme.typography.labelSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (t.points.size >= 2) Sparkline(t.points, lineColor = MaterialTheme.colorScheme.error, height = 32.dp)
                    Spacer(Modifier.height(4.dp))
                }
            }
            if (hums.isNotEmpty()) {
                Text("Humidity", style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                hums.forEach { h ->
                    Text(h.label.removePrefix("Humidity · "), style = MaterialTheme.typography.labelSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (h.points.size >= 2) Sparkline(h.points, lineColor = MaterialTheme.colorScheme.primary, height = 32.dp)
                    Spacer(Modifier.height(4.dp))
                }
            }

            if (phs.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Science, contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(6.dp))
                            Text("pH drift", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        phs.forEach { ph ->
                            Text(ph.label.removePrefix("pH · "), style = MaterialTheme.typography.labelSmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (ph.points.size >= 2) {
                                Sparkline(
                                    ph.points,
                                    lineColor = MaterialTheme.colorScheme.error,
                                    height = 32.dp,
                                    rangeMin = ph.speciesMin,
                                    rangeMax = ph.speciesMax
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    if (data.correlations.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Correlations", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        data.correlations.take(5).forEach { c ->
                            Spacer(Modifier.height(6.dp))
                            Text(c.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            Text(c.description, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${c.factor1Label} · ${c.factor2Label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2
                                )
                                val r = c.correlationStrength
                                SuitabilityBar(
                                    (kotlin.math.abs(r) * 100).roundToInt().coerceIn(0, 100),
                                    modifier = Modifier.width(80.dp),
                                    height = 6.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("%.2f".format(r), style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (data.lightSeasonalPatterns.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Light seasonality by room",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Average measured lux per calendar month",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            MONTH_LABELS.forEach { m ->
                                Text(
                                    m,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        data.lightSeasonalPatterns.take(8).forEach { pattern ->
                            Text(
                                pattern.roomName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            pattern.speciesMinDli?.let { dli ->
                                Text(
                                    "Strictest species min DLI ${"%.1f".format(dli)} mol/m²/d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                )
                            }
                            MonthlyLuxSparkline(
                                monthlyAvgLux = pattern.monthlyAvgLux,
                                lineColor = MaterialTheme.colorScheme.tertiary,
                                height = 36.dp
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    if (data.healthScoreHistory.size >= 2) {
                        Spacer(Modifier.height(10.dp))
                        Text("Health score history", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val pts = data.healthScoreHistory.map {
                            DataPoint(yearMonthToMillis(it.yearMonth), it.score * 100f)
                        }.sortedBy { it.timestamp }
                        Sparkline(pts, lineColor = MaterialTheme.colorScheme.primary, height = 40.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CarePatternsCard(data: TrendsData) {
    var expanded by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Care patterns", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (data.careIntensity.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Care intensity", style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                val maxS = data.careIntensity.maxOf { it.score }.coerceAtLeast(0.01f)
                data.careIntensity.sortedByDescending { it.score }.take(6).forEach { ci ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ci.plantName, style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("%.1f".format(ci.score), style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold)
                    }
                    SuitabilityBar(
                        ((ci.score / maxS) * 100).roundToInt().coerceIn(0, 100),
                        modifier = Modifier.fillMaxWidth(),
                        height = 6.dp
                    )
                    Text(
                        "${"%.1f".format(ci.wateringsPerWeek)} water/wk · ${"%.1f".format(ci.measurementsPerWeek)} measure/wk · ${ci.outOfRangeCount} oor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    if (data.dayOfWeekPatterns.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Day of week", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val maxD = data.dayOfWeekPatterns.maxOf { it.wateringCount + it.measurementCount }.coerceAtLeast(1)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            data.dayOfWeekPatterns.sortedBy { it.dayOfWeek }.forEach { d ->
                                val sum = d.wateringCount + d.measurementCount
                                val frac = sum.toFloat() / maxD
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(36.dp),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(frac.coerceAtLeast(0.06f))
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f + 0.65f * frac))
                                        )
                                    }
                                    Text(
                                        d.dayName.take(3),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    if (data.timeOfDayPatterns.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Time of day", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val byHour = data.timeOfDayPatterns.associateBy { it.hour }
                        val maxH = (0..23).maxOf { h ->
                            byHour[h]?.let { it.wateringCount + it.measurementCount } ?: 0
                        }.coerceAtLeast(1)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            for (h in 0..23) {
                                val sum = byHour[h]?.let { it.wateringCount + it.measurementCount } ?: 0
                                val frac = sum.toFloat() / maxH
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(frac.coerceAtLeast(0.04f))
                                                .clip(RoundedCornerShape(1.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f + 0.65f * frac))
                                        )
                                    }
                                    if (h % 6 == 0) {
                                        Text(
                                            "$h",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 7.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Spacer(Modifier.height(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeglectAlertsCard(alerts: List<NeglectAlert>) {
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionHeader(Icons.Default.Warning, "Overdue watering", "${alerts.size} plants")
            alerts.take(6).forEach { a ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(a.plantName, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${a.daysSinceLastWatering}d since last water",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            "expected every ~${a.expectedIntervalDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionIntelligenceCard(data: TrendsData) {
    var expanded by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Timeline, contentDescription = null, modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Collection intelligence", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (data.collectionTimeline.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Recent activity", style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                data.collectionTimeline.takeLast(5).asReversed().forEach { ev ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            dateFmt.format(Date(ev.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(56.dp)
                        )
                        Text(
                            ev.type,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.width(72.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            ev.plantName,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    if (data.speciesPerformance.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Species performance", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        val maxC = data.speciesPerformance.maxOf { it.compositeScore }.coerceAtLeast(0.01f)
                        data.speciesPerformance.take(5).forEach { sp ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    sp.speciesName,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${(sp.compositeScore * 100).roundToInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            SuitabilityBar(
                                ((sp.compositeScore / maxC) * 100).roundToInt().coerceIn(0, 100),
                                modifier = Modifier.fillMaxWidth(),
                                height = 6.dp
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    if (data.photoStats.isNotEmpty()) {
                        Text("Most photographed", style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        data.photoStats.sortedByDescending { it.photoCount }.take(5).forEach { ps ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    ps.plantName,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${ps.photoCount} (${ps.bloomPhotoCount} bloom)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================================================================
// Shared helpers
// ================================================================

@Composable
private fun SectionHeader(icon: ImageVector, title: String, trailing: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        trailing?.let {
            Text(it, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatChip(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
