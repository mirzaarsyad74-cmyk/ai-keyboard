package com.supakeyboard.neuralkey.ime.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supakeyboard.neuralkey.ime.keyboard.KeyboardGridView
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardMode
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.mvi.OneHandedMode
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme
import com.supakeyboard.neuralkey.ime.theme.createDynamicKeyboardTheme
import kotlin.math.roundToInt

/**
 * Adaptive posture classification for standard phones, Flip cover screens, and Unfolded Foldables.
 */
enum class DeviceKeyboardPosture {
    STANDARD_PORTRAIT,
    LANDSCAPE_COMPACT,
    FLIP_COVER_COMPACT,
    FOLDABLE_UNFOLDED
}

fun resolveDevicePosture(screenWidthDp: Int, screenHeightDp: Int, orientation: Int): DeviceKeyboardPosture {
    return when {
        screenWidthDp >= 600 && screenHeightDp >= 480 -> DeviceKeyboardPosture.FOLDABLE_UNFOLDED
        orientation == Configuration.ORIENTATION_LANDSCAPE -> DeviceKeyboardPosture.LANDSCAPE_COMPACT
        screenHeightDp <= 440 -> DeviceKeyboardPosture.FLIP_COVER_COMPACT
        else -> DeviceKeyboardPosture.STANDARD_PORTRAIT
    }
}

