package com.supakeyboard.neuralkey.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.supakeyboard.neuralkey.data.db.NeuralKeyDatabase
import com.supakeyboard.neuralkey.data.repository.OpenRouterRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class SettingsDashboardLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var showContent by mutableStateOf(true)

    private fun setDashboardContent() {
        showContent = true
        composeRule.setContent {
            if (showContent) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    Box(modifier = Modifier.size(width = 360.dp, height = 780.dp)) {
                        CompanionDashboard()
                    }
                }
            }
        }
    }

    @After
    fun tearDown() {
        showContent = false
        composeRule.waitForIdle()
        OpenRouterRepository.resetInstance()
        NeuralKeyDatabase.resetInstance()
        com.supakeyboard.neuralkey.ime.clipboard.ClipboardHistoryManager.resetInstance()
    }

    private fun SemanticsNodeInteraction.assertSingleLineText(label: String) {
        val node = this.assertIsDisplayed().fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)
        action?.action?.invoke(results)
        assertTrue("Expected TextLayoutResult for '$label'", results.isNotEmpty())
        val layout = results.first()
        assertEquals(
            "'$label' must render on exactly 1 horizontal line, got lineCount=${layout.lineCount}",
            1,
            layout.lineCount
        )
        assertFalse(
            "'$label' must not overflow vertically",
            layout.didOverflowHeight
        )
    }

    @Test
    fun setupNeededPillAndFourTabsRenderHorizontallyOnCompactPhone() {
        setDashboardContent()
        composeRule.waitForIdle()

        val density = composeRule.density

        val statusPillBounds = composeRule.onNodeWithTag("ime_status_pill", useUnmergedTree = true)
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val pillWidthDp = with(density) { statusPillBounds.width.toDp() }
        val pillHeightDp = with(density) { statusPillBounds.height.toDp() }

        assertTrue(
            "Status pill must render horizontally on one line, got ${pillWidthDp}x${pillHeightDp}",
            pillWidthDp > pillHeightDp && pillHeightDp <= 40.dp
        )

        composeRule.onNodeWithText("Setup Needed", useUnmergedTree = true)
            .assertSingleLineText("Setup Needed")
        composeRule.onNodeWithText("Ai Keyboard", useUnmergedTree = true)
            .assertSingleLineText("Ai Keyboard")
        composeRule.onNodeWithText("Gemini", useUnmergedTree = true)
            .assertSingleLineText("Gemini")

        val tabLabels = listOf("Home", "Typing", "Gemini AI", "Themes")
        for (i in 0..3) {
            val tabBounds = composeRule.onNodeWithTag("dashboard_tab_$i", useUnmergedTree = true)
                .assertIsDisplayed()
                .fetchSemanticsNode()
                .boundsInRoot
            val tabWidthDp = with(density) { tabBounds.width.toDp() }
            val tabHeightDp = with(density) { tabBounds.height.toDp() }
            assertTrue(
                "Tab $i must have balanced compact bounds, got ${tabWidthDp}x${tabHeightDp}",
                tabWidthDp >= 60.dp && tabHeightDp <= 64.dp
            )
            composeRule.onNodeWithText(tabLabels[i], useUnmergedTree = true)
                .assertSingleLineText(tabLabels[i])
        }
    }

    @Test
    fun allFourHumanFriendlyTabsRenderExpectedSections() {
        setDashboardContent()
        composeRule.waitForIdle()

        // Tab 0: Home
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Gemini API Key"))
        composeRule.onNodeWithText("Gemini API Key", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Save Key"))
        composeRule.onNodeWithText("Save Key", useUnmergedTree = true).assertSingleLineText("Save Key")
        composeRule.onNodeWithText("Paste", useUnmergedTree = true).assertSingleLineText("Paste")
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Save to Drive"))
        composeRule.onNodeWithText("Save to Drive", useUnmergedTree = true).assertSingleLineText("Save to Drive")

        // Tab 1: Typing
        composeRule.onNodeWithTag("dashboard_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Keyboard Layout", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("typing_list").performScrollToNode(hasText("Teach"))
        composeRule.onNodeWithText("0 Learned", useUnmergedTree = true).assertSingleLineText("Learned Badge")
        composeRule.onNodeWithText("Teach", useUnmergedTree = true).assertSingleLineText("Teach")

        // Tab 2: Gemini AI
        composeRule.onNodeWithTag("dashboard_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(hasText("Google Gemini Model"))
        composeRule.onNodeWithText("Google Gemini Model", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(hasText("Save Custom Action"))
        composeRule.onNodeWithText("Save Custom Action", useUnmergedTree = true)
            .assertSingleLineText("Save Custom Action")

        // Tab 3: Themes
        composeRule.onNodeWithTag("dashboard_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(androidx.compose.ui.test.hasScrollAction())[0].performScrollToNode(hasText("23 Keyboard Themes"))
        composeRule.onNodeWithText("23 Keyboard Themes", useUnmergedTree = true)
            .assertSingleLineText("23 Keyboard Themes")
    }

    @Test
    fun canAddCatalogAndCustomLanguagesAndMixPairInSettings() {
        setDashboardContent()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("typing_list").performScrollToNode(hasText("Languages & Dictionaries"))
        composeRule.onNodeWithTag("add_language_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Search "my" alias for Malay and add+mix with English
        composeRule.onNodeWithTag("add_language_search").performTextInput("my")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_lang_option_ms").assertIsDisplayed().performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("🇺🇸 EN + 🇲🇾 MS", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("🇺🇸 EN + 🇲🇾 MS", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Also verify adding a custom language
        composeRule.onNodeWithTag("add_language_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_custom_language_form").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_lang_name_input").performTextInput("Javanese")
        composeRule.onNodeWithTag("custom_lang_code_input").performTextInput("jv")
        composeRule.onNodeWithTag("save_custom_language_button").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Javanese", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Javanese", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }
}
