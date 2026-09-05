package com.example.radiogoniometryapp.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WelcomeDialog(onNewProject: () -> Unit, onResumeProject: () -> Unit) {
    AlertDialog(
        onDismissRequest = { },
        title = {
            Text("Radiogoniometry App", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Text(
                "Começar novo projeto ou retomar projeto existente?",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNewProject,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF13254D))
                ) {
                    Text("Novo Projeto", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onResumeProject,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Retomar Projeto", fontSize = 16.sp)
                }
            }
        }
    )
}