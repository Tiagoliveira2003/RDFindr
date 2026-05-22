package com.example.radiogoniometryapp.location

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class Compass(context: Context, private val onAzimuthChanged: (Float) -> Unit) : SensorEventListener {
    // ===== [ PROPERTIES & SENSOR SETUP ] ==============================================================================
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    private val R = FloatArray(9)
    private val orientation = FloatArray(3)
    // Sensor to verify accuracy of sensors
    private var accuracyCallback: ((Int) -> Unit)? = null

    // ===== [ LIFECYCLE MANAGEMENT ] ===================================================================================
    fun start() {
        rotationSensor?.let {
            // SENSOR_DELAY_GAME: High frequency so the compass moves smoothly
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        // "unregisteredListener()": Turns the sensors off when closing the app
        sensorManager.unregisterListener(this)
    }

    // ===== [ SENSOR DATA PROCESSING ] =================================================================================
    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR) {
            // Convert the rotation vector into a Rotation Vector
            SensorManager.getRotationMatrixFromVector(R, event.values)

            // Remap coordinates: For when the phone is being held vertically
            // Maps the phone's Y-axis to the real-world X-axis
            val outR = FloatArray(9)
            SensorManager.remapCoordinateSystem(R, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, outR)

            // Gets orientation angles from the matrix
            SensorManager.getOrientation(outR, orientation)

            // Radians -> Degrees
            // FloatArray (orientation[0]) -> Double ("java.log.Math" only accepts Double) -> Degrees -> Float (onAzimuthChanges)
            var newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()

            // Normalize azimuth to [0, 360]
            newAzimuth = (newAzimuth + 360) % 360

            onAzimuthChanged(newAzimuth)
        }
    }

    // ===== [ ACCURACY & CALIBRATION HELPERS ] =========================================================================
    fun setAccuracyListener(callback: (Int) -> Unit) {
        accuracyCallback = callback
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // The Rotation Vector reports the precision based on the internal magnetometer
        // High = 3, Medium = 2, Low = 1, Unreliable = 0
        accuracyCallback?.invoke(accuracy)
    }
}