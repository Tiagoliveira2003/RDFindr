package com.example.radiogoniometryapp.project

import android.content.Context
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProjectStorage {
    companion object {
        private const val TIMESTAMP_PATTERN = "yyyyMMdd_HHmm"
    }

    fun documentDirectory(context: Context): File {
        return context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: throw IllegalStateException("Document directory unavailable")
    }

    fun createNewProjectCsvFile(context: Context, jobName: String): File {
        val timestamp = timestamp()

        return File(documentDirectory(context), "${jobName.replace(" ", "_")}_${timestamp}.csv")
    }

    fun createNewProjectKmlFile(context: Context, jobName: String): File {
        val timestamp = timestamp()

        return File(documentDirectory(context), "${jobName.replace(" ", "_")}_${timestamp}.kmz")
    }

    private fun timestamp(): String =
        SimpleDateFormat(TIMESTAMP_PATTERN, Locale.getDefault())
            .format(Date())
}