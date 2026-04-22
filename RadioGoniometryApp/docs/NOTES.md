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
- [] **Export Activity**: Export the current mission:
  - [x] **Data Export (CSV)**: Creation of CSV files to save the data of the activity.
  - [] **Project Export (KML)**: Export the project to Google Earth with LOBs.
- [] **UI**: Clean interface:
  - [] **Floating Action Buttons (FABs)**.
  - [] **DropdownMenu**: Export, Open and Clear buttons.
  - [] **Center Position** next to the GPS data.
  - [] List of **Saved Projects** to resume work.
  - [] Confirmation message for the **Clear All** button.
- [] **Automatic Triangulation**:
  - [] Calculation of the intersection point/area (`Triangulation.kt`).
  - [] Show marker of the estimated area.
  - [] Include the target's coordinates in the final CSV.
- [] **Sensor's Stability**: Implement gyroscope for better precision **(OPTIONAL)**
- [] **Documentation**:
  - [] `README.md` with the description of the project.
  - [] `.puml` files with **Sequence Diagrams**
  - [] Document to explain formulas.
- [] **Offline Mode**: Configure the OSMDroid Cache to allow offline operation. **(OPTIONAL)**.














