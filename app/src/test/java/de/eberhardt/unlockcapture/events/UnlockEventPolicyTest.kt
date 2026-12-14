package de.eberhardt.unlockcapture.events

import de.eberhardt.unlockcapture.settings.CaptureReason
import de.eberhardt.unlockcapture.settings.UnlockLoggingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockEventPolicyTest {
    @Test
    fun `failed unlock is logged and captured`() {
        val decision = failedUnlockDecision(warningEnabled = false)

        assertTrue(decision.shouldLog)
        assertEquals("unlock_failed", decision.eventKey)
        assertEquals("FAIL", decision.result)
        assertEquals(CaptureReason.PASSWORD_FAILED, decision.captureReason)
        assertFalse(decision.shouldNotifyWarning)
    }

    @Test
    fun `failed unlock enables warning only when configured`() {
        assertFalse(failedUnlockDecision(warningEnabled = false).shouldNotifyWarning)
        assertTrue(failedUnlockDecision(warningEnabled = true).shouldNotifyWarning)
    }

    @Test
    fun `successful unlock is ignored in failed-only mode`() {
        val decision = successfulUnlockDecision(UnlockLoggingMode.FAILED_ONLY)

        assertFalse(decision.shouldLog)
        assertEquals(CaptureReason.PASSWORD_SUCCEEDED, decision.captureReason)
        assertEquals(null, decision.eventKey)
        assertEquals(null, decision.result)
    }

    @Test
    fun `successful unlock is logged and captured in all mode`() {
        val decision = successfulUnlockDecision(UnlockLoggingMode.ALL)

        assertTrue(decision.shouldLog)
        assertEquals("unlock_success", decision.eventKey)
        assertEquals("SUCCESS", decision.result)
        assertEquals(CaptureReason.PASSWORD_SUCCEEDED, decision.captureReason)
    }

    @Test
    fun `user present is captured without an audit entry`() {
        val decision = userPresentDecision()

        assertFalse(decision.shouldLog)
        assertEquals(CaptureReason.USER_PRESENT, decision.captureReason)
        assertEquals(null, decision.eventKey)
        assertEquals(null, decision.result)
    }
}
