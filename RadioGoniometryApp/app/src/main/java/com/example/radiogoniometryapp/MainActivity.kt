package com.example.radiogoniometryapp

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import com.example.radiogoniometryapp.ui.Map

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.radiogoniometryapp.model.EstimatedTarget
import com.example.radiogoniometryapp.project.ProjectManager
import com.example.radiogoniometryapp.ui.LobColor
import com.google.android.gms.location.LocationServices
import com.example.radiogoniometryapp.ui.components.ActionButtons
import com.example.radiogoniometryapp.ui.components.MeasurementsPanel
import com.example.radiogoniometryapp.ui.components.MenuButtons
import com.example.radiogoniometryapp.ui.components.PositionPanel
import com.example.radiogoniometryapp.ui.components.SelectedMeasurementPanel
import com.example.radiogoniometryapp.ui.components.TargetPanel
import com.example.radiogoniometryapp.ui.dialogs.ClearConfirmDialog
import com.example.radiogoniometryapp.ui.dialogs.CloseProjectDialog
import com.example.radiogoniometryapp.ui.dialogs.DeleteProjectDialog
import com.example.radiogoniometryapp.ui.dialogs.ExportDialog
import com.example.radiogoniometryapp.ui.dialogs.OpenProjectDialog
import com.example.radiogoniometryapp.ui.dialogs.WelcomeDialog
import com.example.radiogoniometryapp.utils.CSVManager
import java.io.File

