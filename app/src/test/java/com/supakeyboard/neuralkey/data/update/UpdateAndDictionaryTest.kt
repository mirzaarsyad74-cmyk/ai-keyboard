package com.supakeyboard.neuralkey.data.update

import androidx.test.core.app.ApplicationProvider
import com.supakeyboard.neuralkey.NeuralKeyApplication
import com.supakeyboard.neuralkey.ime.typing.CustomLanguageSpec
import com.supakeyboard.neuralkey.ime.typing.DictionaryManager
import com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
import com.supakeyboard.neuralkey.ime.typing.KeyboardScriptLayout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateAndDictionaryTest {

    @Test
    fun versionComparisonDetectsNewerGitHubReleases() {
        assertTrue(GitHubReleaseUpdater.isNewerVersion("v1.4.0", "1.3.0"))
        assertTrue(GitHubReleaseUpdater.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(GitHubReleaseUpdater.isNewerVersion("v1.4.1", "1.4.0"))
        assertTrue(GitHubReleaseUpdater.isNewerVersion("v1.4.0.1", "1.4.0"))

        assertFalse(GitHubReleaseUpdater.isNewerVersion("v1.4.0", "1.4.0"))
        assertFalse(GitHubReleaseUpdater.isNewerVersion("1.3.9", "1.4.0"))
        assertFalse(GitHubReleaseUpdater.isNewerVersion("v1.4.0-rc1", "1.4.0"))
        assertFalse(GitHubReleaseUpdater.isNewerVersion("0.9.9", "1.0.0"))
    }

    @Test
    fun catalogHasAllSelectableLanguagesWithUniqueCodes() {
        val languages = KeyboardLanguageCatalog.languages
        assertTrue("Expected at least 18 languages", languages.size >= 18)
        assertEqualsUnique(languages.map { it.code })
        assertTrue(languages.any { it.code == "en" })
        assertTrue(languages.any { it.code == "ms" })
        assertTrue(languages.any { it.code == "id" })
        assertTrue(languages.any { it.code == "ar" })
        assertTrue(languages.any { it.code == "ru" })
        assertTrue(languages.any { it.code == "zh" })
        assertTrue(languages.all { it.displayName.isNotBlank() && it.nativeName.isNotBlank() && it.flag.isNotBlank() })
    }

    @Test
    fun dictionaryManagerLoadsEnglishAndStarterPacksCleanly() {
        val app = ApplicationProvider.getApplicationContext<NeuralKeyApplication>()
        val manager = DictionaryManager(app)

        assertTrue(manager.isPackDownloaded("en"))
        val enEngine = manager.getEngine("en")
        assertNotNull(enEngine)
        assertTrue(enEngine!!.suggestions("hel").isNotEmpty())

        val msEngine = manager.getEngine("ms")
        assertNotNull(msEngine)
        assertTrue(msEngine!!.suggestions("sel").any { it.equals("selamat", ignoreCase = true) })

        val idEngine = manager.getEngine("id")
        assertNotNull(idEngine)
        assertTrue(idEngine!!.suggestions("ter").any { it.equals("terima", ignoreCase = true) })

        val esEngine = manager.getEngine("es")
        assertNotNull(esEngine)
        assertTrue(esEngine!!.suggestions("gra").any { it.equals("gracias", ignoreCase = true) })

        val arEngine = manager.getEngine("ar")
        assertNotNull(arEngine)
        assertTrue(arEngine!!.suggestions("م").isNotEmpty())
    }

    @Test
    fun catalogFixesFullUrlsAndSupportsCustomAndMixedLanguages() = runBlocking {
        assertTrue(KeyboardLanguageCatalog.find("tl").frequencyListUrl!!.endsWith("tl_full.txt"))
        assertTrue(KeyboardLanguageCatalog.find("ja").frequencyListUrl!!.endsWith("ja_full.txt"))
        assertTrue(KeyboardLanguageCatalog.find("hi").frequencyListUrl!!.endsWith("hi_full.txt"))
        assertTrue(KeyboardLanguageCatalog.find("sk").code == "sk")

        val custom = CustomLanguageSpec(
            code = "jv",
            displayName = "Javanese",
            nativeName = "Basa Jawa",
            layout = KeyboardScriptLayout.QWERTY
        )
        assertEquals("Javanese", KeyboardLanguageCatalog.find("jv", listOf(custom)).displayName)

        val app = ApplicationProvider.getApplicationContext<NeuralKeyApplication>()
        val prefs = app.keyboardPreferences
        prefs.setMixedLanguages("en", "ms")
        assertEquals("en", prefs.activeLanguageCode.first())
        assertEquals("ms", prefs.secondaryLanguageCode.first())
        assertTrue("ms" in prefs.enabledLanguageCodes.first())

        prefs.addCustomLanguage(custom)
        assertTrue("jv" in prefs.enabledLanguageCodes.first())
        assertTrue(prefs.customLanguages.first().any { it.code == "jv" })

        // Disabling active/mixed secondary clears secondary cleanly
        prefs.toggleEnabledLanguage("ms")
        assertNull(prefs.secondaryLanguageCode.first())
    }

    private fun assertEqualsUnique(codes: List<String>) {
        assertTrue("Language codes must be unique", codes.toSet().size == codes.size)
    }
}
