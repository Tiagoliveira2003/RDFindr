package com.example.radiogoniometryapp.ui.dialogs

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun DeleteProjectDialog(project: File, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val cleanName = project.nameWithoutExtension
        .replace("""_\d{8}_\d{4}$""".toRegex(), "")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Eliminar Projeto?", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Text(
                "\"$cleanName\" será eliminado permanentemente.\nEsta ação não pode ser revertida.",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Eliminar", color = Color.Red, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Black, fontSize = 16.sp)
            }
        }
    )
}