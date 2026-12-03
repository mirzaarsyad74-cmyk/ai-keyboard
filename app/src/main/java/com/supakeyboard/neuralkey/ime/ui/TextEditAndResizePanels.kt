package com.supakeyboard.neuralkey.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supakeyboard.neuralkey.ime.keyboard.KeyboardGridView
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardMode
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.mvi.TextEditCommand
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme
import kotlin.math.roundToInt

/**
 * Live Gboard-style visual resize frame.
 * Drag the top handle up/down or pick a preset to adjust keyboard height smoothly in real time.
 */
@Composable
fun KeyboardResizePanel(
    uiState: KeyboardUiState,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val onAccent = if (theme.accentPrimary.luminance() > 0.45f) Color(0xFF101318) else Color.White
    var dragScale by remember(uiState.keyboardHeightScale) { mutableFloatStateOf(uiState.keyboardHeightScale) }
    val latestScale by rememberUpdatedState(dragScale)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, theme.accentPrimary, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(theme.backgroundBrush)
    ) {
        // Top draggable resize handle bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(theme.accentPrimary.copy(alpha = 0.14f))
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val deltaScale = -dragAmount / 360f
                            dragScale = (dragScale + deltaScale).coerceIn(0.75f, 1.50f)
                            onIntent(KeyboardIntent.UpdateHeightScale(dragScale))
                        },
                        onDragEnd = {
                            onIntent(KeyboardIntent.UpdateHeightScale(latestScale))
                        }
                    )
                }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Drag to resize",
                    tint = theme.accentPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Height ${(dragScale * 100).roundToInt()}%",
                    color = theme.keyTextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.keyFunctionalBgColor)
                        .clickable {
                            dragScale = (dragScale - 0.05f).coerceIn(0.75f, 1.50f)
                            onIntent(KeyboardIntent.UpdateHeightScale(dragScale))
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text("-5%", color = theme.keyFunctionalTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.keyFunctionalBgColor)
                        .clickable {
                            dragScale = (dragScale + 0.05f).coerceIn(0.75f, 1.50f)
                            onIntent(KeyboardIntent.UpdateHeightScale(dragScale))
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text("+5%", color = theme.keyFunctionalTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.keyFunctionalBgColor)
                        .clickable {
                            dragScale = 1.0f
                            onIntent(KeyboardIntent.ResetKeyboardSize)
                        }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset",
                        tint = theme.keyFunctionalTextColor,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.accentPrimary)
                        .clickable { onIntent(KeyboardIntent.CloseResizeMode) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Done,
                            contentDescription = "Done",
                            tint = onAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text("Done", color = onAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick preset buttons (75% up to 150%)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.commandBarBg)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "75% Short" to 0.75f,
                "100% Normal" to 1.0f,
                "125% Tall" to 1.25f,
                "150% Max" to 1.50f
            ).forEach { (label, scale) ->
                val active = kotlin.math.abs(uiState.keyboardHeightScale - scale) < 0.04f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) theme.accentPrimary else theme.keyBgColor)
                        .clickable {
                            dragScale = scale
                            onIntent(KeyboardIntent.UpdateHeightScale(scale))
                        }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) onAccent else theme.keyTextColor,
                        maxLines = 1
                    )
                }
            }
        }

        // Live preview of the actual key grid underneath
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            KeyboardGridView(
                uiState = uiState,
                theme = theme,
                onIntent = {},
                inputType = uiState.inputType
            )
        }
    }
}

/**
 * Gboard-style Text Editing panel with directional cursor pad, Select toggle, Copy/Cut/Paste, and Line Start/End.
 */
@Composable
fun TextEditPanel(
    mode: KeyboardMode.TextEditMode,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val onAccent = if (theme.accentPrimary.luminance() > 0.45f) Color(0xFF101318) else Color.White

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.previewCardBg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onIntent(KeyboardIntent.CloseTextEditMode) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = theme.keyTextColor
                )
            }
            Text(
                text = "Text Editing",
                color = theme.keyTextColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.accentPrimary)
                    .clickable { onIntent(KeyboardIntent.CloseTextEditMode) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Done", color = onAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left: Select All, Start, End
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditActionTile(
                    label = "Select all",
                    icon = Icons.Rounded.SelectAll,
                    theme = theme,
                    modifier = Modifier.weight(1f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.SELECT_ALL)) }

                EditActionTile(
                    label = "Line start",
                    icon = null,
                    textIcon = "⇤",
                    theme = theme,
                    modifier = Modifier.weight(1f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.LINE_START)) }

                EditActionTile(
                    label = "Line end",
                    icon = null,
                    textIcon = "⇥",
                    theme = theme,
                    modifier = Modifier.weight(1f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.LINE_END)) }
            }

            // Center: D-Pad + Select Toggle
            Column(
                modifier = Modifier
                    .weight(1.7f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditActionTile(
                    label = null,
                    icon = Icons.Rounded.KeyboardArrowUp,
                    theme = theme,
                    modifier = Modifier.weight(1f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.UP)) }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditActionTile(
                        label = null,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.LEFT)) }

                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (mode.isSelecting) theme.accentPrimary else theme.keyFunctionalBgColor)
                            .clickable { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.TOGGLE_SELECT)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Select",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (mode.isSelecting) onAccent else theme.keyFunctionalTextColor
                        )
                    }

                    EditActionTile(
                        label = null,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        theme = theme,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.RIGHT)) }
                }

                EditActionTile(
                    label = null,
                    icon = Icons.Rounded.KeyboardArrowDown,
                    theme = theme,
                    modifier = Modifier.weight(1f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.DOWN)) }
            }

            // Right: Copy, Cut, Paste, Backspace
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditActionTile(
                    label = "Copy",
                    icon = Icons.Rounded.ContentCopy,
                    theme = theme,
                    modifier = Modifier.weight(1f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.COPY)) }

                EditActionTile(
                    label = "Cut",
                    icon = Icons.Rounded.ContentCut,
                    theme = theme,
                    modifier = Modifier.weight(1f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.CUT)) }

                EditActionTile(
                    label = "Paste",
                    icon = Icons.Rounded.ContentPaste,
                    theme = theme,
                    modifier = Modifier.weight(1f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.PASTE)) }

                EditActionTile(
                    label = null,
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    theme = theme,
                    modifier = Modifier.weight(0.9f)
                ) { onIntent(KeyboardIntent.TextEditAction(TextEditCommand.DELETE)) }
            }
        }
    }
}

@Composable
private fun EditActionTile(
    label: String?,
    icon: ImageVector?,
    theme: KeyboardTheme,
    modifier: Modifier = Modifier,
    textIcon: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(theme.keyBgColor)
            .border(0.75.dp, theme.keyBorderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (label != null && icon != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                Icon(icon, contentDescription = label, tint = theme.keyTextColor, modifier = Modifier.size(16.dp))
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = theme.keyTextColor, maxLines = 1)
            }
        } else if (label != null && textIcon != null) {
            Text("$textIcon $label", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = theme.keyTextColor, maxLines = 1)
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = theme.keyTextColor, modifier = Modifier.size(21.dp))
        } else if (label != null) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = theme.keyTextColor)
        }
    }
}
