package com.example.radiogoniometryapp.location

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class Compass(context: Context, private val onAzimuthChanged: (Float) -> Unit) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    private val R = FloatArray(9)
    private val orientation = FloatArray(3)

    // Accelerometer: Identifies if the phone is laying down, inclined or vertical
    /*private val gsensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    // Magnetic Field: Detects the Earth Magnetic North
    private val msensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val mGravity = FloatArray(3)        // Saves the X, Y, Z data from the Accelerometer
    private val mGeomagnetic = FloatArray(3)    // Saves the X, Y, Z data from the Magnetometer
    private val R = FloatArray(9)               // Rotation matrix
    private val I = FloatArray(9)               // Inclination matrix
    private var azimuth = 0f                            // Final angle
    private val alpha = 0.2f*/

    fun start() {
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }

        // "SENSOR_DELAY_UI": Balanced speed in order not to waste too much battery
        //sensorManager.registerListener(this, gsensor, SensorManager.SENSOR_DELAY_UI)
        //sensorManager.registerListener(this, msensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {

        // "unregisteredListener()": Turns the sensors off when closing the app
        sensorManager.unregisterListener(this)
    }

    /*private fun lowPass(input: FloatArray, output: FloatArray): FloatArray {
        for (i in input.indices) {
            output[i] = output[i] + alpha * (input[i] - output[i])
        }
        return output
    }*/

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(R, event.values)

            val outR = FloatArray(9)
            SensorManager.remapCoordinateSystem(R, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, outR)

            SensorManager.getOrientation(outR, orientation)

            var newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()

            newAzimuth = (newAzimuth + 360) % 360

            onAzimuthChanged(newAzimuth)
        }
        // When a sensor detects movement, copies the new data (X, Y, Z) to "mGravity" or "mGeomagnetic"
        /*if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            //lowPass(event.values, mGravity)
            mGravity[0] = mGravity[0] + alpha * (event.values[0] - mGravity[0])
            mGravity[1] = mGravity[1] + alpha * (event.values[1] - mGravity[1])
            mGravity[2] = mGravity[2] + alpha * (event.values[2] - mGravity[2])
        }

        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            //lowPass(event.values, mGeomagnetic)
            mGeomagnetic[0] = mGeomagnetic[0] + alpha * (event.values[0] - mGeomagnetic[0])
            mGeomagnetic[1] = mGeomagnetic[1] + alpha * (event.values[1] - mGeomagnetic[1])
            mGeomagnetic[2] = mGeomagnetic[2] + alpha * (event.values[2] - mGeomagnetic[2])
        }

        // Android crosses gravity data with magnetic data to create the R matrix (represents the exact phone orientation in 3D)
        if (SensorManager.getRotationMatrix(R, I, mGravity, mGeomagnetic)) {
            val outR = FloatArray(9)
            SensorManager.remapCoordinateSystem(R, SensorManager.AXIS_X, SensorManager.AXIS_Z, outR)

            val orientation = FloatArray(3)
            SensorManager.getOrientation(R, orientation)                    // Extracts the angles from the R matrix

            var newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()    // "orientation[0]" is the azimuth
            newAzimuth = (newAzimuth + 360) % 360                                   // Ensures that, i.g., "-10" turns into "350"

            onAzimuthChanged(newAzimuth)
        }*/
    }

    // Sensor to verify accuracy of sensors
    private var accuracyCallback: ((Int) -> Unit)? = null

    fun setAccuracyListener(callback: (Int) -> Unit) {
        accuracyCallback = callback
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // The Rotation Vector reports the precision based on the internal magnetometer
        accuracyCallback?.invoke(accuracy)
    }
}