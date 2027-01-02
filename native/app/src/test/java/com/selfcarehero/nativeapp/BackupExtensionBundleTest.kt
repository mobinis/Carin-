package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.ExportedExtensionBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * EXT-T10: extension packages/state are included in backup export and
 * restored only as staged/disabled data (never auto-activated). Oversize
 * bundles are excluded with a loud warning.
 */
class BackupExtensionBundleTest {

    @Test
    fun roundTripIncludesExtensionFilesAndOversizeIsRejectedLoudly() {
        val files = mapOf(
            "cairn_plugins_v2/registry.json" to "{\"plugins\":[]}".toByteArray(),
            "cairn_extensions_v3/installed/com.example/pkg.json" to "{\"formatVersion\":3}".toByteArray()
        )
        val bundle = BackupEngine.collectExtensionBundle(files)
        assertTrue(bundle.included)
        assertNull(bundle.warning)
        assertEquals(2, bundle.files.size)

        val decoded = BackupEngine.decodeExtensionBundle(bundle)
        assertEquals(files.keys, decoded.keys)
        assertEquals("{\"plugins\":[]}", decoded.getValue("cairn_plugins_v2/registry.json").toString(Charsets.UTF_8))

        val oversized = BackupEngine.collectExtensionBundle(
            files = mapOf("cairn_plugins_v2/big.bin" to ByteArray(128)),
            maxBytes = 16
        )
        assertFalse(oversized.included)
        assertTrue(oversized.files.isEmpty())
        assertTrue(oversized.warning?.contains("not included") == true)
        assertTrue(runCatching { BackupEngine.collectExtensionBundle(files, maxBytes = 0L) }.isFailure)

        // Incomplete collection (a file skipped for budget/read failure) is
        // excluded loudly, never exported as a partial snapshot.
        val incomplete = BackupEngine.collectExtensionBundle(files, complete = false)
        assertFalse(incomplete.included)
        assertTrue(incomplete.files.isEmpty())
        assertTrue(incomplete.warning?.contains("not included") == true)
    }

    @Test
    fun decodeRejectsInvalidBase64AndDuplicatePathsAllOrNothing() {
        val badBase64 = ExportedExtensionBundle(
            files = mapOf("cairn_plugins_v2/registry.json" to "%%%not-base64%%%"),
            included = true
        )
        assertTrue(runCatching { BackupEngine.decodeExtensionBundle(badBase64) }.isFailure)

        val duplicates = ExportedExtensionBundle(
            files = mapOf(
                "cairn_plugins_v2/registry.json" to java.util.Base64.getEncoder().encodeToString("{}".toByteArray()),
                "/cairn_plugins_v2/registry.json" to java.util.Base64.getEncoder().encodeToString("{}".toByteArray())
            ),
            included = true
        )
        assertTrue(runCatching { BackupEngine.decodeExtensionBundle(duplicates) }.isFailure)
    }

    @Test
    fun crossSpaceEdgeStoreFileIsIncludedInBackupBundleAndRoundTrips() {
        val files = mapOf(
            "cairn_cross_space_edges/edges.json" to
                "{\"version\":1,\"edges\":[{\"edgeId\":\"xse_task_a_dev_module_m1\",\"sourceKind\":\"task\",\"sourceId\":\"a\",\"targetKind\":\"dev_module\",\"targetId\":\"m1\",\"createdAtEpochMs\":1,\"note\":\"\"}]}"
                    .toByteArray()
        )
        val bundle = BackupEngine.collectExtensionBundle(files)
        assertTrue(bundle.included)
        val decoded = BackupEngine.decodeExtensionBundle(bundle)
        assertEquals(
            files.getValue("cairn_cross_space_edges/edges.json").toString(Charsets.UTF_8),
            decoded.getValue("cairn_cross_space_edges/edges.json").toString(Charsets.UTF_8)
        )
    }

    @Test
    fun exportPayloadCarriesExtensionBundleAndDecodeRejectsTraversal() {
        val state = AppState()
        val bundle = ExportedExtensionBundle(
            files = mapOf(
                "../evil.txt" to java.util.Base64.getEncoder().encodeToString("x".toByteArray()),
                "cairn_extensions_v3/registry.json" to java.util.Base64.getEncoder().encodeToString("{}".toByteArray())
            ),
            included = true
        )
        val payload = BackupEngine.createExportPayload(state, nowMs = 1_000L, extensions = bundle)
        assertEquals(bundle, payload.extensions)

        // All-or-nothing: a traversal entry rejects the whole bundle instead
        // of silently restoring a subset.
        assertTrue(runCatching { BackupEngine.decodeExtensionBundle(payload.extensions) }.isFailure)
    }
}
