package com.example.radiogoniometryapp.location

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import androidx.compose.animation.SplineBasedFloatDecayAnimationSpec
import kotlin.math.abs

class Compass(context: Context, private val onAzimuthChanged: (Float) -> Unit) :
    SensorEventListener {

    // ===============================================================================================================================
    // PROPERTIES & SENSOR SETUP
    // ===============================================================================================================================

    // Provides access to the device sensors
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    // Rotation Vector sensor used to determine the device heading
    //private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    // NOVO --------------------------------
    private val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val gravity = FloatArray(3)
    private val magneticField = FloatArray(3)
    // ------------------------------------

    // Rotation matrix and orientation angles reused for every sensor update
    private val R = FloatArray(9)
    val remappedRotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    // NOVO ------------------------------------------
    private var hasGravity = false
    private var hasMagneticField = false
    // --------------------------------------------------

    // Listener used to notify the UI about the sensor accuracy
    private var accuracyCallback: ((Int) -> Unit)? = null

    // Smoothed azimuth used to reduce compass shaking
    private var filteredAzimuth: Float? = null

    // ===============================================================================================================================
    // LIFECYCLE MANAGEMENT
    // ===============================================================================================================================
    fun start() {
        /*rotationSensor?.let {
            // Starts listening to the Rotation Vector sensor
            // "SENSOR_DELAY_GAME": Provides smooth and responsive heading updates
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }*/
        /*accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        magnetometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }*/
        rotationVector?.let {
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
        if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return

        SensorManager.getRotationMatrixFromVector(R, event.values)
        SensorManager.getOrientation(R, orientation)
        val pitch = Math.toDegrees(orientation[1].toDouble())
        if (abs(pitch) > 45) {
            SensorManager.remapCoordinateSystem(
                R,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Z,
                remappedRotationMatrix
            )
        } else {
            System.arraycopy(R, 0, remappedRotationMatrix, 0, 9)

            SensorManager.getOrientation(remappedRotationMatrix, orientation)

            var newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            newAzimuth = (newAzimuth + 360f) % 360f

            if (filteredAzimuth == null) {
                filteredAzimuth = newAzimuth
                onAzimuthChanged(newAzimuth)
                return
            }

            val delta = shortestAngle(filteredAzimuth!!, newAzimuth)
            if (abs(delta) < 0.1f) return

            filteredAzimuth = (filteredAzimuth!! + delta * 0.15f) % 360f
            onAzimuthChanged(filteredAzimuth!!)
        }


        /*if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR) {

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
        }*/


        /*when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magneticField, 0, 3)
                hasMagneticField = true
            }
        }

        if (!hasGravity || !hasMagneticField) return

        val success = SensorManager.getRotationMatrix(R, null, gravity, magneticField)

        if (!success) return

        SensorManager.remapCoordinateSystem(
            R,
            SensorManager.AXIS_X,
            SensorManager.AXIS_Y,
            remappedRotationMatrix
        )

        SensorManager.getOrientation(remappedRotationMatrix, orientation)

        var newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()

        newAzimuth = (newAzimuth + 360f) % 360f

        if (filteredAzimuth == null) {
            filteredAzimuth = newAzimuth
            onAzimuthChanged(newAzimuth)
            return
        }

        val delta = shortestAngle(filteredAzimuth!!, newAzimuth)

        if (abs(delta) < 0.1f) return

        filteredAzimuth = (filteredAzimuth!! + delta * 0.15f + 360f) % 360f

        onAzimuthChanged(filteredAzimuth!!)*/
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

    fun getTrueNorthAzimuth(
        magneticAzimuth: Float,
        lat: Double,
        lon: Double,
        alt: Double = 0.0
    ): Float {
        val field = GeomagneticField(
            lat.toFloat(),
            lon.toFloat(),
            alt.toFloat(),
            System.currentTimeMillis()
        )
        return (magneticAzimuth + field.declination + 360f) % 360f
    }
}