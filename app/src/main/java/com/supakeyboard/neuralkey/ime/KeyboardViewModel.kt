package com.supakeyboard.neuralkey.ime

import android.app.Application
import android.os.SystemClock
import android.util.Log
import android.view.inputmethod.EditorInfo
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.supakeyboard.neuralkey.NeuralKeyApplication
import com.supakeyboard.neuralkey.data.db.entity.UserPromptEntity
import com.supakeyboard.neuralkey.data.network.GeminiApiClient
import com.supakeyboard.neuralkey.data.preferences.AiProvider
import com.supakeyboard.neuralkey.ime.clipboard.ClipboardHistoryManager
import com.supakeyboard.neuralkey.ime.clipboard.ClipboardImageStore
import com.supakeyboard.neuralkey.ime.clipboard.ClipboardItem
import com.supakeyboard.neuralkey.ime.clipboard.ScreenshotFinder
import com.supakeyboard.neuralkey.ime.media.MediaTabCategory
import com.supakeyboard.neuralkey.ime.mvi.KeyboardMode
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.mvi.OneHandedMode
import com.supakeyboard.neuralkey.ime.mvi.VoiceTransformMode
import com.supakeyboard.neuralkey.ime.persona.AppPersonaEngine
import com.supakeyboard.neuralkey.ime.theme.KeyboardThemes
import com.supakeyboard.neuralkey.ime.typing.FancyFontStyle
import com.supakeyboard.neuralkey.ime.voice.VoiceAudioEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KeyboardViewModel(application: Application) : AndroidViewModel(application) {

    private val app: NeuralKeyApplication? by lazy {
        try {
            getApplication<NeuralKeyApplication>()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get NeuralKeyApplication, falling back to instance", e)
            if (NeuralKeyApplication::class.java.isInstance(application)) {
                application as NeuralKeyApplication
            } else {
                null
            }
        }
    }
    private val repository get() = app?.openRouterRepository
    private val preferences get() = app?.keyboardPreferences
    private val clipboardManager get() = app?.clipboardHistoryManager

    private val _uiState = MutableStateFlow(KeyboardUiState())
    val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

    private var streamingJob: Job? = null
    private var arenaJobA: Job? = null
    private var arenaJobB: Job? = null

    /** Remembers the last AI request so the preview card can offer a one-tap Retry. */
    private sealed interface LastAIRequest {
        data class Text(val instruction: String, val draft: String) : LastAIRequest
        data class VoiceWav(val base64Wav: String, val mode: VoiceTransformMode) : LastAIRequest
    }

    private var lastAIRequest: LastAIRequest? = null

    init {
        val repo = repository
        val prefs = preferences
        val clipMgr = clipboardManager
        if (repo != null && prefs != null) {
            viewModelScope.launch {
                prefs.suggestionsEnabled.collect { enabled ->
                    _uiState.update { it.copy(suggestionsEnabled = enabled, suggestions = if (enabled) it.suggestions else emptyList()) }
                }
            }
            viewModelScope.launch {
                prefs.autoCorrectionEnabled.collect { enabled ->
                    _uiState.update { it.copy(autoCorrectionEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                prefs.keyMemoryEnabled.collect { enabled ->
                    _uiState.update { it.copy(keyMemoryEnabled = enabled) }
                    runCatching { NeuralKeyApplication.instance.suggestionEngine?.keyMemoryEnabled = enabled }
                }
            }
            viewModelScope.launch {
                prefs.nextWordPredictionEnabled.collect { enabled ->
                    _uiState.update { it.copy(nextWordPredictionEnabled = enabled) }
                    runCatching { NeuralKeyApplication.instance.suggestionEngine?.nextWordPredictionEnabled = enabled }
                }
            }
            viewModelScope.launch {
                prefs.glideTypingEnabled.collect { enabled ->
                    _uiState.update { it.copy(glideTypingEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                prefs.liveTranscriptEnabled.collect { enabled ->
                    _uiState.update { it.copy(liveTranscriptEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                prefs.oneHandedMode.collect { mode ->
                    _uiState.update { it.copy(oneHandedMode = mode) }
                }
            }
            viewModelScope.launch {
                prefs.splitKeyboardOnFold.collect { split ->
                    _uiState.update { it.copy(splitKeyboardOnFold = split) }
                }
            }
            viewModelScope.launch {
                prefs.personalSnippets.collect { snippets ->
                    _uiState.update { it.copy(personalSnippets = snippets) }
                }
            }
            viewModelScope.launch {
                prefs.keypadStyle.collect { style ->
                    _uiState.update { it.copy(keypadStyle = style) }
                }
            }
            viewModelScope.launch {
                prefs.keypadSoundStyle.collect { sound ->
                    com.supakeyboard.neuralkey.ime.haptics.HapticManager.getInstance(NeuralKeyApplication.instance).soundStyle = sound
                }
            }
            viewModelScope.launch {
                prefs.screenshotPasteEnabled.collect { enabled ->
                    screenshotPasteEnabled = enabled
                    if (enabled) checkForNewScreenshot()
                }
            }
            if (clipMgr != null) {
                viewModelScope.launch {
                    clipMgr.items.collect { items ->
                        _uiState.update {
                            it.copy(
                                clipboardItems = items,
                                pendingImage = pendingImageFor(items, it.fieldAcceptsImages)
                            )
                        }
                    }
                }
            }
            viewModelScope.launch {
                repo.activeModel.collect { model ->
                    _uiState.update { it.copy(activeModel = model) }
                }
            }
            viewModelScope.launch {
                repo.pinnedModels.collect { pinned ->
                    _uiState.update { it.copy(pinnedModels = pinned) }
                }
            }
            viewModelScope.launch {
                repo.allModels.collect { all ->
                    _uiState.update {
                        it.copy(
                            availableModels = all,
                            availableVoiceModels = VoiceAudioEngine.buildAvailableVoiceModels(all)
                        )
                    }
                }
            }
            viewModelScope.launch {
                prefs.selectedVoiceModelId.collect { voiceModelId ->
                    _uiState.update { it.copy(selectedVoiceModelId = voiceModelId) }
                }
            }
            viewModelScope.launch {
                repo.userPrompts.collect { prompts ->
                    _uiState.update { it.copy(userPrompts = prompts) }
                }
            }
            viewModelScope.launch {
                prefs.hapticFeedbackEnabled.collect { enabled ->
                    _uiState.update { it.copy(hapticEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                prefs.hapticIntensity.collect { intensity ->
                    _uiState.update { it.copy(hapticIntensity = intensity) }
                }
            }
            viewModelScope.launch {
                prefs.freeModelsOnly.collect { freeOnly ->
                    _uiState.update { it.copy(freeModelsOnly = freeOnly) }
                }
            }
            viewModelScope.launch {
                prefs.selectedTheme.collect { themeId ->
                    val theme = KeyboardThemes.getTheme(themeId)
                    _uiState.update { it.copy(currentTheme = theme) }
                }
            }
            viewModelScope.launch {
                prefs.showNumberRow.collect { show ->
                    _uiState.update { it.copy(showNumberRow = show) }
                }
            }
            viewModelScope.launch {
                prefs.showEmojiKey.collect { show ->
                    _uiState.update { it.copy(showEmojiKey = show) }
                }
            }
            viewModelScope.launch {
                prefs.aiProvider.collect { provider ->
                    _uiState.update { it.copy(aiProvider = provider) }
                    refreshAiConfiguredStatus()
                }
            }
            viewModelScope.launch {
                prefs.geminiModelId.collect { modelId ->
                    _uiState.update { it.copy(geminiModelId = modelId) }
                }
            }
            viewModelScope.launch {
                prefs.autoCapitalizeEnabled.collect { enabled ->
                    _uiState.update { it.copy(autoCapitalizeEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                prefs.showKeyBorders.collect { show ->
                    _uiState.update { it.copy(showKeyBorders = show) }
                }
            }
            viewModelScope.launch {
                prefs.showKeyPreviewPopup.collect { show ->
                    _uiState.update { it.copy(showKeyPreviewPopup = show) }
                }
            }
            viewModelScope.launch {
                prefs.keyboardHeightPreset.collect { preset ->
                    _uiState.update { it.copy(keyboardHeightPreset = preset) }
                }
            }
            viewModelScope.launch {
                prefs.soundFeedbackEnabled.collect { enabled ->
                    _uiState.update { it.copy(soundEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                prefs.keyboardHeightScale.collect { scale ->
                    _uiState.update { it.copy(keyboardHeightScale = scale) }
                }
            }
            viewModelScope.launch {
                prefs.isFloatingMode.collect { floating ->
                    _uiState.update { it.copy(isFloatingMode = floating) }
                }
            }
            viewModelScope.launch {
                prefs.floatingOffsetX.collect { x ->
                    _uiState.update { it.copy(floatingOffsetXPx = x) }
                }
            }
            viewModelScope.launch {
                prefs.floatingOffsetY.collect { y ->
                    _uiState.update { it.copy(floatingOffsetYPx = y) }
                }
            }
            viewModelScope.launch {
                prefs.forceSplitKeyboard.collect { forced ->
                    _uiState.update { it.copy(forceSplitKeyboard = forced) }
                }
            }
            viewModelScope.launch {
                prefs.doubleSpacePeriodEnabled.collect { enabled ->
                    _uiState.update { it.copy(doubleSpacePeriodEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                prefs.activeLanguageCode.collect { code ->
                    _uiState.update { it.copy(activeLanguageCode = code) }
                }
            }
            viewModelScope.launch {
                prefs.secondaryLanguageCode.collect { sec ->
                    _uiState.update { it.copy(secondaryLanguageCode = sec) }
                }
            }
            viewModelScope.launch {
                prefs.enabledLanguageCodes.collect { codes ->
                    _uiState.update { it.copy(enabledLanguageCodes = codes) }
                }
            }
            viewModelScope.launch {
                prefs.customLanguages.collect { custom ->
                    app?.dictionaryManager?.setCustomLanguages(custom)
                    _uiState.update { it.copy(customLanguages = custom) }
                }
            }
            viewModelScope.launch {
                prefs.bilingualSuggestionsEnabled.collect { enabled ->
                    _uiState.update { it.copy(bilingualSuggestionsEnabled = enabled) }
                }
            }
            refreshAiConfiguredStatus()
        } else {
            Log.w(TAG, "Repository or Preferences not available; skipping flow observation")
        }
    }

    fun updateInputContext(packageName: String?, editorInfo: EditorInfo?) {
        val acceptsImages = ClipboardImageStore.acceptsImages(editorInfo)
        _uiState.update { current ->
            current.copy(
                targetPackageName = packageName,
                imeAction = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                    ?: EditorInfo.IME_ACTION_UNSPECIFIED,
                fieldAcceptsImages = acceptsImages,
                pendingImage = pendingImageFor(current.clipboardItems, acceptsImages)
            )
        }
    }

    // ── Image & screenshot paste (Gboard-style) ─────────────────────

    private var screenshotPasteEnabled = false
    private var dismissedImageId: Long? = null
    private var lastImportedScreenshotId: Long = -1L

    /** The newest clip, if it is a fresh image the focused field can take. */
    private fun pendingImageFor(items: List<ClipboardItem>, fieldAcceptsImages: Boolean): ClipboardItem? {
        if (!fieldAcceptsImages) return null
        val newest = items.maxByOrNull { it.timestampMs } ?: return null
        if (!newest.isImage || newest.id == dismissedImageId) return null
        return newest.takeIf { System.currentTimeMillis() - it.timestampMs <= PENDING_IMAGE_WINDOW_MS }
    }

    fun dismissPendingImage(id: Long) {
        dismissedImageId = id
        _uiState.update { it.copy(pendingImage = null) }
    }

    /** Re-evaluates the chip, e.g. when the keyboard is shown again after a screenshot was taken. */
    fun refreshPendingImage() {
        _uiState.update { it.copy(pendingImage = pendingImageFor(it.clipboardItems, it.fieldAcceptsImages)) }
    }

    /**
     * Imports the newest screenshot when the user opted in and granted media access.
     * Runs off the main thread; identical screenshots are only imported once.
     */
    fun checkForNewScreenshot() {
        val manager = clipboardManager ?: return
        if (!screenshotPasteEnabled) return
        val context = getApplication<Application>()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val shot = ScreenshotFinder.findRecent(context, PENDING_IMAGE_WINDOW_MS / 1000) ?: return@launch
            if (shot.mediaId == lastImportedScreenshotId) return@launch
            lastImportedScreenshotId = shot.mediaId
            manager.addImageFromUri(shot.uri)
        }
    }

    fun updateDraft(draft: String) {
        _uiState.update { it.copy(currentDraft = draft) }
    }

    fun updateInputType(inputType: Int) {
        _uiState.update { it.copy(inputType = inputType) }
    }

    fun onAppSwitch(targetPackage: String?) {
        cancelAIStreaming()
        _uiState.update {
            it.copy(
                targetPackageName = targetPackage,
                currentDraft = "",
                suggestions = emptyList(),
                isShifted = false,
                isCapsLocked = false,
                isSymbols = false,
                isSymbolsPage2 = false
            )
        }
    }

    fun updateSuggestions(words: List<String>) {
        _uiState.update { it.copy(suggestions = words) }
    }

    fun setSensitiveField(sensitive: Boolean) {
        _uiState.update { it.copy(isSensitiveField = sensitive) }
    }

    fun setAiUndoText(text: String?) {
        _uiState.update { it.copy(lastAiUndoText = text) }
    }

    fun toggleLiveTranslate() {
        _uiState.update { it.copy(liveTranslateEnabled = !it.liveTranslateEnabled) }
    }

    fun characterTyped() {
        _uiState.update { if (it.isCapsLocked) it else it.copy(isShifted = false) }
    }

    fun setAutoShift(shifted: Boolean) {
        _uiState.update { if (it.isCapsLocked) it else it.copy(isShifted = shifted) }
    }

    // ── State-mutating intent handlers ──────────────────────────────

    private var lastShiftTap = 0L
    fun toggleShift() {
        val now = SystemClock.uptimeMillis()
        _uiState.update {
            when {
                it.isCapsLocked -> it.copy(isShifted = false, isCapsLocked = false)
                it.isShifted && now - lastShiftTap < 350 -> it.copy(isShifted = true, isCapsLocked = true)
                else -> it.copy(isShifted = !it.isShifted, isCapsLocked = false)
            }
        }
        lastShiftTap = now
    }

    fun toggleSymbols() {
        _uiState.update { it.copy(isSymbols = !it.isSymbols, isSymbolsPage2 = false) }
    }

    fun switchSymbolsPage() {
        _uiState.update { it.copy(isSymbolsPage2 = !it.isSymbolsPage2) }
    }

    fun setOneHandedMode(mode: OneHandedMode) {
        _uiState.update { it.copy(oneHandedMode = mode) }
        val prefs = preferences ?: return
        viewModelScope.launch { prefs.setOneHandedMode(mode) }
    }

    fun cycleOneHandedMode() {
        val next = when (_uiState.value.oneHandedMode) {
            OneHandedMode.OFF -> OneHandedMode.RIGHT
            OneHandedMode.RIGHT -> OneHandedMode.LEFT
            OneHandedMode.LEFT -> OneHandedMode.OFF
        }
        setOneHandedMode(next)
    }

    fun toggleSplitLayout() {
        val nextForce = !_uiState.value.forceSplitKeyboard
        _uiState.update { it.copy(forceSplitKeyboard = nextForce, splitKeyboardOnFold = nextForce || it.splitKeyboardOnFold) }
        val prefs = preferences ?: return
        viewModelScope.launch { prefs.setForceSplitKeyboard(nextForce) }
    }

    fun refreshAiConfiguredStatus() {
        val storage = app?.secureKeyStorage ?: return
        val configured = storage.hasGeminiApiKey() || storage.hasApiKey()
        _uiState.update { it.copy(isAiConfigured = configured) }
    }

    fun openEmojiPicker() {
        _uiState.update { it.copy(mode = KeyboardMode.EmojiPickerMode) }
    }

    fun closeEmojiPicker() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun recordRecentEmoji(emoji: String) {
        _uiState.update { state ->
            val updated = (listOf(emoji) + state.recentEmojis.filter { it != emoji }).take(24)
            state.copy(recentEmojis = updated)
        }
    }

    fun openToneMenu(draft: String) {
        refreshAiConfiguredStatus()
        _uiState.update {
            it.copy(
                currentDraft = draft,
                mode = KeyboardMode.ToneQuickMode(draftText = draft)
            )
        }
    }

    fun closeToneMenu() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun quickFixGrammar(draft: String) {
        val instruction = "Fix all spelling, grammar, and punctuation mistakes in this message while keeping the exact meaning and casual/formal tone intact."
        startAIStreaming(instruction, draft)
    }

    fun openQuickSettings() {
        refreshAiConfiguredStatus()
        _uiState.update { it.copy(mode = KeyboardMode.QuickSettingsMode) }
    }

    fun closeQuickSettings() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun openQuickThemePicker() {
        _uiState.update { it.copy(mode = KeyboardMode.QuickThemeMode) }
    }

    fun closeQuickThemePicker() {
        _uiState.update { it.copy(mode = KeyboardMode.QuickSettingsMode) }
    }

    fun selectTheme(themeId: String) {
        val theme = KeyboardThemes.getTheme(themeId)
        _uiState.update { it.copy(currentTheme = theme) }
        val prefs = preferences ?: return
        viewModelScope.launch { prefs.setSelectedTheme(themeId) }
    }

    fun toggleAutoCapitalize() {
        val next = !_uiState.value.autoCapitalizeEnabled
        _uiState.update { it.copy(autoCapitalizeEnabled = next) }
        preferences?.let { p -> viewModelScope.launch { p.setAutoCapitalizeEnabled(next) } }
    }

    fun toggleVibrate() {
        val next = !_uiState.value.hapticEnabled
        _uiState.update { it.copy(hapticEnabled = next) }
        preferences?.let { p -> viewModelScope.launch { p.setHapticFeedbackEnabled(next) } }
    }

    fun toggleNumberRow() {
        val next = !_uiState.value.showNumberRow
        _uiState.update { it.copy(showNumberRow = next) }
        preferences?.let { p -> viewModelScope.launch { p.setShowNumberRow(next) } }
    }

    fun toggleKeyBorders() {
        val next = !_uiState.value.showKeyBorders
        _uiState.update { it.copy(showKeyBorders = next) }
        preferences?.let { p -> viewModelScope.launch { p.setShowKeyBorders(next) } }
    }

    fun toggleSuggestions() {
        val next = !_uiState.value.suggestionsEnabled
        _uiState.update { it.copy(suggestionsEnabled = next, suggestions = if (next) it.suggestions else emptyList()) }
        preferences?.let { p -> viewModelScope.launch { p.setSuggestionsEnabled(next) } }
    }

    fun toggleAutoCorrect() {
        val next = !_uiState.value.autoCorrectionEnabled
        _uiState.update { it.copy(autoCorrectionEnabled = next) }
        preferences?.let { p -> viewModelScope.launch { p.setAutoCorrectionEnabled(next) } }
    }

    fun toggleGlideTyping() {
        val next = !_uiState.value.glideTypingEnabled
        _uiState.update { it.copy(glideTypingEnabled = next) }
        preferences?.let { p -> viewModelScope.launch { p.setGlideTypingEnabled(next) } }
    }

    fun toggleEmojiKey() {
        val next = !_uiState.value.showEmojiKey
        _uiState.update { it.copy(showEmojiKey = next) }
        preferences?.let { p -> viewModelScope.launch { p.setShowEmojiKey(next) } }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = next) }
        preferences?.let { p -> viewModelScope.launch { p.setSoundFeedbackEnabled(next) } }
    }

    fun cycleKeyboardHeight() {
        val next = _uiState.value.keyboardHeightPreset.next()
        _uiState.update { it.copy(keyboardHeightPreset = next, keyboardHeightScale = next.multiplier) }
        preferences?.let { p ->
            viewModelScope.launch {
                p.setKeyboardHeightPreset(next)
                p.setKeyboardHeightScale(next.multiplier)
            }
        }
    }

    fun openResizeMode() {
        _uiState.update { it.copy(mode = KeyboardMode.ResizeMode) }
    }

    fun closeResizeMode() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun updateHeightScale(scale: Float) {
        val clamped = scale.coerceIn(0.75f, 1.50f)
        _uiState.update { it.copy(keyboardHeightScale = clamped) }
        preferences?.let { p -> viewModelScope.launch { p.setKeyboardHeightScale(clamped) } }
    }

    fun resetKeyboardSize() {
        _uiState.update { it.copy(keyboardHeightScale = 1.0f, keyboardHeightPreset = com.supakeyboard.neuralkey.data.preferences.KeyboardHeightPreset.NORMAL) }
        preferences?.let { p ->
            viewModelScope.launch {
                p.setKeyboardHeightScale(1.0f)
                p.setKeyboardHeightPreset(com.supakeyboard.neuralkey.data.preferences.KeyboardHeightPreset.NORMAL)
            }
        }
    }

    fun toggleFloatingMode() {
        val next = !_uiState.value.isFloatingMode
        _uiState.update { it.copy(isFloatingMode = next, mode = KeyboardMode.TypingMode()) }
        preferences?.let { p -> viewModelScope.launch { p.setFloatingMode(next) } }
    }

    fun updateFloatingPosition(x: Float, y: Float) {
        _uiState.update { it.copy(floatingOffsetXPx = x, floatingOffsetYPx = y) }
        preferences?.let { p -> viewModelScope.launch { p.setFloatingPosition(x, y) } }
    }

    fun openTextEditMode() {
        _uiState.update { it.copy(mode = KeyboardMode.TextEditMode(isSelecting = false)) }
    }

    fun closeTextEditMode() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun toggleTextEditSelecting() {
        _uiState.update { state ->
            val curr = state.mode as? KeyboardMode.TextEditMode ?: return@update state
            state.copy(mode = curr.copy(isSelecting = !curr.isSelecting))
        }
    }

    fun toggleDoubleSpacePeriod() {
        val next = !_uiState.value.doubleSpacePeriodEnabled
        _uiState.update { it.copy(doubleSpacePeriodEnabled = next) }
        preferences?.let { p -> viewModelScope.launch { p.setDoubleSpacePeriodEnabled(next) } }
    }

    fun toggleKeyPreviewPopup() {
        val next = !_uiState.value.showKeyPreviewPopup
        _uiState.update { it.copy(showKeyPreviewPopup = next) }
        preferences?.let { p -> viewModelScope.launch { p.setShowKeyPreviewPopup(next) } }
    }

    fun toggleKeyMemory() {
        val next = !_uiState.value.keyMemoryEnabled
        _uiState.update { it.copy(keyMemoryEnabled = next) }
        runCatching { NeuralKeyApplication.instance.suggestionEngine?.keyMemoryEnabled = next }
        preferences?.let { p -> viewModelScope.launch { p.setKeyMemoryEnabled(next) } }
    }

    fun toggleNextWordPrediction() {
        val next = !_uiState.value.nextWordPredictionEnabled
        _uiState.update { it.copy(nextWordPredictionEnabled = next) }
        runCatching { NeuralKeyApplication.instance.suggestionEngine?.nextWordPredictionEnabled = next }
        preferences?.let { p -> viewModelScope.launch { p.setNextWordPredictionEnabled(next) } }
    }

    fun openFancyFontPanel() {
        _uiState.update { it.copy(mode = KeyboardMode.FancyFontMode) }
    }

    fun closeFancyFontPanel() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun selectFancyFont(style: FancyFontStyle) {
        _uiState.update { it.copy(activeFontStyle = style, mode = KeyboardMode.TypingMode()) }
    }

    fun openLanguagePicker() {
        _uiState.update { it.copy(mode = KeyboardMode.LanguagePickerMode) }
    }

    fun closeLanguagePicker() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun selectLanguage(code: String) {
        val normalized = code.trim().lowercase(java.util.Locale.ROOT)
        _uiState.update { state ->
            state.copy(
                activeLanguageCode = normalized,
                secondaryLanguageCode = if (state.secondaryLanguageCode == normalized) null else state.secondaryLanguageCode,
                mode = KeyboardMode.TypingMode()
            )
        }
        preferences?.let { p -> viewModelScope.launch { p.setActiveLanguageCode(normalized) } }
    }

    fun enableAndSelectLanguage(code: String) {
        val normalized = code.trim().lowercase(java.util.Locale.ROOT)
        if (normalized.isEmpty()) return
        _uiState.update {
            it.copy(
                enabledLanguageCodes = it.enabledLanguageCodes + normalized + "en",
                activeLanguageCode = normalized,
                secondaryLanguageCode = if (it.secondaryLanguageCode == normalized) null else it.secondaryLanguageCode,
                mode = KeyboardMode.TypingMode()
            )
        }
        preferences?.let { p ->
            viewModelScope.launch {
                p.enableLanguage(normalized)
                p.setActiveLanguageCode(normalized)
            }
        }
    }

    fun toggleMixedLanguage(code: String) {
        val normalized = code.trim().lowercase(java.util.Locale.ROOT)
        if (normalized.isEmpty()) return
        val current = _uiState.value
        if (normalized == current.activeLanguageCode) return
        val nextSecondary = if (current.secondaryLanguageCode == normalized) null else normalized
        _uiState.update {
            it.copy(
                enabledLanguageCodes = if (nextSecondary != null) it.enabledLanguageCodes + nextSecondary + "en" else it.enabledLanguageCodes,
                secondaryLanguageCode = nextSecondary,
                mode = KeyboardMode.TypingMode()
            )
        }
        preferences?.let { p ->
            viewModelScope.launch {
                p.setSecondaryLanguageCode(nextSecondary)
            }
        }
    }

    fun cycleEnabledLanguage(): String? {
        val state = _uiState.value
        val ordered = com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
            .allLanguages(state.customLanguages)
            .map { it.code }
            .filter { it in state.enabledLanguageCodes }
        if (ordered.size <= 1) return null
        val idx = ordered.indexOf(state.activeLanguageCode)
        val next = ordered[(idx + 1) % ordered.size]
        selectLanguage(next)
        return next
    }

    fun openAIMenu(draft: String) {
        _uiState.update {
            it.copy(
                currentDraft = draft,
                mode = KeyboardMode.AIMenuMode(draftText = draft, actions = it.userPrompts)
            )
        }
    }

    fun closeAIMenu() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun triggerAIAction(prompt: UserPromptEntity, fallbackDraft: String) {
        val draft = _uiState.value.currentDraft.ifBlank { fallbackDraft }
        startAIStreaming(prompt.promptInstruction, draft)
    }

    fun triggerCustomPrompt(customInstruction: String, fallbackDraft: String) {
        val draft = _uiState.value.currentDraft.ifBlank { fallbackDraft }
        startAIStreaming(customInstruction, draft)
    }

    /**
     * Triggers Ghost-Text Inline AI Completion tailored to the active app's persona.
     */
    fun triggerGhostCompletion(fallbackDraft: String) {
        val draft = _uiState.value.currentDraft.ifBlank { fallbackDraft }
        val instruction = AppPersonaEngine.buildGhostCompletionInstruction(_uiState.value.targetPackageName)
        startAIStreaming(instruction, draft)
    }

    // ── Smart Clipboard Time-Machine & AI Context Fusion ────────────

    fun openClipboardFusion(draft: String) {
        clipboardManager?.syncFromSystemClipboard()
        _uiState.update {
            it.copy(
                currentDraft = draft,
                mode = KeyboardMode.ClipboardFusionMode(draftText = draft)
            )
        }
    }

    fun closeClipboardFusion() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun recordCopiedText(text: String) {
        clipboardManager?.addClip(text)
    }

    fun togglePinClipboardItem(id: Long) {
        clipboardManager?.togglePin(id)
    }

    fun deleteClipboardItem(id: Long) {
        clipboardManager?.deleteClip(id)
    }

    fun clearUnpinnedClipboard() {
        clipboardManager?.clearUnpinned()
    }

    fun replyToClipboardItem(clipText: String, fallbackDraft: String) {
        val draft = _uiState.value.currentDraft.ifBlank { fallbackDraft }
        val (instruction, fusedPayload) = ClipboardHistoryManager.buildContextFusionReplyPayload(clipText, draft)
        startAIStreaming(instruction, fusedPayload)
    }

    fun summarizeClipboardItem(clipText: String) {
        startAIStreaming(
            promptInstruction = "Summarize this copied clipboard text into 3 concise, high-signal bullet points.",
            draftText = clipText
        )
    }

    fun translateClipboardItem(clipText: String) {
        startAIStreaming(
            promptInstruction = "Translate this copied clipboard text into fluent, natural English (or Spanish if already in English).",
            draftText = clipText
        )
    }

    // ── Multi-Model Arena Split-Compare ─────────────────────────────

    fun openAndRunModelArena(
        fallbackDraft: String,
        instruction: String = "Polish, improve clarity, and make this text shine while preserving its core intent.",
        overrideModelAId: String? = null,
        overrideModelBId: String? = null
    ) {
        val state = _uiState.value
        val draft = state.currentDraft.ifBlank { fallbackDraft }
        val modelAId = overrideModelAId ?: state.activeModel?.id ?: "google/gemini-2.5-flash"
        val modelBId = overrideModelBId ?: state.pinnedModels.firstOrNull { it.id != modelAId }?.id
            ?: if (modelAId == "meta-llama/llama-3.3-70b-instruct") "mistralai/mistral-7b-instruct:free"
            else "meta-llama/llama-3.3-70b-instruct"

        val modelAName = state.availableModels.firstOrNull { it.id == modelAId }?.name
            ?: modelAId.substringAfterLast('/')
        val modelBName = state.availableModels.firstOrNull { it.id == modelBId }?.name
            ?: modelBId.substringAfterLast('/')

        cancelAIStreaming()

        _uiState.update {
            it.copy(
                currentDraft = draft,
                mode = KeyboardMode.ArenaCompareMode(
                    originalText = draft,
                    instruction = instruction,
                    modelAId = modelAId,
                    modelAName = modelAName,
                    modelBId = modelBId,
                    modelBName = modelBName
                )
            )
        }

        val repo = repository ?: return
        val startMs = SystemClock.elapsedRealtime()

        arenaJobA = viewModelScope.launch {
            try {
                repo.streamModelDirect(
                    modelId = modelAId,
                    promptInstruction = instruction,
                    draftText = draft,
                    targetPackageName = state.targetPackageName
                ).collect { token ->
                    _uiState.update { s ->
                        val arena = s.mode as? KeyboardMode.ArenaCompareMode ?: return@update s
                        s.copy(
                            mode = arena.copy(
                                modelAText = arena.modelAText + token,
                                modelALatencyMs = SystemClock.elapsedRealtime() - startMs
                            )
                        )
                    }
                }
                _uiState.update { s ->
                    val arena = s.mode as? KeyboardMode.ArenaCompareMode ?: return@update s
                    s.copy(
                        mode = arena.copy(
                            modelAStreaming = false,
                            modelALatencyMs = SystemClock.elapsedRealtime() - startMs
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { s ->
                    val arena = s.mode as? KeyboardMode.ArenaCompareMode ?: return@update s
                    s.copy(
                        mode = arena.copy(
                            modelAStreaming = false,
                            modelAError = e.localizedMessage ?: "Model A failed"
                        )
                    )
                }
            }
        }

        arenaJobB = viewModelScope.launch {
            try {
                repo.streamModelDirect(
                    modelId = modelBId,
                    promptInstruction = instruction,
                    draftText = draft,
                    targetPackageName = state.targetPackageName
                ).collect { token ->
                    _uiState.update { s ->
                        val arena = s.mode as? KeyboardMode.ArenaCompareMode ?: return@update s
                        s.copy(
                            mode = arena.copy(
                                modelBText = arena.modelBText + token,
                                modelBLatencyMs = SystemClock.elapsedRealtime() - startMs
                            )
                        )
                    }
                }
                _uiState.update { s ->
                    val arena = s.mode as? KeyboardMode.ArenaCompareMode ?: return@update s
                    s.copy(
                        mode = arena.copy(
                            modelBStreaming = false,
                            modelBLatencyMs = SystemClock.elapsedRealtime() - startMs
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { s ->
                    val arena = s.mode as? KeyboardMode.ArenaCompareMode ?: return@update s
                    s.copy(
                        mode = arena.copy(
                            modelBStreaming = false,
                            modelBError = e.localizedMessage ?: "Model B failed"
                        )
                    )
                }
            }
        }
    }

    // ── Whisper / Scribe v2 / Multimodal Voice-to-Action ────────────

    fun openVoiceAction() {
        _uiState.update {
            it.copy(mode = KeyboardMode.VoiceActionMode())
        }
    }

    fun closeVoiceAction() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun selectVoiceModel(modelId: String) {
        _uiState.update { it.copy(selectedVoiceModelId = modelId) }
        val prefs = preferences ?: return
        viewModelScope.launch {
            prefs.setSelectedVoiceModelId(modelId)
        }
    }

    fun processVoiceTranscript(transcript: String, transformMode: VoiceTransformMode) {
        val cleaned = VoiceAudioEngine.cleanRepetitiveSpeech(transcript)
        if (cleaned.isBlank()) return
        startAIStreaming(
            promptInstruction = transformMode.instruction.ifBlank {
                "Polish punctuation and capitalization while preserving exact wording."
            },
            draftText = cleaned
        )
    }

    fun processVoiceAudioWav(base64Wav: String, transformMode: VoiceTransformMode) {
        val repo = repository ?: return
        lastAIRequest = LastAIRequest.VoiceWav(base64Wav, transformMode)
        val selectedVoiceId = _uiState.value.selectedVoiceModelId
        val voiceModelName = _uiState.value.availableVoiceModels
            .firstOrNull { it.id == selectedVoiceId }?.name
            ?: selectedVoiceId.substringAfterLast('/')
        _uiState.update {
            it.copy(
                mode = KeyboardMode.AIStreamingMode(
                    originalText = "[Voice Recording]",
                    streamedText = "",
                    isStreaming = true,
                    modelUsed = voiceModelName,
                    canRetry = true
                )
            )
        }
        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            try {
                repo.streamVoiceAudioAction(
                    base64AudioWav = base64Wav,
                    voiceInstruction = transformMode.instruction,
                    targetPackageName = _uiState.value.targetPackageName,
                    preferredVoiceModelId = selectedVoiceId
                ).collect { token ->
                    _uiState.update { state ->
                        val currentStream = state.mode as? KeyboardMode.AIStreamingMode
                        if (currentStream != null) {
                            state.copy(mode = currentStream.copy(streamedText = currentStream.streamedText + token))
                        } else state
                    }
                }
                _uiState.update { state ->
                    val currentStream = state.mode as? KeyboardMode.AIStreamingMode
                    if (currentStream != null) {
                        state.copy(mode = currentStream.copy(isStreaming = false))
                    } else state
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    val currentStream = state.mode as? KeyboardMode.AIStreamingMode
                    if (currentStream != null) {
                        state.copy(
                            mode = currentStream.copy(
                                isStreaming = false,
                                error = e.localizedMessage ?: "Voice AI processing failed"
                            )
                        )
                    } else state
                }
            }
        }
    }

    // ── Internet-Wide GIF & Sticker Studio ──────────────────────────

    fun openGifStickerSearch(
        initialQuery: String = "",
        category: MediaTabCategory = MediaTabCategory.GIFS
    ) {
        _uiState.update {
            it.copy(
                mode = KeyboardMode.GifStickerMode(
                    initialQuery = initialQuery,
                    initialCategory = category
                )
            )
        }
    }

    fun closeGifStickerSearch() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    /**
     * Re-runs the most recent AI / Voice-to-Action request (same instruction, same input) so the user
     * can get a fresh variation or recover from a transient provider error with a single tap.
     */
    fun retryAIStreaming() {
        val current = _uiState.value.mode as? KeyboardMode.AIStreamingMode ?: return
        if (current.isStreaming) return
        when (val request = lastAIRequest) {
            is LastAIRequest.Text -> startAIStreaming(request.instruction, request.draft)
            is LastAIRequest.VoiceWav -> processVoiceAudioWav(request.base64Wav, request.mode)
            null -> Unit
        }
    }

    fun commitAIResult() {
        lastAIRequest = null
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun cancelAIStreaming() {
        lastAIRequest = null
        streamingJob?.cancel()
        streamingJob = null
        arenaJobA?.cancel()
        arenaJobA = null
        arenaJobB?.cancel()
        arenaJobB = null
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun openModelPicker() {
        _uiState.update { it.copy(mode = KeyboardMode.ModelPickerMode()) }
    }

    fun closeModelPicker() {
        _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
    }

    fun selectModel(modelId: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.setActiveModel(modelId)
            _uiState.update { it.copy(mode = KeyboardMode.TypingMode()) }
        }
    }

    fun updateModelSearch(query: String) {
        val currentMode = _uiState.value.mode
        if (currentMode is KeyboardMode.ModelPickerMode) {
            _uiState.update { it.copy(mode = currentMode.copy(searchQuery = query)) }
        }
    }

    fun toggleFreeModelsOnly() {
        val prefs = preferences ?: return
        viewModelScope.launch {
            val current = _uiState.value.freeModelsOnly
            prefs.setFreeModelsOnly(!current)
        }
    }

    fun updateTargetContext(packageName: String?, imeAction: Int) {
        _uiState.update {
            it.copy(
                targetPackageName = packageName,
                imeAction = imeAction
            )
        }
    }

    fun draftChanged(draftText: String) {
        _uiState.update { it.copy(currentDraft = draftText) }
    }

    // ── AI Streaming ─────────────────────────────────────────────────

    fun startAIStreaming(promptInstruction: String, draftText: String) {
        val repo = repository ?: return
        refreshAiConfiguredStatus()
        val stateSnap = _uiState.value
        val modelName = if (stateSnap.aiProvider == AiProvider.GEMINI_DIRECT) {
            GeminiApiClient.CURATED_MODELS.firstOrNull { it.id == stateSnap.geminiModelId }?.displayName
                ?: "Gemini 2.5 Flash"
        } else {
            stateSnap.activeModel?.name ?: "AI"
        }
        lastAIRequest = LastAIRequest.Text(promptInstruction, draftText)
        _uiState.update {
            it.copy(
                mode = KeyboardMode.AIStreamingMode(
                    originalText = draftText,
                    streamedText = "",
                    isStreaming = true,
                    modelUsed = modelName,
                    canRetry = true
                )
            )
        }

        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            try {
                repo.streamAIAction(
                    promptInstruction = promptInstruction,
                    draftText = draftText,
                    targetPackageName = _uiState.value.targetPackageName
                ).collect { token ->
                    _uiState.update { state ->
                        val currentStream = state.mode as? KeyboardMode.AIStreamingMode
                        if (currentStream != null) {
                            state.copy(
                                mode = currentStream.copy(
                                    streamedText = currentStream.streamedText + token
                                )
                            )
                        } else state
                    }
                }

                _uiState.update { state ->
                    val currentStream = state.mode as? KeyboardMode.AIStreamingMode
                    if (currentStream != null) {
                        state.copy(mode = currentStream.copy(isStreaming = false))
                    } else state
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Streaming error", e)
                _uiState.update { state ->
                    val currentStream = state.mode as? KeyboardMode.AIStreamingMode
                    if (currentStream != null) {
                        state.copy(
                            mode = currentStream.copy(
                                isStreaming = false,
                                error = e.localizedMessage ?: "Inference failed"
                            )
                        )
                    } else state
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        streamingJob?.cancel()
        streamingJob = null
        arenaJobA?.cancel()
        arenaJobA = null
        arenaJobB?.cancel()
        arenaJobB = null
    }

    companion object {
        private const val TAG = "KeyboardViewModel"

        /** How long a freshly copied image / screenshot stays offered as a one-tap chip. */
        const val PENDING_IMAGE_WINDOW_MS = 2 * 60 * 1000L
    }
}
