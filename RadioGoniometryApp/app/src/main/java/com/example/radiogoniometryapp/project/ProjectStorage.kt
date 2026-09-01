package com.example.radiogoniometryapp.project

import android.content.Context
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProjectStorage(private val context: Context) {
    companion object {
        private const val TIMESTAMP_PATTERN = "yyyyMMdd_HHmm"
    }

    fun documentDirectory(): File = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)!!

    fun createNewProjectCsvFile(jobName: String): File =
        File(documentDirectory(), "${jobName.replace(" ", "_")}_${timestamp()}.csv")

    fun createNewProjectKmlFile(jobName: String): File =
        File(documentDirectory(), "${jobName.replace(" ", "_")}_${timestamp()}.kmz")

    private fun timestamp(): String =
        SimpleDateFormat(TIMESTAMP_PATTERN, Locale.getDefault()).format(Date())
}