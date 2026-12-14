package de.eberhardt.unlockcapture.events

import de.eberhardt.unlockcapture.audit.AuditLog
import de.eberhardt.unlockcapture.settings.CaptureReason
import de.eberhardt.unlockcapture.settings.UnlockLoggingMode

internal data class UnlockEventDecision(
    val shouldLog: Boolean,
    val eventKey: String?,
    val result: String?,
    val captureReason: CaptureReason,
    val shouldNotifyWarning: Boolean,
)

internal fun failedUnlockDecision(warningEnabled: Boolean): UnlockEventDecision =
    UnlockEventDecision(
        shouldLog = true,
        eventKey = AuditLog.EVENT_UNLOCK_FAILED,
        result = "FAIL",
        captureReason = CaptureReason.PASSWORD_FAILED,
        shouldNotifyWarning = warningEnabled,
    )

internal fun successfulUnlockDecision(mode: UnlockLoggingMode): UnlockEventDecision =
    UnlockEventDecision(
        shouldLog = mode == UnlockLoggingMode.ALL,
        eventKey = if (mode == UnlockLoggingMode.ALL) AuditLog.EVENT_UNLOCK_SUCCESS else null,
        result = if (mode == UnlockLoggingMode.ALL) "SUCCESS" else null,
        captureReason = CaptureReason.PASSWORD_SUCCEEDED,
        shouldNotifyWarning = false,
    )

internal fun userPresentDecision(): UnlockEventDecision =
    UnlockEventDecision(
        shouldLog = false,
        eventKey = null,
        result = null,
        captureReason = CaptureReason.USER_PRESENT,
        shouldNotifyWarning = false,
    )
