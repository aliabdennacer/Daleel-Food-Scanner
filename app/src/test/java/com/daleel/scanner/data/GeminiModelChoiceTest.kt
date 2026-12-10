package com.daleel.scanner.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiModelChoiceTest {
    private val client = GeminiClient()

    @Test
    fun followsGooglesReplacementHint() {
        val msg = "This model models/gemini-2.5-flash-lite is no longer available to new users. " +
            "Please update your code to use models/gemini-3.5-flash-lite for the latest features"
        assertEquals("gemini-3.5-flash-lite", client.replacementIn(msg))
        assertNull(client.replacementIn("The model is overloaded. Please try again later."))
    }

    @Test
    fun newestFlashFirstThenLite() {
        val available = listOf(
            "gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-3.5-flash-lite", "gemini-3.5-flash",
            "gemini-3.7-flash-preview-11-2026", "gemini-3.5-flash-image", "gemini-3.1-pro-preview", "gemini-flash-latest",
        )
        val order = client.candidates(available)
        assertEquals("gemini-flash-latest", order[0])
        assertEquals("gemini-3.7-flash-preview-11-2026", order[1])
        assertEquals("gemini-3.5-flash", order[2])
        assertEquals("gemini-3.5-flash-lite", order[3])
        assert("gemini-3.5-flash-image" !in order)
        assert("gemini-3.1-pro-preview" !in order)
    }
}
