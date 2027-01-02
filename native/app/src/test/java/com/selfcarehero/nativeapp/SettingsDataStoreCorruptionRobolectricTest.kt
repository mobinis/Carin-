package com.selfcarehero.nativeapp

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.SettingsDataStore
import com.selfcarehero.nativeapp.data.VaultReplacementBlockedException
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Regression tests for corrupt Settings DataStore handling: corruption must fail
 * closed (PIN lock reported enabled) and must never be treated as a fresh
 * install that seeds, persists, or imports over the top of it. The corrupt
 * file bytes must be preserved untouched for recovery/diagnosis.
 *
 * SDK 35 is deliberate, not incidental: `preferencesDataStore` is a
 * process/sandbox-wide singleton delegate, so in the shared SDK 34 sandbox an
 * earlier test class may already have initialised the DataStore with healthy
 * in-memory state and the garbage file written here would never be re-read
 * (order-dependent false pass/fail). A distinct runtime SDK gives this class
 * its own Robolectric sandbox/classloader, so the corrupt file below is the
 * first thing the delegate ever reads. The SDK 35 android-all jar is already
 * provisioned offline by the `robolectricSdk35` Gradle configuration. Do not
 * "normalise" this back to SDK 34, and do not add another SDK 35 test class
 * that touches SettingsDataStore with healthy state.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsDataStoreCorruptionRobolectricTest {

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: SanctuaryRepository
    private lateinit var settingsFile: File

    /**
     * 0x0F is protobuf field 1 with wire type 7, which is invalid, so the
     * Preferences serializer rejects these bytes as corrupt instead of
     * parsing them as unknown fields.
     */
    private val corruptBytes = ByteArray(64) { 0x0F.toByte() }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)

        // Plant the corrupt preferences file BEFORE any SettingsDataStore /
        // SanctuaryRepository construction can initialise the delegate.
        settingsFile = File(app.filesDir, "datastore/selfcare_hero_settings.preferences_pb")
        settingsFile.parentFile?.mkdirs()
        settingsFile.writeBytes(corruptBytes)
        assertArrayEquals(corruptBytes, settingsFile.readBytes())

        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SanctuaryRepository(app, customDb = db)
    }

    @After
    fun tearDown() {
        db.close()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @Test
    fun corruptSettingsSnapshotFailsClosedAndRefusesSeeding() = runBlocking {
        val snapshot = repo.settingsStore.getSnapshot()
        assertTrue("Corrupt settings must be reported as corrupt", snapshot.isCorrupt)
        assertTrue(
            "Corrupt settings must fail closed with PIN lock enabled",
            snapshot.pinLockEnabled
        )
        assertEquals("", snapshot.pinHash)

        // A separately constructed store shares the same delegate/file and
        // must reach the same fail-closed conclusion.
        val flowSnapshot = SettingsDataStore(app).preferencesFlow.first()
        assertTrue(flowSnapshot.isCorrupt)
        assertTrue(flowSnapshot.pinLockEnabled)

        assertNull(
            "Expected empty Room vault before ensureInitialized()",
            db.sanctuaryDao().getPrimaryVaultSync()
        )

        val failure = runCatching { repo.ensureInitialized() }.exceptionOrNull()
        assertTrue(
            "ensureInitialized must refuse to seed over corrupt settings, was: $failure",
            failure is IllegalStateException
        )
        assertTrue(failure!!.message.orEmpty().contains("corrupt", ignoreCase = true))

        assertNull(
            "Refused seeding must not create a primary vault",
            db.sanctuaryDao().getPrimaryVaultSync()
        )
        assertArrayEquals(
            "Corrupt settings bytes must be preserved untouched",
            corruptBytes,
            settingsFile.readBytes()
        )
    }

    @Test
    fun corruptSettingsBlockPersistAndNoSafeguardImportWithoutTouchingVaultOrFile() = runBlocking {
        // A genuinely valid import preview, so the only reason to block the
        // commit is the corrupt settings file.
        val importState = CairnTestFixtures.freshState().copy(coins = 4242)
        val importJson = SanctuaryJson.encodeToString(
            BackupEngine.createExportPayload(
                importState,
                nowMs = CairnTestFixtures.FIXED_EPOCH_MS
            )
        )
        val preview = BackupEngine.validateAndPrepareImport(importJson)
        assertTrue("Import preview fixture must be valid: ${preview.error}", preview.valid)
        assertNotNull(preview.parsedState)

        val importResult = repo.commitValidatedImport(preview)
        assertTrue("Import must be blocked by corrupt settings", importResult.isFailure)
        val importFailure = importResult.exceptionOrNull()
        assertTrue(
            "Import must fail as a blocked vault replacement, was: $importFailure",
            importFailure is VaultReplacementBlockedException
        )
        assertTrue(importFailure!!.message.orEmpty().contains("corrupt", ignoreCase = true))
        assertNull(
            "Blocked import must not create a primary vault",
            db.sanctuaryDao().getPrimaryVaultSync()
        )

        val persistFailure = runCatching {
            repo.persistFullState(
                CairnTestFixtures.freshState(),
                nowMs = CairnTestFixtures.FIXED_EPOCH_MS
            )
        }.exceptionOrNull()
        assertTrue(
            "persistFullState must refuse to commit when settings cannot sync, was: $persistFailure",
            persistFailure is IllegalStateException
        )
        assertTrue(persistFailure!!.message.orEmpty().contains("corrupt", ignoreCase = true))
        assertNull(
            "Refused persist must not create a primary vault",
            db.sanctuaryDao().getPrimaryVaultSync()
        )

        val snapshot = repo.settingsStore.getSnapshot()
        assertTrue(snapshot.isCorrupt)
        assertTrue(snapshot.pinLockEnabled)
        assertArrayEquals(
            "Corrupt settings bytes must be preserved untouched",
            corruptBytes,
            settingsFile.readBytes()
        )
    }
}
