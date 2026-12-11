package com.blueprintdesign.prayerreminder.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Magnetic heading in degrees (0 = magnetic north) plus whether the magnetometer needs calibration. */
data class CompassReading(val magneticHeading: Float, val needsCalibration: Boolean)

@Singleton
class CompassSensor @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val sensorManager = context.getSystemService(SensorManager::class.java)

    val isAvailable: Boolean
        get() = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null &&
                sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null)

    fun readings(): Flow<CompassReading> = callbackFlow {
        val sm = sensorManager ?: run { close(); return@callbackFlow }
        val rotation = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val matrix = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMagnet = false
        var lowAccuracy = false
        // Low-pass filter on the unit vector, which avoids the 359°→0° jump.
        var sx = 0.0
        var sy = 0.0

        fun emitHeading(azimuthRad: Float) {
            sx = sx * SMOOTHING + cos(azimuthRad.toDouble()) * (1 - SMOOTHING)
            sy = sy * SMOOTHING + sin(azimuthRad.toDouble()) * (1 - SMOOTHING)
            val deg = ((Math.toDegrees(atan2(sy, sx)) + 360.0) % 360.0).toFloat()
            trySend(CompassReading(deg, lowAccuracy))
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(matrix, event.values)
                        SensorManager.getOrientation(matrix, orientation)
                        emitHeading(orientation[0])
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        event.values.copyInto(gravity, endIndex = 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        event.values.copyInto(geomagnetic, endIndex = 3)
                        hasMagnet = true
                        if (rotation == null && hasGravity &&
                            SensorManager.getRotationMatrix(matrix, null, gravity, geomagnetic)
                        ) {
                            SensorManager.getOrientation(matrix, orientation)
                            emitHeading(orientation[0])
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    lowAccuracy = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
        }
        // The magnetometer is always registered: its accuracy drives the calibration hint.
        magnet?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        if (rotation != null) {
            sm.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI)
        } else {
            accel?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }
        awaitClose { sm.unregisterListener(listener) }
    }

    private companion object {
        const val SMOOTHING = 0.85
    }
}
