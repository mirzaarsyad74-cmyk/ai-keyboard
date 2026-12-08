package com.supakeyboard.neuralkey.ime

import android.os.Bundle
import android.util.Log
import android.util.Size
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InlineSuggestionsRequest
import android.view.inputmethod.InlineSuggestionsResponse
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.inline.InlineContentView
import android.widget.inline.InlinePresentationSpec
import androidx.autofill.inline.UiVersions
import androidx.autofill.inline.v1.InlineSuggestionUi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.supakeyboard.neuralkey.NeuralKeyApplication
import com.supakeyboard.neuralkey.ime.clipboard.ImagePasteResult
import com.supakeyboard.neuralkey.ime.lifecycle.LifecycleInputMethodService
import com.supakeyboard.neuralkey.ime.media.GifStickerRepository
import com.supakeyboard.neuralkey.ime.media.MediaCommitResult
import com.supakeyboard.neuralkey.ime.media.MediaTabCategory
import com.supakeyboard.neuralkey.ime.mvi.AICommitAction
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardMode
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.mvi.VoiceTransformMode
import com.supakeyboard.neuralkey.ime.slash.SlashCommandEngine
import com.supakeyboard.neuralkey.ime.typing.FancyFontEngine
import com.supakeyboard.neuralkey.ime.typing.FancyFontStyle
import com.supakeyboard.neuralkey.ime.typing.InputFieldPolicy
import com.supakeyboard.neuralkey.ime.typing.TypingController
import com.supakeyboard.neuralkey.ime.typing.TypingEditor
import com.supakeyboard.neuralkey.ime.ui.ImeInsetsHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Core NeuralKey Input Method Service.
 * Hosts Jetpack Compose via [LifecycleInputMethodService] with full lifecycle integration.
 * State management is delegated to [KeyboardViewModel].
 */
class NeuralKeyInputMethodService : LifecycleInputMethodService() {

