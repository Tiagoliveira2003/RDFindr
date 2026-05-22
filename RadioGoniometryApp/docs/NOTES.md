# NOTES

## Requirements

### Measurements Registration

- Automatic capture of **GPS position**;
- **Measurements time and date** record;
- Automatic insertion of **measured azimuth**;
- Associating of the measurement with a **case study**, corresponding to an interference or emission to be located.

### Map Visualization (OpenStreetMap)

- Show the points were the measurements took place;
- Represent the **direction lines** corresponding to the measured azimuths;
- Visualize all the measurements associated to the same case study.

### Estimate of the Origin of the Emission

- Determine the **intersections between the direction lines**;
- Show the **estimated point of the origin of the emission** on the map;
- Show an approximate area of possible location.

### Exportation of Results (KML)

- Points of measurement;
- Azimuth lines;
- Estimated location of the emission.


## To-Do List

- [x] **Map integration** (OSMDroid).
- [x] **Sensors**: GPS (FusedLocation) and compass (Magnetometer + Accelerometer).
- [x] **Azimuth Lines**: Colorful lines (LOBs) towards direction the device is facing.
- [x] **Export Activity**: Export the current mission:
  - [x] **Data Export (CSV)**: Creation of CSV files to save the data of the activity.
  - [x] **Project Export (KML)**: Export the project to Google Earth with LOBs.
- [] **UI**: Clean interface:
  - [x] **Floating Action Buttons (FABs)**.
  - [] **DropdownMenu**: Export, Open and Clear buttons.
  - [] **Center Position** next to the GPS data.
  - [x] List of **Saved Projects** to resume work.
  - [x] Confirmation message for the **Clear All** button.
- [] **Automatic Triangulation**:
  - [x] Calculation of the intersection point/area (`Triangulation.kt`).
  - [] Show marker of the estimated area.
  - [] Include the target's coordinates in the final CSV.
- [x] **Sensor's Stability**: Implement gyroscope for better precision **(OPTIONAL)**
- [] **Documentation**:
  - [] `README.md` with the description of the project.
  - [] `.puml` files with **Sequence Diagrams**
  - [] Document to explain formulas.
- [] **Offline Mode**: Configure the OSMDroid Cache to allow offline operation. **(OPTIONAL)**.


## Decisions

### Sensors

I started using different, separate sensors:
- Magnetometer (to know the direction of the north)
- Accelerometer (phone's inclination in relation to gravity)

However, there's a simpler and more efficient way of using the phone's sensors to make a better use of its compass: a fusion.
Instead of keeping the sensors logic and adding the Gyroscope (detection of angular speed (phone's rotation) and reduce shaking), I changed the respective code to a "synthetic sensor": Rotation Vector.

A Rotation Vector is simply a software algorithm that joins the three:
- **Accelerometer:** Gravity reference (to know what "up" and "down" are)
- **Magnetometer:** North reference
- **_(NEW)_** **Gyroscope:** Rotation speed (movement precision) 

#### Before (Magnetometer + Accelerometer:

```kotlin
// Accelerometer: Identifies if the phone is laying down, inclined or vertical
private val gsensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

// Magnetic Field: Detects the Earth Magnetic North
private val msensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

private val mGravity = FloatArray(3)        // Saves the X, Y, Z data from the Accelerometer
private val mGeomagnetic = FloatArray(3)    // Saves the X, Y, Z data from the Magnetometer
private val R = FloatArray(9)               // Rotation matrix
private val I = FloatArray(9)               // Inclination matrix
private var azimuth = 0f                    // Final angle
private val alpha = 0.2f

fun start() {
  // "SENSOR_DELAY_UI": Balanced speed in order not to waste too much battery
  sensorManager.registerListener(this, gsensor, SensorManager.SENSOR_DELAY_UI)
  sensorManager.registerListener(this, msensor, SensorManager.SENSOR_DELAY_UI)
}

fun stop() {

  // "unregisteredListener()": Turns the sensors off when closing the app
  sensorManager.unregisterListener(this)
}

private fun lowPass(input: FloatArray, output: FloatArray): FloatArray {
    for (i in input.indices) {
        output[i] = output[i] + alpha * (input[i] - output[i])
    }
    return output
}

override fun onSensorChanged(event: SensorEvent) {
    // When a sensor detects movement, copies the new data (X, Y, Z) to "mGravity" or "mGeomagnetic"
    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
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
        SensorManager.getOrientation(R, orientation)                            // Extracts the angles from the R matrix
    
        var newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()    // "orientation[0]" is the azimuth
        newAzimuth = (newAzimuth + 360) % 360                                   // Ensures that, i.g., "-10" turns into "350"
    
        onAzimuthChanged(newAzimuth)
    }
}
```

- The magnetometer is very sensible towards electronic noise and metals. A small tremble could make the LOB jump around the map.
- The software received data from two different sensors, created the rotation (R) and inclination (I) matrices and manually cross said data. If the phone were tilted, the azimuth would lose precision.
- Overall characteristics:
  - **Precision:** Average (susceptible to vibrations)
  - **Fluidity:** Jumpy / Noisy
  - **Processing:** Manual in code
  - **Reference:** Only Magnetic North

#### Now (Rotation Vector):

```kotlin
private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

fun start() {
  rotationSensor?.let {
    sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
  }
}

fun stop() {

  // "unregisteredListener()": Turns the sensors off when closing the app
  sensorManager.unregisterListener(this)
}

override fun onSensorChanged(event: SensorEvent) {
    if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR) {
        SensorManager.getRotationMatrixFromVector(R, event.values)

        val outR = FloatArray(9)
        SensorManager.remapCoordinateSystem(
            R,
            SensorManager.AXIS_MINUS_Y,
            SensorManager.AXIS_X,
            outR
        )

        SensorManager.getOrientation(outR, orientation)

        var newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()

        newAzimuth = (newAzimuth + 360) % 360

        onAzimuthChanged(newAzimuth)
    }
}
```

- Added Gyroscope to the mix in order to filtrate the jumps the LOB suffered from the Magnetometers sensibility.
- The Gyroscope detects quick movements and keeps the orientation stable, even if the magnetic field wavers.
- The LOB moves with increased smoothness.
- Now the Android can do the math (with the ```R``` and ```I``` matrices) automatically, avoiding axis block errors.
- Overall characteristics:
  - **Precision:** High (stable)
  - **Fluidity:** Smooth and continuous
  - **Processing:** Automatic, made by the Android
  - **Reference:** Complete inertial fusion