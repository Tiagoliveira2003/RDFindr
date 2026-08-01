package com.example.radiogoniometryapp.project

import android.content.Context
import com.example.radiogoniometryapp.model.Measurement
import com.example.radiogoniometryapp.model.SavedProject
import com.example.radiogoniometryapp.utils.CSVManager
import com.example.radiogoniometryapp.utils.KMLManager
import java.io.File

class ProjectManager(private val storage: ProjectStorage = ProjectStorage()) {
    fun quickSave(context: Context, file: File, jobName: String, measurements: List<Measurement>) {
        CSVManager.exportCSV(file, jobName, measurements)

        val kmlFile = File(file.parentFile, "${file.nameWithoutExtension}.kml")

        KMLManager.exportKML(kmlFile, jobName, measurements)
    }

    fun exportNewProject(context: Context, jobName: String, measurements: List<Measurement>): File {
        val csvFile = storage.createNewProjectCsvFile(context, jobName)
        val kmlFile = storage.createNewProjectKmlFile(context, jobName)

        CSVManager.exportCSV(csvFile, jobName, measurements)
        KMLManager.exportKML(kmlFile, jobName, measurements)

        return csvFile
    }

    fun openProject(file: File): SavedProject {
        return CSVManager.importCSV(file)
    }

    fun listProjects(context: Context): List<File> {
        return CSVManager.listSavedProjects(context)
    }

    fun deleteProject(file: File): Boolean {
        return CSVManager.deleteProject(file)
    }
}