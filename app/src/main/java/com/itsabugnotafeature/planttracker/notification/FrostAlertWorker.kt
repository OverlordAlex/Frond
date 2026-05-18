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
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Checks outdoor plants against upcoming monthly temperatures:
 * - "Move inside" when next month's historic low < species minTempC (once per cooling season)
 * - "Move outside" when two consecutive months have lows above minTempC (once per warming season)
 */
class FrostAlertWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val temps = OpenMeteoClient.getStoredMonthlyTemps(applicationContext) ?: return Result.success()

        val db = PlantDatabase.getInstance(applicationContext)
        val repository = PlantRepository(db)
        val plants = repository.getActivePlantsWithPhotos().first()
        val locations = repository.getLocationsSnapshot()
        val locationMap = locations.associateBy { it.id }

        val currentMonth = Calendar.getInstance().get(Calendar.MONTH) + 1
        val nextMonth = if (currentMonth == 12) 1 else currentMonth + 1
        val prevMonth = if (currentMonth == 1) 12 else currentMonth - 1

        val nextMonthLow = temps.find { it.month == nextMonth }?.avgMinC ?: return Result.success()
        val currentMonthLow = temps.find { it.month == currentMonth }?.avgMinC ?: return Result.success()
        val prevMonthLow = temps.find { it.month == prevMonth }?.avgMinC ?: return Result.success()

        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastMoveInsideMonth = prefs.getInt(KEY_LAST_MOVE_INSIDE, -1)
        val lastMoveOutsideMonth = prefs.getInt(KEY_LAST_MOVE_OUTSIDE, -1)

        val moveInsidePlants = mutableListOf<String>()
        val moveOutsidePlants = mutableListOf<String>()

        for (pw in plants) {
            val loc = pw.plant.locationId?.let { locationMap[it] } ?: continue
            if (!loc.isOutdoors) continue
            val minTemp = pw.species.minTempC ?: continue

            if (nextMonthLow < minTemp && lastMoveInsideMonth != currentMonth) {
                moveInsidePlants.add(pw.species.commonName)
            }

            if (currentMonthLow >= minTemp && prevMonthLow >= minTemp && lastMoveOutsideMonth != currentMonth) {
                moveOutsidePlants.add(pw.species.commonName)
            }
        }

        val editor = prefs.edit()

        if (moveInsidePlants.isNotEmpty()) {
            showNotification(
                MOVE_INSIDE_ID,
                "Move plants indoors",
                buildMessage(moveInsidePlants, "cold"),
                "Temperatures are dropping — consider moving these outdoor plants inside."
            )
            editor.putInt(KEY_LAST_MOVE_INSIDE, currentMonth)
        }

        if (moveOutsidePlants.isNotEmpty()) {
            showNotification(
                MOVE_OUTSIDE_ID,
                "Safe to move plants outside",
                buildMessage(moveOutsidePlants, "warm"),
                "Temperatures have been warm for two months — these plants can go back outside."
            )
            editor.putInt(KEY_LAST_MOVE_OUTSIDE, currentMonth)
        }

        editor.apply()
        return Result.success()
    }

    private fun buildMessage(plants: List<String>, type: String): String {
        val names = if (plants.size <= 3) plants.joinToString(", ")
        else "${plants.take(3).joinToString(", ")} +${plants.size - 3} more"

        return when (type) {
            "cold" -> "$names may need to come inside soon"
            else -> "$names can safely go back outside"
        }
    }

    private fun showNotification(id: Int, title: String, text: String, bigText: String) {
        createChannel()

        if (ContextCompat.checkSelfPermission(
                applicationContext, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, id, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(id, notification)
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Frost & Temperature Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when outdoor plants need to be moved due to temperature changes"
        }
        applicationContext.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "frost_alerts"
        private const val MOVE_INSIDE_ID = 2001
        private const val MOVE_OUTSIDE_ID = 2002
        private const val WORK_NAME = "frost_alert"
        private const val PREFS_NAME = "frost_alert_prefs"
        private const val KEY_LAST_MOVE_INSIDE = "last_move_inside_month"
        private const val KEY_LAST_MOVE_OUTSIDE = "last_move_outside_month"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<FrostAlertWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(1, TimeUnit.HOURS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
