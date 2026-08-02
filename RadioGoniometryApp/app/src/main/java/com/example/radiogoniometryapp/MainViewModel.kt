package com.example.radiogoniometryapp

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.radiogoniometryapp.model.Measurement
import com.example.radiogoniometryapp.model.SavedProject
import com.example.radiogoniometryapp.project.ProjectManager
import java.io.File

sealed class HistoryAction {
    object Draw : HistoryAction()

    data class Delete(val measurement: Measurement) : HistoryAction()
    data class Clear(val measurements: List<Measurement>) : HistoryAction()
}

class MainViewModel(private val projectManager: ProjectManager) : ViewModel() {
    // Measurements
    val capturedMeasurements = mutableStateListOf<Measurement>()

    private val history = mutableStateListOf<HistoryAction>()

    val canUndo: Boolean get() = history.lastOrNull() is HistoryAction.Delete || history.lastOrNull() is HistoryAction.Clear

    var selectedMeasurement by mutableStateOf<Measurement?>(null)
    var isMenuExpanded by mutableStateOf(false)
    var mapTrigger by mutableIntStateOf(0)
    var currentProjectFile by mutableStateOf<File?>(null)
    var lastSavedMeasurementsCount by mutableIntStateOf(0)
    var jobName by mutableStateOf("")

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
    var pendingProjectToOpen by mutableStateOf<File?>(null)
        private set

    var savedFiles by mutableStateOf<List<File>>(emptyList())

    fun setPendingProject(file: File?) {
        pendingProjectToOpen = file
    }

    fun addMeasurement(measurement: Measurement) {
        capturedMeasurements.add(measurement)
        history.add(HistoryAction.Draw)
    }

    fun loadTestMeasurements() {
        val now = System.currentTimeMillis()
        capturedMeasurements.clear()
        history.clear()

        listOf(
            Measurement(41.166054, -8.642372, 340f, 0, timestamp = now),
            Measurement(41.182228, -8.657275, 90f, 1, timestamp = now + 1),
            Measurement(41.185351, -8.634294, 210f, 2, timestamp = now + 2)
        ).forEach {
            addMeasurement(it)
        }
    }

    fun deleteMeasurement(measurement: Measurement) {
        if (!capturedMeasurements.remove(measurement)) return
        selectedMeasurement = null
        history.add(HistoryAction.Delete(measurement))
    }

    fun clearMeasurements() {
        if (capturedMeasurements.isEmpty()) return
        history.add(HistoryAction.Clear(capturedMeasurements.toList()))
        capturedMeasurements.clear()
        selectedMeasurement = null
    }

    fun undoLastAction(): Boolean {
        val last = history.lastOrNull() ?: return false
        when (last) {
            is HistoryAction.Delete -> { capturedMeasurements.add(last.measurement) }
            is HistoryAction.Clear -> { capturedMeasurements.addAll(last.measurements) }
            HistoryAction.Draw -> { return false }
        }
        history.removeAt(history.lastIndex)
        return true
    }

    fun quickSave(context: Context, onNeedExport: () -> Unit) {
        val file = currentProjectFile
        if (file != null) {
            projectManager.quickSave(context, file, jobName, capturedMeasurements)
            lastSavedMeasurementsCount = capturedMeasurements.size
            Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
        } else {
            onNeedExport()
        }
    }

    fun resetCurrentProject() {
        capturedMeasurements.clear()
        history.clear()
        selectedMeasurement = null
        currentProjectFile = null
        jobName = ""
        lastSavedMeasurementsCount = 0
    }

    fun loadProject(file: File, project: SavedProject) {
        capturedMeasurements.clear()
        capturedMeasurements.addAll(project.measurements)
        history.clear()
        selectedMeasurement = null
        currentProjectFile = file
        lastSavedMeasurementsCount = project.measurements.size
        jobName = project.jobName
    }

    fun startNewProject() {
        resetCurrentProject()
        showWelcomeDialog = false
    }

    fun closeProject() {
        resetCurrentProject()
        showCloseProjectConfirmDialog = false
        showWelcomeDialog = true
    }

    fun openProject(file: File): SavedProject {
        val project = projectManager.openProject(file)
        loadProject(file, project)
        showOpenDialog = false
        return project
    }

    fun renameProject(context: Context, file: File, newCleanName: String) {
        val rawName = file.nameWithoutExtension
        val regex = """(_\d{8}_\d{4})$""".toRegex()
        val matchResult = regex.find(rawName)

        // Mantém a data/hora original se existir no nome do ficheiro, ou gera apenas com o novo nome
        val dateSuffix = matchResult?.groupValues?.get(1) ?: ""
        val extension = file.extension.let { if (it.isNotEmpty()) ".$it" else "" }
        val newFileName = "${newCleanName}${dateSuffix}${extension}"

        val newFile = File(file.parentFile, newFileName)

        if (file.exists() && file.renameTo(newFile)) {
            // Renomeia também o KMZ associado, se existir
            val oldKmz = File(file.parentFile, "${rawName}.kmz")
            if (oldKmz.exists()) {
                val newKmzName = "${newCleanName}${dateSuffix}.kmz"
                oldKmz.renameTo(File(file.parentFile, newKmzName))
            }

            // Se o projeto renomeado for o que está aberto no momento, atualiza a referência
            if (currentProjectFile?.absolutePath == file.absolutePath) {
                currentProjectFile = newFile
                jobName = newCleanName
            }

            // Atualiza a lista de ficheiros na UI
            savedFiles = savedFiles.map { if (it.absolutePath == file.absolutePath) newFile else it }

            Toast.makeText(context, "Project renamed successfully!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Error renaming project.", Toast.LENGTH_SHORT).show()
        }
    }


    fun deleteCurrentProject() {
        currentProjectFile = null
        capturedMeasurements.clear()
        history.clear()
    }
}

