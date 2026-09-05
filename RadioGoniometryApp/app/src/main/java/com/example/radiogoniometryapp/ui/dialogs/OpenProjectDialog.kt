package com.example.radiogoniometryapp.ui.dialogs

import android.view.Window
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.example.radiogoniometryapp.R
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SHEET_HALF = 0.52f
private const val SHEET_FULL = 1.00f
private const val DRAG_THRESHOLD = 120f
private val DialogScrim = Color.Black.copy(alpha = 0.4f)

private enum class SheetDragMode { FULL, CLOSE_ONLY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenProjectDialog(
    savedFiles: List<File>,
    activityWindow: Window,
    onDismiss: () -> Unit,
    onProjectSelected: (File) -> Unit,
    onOpenCsv: (File) -> Unit,
    onOpenKmz: (File) -> Unit,
    onShareCsv: (File) -> Unit,
    onShareKmz: (File) -> Unit,
    onRenameClicked: (File, String) -> Unit,
    onDeleteClicked: (File) -> Unit
) {
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var fileToRename by remember { mutableStateOf<File?>(null) }
    var newNameText by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var searchFocus by remember { mutableIntStateOf(0) }
    val surfaceColor = MaterialTheme.colorScheme.surface

    val filteredFiles = remember(savedFiles, searchQuery) {
        if (searchQuery.isBlank()) savedFiles
        else savedFiles.filter {
            it.nameWithoutExtension.contains(searchQuery, ignoreCase = true)
        }
    }

    // Overlay principal
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DialogScrim)
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) }
    )

    // Aba da lista de projetos
    BottomSheet(
        onDismiss = onDismiss,
        dragMode = SheetDragMode.FULL,
        activityWindow = activityWindow,
        navigationBarColor = surfaceColor.toArgb(),
        expandTrigger = searchFocus
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                "Meus Projetos",
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Procurar projeto...", fontSize = 16.sp) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .onFocusChanged { if (it.isFocused) searchFocus++ },
                shape = MaterialTheme.shapes.medium
            )

            if (filteredFiles.isEmpty()) {
                Text(
                    if (searchQuery.isBlank()) "Nenhum projeto encontrado."
                    else "Nenhum resultado para \"$searchQuery\".",
                    fontSize = 16.sp,
                    color = Color.DarkGray,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(filteredFiles) { file ->
                    val rawName = file.nameWithoutExtension
                    val cleanName = remember(rawName) { extractCleanName(rawName) }
                    val formattedDate = remember(file) { extractAndFormatDate(file) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProjectSelected(file) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = cleanName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formattedDate,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF555555)
                            )
                        }
                        IconButton(
                            onClick = { selectedFile = file },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.project_options_icon),
                                contentDescription = "Options",
                                tint = Color.DarkGray,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFFDDDDDD), thickness = 1.dp)
                }
            }
        }
    }

    // Aba de opções de projeto
    selectedFile?.let { file ->
        val rawName = file.nameWithoutExtension
        val cleanName = remember(rawName) { extractCleanName(rawName) }
        val formattedDate = remember(file) { extractAndFormatDate(file) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DialogScrim)
                .pointerInput(Unit) { detectTapGestures(onTap = { selectedFile = null }) }
        )

        BottomSheet(
            onDismiss = { selectedFile = null },
            dragMode = SheetDragMode.CLOSE_ONLY,
            activityWindow = activityWindow,
            navigationBarColor = surfaceColor.toArgb()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = cleanName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDate,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.DarkGray,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = file.nameWithoutExtension,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .padding(top = 2.dp, bottom = 8.dp)
                )

                HorizontalDivider(
                    color = Color(0xFFDDDDDD),
                    thickness = 1.dp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )

                SheetAction(
                    icon = R.drawable.open_project_unfilled,
                    label = "Abrir Projeto"
                ) { selectedFile = null; onProjectSelected(file) }

                SheetAction(
                    icon = R.drawable.rename_project_icon,
                    label = "Renomear Projeto"
                ) {
                    newNameText = cleanName
                    fileToRename = file
                    selectedFile = null
                }

                HorizontalDivider(
                    color = Color(0xFFDDDDDD),
                    thickness = 1.dp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )

                SheetAction(
                    icon = R.drawable.open_file_icon,
                    label = "Abrir CSV"
                ) { onOpenCsv(file) }

                SheetAction(
                    icon = R.drawable.open_file_icon,
                    label = "Abrir KMZ"
                ) { onOpenKmz(file) }

                HorizontalDivider(
                    color = Color(0xFFDDDDDD),
                    thickness = 1.dp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )

                SheetAction(
                    icon = R.drawable.share_file_icon,
                    label = "Partilhar CSV"
                ) { onShareCsv(file) }

                SheetAction(
                    icon = R.drawable.share_file_icon,
                    label = "Partilhar KMZ"
                ) { onShareKmz(file) }

                HorizontalDivider(
                    color = Color(0xFFDDDDDD),
                    thickness = 1.dp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )

                SheetAction(
                    icon = R.drawable.delete_project_icon,
                    label = "Apagar Projeto",
                    tint = Color.Red,
                ) { selectedFile = null; onDeleteClicked(file) }
            }
        }
    }

    fileToRename?.let { file ->
        var showError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { fileToRename = null },
            title = {
                Text("Renomear Projeto", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            },
            text = {
                Column {
                    Text(
                        "Insira um novo nome para este projeto.",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newNameText,
                        onValueChange = {
                            newNameText = it
                            if (it.isNotBlank()) showError = false
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                        label = {
                            Text(
                                if (showError) "Nome necessário" else "Novo nome do projeto",
                                color = if (showError) Color.Red else Color.Unspecified
                            )
                        },
                        isError = showError,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        supportingText = if (showError) {
                            {
                                Text(
                                    "Insira um nome antes de guardar o projeto.",
                                    color = Color.Red,
                                    fontSize = 14.sp
                                )
                            }
                        } else null
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newNameText.isBlank()) {
                        showError = true
                    } else {
                        onRenameClicked(file, newNameText.trim())
                        fileToRename = null
                    }
                }) {
                    Text("Renomear", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToRename = null }) {
                    Text("Cancelar", color = Color.Black, fontSize = 16.sp)
                }
            }
        )
    }
}

