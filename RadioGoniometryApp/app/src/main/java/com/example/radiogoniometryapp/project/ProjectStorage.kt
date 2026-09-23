package com.example.radiogoniometryapp.project

import android.content.Context
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Responsible for resolving file paths for project files.
// All project files are stored in the app-scoped external Documents directory.
class ProjectStorage(private val context: Context) {
    companion object {
        private const val TIMESTAMP_PATTERN = "yyyyMMdd_HHmm" // e.g. 20260829_1630
    }

    // ==========================================================================================================================
    // DIRECTORY
    // ==========================================================================================================================

    // Returns the base directory where all project files are stored
    fun documentDirectory(): File = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)!!

    // ==========================================================================================================================
    // FILE CREATION
    // ==========================================================================================================================

    // Creates the CSV file path for a new project — does not write any content
    fun createNewProjectCsvFile(jobName: String): File =
        File(documentDirectory(), "${jobName.replace(" ", "_")}_${timestamp()}.csv")

    // ==========================================================================================================================
    // HELPER
    // ==========================================================================================================================

    private fun timestamp(): String =
        SimpleDateFormat(TIMESTAMP_PATTERN, Locale.getDefault()).format(Date())
}