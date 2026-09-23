package com.example.radiogoniometryapp.viewmodel

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import com.example.radiogoniometryapp.model.EstimatedTarget
import com.example.radiogoniometryapp.model.Measurement
import com.example.radiogoniometryapp.model.SavedProject
import com.example.radiogoniometryapp.project.ProjectManager
import com.example.radiogoniometryapp.ui.map.MeasurementOverlayCache
import com.example.radiogoniometryapp.ui.map.TriangulationOverlayCache
import com.example.radiogoniometryapp.utils.Triangulation
import java.io.File

// ============================================================================================================================
// HISTORY
// ========================================================================================================================

sealed class HistoryAction {
    object DrawBarrier : HistoryAction()

    data class Delete(val measurement: Measurement) : HistoryAction()
    data class Clear(val measurements: List<Measurement>) : HistoryAction()
}

// ============================================================================================================================
// MAIN VIEWMODEL
// ============================================================================================================================
class MainViewModel(private val projectManager: ProjectManager) : ViewModel() {

    // ========================================================================================================================
    // MEASUREMENTS
    // ========================================================================================================================

    val capturedMeasurements = mutableStateListOf<Measurement>()

    private val history = mutableStateListOf<HistoryAction>()

    val canUndo: Boolean get() = history.lastOrNull().let {
        it is HistoryAction.Delete || it is HistoryAction.Clear
    }

    var selectedMeasurement by mutableStateOf<Measurement?>(null)
        private set

    fun selectMeasurement(measurement: Measurement?) {
        selectedMeasurement = measurement
    }

    // ========================================================================================================================
    // UI STATE
    // ========================================================================================================================

    var isMenuExpanded by mutableStateOf(false)
        private set

    var mapTrigger by mutableIntStateOf(0)
        private set

    // ========================================================================================================================
    // CURRENT PROJECT
    // ========================================================================================================================

    var currentProjectFile by mutableStateOf<File?>(null)
        private set

    var lastSavedMeasurementsCount by mutableIntStateOf(0)
        private set

    var jobName by mutableStateOf("")
        private set

    var estimatedTarget by mutableStateOf<EstimatedTarget?>(null)
        private set

    fun updateEstimatedTarget(target: EstimatedTarget?) {
        estimatedTarget = target
    }

    fun getKmzFile(csvFile: File): File? {
        val kmz = File(csvFile.parentFile, "${csvFile.nameWithoutExtension}.kmz")

        return if (kmz.exists()) kmz else null
    }

    // ========================================================================================================================
    // DIALOG STATE
    // ========================================================================================================================

    var showWelcomeDialog by mutableStateOf(true)
        private set

    var showExportDialog by mutableStateOf(false)
        private set

    var showOpenDialog by mutableStateOf(false)
        private set

    var showClearConfirmDialog by mutableStateOf(false)
        private set

    var showCloseProjectConfirmDialog by mutableStateOf(false)
        private set

    var showDeleteConfirm by mutableStateOf(false)
        private set

    // ========================================================================================================================
    // PROJECT SELECTION
    // ========================================================================================================================

    var projectToDelete by mutableStateOf<File?>(null)
        private set

    var isDeletionEnabled by mutableStateOf(false)
        private set

    var pendingProjectToOpen by mutableStateOf<File?>(null)
        private set

    var savedFiles by mutableStateOf<List<File>>(emptyList())
        private set

    // ========================================================================================================================
    // UI ACTIONS
    // ========================================================================================================================

    fun toggleMenu() {
        isMenuExpanded = !isMenuExpanded
    }

    fun closeMenu() {
        isMenuExpanded = false
    }

    fun centerMap() {
        mapTrigger++
    }

    // ========================================================================================================================
    // EXPORT DIALOG
    // ========================================================================================================================

    fun showExportDialog() {
        showExportDialog = true
    }

    fun hideExportDialog() {
        showExportDialog = false
    }

    fun updateJobName(name: String) {
        jobName = name
    }

