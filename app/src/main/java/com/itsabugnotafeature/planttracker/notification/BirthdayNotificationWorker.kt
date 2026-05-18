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
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import com.itsabugnotafeature.planttracker.util.BirthdayHelper
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class BirthdayNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = PlantDatabase.getInstance(applicationContext)
        val repository = PlantRepository(db)
        val plants = repository.getActivePlantsWithPhotos().first()

        val birthdayPlants = plants.filter { pw ->
            BirthdayHelper.isBirthdayToday(pw.plant.acquiredAt, pw.plant.createdAt)
        }

        if (birthdayPlants.isNotEmpty()) {
            showNotification(birthdayPlants.map { pw ->
                val years = BirthdayHelper.yearsInCollection(pw.plant.acquiredAt, pw.plant.createdAt)
                val name = pw.species.commonName
                "$name — $years ${if (years == 1) "year" else "years"}"
            })
        }

        return Result.success()
    }

    private fun showNotification(plantLines: List<String>) {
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

        val title = if (plantLines.size == 1) "Happy Plant Birthday!" else "Plant Birthdays Today!"
        val text = if (plantLines.size == 1) {
            plantLines.first() + " in your collection!"
        } else {
            "${plantLines.size} plants have birthdays today"
        }

        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (plantLines.size > 1) {
            val bigText = plantLines.joinToString("\n")
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        }

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, builder.build())
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Plant Birthdays",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Notifications when your plants have acquisition anniversaries"
        }
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "plant_birthdays"
        private const val NOTIFICATION_ID = 1002
        private const val WORK_NAME = "birthday_check"

        fun schedule(context: Context) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 8)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            val initialDelay = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<BirthdayNotificationWorker>(1, TimeUnit.DAYS)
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
