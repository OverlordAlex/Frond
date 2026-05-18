package com.itsabugnotafeature.planttracker.ui.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

private val launchAppIntent = Intent().apply {
    setClassName(
        "com.itsabugnotafeature.planttracker",
        "com.itsabugnotafeature.planttracker.MainActivity"
    )
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
}

class SmallWateringWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetDataProvider.getWidgetData(context)
        provideContent {
            GlanceTheme {
                SmallWidgetContent(data)
            }
        }
    }
}

@Composable
private fun SmallWidgetContent(data: WidgetData) {
    val c = data.colors
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(c.bg))
            .padding(8.dp)
            .clickable(actionStartActivity(launchAppIntent)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (data.plantsNeedingWater > 0) {
            Text(
                text = "${data.plantsNeedingWater}",
                style = TextStyle(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = ColorProvider(c.accent)
                )
            )
            Text(
                text = if (data.plantsNeedingWater == 1) "plant\nneeds water" else "plants\nneed water",
                style = TextStyle(
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    color = ColorProvider(c.subtle)
                )
            )
        } else if (data.daysToNextWatering != null) {
            Text(
                text = "${data.daysToNextWatering}",
                style = TextStyle(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = ColorProvider(c.primary)
                )
            )
            Text(
                text = if (data.daysToNextWatering == 1) "day to\nnext water" else "days to\nnext water",
                style = TextStyle(
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    color = ColorProvider(c.subtle)
                )
            )
        } else {
            Text(
                text = "\uD83C\uDF3F",
                style = TextStyle(fontSize = 28.sp, textAlign = TextAlign.Center)
            )
            Text(
                text = "All happy!",
                style = TextStyle(
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    color = ColorProvider(c.primary)
                )
            )
        }
    }
}

class SmallWateringWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallWateringWidget()
}
