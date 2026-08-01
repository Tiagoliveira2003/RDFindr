package com.example.radiogoniometryapp.utils

import android.content.Context
import android.os.Environment
import com.example.radiogoniometryapp.model.Measurement
import com.example.radiogoniometryapp.model.SavedProject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.text.Charsets.UTF_16LE

object CSVManager {
    private enum class Section { NONE, MEASUREMENTS_NEW, MEASUREMENTS_OLD, INTERSECTIONS, ZONE }

    fun exportCSV(file: File, jobName: String, measurements: List<Measurement>): String? {
        val displayDate =
            SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())

        return try {
            FileOutputStream(file).use { out ->
                OutputStreamWriter(out, UTF_16LE).use { writer ->
                    writer.write("sep=;\n")
                    writer.write("Trabalho: $jobName\n")
                    writer.write("Data de Criação: $displayDate\n")

                    // Block 1 - Measurements
                    writer.write("ID;Timestamp;Latitude;Longitude;Azimute\n")

                    measurements.forEachIndexed { index, m ->
                        val ts = dateFormat.format(Date(m.timestamp))
                        writer.write("${index + 1};$ts;${m.lat};${m.lon};${m.azimuth}\n")
                    }
                    writer.write("\n")

                    // Block 2 - Intersections
                    val result = Triangulation.calculateAllIntersections(measurements)

                    writer.write("ID;Intersection;Timestamp\n")

                    result.intersections.forEachIndexed { index, intersection ->
                        val ts = dateFormat.format(Date(intersection.timestamp))
                        writer.write("Intersection ${index + 1};${intersection.label};$ts\n")
                    }
                    writer.write("\n")

                    // Block 3 - Estimated Target Position
                    writer.write("Posição Estimada do Emissor\n")
                    writer.write("Latitude;Longitude;Confidence\n")

                    result.estimatedCenter?.let { center ->
                        val confidenceStr =
                            String.format(Locale.getDefault(), "%.1f%%", result.confidence)
                                .replace(".", ",")
                        writer.write("${center.latitude};${center.longitude};$confidenceStr\n")
                    }
                }
                file.absolutePath
            }

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun importCSV(file: File): SavedProject {
        var jobName = ""
        val importedList = mutableListOf<Measurement>()
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        var section = Section.NONE

        try {
            file.inputStream().bufferedReader(charset("UTF_16LE")).use { reader ->
                reader.forEachLine { rawLine ->
                    val line = rawLine.trim()
                    when {
                        line.isBlank() -> {}

                        line.startsWith("Trabalho:") -> {
                            jobName = line.removePrefix("Trabalho:").trim()
                        }

                        line.startsWith("sep=") || line.startsWith("Data de Criação") -> {}

                        line.startsWith("ID;Timestamp;Latitude") -> section =
                            Section.MEASUREMENTS_NEW

                        line.startsWith("ID;Timestamp;Latitude;Azimute") -> section =
                            Section.MEASUREMENTS_OLD

                        line.startsWith("ID;Latitude") -> section = Section.INTERSECTIONS
                        line.startsWith("Posição Estimada do Emissor") -> section = Section.ZONE

                        section == Section.MEASUREMENTS_NEW -> {
                            val parts = line.split(";")

                            if (parts.size >= 5) {
                                val timestamp = try {
                                    dateFormat.parse(parts[1])?.time
                                } catch (e: Exception) {
                                    null
                                } ?: 0L

                                val lat = parts[2].toDoubleOrNull()
                                val lon = parts[3].toDoubleOrNull()
                                val az = parts[4].toFloatOrNull()

                                if (lat != null && lon != null && az != null) {
                                    importedList.add(
                                        Measurement(
                                            lat = lat,
                                            lon = lon,
                                            azimuth = az,
                                            colorIndex = importedList.size % 6,
                                            timestamp = timestamp
                                        )
                                    )
                                }
                            }
                        }

                        section == Section.MEASUREMENTS_OLD -> {
                            val parts = line.split(";")

                            if (parts.size >= 4) {
                                val lat = parts[1].toDoubleOrNull()
                                val lon = parts[2].toDoubleOrNull()
                                val az = parts[3].toFloatOrNull()

                                if (lat != null && lon != null && az != null) {
                                    importedList.add(
                                        Measurement(
                                            lat = lat,
                                            lon = lon,
                                            azimuth = az,
                                            colorIndex = importedList.size % 6,
                                            timestamp = 0L
                                        )
                                    )
                                }
                            }
                        }

                        else -> {}

                        /*if (parts.size >= 4) {
                            val lat = parts[1].toDoubleOrNull()
                            val lon = parts[2].toDoubleOrNull()
                            val az = parts[3].toFloatOrNull()

                            val colorIndex = if (parts.size >= 5) {
                                parts[4].trim().toIntOrNull() ?: (importedList.size % 6)
                            } else {
                                importedList.size % 6
                            }

                            if (lat != null && lon != null && az != null) {
                                importedList.add(
                                    Measurement(
                                        lat = lat,
                                        lon = lon,
                                        azimuth = az,
                                        colorIndex = colorIndex
                                    )
                                )
                            }
                        }*/
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return SavedProject(jobName = jobName, measurements = importedList)
    }

    fun listSavedProjects(context: Context): List<File> {
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
        // Lists only ".csv" files
        return directory
            ?.listFiles { file -> file.extension == "csv" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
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