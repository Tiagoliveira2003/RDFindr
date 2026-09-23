package com.example.radiogoniometryapp.project

import android.content.Context
import com.example.radiogoniometryapp.model.Measurement
import com.example.radiogoniometryapp.model.SavedProject
import com.example.radiogoniometryapp.utils.CSVManager
import com.example.radiogoniometryapp.utils.KMZManager
import java.io.File

class ProjectManager(
    private val context: Context
) {
    private val appContext = context.applicationContext
    private val storage = ProjectStorage(appContext)

    // ======================================================================================================
    // SAVE
    // ======================================================================================================

    fun quickSave(file: File, jobName: String, measurements: List<Measurement>) {
        CSVManager.exportCSV(file, jobName, measurements, isNewProject = false)

        val kmzFile = File(file.parentFile, "${file.nameWithoutExtension}.kmz")

        KMZManager.exportKMZ(kmzFile, jobName, measurements)
    }

    fun exportNewProject(jobName: String, measurements: List<Measurement>): File {
        val csvFile = storage.createNewProjectCsvFile(jobName)
        //val kmlFile = storage.createNewProjectKmlFile(jobName)
        val kmzFile = File(csvFile.parentFile, "${csvFile.nameWithoutExtension}.kmz")

        CSVManager.exportCSV(csvFile, jobName, measurements, isNewProject = true)
        KMZManager.exportKMZ(kmzFile, jobName, measurements)

        return csvFile
    }

    // ======================================================================================================
    // OPEN
    // ======================================================================================================

    fun openProject(file: File): SavedProject {
        return CSVManager.importCSV(file)
    }

    // ======================================================================================================
    // LIST
    // ======================================================================================================

    fun listProjects(): List<File> {
        return CSVManager.listSavedProjects(appContext)
    }

    // ======================================================================================================
    // DELETE
    // ======================================================================================================

    fun deleteProject(file: File): Boolean {
        return CSVManager.deleteProject(file)
    }

    // ======================================================================================================
    // RENAME
    // ======================================================================================================

    fun renameProject(file: File, newCleanName: String): File? {
        val rawName = file.nameWithoutExtension

        val regex = """(_\d{8}_\d{4})$""".toRegex()
        val matchResult = regex.find(rawName)

        val dateSuffix = matchResult?.groupValues?.get(1) ?: ""
        val extension = file.extension.let { if (it.isNotEmpty()) ".$it" else "" }

        val newFileName = "${newCleanName}${dateSuffix}${extension}"
        val newFile = File(file.parentFile, newFileName)

        if (!file.exists() || !file.renameTo(newFile)) {
            return null
        }

        // Rename associated KMZ
        val oldKmz = File(file.parentFile, "${rawName}.kmz")

        if (oldKmz.exists()) {
            val newKmz = File(file.parentFile, "${newCleanName}${dateSuffix}.kmz")
            oldKmz.renameTo(newKmz)
        }

        return newFile
    }

    // ======================================================================================================
    // NAME RESOLUTION
    // ======================================================================================================

    fun resolveUniqueProjectName(desiredName: String, excludeFile: File? = null): String {
        val existingNames = listProjects()
            .filter { file -> excludeFile == null || file.absolutePath != excludeFile.absolutePath }
            .map { file ->
                val raw = file.nameWithoutExtension
                val regex = """_\d{8}_\d{4}$""".toRegex()

                raw.replace(regex, "")
            }
            .toSet()

        if (desiredName !in existingNames) {
            return desiredName
        }

        var counter = 1
        var candidate = "$desiredName ($counter)"

        while (candidate in existingNames) {
            counter++

            candidate = "$desiredName ($counter)"
        }

        return candidate
    }
}