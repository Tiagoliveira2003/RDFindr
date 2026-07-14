package com.example.radiogoniometryapp

import android.annotation.SuppressLint
import com.example.radiogoniometryapp.ui.Map
import com.example.radiogoniometryapp.location.getCoordinates

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.radiogoniometryapp.location.Compass
import com.example.radiogoniometryapp.model.Measurement
import com.google.android.gms.location.LocationServices
import androidx.core.content.edit
import com.example.radiogoniometryapp.utils.CSVManager
import com.example.radiogoniometryapp.utils.KMLManager
import java.io.File

class MainActivity : ComponentActivity() {
    @SuppressLint("DefaultLocale")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ===== [SERVICES & CONFIG] =======================================================================================================
        // Create an object that communicates with the GPS hardware
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // LOB colors
        val measurementColors = listOf(
            Color(0xFF69BCFF),
            Color(0xFF7EC982),
            Color(0xFFF081E1),
            Color(0xFFFFB74D),
            Color(0xFFBC70D8),
            Color(0xFFAEB1B4)
        )

        setContent {

            // ===== [ APP STATE & PERSISTENCE ] ===========================================================================================
            val sharedPrefs = remember { getSharedPreferences("map_prefs", MODE_PRIVATE) }
            val context = LocalContext.current
            val capturedMeasurements = remember { mutableStateListOf<Measurement>()}
            var selectedMeasurement by remember { mutableStateOf<Measurement?>(null)}
            var mapTrigger by remember { mutableIntStateOf(0) }
            var currentProjectFile by remember { mutableStateOf<File?>(null) }
            var isMenuExpanded by remember { mutableStateOf(false) }

            val deletedMeasurementsCache = remember { mutableStateListOf<Measurement>() }
            var lastRemovedMeasurement = remember { mutableStateOf<Measurement?>(null) }

            // ===== [ OPEN/NEW PROJECT ] ==================================================================================================
            var showWelcomeDialog by remember { mutableStateOf(true) }

            // ===== [ UI VISIBILITY STATES ] ==============================================================================================
            var showExportDialog by remember { mutableStateOf(false) }
            var showOpenDialog by remember { mutableStateOf(false) }
            var showClearConfirmDialog by remember { mutableStateOf(false) }
            var showCloseProjectConfirmDialog by remember { mutableStateOf(false) }
            var lastSavedMeasurementsCount by remember { mutableIntStateOf(0) }
            var jobName by remember { mutableStateOf("") }
            var savedFiles by remember { mutableStateOf<List<File>>(emptyList()) }
            var projectToDelete by remember { mutableStateOf<File?>(null) }
            var showDeleteConfirm by remember { mutableStateOf(false) }
            var isDeletionEnabled by remember { mutableStateOf(false) }

            // ===== [ LOCATION SENSORS (GPS) ] ============================================================================================
            var hasCenteredOnStartup by remember { mutableStateOf(false) }

            // Store initial coordinates (Rotunda da Boavista)
            var latitude by remember {
                mutableDoubleStateOf(sharedPrefs.getFloat("last_latitude", 41.15813f).toDouble())
            }

            var longitude by remember {
                mutableDoubleStateOf(sharedPrefs.getFloat("last_longitude",-8.629149f).toDouble())
            }

            var locationFixed by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                getCoordinates(fusedLocationClient) { newLatitude, newLongitude ->
                    latitude = newLatitude
                    longitude = newLongitude
                    locationFixed = true

                    if (!hasCenteredOnStartup) {
                        mapTrigger++
                        hasCenteredOnStartup = true
                    }

                    sharedPrefs.edit {
                        putFloat("last_latitude", newLatitude.toFloat())
                        putFloat("last_longitude", newLongitude.toFloat())
                    }
                }
            }

            // ===== [ ORIENTATION SENSORS (COMPASS) ] =====================================================================================
            // Azimuth from sensor
            var rawAzimuth by remember { mutableFloatStateOf(0f) }

            // Animated azimuth for smooth transition between measurements
            val animatedAzimuth by animateFloatAsState(
                targetValue = rawAzimuth,
                animationSpec = tween(durationMillis = 1000, easing = LinearOutSlowInEasing),
                label = "AzimuthAnimation"
            )

            // Time marker to avoid too many measurements
            var lastUpdateTime by remember { mutableLongStateOf(0L) }

            // Variable to check compass accuracy
            var sensorAccuracy by remember { mutableIntStateOf(0) }