private fun extractCleanName(rawName: String): String {
    val regex = """_\d{8}_\d{4}$""".toRegex()
    return rawName.replace(regex, "")
}

private fun extractAndFormatDate(file: File): String {
    val rawName = file.nameWithoutExtension
    val regex = """_(\d{8}_\d{4})$""".toRegex()
    val matchResult = regex.find(rawName)

    return if (matchResult != null) {
        val dateString = matchResult.groupValues[1]
        try {
            val inputFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            date?.let { outputFormat.format(it) } ?: dateString
        } catch (e: Exception) {
            fallbackFileDate(file)
        }
    } else {
        fallbackFileDate(file)
    }
}

private fun fallbackFileDate(file: File): String {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault())
    return dateFormat.format(Date(file.lastModified()))
}

@Composable
private fun SystemBarsEffect(
    window: Window,
    navigationBarColor: Int,
    statusBarColor: Int,
    lightNavigationIcons: Boolean = true,
    lightStatusIcons: Boolean = true
) {
    DisposableEffect(navigationBarColor, statusBarColor) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val previousNavigationColor = window.navigationBarColor
        val previousStatusColor = window.statusBarColor
        val previousLightNavigation = controller.isAppearanceLightNavigationBars
        val previousLightStatus = controller.isAppearanceLightStatusBars

        window.navigationBarColor = navigationBarColor
        window.statusBarColor = statusBarColor
        controller.isAppearanceLightNavigationBars = lightNavigationIcons
        controller.isAppearanceLightStatusBars = lightStatusIcons

        onDispose {
            window.navigationBarColor = previousNavigationColor
            window.statusBarColor = previousStatusColor
            controller.isAppearanceLightNavigationBars = previousLightNavigation
            controller.isAppearanceLightStatusBars = previousLightStatus
        }
    }
}

