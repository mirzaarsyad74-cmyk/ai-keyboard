package com.supakeyboard.neuralkey.data.preferences

import android.content.Context
import android.net.Uri
import com.supakeyboard.neuralkey.NeuralKeyApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class KeyboardBackupPayload(
    val version: Int = 1,
    val selectedTheme: String = "SYSTEM_DYNAMIC",
    val showNumberRow: Boolean = false,
    val showEmojiKey: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val autoCorrectionEnabled: Boolean = true,
    val keyMemoryEnabled: Boolean = true,
    val nextWordPredictionEnabled: Boolean = true,
    val glideTypingEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val hapticIntensity: Int = 70,
    val soundEnabled: Boolean = false,
    val geminiModelId: String = "gemini-2.5-flash",
    val customPrompts: List<BackupCustomPrompt> = emptyList()
)

@Serializable
data class BackupCustomPrompt(
    val title: String,
    val instruction: String,
    val category: String = "Styles"
)

/**
 * Exports and restores user preferences and custom AI prompts via Android's Storage Access Framework,
 * allowing direct saving/loading to Google Drive or local storage without needing a GCP OAuth client.
 */
object SettingsBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToUri(context: Context, uri: Uri, app: NeuralKeyApplication): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val prefs = app.keyboardPreferences
                val customPrompts = app.database.userPromptDao().getAllPrompts().first()
                    .filter { !it.isBuiltIn }
                    .map { BackupCustomPrompt(it.title, it.promptInstruction, it.category) }

                val payload = KeyboardBackupPayload(
                    selectedTheme = prefs.selectedTheme.first(),
                    showNumberRow = prefs.showNumberRow.first(),
                    showEmojiKey = prefs.showEmojiKey.first(),
                    suggestionsEnabled = prefs.suggestionsEnabled.first(),
                    autoCorrectionEnabled = prefs.autoCorrectionEnabled.first(),
                    keyMemoryEnabled = prefs.keyMemoryEnabled.first(),
                    nextWordPredictionEnabled = prefs.nextWordPredictionEnabled.first(),
                    glideTypingEnabled = prefs.glideTypingEnabled.first(),
                    hapticEnabled = prefs.hapticFeedbackEnabled.first(),
                    hapticIntensity = prefs.hapticIntensity.first(),
                    soundEnabled = prefs.soundFeedbackEnabled.first(),
                    geminiModelId = prefs.geminiModelId.first(),
                    customPrompts = customPrompts
                )

                val serialized = json.encodeToString(payload)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(serialized.toByteArray(Charsets.UTF_8))
                } ?: error("Could not open backup destination.")
                customPrompts.size
            }
        }

    suspend fun restoreFromUri(context: Context, uri: Uri, app: NeuralKeyApplication): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Could not read backup file.")

                val payload = json.decodeFromString<KeyboardBackupPayload>(raw)
                val prefs = app.keyboardPreferences
                prefs.setSelectedTheme(payload.selectedTheme)
                prefs.setShowNumberRow(payload.showNumberRow)
                prefs.setShowEmojiKey(payload.showEmojiKey)
                prefs.setSuggestionsEnabled(payload.suggestionsEnabled)
                prefs.setAutoCorrectionEnabled(payload.autoCorrectionEnabled)
                prefs.setKeyMemoryEnabled(payload.keyMemoryEnabled)
                prefs.setNextWordPredictionEnabled(payload.nextWordPredictionEnabled)
                prefs.setGlideTypingEnabled(payload.glideTypingEnabled)
                prefs.setHapticFeedbackEnabled(payload.hapticEnabled)
                prefs.setHapticIntensity(payload.hapticIntensity)
                prefs.setSoundFeedbackEnabled(payload.soundEnabled)
                prefs.setGeminiModelId(payload.geminiModelId)

                val existingTitles = app.database.userPromptDao().getAllPrompts().first()
                    .map { it.title.lowercase() }
                    .toSet()
                var restoredPrompts = 0
                payload.customPrompts.forEach { p ->
                    if (p.title.isNotBlank() && p.instruction.isNotBlank() &&
                        p.title.lowercase() !in existingTitles
                    ) {
                        app.openRouterRepository.insertUserPrompt(
                            title = p.title,
                            instruction = p.instruction,
                            category = p.category
                        )
                        restoredPrompts++
                    }
                }
                restoredPrompts
            }
        }
}