@Composable
fun KeyboardRootView(
    uiState: KeyboardUiState,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier,
    onFloatingBoundsChanged: ((android.graphics.Rect) -> Unit)? = null,
    inlineAutofillViews: List<android.view.View> = emptyList()
) {
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()

    val resolvedTheme = remember(uiState.currentTheme.id, isSystemDark) {
        if (uiState.currentTheme.id == "SYSTEM_DYNAMIC") {
            createDynamicKeyboardTheme(context, isSystemDark)
        } else {
            uiState.currentTheme
        }
    }

    val configuration = LocalConfiguration.current
    val posture = resolveDevicePosture(
        screenWidthDp = configuration.screenWidthDp,
        screenHeightDp = configuration.screenHeightDp,
        orientation = configuration.orientation
    )
    val baseRowHeight = when (posture) {
        DeviceKeyboardPosture.LANDSCAPE_COMPACT -> 150.dp
        DeviceKeyboardPosture.FLIP_COVER_COMPACT -> 178.dp
        DeviceKeyboardPosture.FOLDABLE_UNFOLDED -> 252.dp
        DeviceKeyboardPosture.STANDARD_PORTRAIT ->
            if (configuration.screenHeightDp < 650) 225.dp else 248.dp
    } * uiState.keyboardHeightScale

    val keyboardContentHeight = if (uiState.showNumberRow && posture != DeviceKeyboardPosture.LANDSCAPE_COMPACT) {
        baseRowHeight + 42.dp
    } else {
        baseRowHeight
    }
    val totalPanelHeight = keyboardContentHeight + 48.dp
    val isSplitActive = uiState.forceSplitKeyboard ||
        (posture == DeviceKeyboardPosture.FOLDABLE_UNFOLDED && uiState.splitKeyboardOnFold)
    val activeOneHanded = if (posture == DeviceKeyboardPosture.STANDARD_PORTRAIT && !uiState.isFloatingMode) {
        uiState.oneHandedMode
    } else {
        OneHandedMode.OFF
    }

    val view = LocalView.current
    SideEffect {
        val host = view.parent?.parent as? ImeInsetsHost
        host?.setFloatingOverlayMode(uiState.isFloatingMode)
        if (!uiState.isFloatingMode) {
            host?.setBackgroundColor(resolvedTheme.surfaceColor.toArgb())
        }
    }

    if (uiState.isFloatingMode) {
        val density = LocalDensity.current
        val fallbackScreenW = with(density) { configuration.screenWidthDp.dp.toPx() }
        val fallbackScreenH = with(density) { configuration.screenHeightDp.dp.toPx() }
        var containerWidthPx by remember { mutableIntStateOf(fallbackScreenW.roundToInt()) }
        var containerHeightPx by remember { mutableIntStateOf(fallbackScreenH.roundToInt()) }
        val floatWidthDp = (configuration.screenWidthDp * 0.86f).coerceIn(270f, 340f).dp
        val floatWidthPx = with(density) { floatWidthDp.toPx() }
        val dragHandleHeightDp = 28.dp
        val floatTotalHeightPx = with(density) { (totalPanelHeight + dragHandleHeightDp + 10.dp).toPx() }

        var offsetX by remember(uiState.floatingOffsetXPx) {
            mutableFloatStateOf(
                if (uiState.floatingOffsetXPx >= 0f) uiState.floatingOffsetXPx
                else ((containerWidthPx - floatWidthPx) / 2f).coerceAtLeast(0f)
            )
        }
        var offsetY by remember(uiState.floatingOffsetYPx) {
            mutableFloatStateOf(
                if (uiState.floatingOffsetYPx >= 0f) uiState.floatingOffsetYPx
                else (containerHeightPx - floatTotalHeightPx - with(density) { 48.dp.toPx() }).coerceAtLeast(0f)
            )
        }
        val latestIntent by rememberUpdatedState(onIntent)

        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    if (size.width > 0 && size.height > 0) {
                        containerWidthPx = size.width
                        containerHeightPx = size.height
                        val maxX = (size.width - floatWidthPx).coerceAtLeast(0f)
                        val maxY = (size.height - floatTotalHeightPx).coerceAtLeast(0f)
                        if (uiState.floatingOffsetXPx < 0f) {
                            offsetX = ((size.width - floatWidthPx) / 2f).coerceIn(0f, maxX)
                        } else {
                            offsetX = offsetX.coerceIn(0f, maxX)
                        }
                        if (uiState.floatingOffsetYPx < 0f) {
                            offsetY = (size.height - floatTotalHeightPx - with(density) { 48.dp.toPx() }).coerceIn(0f, maxY)
                        } else {
                            offsetY = offsetY.coerceIn(0f, maxY)
                        }
                    }
                }
        ) {
            val shape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .width(floatWidthDp)
                    .wrapContentHeight()
                    .onGloballyPositioned { coords ->
                        if (!coords.isAttached) return@onGloballyPositioned
                        val b = coords.boundsInWindow()
                        if (!b.left.isNaN() && !b.top.isNaN() && !b.right.isNaN() && !b.bottom.isNaN()) {
                            onFloatingBoundsChanged?.invoke(
                                android.graphics.Rect(
                                    b.left.roundToInt(),
                                    b.top.roundToInt(),
                                    b.right.roundToInt(),
                                    b.bottom.roundToInt()
                                )
                            )
                        }
                    }
                    .shadow(14.dp, shape)
                    .clip(shape)
                    .background(resolvedTheme.backgroundBrush)
                    .border(1.dp, resolvedTheme.accentPrimary.copy(alpha = 0.35f), shape)
            ) {
                KeyboardContentBody(
                    uiState = uiState,
                    resolvedTheme = resolvedTheme,
                    posture = posture,
                    keyboardContentHeight = keyboardContentHeight,
                    totalPanelHeight = totalPanelHeight,
                    isSplitActive = isSplitActive,
                    activeOneHanded = OneHandedMode.OFF,
                    onIntent = onIntent,
                    inlineAutofillViews = inlineAutofillViews
                )

                // Gboard-style floating drag handle + dock-back button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dragHandleHeightDp)
                        .background(resolvedTheme.commandBarBg)
                        .pointerInput(containerWidthPx, containerHeightPx) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val maxX = (containerWidthPx - floatWidthPx).coerceAtLeast(0f)
                                    val maxY = (containerHeightPx - floatTotalHeightPx).coerceAtLeast(0f)
                                    offsetX = (offsetX + dragAmount.x).coerceIn(0f, maxX)
                                    offsetY = (offsetY + dragAmount.y).coerceIn(0f, maxY)
                                },
                                onDragEnd = {
                                    latestIntent(KeyboardIntent.UpdateFloatingPosition(offsetX, offsetY))
                                }
                            )
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Drag",
                        fontSize = 10.sp,
                        color = resolvedTheme.keySecondaryTextColor
                    )
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Drag floating keyboard",
                        tint = resolvedTheme.accentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onIntent(KeyboardIntent.ToggleFloatingMode) }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dock,
                            contentDescription = "Dock keyboard",
                            tint = resolvedTheme.accentPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Dock",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = resolvedTheme.accentPrimary
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(resolvedTheme.backgroundBrush)
                .padding(bottom = 6.dp)
        ) {
            KeyboardContentBody(
                uiState = uiState,
                resolvedTheme = resolvedTheme,
                posture = posture,
                keyboardContentHeight = keyboardContentHeight,
                totalPanelHeight = totalPanelHeight,
                isSplitActive = isSplitActive,
                activeOneHanded = activeOneHanded,
                onIntent = onIntent,
                inlineAutofillViews = inlineAutofillViews
            )
        }
    }
}

