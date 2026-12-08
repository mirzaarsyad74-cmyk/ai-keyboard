package com.supakeyboard.neuralkey.ime.keyboard

import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme
import kotlin.math.roundToInt

/** Minimum number of keys a swipe must cross to be decoded as a glide word instead of a tap or slide. */
private const val MIN_GLIDE_KEYS = 3

@Composable
fun KeyboardGridView(
    uiState: KeyboardUiState,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier,
    inputType: Int = EditorInfo.IME_NULL,
    theme: KeyboardTheme = uiState.currentTheme,
    isSplitLayout: Boolean = false
) {
    val isNumericField = inputType and EditorInfo.TYPE_MASK_CLASS == EditorInfo.TYPE_CLASS_NUMBER
    val isPhoneField = inputType and EditorInfo.TYPE_MASK_CLASS == EditorInfo.TYPE_CLASS_PHONE

    val activeLangSpec = remember(uiState.activeLanguageCode, uiState.customLanguages) {
        com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog.find(
            uiState.activeLanguageCode,
            uiState.customLanguages
        )
    }
    val secondaryLangSpec = remember(uiState.secondaryLanguageCode, uiState.activeLanguageCode, uiState.customLanguages) {
        uiState.secondaryLanguageCode
            ?.takeIf { it.isNotBlank() && !it.equals(uiState.activeLanguageCode, ignoreCase = true) }
            ?.let {
                com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog.findOrNull(it, uiState.customLanguages)
            }
    }
    val spacebarLanguageLabel = remember(activeLangSpec, secondaryLangSpec) {
        if (secondaryLangSpec != null) {
            "${activeLangSpec.displayName} + ${secondaryLangSpec.displayName}"
        } else {
            activeLangSpec.nativeName
        }
    }

    val baseLetterRows = remember(uiState.showNumberRow, uiState.showEmojiKey, activeLangSpec.code) {
        val scriptRows = KeyboardLayouts.forScript(activeLangSpec.layout)
        val rows = scriptRows.mapIndexed { idx, row ->
            val cleanedRow = if (uiState.showNumberRow && idx == 0) {
                row.map { key ->
                    if (key.secondaryText?.singleOrNull()?.isDigit() == true) {
                        key.copy(secondaryText = null)
                    } else {
                        key
                    }
                }
            } else {
                row
            }
            if (idx == scriptRows.lastIndex && !uiState.showEmojiKey) {
                val emojiWeight = cleanedRow.filter { it.type == KeyType.EMOJI }.sumOf { it.weight.toDouble() }.toFloat()
                cleanedRow.mapNotNull { key ->
                    when (key.type) {
                        KeyType.EMOJI -> null
                        KeyType.SPACE -> key.copy(weight = key.weight + emojiWeight)
                        else -> key
                    }
                }
            } else {
                cleanedRow
            }
        }
        if (uiState.showNumberRow) listOf(KeyboardLayouts.numberRow) + rows else rows
    }

    val activeLayout = when {
        isPhoneField -> KeyboardLayouts.phoneKeypad
        isNumericField && !uiState.isSymbols -> KeyboardLayouts.numericKeypad
        isNumericField && !uiState.isSymbolsPage2 -> KeyboardLayouts.symbolsRowsPage1
        isNumericField -> KeyboardLayouts.symbolsRowsPage2
        !uiState.isSymbols -> baseLetterRows
        !uiState.isSymbolsPage2 -> KeyboardLayouts.symbolsRowsPage1
        else -> KeyboardLayouts.symbolsRowsPage2
    }

    var gridRootPosition by remember { mutableStateOf(Offset.Zero) }
    var gridWidthPx by remember { mutableIntStateOf(0) }
    val characterKeyBounds = remember { mutableStateMapOf<Char, Rect>() }
    val glideTrailPoints = remember { mutableStateListOf<Offset>() }
    val glidedChars = remember { mutableStateListOf<Char>() }

    var activePopup by remember { mutableStateOf<KeyPopupState?>(null) }
    var selectedLongPressIndex by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val optionSlotWidthPx = with(density) { 34.dp.toPx() }
    val popupHorizontalPaddingPx = with(density) { 6.dp.toPx() }
    val popupEdgeMarginPx = with(density) { 4.dp.toPx() }

    val glideAllowed = uiState.glideTypingEnabled && !uiState.isSymbols && !isNumericField && !isPhoneField

    val handleGlideUpdate: (Char, Offset) -> Unit = { startChar, rootPos ->
        if (glidedChars.isEmpty()) {
            glidedChars.add(startChar)
            if (glideAllowed) {
                characterKeyBounds[startChar]?.center?.let { startCenter ->
                    glideTrailPoints.add(startCenter - gridRootPosition)
                }
            }
        }
        if (glideAllowed) {
            val localPoint = rootPos - gridRootPosition
            glideTrailPoints.add(localPoint)
            if (glideTrailPoints.size > 44) {
                glideTrailPoints.removeAt(0)
            }
        }
        val hitEntry = characterKeyBounds.entries.firstOrNull { (_, rect) ->
            rect.contains(rootPos)
        }
        if (hitEntry != null && glidedChars.lastOrNull() != hitEntry.key) {
            glidedChars.add(hitEntry.key)
        }
    }

    val handleGlideFinish: () -> Unit = {
        val path = glidedChars.toList()
        glidedChars.clear()
        glideTrailPoints.clear()
        if (glideAllowed && path.size >= MIN_GLIDE_KEYS) {
            val rawSequence = buildString {
                path.forEachIndexed { idx, c ->
                    if (idx == 0 && (uiState.isShifted || uiState.isCapsLocked)) {
                        append(c.uppercaseChar())
                    } else {
                        append(c)
                    }
                }
            }
            onIntent(KeyboardIntent.GlideTypingPath(rawSequence))
        } else {
            path.lastOrNull()?.let { ch ->
                val typed = if (uiState.isShifted || uiState.isCapsLocked) ch.uppercaseChar() else ch
                onIntent(KeyboardIntent.KeyPress(typed.toString()))
            }
        }
    }

    val handleGlideCancel: () -> Unit = {
        glidedChars.clear()
        glideTrailPoints.clear()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    gridRootPosition = coords.positionInRoot()
                    gridWidthPx = coords.size.width
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 2.dp, vertical = 2.dp)
                    .drawWithContent {
                        drawContent()
                        if (glideTrailPoints.size >= 2 && glidedChars.size >= 2) {
                            val trailPath = Path().apply {
                                moveTo(glideTrailPoints.first().x, glideTrailPoints.first().y)
                                for (i in 1 until glideTrailPoints.size) {
                                    val prev = glideTrailPoints[i - 1]
                                    val curr = glideTrailPoints[i]
                                    quadraticTo(
                                        prev.x,
                                        prev.y,
                                        (prev.x + curr.x) / 2f,
                                        (prev.y + curr.y) / 2f
                                    )
                                }
                                lineTo(glideTrailPoints.last().x, glideTrailPoints.last().y)
                            }
                            drawPath(
                                path = trailPath,
                                color = theme.accentPrimary.copy(alpha = 0.25f),
                                style = Stroke(
                                    width = 14.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            drawPath(
                                path = trailPath,
                                color = theme.accentPrimary.copy(alpha = 0.85f),
                                style = Stroke(
                                    width = 5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    },
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                activeLayout.forEach { rowKeys ->
                    val displayKeys = if (isSplitLayout && !isPhoneField && !isNumericField) {
                        buildSplitRow(rowKeys)
                    } else {
                        rowKeys
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        displayKeys.forEach { key ->
                            KeyView(
                                key = key,
                                isShifted = uiState.isShifted,
                                isCapsLocked = uiState.isCapsLocked,
                                hapticEnabled = uiState.hapticEnabled,
                                hapticIntensity = uiState.hapticIntensity,
                                activeModelName = uiState.activeModel?.name,
                                imeAction = uiState.imeAction,
                                theme = theme,
                                keypadStyle = uiState.keypadStyle,
                                onIntent = onIntent,
                                onCharacterKeyBoundsChanged = { ch, rect ->
                                    characterKeyBounds[ch] = rect
                                },
                                onGlideUpdate = handleGlideUpdate,
                                onGlideFinish = handleGlideFinish,
                                onGlideCancel = handleGlideCancel,
                                onKeyPopupStateChanged = { popup ->
                                    activePopup = popup
                                    if (popup == null) selectedLongPressIndex = 0
                                },
                                onLongPressDragOffsetChanged = { dx, pointerRootX ->
                                    val popup = activePopup
                                    val options = popup?.longPressOptions.orEmpty()
                                    if (options.isNotEmpty()) {
                                        selectedLongPressIndex = if (dx == 0f) {
                                            0
                                        } else {
                                            val popupWidthPx = options.size * optionSlotWidthPx + popupHorizontalPaddingPx * 2f
                                            val localCenterX = popup!!.keyBoundsInRoot.center.x - gridRootPosition.x
                                            val maxLeft = (gridWidthPx - popupWidthPx - popupEdgeMarginPx).coerceAtLeast(0f)
                                            // Align default option 0 directly above the pressed key (like Gboard), clamped within grid
                                            val preferredLeft = localCenterX - (popupHorizontalPaddingPx + optionSlotWidthPx / 2f)
                                            val popupLeftX = preferredLeft.coerceIn(popupEdgeMarginPx.coerceAtMost(maxLeft), maxLeft)
                                            val pointerInGridX = pointerRootX - gridRootPosition.x
                                            val slot = ((pointerInGridX - popupLeftX - popupHorizontalPaddingPx) / optionSlotWidthPx).toInt()
                                            slot.coerceIn(0, options.lastIndex)
                                        }
                                    }
                                },
                                selectedLongPressIndex = selectedLongPressIndex,
                                isAiConfigured = uiState.isAiConfigured,
                                showKeyBorders = uiState.showKeyBorders,
                                showKeyPreviewPopup = uiState.showKeyPreviewPopup,
                                spacebarLanguageLabel = spacebarLanguageLabel
                            )
                        }
                    }
                }
            }

            // Gboard-style non-blocking floating key preview / long-press picker overlay
            activePopup?.let { popup ->
                val options = popup.longPressOptions
                val hasLongPressOptions = options.isNotEmpty()
                val popupWidthDp = if (hasLongPressOptions) (options.size * 34 + 12).dp else 44.dp
                val popupHeightDp = 46.dp
                val popupWidthPx = with(density) { popupWidthDp.toPx() }
                val popupHeightPx = with(density) { popupHeightDp.toPx() }
                val gapPx = with(density) { 6.dp.toPx() }

                val localCenterX = popup.keyBoundsInRoot.center.x - gridRootPosition.x
                val localTopY = popup.keyBoundsInRoot.top - gridRootPosition.y
                val maxLeft = (gridWidthPx - popupWidthPx - popupEdgeMarginPx).coerceAtLeast(0f)
                val minLeft = popupEdgeMarginPx.coerceAtMost(maxLeft)
                val preferredLeft = if (hasLongPressOptions) {
                    localCenterX - (popupHorizontalPaddingPx + optionSlotWidthPx / 2f)
                } else {
                    localCenterX - popupWidthPx / 2f
                }
                val xPx = preferredLeft.coerceIn(minLeft, maxLeft)
                val yPx = (localTopY - popupHeightPx - gapPx).coerceAtLeast(0f)

                val popupShape = RoundedCornerShape(14.dp)
                val popupBg = if (theme.isDark) Color(0xFF3A3C42) else Color.White
                val onAccent = if (theme.accentPrimary.luminance() > 0.45f) Color(0xFF101318) else Color.White

                Row(
                    modifier = Modifier
                        .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                        .width(popupWidthDp)
                        .height(popupHeightDp)
                        .shadow(6.dp, popupShape)
                        .clip(popupShape)
                        .background(popupBg)
                        .border(1.dp, theme.keyBorderColor, popupShape)
                        .padding(horizontal = if (hasLongPressOptions) 6.dp else 0.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasLongPressOptions) {
                        options.forEachIndexed { idx, ch ->
                            val selected = idx == selectedLongPressIndex
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) theme.accentPrimary else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ch,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) onAccent else theme.keyTextColor
                                )
                            }
                        }
                    } else {
                        Text(
                            text = popup.label,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                            color = theme.keyTextColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Inserts an ergonomic central thumb gap for unfolded foldable inner screens and tablets.
 * On the bottom row, splits the spacebar into left and right thumb spacebars separated by the gap.
 */
private fun buildSplitRow(rowKeys: List<KeyDefinition>): List<KeyDefinition> {
    val spaceIndex = rowKeys.indexOfFirst { it.type == KeyType.SPACE }
    if (spaceIndex != -1) {
        val spaceKey = rowKeys[spaceIndex]
        val halfSpace = spaceKey.copy(weight = (spaceKey.weight / 2f).coerceAtLeast(1.8f))
        return buildList {
            addAll(rowKeys.subList(0, spaceIndex))
            add(halfSpace)
            add(KeyDefinition(primaryText = "", type = KeyType.SPACER, weight = 1.4f))
            add(halfSpace)
            addAll(rowKeys.subList(spaceIndex + 1, rowKeys.size))
        }
    }
    val nonSpacers = rowKeys.filter { it.type != KeyType.SPACER }
    val splitIndex = nonSpacers.size / 2
    return buildList {
        addAll(nonSpacers.subList(0, splitIndex))
        add(KeyDefinition(primaryText = "", type = KeyType.SPACER, weight = 1.4f))
        addAll(nonSpacers.subList(splitIndex, nonSpacers.size))
    }
}
