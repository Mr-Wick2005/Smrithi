package com.example.smrithi001.voice

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SpeechRecognitionHelpersTest {

    @Test
    fun `resolveSpeechLanguageTag returns BCP-47 string tag`() {
        assertEquals("en-US", resolveSpeechLanguageTag(Locale.US))
        assertEquals("en-IN", resolveSpeechLanguageTag(Locale("en", "IN")))
    }

    @Test
    fun `resolveSpeechLanguageTag falls back to en-US for undetermined locale`() {
        assertEquals("en-US", resolveSpeechLanguageTag(Locale.ROOT))
    }

    @Test
    fun `normalizeRmsDb clamps within expected waveform range`() {
        assertEquals(0.08f, normalizeRmsDb(-5f), 0.001f)
        assertEquals(1.0f, normalizeRmsDb(15f), 0.001f)
        assertEquals(0.444f, normalizeRmsDb(5f), 0.01f)
    }

    @Test
    fun `selectBestTranscript prefers first non-blank match and falls back to partial`() {
        assertEquals(
            "Remind me tomorrow at 9 AM",
            selectBestTranscript(listOf("", "  Remind me tomorrow at 9 AM  "), "partial")
        )
        assertEquals(
            "partial transcript",
            selectBestTranscript(listOf("", "   "), "  partial transcript  ")
        )
        assertEquals(
            "partial transcript",
            selectBestTranscript(null, "partial transcript")
        )
    }
}
