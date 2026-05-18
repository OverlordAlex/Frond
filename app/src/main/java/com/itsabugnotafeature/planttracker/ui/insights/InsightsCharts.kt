package com.itsabugnotafeature.planttracker.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Calendar

@Composable
fun Sparkline(
    points: List<DataPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    rangeMin: Float? = null,
    rangeMax: Float? = null
) {
    if (points.size < 2) return

    val rangeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
    Canvas(modifier = modifier.height(height).fillMaxWidth()) {
        val w = size.width
        val h = size.height
        val minVal = points.minOf { it.value }
        val maxVal = points.maxOf { it.value }
        val range = (maxVal - minVal).coerceAtLeast(0.1f)
        val padding = range * 0.1f
        val effectiveMin = minVal - padding
        val effectiveMax = maxVal + padding
        val effectiveRange = (effectiveMax - effectiveMin).coerceAtLeast(1e-6f)

        if (rangeMin != null && rangeMax != null) {
            val bandTop = h - ((rangeMax - effectiveMin) / effectiveRange * h)
            val bandBottom = h - ((rangeMin - effectiveMin) / effectiveRange * h)
            drawRect(
                color = rangeColor,
                topLeft = Offset(0f, bandTop.coerceAtLeast(0f)),
                size = androidx.compose.ui.geometry.Size(w, (bandBottom - bandTop).coerceAtLeast(0f))
            )
        }

        val path = Path()
        points.forEachIndexed { i, pt ->
            val x = if (points.size > 1) (i.toFloat() / (points.size - 1)) * w else w / 2
            val y = h - ((pt.value - effectiveMin) / effectiveRange * h)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        val lastIdx = points.lastIndex
        val lastX = if (points.size > 1) (lastIdx.toFloat() / (points.size - 1)) * w else w / 2
        val lastY = h - ((points.last().value - effectiveMin) / effectiveRange * h)
        drawCircle(color = lineColor, radius = 3.dp.toPx(), center = Offset(lastX, lastY))
    }
}

@Composable
fun MonthlyLuxSparkline(
    monthlyAvgLux: List<Float?>,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    lineColor: Color = MaterialTheme.colorScheme.tertiary
) {
    if (monthlyAvgLux.size != 12) return
    val valid = monthlyAvgLux.mapIndexedNotNull { monthIdx, v -> v?.let { monthIdx to it } }
    if (valid.isEmpty()) return
    Canvas(modifier = modifier.height(height).fillMaxWidth()) {
        val w = size.width
        val h = size.height
        val vals = valid.map { it.second }
        val minV = vals.minOrNull()!!
        val maxV = vals.maxOrNull()!!
        val span = (maxV - minV).coerceAtLeast(1f)
        val pad = span * 0.08f
        val effMin = minV - pad
        val effMax = maxV + pad
        val effR = (effMax - effMin).coerceAtLeast(1e-6f)
        if (valid.size >= 2) {
            val path = Path()
            valid.forEachIndexed { i, (monthIdx, v) ->
                val x = monthIdx / 11f * w
                val y = h - ((v - effMin) / effR * h)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        }
        valid.forEach { (monthIdx, v) ->
            val x = monthIdx / 11f * w
            val y = h - ((v - effMin) / effR * h)
            drawCircle(color = lineColor, radius = 2.5.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
fun ActivityHeatmap(
    monthlyActivity: List<MonthlyActivity>,
    modifier: Modifier = Modifier
) {
    if (monthlyActivity.isEmpty()) return

    val maxTotal = monthlyActivity.maxOf { it.measurementCount + it.wateringCount }.coerceAtLeast(1)
    val displayMonths = monthlyActivity.takeLast(24)

    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val monthNames = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            displayMonths.forEach { month ->
                val total = month.measurementCount + month.wateringCount
                val intensity = (total.toFloat() / maxTotal).coerceIn(0f, 1f)
                val color = if (total > 0) primaryColor.copy(alpha = 0.2f + intensity * 0.8f) else surfaceColor

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color),
                    contentAlignment = Alignment.Center
                ) {
                    if (total > 0) {
                        Text(
                            total.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (intensity > 0.5f)
                                MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            fontSize = MaterialTheme.typography.labelSmall.fontSize
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            var lastYear = ""
            displayMonths.forEach { month ->
                val parts = month.yearMonth.split("-")
                val year = parts.getOrNull(0) ?: ""
                val monthIdx = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
                val monthLabel = monthNames.getOrElse(monthIdx) { "?" }
                val showYear = year != lastYear
                lastYear = year
                val label = if (showYear && displayMonths.size > 6) {
                    "'${year.takeLast(2)}"
                } else {
                    monthLabel
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showYear && displayMonths.size > 6)
                        MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (showYear && displayMonths.size > 6)
                        androidx.compose.ui.text.font.FontWeight.Bold
                    else null,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ClimateGauge(
    label: String,
    value: Float?,
    unit: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            if (value != null) "${"%.0f".format(value)}$unit" else "—",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (value != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SuitabilityBar(
    pct: Int,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val color = when {
        pct >= 75 -> MaterialTheme.colorScheme.primary
        pct >= 50 -> MaterialTheme.colorScheme.tertiary
        pct > 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val fraction = (pct / 100f).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .width(maxWidth * fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}

@Composable
fun BloomStrip(
    expectedMonths: Set<Int>,
    modifier: Modifier = Modifier,
    currentMonth: Int = Calendar.getInstance().get(Calendar.MONTH)
) {
    Row(modifier = modifier.fillMaxWidth().height(8.dp)) {
        for (m in 0..11) {
            val isBloom = m in expectedMonths
            val isCurrent = m == currentMonth
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 0.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when {
                            isBloom && isCurrent -> MaterialTheme.colorScheme.primary
                            isBloom -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            isCurrent -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
            )
        }
    }
}

@Composable
fun BloomCalendarDualStrip(
    expectedMonths: Set<Int>,
    actualMonths: Set<Int>,
    modifier: Modifier = Modifier,
    currentMonth: Int = Calendar.getInstance().get(Calendar.MONTH)
) {
    Row(modifier = modifier.fillMaxWidth().height(8.dp)) {
        for (m in 0..11) {
            val exp = m in expectedMonths
            val act = m in actualMonths
            val isCurrent = m == currentMonth
            val color = when {
                exp && act -> MaterialTheme.colorScheme.primary
                act -> MaterialTheme.colorScheme.tertiary
                exp -> MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                isCurrent -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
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
fun InsightsBreakdownBarRow(
    label: String,
    count: Int,
    fraction: Float,
    pctText: String,
    countLabel: String = "",
    barColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val suffix = if (countLabel.isNotEmpty()) " $countLabel" else ""
            Text(
                "$count$suffix ($pctText)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(2.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            val barWidth = maxWidth * fraction.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .width(barWidth.coerceAtLeast(2.dp))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}