    private val viewModel by lazy {
        ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        )[KeyboardViewModel::class.java]
    }
    val uiState: StateFlow<KeyboardUiState> get() = viewModel.uiState

    private val typing = TypingController(
        engine = { activeSuggestionEngine() },
        secondaryEngine = { secondarySuggestionEngine() }
    )

    private fun engineForLanguage(code: String): com.supakeyboard.neuralkey.ime.typing.SuggestionEngine? {
        val app = application as NeuralKeyApplication
        return if (code.equals("en", ignoreCase = true)) {
            app.suggestionEngine ?: app.dictionaryManager.getEngine("en")
        } else {
            app.dictionaryManager.getEngine(code)
        }
    }

    private fun activeSuggestionEngine(): com.supakeyboard.neuralkey.ime.typing.SuggestionEngine? {
        val code = viewModel.uiState.value.activeLanguageCode
        return engineForLanguage(code) ?: engineForLanguage("en")
    }

    private fun secondarySuggestionEngine(): com.supakeyboard.neuralkey.ime.typing.SuggestionEngine? {
        val state = viewModel.uiState.value
        val explicitSecondary = state.secondaryLanguageCode
            ?.takeIf { it.isNotBlank() && !it.equals(state.activeLanguageCode, ignoreCase = true) }
        if (explicitSecondary != null) {
            return engineForLanguage(explicitSecondary)
        }
        if (!state.bilingualSuggestionsEnabled) return null
        val fallbackCode = if (!state.activeLanguageCode.equals("en", ignoreCase = true)) {
            "en"
        } else {
            state.enabledLanguageCodes.firstOrNull { !it.equals("en", ignoreCase = true) }
        } ?: return null
        return engineForLanguage(fallbackCode)
    }
    private var suggestionJob: Job? = null
    private var inputActive = false
    private var inputHost: ImeInsetsHost? = null
    private val floatingBoundsRect = android.graphics.Rect()
    private var lastSpaceTapMs = 0L
    private val _inlineAutofillViews = MutableStateFlow<List<InlineContentView>>(emptyList())
    private var inlineRequestGen = 0L

    private class ConnectionEditor(private val ic: InputConnection) : TypingEditor {
        override fun beforeCursor(limit: Int) = ic.getTextBeforeCursor(limit, 0)?.toString().orEmpty()
        override fun afterCursor(limit: Int) = ic.getTextAfterCursor(limit, 0)?.toString().orEmpty()
        override fun hasSelection() = !ic.getSelectedText(0).isNullOrEmpty()
        override fun commit(text: String) { ic.commitText(text, 1) }
        override fun deleteBefore(length: Int) { ic.deleteSurroundingText(length, 0) }
        override fun deleteSelection() { ic.commitText("", 1) }
        override fun batch(block: () -> Unit) {
            ic.beginBatchEdit()
            try { block() } finally { ic.endBatchEdit() }
        }
    }

    // Keep the host editor visible in landscape and split-screen as well.
    override fun onEvaluateFullscreenMode() = false

    override fun onConfigureWindow(win: Window, isFullscreen: Boolean, isCandidatesOnly: Boolean) {
        super.onConfigureWindow(win, isFullscreen, isCandidatesOnly)
        win.setDecorFitsSystemWindows(false)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        inputHost?.refreshInsets()
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        if (viewModel.uiState.value.isFloatingMode) {
            val host = inputHost
            if (host != null && floatingBoundsRect.width() > 0 && floatingBoundsRect.height() > 0) {
                outInsets.contentTopInsets = host.height
                outInsets.visibleTopInsets = host.height
                outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
                outInsets.touchableRegion.set(floatingBoundsRect)
            }
        }
    }

    override fun onCreateInputView(): View {
        val host = ImeInsetsHost(this)
        inputHost = host
        attachViewTreeOwners(host)
        val content = try {
            ComposeView(this).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                attachViewTreeOwners(this)
                setViewCompositionStrategy(
                    ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool
                )
                setContent {
                    MaterialTheme(
                        colorScheme = darkColorScheme(
                            primary = Color(0xFF7C4DFF),
                            secondary = Color(0xFF00E5FF),
                            background = Color(0xFF141416),
                            surface = Color(0xFF1E1E1E)
                        )
                    ) {
                        val state by uiState.collectAsState()
                        val inlineViews by _inlineAutofillViews.collectAsState()
                        com.supakeyboard.neuralkey.ime.ui.KeyboardRootView(
                            uiState = state,
                            onIntent = ::processIntent,
                            inlineAutofillViews = inlineViews,
                            onFloatingBoundsChanged = { rect ->
                                if (floatingBoundsRect != rect) {
                                    floatingBoundsRect.set(rect)
                                    inputHost?.post { inputHost?.requestLayout() }
                                }
                            }
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create Compose input view, falling back to simple view", e)
            createFallbackInputView()
        }
        host.addView(content)
        return host
    }

    private fun createFallbackInputView(): View {
        val context = this
        return android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.parseColor("#1E1E1E"))
            val padding = (16 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
            addView(android.widget.TextView(context).apply {
                text = "Ai Keyboard\n\nFailed to initialize. Please restart the app."
                setTextColor(android.graphics.Color.WHITE)
                textSize = 16f
                gravity = android.view.Gravity.CENTER
            })
        }
    }

    override fun onStartInput(info: EditorInfo?, restarting: Boolean) {
        super.onStartInput(info, restarting)
        inputActive = true
        inlineRequestGen++
        _inlineAutofillViews.value = emptyList()
        typing.reset()
        suggestionJob?.cancel()
        viewModel.onAppSwitch(info?.packageName)
        viewModel.updateInputContext(info?.packageName, info)
        viewModel.updateInputType(info?.inputType ?: 0)
        viewModel.setSensitiveField(InputFieldPolicy.isSensitive(info?.inputType ?: 0))
        runCatching { (application as NeuralKeyApplication).clipboardHistoryManager.syncFromSystemClipboard() }
        updateDraftAfterEdit()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        inputHost?.refreshInsets()
        runCatching { (application as NeuralKeyApplication).clipboardHistoryManager.syncFromSystemClipboard() }
        viewModel.refreshAiConfiguredStatus()
        viewModel.checkForNewScreenshot()
        viewModel.refreshPendingImage()
        updateDraftAfterEdit()
        refreshAutoCapitalizeState()
    }

    override fun onCreateInlineSuggestionsRequest(uiExtras: Bundle): InlineSuggestionsRequest? {
        val density = resources.displayMetrics.density
        val minW = (96f * density).roundToInt()
        val minH = (32f * density).roundToInt()
        val maxW = (320f * density).roundToInt()
        val maxH = (40f * density).roundToInt()
        val stylesBundle = UiVersions.newStylesBuilder()
            .addStyle(InlineSuggestionUi.newStyleBuilder().build())
            .build()
        val spec = InlinePresentationSpec.Builder(Size(minW, minH), Size(maxW, maxH))
            .setStyle(stylesBundle)
            .build()
        return InlineSuggestionsRequest.Builder(listOf(spec))
            .setMaxSuggestionCount(5)
            .build()
    }

    override fun onInlineSuggestionsResponse(response: InlineSuggestionsResponse): Boolean {
        val suggestions = response.inlineSuggestions
        val gen = inlineRequestGen
        _inlineAutofillViews.value = emptyList()
        if (suggestions.isEmpty()) return false
        val density = resources.displayMetrics.density
        val chipSize = Size((180f * density).roundToInt(), (36f * density).roundToInt())
        val mainExecutor = androidx.core.content.ContextCompat.getMainExecutor(this)
        suggestions.take(5).forEach { suggestion ->
            runCatching {
                suggestion.inflate(this, chipSize, mainExecutor) { contentView ->
                    if (contentView != null && gen == inlineRequestGen) {
                        _inlineAutofillViews.value = _inlineAutofillViews.value + contentView
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to inflate inline autofill suggestion", err)
            }
        }
        return true
    }

    override fun onDestroy() {
        inputHost = null
        super.onDestroy()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        suggestionJob?.cancel()
        typing.reset()
        viewModel.cancelAIStreaming()
        viewModel.updateSuggestions(emptyList())
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        inputActive = false
        inlineRequestGen++
        _inlineAutofillViews.value = emptyList()
        suggestionJob?.cancel()
        typing.reset()
        viewModel.cancelAIStreaming()
        viewModel.updateDraft("")
        viewModel.updateSuggestions(emptyList())
        super.onFinishInput()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        currentInputConnection?.let { typing.selectionChanged(ConnectionEditor(it)) }
        updateDraftAfterEdit()
    }

    /**
     * Extracts the user's current draft from the active InputConnection.
     */
    fun extractCurrentDraft(): String {
        if (viewModel.uiState.value.isSensitiveField) return ""
        val ic = currentInputConnection ?: return ""
        return try {
            ic.getSelectedText(0)?.toString()?.takeIf { it.isNotEmpty() }
                ?: ic.getTextBeforeCursor(MAX_DRAFT_LENGTH, 0)?.toString().orEmpty()
        } catch (_: RuntimeException) { "" }
    }

    fun processIntent(intent: KeyboardIntent) {
        val sensitiveBlocked = viewModel.uiState.value.isSensitiveField && (
            intent is KeyboardIntent.OpenAIMenu ||
                intent is KeyboardIntent.TriggerAIAction ||
                intent is KeyboardIntent.TriggerCustomPrompt ||
                intent is KeyboardIntent.TriggerGhostCompletion ||
                intent is KeyboardIntent.OpenClipboardFusion ||
                intent is KeyboardIntent.OpenModelArena ||
                intent is KeyboardIntent.OpenVoiceAction ||
                intent is KeyboardIntent.OpenGifStickerSearch
            )
        if (sensitiveBlocked) return

        when (intent) {
            is KeyboardIntent.KeyPress -> {
                playKeySoundIfEnabled()
                currentInputConnection?.let { ic ->
                    val state = viewModel.uiState.value
                    val allowsAssistance = InputFieldPolicy.allowsSuggestions(state.inputType)
                    val editor = ConnectionEditor(ic)

                    // Double-space period (Gboard-style: tap Space twice quickly -> ". ")
                    if (intent.char == " ") {
                        val now = android.os.SystemClock.uptimeMillis()
                        if (state.doubleSpacePeriodEnabled && allowsAssistance && !state.isSensitiveField &&
                            now - lastSpaceTapMs in 1..450
                        ) {
                            val beforeTwo = editor.beforeCursor(2)
                            if (beforeTwo.length == 2 && beforeTwo[1] == ' ' && beforeTwo[0].isLetterOrDigit()) {
                                lastSpaceTapMs = 0L
                                typing.reset()
                                editor.batch {
                                    editor.deleteBefore(1)
                                    editor.commit(". ")
                                }
                                refreshAutoCapitalizeState()
                                updateDraftAfterEdit()
                                return
                            }
                        }
                        lastSpaceTapMs = now
                    } else {
                        lastSpaceTapMs = 0L
                    }

                    // Check instant offline slash macro expansion on Space (e.g. /date, /time, /shrug, /calc 12*4)
                    if (intent.char == " " && allowsAssistance && !state.isSensitiveField) {
                        val before = editor.beforeCursor(256)
                        val latestClip = (application as? NeuralKeyApplication)?.clipboardHistoryManager?.latestClipText()
                        val expanded = SlashCommandEngine.evaluateOfflineMacro(before, latestClip)
                        if (expanded != null && expanded != before) {
                            typing.reset()
                            editor.batch {
                                editor.deleteBefore(before.length)
                                editor.commit("$expanded ")
                            }
                            updateDraftAfterEdit()
                            return
                        }
                        if (state.personalSnippets.isNotEmpty()) {
                            val lastToken = before.substringAfterLast(' ').substringAfterLast('\n')
                            val snippetExpansion = state.personalSnippets[lastToken]
                                ?: state.personalSnippets.entries.firstOrNull { it.key.equals(lastToken, ignoreCase = true) }?.value
                            if (!snippetExpansion.isNullOrEmpty()) {
                                typing.reset()
                                editor.batch {
                                    editor.deleteBefore(lastToken.length)
                                    editor.commit("$snippetExpansion ")
                                }
                                updateDraftAfterEdit()
                                return
                            }
                        }
                    }

                    val styledText = if (state.activeFontStyle != FancyFontStyle.NORMAL &&
                        allowsAssistance && !state.isSensitiveField
                    ) {
                        FancyFontEngine.transform(intent.char, state.activeFontStyle)
                    } else {
                        intent.char
                    }
                    val useAutoCorrect = state.autoCorrectionEnabled && allowsAssistance &&
                        state.activeFontStyle == FancyFontStyle.NORMAL

                    typing.type(
                        editor = editor,
                        text = styledText,
                        autoCorrect = useAutoCorrect,
                        learnMemory = state.keyMemoryEnabled && allowsAssistance && state.activeFontStyle == FancyFontStyle.NORMAL
                    )
                }
                if (intent.char.any { it.isLetter() }) viewModel.characterTyped()
                if (intent.char == " " || intent.char in ".!?\n") refreshAutoCapitalizeState()
                updateDraftAfterEdit()
            }
            is KeyboardIntent.GlideTypingPath -> {
                val state = viewModel.uiState.value
                val allowsAssistance = InputFieldPolicy.allowsSuggestions(state.inputType)
                if (state.glideTypingEnabled && allowsAssistance && !state.isSensitiveField) {
                    currentInputConnection?.let { ic ->
                        val candidates = typing.glide(
                            editor = ConnectionEditor(ic),
                            rawPath = intent.rawKeySequence,
                            learnMemory = state.keyMemoryEnabled
                        )
                        viewModel.characterTyped()
                        updateDraftAfterEdit()
                        if (candidates.isNotEmpty() && state.suggestionsEnabled) {
                            viewModel.updateSuggestions(candidates)
                        }
                    }
                }
            }
            is KeyboardIntent.KeyCodePress -> {
                typing.reset()
                if (intent.primaryCode == KeyEvent.KEYCODE_ENTER && !viewModel.uiState.value.isSensitiveField) {
                    val ic = currentInputConnection
                    if (ic != null) {
                        val editor = ConnectionEditor(ic)
                        val before = editor.beforeCursor(512)
                        val latestClip = (application as? NeuralKeyApplication)?.clipboardHistoryManager?.latestClipText()
                        // 1. Check /gif or /sticker slash command on Enter
                        val trimmedBefore = before.trim()
                        if (trimmedBefore.startsWith("/gif", ignoreCase = true) ||
                            trimmedBefore.startsWith("/sticker", ignoreCase = true)
                        ) {
                            val isSticker = trimmedBefore.startsWith("/sticker", ignoreCase = true)
                            val query = trimmedBefore.substringAfter(" ", "").trim()
                            editor.batch {
                                editor.deleteBefore(before.length)
                            }
                            updateDraftAfterEdit()
                            viewModel.openGifStickerSearch(
                                initialQuery = query,
                                category = if (isSticker) MediaTabCategory.STICKERS else MediaTabCategory.GIFS
                            )
                            return
                        }
                        // 2. Offline macro evaluation on Enter (e.g. /calc (150 * 4) / 2)
                        val expandedMacro = SlashCommandEngine.evaluateOfflineMacro(before, latestClip)
                        if (expandedMacro != null && expandedMacro != before) {
                            editor.batch {
                                editor.deleteBefore(before.length)
                                editor.commit(expandedMacro)
                            }
                            updateDraftAfterEdit()
                            return
                        }
                        // 2. AI slash command evaluation on Enter (e.g. /email ask team to move sync)
                        val aiSlash = SlashCommandEngine.parseAISlashCommand(before)
                        if (aiSlash != null) {
                            editor.batch {
                                editor.deleteBefore(before.length)
                                editor.commit(aiSlash.cleanedDraft)
                            }
                            updateDraftAfterEdit()
                            viewModel.triggerCustomPrompt(aiSlash.aiInstruction, aiSlash.cleanedDraft)
                            return
                        }
                    }
                }
                if (intent.primaryCode != KeyEvent.KEYCODE_ENTER || !sendDefaultEditorAction(true)) {
                    sendDownUpKeyEvents(intent.primaryCode)
                }
                updateDraftAfterEdit()
            }
            is KeyboardIntent.TextCommit -> {
                typing.reset()
                currentInputConnection?.commitText(intent.text, 1)
                updateDraftAfterEdit()
            }
            is KeyboardIntent.DeleteBackwards -> {
                playKeySoundIfEnabled()
                currentInputConnection?.let { typing.backspace(ConnectionEditor(it)) }
                updateDraftAfterEdit()
                refreshAutoCapitalizeState()
            }
            is KeyboardIntent.AcceleratedDelete -> {
                if (intent.isWordMode) {
                    deleteWordBeforeCursor()
                } else {
                    currentInputConnection?.let { typing.backspace(ConnectionEditor(it)) }
                }
                updateDraftAfterEdit()
            }
            is KeyboardIntent.SelectSuggestion -> {
                val state = viewModel.uiState.value
                val allowsAssistance = InputFieldPolicy.allowsSuggestions(state.inputType)
                if (state.suggestionsEnabled && allowsAssistance) {
                    currentInputConnection?.let {
                        typing.choose(
                            editor = ConnectionEditor(it),
                            suggestion = intent.word,
                            candidates = state.suggestions,
                            learnMemory = state.keyMemoryEnabled && allowsAssistance
                        )
                    }
                    updateDraftAfterEdit()
                }
            }
            is KeyboardIntent.TriggerGhostCompletion -> {
                val draft = extractCurrentDraft()
                if (draft.isNotBlank()) {
                    viewModel.triggerGhostCompletion(draft)
                }
            }
            is KeyboardIntent.OpenClipboardFusion -> {
                val draft = extractCurrentDraft()
                viewModel.openClipboardFusion(draft)
            }
            is KeyboardIntent.CloseClipboardFusion -> viewModel.closeClipboardFusion()
            is KeyboardIntent.PasteClipboardItem -> {
                typing.reset()
                currentInputConnection?.commitText(intent.text, 1)
                viewModel.closeClipboardFusion()
                updateDraftAfterEdit()
            }
            is KeyboardIntent.PasteClipboardImage -> pasteClipboardImage(intent.id)
            is KeyboardIntent.DismissPendingImage -> viewModel.dismissPendingImage(intent.id)
            is KeyboardIntent.TogglePinClipboardItem -> viewModel.togglePinClipboardItem(intent.id)
            is KeyboardIntent.DeleteClipboardItem -> viewModel.deleteClipboardItem(intent.id)
            is KeyboardIntent.ClearUnpinnedClipboard -> viewModel.clearUnpinnedClipboard()
            is KeyboardIntent.ReplyToClipboardItem -> {
                val draft = extractCurrentDraft()
                viewModel.replyToClipboardItem(intent.clipText, draft)
            }
            is KeyboardIntent.SummarizeClipboardItem -> viewModel.summarizeClipboardItem(intent.clipText)
            is KeyboardIntent.TranslateClipboardItem -> viewModel.translateClipboardItem(intent.clipText)
            is KeyboardIntent.OpenModelArena -> {
                val draft = extractCurrentDraft()
                viewModel.openAndRunModelArena(draft)
            }
            is KeyboardIntent.CloseModelArena -> viewModel.cancelAIStreaming()
            is KeyboardIntent.RunModelArena -> {
                val draft = extractCurrentDraft()
                viewModel.openAndRunModelArena(
                    fallbackDraft = draft,
                    instruction = intent.instruction,
                    overrideModelAId = intent.modelAId,
                    overrideModelBId = intent.modelBId
                )
            }
            is KeyboardIntent.CommitArenaWinner -> {
                commitAIText(intent.text, AICommitAction.REPLACE_DRAFT)
                viewModel.commitAIResult()
            }
            is KeyboardIntent.OpenVoiceAction -> viewModel.openVoiceAction()
            is KeyboardIntent.CloseVoiceAction -> viewModel.closeVoiceAction()
            is KeyboardIntent.SelectVoiceModel -> viewModel.selectVoiceModel(intent.modelId)
            is KeyboardIntent.ProcessVoiceTranscript -> {
                val cleaned = com.supakeyboard.neuralkey.ime.voice.VoiceAudioEngine.cleanRepetitiveSpeech(intent.transcript)
                if (intent.transformMode == VoiceTransformMode.RAW_DICTATION) {
                    typing.reset()
                    if (cleaned.isNotBlank()) {
                        currentInputConnection?.commitText("$cleaned ", 1)
                    }
                    viewModel.closeVoiceAction()
                    updateDraftAfterEdit()
                } else {
                    viewModel.processVoiceTranscript(cleaned, intent.transformMode)
                }
            }
            is KeyboardIntent.ProcessVoiceAudioWav -> {
                viewModel.processVoiceAudioWav(intent.base64Wav, intent.transformMode)
            }
            is KeyboardIntent.OpenGifStickerSearch -> {
                val initialQuery = intent.initialQuery.ifBlank {
                    extractCurrentDraft().trim().takeIf { it.length in 1..32 && !it.contains('\n') }.orEmpty()
                }
                viewModel.openGifStickerSearch(initialQuery, intent.initialCategory)
            }
            is KeyboardIntent.CloseGifStickerSearch -> viewModel.closeGifStickerSearch()
            is KeyboardIntent.CommitGifSticker -> {
                val ic = currentInputConnection
                val editorInfo = currentInputEditorInfo
                viewModel.closeGifStickerSearch()
                if (ic != null) {
                    lifecycleScope.launch {
                        val commitResult = GifStickerRepository.getInstance(this@NeuralKeyInputMethodService)
                            .commitMediaToEditor(
                                item = intent.item,
                                inputConnection = ic,
                                editorInfo = editorInfo
                            )
                        if (commitResult != MediaCommitResult.FAILED) {
                            updateDraftAfterEdit()
                        } else {
                            android.widget.Toast.makeText(
                                this@NeuralKeyInputMethodService,
                                "Couldn't insert media into this field",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
            is KeyboardIntent.HideKeyboard -> requestHideSelf(0)
            is KeyboardIntent.MoveCursor -> {
                typing.reset()
                moveCursor(intent.steps)
                updateDraftAfterEdit()
            }
            is KeyboardIntent.ToggleShift -> viewModel.toggleShift()
            is KeyboardIntent.ToggleSymbols -> viewModel.toggleSymbols()
            is KeyboardIntent.SwitchSymbolsPage -> viewModel.switchSymbolsPage()
            is KeyboardIntent.SetOneHandedMode -> viewModel.setOneHandedMode(intent.mode)
            is KeyboardIntent.CycleOneHandedMode -> viewModel.cycleOneHandedMode()
            is KeyboardIntent.ToggleSplitLayout -> viewModel.toggleSplitLayout()
            is KeyboardIntent.OpenAIMenu -> {
                val draft = extractCurrentDraft()
                viewModel.openAIMenu(draft)
            }
            is KeyboardIntent.CloseAIMenu -> viewModel.closeAIMenu()
            is KeyboardIntent.OpenEmojiPicker -> {
                if (!viewModel.uiState.value.isSensitiveField) {
                    viewModel.openEmojiPicker()
                }
            }
            is KeyboardIntent.CloseEmojiPicker -> viewModel.closeEmojiPicker()
            is KeyboardIntent.CommitEmoji -> {
                typing.reset()
                currentInputConnection?.commitText(intent.emoji, 1)
                viewModel.recordRecentEmoji(intent.emoji)
                updateDraftAfterEdit()
            }
            is KeyboardIntent.OpenToneMenu -> {
                val draft = extractCurrentDraft()
                viewModel.openToneMenu(draft)
            }
            is KeyboardIntent.CloseToneMenu -> viewModel.closeToneMenu()
            is KeyboardIntent.QuickFixGrammar -> {
                val draft = extractCurrentDraft()
                if (draft.isBlank()) {
                    toast("Type or paste a message first to fix grammar")
                } else {
                    viewModel.quickFixGrammar(draft)
                }
            }
            is KeyboardIntent.OpenSettingsApp -> {
                val settingsIntent = android.content.Intent(
                    this,
                    com.supakeyboard.neuralkey.ui.settings.SettingsActivity::class.java
                ).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(settingsIntent)
            }
            is KeyboardIntent.OpenLanguageSettings -> {
                val settingsIntent = android.content.Intent(
                    this,
                    com.supakeyboard.neuralkey.ui.settings.SettingsActivity::class.java
                ).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(com.supakeyboard.neuralkey.ui.settings.SettingsActivity.EXTRA_OPEN_TAB, 1)
                    putExtra(com.supakeyboard.neuralkey.ui.settings.SettingsActivity.EXTRA_FOCUS_LANGUAGES, true)
                }
                startActivity(settingsIntent)
            }
            is KeyboardIntent.OpenQuickSettings -> viewModel.openQuickSettings()
            is KeyboardIntent.CloseQuickSettings -> viewModel.closeQuickSettings()
            is KeyboardIntent.OpenQuickThemePicker -> viewModel.openQuickThemePicker()
            is KeyboardIntent.CloseQuickThemePicker -> viewModel.closeQuickThemePicker()
            is KeyboardIntent.SelectTheme -> viewModel.selectTheme(intent.themeId)
            is KeyboardIntent.ToggleAutoCapitalize -> viewModel.toggleAutoCapitalize()
            is KeyboardIntent.ToggleVibrate -> viewModel.toggleVibrate()
            is KeyboardIntent.ToggleNumberRow -> viewModel.toggleNumberRow()
            is KeyboardIntent.ToggleKeyBorders -> viewModel.toggleKeyBorders()
            is KeyboardIntent.ToggleSuggestions -> viewModel.toggleSuggestions()
            is KeyboardIntent.ToggleAutoCorrect -> viewModel.toggleAutoCorrect()
            is KeyboardIntent.ToggleGlideTyping -> viewModel.toggleGlideTyping()
            is KeyboardIntent.ToggleEmojiKey -> viewModel.toggleEmojiKey()
            is KeyboardIntent.ToggleSound -> viewModel.toggleSound()
            is KeyboardIntent.CycleKeyboardHeight -> viewModel.cycleKeyboardHeight()
            is KeyboardIntent.OpenResizeMode -> viewModel.openResizeMode()
            is KeyboardIntent.CloseResizeMode -> viewModel.closeResizeMode()
            is KeyboardIntent.UpdateHeightScale -> viewModel.updateHeightScale(intent.scale)
            is KeyboardIntent.ResetKeyboardSize -> viewModel.resetKeyboardSize()
            is KeyboardIntent.ToggleFloatingMode -> viewModel.toggleFloatingMode()
            is KeyboardIntent.UpdateFloatingPosition -> viewModel.updateFloatingPosition(intent.x, intent.y)
            is KeyboardIntent.OpenTextEditMode -> viewModel.openTextEditMode()
            is KeyboardIntent.CloseTextEditMode -> viewModel.closeTextEditMode()
            is KeyboardIntent.TextEditAction -> handleTextEditCommand(intent.command)
            is KeyboardIntent.ToggleDoubleSpacePeriod -> viewModel.toggleDoubleSpacePeriod()
            is KeyboardIntent.ToggleKeyPreviewPopup -> viewModel.toggleKeyPreviewPopup()
            is KeyboardIntent.ToggleKeyMemory -> viewModel.toggleKeyMemory()
            is KeyboardIntent.ToggleNextWordPrediction -> viewModel.toggleNextWordPrediction()
            is KeyboardIntent.OpenFancyFontPanel -> viewModel.openFancyFontPanel()
            is KeyboardIntent.CloseFancyFontPanel -> viewModel.closeFancyFontPanel()
            is KeyboardIntent.SelectFancyFont -> viewModel.selectFancyFont(intent.style)
            is KeyboardIntent.ConvertDraftToFancyFont -> {
                val ic = currentInputConnection
                val draft = extractCurrentDraft()
                if (ic != null && draft.isNotBlank()) {
                    typing.reset()
                    val styled = FancyFontEngine.transform(draft, intent.style)
                    val selected = ic.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) {
                        ic.commitText(styled, 1)
                    } else {
                        ic.beginBatchEdit()
                        try {
                            ic.deleteSurroundingText(draft.length, 0)
                            ic.commitText(styled, 1)
                        } finally {
                            ic.endBatchEdit()
                        }
                    }
                    updateDraftAfterEdit()
                }
                viewModel.selectFancyFont(intent.style)
            }
            is KeyboardIntent.SwipeDeleteWord -> {
                playKeySoundIfEnabled()
                deleteWordBeforeCursor()
                updateDraftAfterEdit()
                refreshAutoCapitalizeState()
            }
            is KeyboardIntent.TriggerAIAction -> {
                val draft = extractCurrentDraft()
                viewModel.triggerAIAction(intent.prompt, draft)
            }
            is KeyboardIntent.TriggerCustomPrompt -> {
                val draft = extractCurrentDraft()
                viewModel.triggerCustomPrompt(intent.customInstruction, draft)
            }
            is KeyboardIntent.CommitAIResult -> {
                val streamingState =
                    viewModel.uiState.value.mode as? KeyboardMode.AIStreamingMode ?: return
                if (streamingState.isStreaming || streamingState.error != null || streamingState.streamedText.isBlank()) return
                val currentEditorText = extractCurrentDraft()
                if (intent.action != AICommitAction.COPY_TO_CLIPBOARD &&
                    streamingState.originalText != "[Voice Recording]" &&
                    !streamingState.originalText.startsWith("COPIED MESSAGE TO REPLY TO:") &&
                    currentEditorText.isNotBlank() &&
                    currentEditorText != streamingState.originalText
                ) {
                    android.widget.Toast.makeText(this, "Text changed. Run the AI action again before applying it.", android.widget.Toast.LENGTH_LONG).show()
                    viewModel.cancelAIStreaming()
                    return
                }
                commitAIText(streamingState.streamedText, intent.action)
                if (intent.action != AICommitAction.COPY_TO_CLIPBOARD &&
                    streamingState.originalText.isNotBlank() &&
                    streamingState.originalText != "[Voice Recording]" &&
                    !streamingState.originalText.startsWith("COPIED MESSAGE TO REPLY TO:")
                ) {
                    viewModel.setAiUndoText(streamingState.originalText)
                }
                viewModel.commitAIResult()
            }
            is KeyboardIntent.UndoAiRewrite -> {
                val prev = viewModel.uiState.value.lastAiUndoText
                if (prev != null) {
                    commitAIText(prev, AICommitAction.REPLACE_DRAFT)
                    viewModel.setAiUndoText(null)
                }
            }
            is KeyboardIntent.ToggleLiveTranslate -> {
                val willEnable = !viewModel.uiState.value.liveTranslateEnabled
                viewModel.toggleLiveTranslate()
                if (willEnable) {
                    val draft = extractCurrentDraft()
                    if (draft.isNotBlank()) {
                        viewModel.triggerCustomPrompt(
                            "Translate this text into natural, fluent English (or the user's primary target language). Output only the translation.",
                            draft
                        )
                    }
                }
            }
            is KeyboardIntent.OpenVoiceSearch -> {
                val draft = extractCurrentDraft().trim()
                val launched = runCatching {
                    val intent = if (draft.isNotEmpty()) {
                        android.content.Intent(android.content.Intent.ACTION_WEB_SEARCH).apply {
                            putExtra(android.app.SearchManager.QUERY, draft)
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    } else {
                        android.content.Intent(android.speech.RecognizerIntent.ACTION_WEB_SEARCH).apply {
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    startActivity(intent)
                }.isSuccess
                if (!launched) {
                    runCatching {
                        val url = if (draft.isNotEmpty()) {
                            "https://www.google.com/search?q=" + android.net.Uri.encode(draft)
                        } else {
                            "https://www.google.com"
                        }
                        startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).apply {
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        })
                    }
                }
            }
            is KeyboardIntent.GoogleTranslateDraft -> {
                val draft = extractCurrentDraft().trim()
                if (draft.isEmpty()) {
                    android.widget.Toast.makeText(this, "Type text first to Google Translate", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    val targetLang = viewModel.uiState.value.activeLanguageCode.let {
                        if (it == "en") "en" else it
                    }
                    lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val translated = runCatching {
                            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" +
                                android.net.Uri.encode(targetLang) + "&dt=t&q=" + android.net.Uri.encode(draft)
                            val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                            conn.connectTimeout = 5000
                            conn.readTimeout = 5000
                            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                            val body = conn.inputStream.bufferedReader().use { it.readText() }
                            val arr = org.json.JSONArray(body).getJSONArray(0)
                            buildString {
                                for (i in 0 until arr.length()) {
                                    append(arr.getJSONArray(i).getString(0))
                                }
                            }.trim()
                        }.getOrNull()
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            if (!translated.isNullOrEmpty() && translated != draft) {
                                viewModel.setAiUndoText(draft)
                                commitAIText(translated, AICommitAction.REPLACE_DRAFT)
                            } else {
                                runCatching {
                                    val gUrl = "https://translate.google.com/?sl=auto&tl=$targetLang&text=" + android.net.Uri.encode(draft)
                                    startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(gUrl)).apply {
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    })
                                }
                            }
                        }
                    }
                }
            }
            is KeyboardIntent.CancelAIStreaming -> viewModel.cancelAIStreaming()
            is KeyboardIntent.RetryAIStreaming -> viewModel.retryAIStreaming()
            is KeyboardIntent.OpenModelPicker -> viewModel.openModelPicker()
            is KeyboardIntent.CloseModelPicker -> viewModel.closeModelPicker()
            is KeyboardIntent.SelectModel -> viewModel.selectModel(intent.modelId)
            is KeyboardIntent.UpdateModelSearch -> viewModel.updateModelSearch(intent.query)
            is KeyboardIntent.ToggleFreeModelsOnly -> viewModel.toggleFreeModelsOnly()
            is KeyboardIntent.OpenLanguagePicker -> viewModel.openLanguagePicker()
            is KeyboardIntent.CloseLanguagePicker -> viewModel.closeLanguagePicker()
            is KeyboardIntent.SelectLanguage -> {
                viewModel.selectLanguage(intent.code)
                val spec = com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
                    .find(intent.code, viewModel.uiState.value.customLanguages)
                toast("${spec.flag} ${spec.nativeName}")
                updateDraftAfterEdit()
            }
            is KeyboardIntent.EnableLanguage -> {
                viewModel.enableAndSelectLanguage(intent.code)
                val spec = com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
                    .find(intent.code, viewModel.uiState.value.customLanguages)
                toast("Added ${spec.flag} ${spec.nativeName}")
                updateDraftAfterEdit()
            }
            is KeyboardIntent.ToggleMixedLanguage -> {
                viewModel.toggleMixedLanguage(intent.code)
                val state = viewModel.uiState.value
                val primary = com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
                    .find(state.activeLanguageCode, state.customLanguages)
                val secCode = state.secondaryLanguageCode
                if (secCode != null) {
                    val secondary = com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
                        .find(secCode, state.customLanguages)
                    toast("Mixed: ${primary.displayName} + ${secondary.displayName}")
                } else {
                    toast("${primary.flag} ${primary.nativeName}")
                }
                updateDraftAfterEdit()
            }
            is KeyboardIntent.SwitchToNextIme -> {
                typing.reset()
                val nextLang = viewModel.cycleEnabledLanguage()
                if (nextLang != null) {
                    val spec = com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
                        .find(nextLang, viewModel.uiState.value.customLanguages)
                    toast("${spec.flag} ${spec.nativeName}")
                    updateDraftAfterEdit()
                } else if (!switchToNextInputMethod(false)) {
                    (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
                }
            }
            is KeyboardIntent.UpdateTargetContext ->
                viewModel.updateTargetContext(intent.packageName, intent.imeAction)
            is KeyboardIntent.DraftChanged -> viewModel.draftChanged(intent.draftText)
        }
    }

    private fun commitAIText(
        text: String,
        action: AICommitAction
    ) {
        val ic = currentInputConnection ?: return
        typing.reset()
        when (action) {
            AICommitAction.REPLACE_DRAFT -> {
                val selected = ic.getSelectedText(0)
                if (!selected.isNullOrEmpty()) {
                    ic.commitText(text, 1)
                } else {
                    val currentDraftLength = viewModel.uiState.value.currentDraft.length
                    if (currentDraftLength > 0) {
                        ic.deleteSurroundingText(currentDraftLength, 0)
                    }
                    ic.commitText(text, 1)
                }
            }
            AICommitAction.INSERT_BELOW -> {
                ic.commitText("\n\n$text", 1)
            }
            AICommitAction.COPY_TO_CLIPBOARD -> {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                val clip = android.content.ClipData.newPlainText("Ai Keyboard Output", text)
                clipboard?.setPrimaryClip(clip)
                viewModel.recordCopiedText(text)
            }
        }
        updateDraftAfterEdit()
    }

    private fun deleteWordBeforeCursor() {
        val ic = currentInputConnection ?: return
        typing.reset()
        if (!ic.getSelectedText(0).isNullOrEmpty()) { ic.commitText("", 1); return }
        val textBefore = ic.getTextBeforeCursor(100, 0)?.toString() ?: ""
        if (textBefore.isEmpty()) return

        var index = textBefore.length - 1
        while (index >= 0 && textBefore[index].isWhitespace()) {
            index--
        }
        while (index >= 0 && !textBefore[index].isWhitespace()) {
            index--
        }
        val charsToDelete = textBefore.length - (index + 1)
        if (charsToDelete > 0) {
            ic.deleteSurroundingText(charsToDelete, 0)
        }
    }

    private fun moveCursor(steps: Int) {
        val ic = currentInputConnection ?: return
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0) ?: return
        val position = (extracted.selectionEnd + steps).coerceIn(0, extracted.text.length)
        ic.setSelection(extracted.startOffset + position, extracted.startOffset + position)
    }

    /**
     * Gboard-style image paste: commits the stored image into the focused field through
     * `InputConnectionCompat.commitContent`. If the field only accepts text, the image is put on the
     * system clipboard so the host app's own Paste action can take it.
     */
    private fun pasteClipboardImage(id: Long) {
        val manager = (application as NeuralKeyApplication).clipboardHistoryManager
        val item = manager.findItem(id)
        val fileName = item?.imageFile
        val mime = item?.imageMime
        if (item == null || fileName == null || mime == null || !manager.imageStore.exists(fileName)) {
            toast("That image is no longer available")
            viewModel.closeClipboardFusion()
            return
        }
        typing.reset()
        val result = manager.imageStore.commitToEditor(fileName, mime, currentInputConnection, currentInputEditorInfo)
        viewModel.dismissPendingImage(id)
        viewModel.closeClipboardFusion()
        when (result) {
            ImagePasteResult.INSERTED -> Unit
            ImagePasteResult.COPIED_TO_CLIPBOARD ->
                toast("This field can't take images — image copied, long-press the field and tap Paste")
            ImagePasteResult.FAILED -> toast("Couldn't paste the image")
        }
        updateDraftAfterEdit()
    }

    private fun handleTextEditCommand(command: com.supakeyboard.neuralkey.ime.mvi.TextEditCommand) {
        val mode = viewModel.uiState.value.mode as? KeyboardMode.TextEditMode
        val isSelecting = mode?.isSelecting == true
        val ic = currentInputConnection
        when (command) {
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.TOGGLE_SELECT -> viewModel.toggleTextEditSelecting()
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.LEFT -> sendNavKey(KeyEvent.KEYCODE_DPAD_LEFT, isSelecting)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.RIGHT -> sendNavKey(KeyEvent.KEYCODE_DPAD_RIGHT, isSelecting)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.UP -> sendNavKey(KeyEvent.KEYCODE_DPAD_UP, isSelecting)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.DOWN -> sendNavKey(KeyEvent.KEYCODE_DPAD_DOWN, isSelecting)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.LINE_START -> sendNavKey(KeyEvent.KEYCODE_MOVE_HOME, isSelecting)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.LINE_END -> sendNavKey(KeyEvent.KEYCODE_MOVE_END, isSelecting)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.SELECT_ALL -> ic?.performContextMenuAction(android.R.id.selectAll)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.CUT -> ic?.performContextMenuAction(android.R.id.cut)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.COPY -> ic?.performContextMenuAction(android.R.id.copy)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.PASTE -> ic?.performContextMenuAction(android.R.id.paste)
            com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.DELETE -> {
                ic?.let { typing.backspace(ConnectionEditor(it)) }
                updateDraftAfterEdit()
            }
        }
    }

    private fun sendNavKey(keyCode: Int, withShift: Boolean) {
        val ic = currentInputConnection ?: return
        val now = android.os.SystemClock.uptimeMillis()
        val meta = if (withShift) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
    }

    private fun playKeySoundIfEnabled() {
        if (!viewModel.uiState.value.soundEnabled) return
        runCatching {
            (getSystemService(AUDIO_SERVICE) as? android.media.AudioManager)
                ?.playSoundEffect(android.media.AudioManager.FX_KEY_CLICK, 0.5f)
        }
    }

    private fun refreshAutoCapitalizeState() {
        val state = viewModel.uiState.value
        if (!state.autoCapitalizeEnabled || state.isCapsLocked || !InputFieldPolicy.allowsSuggestions(state.inputType)) {
            return
        }
        val ic = currentInputConnection ?: return
        val effectiveType = state.inputType or EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES
        val caps = runCatching { ic.getCursorCapsMode(effectiveType) }.getOrDefault(0)
        viewModel.setAutoShift(caps != 0)
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun updateDraftAfterEdit() {
        if (!inputActive) return
        viewModel.updateDraft(extractCurrentDraft())
        refreshSuggestions()
    }

    private fun refreshSuggestions() {
        suggestionJob?.cancel()
        val state = viewModel.uiState.value
        if (!inputActive || !state.suggestionsEnabled || !InputFieldPolicy.allowsSuggestions(state.inputType)) {
            viewModel.updateSuggestions(emptyList())
            return
        }
        val ic = currentInputConnection ?: return
        val editor = ConnectionEditor(ic)

        // 1. Check Slash Command autocomplete (/email, /fix, /calc, /sql, /date, etc.)
        val beforeSlice = editor.beforeCursor(64)
        val slashMatches = SlashCommandEngine.suggestCommands(beforeSlice)
        if (slashMatches.isNotEmpty()) {
            viewModel.updateSuggestions(slashMatches)
            return
        }

        val word = typing.currentWord(editor)
        val prevWord = typing.previousWord(editor)
        val engine = activeSuggestionEngine()
        val secondaryEngine = secondarySuggestionEngine()
        if (word == null) {
            if (!state.nextWordPredictionEnabled || (engine == null && secondaryEngine == null)) {
                viewModel.updateSuggestions(emptyList())
                return
            }
            val beforeCursor = editor.beforeCursor(4)
            val afterWhitespace = beforeCursor.lastOrNull()?.isWhitespace() == true
            val predictions = if (prevWord != null && afterWhitespace) {
                val secMatchesPrev = secondaryEngine?.containsWord(prevWord) == true && engine?.containsWord(prevWord) != true
                val primaryNext = engine?.nextWordSuggestions(prevWord).orEmpty()
                val secondaryNext = secondaryEngine?.nextWordSuggestions(prevWord).orEmpty()
                val merged = if (secMatchesPrev) {
                    (secondaryNext + primaryNext).distinct().take(3)
                } else {
                    (primaryNext.take(2) + secondaryNext.take(2) + primaryNext.drop(2)).distinct().take(3)
                }
                merged.ifEmpty {
                    (engine?.sentenceStartSuggestions().orEmpty() + secondaryEngine?.sentenceStartSuggestions().orEmpty())
                        .distinct()
                        .take(3)
                }
            } else {
                val primaryStart = engine?.sentenceStartSuggestions().orEmpty()
                val secondaryStart = secondaryEngine?.sentenceStartSuggestions().orEmpty()
                if (secondaryStart.isEmpty()) primaryStart
                else (primaryStart.take(2) + secondaryStart.take(1) + primaryStart.drop(2)).distinct().take(3)
            }
            viewModel.updateSuggestions(predictions)
            return
        }
        // Typing a word means the user moved on: retire the "paste image" chip so suggestions return.
        state.pendingImage?.let { viewModel.dismissPendingImage(it.id) }
        viewModel.updateSuggestions(listOf(word))
        if (engine == null && secondaryEngine == null) return
        suggestionJob = lifecycleScope.launch {
            val words = withContext(Dispatchers.Default) {
                val primaryList = engine?.suggestions(word, prevWord).orEmpty()
                val secondaryList = secondaryEngine?.suggestions(word, prevWord).orEmpty()
                if (secondaryList.isEmpty()) {
                    primaryList
                } else {
                    val pRest = primaryList.filterNot { it.equals(word, ignoreCase = false) }
                    val sRest = secondaryList.filterNot { it.equals(word, ignoreCase = false) }
                    val interleaved = buildList {
                        add(word)
                        val maxLen = maxOf(pRest.size, sRest.size)
                        for (i in 0 until maxLen) {
                            pRest.getOrNull(i)?.let { add(it) }
                            sRest.getOrNull(i)?.let { add(it) }
                        }
                    }
                    interleaved.distinct().take(3)
                }
            }
            val latest = viewModel.uiState.value
            if (inputActive && latest.suggestionsEnabled && currentInputConnection === ic &&
                typing.currentWord(ConnectionEditor(ic)) == word
            ) viewModel.updateSuggestions(words)
        }
    }

    companion object {
        private const val TAG = "NeuralKeyService"
        private const val MAX_DRAFT_LENGTH = 5000
    }
}
