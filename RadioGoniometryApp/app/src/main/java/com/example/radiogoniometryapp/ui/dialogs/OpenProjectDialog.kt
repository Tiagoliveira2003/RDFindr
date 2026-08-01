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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
    onShareCsv: (File) -> Unit,
    onShareKmz: (File) -> Unit,
    onDeleteClicked: (File) -> Unit
) {
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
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
        navigationBarColor = surfaceColor.toArgb()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                "My Projects",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search project...", fontSize = 14.sp) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = MaterialTheme.shapes.medium
            )

            if (filteredFiles.isEmpty()) {
                Text(
                    if (searchQuery.isBlank()) "No project found."
                    else "No result for \"$searchQuery\".",
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(filteredFiles) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onProjectSelected(file) }
                                .padding(vertical = 14.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                file.nameWithoutExtension,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                            Text(
                                dateFormat.format(Date(file.lastModified())),
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        IconButton(onClick = { selectedFile = file }) {
                            Icon(
                                painter = painterResource(R.drawable.project_options_icon),
                                contentDescription = "Options",
                                tint = Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 0.5.dp)
                }
            }
        }
    }

    /*val blockBottomSheetScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                return if (available.y < 0) {
                    Offset.Zero
                } else {
                    Offset.Zero
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        windowInsets = WindowInsets.statusBars,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "Meus Projetos",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Pesquisar projetos...", fontSize = 14.sp) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = MaterialTheme.shapes.medium
            )

            if (filteredFiles.isEmpty()) {
                Text(
                    if (searchQuery.isBlank()) "Nenhum projeto encontrado."
                    else "Nenhum resultado para \"$searchQuery\".",
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .nestedScroll(rememberNestedScrollInteropConnection())
            ) {
                items(filteredFiles) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onProjectSelected(file) }
                                .padding(vertical = 14.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                file.nameWithoutExtension,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                            Text(
                                dateFormat.format(Date(file.lastModified())),
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }

                        IconButton(onClick = { selectedFile = file }) {
                            Icon(
                                painter = painterResource(R.drawable.menu_icon),
                                contentDescription = "Opções",
                                tint = Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 0.5.dp)
                }
            }
        }
    }*/

    // Aba de opções de projeto
    selectedFile?.let { file ->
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
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    file.nameWithoutExtension,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                HorizontalDivider(
                    color = Color(0xFFEEEEEE),
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                SheetAction(
                    icon = R.drawable.open_project_unfilled,
                    label = "Open Project",
                ) { selectedFile = null; onProjectSelected(file) }

                SheetAction(
                    icon = R.drawable.save_export_icon,
                    label = "Open CSV",
                ) { selectedFile = null; onShareCsv(file) }

                SheetAction(
                    icon = R.drawable.save_export_icon,
                    label = "Open XML",
                ) { selectedFile = null; onShareKmz(file) }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    color = Color(0xFFEEEEEE)
                )

                SheetAction(
                    icon = R.drawable.delete_project_icon,
                    label = "Delete Project",
                    tint = Color.Red,
                ) { selectedFile = null; onDeleteClicked(file) }
            }
        }
    }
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
    val navigationBarHeightPx =
        with(density) { WindowInsets.navigationBars.getBottom(this).toFloat() }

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
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(label, fontSize = 16.sp, color = tint)
    }
}