@Composable
private fun KeyboardContentBody(
    uiState: KeyboardUiState,
    resolvedTheme: KeyboardTheme,
    posture: DeviceKeyboardPosture,
    keyboardContentHeight: androidx.compose.ui.unit.Dp,
    totalPanelHeight: androidx.compose.ui.unit.Dp,
    isSplitActive: Boolean,
    activeOneHanded: OneHandedMode,
    onIntent: (KeyboardIntent) -> Unit,
    inlineAutofillViews: List<android.view.View> = emptyList()
) {
    when (uiState.mode) {
        is KeyboardMode.TypingMode -> {
            AICommandBar(
                uiState = uiState,
                theme = resolvedTheme,
                onIntent = onIntent,
                isFoldablePosture = posture == DeviceKeyboardPosture.FOLDABLE_UNFOLDED,
                inlineAutofillViews = inlineAutofillViews
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(keyboardContentHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeOneHanded == OneHandedMode.RIGHT) {
                    OneHandedDockSidebar(
                        currentMode = OneHandedMode.RIGHT,
                        theme = resolvedTheme,
                        onIntent = onIntent,
                        modifier = Modifier
                            .weight(0.18f)
                            .fillMaxHeight()
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(if (activeOneHanded == OneHandedMode.OFF) 1f else 0.82f)
                        .fillMaxHeight()
                ) {
                    KeyboardGridView(
                        uiState = uiState,
                        theme = resolvedTheme,
                        onIntent = onIntent,
                        inputType = uiState.inputType,
                        isSplitLayout = isSplitActive
                    )
                }

                if (activeOneHanded == OneHandedMode.LEFT) {
                    OneHandedDockSidebar(
                        currentMode = OneHandedMode.LEFT,
                        theme = resolvedTheme,
                        onIntent = onIntent,
                        modifier = Modifier
                            .weight(0.18f)
                            .fillMaxHeight()
                    )
                }
            }
        }
        is KeyboardMode.ResizeMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                KeyboardResizePanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.TextEditMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                TextEditPanel(
                    mode = uiState.mode,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.AIMenuMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                AIPromptSelectionPanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.AIStreamingMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                AIStreamingPreviewCard(
                    streamingMode = uiState.mode,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.ModelPickerMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                InlineModelQuickSwitcher(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.ClipboardFusionMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                ClipboardFusionPanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.ArenaCompareMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                ArenaComparePanel(
                    arenaMode = uiState.mode,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.VoiceActionMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                VoiceToActionPanel(
                    voiceMode = uiState.mode,
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.GifStickerMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                GifStickerSearchPanel(
                    gifMode = uiState.mode,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.EmojiPickerMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                EmojiPickerPanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.ToneQuickMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                ToneQuickPanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.QuickSettingsMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                QuickSettingsPanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.QuickThemeMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                QuickThemePanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.FancyFontMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                FancyFontPanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
        is KeyboardMode.LanguagePickerMode -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalPanelHeight)
            ) {
                QuickLanguagePanel(
                    uiState = uiState,
                    theme = resolvedTheme,
                    onIntent = onIntent
                )
            }
        }
    }
}

@Composable
private fun OneHandedDockSidebar(
    currentMode: OneHandedMode,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val oppositeMode = if (currentMode == OneHandedMode.LEFT) OneHandedMode.RIGHT else OneHandedMode.LEFT
    val switchIcon = if (currentMode == OneHandedMode.LEFT) {
        Icons.AutoMirrored.Filled.KeyboardArrowRight
    } else {
        Icons.AutoMirrored.Filled.KeyboardArrowLeft
    }

    Column(
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(theme.commandBarBg.copy(alpha = 0.85f))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.keyFunctionalBgColor)
                .semantics { contentDescription = "Exit one-handed mode" }
                .clickable { onIntent(KeyboardIntent.SetOneHandedMode(OneHandedMode.OFF)) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.OpenInFull,
                contentDescription = null,
                tint = theme.accentPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Text(
            text = if (currentMode == OneHandedMode.LEFT) "LEFT" else "RIGHT",
            color = theme.keySecondaryTextColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.keyFunctionalBgColor)
                .semantics { contentDescription = "Switch one-handed side" }
                .clickable { onIntent(KeyboardIntent.SetOneHandedMode(oppositeMode)) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = switchIcon,
                contentDescription = null,
                tint = theme.keyTextColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
