# Radiogoniometry App - Documentation

## Objective
Android Application to locate radio wave emitters through triangulation of LOBs (Lines of Bearing).

## Technologies
- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Map:** OSMDroid
- **Sensors:** GPS, Magnetometer, Accelerometer.

## Functionalities
1. **Real Time Measuring:** Azimuth capture through digital compass.
2. **Visual Representation:** Drawing of direction lines over the map.
3. **Export:** Support for `CSV` (data) and `KML` (Google Earth).
4. **Project Resumption:** Import of CSV files to resume previous works.

> **NOTE:** The precision of the measured values depends on the calibration of the device's magnetometer.