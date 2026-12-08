package com.supakeyboard.neuralkey.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.supakeyboard.neuralkey.data.network.GeminiApiClient
import com.supakeyboard.neuralkey.ime.mvi.OneHandedMode
import com.supakeyboard.neuralkey.ime.typing.CustomLanguageSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

enum class KeypadStyle(val label: String) {
    ROUNDED("Rounded"),
    PILL("Pill"),
    SHARP("Sharp"),
    FLAT("Flat")
}

enum class KeypadSoundStyle(val label: String) {
    OFF("Off"),
    SYSTEM("System"),
    MECHANICAL("Mechanical"),
    POP("Soft Pop")
}

enum class AiProvider {
    GEMINI_DIRECT,
    OPENROUTER
}

enum class KeyboardHeightPreset(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.86f),
    NORMAL("Normal", 1.0f),
    TALL("Tall", 1.14f);

    fun next(): KeyboardHeightPreset = when (this) {
        COMPACT -> NORMAL
        NORMAL -> TALL
        TALL -> COMPACT
    }
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "neuralkey_keyboard_preferences")

class KeyboardPreferences(private val context: Context) {

    private val dataStore = context.dataStore

    val activeModelId: Flow<String> = dataStore.data.map { preferences ->
        preferences[KEY_ACTIVE_MODEL_ID] ?: DEFAULT_ACTIVE_MODEL
    }

    val aiProvider: Flow<AiProvider> = dataStore.data.map { preferences ->
        val raw = preferences[KEY_AI_PROVIDER] ?: AiProvider.GEMINI_DIRECT.name
        runCatching { AiProvider.valueOf(raw) }.getOrDefault(AiProvider.GEMINI_DIRECT)
    }

    val geminiModelId: Flow<String> = dataStore.data.map { preferences ->
        preferences[KEY_GEMINI_MODEL_ID] ?: GeminiApiClient.DEFAULT_MODEL_ID
    }