@Composable
private fun BottomSheet(
    onDismiss: () -> Unit,
    dragMode: SheetDragMode = SheetDragMode.FULL,
    activityWindow: Window? = null,
    navigationBarColor: Int = android.graphics.Color.WHITE,
    expandTrigger: Int = 0,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val wrapContent = dragMode == SheetDragMode.CLOSE_ONLY

    val fractionAnim = remember { Animatable(0f) }
    val fraction by fractionAnim.asState()

    val translateAnim = remember { Animatable(1f) }
    val translateY by translateAnim.asState()

    var dragAccum by remember { mutableFloatStateOf(0f) }
    var screenHeightPx by remember { mutableFloatStateOf(0f) }
    var barsReady by remember { mutableStateOf(false) }

    val statusBarHeightPx = with(density) { WindowInsets.statusBars.getTop(this).toFloat() }

    val maxFraction by remember {
        derivedStateOf {
            if (screenHeightPx > 0f) {
                (screenHeightPx - statusBarHeightPx) / screenHeightPx
            } else {
                SHEET_FULL
            }
        }
    }

    val sheetHeightDp by remember {
        derivedStateOf {
            if (wrapContent || screenHeightPx == 0f) {
                null
            } else with(density) {
                (screenHeightPx * fraction).coerceAtLeast(0f).toDp()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (screenHeightPx == 0f) {
                    screenHeightPx = coords.size.height.toFloat()
                    scope.launch {
                        if (wrapContent) {
                            translateAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 260)
                            )
                        } else {
                            fractionAnim.animateTo(
                                targetValue = SHEET_HALF,
                                animationSpec = tween(durationMillis = 300)
                            )
                        }
                        barsReady = true
                    }
                }
            }
    ) {
        if (screenHeightPx == 0f) return@Box

        if (barsReady && activityWindow != null) {
            SystemBarsEffect(
                window = activityWindow,
                navigationBarColor = navigationBarColor,
                statusBarColor = Color.Transparent.toArgb(),
                lightNavigationIcons = true,
                lightStatusIcons = false
            )
        }

        // A aba propriamente dita
        val sheetModifier = when {
            wrapContent -> Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .align(Alignment.BottomCenter)
                .graphicsLayer { translationY = size.height * translateY }

            sheetHeightDp == null -> Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .align(Alignment.BottomCenter)

            else -> Modifier
                .fillMaxWidth()
                .height(sheetHeightDp!!)
                .align(Alignment.BottomCenter)
        }

        Column(
            modifier = sheetModifier
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .pointerInput(Unit) {}
        ) {
            // ---- Handle — única zona de drag ----
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .pointerInput(screenHeightPx) {
                        detectDragGestures(
                            onDragEnd = {
                                when (dragMode) {
                                    SheetDragMode.FULL -> {
                                        val target = when {
                                            dragAccum < -DRAG_THRESHOLD -> maxFraction
                                            dragAccum > DRAG_THRESHOLD && fraction <= SHEET_HALF + 0.02f -> {
                                                scope.launch {
                                                    fractionAnim.animateTo(0f, tween(220))
                                                    onDismiss()
                                                }
                                                dragAccum = 0f
                                                return@detectDragGestures
                                            }

                                            dragAccum > DRAG_THRESHOLD -> SHEET_HALF
                                            else -> fraction
                                        }
                                        scope.launch {
                                            fractionAnim.animateTo(
                                                target,
                                                spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    }

                                    SheetDragMode.CLOSE_ONLY -> {
                                        if (dragAccum > DRAG_THRESHOLD) {
                                            scope.launch {
                                                translateAnim.animateTo(1f, tween(220))
                                                onDismiss()
                                            }
                                            dragAccum = 0f
                                            return@detectDragGestures
                                        }
                                    }
                                }
                                dragAccum = 0f
                            },
                            onDragCancel = { dragAccum = 0f }
                        ) { change, dragAmount ->
                            change.consume()
                            dragAccum += dragAmount.y
                            if (dragMode == SheetDragMode.FULL && screenHeightPx > 0f) {
                                val delta = dragAmount.y / screenHeightPx
                                val next = (fraction - delta).coerceIn(0.05f, maxFraction)
                                scope.launch { fractionAnim.snapTo(next) }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.Gray.copy(alpha = 0.4f))
                )
            }

            // ---- Conteúdo com scroll próprio ----
            Box(modifier = Modifier.weight(1f, fill = !wrapContent)) { content() }
        }

        LaunchedEffect(expandTrigger) {
            if (expandTrigger > 0 && screenHeightPx > 0f && fraction < maxFraction - 0.01f) {
                fractionAnim.animateTo(
                    maxFraction,
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }
}

@Composable
private fun SheetAction(
    icon: Int,
    label: String,
    tint: Color = Color.Black,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = tint)
    }
}