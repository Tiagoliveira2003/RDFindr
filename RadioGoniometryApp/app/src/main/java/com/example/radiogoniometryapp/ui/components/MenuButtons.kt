package com.example.radiogoniometryapp.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.radiogoniometryapp.R

private const val ANIM_DURATION = 150

@Composable
fun MenuButtons(
    isMenuExpanded: Boolean,
    currentProjectFileExists: Boolean,
    canUndo: Boolean,
    onToggleMenu: () -> Unit,
    onUndo: () -> Unit,
    onTest: () -> Unit,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    onClear: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 20.dp, bottom = 48.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedVisibility(
                visible = isMenuExpanded,
                enter = fadeIn(
                    animationSpec = tween(durationMillis = ANIM_DURATION)
                ) + slideInVertically(
                    animationSpec = tween(durationMillis = ANIM_DURATION, easing = FastOutSlowInEasing),
                    initialOffsetY = { fullHeight -> fullHeight / 2 } // Efeito de emergir suavemente
                ) + expandVertically(
                    animationSpec = tween(durationMillis = ANIM_DURATION, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Bottom
                ),
                exit = fadeOut(
                    animationSpec = tween(durationMillis = ANIM_DURATION)
                ) + slideOutVertically(
                    animationSpec = tween(durationMillis = ANIM_DURATION, easing = FastOutSlowInEasing),
                    targetOffsetY = { fullHeight -> fullHeight / 2 }
                ) + shrinkVertically(
                    animationSpec = tween(durationMillis = ANIM_DURATION, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Bottom
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.clipToBounds()
                ) {
                    MenuButton(
                        onClick = onTest,
                        color = Color.Magenta,
                        label = "T",
                        description = "Test"
                    )

                    if (canUndo) {
                        MenuButton(
                            onClick = onUndo,
                            color = Color(0xFF546E7A),
                            icon = R.drawable.undo_icon,
                            description = "Undo"
                        )
                    }

                    MenuButton(
                        onClick = onClear,
                        color = Color(0xFFE65100),
                        icon = R.drawable.clear_project_icon,
                        description = "Clear All"
                    )

                    MenuButton(
                        onClick = onClose,
                        color = Color(0xFF37474F),
                        icon = R.drawable.close_project_icon,
                        description = "Close Project"
                    )

                    MenuButton(
                        onClick = onSave,
                        color = Color(0xFF2E7D32),
                        icon = if (currentProjectFileExists) R.drawable.save_icon else R.drawable.save_as_icon,
                        description = "Save/Export"
                    )

                    MenuButton(
                        onClick = onOpen,
                        color = Color(0xFF1565C0),
                        icon = R.drawable.folder_icon,
                        description = "Open Project"
                    )
                }
            }

            FloatingActionButton(
                onClick = onToggleMenu,
                modifier = Modifier.size(60.dp),
                shape = RoundedCornerShape(12.dp),
                containerColor = if (isMenuExpanded) Color(0xFF3F3F3F) else Color(0xFF616161),
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isMenuExpanded) R.drawable.close_icon else R.drawable.menu_icon
                    ),
                    contentDescription = "Menu",
                    modifier = Modifier.size(28.dp)
                )
            }

            /*AnimatedVisibility(
                visible = isMenuExpanded,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // "Open" button
                    Button(
                        onClick = onOpen,
                        modifier = Modifier
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .size(40.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD53B)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.folder_icon),
                            contentDescription = "Open Project",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // "Save/Export" button
                    Button(
                        onClick = onSave,
                        modifier = Modifier
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .size(40.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(Color(0xFF7ED76D)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (currentProjectFileExists)
                                    R.drawable.save_icon
                                else
                                    R.drawable.save_as_icon
                            ),
                            contentDescription = "Save/Export",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Close project button
                    Button(
                        onClick = onClose,
                        modifier = Modifier
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .size(40.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF313969)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.close_project_icon),
                            contentDescription = "Close Project",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleMenu,
                    modifier = Modifier
                        .shadow(elevation = 4.dp, shape = CircleShape)
                        .size(60.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0C0C0)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isMenuExpanded)
                                R.drawable.close_icon
                            else
                                R.drawable.menu_icon
                        ),
                        contentDescription = "Menu Toggle",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                AnimatedVisibility(visible = isMenuExpanded, enter = fadeIn(), exit = fadeOut()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // "Undo" Button
                        if (canUndo) {
                            Button(
                                onClick = onUndo,
                                modifier = Modifier
                                    .shadow(elevation = 4.dp, shape = CircleShape)
                                    .size(40.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.undo_icon),
                                    contentDescription = "Undo",
                                    tint = Color.White,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                        }

                        // "Clear" button
                        Button(
                            onClick = onClear,
                            modifier = Modifier
                                .shadow(elevation = 4.dp, shape = CircleShape)
                                .size(40.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(
                                    0xFFFF6C6C
                                )
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.clear_project_icon),
                                contentDescription = "Clear All",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Test Button
                        Button(
                            onClick = onTest,
                            modifier = Modifier
                                .shadow(elevation = 4.dp, shape = CircleShape)
                                .size(40.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Magenta),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = "T",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }

            /*if (isMenuExpanded) {
                // "Undo" Button
                if (canUndo) {
                    Button(
                        onClick = onUndo,
                        modifier = Modifier
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .size(40.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.undo_icon),
                            contentDescription = "Undo",
                            tint = Color.White,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }

                // Test Button
                Button(
                    onClick = onTest,
                    modifier = Modifier
                        .shadow(elevation = 4.dp, shape = CircleShape)
                        .size(40.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Magenta),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "T",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                // "Open" button
                Button(
                    onClick = onOpen,
                    modifier = Modifier
                        .shadow(elevation = 4.dp, shape = CircleShape)
                        .size(40.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD53B)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.folder_icon),
                        contentDescription = "Open Project",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // "Save/Export" button
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .shadow(elevation = 4.dp, shape = CircleShape)
                        .size(40.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(Color(0xFF7ED76D)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (currentProjectFileExists)
                                R.drawable.save_icon
                            else
                                R.drawable.save_as_icon
                        ),
                        contentDescription = "Save/Export",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Close project button
                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .shadow(elevation = 4.dp, shape = CircleShape)
                        .size(40.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF313969)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.close_project_icon),
                        contentDescription = "Close Project",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // "Clear" button
                Button(
                    onClick = onClear,
                    modifier = Modifier
                        .shadow(elevation = 4.dp, shape = CircleShape)
                        .size(40.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(
                            0xFFFF6C6C
                        )
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.clear_project_icon),
                        contentDescription = "Clear All",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Menu button
            Button(
                onClick = onToggleMenu,
                modifier = Modifier
                    .shadow(elevation = 4.dp, shape = CircleShape)
                    .size(60.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0C0C0)),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isMenuExpanded)
                            R.drawable.close_icon
                        else
                            R.drawable.menu_icon
                    ),
                    contentDescription = "Menu Toggle",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }*/*/
        }
    }
}

@Composable
private fun MenuButton(
    onClick: () -> Unit,
    color: Color,
    icon: Int? = null,
    label: String? = null,
    description: String
) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        contentPadding = PaddingValues(0.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = description,
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        } else if (label != null) {
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}