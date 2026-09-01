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
import kotlin.text.Charsets.UTF_8

object CSVManager {
    private enum class Section { NONE, MEASUREMENTS_NEW, MEASUREMENTS_OLD, INTERSECTIONS, ZONE }

    private fun formatCoordinate(value: Double): String {
        val str = String.format(Locale.US, "%.6f", value)
        return if (str.length > 8) {
            str.substring(0, 8)
        } else {
            str
        }
    }

    fun exportCSV(
        file: File,
        jobName: String,
        measurements: List<Measurement>,
        isNewProject: Boolean = false
    ): String? {
        val displayDate =
            SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US).format(Date())
        val dateFormat = SimpleDateFormat("dd-MM-yy", Locale.US)
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

        val creationDate = try {
            file.bufferedReader(UTF_16LE).use { reader ->
                reader.lineSequence()
                    .map { it.trimStart('\uFEFF') }
                    .firstOrNull { it.startsWith("Data de Criação:") }
                    ?.removePrefix("Data de Criação:")
                    ?.trim()
            }
        } catch (e: Exception) {
            null
        } ?: displayDate

        return try {
            val BOM = "\uFEFF"

            FileOutputStream(file).use { out ->
                OutputStreamWriter(out, UTF_16LE).use { writer ->
                    writer.write(BOM)
                    writer.write("sep=;\r\n")
                    writer.write("Projeto: $jobName\r\n")
                    writer.write("Data de Criação: $creationDate\r\n")
                    if (!isNewProject) {
                        writer.write("Última Edição: $displayDate\r\n")
                    }
                    writer.write("\r\n")

                    // Block 1 - Measurements
                    writer.write("LOBs\r\n")
                    writer.write("ID;Latitude;Longitude;Azimute;Data;Hora\r\n")
                    measurements.forEachIndexed { index, m ->
                        val validTimestamp =
                            if (m.timestamp <= 0L) System.currentTimeMillis() else m.timestamp
                        val date = dateFormat.format(Date(validTimestamp))
                        val time = timeFormat.format(Date(validTimestamp))
                        val latStr = formatCoordinate(m.lat)
                        val lonStr = formatCoordinate(m.lon)
                        writer.write("${index + 1};$latStr;$lonStr;${m.azimuth};=\"$date\";$time\r\n")
                    }
                    writer.write("\r\n")

                    // Block 2 - Intersections
                    val result = Triangulation.calculateAllIntersections(measurements)

                    writer.write("Interseções\r\n")
                    writer.write("ID;Inters.;Data;Hora\r\n")
                    result.intersections.forEachIndexed { index, intersection ->
                        val validTimestamp =
                            if (intersection.timestamp <= 0L) System.currentTimeMillis() else intersection.timestamp
                        val date = dateFormat.format(Date(validTimestamp))
                        val time = timeFormat.format(Date(validTimestamp))
                        val label = intersection.label
                            .replace("LOB ", "L")
                            .replace(" x ", "x")
                        writer.write("${index + 1};$label;=\"$date\";$time\r\n")
                    }
                    writer.write("\r\n")

                    // Block 3 - Estimated Target Position
                    writer.write("Posição Estimada do Emissor\r\n")
                    writer.write("Latitude;Longitude;Confiança\r\n")
                    result.estimatedCenter?.let { center ->
                        val confidenceStr =
                            String.format(Locale.getDefault(), "%.1f%%", result.confidence)
                                .replace(".", ",")
                        val centerLatStr = formatCoordinate(center.latitude)
                        val centerLonStr = formatCoordinate(center.longitude)
                        writer.write("$centerLatStr;$centerLonStr;$confidenceStr\r\n")
                    }

                    writer.flush()
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun importCSV(file: File): SavedProject {
        var jobName = ""
        val importedList = mutableListOf<Measurement>()

        val dateFormatNew = SimpleDateFormat("dd-MM-yy HH:mm:ss", Locale.US)
        val dateFormatOld = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US)
        var section = Section.NONE

        try {
            file.inputStream().bufferedReader(UTF_16LE).use { reader ->
                reader.forEachLine { rawLine ->
                    val line = rawLine
                        .trimStart('\uFEFF')
                        .replace("=\"", "")
                        .replace("\"", "")
                        .trim()

                    when {
                        line.isBlank() -> {}

                        line.startsWith("Projeto:") -> {
                            jobName = line.removePrefix("Projeto:").trim()
                        }

                        line.startsWith("sep=") || line.startsWith("Data de Criação") -> {}

                        line == "LOBs" -> section = Section.MEASUREMENTS_NEW
                        line == "Interseções" -> section = Section.INTERSECTIONS
                        line == "Posição Estimada do Emissor" -> section = Section.ZONE

                        line.startsWith("Última Edição") -> {}
                        line.startsWith("ID;Latitude") -> {}
                        line.startsWith("ID;Inters.") -> {}
                        line.startsWith("Latitude;Longitude;Confiança") -> {}

                        line.startsWith("ID;Timestamp;Latitude") -> section =
                            Section.MEASUREMENTS_NEW

                        line.startsWith("ID;Latitude") -> section = Section.MEASUREMENTS_OLD

                        section == Section.MEASUREMENTS_NEW -> {
                            val parts = line.split(";")

                            if (parts.size >= 6) {
                                val dateStr = "${parts[4]} ${parts[5]}"
                                val timestamp = try {
                                    dateFormatNew.parse(dateStr)?.time
                                } catch (e: Exception) {
                                    try {
                                        dateFormatOld.parse(dateStr)?.time
                                    } catch (e2: Exception) {
                                        null
                                    }
                                } ?: (System.currentTimeMillis() + importedList.size)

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
                                            timestamp = timestamp
                                        )
                                    )
                                }
                            }
                        }

                        else -> {}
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

            val kmzFile = File(file.absolutePath.replace(".csv", ".kmz"))
            if (kmzFile.exists()) kmzFile.delete()

            csvDeleted
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}