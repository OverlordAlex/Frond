package com.itsabugnotafeature.planttracker.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.itsabugnotafeature.planttracker.MainActivity
import com.itsabugnotafeature.planttracker.R
import com.itsabugnotafeature.planttracker.data.PlantDatabase
import com.itsabugnotafeature.planttracker.data.api.OpenMeteoClient
import com.itsabugnotafeature.planttracker.data.api.WateringWeatherNotes
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.TimeUnit

class WateringReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        OpenMeteoClient.fetchForecast(applicationContext)
        val forecast = OpenMeteoClient.getStoredForecast(applicationContext)

        val db = PlantDatabase.getInstance(applicationContext)
        val repository = PlantRepository(db)
        val plants = repository.getActivePlantsWithPhotos().first()
        val locations = repository.getLocationsSnapshot().associateBy { it.id }

        val todayStart = todayStartMillis()
        var needsWaterCount = 0
        val weatherNotesByPlant = mutableMapOf<Long, String>()

        for (pw in plants) {
            val nextMs = repository.getNextWateringEstimate(pw.plant.id)
            val needsWater = if (nextMs == null) {
                pw.plant.lastWateredAt == null
            } else {
                toStartOfDay(nextMs) <= todayStart
            }
            if (!needsWater) continue
            needsWaterCount++

            val loc = pw.plant.locationId?.let { locations[it] }
            val isOutdoor = loc?.isOutdoors == true
            val recentHumidity = repository.getMeasurements(pw.plant.id).first()
                .sortedByDescending { it.measuredAt }
                .take(5)
                .mapNotNull { it.humidity }
                .takeIf { it.isNotEmpty() }
                ?.average()
                ?.toFloat()
            val note = WateringWeatherNotes.note(isOutdoor, pw.species.minHumidity, recentHumidity, forecast)
            if (note != null) weatherNotesByPlant[pw.plant.id] = note
        }

        storeWateringReminderWeatherContext(applicationContext, weatherNotesByPlant)

        if (needsWaterCount > 0) {
            val lines = weatherNotesByPlant.values.distinct().sorted()
            showNotification(needsWaterCount, lines)
        }

        return Result.success()
    }

    private fun showNotification(count: Int, weatherLines: List<String>) {
        createChannel()

        if (ContextCompat.checkSelfPermission(
                applicationContext, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val text = if (count == 1) "1 plant needs watering" else "$count plants need watering"

        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Frond")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (weatherLines.isNotEmpty()) {
            val bigText = text + "\n\n" + weatherLines.joinToString("\n")
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        }

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, builder.build())
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Watering Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily reminders when plants need watering"
        }
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun todayStartMillis(): Long = toStartOfDay(System.currentTimeMillis())

    private fun toStartOfDay(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    companion object {
        private const val CHANNEL_ID = "watering_reminders"
        private const val NOTIFICATION_ID = 1001
        private const val WORK_NAME = "watering_reminder"
        private const val WEATHER_PREFS = "watering_reminder_weather"
        private const val KEY_PLANT_NOTES_JSON = "plant_notes_json"

        private fun storeWateringReminderWeatherContext(context: Context, notes: Map<Long, String>) {
            val json = JSONObject()
            notes.forEach { (id, note) -> json.put(id.toString(), note) }
            context.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PLANT_NOTES_JSON, json.toString())
                .apply()
        }

        fun schedule(context: Context) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            val initialDelay = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<WateringReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
