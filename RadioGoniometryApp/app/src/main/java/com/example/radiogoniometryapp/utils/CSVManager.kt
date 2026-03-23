package com.example.radiogoniometryapp.utils

import android.content.Context
import android.os.Environment
import com.example.radiogoniometryapp.model.Measurement
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CSVManager {

    fun exportCSV(
        context: Context,
        jobName: String,
        measurements: List<Measurement>
    ): String? {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val displayDate = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())

        val fileName = "${jobName.replace(" ", "_")}_$timestamp.csv"

        val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
        val file = java.io.File(directory, fileName)

        return try {
            FileOutputStream(file).use { out ->
                // Separate into columns
                out.write("sep=,\n".toByteArray())

                // Info
                out.write("Trabalho: $jobName\n".toByteArray())
                out.write("Data de Criação: $displayDate\n".toByteArray())

                // Header
                out.write("ID,Latitude,Longitude,Azimuth\n".toByteArray())

                // Data
                measurements.forEachIndexed { index, measurement ->
                    val row = "${index + 1},${measurement.lat},${measurement.lon},${measurement.azimuth}\n"
                    out.write(row.toByteArray())
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}