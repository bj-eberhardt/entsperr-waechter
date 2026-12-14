package de.eberhardt.unlockcapture.settings

internal fun parseCaptureMode(raw: String?): CaptureMode =
    runCatching { CaptureMode.valueOf(raw ?: CaptureMode.PHOTO.name) }
        .getOrDefault(CaptureMode.PHOTO)

internal fun parseUnlockLoggingMode(raw: String?): UnlockLoggingMode =
    runCatching { UnlockLoggingMode.valueOf(raw ?: UnlockLoggingMode.FAILED_ONLY.name) }
        .getOrDefault(UnlockLoggingMode.FAILED_ONLY)

internal fun normalizeVideoDurationSeconds(seconds: Int): Int = seconds.coerceIn(3, 20)

internal fun normalizeLockTimeoutMs(timeoutMs: Long): Long = when (timeoutMs) {
    0L, 30_000L, 300_000L -> timeoutMs
    else -> 0L
}
