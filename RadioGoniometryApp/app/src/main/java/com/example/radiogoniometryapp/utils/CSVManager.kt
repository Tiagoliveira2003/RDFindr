package com.example.radiogoniometryapp.utils

import android.content.Context
import android.os.Environment
import com.example.radiogoniometryapp.model.Measurement
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.text.Charsets.UTF_16LE
import kotlin.text.Charsets.UTF_8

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
                //out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))

                // Separate into columns
                /*out.write("sep=;\n".toByteArray(UTF_8))

                // Info
                out.write("Trabalho: $jobName\n".toByteArray(UTF_8))
                out.write("Data de Criação: $displayDate\n".toByteArray(UTF_8))

                // Header
                out.write("ID;Latitude;Longitude;Azimuth\n".toByteArray(UTF_8))

                // Data
                measurements.forEachIndexed { index, measurement ->
                    val row = "${index + 1};${measurement.lat};${measurement.lon};${measurement.azimuth}\n"
                    out.write(row.toByteArray(UTF_8))
                }*/

                OutputStreamWriter(out, UTF_16LE).use { writer ->
                    writer.write("sep=;\n")
                    writer.write("Trabalho: $jobName\n")
                    writer.write("Data de Criação: $displayDate\n")
                    writer.write("ID;Latitude;Longitude;Azimute\n")

                    measurements.forEachIndexed { index, measurement ->
                        writer.write("${index + 1};${measurement.lat};${measurement.lon};${measurement.azimuth}\n")
                    }
                }
                file.absolutePath
            }

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun importCSV(file: File): List<Measurement> {
        val importedList = mutableListOf<Measurement>()
        try {
            file.inputStream().bufferedReader(charset("UTF_16LE")).use { reader ->
                reader.forEachLine { line ->
                    if (!line.startsWith("sep=") &&
                        !line.startsWith("Trabalho:") &&
                        !line.startsWith("Data") &&
                        !line.startsWith("ID") &&
                        line.isNotBlank()) {

                        val parts = line.split(";")
                        if (parts.size >= 4) {
                            val lat = parts[1].toDoubleOrNull()
                            val lon = parts[2].toDoubleOrNull()
                            val az = parts[3].toFloatOrNull()

                            if (lat != null && lon != null && az != null) {
                                importedList.add(Measurement(lat, lon, az))
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return importedList
    }

    fun listSavedProjects(context: Context): List<File> {
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
        // Lists only ".csv" files
        return directory?.listFiles { file -> file.extension == "csv" }?.toList() ?: emptyList()
    }

    fun deleteProject(file: File): Boolean {
        return try {
            val csvDeleted = file.delete()

            val kmlFile = File(file.absolutePath.replace(".csv", ".kml"))
            if (kmlFile.exists()) kmlFile.delete()

            csvDeleted
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}