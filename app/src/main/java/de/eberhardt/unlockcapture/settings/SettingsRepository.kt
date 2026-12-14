package de.eberhardt.unlockcapture.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class FailedUnlockWarningStats(
    val count: Int,
    val lastTimestampMs: Long,
)

class SettingsRepository private constructor(
    private val dataStore: DataStore<Preferences>,
    @Suppress("UNUSED_PARAMETER") testOnly: Boolean,
) {
    constructor(context: Context) : this(context.dataStore, testOnly = false)

    internal constructor(dataStore: DataStore<Preferences>) : this(dataStore, testOnly = true)

    private val captureModeKey = stringPreferencesKey("capture_mode")
    private val videoDurationSecondsKey = intPreferencesKey("video_duration_seconds")
    private val unlockLoggingModeKey = stringPreferencesKey("unlock_logging_mode")
    private val lockEnabledKey = booleanPreferencesKey("lock_enabled")
    private val lockTimeoutMsKey = longPreferencesKey("lock_timeout_ms")
    private val lastAuthElapsedMsKey = longPreferencesKey("last_auth_elapsed_ms")
    private val failedUnlockWarningEnabledKey = booleanPreferencesKey("failed_unlock_warning_enabled")
    private val failedUnlockWarningCountKey = intPreferencesKey("failed_unlock_warning_count")
    private val failedUnlockWarningLastTimestampMsKey = longPreferencesKey("failed_unlock_warning_last_timestamp_ms")

    val appSettings: Flow<AppSettings> =
        dataStore.data.map { prefs ->
            AppSettings(
                captureMode = parseCaptureMode(prefs[captureModeKey]),
                videoDurationSeconds = normalizeVideoDurationSeconds(prefs[videoDurationSecondsKey] ?: 4),
                unlockLoggingMode = parseUnlockLoggingMode(prefs[unlockLoggingModeKey]),
                lockEnabled = prefs[lockEnabledKey] ?: false,
                lockTimeoutMs = normalizeLockTimeoutMs(prefs[lockTimeoutMsKey] ?: 0L),
                lastAuthElapsedMs = prefs[lastAuthElapsedMsKey] ?: 0L,
                failedUnlockWarningEnabled = prefs[failedUnlockWarningEnabledKey] ?: false,
            )
        }

    val videoDurationSeconds: Flow<Int> =
        dataStore.data.map { prefs ->
            normalizeVideoDurationSeconds(prefs[videoDurationSecondsKey] ?: 4)
        }

    val unlockLoggingMode: Flow<UnlockLoggingMode> =
        dataStore.data.map { prefs ->
            parseUnlockLoggingMode(prefs[unlockLoggingModeKey])
        }

    val lockEnabled: Flow<Boolean> =
        dataStore.data.map { prefs ->
            prefs[lockEnabledKey] ?: false
        }

    val lockTimeoutMs: Flow<Long> =
        dataStore.data.map { prefs ->
            normalizeLockTimeoutMs(prefs[lockTimeoutMsKey] ?: 0L)
        }

    val lastAuthElapsedMs: Flow<Long> =
        dataStore.data.map { prefs ->
            prefs[lastAuthElapsedMsKey] ?: 0L
        }

    val failedUnlockWarningEnabled: Flow<Boolean> =
        dataStore.data.map { prefs ->
            prefs[failedUnlockWarningEnabledKey] ?: false
        }

    val captureMode: Flow<CaptureMode> =
        dataStore.data.map { prefs ->
            parseCaptureMode(prefs[captureModeKey])
        }

    suspend fun setCaptureMode(mode: CaptureMode) {
        dataStore.edit { it[captureModeKey] = mode.name }
    }

    suspend fun setVideoDurationSeconds(seconds: Int) {
        val clamped = normalizeVideoDurationSeconds(seconds)
        dataStore.edit { it[videoDurationSecondsKey] = clamped }
    }

    suspend fun setUnlockLoggingMode(mode: UnlockLoggingMode) {
        dataStore.edit { it[unlockLoggingModeKey] = mode.name }
    }

    suspend fun setLockEnabled(enabled: Boolean) {
        dataStore.edit { it[lockEnabledKey] = enabled }
    }

    suspend fun setLockTimeoutMs(timeoutMs: Long) {
        val normalized = normalizeLockTimeoutMs(timeoutMs)
        dataStore.edit { it[lockTimeoutMsKey] = normalized }
    }

    suspend fun setLastAuthElapsedMs(elapsedMs: Long) {
        dataStore.edit { it[lastAuthElapsedMsKey] = elapsedMs }
    }

    suspend fun setFailedUnlockWarningEnabled(enabled: Boolean) {
        dataStore.edit { it[failedUnlockWarningEnabledKey] = enabled }
    }

    suspend fun recordFailedUnlockWarning(): FailedUnlockWarningStats {
        var stats = FailedUnlockWarningStats(count = 1, lastTimestampMs = System.currentTimeMillis())
        dataStore.edit { prefs ->
            val count = ((prefs[failedUnlockWarningCountKey] ?: 0) + 1).coerceAtLeast(1)
            val timestampMs = System.currentTimeMillis()
            prefs[failedUnlockWarningCountKey] = count
            prefs[failedUnlockWarningLastTimestampMsKey] = timestampMs
            stats = FailedUnlockWarningStats(count = count, lastTimestampMs = timestampMs)
        }
        return stats
    }

    suspend fun resetFailedUnlockWarningStats() {
        dataStore.edit { prefs ->
            prefs.remove(failedUnlockWarningCountKey)
            prefs.remove(failedUnlockWarningLastTimestampMsKey)
        }
    }

}