    // ========================================================================================================================
    // OPEN PROJECT DIALOG
    // ========================================================================================================================

    fun showOpenDialog(deletionEnabled: Boolean) {
        refreshProjects()

        isDeletionEnabled = deletionEnabled
        showOpenDialog = true
        showWelcomeDialog = false
    }

    fun hideOpenDialog(projectWasOpened: Boolean = false) {
        showOpenDialog = false

        if (!isDeletionEnabled && !projectWasOpened) {
            showWelcomeDialog = true
        }
    }

    // ========================================================================================================================
    // CLEAR DIALOG
    // ========================================================================================================================

    fun showClearDialog() {
        if (capturedMeasurements.isNotEmpty()) {
            showClearConfirmDialog = true
        }
    }

    fun hideClearDialog() {
        showClearConfirmDialog = false
    }

    // ========================================================================================================================
    // CLOSE PROJECT DIALOG
    // ========================================================================================================================

    fun showCloseProjectDialog() {
        showCloseProjectConfirmDialog = true
    }

    fun hideCloseProjectDialog() {
        showCloseProjectConfirmDialog = false
    }

    // ========================================================================================================================
    // DELETE PROJECT DIALOG
    // ========================================================================================================================

    fun showDeleteDialog(file: File) {
        projectToDelete = file
        showDeleteConfirm = true
    }

    fun hideDeleteDialog() {
        showDeleteConfirm = false
        projectToDelete = null
    }

    // ========================================================================================================================
    // WELCOME DIALOG
    // ========================================================================================================================

    fun showWelcomeDialog() {
        showWelcomeDialog = true
    }

    fun hideWelcomeDialog() {
        showWelcomeDialog = false
    }

    // ========================================================================================================================
    // MEASUREMENT HISTORY
    // ========================================================================================================================

    fun createAndAddMeasurement(latitude: Double, longitude: Double, azimuth: Float) {
        val usedIndices = capturedMeasurements.map { it.colorIndex }.toSet()
        val nextColorIndex = generateSequence(0) { it + 1 }.first { it !in usedIndices }

        addMeasurement(
            Measurement(
                latitude,
                longitude,
                azimuth,
                nextColorIndex,
                System.currentTimeMillis()
            )
        )
    }

    fun addMeasurement(measurement: Measurement) {
        capturedMeasurements.add(measurement)
        history.add(HistoryAction.DrawBarrier)
    }

    fun deleteMeasurement(measurement: Measurement) {
        if (!capturedMeasurements.remove(measurement)) {
            return
        }

        if (selectedMeasurement == measurement) {
            selectedMeasurement = null
        }

        history.add(HistoryAction.Delete(measurement))
    }

    fun clearMeasurements() {
        if (capturedMeasurements.isEmpty()) {
            return
        }

        history.add(HistoryAction.Clear(measurements = capturedMeasurements.toList()))
        capturedMeasurements.clear()

        selectedMeasurement = null
    }

    fun undoLastAction(): Boolean {
        val lastAction = history.lastOrNull() ?: return false

        when (lastAction) {
            is HistoryAction.Delete   -> capturedMeasurements.add(lastAction.measurement)
            is HistoryAction.Clear    -> capturedMeasurements.addAll(lastAction.measurements)
            HistoryAction.DrawBarrier -> return false
        }

        history.removeAt(history.lastIndex)

        return true
    }

    // ========================================================================================================================
    // TEST DATA
    // ========================================================================================================================

    fun loadTestMeasurements() {
        val now = System.currentTimeMillis()

        capturedMeasurements.clear()
        history.clear()

        selectedMeasurement = null

        listOf(
            /*Measurement(41.166054, -8.642372, 340f, 0, timestamp = now),
            Measurement(41.182228, -8.657275, 90f, 1, timestamp = now + 1),
            Measurement(41.185351, -8.634294, 210f, 2, timestamp = now + 2)*/

            Measurement(41.282765, -8.610828, 180f, 0, timestamp = now),
            Measurement(41.245145, -8.628535, 45f, 1, timestamp = now + 1)
        ).forEach(::addMeasurement)
    }

