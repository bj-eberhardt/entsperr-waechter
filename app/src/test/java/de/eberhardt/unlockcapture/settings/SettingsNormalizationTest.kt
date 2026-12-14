package de.eberhardt.unlockcapture.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsNormalizationTest {
    @Test
    fun `missing and invalid capture modes fall back to photo`() {
        assertEquals(CaptureMode.PHOTO, parseCaptureMode(null))
        assertEquals(CaptureMode.PHOTO, parseCaptureMode("unknown"))
    }

    @Test
    fun `valid capture mode is restored`() {
        assertEquals(CaptureMode.VIDEO_4_SECONDS, parseCaptureMode(CaptureMode.VIDEO_4_SECONDS.name))
    }

    @Test
    fun `missing and invalid unlock logging modes fall back to failed only`() {
        assertEquals(UnlockLoggingMode.FAILED_ONLY, parseUnlockLoggingMode(null))
        assertEquals(UnlockLoggingMode.FAILED_ONLY, parseUnlockLoggingMode("unknown"))
    }

    @Test
    fun `valid unlock logging mode is restored`() {
        assertEquals(UnlockLoggingMode.ALL, parseUnlockLoggingMode(UnlockLoggingMode.ALL.name))
    }

    @Test
    fun `video duration is clamped to the supported range`() {
        assertEquals(3, normalizeVideoDurationSeconds(1))
        assertEquals(3, normalizeVideoDurationSeconds(3))
        assertEquals(20, normalizeVideoDurationSeconds(20))
        assertEquals(20, normalizeVideoDurationSeconds(30))
    }

    @Test
    fun `only supported lock timeouts are retained`() {
        assertEquals(0L, normalizeLockTimeoutMs(0L))
        assertEquals(30_000L, normalizeLockTimeoutMs(30_000L))
        assertEquals(300_000L, normalizeLockTimeoutMs(300_000L))
        assertEquals(0L, normalizeLockTimeoutMs(1L))
        assertEquals(0L, normalizeLockTimeoutMs(-1L))
    }
}
