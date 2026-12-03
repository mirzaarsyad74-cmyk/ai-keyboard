package com.supakeyboard.neuralkey.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiApiClientTest {

    @Test
    fun detectsValidGoogleApiKeyFormat() {
        assertTrue(GeminiApiClient.looksLikeGoogleApiKey("AIzaSyDummyKey1234567890ABCDEFGHIJKLMNO"))
        assertFalse(GeminiApiClient.looksLikeGoogleApiKey("sk-or-v1-123456789012345678901234567890"))
        assertFalse(GeminiApiClient.looksLikeGoogleApiKey("hello world"))
        assertFalse(GeminiApiClient.looksLikeGoogleApiKey("AIzaShort"))
    }

    @Test
    fun curatedModelsIncludeFlashDefault() {
        assertEquals("gemini-2.5-flash", GeminiApiClient.DEFAULT_MODEL_ID)
        assertTrue(GeminiApiClient.CURATED_MODELS.any { it.id == "gemini-2.5-flash" })
        assertTrue(GeminiApiClient.CURATED_MODELS.any { it.id == "gemini-2.5-flash-lite" })
        assertTrue(GeminiApiClient.CURATED_MODELS.any { it.id == "gemini-2.5-pro" })
    }
}
