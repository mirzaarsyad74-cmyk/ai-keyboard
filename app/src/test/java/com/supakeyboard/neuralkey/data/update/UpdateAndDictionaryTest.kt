package com.supakeyboard.neuralkey.data.update

import androidx.test.core.app.ApplicationProvider
import com.supakeyboard.neuralkey.NeuralKeyApplication
import com.supakeyboard.neuralkey.ime.typing.DictionaryManager
import com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

    private fun assertEqualsUnique(codes: List<String>) {
        assertTrue("Language codes must be unique", codes.toSet().size == codes.size)
    }
}