    val showNumberRow: Flow<Boolean> = dataStore.data.map { it[KEY_SHOW_NUMBER_ROW] ?: false }
    val showEmojiKey: Flow<Boolean> = dataStore.data.map { it[KEY_SHOW_EMOJI_KEY] ?: true }
    val autoCapitalizeEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_AUTO_CAPITALIZE] ?: true }
    val showKeyBorders: Flow<Boolean> = dataStore.data.map { it[KEY_SHOW_KEY_BORDERS] ?: true }
    val showKeyPreviewPopup: Flow<Boolean> = dataStore.data.map { it[KEY_SHOW_KEY_PREVIEW] ?: true }
    val keyboardHeightPreset: Flow<KeyboardHeightPreset> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_KEYBOARD_HEIGHT] ?: KeyboardHeightPreset.NORMAL.name
        runCatching { KeyboardHeightPreset.valueOf(raw) }.getOrDefault(KeyboardHeightPreset.NORMAL)
    }
    val keyboardHeightScale: Flow<Float> = dataStore.data.map { prefs ->
        (prefs[KEY_HEIGHT_SCALE] ?: 1.0f).coerceIn(0.75f, 1.50f)
    }
    val isFloatingMode: Flow<Boolean> = dataStore.data.map { it[KEY_FLOATING_MODE] ?: false }
    val floatingOffsetX: Flow<Float> = dataStore.data.map { it[KEY_FLOATING_X] ?: -1f }
    val floatingOffsetY: Flow<Float> = dataStore.data.map { it[KEY_FLOATING_Y] ?: -1f }
    val forceSplitKeyboard: Flow<Boolean> = dataStore.data.map { it[KEY_FORCE_SPLIT] ?: false }
    val doubleSpacePeriodEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_DOUBLE_SPACE_PERIOD] ?: true }
    val activeLanguageCode: Flow<String> = dataStore.data.map { it[KEY_ACTIVE_LANGUAGE] ?: "en" }
    val secondaryLanguageCode: Flow<String?> = dataStore.data.map { prefs ->
        val sec = prefs[KEY_SECONDARY_LANGUAGE]?.trim()?.lowercase(Locale.ROOT)
        val primary = prefs[KEY_ACTIVE_LANGUAGE]?.trim()?.lowercase(Locale.ROOT) ?: "en"
        sec?.takeIf { it.isNotEmpty() && it != primary }
    }
    val enabledLanguageCodes: Flow<Set<String>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_ENABLED_LANGUAGES] ?: setOf("en")
        if (raw.isEmpty()) setOf("en") else raw + "en"
    }
    val customLanguages: Flow<List<CustomLanguageSpec>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_CUSTOM_LANGUAGES].orEmpty()
        if (raw.isBlank()) emptyList()
        else runCatching { customLangJson.decodeFromString<List<CustomLanguageSpec>>(raw) }.getOrDefault(emptyList())
    }
    val bilingualSuggestionsEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_BILINGUAL_SUGGESTIONS] ?: true }

    val pinnedModelIds: Flow<Set<String>> = dataStore.data.map { preferences ->
        preferences[KEY_PINNED_MODEL_IDS] ?: DEFAULT_PINNED_MODELS
    }

    val fallbackModelIds: Flow<List<String>> = dataStore.data.map { preferences ->
        val serialized = preferences[KEY_FALLBACK_MODELS] ?: ""
        if (serialized.isBlank()) {
            DEFAULT_FALLBACK_MODELS
        } else {
            serialized.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
    }

    val hapticFeedbackEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_HAPTIC_ENABLED] ?: true
    }

    val hapticIntensity: Flow<Int> = dataStore.data.map { preferences ->
        preferences[KEY_HAPTIC_INTENSITY] ?: 70
    }

    val soundFeedbackEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_SOUND_ENABLED] ?: false
    }

    val freeModelsOnly: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_FREE_MODELS_ONLY] ?: false
    }

    val suggestionsEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_SUGGESTIONS] ?: true }
    val autoCorrectionEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_AUTO_CORRECTION] ?: true }
    val keyMemoryEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_MEMORY_ENABLED] ?: true }
    val nextWordPredictionEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_NEXT_WORD_PREDICTION] ?: true }
    val glideTypingEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_GLIDE_TYPING] ?: true }
    val splitKeyboardOnFold: Flow<Boolean> = dataStore.data.map { it[KEY_SPLIT_ON_FOLD] ?: true }

    /** Live (as-you-speak) transcript preview inside Voice-to-Action. Enabled by default. */
    val liveTranscriptEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_LIVE_TRANSCRIPT] ?: true }

    /**
     * Offer the newest screenshot for pasting (like Gboard). Opt-in: off by default because it
     * needs photo/media access, which is requested from Settings.
     */
    val screenshotPasteEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_SCREENSHOT_PASTE] ?: false }

    val oneHandedMode: Flow<OneHandedMode> = dataStore.data.map { preferences ->
        val raw = preferences[KEY_ONE_HANDED_MODE] ?: OneHandedMode.OFF.name
        runCatching { OneHandedMode.valueOf(raw) }.getOrDefault(OneHandedMode.OFF)
    }

    val keypadStyle: Flow<KeypadStyle> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_KEYPAD_STYLE] ?: KeypadStyle.ROUNDED.name
        runCatching { KeypadStyle.valueOf(raw) }.getOrDefault(KeypadStyle.ROUNDED)
    }

    suspend fun setKeypadStyle(style: KeypadStyle) {
        dataStore.edit { it[KEY_KEYPAD_STYLE] = style.name }
    }

    val keypadSoundStyle: Flow<KeypadSoundStyle> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_KEYPAD_SOUND_STYLE] ?: KeypadSoundStyle.SYSTEM.name
        runCatching { KeypadSoundStyle.valueOf(raw) }.getOrDefault(KeypadSoundStyle.SYSTEM)
    }

    suspend fun setKeypadSoundStyle(style: KeypadSoundStyle) {
        dataStore.edit { it[KEY_KEYPAD_SOUND_STYLE] = style.name }
    }

    val personalSnippets: Flow<Map<String, String>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_PERSONAL_SNIPPETS] ?: return@map emptyMap()
        runCatching {
            customLangJson.decodeFromString<Map<String, String>>(raw)
        }.getOrDefault(emptyMap())
    }

    suspend fun setPersonalSnippets(snippets: Map<String, String>) {
        val clean = snippets.entries
            .mapNotNull { (k, v) ->
                val tk = k.trim()
                val tv = v.trim()
                if (tk.isNotEmpty() && tv.isNotEmpty()) tk to tv else null
            }.toMap()
        dataStore.edit { it[KEY_PERSONAL_SNIPPETS] = customLangJson.encodeToString(clean) }
    }

    suspend fun setSuggestionsEnabled(enabled: Boolean) { dataStore.edit { it[KEY_SUGGESTIONS] = enabled } }
    suspend fun setAutoCorrectionEnabled(enabled: Boolean) { dataStore.edit { it[KEY_AUTO_CORRECTION] = enabled } }
    suspend fun setKeyMemoryEnabled(enabled: Boolean) { dataStore.edit { it[KEY_MEMORY_ENABLED] = enabled } }
    suspend fun setNextWordPredictionEnabled(enabled: Boolean) { dataStore.edit { it[KEY_NEXT_WORD_PREDICTION] = enabled } }
    suspend fun setGlideTypingEnabled(enabled: Boolean) { dataStore.edit { it[KEY_GLIDE_TYPING] = enabled } }
    suspend fun setSplitKeyboardOnFold(enabled: Boolean) { dataStore.edit { it[KEY_SPLIT_ON_FOLD] = enabled } }
    suspend fun setLiveTranscriptEnabled(enabled: Boolean) { dataStore.edit { it[KEY_LIVE_TRANSCRIPT] = enabled } }
    suspend fun setScreenshotPasteEnabled(enabled: Boolean) { dataStore.edit { it[KEY_SCREENSHOT_PASTE] = enabled } }
    suspend fun setOneHandedMode(mode: OneHandedMode) { dataStore.edit { it[KEY_ONE_HANDED_MODE] = mode.name } }
    suspend fun setAiProvider(provider: AiProvider) { dataStore.edit { it[KEY_AI_PROVIDER] = provider.name } }
    suspend fun setGeminiModelId(modelId: String) { dataStore.edit { it[KEY_GEMINI_MODEL_ID] = modelId } }
    suspend fun setShowNumberRow(show: Boolean) { dataStore.edit { it[KEY_SHOW_NUMBER_ROW] = show } }
    suspend fun setShowEmojiKey(show: Boolean) { dataStore.edit { it[KEY_SHOW_EMOJI_KEY] = show } }
    suspend fun setAutoCapitalizeEnabled(enabled: Boolean) { dataStore.edit { it[KEY_AUTO_CAPITALIZE] = enabled } }
    suspend fun setShowKeyBorders(show: Boolean) { dataStore.edit { it[KEY_SHOW_KEY_BORDERS] = show } }
    suspend fun setShowKeyPreviewPopup(show: Boolean) { dataStore.edit { it[KEY_SHOW_KEY_PREVIEW] = show } }
    suspend fun setKeyboardHeightPreset(preset: KeyboardHeightPreset) { dataStore.edit { it[KEY_KEYBOARD_HEIGHT] = preset.name } }
    suspend fun setKeyboardHeightScale(scale: Float) {
        dataStore.edit { it[KEY_HEIGHT_SCALE] = scale.coerceIn(0.75f, 1.50f) }
    }
    suspend fun setFloatingMode(enabled: Boolean) { dataStore.edit { it[KEY_FLOATING_MODE] = enabled } }
    suspend fun setFloatingPosition(x: Float, y: Float) {
        dataStore.edit {
            it[KEY_FLOATING_X] = x
            it[KEY_FLOATING_Y] = y
        }
    }
    suspend fun setForceSplitKeyboard(enabled: Boolean) { dataStore.edit { it[KEY_FORCE_SPLIT] = enabled } }
    suspend fun setDoubleSpacePeriodEnabled(enabled: Boolean) { dataStore.edit { it[KEY_DOUBLE_SPACE_PERIOD] = enabled } }
    suspend fun setActiveLanguageCode(code: String) {
        val normalized = code.trim().lowercase(Locale.ROOT).ifBlank { "en" }
        dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_LANGUAGE] = normalized
            val currentEnabled = prefs[KEY_ENABLED_LANGUAGES] ?: setOf("en")
            prefs[KEY_ENABLED_LANGUAGES] = currentEnabled + normalized + "en"
            if (prefs[KEY_SECONDARY_LANGUAGE] == normalized) {
                prefs.remove(KEY_SECONDARY_LANGUAGE)
            }
        }
    }
    suspend fun setSecondaryLanguageCode(code: String?) {
        val normalized = code?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        dataStore.edit { prefs ->
            val primary = prefs[KEY_ACTIVE_LANGUAGE]?.trim()?.lowercase(Locale.ROOT) ?: "en"
            if (normalized == null || normalized == primary) {
                prefs.remove(KEY_SECONDARY_LANGUAGE)
            } else {
                prefs[KEY_SECONDARY_LANGUAGE] = normalized
                val currentEnabled = prefs[KEY_ENABLED_LANGUAGES] ?: setOf("en")
                prefs[KEY_ENABLED_LANGUAGES] = currentEnabled + normalized + "en"
            }
        }
    }
    suspend fun setMixedLanguages(primaryCode: String, secondaryCode: String?) {
        val primary = primaryCode.trim().lowercase(Locale.ROOT).ifBlank { "en" }
        val secondary = secondaryCode?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() && it != primary }
        dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_LANGUAGE] = primary
            val currentEnabled = prefs[KEY_ENABLED_LANGUAGES] ?: setOf("en")
            val nextEnabled = if (secondary != null) currentEnabled + primary + secondary + "en" else currentEnabled + primary + "en"
            prefs[KEY_ENABLED_LANGUAGES] = nextEnabled
            if (secondary != null) {
                prefs[KEY_SECONDARY_LANGUAGE] = secondary
            } else {
                prefs.remove(KEY_SECONDARY_LANGUAGE)
            }
        }
    }
    suspend fun setEnabledLanguageCodes(codes: Set<String>) {
        val safe = codes.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet() + "en"
        dataStore.edit { prefs ->
            prefs[KEY_ENABLED_LANGUAGES] = safe
            val active = prefs[KEY_ACTIVE_LANGUAGE] ?: "en"
            if (active !in safe) prefs[KEY_ACTIVE_LANGUAGE] = "en"
            val sec = prefs[KEY_SECONDARY_LANGUAGE]
            if (sec != null && (sec !in safe || sec == prefs[KEY_ACTIVE_LANGUAGE])) {
                prefs.remove(KEY_SECONDARY_LANGUAGE)
            }
        }
    }
    suspend fun enableLanguage(code: String) {
        val normalized = code.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[KEY_ENABLED_LANGUAGES] ?: setOf("en")
            prefs[KEY_ENABLED_LANGUAGES] = current + normalized + "en"
        }
    }
    suspend fun toggleEnabledLanguage(code: String) {
        val normalized = code.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty() || normalized == "en") return // English always stays available as base
        dataStore.edit { prefs ->
            val current = prefs[KEY_ENABLED_LANGUAGES] ?: setOf("en")
            val removing = normalized in current
            val next = (if (removing) current - normalized else current + normalized) + "en"
            prefs[KEY_ENABLED_LANGUAGES] = next
            if (removing && prefs[KEY_ACTIVE_LANGUAGE] == normalized) {
                prefs[KEY_ACTIVE_LANGUAGE] = "en"
            }
            if (removing && prefs[KEY_SECONDARY_LANGUAGE] == normalized) {
                prefs.remove(KEY_SECONDARY_LANGUAGE)
            }
        }
    }
    suspend fun addCustomLanguage(spec: CustomLanguageSpec) {
        val normalizedCode = spec.code.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_-]"), "")
        val cleanName = spec.displayName.trim()
        if (normalizedCode.isEmpty() || cleanName.isEmpty() || normalizedCode == "en") return
        val sanitized = spec.copy(
            code = normalizedCode,
            displayName = cleanName,
            nativeName = spec.nativeName.trim().ifBlank { cleanName },
            flag = spec.flag.trim().ifBlank { "🌐" }
        )
        dataStore.edit { prefs ->
            val existing = prefs[KEY_CUSTOM_LANGUAGES].orEmpty().let { raw ->
                if (raw.isBlank()) emptyList()
                else runCatching { customLangJson.decodeFromString<List<CustomLanguageSpec>>(raw) }.getOrDefault(emptyList())
            }.filterNot { it.code.equals(normalizedCode, ignoreCase = true) }
            prefs[KEY_CUSTOM_LANGUAGES] = customLangJson.encodeToString(existing + sanitized)
            val currentEnabled = prefs[KEY_ENABLED_LANGUAGES] ?: setOf("en")
            prefs[KEY_ENABLED_LANGUAGES] = currentEnabled + normalizedCode + "en"
        }
    }
    suspend fun removeCustomLanguage(code: String) {
        val normalized = code.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty() || normalized == "en") return
        dataStore.edit { prefs ->
            val existing = prefs[KEY_CUSTOM_LANGUAGES].orEmpty().let { raw ->
                if (raw.isBlank()) emptyList()
                else runCatching { customLangJson.decodeFromString<List<CustomLanguageSpec>>(raw) }.getOrDefault(emptyList())
            }.filterNot { it.code.equals(normalized, ignoreCase = true) }
            prefs[KEY_CUSTOM_LANGUAGES] = customLangJson.encodeToString(existing)
            val currentEnabled = prefs[KEY_ENABLED_LANGUAGES] ?: setOf("en")
            prefs[KEY_ENABLED_LANGUAGES] = (currentEnabled - normalized) + "en"
            if (prefs[KEY_ACTIVE_LANGUAGE] == normalized) {
                prefs[KEY_ACTIVE_LANGUAGE] = "en"
            }
            if (prefs[KEY_SECONDARY_LANGUAGE] == normalized) {
                prefs.remove(KEY_SECONDARY_LANGUAGE)
            }
        }
    }
    suspend fun setBilingualSuggestionsEnabled(enabled: Boolean) { dataStore.edit { it[KEY_BILINGUAL_SUGGESTIONS] = enabled } }

    val selectedVoiceModelId: Flow<String> = dataStore.data.map { preferences ->
        preferences[KEY_VOICE_MODEL_ID] ?: DEFAULT_VOICE_MODEL_ID
    }

    suspend fun setSelectedVoiceModelId(modelId: String) {
        dataStore.edit { preferences ->
            preferences[KEY_VOICE_MODEL_ID] = modelId
        }
    }

    val selectedTheme: Flow<String> = dataStore.data.map { preferences ->
        preferences[KEY_THEME] ?: "SYSTEM_DYNAMIC"
    }

    val customSystemPrompt: Flow<String> = dataStore.data.map { preferences ->
        preferences[KEY_CUSTOM_SYSTEM_PROMPT] ?: ""
    }

    suspend fun setActiveModelId(modelId: String) {
        dataStore.edit { preferences ->
            preferences[KEY_ACTIVE_MODEL_ID] = modelId
        }
    }

    suspend fun togglePinModel(modelId: String) {
        dataStore.edit { preferences ->
            val current = preferences[KEY_PINNED_MODEL_IDS] ?: DEFAULT_PINNED_MODELS
            val updated = if (current.contains(modelId)) {
                current - modelId
            } else {
                current + modelId
            }
            preferences[KEY_PINNED_MODEL_IDS] = updated
        }
    }

    suspend fun setPinnedModels(modelIds: Set<String>) {
        dataStore.edit { preferences ->
            preferences[KEY_PINNED_MODEL_IDS] = modelIds
        }
    }

    suspend fun setFallbackModels(models: List<String>) {
        dataStore.edit { preferences ->
            preferences[KEY_FALLBACK_MODELS] = models.joinToString(",")
        }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_HAPTIC_ENABLED] = enabled
        }
    }

    suspend fun setHapticIntensity(intensity: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_HAPTIC_INTENSITY] = intensity.coerceIn(1, 100)
        }
    }

    suspend fun setSoundFeedbackEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setFreeModelsOnly(freeOnly: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_FREE_MODELS_ONLY] = freeOnly
        }
    }

    suspend fun setSelectedTheme(theme: String) {
        dataStore.edit { preferences ->
            preferences[KEY_THEME] = theme
        }
    }

    suspend fun setCustomSystemPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[KEY_CUSTOM_SYSTEM_PROMPT] = prompt
        }
    }

    companion object {
        private val KEY_SUGGESTIONS = booleanPreferencesKey("suggestions_enabled")
        private val KEY_AUTO_CORRECTION = booleanPreferencesKey("auto_correction_enabled")
        private val KEY_MEMORY_ENABLED = booleanPreferencesKey("key_memory_enabled")
        private val KEY_NEXT_WORD_PREDICTION = booleanPreferencesKey("next_word_prediction_enabled")
        private val KEY_GLIDE_TYPING = booleanPreferencesKey("glide_typing_enabled")
        private val KEY_SPLIT_ON_FOLD = booleanPreferencesKey("split_keyboard_on_fold")
        private val KEY_LIVE_TRANSCRIPT = booleanPreferencesKey("live_transcript_enabled")
        private val KEY_SCREENSHOT_PASTE = booleanPreferencesKey("screenshot_paste_enabled")
        private val KEY_ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        private val KEY_AI_PROVIDER = stringPreferencesKey("ai_provider")
        private val KEY_GEMINI_MODEL_ID = stringPreferencesKey("gemini_model_id")
        private val KEY_SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        private val KEY_SHOW_EMOJI_KEY = booleanPreferencesKey("show_emoji_key")
        private val KEY_AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize_enabled")
        private val KEY_SHOW_KEY_BORDERS = booleanPreferencesKey("show_key_borders")
        private val KEY_SHOW_KEY_PREVIEW = booleanPreferencesKey("show_key_preview_popup")
        private val KEY_KEYBOARD_HEIGHT = stringPreferencesKey("keyboard_height_preset")
        private val KEY_HEIGHT_SCALE = floatPreferencesKey("keyboard_height_scale")
        private val KEY_FLOATING_MODE = booleanPreferencesKey("is_floating_mode")
        private val KEY_FLOATING_X = floatPreferencesKey("floating_offset_x")
        private val KEY_FLOATING_Y = floatPreferencesKey("floating_offset_y")
        private val KEY_FORCE_SPLIT = booleanPreferencesKey("force_split_keyboard")
        private val KEY_DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period_enabled")
        private val KEY_ACTIVE_LANGUAGE = stringPreferencesKey("active_language_code")
        private val KEY_SECONDARY_LANGUAGE = stringPreferencesKey("secondary_language_code")
        private val KEY_ENABLED_LANGUAGES = stringSetPreferencesKey("enabled_language_codes")
        private val KEY_CUSTOM_LANGUAGES = stringPreferencesKey("custom_languages_json")
        private val KEY_PERSONAL_SNIPPETS = stringPreferencesKey("personal_snippets_json")
        private val KEY_KEYPAD_STYLE = stringPreferencesKey("keypad_style")
        private val KEY_KEYPAD_SOUND_STYLE = stringPreferencesKey("keypad_sound_style")
        private val KEY_BILINGUAL_SUGGESTIONS = booleanPreferencesKey("bilingual_suggestions_enabled")

        private val customLangJson = Json { ignoreUnknownKeys = true }

        const val DEFAULT_ACTIVE_MODEL = "google/gemini-2.5-flash"
        const val DEFAULT_VOICE_MODEL_ID = "elevenlabs/scribe-v2"
        private val KEY_VOICE_MODEL_ID = stringPreferencesKey("selected_voice_model_id")
        val DEFAULT_PINNED_MODELS = setOf(
            "google/gemini-2.5-flash",
            "meta-llama/llama-3.3-70b-instruct",
            "deepseek/deepseek-chat",
            "openai/gpt-4o-mini"
        )
        val DEFAULT_FALLBACK_MODELS = listOf(
            "google/gemini-2.5-flash",
            "meta-llama/llama-3.3-70b-instruct",
            "mistralai/mistral-7b-instruct:free"
        )

        private val KEY_ACTIVE_MODEL_ID = stringPreferencesKey("active_model_id")
        private val KEY_PINNED_MODEL_IDS = stringSetPreferencesKey("pinned_model_ids")
        private val KEY_FALLBACK_MODELS = stringPreferencesKey("fallback_models")
        private val KEY_HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        private val KEY_HAPTIC_INTENSITY = intPreferencesKey("haptic_intensity")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val KEY_FREE_MODELS_ONLY = booleanPreferencesKey("free_models_only")
        private val KEY_THEME = stringPreferencesKey("theme")
        private val KEY_CUSTOM_SYSTEM_PROMPT = stringPreferencesKey("custom_system_prompt")

        @Volatile
        private var instance: KeyboardPreferences? = null

        fun getInstance(context: Context): KeyboardPreferences {
            return instance ?: synchronized(this) {
                instance ?: KeyboardPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
