package de.eberhardt.unlockcapture.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SettingsRepositoryTest {
    private lateinit var directory: File
    private lateinit var scope: CoroutineScope
    private lateinit var dataStoreFile: File
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: SettingsRepository

    @Before
    fun setUp() {
        directory = Files.createTempDirectory("unlock-capture-settings-test").toFile()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        dataStoreFile = directory.resolve("settings.preferences_pb")
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { dataStoreFile })
        repository = SettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        directory.deleteRecursively()
    }

    @Test
    fun `missing settings use safe defaults`() = runBlocking {
        assertEquals(
            AppSettings(
                captureMode = CaptureMode.PHOTO,
                videoDurationSeconds = 4,
                unlockLoggingMode = UnlockLoggingMode.FAILED_ONLY,
                lockEnabled = false,
                lockTimeoutMs = 0L,
                lastAuthElapsedMs = 0L,
                failedUnlockWarningEnabled = false,
            ),
            repository.appSettings.first(),
        )
    }

    @Test
    fun `settings setters persist the complete app configuration`() = runBlocking {
        repository.setCaptureMode(CaptureMode.VIDEO_4_SECONDS)
        repository.setVideoDurationSeconds(12)
        repository.setUnlockLoggingMode(UnlockLoggingMode.ALL)
        repository.setLockEnabled(true)
        repository.setLockTimeoutMs(300_000L)
        repository.setLastAuthElapsedMs(1234L)
        repository.setFailedUnlockWarningEnabled(true)

        assertEquals(
            AppSettings(
                captureMode = CaptureMode.VIDEO_4_SECONDS,
                videoDurationSeconds = 12,
                unlockLoggingMode = UnlockLoggingMode.ALL,
                lockEnabled = true,
                lockTimeoutMs = 300_000L,
                lastAuthElapsedMs = 1234L,
                failedUnlockWarningEnabled = true,
            ),
            repository.appSettings.first(),
        )
    }

    @Test
    fun `setters normalize video duration and lock timeout`() = runBlocking {
        repository.setVideoDurationSeconds(1)
        assertEquals(3, repository.videoDurationSeconds.first())

        repository.setVideoDurationSeconds(30)
        assertEquals(20, repository.videoDurationSeconds.first())

        repository.setLockTimeoutMs(1L)
        assertEquals(0L, repository.lockTimeoutMs.first())
        repository.setLockTimeoutMs(30_000L)
        assertEquals(30_000L, repository.lockTimeoutMs.first())
    }

    @Test
    fun `invalid stored enum values use defaults`() = runBlocking {
        dataStore.edit { preferences ->
            preferences[stringPreferencesKey("capture_mode")] = "INVALID"
            preferences[stringPreferencesKey("unlock_logging_mode")] = "INVALID"
        }

        val settings = repository.appSettings.first()

        assertEquals(CaptureMode.PHOTO, settings.captureMode)
        assertEquals(UnlockLoggingMode.FAILED_ONLY, settings.unlockLoggingMode)
    }

    @Test
    fun `failed warning statistics increment and reset`() = runBlocking {
        val first = repository.recordFailedUnlockWarning()
        val second = repository.recordFailedUnlockWarning()

        assertEquals(1, first.count)
        assertEquals(2, second.count)
        assertTrue(first.lastTimestampMs > 0L)
        assertTrue(second.lastTimestampMs >= first.lastTimestampMs)

        repository.resetFailedUnlockWarningStats()

        assertEquals(1, repository.recordFailedUnlockWarning().count)
    }
}