class MainActivity : ComponentActivity() {
    @SuppressLint("DefaultLocale")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ===== [SERVICES & CONFIG] =======================================================================================================
        // Create an object that communicates with the GPS hardware
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        setContent {

            // ===== [ APP STATE & PERSISTENCE ] ===========================================================================================
            val sharedPrefs = remember { getSharedPreferences("map_prefs", MODE_PRIVATE) }
            val context = LocalContext.current

            val projectManager = remember { ProjectManager() }
            val viewModel: MainViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return MainViewModel(projectManager) as T
                    }
                }
            )
            val locationViewModel: LocationViewModel = viewModel()

            val capturedMeasurements = viewModel.capturedMeasurements

            var selectedMeasurement by viewModel::selectedMeasurement
            var estimatedTarget by remember { mutableStateOf<EstimatedTarget?>(null) }

            var currentProjectFile by viewModel::currentProjectFile
            var lastSavedMeasurementsCount by viewModel::lastSavedMeasurementsCount
            var jobName by viewModel::jobName

            var isMenuExpanded by viewModel::isMenuExpanded

            // Dialogs
            var showWelcomeDialog by viewModel::showWelcomeDialog
            var showExportDialog by viewModel::showExportDialog
            var showOpenDialog by viewModel::showOpenDialog
            var showClearConfirmDialog by viewModel::showClearConfirmDialog
            var showCloseProjectConfirmDialog by viewModel::showCloseProjectConfirmDialog
            var showDeleteConfirm by viewModel::showDeleteConfirm

            // Delete/Open
            var projectToDelete by viewModel::projectToDelete
            var isDeletionEnabled by viewModel::isDeletionEnabled
            var savedFiles by viewModel::savedFiles
            val canUndo = viewModel.canUndo

            // ===== [ LOCATION SENSORS (GPS) ] ============================================================================================
            // Store initial coordinates (Rotunda da Boavista)
            val latitude = locationViewModel.latitude
            val longitude = locationViewModel.longitude
            val locationFixed = locationViewModel.locationFixed

            LaunchedEffect(Unit) {
                locationViewModel.initializeLocation(fusedLocationClient, sharedPrefs)
            }

            // ===== [ ORIENTATION SENSORS (COMPASS) ] =====================================================================================
            // Azimuth from sensor
            val rawAzimuth = locationViewModel.rawAzimuth

            // Animated azimuth for smooth transition between measurements
            val animatedAzimuth by animateFloatAsState(
                targetValue = rawAzimuth,
                animationSpec = tween(durationMillis = 1000, easing = LinearOutSlowInEasing),
                label = "AzimuthAnimation"
            )

            DisposableEffect(Unit) {
                locationViewModel.initializeCompass(this@MainActivity)

                onDispose {
                    locationViewModel.stopCompass()
                }
            }

            val textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color.Black
            )

            Box(modifier = Modifier.fillMaxSize()) {

                // ===== [ MAP VIEW ] ======================================================================================================
                Map(
                    latitude = latitude,
                    longitude = longitude,
                    azimuth = animatedAzimuth,
                    showIcon = locationFixed,
                    mapTrigger = locationViewModel.mapTrigger,
                    measurements = capturedMeasurements,
                    selectedMeasurement = selectedMeasurement,
                    onMeasurementSelected = { selectedMeasurement = it },
                    onEstimatedTargetChanged = { estimatedTarget = it },
                    modifier = Modifier.blur(if (showWelcomeDialog) 10.dp else 0.dp),
                )

                // ===== [ DATA OVERLAY ] ==================================================================================================
                // Left side
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopStart)
                        .statusBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    // LOBs
                    MeasurementsPanel(
                        measurements = capturedMeasurements,
                        measurementColors = { LobColor.forIndex(it) },
                        textStyle = textStyle
                    )

                    // Selected measurement info
                    selectedMeasurement?.let {
                        SelectedMeasurementPanel(
                            selectedMeasurement = it,
                            measurements = capturedMeasurements,
                            measurementColors = { LobColor.forIndex(it) },
                            textStyle = textStyle
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopEnd)
                        .statusBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    // Position column (right column)
                    PositionPanel(
                        latitude = latitude,
                        longitude = longitude,
                        azimuth = rawAzimuth,
                        textStyle = textStyle
                    )

                    // Estimated Target Position column
                    estimatedTarget?.let {
                        TargetPanel(
                            latitude = it.position.latitude,
                            longitude = it.position.longitude,
                            confidence = it.confidence,
                            textStyle = textStyle
                        )
                    }
                }

                // ===== [ INTERACTIVE CONTROLS: MENU ] ====================================================================================
                MenuButtons(
                    isMenuExpanded = isMenuExpanded,
                    currentProjectFileExists = currentProjectFile != null,
                    canUndo = canUndo,

                    onToggleMenu = { isMenuExpanded = !isMenuExpanded },

                    onUndo = {
                        if (!viewModel.undoLastAction()) {
                            Toast.makeText(context, "No action to undo", Toast.LENGTH_SHORT).show()
                        }
                        isMenuExpanded = false
                    },

                    onTest = {
                        viewModel.loadTestMeasurements()

                        isMenuExpanded = false
                    },

                    onOpen = {
                        savedFiles = projectManager.listProjects(context)
                        isDeletionEnabled = true
                        showOpenDialog = true
                        isMenuExpanded = false
                    },

                    onSave = {
                        viewModel.quickSave(
                            context = context,
                            onNeedExport = { showExportDialog = true }
                        )

                        isMenuExpanded = false
                    },

                    onClose = {
                        val hasUnsavedChanges =
                            capturedMeasurements.size != lastSavedMeasurementsCount ||
                                    (currentProjectFile == null && capturedMeasurements.isNotEmpty())

                        if (hasUnsavedChanges) {
                            showCloseProjectConfirmDialog = true
                        } else {
                            viewModel.resetCurrentProject()

                            viewModel.pendingProjectToOpen?.let { file ->
                                val data = projectManager.openProject(file)

                                viewModel.loadProject(file, data)

                                Toast.makeText(
                                    context,
                                    "Resumed: ${viewModel.jobName}",
                                    Toast.LENGTH_SHORT
                                )
                                    .show()

                                viewModel.setPendingProject(null)
                            } ?: run {
                                showWelcomeDialog = true
                            }
                        }

                        isMenuExpanded = false
                    },

                    onClear = {
                        if (capturedMeasurements.isNotEmpty()) {
                            showClearConfirmDialog = true
                        }
                        isMenuExpanded = false
                    }
                )

                // ===== [ INTERACTIVE CONTROLS: ACTIONS ]
                ActionButtons(
                    selectedMeasurement = selectedMeasurement,
                    capturedMeasurements = capturedMeasurements,
                    onAddMeasurement = { measurement -> viewModel.addMeasurement(measurement) },
                    locationFixed = locationFixed,
                    latitude = latitude,
                    longitude = longitude,
                    rawAzimuth = rawAzimuth,
                    context = context,
                    onDeleteMeasurement = { measurement -> viewModel.deleteMeasurement(measurement) },
                    onCenterMap = { locationViewModel.centerMap() }
                )

                // ===== [ DIALOGS & PROJECT MANAGEMENT ] ==================================================================================
                // Dialog to save project
                if (showExportDialog) {
                    ExportDialog(
                        jobName = jobName,
                        onJobNameChange = { jobName = it },
                        onDismiss = { showExportDialog = false },
                        onSave = {
                            val resolvedName = resolveUniqueProjectName(
                                context = context,
                                projectManager = projectManager,
                                desiredName = jobName
                            )

                            if (resolvedName != jobName) {
                                viewModel.jobName = resolvedName
                            }

                            currentProjectFile = projectManager.exportNewProject(
                                context = context,
                                jobName = resolvedName,
                                measurements = capturedMeasurements
                            )

                            lastSavedMeasurementsCount = capturedMeasurements.size

                            Toast.makeText(
                                context,
                                "'$resolvedName' saved! Access the CSV and KMZ in the project options.",
                                Toast.LENGTH_LONG
                            ).show()

                            showExportDialog = false
                        }
                    )
                }

                // Dialog to confirm the deletion of all measurements of a project
                if (showClearConfirmDialog) {
                    ClearConfirmDialog(
                        onDismiss = { showClearConfirmDialog = false },
                        onConfirm = {
                            viewModel.clearMeasurements()
                            showClearConfirmDialog = false
                            Toast.makeText(context, "Map Cleared!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                if (showCloseProjectConfirmDialog) {
                    CloseProjectDialog(
                        onDismiss = { showCloseProjectConfirmDialog = false },
                        onConfirm = {
                            val pending = viewModel.pendingProjectToOpen
                            if (pending != null) {
                                viewModel.resetCurrentProject()

                                Toast.makeText(
                                    context,
                                    "Resumed: ${viewModel.jobName}",
                                    Toast.LENGTH_SHORT
                                ).show()

                                viewModel.setPendingProject(null)
                                showCloseProjectConfirmDialog = false
                            } else {
                                viewModel.closeProject()
                            }
                        }
                    )
                }

                // Dialog to select project
                if (showOpenDialog) {
                    OpenProjectDialog(
                        savedFiles = savedFiles,
                        activityWindow = window,
                        onDismiss = {
                            showOpenDialog = false

                            if (!isDeletionEnabled) showWelcomeDialog = true
                        },

                        onProjectSelected = { file ->
                            val hasUnsavedChanges =
                                capturedMeasurements.size != lastSavedMeasurementsCount ||
                                        (currentProjectFile == null && capturedMeasurements.isNotEmpty())

                            if (hasUnsavedChanges) {
                                viewModel.setPendingProject(file)

                                showOpenDialog = false
                                showCloseProjectConfirmDialog = true
                            } else {
                                viewModel.openProject(file)
                                showOpenDialog = false

                                Toast.makeText(
                                    context,
                                    "Resumed: ${viewModel.jobName}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },

                        onRenameClicked = { file, newCleanName ->
                            val resolvedName = resolveUniqueProjectName(
                                context = context,
                                projectManager = projectManager,
                                desiredName = newCleanName,
                                excludeFile = file
                            )
                            viewModel.renameProject(context, file, resolvedName)
                        },

                        onShareCsv = { file -> openFile(context, file, "text/csv") },

                        onShareKmz = { file ->
                            val kmzFile = File(file.parentFile, "${file.nameWithoutExtension}.kmz")

                            if (kmzFile.exists()) {
                                openFile(context, kmzFile, "application/vnd.google-earth.kmz")
                            } else {
                                Toast.makeText(
                                    context,
                                    "Ficheiro KMZ não encontrado.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },

                        onDeleteClicked = { file ->
                            projectToDelete = file
                            showDeleteConfirm = true
                        }
                    )
                }

                // Dialog to confirm project deletion
                if (showDeleteConfirm && projectToDelete != null) {
                    DeleteProjectDialog(
                        project = projectToDelete!!,
                        onDismiss = { showDeleteConfirm = false },
                        onConfirm = {
                            projectToDelete?.let { file ->
                                if (CSVManager.deleteProject(file)) {
                                    Toast.makeText(context, "Project Deleted", Toast.LENGTH_SHORT)
                                        .show()

                                    savedFiles = projectManager.listProjects(context)

                                    if (currentProjectFile == file) {
                                        viewModel.deleteCurrentProject()
                                    }
                                }
                            }

                            showDeleteConfirm = false
                        }
                    )
                }

                // Dialog to choose between "New Project" or "Resume Project"
                if (showWelcomeDialog) {
                    WelcomeDialog(
                        onNewProject = { viewModel.startNewProject() },
                        onResumeProject = {
                            savedFiles = projectManager.listProjects(context)

                            isDeletionEnabled = false

                            showOpenDialog = true
                            showWelcomeDialog = false
                        }
                    )
                }
            }
        }
    }
}

private fun resolveUniqueProjectName(
    context: Context,
    projectManager: ProjectManager,
    desiredName: String,
    excludeFile: File? = null
): String {
    val existingNames = projectManager.listProjects(context)
        .map { file ->
            val raw = file.nameWithoutExtension
            val regex = """_\d{8}_\d{4}$""".toRegex()
            raw.replace(regex, "")
        }
        .toSet()

    if (desiredName !in existingNames) return desiredName

    var counter = 1
    var candidate = "$desiredName ($counter)"
    while (candidate in existingNames) {
        counter++
        candidate = "$desiredName ($counter)"
    }
    return candidate
}

private fun openFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(intent)
}

private fun shareFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.provider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Partilhar ficheiro"))
}