package com.example.radiogoniometryapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.example.radiogoniometryapp.ui.map.Map

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.radiogoniometryapp.location.Compass
import com.example.radiogoniometryapp.model.EstimatedTarget
import com.example.radiogoniometryapp.project.ProjectManager
import com.example.radiogoniometryapp.ui.map.LobColor
import com.google.android.gms.location.LocationServices
import com.example.radiogoniometryapp.ui.components.buttons.ActionButtons
import com.example.radiogoniometryapp.ui.components.panels.MeasurementsPanel
import com.example.radiogoniometryapp.ui.components.buttons.MenuButtons
import com.example.radiogoniometryapp.ui.components.panels.PositionPanel
import com.example.radiogoniometryapp.ui.components.panels.SelectedMeasurementPanel
import com.example.radiogoniometryapp.ui.components.panels.TargetPanel
import com.example.radiogoniometryapp.ui.dialogs.ClearConfirmDialog
import com.example.radiogoniometryapp.ui.dialogs.CloseProjectDialog
import com.example.radiogoniometryapp.ui.dialogs.DeleteProjectDialog
import com.example.radiogoniometryapp.ui.dialogs.ExportDialog
import com.example.radiogoniometryapp.ui.dialogs.OpenProjectDialog
import com.example.radiogoniometryapp.ui.dialogs.WelcomeDialog
import com.example.radiogoniometryapp.viewmodel.LocationViewModel
import com.example.radiogoniometryapp.viewmodel.MainViewModel
import org.osmdroid.config.Configuration
import java.io.File

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().apply {
            userAgentValue = "RDFindr-InternshipThesis-App/1.0 (contact: tiago.s.oliveira2003@gmail.com)"
            osmdroidBasePath = getExternalFilesDir(null)
            osmdroidTileCache = File(getExternalFilesDir(null), "tiles")
        }

        val splashScreen = installSplashScreen()

        // =====================================================================================================================
        // ANDROID SERVICES
        // =====================================================================================================================

        // Create an object that communicates with the GPS hardware
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        // =====================================================================================================================
        // COMPOSE
        // =====================================================================================================================

        setContent {
            val context = LocalContext.current

            // =================================================================================================================
            // DEPENDENCIES
            // =================================================================================================================

            val sharedPrefs = remember { getSharedPreferences("map_prefs", MODE_PRIVATE) }

            val windowInsets = WindowInsets.navigationBars
            val bottomPadding = windowInsets.asPaddingValues().calculateBottomPadding()
            val bottomPaddingPx = with(LocalDensity.current) { bottomPadding.toPx().toInt() }

            val projectManager = remember { ProjectManager(applicationContext) }

            val viewModel: MainViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return MainViewModel(projectManager) as T
                    }
                }
            )

            val locationViewModel: LocationViewModel = viewModel()

            // =================================================================================================================
            // VIEWMODEL STATE
            // =================================================================================================================

            val capturedMeasurements = viewModel.capturedMeasurements
            val selectedMeasurement = viewModel.selectedMeasurement

            val currentProjectFile = viewModel.currentProjectFile

            val jobName = viewModel.jobName

            val isMenuExpanded = viewModel.isMenuExpanded

            // Dialogs
            val showWelcomeDialog = viewModel.showWelcomeDialog
            val showExportDialog = viewModel.showExportDialog
            val showOpenDialog = viewModel.showOpenDialog
            val showClearConfirmDialog = viewModel.showClearConfirmDialog
            val showCloseProjectConfirmDialog = viewModel.showCloseProjectConfirmDialog
            val showDeleteConfirm = viewModel.showDeleteConfirm

            // Delete/Open
            val projectToDelete = viewModel.projectToDelete
            val savedFiles = viewModel.savedFiles
            val canUndo = viewModel.canUndo

            // =================================================================================================================
            // MAP / TARGET STATE
            // =================================================================================================================

            var estimatedTarget by remember { mutableStateOf<EstimatedTarget?>(null) }

            // =================================================================================================================
            // LOCATION
            // =================================================================================================================

            // Store initial coordinates (Rotunda da Boavista)
            val latitude = locationViewModel.latitude
            val longitude = locationViewModel.longitude
            val locationFixed = locationViewModel.locationFixed

            val locationPermissionLauncher =
                rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
                            || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

                    if (granted) {
                        locationViewModel.initializeLocation(fusedLocationClient, sharedPrefs)
                    }
                }

            LaunchedEffect(Unit) {
                val fineGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                val coarseGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (fineGranted) {
                    locationViewModel.initializeLocation(fusedLocationClient, sharedPrefs)
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }

            // =================================================================================================================
            // COMPASS
            // =================================================================================================================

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
                    locationViewModel.stopLocationUpdates()
                    locationViewModel.stopCompass()
                }
            }

            // =================================================================================================================
            // COMMON TEXT STYLE
            // =================================================================================================================

            val textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color.Black
            )

            // =================================================================================================================
            // MAIN UI
            // =================================================================================================================

            Box(modifier = Modifier.fillMaxSize()) {

                // =============================================================================================================
                // MAP
                // =============================================================================================================

                Map(
                    latitude = latitude,
                    longitude = longitude,
                    azimuth = animatedAzimuth,
                    showIcon = locationFixed,
                    mapTrigger = locationViewModel.mapTrigger,
                    measurements = capturedMeasurements,
                    selectedMeasurement = selectedMeasurement,
                    onMeasurementSelected = { viewModel.selectMeasurement(it) },
                    onEstimatedTargetChanged = { estimatedTarget = it },
                    modifier = Modifier.blur(if (showWelcomeDialog) 10.dp else 0.dp),
                    navigationBarHeight = bottomPaddingPx
                )

                // =============================================================================================================
                // LEFT DATA PANEL
                // =============================================================================================================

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

                // =============================================================================================================
                // RIGHT DATA PANEL
                // =============================================================================================================

                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopEnd)
                        .statusBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    // Position column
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

                // =============================================================================================================
                // MENU
                // =============================================================================================================

                MenuButtons(
                    isMenuExpanded = isMenuExpanded,
                    currentProjectFileExists = currentProjectFile != null,
                    canUndo = canUndo,
                    hasMeasurements = capturedMeasurements.isNotEmpty(),
                    onToggleMenu = { viewModel.toggleMenu() },
                    onUndo = {
                        if (!viewModel.undoLastAction()) {
                            Toast.makeText(context, "Sem ações para desfazer", Toast.LENGTH_SHORT)
                                .show()
                        }

                        viewModel.closeMenu()
                    },
                    onTest = {
                        viewModel.loadTestMeasurements()
                        viewModel.closeMenu()
                    },
                    onOpen = {
                        viewModel.showOpenDialog(deletionEnabled = true)
                        viewModel.closeMenu()
                    },
                    onSave = {
                        if (!viewModel.quickSave()) {
                            viewModel.showExportDialog()
                        } else {
                            Toast.makeText(context, "Alterações guardadas!", Toast.LENGTH_SHORT)
                                .show()
                        }

                        viewModel.closeMenu()
                    },
                    onClose = {
                        if (viewModel.hasUnsavedChanges()) {
                            viewModel.showCloseProjectDialog()
                        } else {
                            viewModel.resetCurrentProject()
                            viewModel.showWelcomeDialog()
                        }

                        viewModel.closeMenu()
                    },
                    onClear = {
                        viewModel.showClearDialog()
                        viewModel.closeMenu()
                    }
                )

                // =============================================================================================================
                // ACTION BUTTONS
                // =============================================================================================================

                ActionButtons(
                    selectedMeasurement = selectedMeasurement,
                    locationFixed = locationFixed,
                    onDrawLob = {
                        viewModel.createAndAddMeasurement(
                            latitude,
                            longitude,
                            rawAzimuth
                        )
                    },
                    onDeleteMeasurement = { viewModel.deleteMeasurement(it) },
                    onCenterMap = { locationViewModel.centerMap() }
                )

                // =============================================================================================================
                // CURRENT OPEN PROJECT BAR
                // =============================================================================================================
                if (showWelcomeDialog || showOpenDialog) {
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 65.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(modifier = Modifier.wrapContentWidth()) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(8.dp))
                                    .background(
                                        Color(0xFFF3F3F3).copy(alpha = 0.8f),
                                        RoundedCornerShape(8.dp)
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF3F3F3).copy(alpha = 0.8f))
                            ) {
                                Text(
                                    text = if (currentProjectFile != null) jobName else "Novo Projeto",
                                    color = Color.Black,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 6.dp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // =====================================================================================================================
                // EXPORT DIALOG
                // =====================================================================================================================

                if (showExportDialog) {
                    ExportDialog(
                        jobName = jobName,
                        onJobNameChange = { viewModel.updateJobName(it) },
                        onDismiss = { viewModel.hideExportDialog() },
                        onSave = {
                            viewModel.exportNewProject(viewModel.jobName)

                            Toast.makeText(
                                context,
                                "'${viewModel.jobName}' guardado! " + "Acessa ao CSV e ao KMZ nas opções do projeto.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    )
                }

                // =====================================================================================================================
                // CLEAR DIALOG
                // =====================================================================================================================

                if (showClearConfirmDialog) {
                    ClearConfirmDialog(
                        onDismiss = { viewModel.hideClearDialog() },
                        onConfirm = {
                            viewModel.clearMeasurements()
                            viewModel.hideClearDialog()
                            Toast.makeText(context, "Mapa limpo!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                // =====================================================================================================================
                // CLOSE PROJECT DIALOG
                // =====================================================================================================================

                if (showCloseProjectConfirmDialog) {
                    CloseProjectDialog(
                        onDismiss = { viewModel.hideCloseProjectDialog() },
                        onConfirm = {
                            val pending = viewModel.pendingProjectToOpen

                            if (pending != null) {
                                viewModel.resetCurrentProject()
                                val project = viewModel.openProject(pending)
                                viewModel.setPendingProject(null)
                                viewModel.hideCloseProjectDialog()

                                Toast.makeText(
                                    context,
                                    "Projeto retomado: ${project.jobName}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                viewModel.closeProject()
                            }
                        }
                    )
                }

                // =====================================================================================================================
                // OPEN PROJECT DIALOG
                // =====================================================================================================================

                if (showOpenDialog) {
                    OpenProjectDialog(
                        savedFiles = savedFiles,
                        activityWindow = window,
                        onDismiss = {
                            viewModel.hideOpenDialog()
                        },

                        onProjectSelected = { file ->
                            if (viewModel.hasUnsavedChanges()) {
                                viewModel.setPendingProject(file)
                                viewModel.hideOpenDialog()
                                viewModel.showCloseProjectDialog()
                            } else {
                                val project = viewModel.openProject(file)

                                Toast.makeText(
                                    context,
                                    "Projeto retomado: '${project.jobName}'",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },

                        onRenameClicked = { file, newCleanName ->
                            val renamedFile =
                                viewModel.renameProject(file = file, newCleanName = newCleanName)

                            Toast.makeText(
                                context,
                                if (renamedFile != null) {
                                    "Projeto renomeado com sucesso: '$newCleanName'!"
                                } else {
                                    "Erro ao renomear projeto."
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        },

                        onOpenCsv = { file -> openFile(context, file, "text/csv") },
                        onOpenKmz = { file ->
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

                        onShareCsv = { file ->
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.provider",
                                file
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Partilhar CSV"))
                        },
                        onShareKmz = { file ->
                            val kmz = viewModel.getKmzFile(file)
                            if (kmz != null) {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.provider",
                                    kmz
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/vnd.google-earth.kmz"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Partilhar KMZ"))
                            } else {
                                Toast.makeText(
                                    context,
                                    "Ficheiro KMZ não encontrado.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },

                        onDeleteClicked = { viewModel.showDeleteDialog(it) }
                    )
                }

                // =====================================================================================================================
                // DELETE PROJECT DIALOG
                // =====================================================================================================================

                if (showDeleteConfirm && projectToDelete != null) {
                    DeleteProjectDialog(
                        project = projectToDelete,
                        onDismiss = { viewModel.hideDeleteDialog() },
                        onConfirm = {
                            val file = projectToDelete

                            if (viewModel.deleteProject(file)) {
                                Toast.makeText(context, "Projeto eliminado.", Toast.LENGTH_SHORT)
                                    .show()
                            }

                            viewModel.hideDeleteDialog()
                        }
                    )
                }

                // =====================================================================================================================
                // WELCOME DIALOG
                // =====================================================================================================================

                if (showWelcomeDialog) {
                    WelcomeDialog(
                        onNewProject = { viewModel.startNewProject() },
                        onResumeProject = {
                            viewModel.showOpenDialog(deletionEnabled = false)
                        }
                    )
                }
            }
        }
    }
}

// =====================================================================================================================================
// FILE ACTIONS
// =====================================================================================================================================

private fun openFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(intent)
}