    // ========================================================================================================================
    // SAVE
    // ========================================================================================================================

    fun quickSave(): Boolean {
        val file = currentProjectFile ?: return false

        projectManager.quickSave(
            file = file,
            jobName = jobName,
            measurements = capturedMeasurements
        )

        lastSavedMeasurementsCount = capturedMeasurements.size

        return true
    }

    fun exportNewProject(desiredName: String): File {
        val resolvedName = projectManager.resolveUniqueProjectName(desiredName = desiredName)

        val file = projectManager.exportNewProject(
            jobName = resolvedName,
            measurements = capturedMeasurements
        )

        currentProjectFile = file
        jobName = resolvedName
        lastSavedMeasurementsCount = capturedMeasurements.size

        hideExportDialog()

        return file
    }

    // ========================================================================================================================
    // PROJECT LIST
    // ========================================================================================================================

    fun refreshProjects() {
        savedFiles = projectManager.listProjects()
    }

    // ========================================================================================================================
    // PROJECT OPENING
    // ========================================================================================================================

    fun setPendingProject(file: File?) {
        pendingProjectToOpen = file
    }

    fun openProject(file: File): SavedProject {
        val project = projectManager.openProject(file)

        loadProject(file = file, project = project)

        hideOpenDialog(projectWasOpened = true)

        return project
    }

    private fun loadProject(file: File, project: SavedProject) {
        capturedMeasurements.clear()
        capturedMeasurements.addAll(project.measurements)

        history.clear()
        selectedMeasurement = null

        currentProjectFile = file
        lastSavedMeasurementsCount = project.measurements.size
        jobName = project.jobName
    }

    // ========================================================================================================================
    // PROJECT CREATION
    // ========================================================================================================================

    fun startNewProject() {
        resetCurrentProject()
        hideWelcomeDialog()
    }

    // ========================================================================================================================
    // PROJECT CLOSING
    // ========================================================================================================================

    fun closeProject() {
        resetCurrentProject()
        hideCloseProjectDialog()
        showWelcomeDialog()
    }

    fun resetCurrentProject() {
        capturedMeasurements.clear()
        history.clear()

        selectedMeasurement = null

        currentProjectFile = null
        jobName = ""
        lastSavedMeasurementsCount = 0

        pendingProjectToOpen = null
    }

    // ========================================================================================================================
    // PROJECT RENAMING
    // ========================================================================================================================

    fun renameProject(file: File, newCleanName: String): File? {
        val resolvedName =
            projectManager.resolveUniqueProjectName(desiredName = newCleanName, excludeFile = file)

        val newFile =
            projectManager.renameProject(file = file, newCleanName = resolvedName) ?: return null

        if (currentProjectFile?.absolutePath == file.absolutePath) {
            currentProjectFile = newFile
            jobName = resolvedName
        }

        savedFiles = savedFiles.map { savedFile ->
            if (savedFile.absolutePath == file.absolutePath) {
                newFile
            } else {
                savedFile
            }
        }

        return newFile
    }

    // ========================================================================================================================
    // PROJECT DELETION
    // ========================================================================================================================

    fun deleteProject(file: File): Boolean {
        if (!projectManager.deleteProject(file)) {
            return false
        }

        savedFiles = savedFiles.filter {
            it.absolutePath != file.absolutePath
        }

        if (currentProjectFile?.absolutePath == file.absolutePath) {
            resetCurrentProject()
            showWelcomeDialog()
        }

        projectToDelete = null

        return true
    }

    // ========================================================================================================================
    // PROJECT STATE
    // ========================================================================================================================

    fun hasUnsavedChanges(): Boolean {
        return capturedMeasurements.size != lastSavedMeasurementsCount ||
                (currentProjectFile == null && capturedMeasurements.isNotEmpty())
    }
}