package com.example.radiogoniometryapp.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ExportDialog(
    jobName: String,
    onJobNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Novo projeto", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Column {
                Text(
                    "Insira um nome para o projeto.",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = jobName,
                    onValueChange = {
                        onJobNameChange(it)
                        if (it.isNotBlank()) showError = false
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                    label = {
                        Text(
                            if (showError) "Nome necessário" else "Nome do projeto",
                            color = if (showError) Color.Red else Color.Unspecified
                        )
                    },
                    isError = showError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    supportingText = if (showError) {
                        { Text("Insira um nome antes de guardar o projeto.", color = Color.Red, fontSize = 14.sp) }
                    } else null
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (jobName.isBlank()) showError = true else onSave()
            }) {
                Text("Guardar", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Black, fontSize = 16.sp)
            }
        }
    )
}