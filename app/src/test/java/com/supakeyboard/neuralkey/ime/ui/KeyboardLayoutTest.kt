package com.supakeyboard.neuralkey.ime.ui

import android.text.InputType
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.supakeyboard.neuralkey.data.db.entity.UserPromptEntity
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardMode
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.mvi.OneHandedMode
import com.supakeyboard.neuralkey.ime.theme.KeyboardThemes
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-port")
@LooperMode(LooperMode.Mode.PAUSED)
class KeyboardLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun toolbarHasNoEmptySuggestionRowAndPanelsKeepHeight() {
        val state = mutableStateOf(KeyboardUiState())
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(state.value, {}, Modifier.testTag("root"))
            }
        }
        val root = compose.onNodeWithTag("root").getUnclippedBoundsInRoot()
        val firstKey = compose.onNodeWithContentDescription("q").getUnclippedBoundsInRoot()
        // One 48dp toolbar, then the first key (including its normal key gutter).
        assertTrue(firstKey.top - root.top < 58.dp)
        for (mode in listOf(
            KeyboardMode.AIMenuMode("hello"),
            KeyboardMode.ModelPickerMode(),
            KeyboardMode.AIStreamingMode("hello", "world", false),
            KeyboardMode.ClipboardFusionMode(),
            KeyboardMode.ArenaCompareMode(
                originalText = "hello",
                modelAId = "google/gemini-2.5-flash",
                modelAName = "Gemini 2.5 Flash",
                modelAText = "Option A",
                modelAStreaming = false,
                modelBId = "openrouter/free",
                modelBName = "OpenRouter Free",
                modelBText = "Option B",
                modelBStreaming = false
            ),
            KeyboardMode.VoiceActionMode(
                transcriptDraft = "Remind team about deployment at 4pm"
            ),
            KeyboardMode.GifStickerMode(
                initialQuery = "party"
            ),
            KeyboardMode.EmojiPickerMode,
            KeyboardMode.ToneQuickMode(
                draftText = "hi team"
            ),
            KeyboardMode.QuickSettingsMode,
            KeyboardMode.QuickThemeMode,
            KeyboardMode.ResizeMode,
            KeyboardMode.TextEditMode(),
            KeyboardMode.FancyFontMode
        )) {
            compose.runOnIdle { state.value = state.value.copy(mode = mode) }
            assertEquals((root.bottom - root.top).value, compose.onNodeWithTag("root").getUnclippedBoundsInRoot().let { (it.bottom - it.top).value }, 0.1f)
        }
    }

    @Test @Config(qualifiers = "w320dp-h640dp-port")
    fun narrowWindowKeepsCommaAndHideControlsAccessible() {
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent {
            MaterialTheme { KeyboardRootView(KeyboardUiState(), intents::add) }
        }
        compose.onNodeWithContentDescription(",").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Hide keyboard").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.KeyPress(",") in intents)
        assertTrue(KeyboardIntent.HideKeyboard in intents)
    }

    @Test @Config(qualifiers = "w800dp-h360dp-land")
    fun landscapeKeepsControlsVisibleAndCompact() {
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(KeyboardUiState(), {}, Modifier.testTag("root"))
            }
        }
        val root = compose.onNodeWithTag("root").getUnclippedBoundsInRoot()
        val comma = compose.onNodeWithContentDescription(",").getUnclippedBoundsInRoot()
        val enter = compose.onNodeWithContentDescription("Enter").getUnclippedBoundsInRoot()
        assertTrue(comma.left >= root.left)
        assertTrue(enter.right <= root.right)
        assertTrue(root.bottom - root.top < 220.dp)
    }

    @Test fun cancelledCharacterTouchDoesNotCommit() {
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent {
            MaterialTheme { KeyboardRootView(KeyboardUiState(), intents::add) }
        }
        compose.onNodeWithContentDescription("q").performTouchInput {
            down(center)
            cancel()
        }
        compose.waitForIdle()
        assertTrue(intents.none { it is KeyboardIntent.KeyPress })
    }

    @Test fun cancelledBackspaceStopsRepeating() {
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent {
            MaterialTheme { KeyboardRootView(KeyboardUiState(), intents::add) }
        }
        compose.onNodeWithContentDescription("Backspace").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithContentDescription("Backspace").performTouchInput { cancel() }
        compose.waitForIdle()
        val afterCancel = intents.size
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        assertEquals(afterCancel, intents.size)
        assertTrue(KeyboardIntent.DeleteBackwards in intents)
    }

    @Test fun suggestionsShareToolbarWithoutMovingKeysAndRemainSelectable() {
        val state = mutableStateOf(KeyboardUiState(inputType = InputType.TYPE_CLASS_TEXT))
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent { MaterialTheme { KeyboardRootView(state.value, intents::add, Modifier.testTag("root")) } }
        val original = compose.onNodeWithContentDescription("q").getUnclippedBoundsInRoot()
        compose.runOnIdle { state.value = state.value.copy(suggestions = listOf("hell", "hello", "help")) }
        compose.onNodeWithText("hello").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.SelectSuggestion("hello") in intents)
        assertEquals(original, compose.onNodeWithContentDescription("q").getUnclippedBoundsInRoot())
        compose.onNodeWithContentDescription("Open AI Studio").assertIsDisplayed()
        compose.onNodeWithContentDescription("Keyboard Settings").assertIsDisplayed()
        compose.onNodeWithContentDescription("Hide keyboard").assertIsDisplayed()
        compose.runOnIdle { state.value = state.value.copy(suggestionsEnabled = false) }
        compose.onNodeWithText("hello").assertDoesNotExist()
        assertEquals(original, compose.onNodeWithContentDescription("q").getUnclippedBoundsInRoot())
    }

    @Test fun urlFieldDoesNotDisplayStaleWordSuggestions() {
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(KeyboardUiState(
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI,
                    suggestions = listOf("hello")
                ), {})
            }
        }
        compose.onNodeWithText("hello").assertDoesNotExist()
        compose.onNodeWithText("✨ Connect Gemini").assertIsDisplayed()
    }

    @Test fun oneHandedModeCompactsKeysAndSupportsSwitchingSides() {
        val state = mutableStateOf(KeyboardUiState(oneHandedMode = OneHandedMode.RIGHT))
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent {
            MaterialTheme { KeyboardRootView(state.value, intents::add, Modifier.testTag("root")) }
        }
        val root = compose.onNodeWithTag("root").getUnclippedBoundsInRoot()
        val qBounds = compose.onNodeWithContentDescription("q").getUnclippedBoundsInRoot()
        // In Right-handed mode, 'q' is shifted right past the 18% left dock sidebar
        assertTrue(qBounds.left > root.left + 40.dp)
        compose.onNodeWithContentDescription("Switch one-handed side").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.SetOneHandedMode(OneHandedMode.LEFT) in intents)
        compose.onNodeWithContentDescription("Exit one-handed mode").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.SetOneHandedMode(OneHandedMode.OFF) in intents)
    }

    @Test @Config(qualifiers = "w673dp-h841dp-port")
    fun foldableUnfoldedDisplayRendersSplitThumbLayoutWithDualSpacebars() {
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(KeyboardUiState(splitKeyboardOnFold = true), intents::add)
            }
        }
        compose.onNodeWithContentDescription("Toggle split keyboard").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.ToggleSplitLayout in intents)
        // Split layout renders two thumb spacebars and creates an ergonomic gap between 't' and 'y'
        assertEquals(2, compose.onAllNodesWithContentDescription("Space").fetchSemanticsNodes().size)
        val tBounds = compose.onNodeWithContentDescription("t").getUnclippedBoundsInRoot()
        val yBounds = compose.onNodeWithContentDescription("y").getUnclippedBoundsInRoot()
        assertTrue(yBounds.left - tBounds.right > 30.dp)
    }

    @Test @Config(qualifiers = "w360dp-h400dp-port")
    fun flipCoverScreenUsesCompactHeightPosture() {
        compose.setContent {
            MaterialTheme { KeyboardRootView(KeyboardUiState(), {}, Modifier.testTag("root")) }
        }
        val root = compose.onNodeWithTag("root").getUnclippedBoundsInRoot()
        assertTrue(root.bottom - root.top < 240.dp)
    }

    @Test fun themesAndEmailPromptsAreAvailable() {
        assertEquals(19, KeyboardThemes.allThemes.size)
        assertTrue(KeyboardThemes.allThemes.any { it.id == "GBOARD_LIGHT" })
        assertTrue(KeyboardThemes.allThemes.any { it.id == "GBOARD_DARK" })
        assertTrue(KeyboardThemes.allThemes.any { it.id == "IOS_LIGHT" })
        assertTrue(KeyboardThemes.allThemes.any { it.id == "IOS_DARK" })
        val prompts = UserPromptEntity.defaultPrompts()
        assertEquals(33, prompts.size)
        assertTrue(prompts.any { it.category == "Email & Drafts" && it.title.contains("Cold Outreach") })
        assertTrue(prompts.any { it.category == "Translation" && it.title == "Translate to Slovak" })
    }

    @Test fun gboardStyleEmojiAndQuickAiActionsDispatchExpectedIntents() {
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(KeyboardUiState(inputType = InputType.TYPE_CLASS_TEXT), intents::add)
            }
        }
        compose.onNodeWithContentDescription("Emoji").assertIsDisplayed().performClick()
        compose.onNodeWithText("✓ Fix Grammar").assertIsDisplayed().performClick()
        compose.onNodeWithText("🎭 Tone").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Keyboard Settings").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.OpenEmojiPicker in intents)
        assertTrue(KeyboardIntent.QuickFixGrammar in intents)
        assertTrue(KeyboardIntent.OpenToneMenu in intents)
        assertTrue(KeyboardIntent.OpenQuickSettings in intents)
    }

    @Test fun quickSettingsGridDispatchesToggleAndNavigationIntents() {
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(KeyboardUiState(mode = KeyboardMode.QuickSettingsMode), intents::add)
            }
        }
        compose.onNodeWithText("Keyboard Settings").assertIsDisplayed()
        compose.onNodeWithText("Floating").assertIsDisplayed().performClick()
        compose.onNodeWithText("Resize (100%)").assertIsDisplayed().performClick()
        compose.onNodeWithText("Text edit").assertIsDisplayed().performClick()
        compose.onNodeWithText("Auto capital").assertIsDisplayed().performClick()
        compose.onNodeWithTag("quick_settings_grid").performScrollToNode(hasText("Theme"))
        compose.onNodeWithText("Theme").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.ToggleFloatingMode in intents)
        assertTrue(KeyboardIntent.OpenResizeMode in intents)
        assertTrue(KeyboardIntent.OpenTextEditMode in intents)
        assertTrue(KeyboardIntent.ToggleAutoCapitalize in intents)
        assertTrue(KeyboardIntent.OpenQuickThemePicker in intents)
    }

    @Test fun resizeAndTextEditAndFloatingModesDispatchExpectedIntents() {
        val intents = mutableListOf<KeyboardIntent>()
        val state = mutableStateOf(KeyboardUiState(mode = KeyboardMode.ResizeMode))
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(state.value, intents::add)
            }
        }
        compose.onNodeWithText("150% Max").assertIsDisplayed().performClick()
        compose.onNodeWithText("125% Tall").assertIsDisplayed().performClick()
        compose.onNodeWithText("+5%").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Reset").assertIsDisplayed().performClick()
        compose.onNodeWithText("Done").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.UpdateHeightScale(1.50f) in intents)
        assertTrue(KeyboardIntent.UpdateHeightScale(1.25f) in intents)
        assertTrue(KeyboardIntent.ResetKeyboardSize in intents)
        assertTrue(KeyboardIntent.CloseResizeMode in intents)

        intents.clear()
        compose.runOnIdle { state.value = KeyboardUiState(mode = KeyboardMode.TextEditMode()) }
        compose.onNodeWithText("Text Editing").assertIsDisplayed()
        compose.onNodeWithText("Select").assertIsDisplayed().performClick()
        compose.onNodeWithText("Copy").assertIsDisplayed().performClick()
        compose.onNodeWithText("Done").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.TextEditAction(com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.TOGGLE_SELECT) in intents)
        assertTrue(KeyboardIntent.TextEditAction(com.supakeyboard.neuralkey.ime.mvi.TextEditCommand.COPY) in intents)
        assertTrue(KeyboardIntent.CloseTextEditMode in intents)

        intents.clear()
        compose.runOnIdle { state.value = KeyboardUiState(isFloatingMode = true) }
        compose.onNodeWithText("Dock").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.ToggleFloatingMode in intents)
    }

    @Test fun floatingModeToggleInsideImeInsetsHostNeverCrashesFrameLayoutParams() {
        val controller = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup()
        try {
            val activity = controller.get()
            val host = ImeInsetsHost(activity)
            val childView = android.view.View(activity).apply {
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            host.addView(childView)
            val parent = android.widget.FrameLayout(activity)
            parent.addView(host)
            activity.setContentView(parent)
            controller.visible()
            assertTrue(childView.layoutParams is android.widget.FrameLayout.LayoutParams)

            host.setFloatingOverlayMode(true)
            assertTrue(childView.layoutParams is android.widget.FrameLayout.LayoutParams)
            assertEquals(android.view.ViewGroup.LayoutParams.MATCH_PARENT, childView.layoutParams.height)
            host.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(2400, android.view.View.MeasureSpec.AT_MOST)
            )
            host.layout(0, 0, host.measuredWidth, host.measuredHeight)
            assertEquals(2400, host.measuredHeight)

            host.setFloatingOverlayMode(false)
            assertTrue(childView.layoutParams is android.widget.FrameLayout.LayoutParams)
            assertEquals(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, childView.layoutParams.height)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test fun futuristicPanelsDispatchExpectedIntents() {
        val intents = mutableListOf<KeyboardIntent>()
        val state = mutableStateOf(
            KeyboardUiState(
                mode = KeyboardMode.ArenaCompareMode(
                    originalText = "draft text",
                    modelAId = "model-a",
                    modelAName = "Model Alpha",
                    modelAText = "Polished Alpha Result",
                    modelAStreaming = false,
                    modelALatencyMs = 420L,
                    modelBId = "model-b",
                    modelBName = "Model Beta",
                    modelBText = "Polished Beta Result",
                    modelBStreaming = false,
                    modelBLatencyMs = 510L
                )
            )
        )
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(state.value, intents::add)
            }
        }
        compose.onNodeWithText("Polished Alpha Result").assertIsDisplayed()
        compose.onNodeWithText("Polished Beta Result").assertIsDisplayed()
        compose.onNodeWithText("✓ Use Model A").performClick()
        assertTrue(KeyboardIntent.CommitArenaWinner("Polished Alpha Result", "model-a") in intents)
    }

    @Test fun mixedLanguageSpacebarAndQuickLanguagePanelWork() {
        val intents = mutableListOf<KeyboardIntent>()
        val state = mutableStateOf(
            KeyboardUiState(
                activeLanguageCode = "en",
                secondaryLanguageCode = "ms",
                enabledLanguageCodes = setOf("en", "ms")
            )
        )
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(state.value, intents::add)
            }
        }
        compose.onNodeWithText("English + Malay").assertIsDisplayed()

        compose.runOnIdle {
            state.value = state.value.copy(mode = KeyboardMode.LanguagePickerMode)
        }
        compose.onNodeWithText("Add / Download").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.OpenLanguageSettings in intents)

        compose.onNodeWithText("Mixed ✓").assertIsDisplayed().performClick()
        assertTrue(KeyboardIntent.ToggleMixedLanguage("ms") in intents)

        compose.onNodeWithTag("quick_language_list").performScrollToNode(hasText("Indonesian"))
        compose.onNodeWithContentDescription("Add Indonesian").performClick()
        assertTrue(KeyboardIntent.EnableLanguage("id") in intents)
    }

    @Test fun holdingNumberKeyShowsGboardMiniSuperscriptPopupAndCommitsOnRelease() {
        val intents = mutableListOf<KeyboardIntent>()
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(KeyboardUiState(showNumberRow = true), intents::add)
            }
        }
        compose.onNodeWithContentDescription("2").performTouchInput {
            down(center)
        }
        compose.mainClock.advanceTimeBy(450)
        compose.waitForIdle()
        compose.onNodeWithText("²").assertIsDisplayed()
        compose.onNodeWithText("⅔").assertIsDisplayed()
        compose.onNodeWithContentDescription("2").performTouchInput {
            up()
        }
        compose.waitForIdle()
        assertTrue(KeyboardIntent.KeyPress("²") in intents)
    }

    @Test fun passwordFieldDisplaysGoogleInlineAutofillChipsInCommandBar() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val autofillChip = android.widget.TextView(context).apply {
            text = "user@gmail.com"
        }
        compose.setContent {
            MaterialTheme {
                KeyboardRootView(
                    uiState = KeyboardUiState(
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
                        isSensitiveField = true
                    ),
                    onIntent = {},
                    inlineAutofillViews = listOf(autofillChip)
                )
            }
        }
        compose.waitForIdle()
        assertNotNull(autofillChip.parent)
    }
}
