package com.itsabugnotafeature.planttracker.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class CompassReading(
    val azimuth: Float,
    val accuracy: Int,
    val direction: String
)

class CompassReader(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val isAvailable: Boolean get() = accelerometer != null && magnetometer != null

    fun readCompass(smoothingWindow: Int = 5): Flow<CompassReading> = callbackFlow {
        if (!isAvailable) {
            close()
            return@callbackFlow
        }

        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null
        var currentAccuracy = SensorManager.SENSOR_STATUS_UNRELIABLE

        val recentAzimuths = ArrayDeque<Float>(smoothingWindow)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
                    Sensor.TYPE_MAGNETIC_FIELD -> geomagnetic = event.values.clone()
                }

                val g = gravity ?: return
                val m = geomagnetic ?: return

                val rotationMatrix = FloatArray(9)
                val inclinationMatrix = FloatArray(9)
                if (!SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, g, m)) return

                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)

                val rawAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                val normalizedAzimuth = ((rawAzimuth % 360) + 360) % 360

                if (recentAzimuths.size >= smoothingWindow) {
                    recentAzimuths.removeFirst()
                }
                recentAzimuths.addLast(normalizedAzimuth)

                val smoothed = circularMean(recentAzimuths)
                val direction = azimuthToDirection(smoothed)

                trySend(CompassReading(smoothed, currentAccuracy, direction))
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    currentAccuracy = accuracy
                    val g = gravity
                    val m = geomagnetic
                    if (g != null && m != null) {
                        val smoothed = if (recentAzimuths.isNotEmpty()) circularMean(recentAzimuths) else 0f
                        trySend(CompassReading(smoothed, currentAccuracy, azimuthToDirection(smoothed)))
                    }
                }
            }
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    companion object {
        private fun circularMean(angles: Collection<Float>): Float {
            if (angles.isEmpty()) return 0f
            var sinSum = 0.0
            var cosSum = 0.0
            for (angle in angles) {
                val rad = Math.toRadians(angle.toDouble())
                sinSum += sin(rad)
                cosSum += cos(rad)
            }
            val mean = Math.toDegrees(atan2(sinSum, cosSum))
            return ((mean % 360) + 360).toFloat() % 360f
        }

        private fun azimuthToDirection(azimuth: Float): String {
            val normalized = ((azimuth % 360) + 360) % 360
            return when (((normalized + 22.5f) / 45f).roundToInt() % 8) {
                0 -> "N"
                1 -> "NE"
                2 -> "E"
                3 -> "SE"
                4 -> "S"
                5 -> "SW"
                6 -> "W"
                7 -> "NW"
                else -> "N"
            }
        }

        fun accuracyDescription(accuracy: Int): String = when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "High"
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Medium"
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Low"
            else -> "Unreliable"
        }
    }
}
