package com.example.radiogoniometryapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.radiogoniometryapp.model.Measurement
import java.io.File

class MainViewModel : ViewModel() {

    // Measurements
    val capturedMeasurements = mutableStateListOf<Measurement>()
    val deletedMeasurementsCache = mutableStateListOf<Measurement>()

    var selectedMeasurement by mutableStateOf<Measurement?>(null)

    // Menu
    var isMenuExpanded by mutableStateOf(false)

    // Map
    var mapTrigger by mutableIntStateOf(0)

    // Project
    var currentProjectFile by mutableStateOf<File?>(null)
    var lastSavedMeasurementsCount by mutableIntStateOf(0)
    var jobName by mutableStateOf("")

    // Undo
    var lastRemovedMeasurement by mutableStateOf<Measurement?>(null)

    // Dialogs
    var showWelcomeDialog by mutableStateOf(true)
    var showExportDialog by mutableStateOf(false)
    var showOpenDialog by mutableStateOf(false)
    var showClearConfirmDialog by mutableStateOf(false)
    var showCloseProjectConfirmDialog by mutableStateOf(false)
    var showDeleteConfirm by mutableStateOf(false)

    // Open/Delete Project
    var projectToDelete by mutableStateOf<File?>(null)
    var isDeletionEnabled by mutableStateOf(false)
    var savedFiles by mutableStateOf<List<File>>(emptyList())
}