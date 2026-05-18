package com.itsabugnotafeature.planttracker.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class LightReadingState(
    val currentMax: Float,
    val elapsedMs: Long,
    val durationMs: Long,
    val isComplete: Boolean
)

class LightSensorReader(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    val isAvailable: Boolean get() = lightSensor != null

    fun readMaxOverTime(durationMs: Long = 8000L): Flow<LightReadingState> = callbackFlow {
        val sensor = lightSensor ?: run {
            trySend(LightReadingState(0f, 0, durationMs, true))
            close()
            return@callbackFlow
        }

        var maxLux = 0f
        val startTime = System.currentTimeMillis()

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val lux = event.values[0]
                if (lux > maxLux) maxLux = lux
                val elapsed = System.currentTimeMillis() - startTime
                val complete = elapsed >= durationMs
                trySend(LightReadingState(maxLux, elapsed, durationMs, complete))
                if (complete) {
                    sensorManager.unregisterListener(this)
                    close()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
