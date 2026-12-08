package com.supakeyboard.neuralkey.ime.keyboard

import android.view.inputmethod.EditorInfo
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supakeyboard.neuralkey.ime.haptics.HapticManager
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Finger-roll tolerance (dp). A touch that stays within this distance of where it started, or that
 * lands within this margin around a key, is always treated as a tap on the original key.
 */
internal const val KEY_TAP_SLOP_DP = 8f
private const val LONG_PRESS_DELAY_MS = 380L

@Composable
fun RowScope.KeyView(
    key: KeyDefinition,
    isShifted: Boolean,
    isCapsLocked: Boolean,
    hapticEnabled: Boolean,
    hapticIntensity: Int,
    activeModelName: String?,
    imeAction: Int,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    onCharacterKeyBoundsChanged: ((Char, Rect) -> Unit)? = null,
    onGlideUpdate: ((Char, Offset) -> Unit)? = null,
    onGlideFinish: (() -> Unit)? = null,
    onGlideCancel: (() -> Unit)? = null,
    onKeyPopupStateChanged: ((KeyPopupState?) -> Unit)? = null,
    onLongPressDragOffsetChanged: ((Float, Float) -> Unit)? = null,
    selectedLongPressIndex: Int = 0,
    isAiConfigured: Boolean = false,
    showKeyBorders: Boolean = true,
    showKeyPreviewPopup: Boolean = true,
    spacebarLanguageLabel: String = "English",
    keypadStyle: com.supakeyboard.neuralkey.data.preferences.KeypadStyle = com.supakeyboard.neuralkey.data.preferences.KeypadStyle.ROUNDED
) {
    if (key.type == KeyType.SPACER) {
        androidx.compose.foundation.layout.Spacer(
            modifier = Modifier
                .weight(key.weight)
                .fillMaxHeight()
        )
        return
    }

    val view = LocalView.current
    val hapticManager = remember { HapticManager.getInstance(view.context) }
    val scope = rememberCoroutineScope()

    var isPressed by remember { mutableStateOf(false) }
    var backspaceJob by remember { mutableStateOf<Job?>(null) }
    var longPressJob by remember { mutableStateOf<Job?>(null) }
    var keyRootPosition by remember { mutableStateOf(Offset.Zero) }
    var keyBounds by remember { mutableStateOf(Rect.Zero) }

    // Spacebar cursor trackpad drag & backspace swipe-delete accumulator
    var accumulatedDragX by remember { mutableFloatStateOf(0f) }
    val dragStepThresholdPx = with(LocalDensity.current) { 12.dp.toPx() }
    val swipeWordDeleteStepPx = with(LocalDensity.current) { 26.dp.toPx() }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 2500f),
        label = "keyScale"
    )

    val displayText = key.getDisplayText(isShifted, isCapsLocked)
    val isAlphabeticKey = key.type == KeyType.CHARACTER &&
        key.primaryText.length == 1 &&
        key.primaryText[0].isLetter()
    val showPreviewPopup = isPressed && key.type == KeyType.CHARACTER && !key.isFunctional

    val enterTintColor = theme.accentPrimary
    val onAccentColor = if (enterTintColor.luminance() > 0.45f) Color(0xFF101318) else Color.White

    // Gboard-style background colors (supports borderless clean look when showKeyBorders == false)
    val keyBgColor = when {
        key.type == KeyType.SHIFT && (isShifted || isCapsLocked) -> theme.accentPrimary
        key.type == KeyType.ENTER -> enterTintColor
        isPressed -> theme.keyPressedBgColor
        !showKeyBorders && !key.isFunctional && key.type != KeyType.SPACE -> Color.Transparent
        !showKeyBorders && key.type == KeyType.SPACE -> theme.keyBgColor.copy(alpha = 0.65f)
        !showKeyBorders && key.isFunctional -> Color.Transparent
        key.isFunctional -> theme.keyFunctionalBgColor
        else -> theme.keyBgColor
    }

    val contentColor = when {
        key.type == KeyType.SHIFT && (isShifted || isCapsLocked) -> onAccentColor
        key.type == KeyType.ENTER -> onAccentColor
        key.isFunctional -> theme.keyFunctionalTextColor
        else -> theme.keyTextColor
    }

    val latestIntent by rememberUpdatedState(onIntent)
    val latestHaptics by rememberUpdatedState(hapticEnabled)
    val latestIntensity by rememberUpdatedState(hapticIntensity)
    val latestDisplay by rememberUpdatedState(displayText)
    val latestGlideUpdate by rememberUpdatedState(onGlideUpdate)
    val latestGlideFinish by rememberUpdatedState(onGlideFinish)
    val latestGlideCancel by rememberUpdatedState(onGlideCancel)
    val latestPopupChanged by rememberUpdatedState(onKeyPopupStateChanged)
    val latestLongPressDrag by rememberUpdatedState(onLongPressDragOffsetChanged)
    val latestLongPressIndex by rememberUpdatedState(selectedLongPressIndex)

    val activate: () -> Unit = {
        when (key.type) {
            KeyType.CHARACTER -> latestIntent(KeyboardIntent.KeyPress(latestDisplay))
            KeyType.SPACE -> latestIntent(KeyboardIntent.KeyPress(" "))
            KeyType.SHIFT -> latestIntent(KeyboardIntent.ToggleShift)
            KeyType.SYMBOLS_TOGGLE -> latestIntent(KeyboardIntent.ToggleSymbols)
            KeyType.SYMBOLS_PAGE_TOGGLE -> latestIntent(KeyboardIntent.SwitchSymbolsPage)
            KeyType.ENTER -> latestIntent(KeyboardIntent.KeyCodePress(android.view.KeyEvent.KEYCODE_ENTER))
            KeyType.SWITCH_IME -> latestIntent(KeyboardIntent.SwitchToNextIme)
            KeyType.EMOJI -> latestIntent(KeyboardIntent.OpenEmojiPicker)
            KeyType.COMMA -> latestIntent(KeyboardIntent.KeyPress(","))
            KeyType.PERIOD -> latestIntent(KeyboardIntent.KeyPress("."))
            KeyType.BACKSPACE -> latestIntent(KeyboardIntent.DeleteBackwards)
            KeyType.SPACER -> Unit
        }
    }
    val latestActivate by rememberUpdatedState(activate)

    val resolvedLongPressChars = remember(key.longPressChars, isShifted, isCapsLocked) {
        if (isShifted || isCapsLocked) {
            key.longPressChars.map { ch ->
                if (ch.length == 1 && ch[0].isLetter()) ch.uppercase() else ch
            }
        } else {
            key.longPressChars
        }
    }

    val keyShape = if (key.type == KeyType.ENTER) {
        RoundedCornerShape(22.dp)
    } else {
        when (keypadStyle) {
            com.supakeyboard.neuralkey.data.preferences.KeypadStyle.ROUNDED -> RoundedCornerShape(8.dp)
            com.supakeyboard.neuralkey.data.preferences.KeypadStyle.PILL -> RoundedCornerShape(18.dp)
            com.supakeyboard.neuralkey.data.preferences.KeypadStyle.SHARP -> RoundedCornerShape(3.dp)
            com.supakeyboard.neuralkey.data.preferences.KeypadStyle.FLAT -> RoundedCornerShape(8.dp)
        }
    }

    // The outer box owns the FULL key tile (no padding, no scale) so neighbouring keys tile the grid
    // with zero dead zones and the hit area never shrinks while pressed. Visuals live in the inner box.
    Box(
        modifier = Modifier
            .weight(key.weight)
            .fillMaxHeight()
            .onGloballyPositioned { coords ->
                keyRootPosition = coords.positionInRoot()
                keyBounds = coords.boundsInRoot()
                if (isAlphabeticKey) {
                    onCharacterKeyBoundsChanged?.invoke(
                        key.primaryText[0].lowercaseChar(),
                        coords.boundsInRoot()
                    )
                }
            }
            .semantics {
                contentDescription = when (key.type) {
                    KeyType.BACKSPACE -> "Backspace"
                    KeyType.SWITCH_IME -> "Switch keyboard"
                    KeyType.EMOJI -> "Emoji"
                    KeyType.SPACE -> "Space"
                    KeyType.ENTER -> "Enter"
                    else -> displayText
                }
                onClick { latestActivate(); true }
            }
            .pointerInput(key, resolvedLongPressChars) {
                val tapSlop = KEY_TAP_SLOP_DP.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val downPosition = down.position
                    isPressed = true
                    var released = false
                    var wasDragged = false
                    var tracking = false
                    var longPressTriggered = false
                    accumulatedDragX = 0f

                    if (showKeyPreviewPopup && key.type == KeyType.CHARACTER && !key.isFunctional) {
                        latestPopupChanged?.invoke(
                            KeyPopupState(
                                label = latestDisplay,
                                keyBoundsInRoot = keyBounds,
                                longPressOptions = emptyList()
                            )
                        )
                    }

                    if (resolvedLongPressChars.isNotEmpty()) {
                        longPressJob = scope.launch {
                            delay(LONG_PRESS_DELAY_MS)
                            if (isActive && !tracking && !wasDragged) {
                                longPressTriggered = true
                                hapticManager.performCursorTick(view, latestHaptics)
                                latestPopupChanged?.invoke(
                                    KeyPopupState(
                                        label = resolvedLongPressChars.first(),
                                        keyBoundsInRoot = keyBounds,
                                        longPressOptions = resolvedLongPressChars
                                    )
                                )
                            }
                        }
                    } else if (key.type == KeyType.SPACE) {
                        longPressJob = scope.launch {
                            delay(460L)
                            if (isActive && !tracking && !wasDragged) {
                                wasDragged = true
                                hapticManager.performCursorTick(view, latestHaptics)
                                latestIntent(KeyboardIntent.OpenLanguagePicker)
                            }
                        }
                    }

                    try {
                        hapticManager.performKeyTap(view, latestHaptics, latestIntensity)
                        if (key.type == KeyType.BACKSPACE) {
                            latestIntent(KeyboardIntent.DeleteBackwards)
                            backspaceJob = scope.launch {
                                delay(400)
                                var count = 0
                                while (isActive) {
                                    val wordMode = count++ >= 12
                                    latestIntent(KeyboardIntent.AcceleratedDelete(wordMode))
                                    hapticManager.performCursorTick(view, latestHaptics)
                                    delay(if (wordMode) 45 else 75)
                                }
                            }
                        }
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            if (!change.pressed) {
                                released = true
                                change.consume()
                                break
                            }
                            val position = change.position
                            if (longPressTriggered) {
                                val dx = position.x - downPosition.x
                                if (abs(dx) <= tapSlop) {
                                    latestLongPressDrag?.invoke(0f, keyRootPosition.x + downPosition.x)
                                } else {
                                    latestLongPressDrag?.invoke(dx, keyRootPosition.x + position.x)
                                }
                                change.consume()
                            } else if (key.type == KeyType.BACKSPACE) {
                                // Gboard-style swipe left on Backspace to delete whole words smoothly
                                accumulatedDragX += change.positionChange().x
                                if (accumulatedDragX <= -swipeWordDeleteStepPx) {
                                    wasDragged = true
                                    backspaceJob?.cancel()
                                    backspaceJob = null
                                    while (accumulatedDragX <= -swipeWordDeleteStepPx) {
                                        accumulatedDragX += swipeWordDeleteStepPx
                                        latestIntent(KeyboardIntent.SwipeDeleteWord)
                                        hapticManager.performCursorTick(view, latestHaptics)
                                    }
                                }
                                change.consume()
                            } else if (key.type == KeyType.SPACE) {
                                accumulatedDragX += change.positionChange().x
                                if (abs(accumulatedDragX) >= dragStepThresholdPx) {
                                    wasDragged = true
                                    longPressJob?.cancel()
                                    val steps = (accumulatedDragX / dragStepThresholdPx).toInt()
                                    accumulatedDragX -= steps * dragStepThresholdPx
                                    latestIntent(KeyboardIntent.MoveCursor(steps))
                                    hapticManager.performCursorTick(view, latestHaptics)
                                }
                                change.consume()
                            } else if (isAlphabeticKey && latestGlideUpdate != null) {
                                val outsideKey = position.x !in 0f..size.width.toFloat() ||
                                    position.y !in 0f..size.height.toFloat()
                                val travelled = (position - downPosition).getDistance()
                                if (tracking || (outsideKey && travelled > tapSlop)) {
                                    tracking = true
                                    isPressed = false
                                    longPressJob?.cancel()
                                    latestPopupChanged?.invoke(null)
                                    latestGlideUpdate?.invoke(
                                        key.primaryText[0].lowercaseChar(),
                                        keyRootPosition + position
                                    )
                                    change.consume()
                                }
                            } else {
                                val withinTolerance = position.x in -tapSlop..(size.width + tapSlop) &&
                                    position.y in -tapSlop..(size.height + tapSlop)
                                if (!withinTolerance) {
                                    longPressJob?.cancel()
                                    break
                                }
                            }
                        }
                        if (released) {
                            if (longPressTriggered) {
                                val chosen = resolvedLongPressChars.getOrElse(latestLongPressIndex) {
                                    resolvedLongPressChars.first()
                                }
                                latestIntent(KeyboardIntent.KeyPress(chosen))
                            } else if (tracking) {
                                latestGlideFinish?.invoke()
                            } else if (!wasDragged && key.type != KeyType.BACKSPACE) {
                                latestActivate()
                            }
                        }
                    } finally {
                        isPressed = false
                        backspaceJob?.cancel()
                        backspaceJob = null
                        longPressJob?.cancel()
                        longPressJob = null
                        latestPopupChanged?.invoke(null)
                        if (tracking && !released) {
                            latestGlideCancel?.invoke()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.5.dp, vertical = 3.5.dp)
                .scale(scale)
                .clip(keyShape)
                .background(
                    if (keypadStyle == com.supakeyboard.neuralkey.data.preferences.KeypadStyle.FLAT &&
                        !isPressed && key.type != KeyType.ENTER
                    ) Color.Transparent else keyBgColor
                )
                .then(
                    if (showKeyBorders &&
                        keypadStyle != com.supakeyboard.neuralkey.data.preferences.KeypadStyle.FLAT &&
                        theme.keyBorderColor != Color.Transparent
                    ) {
                        Modifier.border(0.75.dp, theme.keyBorderColor, keyShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            // Top-right subtle secondary hint (like Gboard's 1..0 hints on Q..P)
            if (key.secondaryText != null) {
                Text(
                    text = key.secondaryText,
                    fontSize = 9.sp,
                    color = theme.keySecondaryTextColor,
                    lineHeight = 10.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.dp, end = 4.dp)
                )
            }

            when (key.type) {
                KeyType.SPACE -> {
                    val label = if (isAiConfigured) "$spacebarLanguageLabel  •  Gemini" else spacebarLanguageLabel
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        color = theme.keySecondaryTextColor,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                KeyType.SHIFT -> {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardCapslock,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
                KeyType.BACKSPACE -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                KeyType.SWITCH_IME -> {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                KeyType.EMOJI -> {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEmotions,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                KeyType.ENTER -> {
                    val icon = when (imeAction) {
                        EditorInfo.IME_ACTION_SEARCH -> Icons.Rounded.Search
                        EditorInfo.IME_ACTION_SEND -> Icons.AutoMirrored.Rounded.Send
                        EditorInfo.IME_ACTION_DONE -> Icons.Rounded.Done
                        EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_NEXT -> Icons.AutoMirrored.Rounded.ArrowForward
                        else -> Icons.AutoMirrored.Rounded.KeyboardReturn
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
                else -> {
                    Text(
                        text = displayText,
                        fontSize = if (key.isFunctional) 14.sp else 20.sp,
                        fontWeight = if (key.isFunctional) FontWeight.Medium else FontWeight.Normal,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

data class KeyPopupState(
    val label: String,
    val keyBoundsInRoot: Rect,
    val longPressOptions: List<String> = emptyList()
)