            val compass = remember {
                Compass(this) { newAzimuth ->
                    val currentTime = System.currentTimeMillis()
                    // Updates every 2 seconds
                    if (currentTime - lastUpdateTime >= 2000L) {
                        rawAzimuth = newAzimuth
                        lastUpdateTime = currentTime
                    }
                }
            }
            DisposableEffect(Unit) {
                compass.start()
                onDispose { compass.stop() }
            }
            
            val textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color.Black
            )

            // Variable for the quick saving the file after editing it
            val quickSave = {
                val file = currentProjectFile
                if (file != null ) {
                    val name = file.nameWithoutExtension
                    CSVManager.exportCSV(context, name, capturedMeasurements)
                    KMLManager.exportKML(context, name, capturedMeasurements)
                    lastSavedMeasurementsCount = capturedMeasurements.size
                    Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
                } else {
                    // If the file isn't yet saved, shows the export dialog
                    showExportDialog = true
                }
            }

            /*val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->3
                uri?.let {
                    try {
                        context.contentResolver.openInputStream(it)?.use { inputStream ->
                            val tempFile = File(context.cacheDir, "temp_import.csv")
                            tempFile.outputStream().use { out -> inputStream.copyTo(out) }

                            val data = CSVManager.importCSV(tempFile)

                            if (data.isNotEmpty()) {
                                capturedMeasurements.clear()
                                capturedMeasurements.addAll(data)
                                Toast.makeText(context, "Projeto Retomado!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Erro: FIcheiro vazio ou inválido", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } catch (e:Exception) {
                        Toast.makeText(context, "Erro ao abrir projeto", Toast.LENGTH_SHORT).show()
                    }
                }
            }*/

            Box(modifier = Modifier.fillMaxSize()) {

                // ===== [ MAP VIEW ] ======================================================================================================
                Map(
                    latitude = latitude,
                    longitude = longitude,
                    azimuth = animatedAzimuth,
                    showIcon = locationFixed,
                    mapTrigger = mapTrigger,
                    measurements = capturedMeasurements,
                    lineColors = measurementColors,
                    selectedMeasurement = selectedMeasurement,
                    onMeasurementSelected = { selectedMeasurement = it },
                    modifier = Modifier.blur(if (showWelcomeDialog) 10.dp else 0.dp),
                )

                // ===== [ DATA OVERLAY ] ==================================================================================================
                // Left side
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopStart),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .shadow(elevation = 6.dp, shape = RoundedCornerShape(8.dp))
                                .background(color = Color(0xFFF3F3F3).copy(alpha = 0.8f), shape = RoundedCornerShape(8.dp))
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF3F3F3).copy(alpha = 0.8f))
                        ) {

                            // LOB (Line of Bearing) column
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = "Measurements:",
                                    style = textStyle.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        lineHeight = 22.sp
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                if (capturedMeasurements.isEmpty()) {
                                    Text(
                                        text = "Start Measuring",
                                        style = textStyle.copy(
                                            color = Color.Gray,
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp
                                        )
                                    )
                                }

                                // Show list of captured measurements
                                capturedMeasurements.forEachIndexed { index, measurement ->
                                    val color = measurementColors[index % measurementColors.size]
                                    Text(
                                        text = "LOB ${index + 1}: ${String.format("%.1f", ((measurement.azimuth % 360f) + 360f) % 360f)}º",
                                        color = color,
                                        style = textStyle.copy(
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }
                    }

                    // Selected measurement info
                    if (selectedMeasurement != null) {
                        val currentLob = selectedMeasurement!!
                        val lobIndex = capturedMeasurements.indexOf(currentLob)
                        val titleColor = if (lobIndex != -1) measurementColors[lobIndex % measurementColors.size] else Color.Red

                        Box {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(8.dp))
                                    .background(color = Color(0xFFF3F3F3).copy(alpha = 0.8f), shape = RoundedCornerShape(8.dp))
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF3F3F3).copy(alpha = 0.8f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(
                                        text = if (lobIndex != -1) "Selected LOB ${lobIndex + 1}:" else "Selected LOB:",
                                        style = textStyle.copy(fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            lineHeight = 22.sp,
                                            color = titleColor
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = "Lat: ${String.format("%.5f", currentLob.lat)}",
                                        style = textStyle.copy(
                                            color = Color.DarkGray,
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = "Lon: ${String.format("%.5f", currentLob.lon)}",
                                        style = textStyle.copy(
                                            color = Color.DarkGray,
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = "Az: ${String.format("%.5f", ((currentLob.azimuth % 360f) + 360f) % 360f)}º",
                                        style = textStyle.copy(
                                            color = titleColor,
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Position column (right column)
                Box(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopEnd)
                ) {

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .shadow(elevation = 6.dp, shape = RoundedCornerShape(8.dp))
                            .background(color = Color(0xFFF3F3F3).copy(alpha = 0.8f), shape = RoundedCornerShape(8.dp))
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF3F3F3).copy(alpha = 0.8f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Current Position:",
                                style = textStyle.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Lat: ${String.format("%.5f", latitude)}",
                                style = textStyle.copy(
                                    color = Color.Gray,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Lon: ${String.format("%.5f", longitude)}",
                                style = textStyle.copy(
                                    color = Color.Gray,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Az: ${String.format("%.1f", ((rawAzimuth % 360f) + 360f) % 360f)}º",
                                style = textStyle.copy(
                                    color = Color.Red,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp
                                )
                            )
                        }

                    }
                }


                // ===== [ INTERACTIVE CONTROLS: MENU ] ====================================================================================
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 50.dp, start = 20.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isMenuExpanded) {

                            // "Undo" Button
                            Button(
                                onClick = {
                                    if (deletedMeasurementsCache.isNotEmpty()) {
                                        capturedMeasurements.addAll(deletedMeasurementsCache)
                                        deletedMeasurementsCache.clear()
                                    } else if (lastRemovedMeasurement.value != null) {
                                        capturedMeasurements.add(lastRemovedMeasurement.value!!)
                                        lastRemovedMeasurement.value = null
                                    } else {
                                        Toast.makeText(context, "No action to undo", Toast.LENGTH_SHORT).show()
                                    }
                                    isMenuExpanded = false
                                },
                                modifier = Modifier
                                    .shadow(elevation = 4.dp, shape = CircleShape)
                                    .size(40.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.undo_icon),
                                    contentDescription = "Undo",
                                    tint = Color.White,
                                    modifier = Modifier.size(25.dp)
                                )
                            }

                            // Test Button
                            Button(
                                onClick = {
                                    capturedMeasurements.clear()

                                    // Observador 1 (baixo) — aponta para norte/noroeste
                                    capturedMeasurements.add(Measurement(41.166054, -8.642372, 340f))

                                    // Observador 2 (esquerda) — aponta para este/sudeste
                                    capturedMeasurements.add(Measurement(41.182228, -8.657275, 90f))

                                    // Observador 3 (direita) — aponta para oeste/sudoeste
                                    capturedMeasurements.add(Measurement(41.185351, -8.634294, 210f))

                                    isMenuExpanded = false
                                },
                                modifier = Modifier
                                    .shadow(elevation = 4.dp, shape = CircleShape)
                                    .size(40.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Magenta),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("T", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }

                            // "Open" button
                            Button(
                                onClick = {
                                    savedFiles = CSVManager.listSavedProjects(context)
                                    isDeletionEnabled = true
                                    showOpenDialog = true
                                    isMenuExpanded = false
                                },
                                modifier = Modifier
                                    .shadow(elevation = 4.dp, shape = CircleShape)
                                    .size(40.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD53B)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.folder_icon),
                                    contentDescription = "Open Project",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // "Save/Export" button
                            Button(
                                onClick = {
                                    quickSave()
                                    isMenuExpanded = false
                                },
                                modifier = Modifier
                                    .shadow(elevation = 4.dp, shape = CircleShape)
                                    .size(40.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(Color(0xFF7ED76D)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = if (currentProjectFile != null)
                                        R.drawable.save_icon
                                    else
                                        R.drawable.save_as_icon
                                    ),
                                    contentDescription = "Save/Export",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Close project button
                            Button(
                                onClick = {
                                    val hasUnsavedChanges = capturedMeasurements.size != lastSavedMeasurementsCount ||
                                                            (currentProjectFile == null && capturedMeasurements.isNotEmpty())

                                    if (hasUnsavedChanges) {
                                        showCloseProjectConfirmDialog = true
                                    } else {
                                        capturedMeasurements.clear()
                                        deletedMeasurementsCache.clear()
                                        lastRemovedMeasurement.value = null
                                        currentProjectFile = null
                                        jobName = ""
                                        lastSavedMeasurementsCount = 0
                                        showWelcomeDialog = true
                                    }
                                    isMenuExpanded = false
                                },
                                modifier = Modifier
                                    .shadow(elevation = 4.dp, shape = CircleShape)
                                    .size(40.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF313969)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.close_project_icon),
                                    contentDescription = "Close Project",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // "Clear" button
                            Button(
                                onClick = {
                                    if (capturedMeasurements.isNotEmpty()) {
                                        showClearConfirmDialog = true
                                    }
                                    isMenuExpanded = false
                                },
                                modifier = Modifier
                                    .shadow(elevation = 4.dp, shape = CircleShape)
                                    .size(40.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6C6C)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.clear_project_icon),
                                    contentDescription = "Clear All",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Menu button
                        Button(
                            onClick = { isMenuExpanded  = !isMenuExpanded },
                            modifier = Modifier
                                .shadow(elevation = 4.dp, shape = CircleShape)
                                .size(60.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0C0C0)),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (isMenuExpanded)
                                        R.drawable.close_icon
                                    else
                                        R.drawable.menu_icon
                                ),
                                contentDescription = "Menu Toggle",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                // ===== [ INTERACTIVE CONTROLS: ACTIONS ]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 50.dp, end = 20.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedMeasurement != null) {
                            Button(
                                onClick = {
                                    if (capturedMeasurements.isNotEmpty()) {
                                        val itemToRemove = selectedMeasurement!!
                                        lastRemovedMeasurement.value = itemToRemove
                                        capturedMeasurements.remove(itemToRemove)
                                        selectedMeasurement = null
                                        Toast.makeText(context, "LOB removed. You can revert this action on the left controls.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .shadow(elevation = 8.dp, shape = CircleShape)
                                    .size(40.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.erase_lob_icon),
                                    contentDescription = "Erase LOB",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { mapTrigger++ },
                            modifier = Modifier
                                .shadow(elevation = 8.dp, shape = CircleShape)
                                .size(40.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C00)),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.center_map_icon),
                                contentDescription = "Center Map to Current Position",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Button(
                            onClick = {
                                if (locationFixed) {
                                    capturedMeasurements.add(Measurement(latitude, longitude, rawAzimuth))
                                }
                            },
                            modifier = Modifier
                                .shadow(elevation = 8.dp, shape = CircleShape)
                                .size(60.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Blue),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.draw_icon),
                                contentDescription = "Draw LOB",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                // ===== [ DIALOGS & PROJECT MANAGEMENT ] ==================================================================================
                // Dialog to save project
                if (showExportDialog) {
                    Dialog(onDismissRequest = { showExportDialog = false }) {
                        Column(
                            modifier = Modifier
                                .background(Color.White, shape = RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Export CSV", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Spacer(modifier = Modifier.height(10.dp))

                            TextField(
                                value = jobName,
                                onValueChange = { jobName = it },
                                label = { Text("Name") },
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(horizontalArrangement = Arrangement.End) {
                                Button(
                                    onClick = { showExportDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                                ) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick  = {
                                        if (jobName.isNotBlank()) {
                                            // Exportation
                                            CSVManager.exportCSV(context, jobName, capturedMeasurements)
                                            KMLManager.exportKML(context, jobName, capturedMeasurements)

                                            // Creates the File based on the standard name and directory
                                            val directory = context.getExternalFilesDir(null)
                                            currentProjectFile = File(directory, "$jobName.csv")

                                            lastSavedMeasurementsCount = capturedMeasurements.size

                                            Toast.makeText(context, "'$jobName' exported!", Toast.LENGTH_SHORT).show()
                                            showExportDialog = false
                                        }
                                    }
                                ) {
                                    Text("Save")
                                }
                            }
                        }
                    }
                }

                // Dialog to confirm the deletion of all measurements of a project
                if (showClearConfirmDialog) {
                    Dialog(onDismissRequest = { showClearConfirmDialog = false }) {
                        Column(
                            modifier = Modifier
                                .background(Color.White, shape = RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Clean Map?", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Are you sure you want to erase all measurements?", fontSize = 14.sp, color = Color.DarkGray)
                            Text("You can revert this action later in the menu.", color = Color.Gray, fontSize = 11.sp)

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Button(
                                    onClick = { showClearConfirmDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                                ) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = {
                                        deletedMeasurementsCache.clear()
                                        deletedMeasurementsCache.addAll(capturedMeasurements)
                                        capturedMeasurements.clear()

                                        showClearConfirmDialog = false
                                        Toast.makeText(context, "Map Cleared!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                                ) {
                                    Text("Clear All")
                                }
                            }
                        }
                    }
                }

                if (showCloseProjectConfirmDialog) {
                    Dialog(onDismissRequest = { showCloseProjectConfirmDialog = false }) {
                        Column(
                            modifier = Modifier
                                .background(Color.White, shape= RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                            Text("Close Project?", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("You have unsaved changes. Are you sure you want to close the project?", fontSize = 14.sp, color = Color.DarkGray)
                            Text("Your unsaved changes will be lost permanently.", fontSize = 11.sp, color = Color.Gray)

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Button(
                                    onClick = { showCloseProjectConfirmDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                                ) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        capturedMeasurements.clear()
                                        deletedMeasurementsCache.clear()
                                        lastRemovedMeasurement.value = null
                                        currentProjectFile = null
                                        jobName = ""
                                        lastSavedMeasurementsCount = 0

                                        showCloseProjectConfirmDialog = false
                                        showWelcomeDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6C6C))
                                ) {
                                    Text("Close Project")
                                }
                            }
                        }
                    }
                }

                // Dialog to select project
                if (showOpenDialog) {
                    Dialog(onDismissRequest = { showOpenDialog = false }) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight(0.7f) // Occupies 70% of the height of the screen
                                .background(Color.White, shape = RoundedCornerShape(16.dp))
                                .padding(16.dp)
                        ) {
                            Text("Meus Projetos", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.Black)
                            Spacer(modifier = Modifier.height(10.dp))

                            if (savedFiles.isEmpty()) {
                                Text("Nenhum projeto encontrado.", color = Color.Gray)
                            }

                            // List of files (with scroll)
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(savedFiles.size) { index ->
                                    val file = savedFiles[index]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp)
                                            .background(Color(0xFFF0F0F0), RoundedCornerShape(8.dp))
                                            .clickable {
                                                val data = CSVManager.importCSV(file)
                                                capturedMeasurements.clear()
                                                capturedMeasurements.addAll(data)
                                                currentProjectFile = file
                                                lastSavedMeasurementsCount = data.size
                                                jobName = file.nameWithoutExtension
                                                showOpenDialog = false
                                                Toast.makeText(context, "Retomado: ${file.name}", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.name, fontWeight = FontWeight.Medium, color = Color.Black)
                                            Text("${file.length() / 1024} KB", fontSize = 11.sp, color = Color.Gray)
                                        }

                                        if (isDeletionEnabled) {
                                            Icon(
                                                painter = painterResource(R.drawable.delete_project_icon),
                                                contentDescription = "Delete Project",
                                                tint = Color.Red,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clickable {
                                                        projectToDelete = file
                                                        showDeleteConfirm = true
                                                    }
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    showOpenDialog = false
                                    if (!isDeletionEnabled) {
                                        showWelcomeDialog = true
                                    }
                                },
                                modifier = Modifier.align(Alignment.End).padding(top = 10.dp)
                            ) {
                                Text("Fechar")
                            }
                        }
                    }
                }

                // Dialog to confirm project deletion
                if (showDeleteConfirm && projectToDelete != null) {
                    Dialog(onDismissRequest = { showDeleteConfirm = false }) {
                        Column(
                            modifier = Modifier
                                .background(Color.White, shape = RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Delete Project?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Are you sure you want to delete '${projectToDelete?.name}'?", fontSize = 14.sp)
                            Text("This action is permanent!", color = Color.Red, fontSize = 12.sp)

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Button(
                                    onClick = { showDeleteConfirm = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                                ) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = {
                                        projectToDelete?.let { file ->
                                            if (CSVManager.deleteProject(file)) {
                                                Toast.makeText(context, "Project Deleted", Toast.LENGTH_SHORT).show()
                                                savedFiles = CSVManager.listSavedProjects(context)
                                                if (currentProjectFile == file) {
                                                    currentProjectFile = null
                                                    capturedMeasurements.clear()
                                                }
                                            }
                                        }
                                        showDeleteConfirm = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                                ) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }

                // Dialog to choose between "New Project" or "Resume Project"
                if (showWelcomeDialog) {
                    Dialog(
                        onDismissRequest = { }
                    ) {
                        Column(
                            modifier = Modifier
                                .background(Color.White, shape = RoundedCornerShape(16.dp))
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Radiogoniometry App", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Spacer(modifier = Modifier.height(20.dp))

                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    capturedMeasurements.clear()
                                    showWelcomeDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                            ) {
                                Text("New Project")
                            }

                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    savedFiles = CSVManager.listSavedProjects(context)
                                    isDeletionEnabled = false
                                    showOpenDialog = true
                                    showWelcomeDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                            ) {
                                Text("Resume Project")
                            }
                        }
                    }
                }
            }
        }
    }
}