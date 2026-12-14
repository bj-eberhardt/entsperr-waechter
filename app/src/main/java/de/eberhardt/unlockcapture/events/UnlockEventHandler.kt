package de.eberhardt.unlockcapture.events

import android.content.Context
import de.eberhardt.unlockcapture.audit.AuditLog
import de.eberhardt.unlockcapture.capture.CaptureTrigger
import de.eberhardt.unlockcapture.notify.FailedUnlockNotifier
import de.eberhardt.unlockcapture.settings.SettingsRepository
import kotlinx.coroutines.flow.first

class UnlockEventHandler(
    context: Context,
    private val settings: SettingsRepository = SettingsRepository(context.applicationContext),
    private val auditLog: AuditLog = AuditLog(),
    private val failedUnlockNotifier: FailedUnlockNotifier = FailedUnlockNotifier(),
) {
    private val appContext = context.applicationContext

    suspend fun onPasswordFailed() {
        val decision = failedUnlockDecision(settings.failedUnlockWarningEnabled.first())
        auditLog.appendUnlockEvent(
            context = appContext,
            eventKey = requireNotNull(decision.eventKey),
            result = requireNotNull(decision.result),
        )
        if (decision.shouldNotifyWarning) {
            failedUnlockNotifier.show(appContext, settings.recordFailedUnlockWarning())
        }
        CaptureTrigger.start(appContext, decision.captureReason)
    }

    suspend fun onPasswordSucceeded() {
        val decision = successfulUnlockDecision(settings.unlockLoggingMode.first())
        if (!decision.shouldLog) return
        auditLog.appendUnlockEvent(
            context = appContext,
            eventKey = requireNotNull(decision.eventKey),
            result = requireNotNull(decision.result),
        )
        CaptureTrigger.start(appContext, decision.captureReason)
    }

    suspend fun onUserPresent() {
        CaptureTrigger.start(appContext, userPresentDecision().captureReason)
    }
}
