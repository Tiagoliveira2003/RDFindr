package com.example.radiogoniometryapp.location

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.abs

class Compass(context: Context, private val onAzimuthChanged: (Float) -> Unit) :
    SensorEventListener {

    // ===============================================================================================================================
    // PROPERTIES & SENSOR SETUP
    // ===============================================================================================================================

    // Provides access to the device sensors
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    // Rotation Vector sensor used to determine the device heading
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    // Rotation matrix and orientation angles reused for every sensor update
    private val R = FloatArray(9)
    val remappedRotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    // Listener used to notify the UI about the sensor accuracy
    private var accuracyCallback: ((Int) -> Unit)? = null

    // Smoothed azimuth used to reduce compass shaking
    private var filteredAzimuth: Float? = null

    // ===============================================================================================================================
    // LIFECYCLE MANAGEMENT
    // ===============================================================================================================================
    fun start() {
        rotationSensor?.let {
            // Starts listening to the Rotation Vector sensor
            // "SENSOR_DELAY_GAME": Provides smooth and responsive heading updates
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        // Stop receiving sensor updates to reduce battery consumption
        sensorManager.unregisterListener(this)
    }

    // ===============================================================================================================================
    // SENSOR DATA PROCESSING
    // ===============================================================================================================================
    // Processes Rotation Vector updates and converts them into a compass heading
    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR) {

            // Convert the rotation vector into a Rotation Vector
            SensorManager.getRotationMatrixFromVector(R, event.values)

            // Remap the coordinate system so the phone can be held vertically
            // Maps the phone's Y-axis to the real-world X-axis
            SensorManager.remapCoordinateSystem(
                R,
                SensorManager.AXIS_MINUS_Y,
                SensorManager.AXIS_X,
                remappedRotationMatrix
            )

            // Obtain the device orientation
            SensorManager.getOrientation(remappedRotationMatrix, orientation)

            // Convert radians to degrees
            // FloatArray (orientation[0]) -> Double ("java.log.Math" only accepts Double) -> Degrees -> Float (onAzimuthChanges)
            var newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()

            // Normalize azimuth to [0, 360]
            newAzimuth = (newAzimuth + 360) % 360

            // First reading: initialize the filter immediately
            if (filteredAzimuth == null) {
                filteredAzimuth = newAzimuth
                onAzimuthChanged(filteredAzimuth!!)
                return
            }

            val delta = shortestAngle(filteredAzimuth!!, newAzimuth)

            // Ignore insignificant heading changes
            if (abs(delta) < 0.1f) return

            // Smooth the heading to reduce compass shaking
            filteredAzimuth = filteredAzimuth!! + delta * 0.15f

            Log.d("COMPASS", "Azimuth = $filteredAzimuth")
            onAzimuthChanged(filteredAzimuth!!)
        }
    }

    // ===============================================================================================================================
    // ACCURACY & CALIBRATION HELPERS
    // ===============================================================================================================================
    fun setAccuracyListener(callback: (Int) -> Unit) {
        accuracyCallback = callback
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // The Rotation Vector reports the precision based on the internal magnetometer
        // High = 3, Medium = 2, Low = 1, Unreliable = 0
        accuracyCallback?.invoke(accuracy)
    }

    // ===============================================================================================================================
    // HELPER FUNCTIONS
    // ===============================================================================================================================
    private fun shortestAngle(from: Float, to: Float): Float {
        return (to - from + 540f) % 360f - 180f
    }
}