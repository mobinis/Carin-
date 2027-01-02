package com.selfcarehero.nativeapp

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BackupValidationResult
import com.selfcarehero.nativeapp.domain.ExportedExtensionBundle
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Fault injection for the `restoreExtensions` seam of
 * [SanctuaryRepository.commitValidatedImport] (EXT-T10): extension files are
 * restored only after the vault import itself succeeds, and a restore
 * failure is surfaced to the caller.
 *
 * Honest partial semantics, pinned as-is: the vault replacement is already
 * committed when the extension restore runs, so a restore failure returns
 * [Result.failure] but does NOT roll the vault back. Callers must not read
 * that failure as "nothing changed".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExtensionRestoreFaultInjectionTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: SanctuaryRepository

    private val nowMs = CairnTestFixtures.FIXED_EPOCH_MS

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        clearTestStorage()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SanctuaryRepository(app, customDb = db)
    }

    @After
    fun tearDown() {
        db.close()
        clearTestStorage()
    }

    private fun clearTestStorage() {
        CairnTestFixtures.resetRobolectricAppStorage(app)
        val restoreDir = File(app.filesDir, "restore_points")
        if (restoreDir.exists()) {
            restoreDir.deleteRecursively()
        }
    }

    private fun includedBundle(): ExportedExtensionBundle {
        val bundle = BackupEngine.collectExtensionBundle(
            mapOf(
                "cairn_plugins_v2/registry.json" to "{\"plugins\":[]}".toByteArray(Charsets.UTF_8),
                "cairn_extensions_v3/registry.json" to "{}".toByteArray(Charsets.UTF_8)
            )
        )
        assertTrue(bundle.included)
        assertEquals(2, bundle.files.size)
        return bundle
    }

    /**
     * Builds a preview through the real export -> validate path so the
     * extension bundle arrives exactly as it would from a backup file.
     */
    private fun previewWithBundle(
        coins: Int,
        bundle: ExportedExtensionBundle?,
        tamperChecksum: Boolean = false
    ): BackupValidationResult {
        val state = CairnTestFixtures.freshState().copy(coins = coins)
        val payload = BackupEngine.createExportPayload(state, nowMs = nowMs, extensions = bundle)
        var raw = SanctuaryJson.encodeToString(payload)
        if (tamperChecksum) {
            val obj = SanctuaryJson.parseToJsonElement(raw).jsonObject.toMutableMap()
            obj["checksum"] = JsonPrimitive("chk_deadbeef")
            raw = SanctuaryJson.encodeToString(JsonObject.serializer(), JsonObject(obj))
        }
        return BackupEngine.validateAndPrepareImport(raw)
    }

    @Test
    fun extensionRestoreFailureSurfacesFailureAfterVaultAlreadyReplaced() = runBlocking {
        repo.persistFullState(CairnTestFixtures.freshState().copy(coins = 111), nowMs = nowMs)
        val bundle = includedBundle()
        val preview = previewWithBundle(coins = 999, bundle = bundle)
        assertTrue(preview.valid)
        assertEquals(true, preview.checksumVerified)
        assertEquals(bundle, preview.extensionBundle)

        val boom = IllegalStateException("extension staging exploded")
        var restoreCalls = 0
        var receivedBundle: ExportedExtensionBundle? = null
        var coinsWhenRestoreRan: Int? = null

        val result = repo.commitValidatedImport(
            validation = preview,
            restoreExtensions = { ext ->
                restoreCalls += 1
                receivedBundle = ext
                // The seam runs after the vault commit, so the imported
                // state must already be the stored state at this point.
                coinsWhenRestoreRan = runBlocking { repo.getCurrentAppStateSync().coins }
                Result.failure(boom)
            }
        )

        assertTrue(result.isFailure)
        assertSame(boom, result.exceptionOrNull())
        assertEquals(1, restoreCalls)
        assertEquals(bundle, receivedBundle)
        assertEquals(999, coinsWhenRestoreRan)
        // Partial semantics pinned honestly: failure is reported, but the
        // vault was already replaced and is not rolled back.
        assertEquals(999, repo.getCurrentAppStateSync().coins)
    }

    @Test
    fun extensionRestoreSuccessCommitsVaultAndExcludedBundleNeverInvokesRestore() = runBlocking {
        repo.persistFullState(CairnTestFixtures.freshState().copy(coins = 111), nowMs = nowMs)
        val bundle = includedBundle()

        var restoreCalls = 0
        var receivedBundle: ExportedExtensionBundle? = null
        val success = repo.commitValidatedImport(
            validation = previewWithBundle(coins = 999, bundle = bundle),
            restoreExtensions = { ext ->
                restoreCalls += 1
                receivedBundle = ext
                Result.success(Unit)
            }
        )
        assertTrue(success.isSuccess)
        assertEquals(999, success.getOrThrow().coins)
        assertEquals(1, restoreCalls)
        assertEquals(bundle, receivedBundle)
        assertEquals(999, repo.getCurrentAppStateSync().coins)

        // A bundle that was not included in the export must not trigger a
        // restore (which could erase local extension data), while the vault
        // import itself still succeeds.
        val excluded = repo.commitValidatedImport(
            validation = previewWithBundle(
                coins = 555,
                bundle = ExportedExtensionBundle(included = false)
            ),
            restoreExtensions = {
                restoreCalls += 1
                Result.success(Unit)
            }
        )
        assertTrue(excluded.isSuccess)
        assertEquals(555, repo.getCurrentAppStateSync().coins)
        assertEquals(1, restoreCalls)
    }

    @Test
    fun checksumMismatchNeverInvokesExtensionRestoreOrTouchesVault() = runBlocking {
        repo.persistFullState(CairnTestFixtures.freshState().copy(coins = 111), nowMs = nowMs)
        val bundle = includedBundle()
        val preview = previewWithBundle(coins = 999, bundle = bundle, tamperChecksum = true)
        // The tampered preview still parses and still carries the included
        // bundle, so only the checksum guard stands between it and restore.
        assertTrue(preview.valid)
        assertEquals(false, preview.checksumVerified)
        assertEquals(bundle, preview.extensionBundle)

        var restoreCalls = 0
        val result = repo.commitValidatedImport(
            validation = preview,
            restoreExtensions = {
                restoreCalls += 1
                Result.success(Unit)
            }
        )

        assertTrue(result.isFailure)
        assertTrue(
            result.exceptionOrNull()?.message?.contains("checksum", ignoreCase = true) == true
        )
        assertEquals(0, restoreCalls)
        assertEquals(111, repo.getCurrentAppStateSync().coins)
    }

    @Test
    fun invalidPreviewNeverInvokesExtensionRestoreEvenWhenBundlePresent() = runBlocking {
        repo.persistFullState(CairnTestFixtures.freshState().copy(coins = 111), nowMs = nowMs)
        // Real invalid previews never carry a bundle, so construct one
        // directly to pin the guard ordering: validity is checked before
        // the extension seam is even considered.
        val invalid = BackupValidationResult(
            valid = false,
            error = "Schema corruption: nodes collection missing.",
            sourceFormat = "export_payload_v2",
            checksumVerified = true,
            parsedState = CairnTestFixtures.freshState().copy(coins = 999),
            extensionBundle = includedBundle()
        )
        assertFalse(invalid.valid)

        var restoreCalls = 0
        val result = repo.commitValidatedImport(
            validation = invalid,
            restoreExtensions = {
                restoreCalls += 1
                Result.success(Unit)
            }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(0, restoreCalls)
        assertEquals(111, repo.getCurrentAppStateSync().coins)
    }
}
