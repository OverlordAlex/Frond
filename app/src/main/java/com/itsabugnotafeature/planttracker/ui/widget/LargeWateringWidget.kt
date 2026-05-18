package com.itsabugnotafeature.planttracker.ui.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.itsabugnotafeature.planttracker.MainActivity
import com.itsabugnotafeature.planttracker.R
import java.io.File

private val launchAppIntent = Intent().apply {
    setClassName(
        "com.itsabugnotafeature.planttracker",
        "com.itsabugnotafeature.planttracker.MainActivity"
    )
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
}

class LargeWateringWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(
        setOf(COMPACT, MEDIUM, FULL)
    )

    companion object {
        private val COMPACT = DpSize(120.dp, 57.dp)
        private val MEDIUM = DpSize(200.dp, 57.dp)
        private val FULL = DpSize(280.dp, 57.dp)
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetDataProvider.getWidgetData(context)
        val photoBitmap = data.plantOfDay?.photoPath?.let { loadScaledBitmap(it, 200) }

        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                when {
                    size.width >= FULL.width -> FullStrip(data, photoBitmap)
                    size.width >= MEDIUM.width -> MediumStrip(data, photoBitmap)
                    else -> CompactStrip(data)
                }
            }
        }
    }

    private fun loadScaledBitmap(path: String, maxDim: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        val scale = maxOf(1, minOf(opts.outWidth, opts.outHeight) / maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = scale }
        val bitmap = BitmapFactory.decodeFile(path, decodeOpts) ?: return null

        val rotation = try {
            when (ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (_: Exception) { 0f }

        if (rotation == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(rotation) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

private fun plantDetailIntent(plantId: Long): Intent =
    Intent().apply {
        setClassName(
            "com.itsabugnotafeature.planttracker",
            "com.itsabugnotafeature.planttracker.MainActivity"
        )
        putExtra(MainActivity.EXTRA_PLANT_ID, plantId)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

@Composable
private fun WateringBadge(data: WidgetData) {
    val c = data.colors
    if (data.plantsNeedingWater > 0) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = GlanceModifier.padding(horizontal = 6.dp)
        ) {
            Text(
                text = "${data.plantsNeedingWater}",
                style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, color = ColorProvider(c.accent))
            )
            Text(
                text = "thirsty",
                style = TextStyle(fontSize = 9.sp, textAlign = TextAlign.Center,
                    color = ColorProvider(c.subtle)),
                maxLines = 1
            )
        }
    } else if (data.daysToNextWatering != null) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = GlanceModifier.padding(horizontal = 6.dp)
        ) {
            Text(
                text = "${data.daysToNextWatering}d",
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, color = ColorProvider(c.primary))
            )
            Text(
                text = "to next",
                style = TextStyle(fontSize = 9.sp, textAlign = TextAlign.Center,
                    color = ColorProvider(c.subtle)),
                maxLines = 1
            )
        }
    } else {
        Text(
            text = "\uD83C\uDF3F",
            style = TextStyle(fontSize = 18.sp, textAlign = TextAlign.Center),
            modifier = GlanceModifier.padding(horizontal = 6.dp)
        )
    }
}

@Composable
private fun PlantTitleWithBirthdayBadge(plant: PlantOfDayData?, colors: SeasonalWidgetColors) {
    val c = colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (plant?.isBirthday == true) {
            Image(
                provider = ImageProvider(R.drawable.ic_party_hat),
                contentDescription = null,
                modifier = GlanceModifier.size(14.dp).padding(end = 4.dp)
            )
        }
        Text(
            text = plant?.commonName ?: "Frond",
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = ColorProvider(c.primary)),
            maxLines = 1
        )
    }
}

@Composable
private fun CompactStrip(data: WidgetData) {
    val c = data.colors
    Row(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(c.bg))
            .padding(4.dp).clickable(actionStartActivity(launchAppIntent)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        WateringBadge(data)
    }
}

@Composable
private fun MediumStrip(data: WidgetData, photoBitmap: Bitmap?) {
    val plant = data.plantOfDay
    val c = data.colors
    val clickAction = if (plant != null) actionStartActivity(plantDetailIntent(plant.plantId))
        else actionStartActivity(launchAppIntent)

    Row(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(c.bg))
            .clickable(clickAction),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (photoBitmap != null) {
            Image(
                provider = ImageProvider(photoBitmap),
                contentDescription = plant?.commonName,
                modifier = GlanceModifier.fillMaxHeight().width(64.dp).cornerRadius(8.dp),
                contentScale = ContentScale.Crop
            )
            Spacer(GlanceModifier.width(6.dp))
        }
        Column(modifier = GlanceModifier.defaultWeight()) {
            PlantTitleWithBirthdayBadge(plant, c)
            plant?.careTips?.let {
                Text(
                    text = it,
                    style = TextStyle(fontSize = 9.sp, color = ColorProvider(c.subtle)),
                    maxLines = 2
                )
            } ?: plant?.origin?.let {
                Text(
                    text = "\uD83C\uDF0D $it",
                    style = TextStyle(fontSize = 9.sp, color = ColorProvider(c.subtle)),
                    maxLines = 1
                )
            }
        }
        WateringBadge(data)
    }
}

@Composable
private fun FullStrip(data: WidgetData, photoBitmap: Bitmap?) {
    val plant = data.plantOfDay
    val c = data.colors
    val clickAction = if (plant != null) actionStartActivity(plantDetailIntent(plant.plantId))
        else actionStartActivity(launchAppIntent)

    Row(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(c.bg))
            .padding(end = 4.dp).clickable(clickAction),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (photoBitmap != null) {
            Image(
                provider = ImageProvider(photoBitmap),
                contentDescription = plant?.commonName,
                modifier = GlanceModifier.fillMaxHeight().width(72.dp).cornerRadius(8.dp),
                contentScale = ContentScale.Crop
            )
            Spacer(GlanceModifier.width(8.dp))
        }
        Column(modifier = GlanceModifier.defaultWeight()) {
            PlantTitleWithBirthdayBadge(plant, c)
            plant?.careTips?.let {
                Text(
                    text = it,
                    style = TextStyle(fontSize = 9.sp, color = ColorProvider(c.subtle)),
                    maxLines = 3
                )
            } ?: run {
                plant?.scientificName?.let {
                    Text(
                        text = it,
                        style = TextStyle(fontSize = 10.sp, fontStyle = FontStyle.Italic,
                            color = ColorProvider(c.subtle)),
                        maxLines = 1
                    )
                }
                plant?.careSummary?.let {
                    Text(
                        text = it,
                        style = TextStyle(fontSize = 9.sp, color = ColorProvider(c.subtle)),
                        maxLines = 2
                    )
                }
            }
        }
        WateringBadge(data)
    }
}

class LargeWateringWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeWateringWidget()
}
