package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.ExtensionDependency
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceRuntimeState
import com.selfcarehero.nativeapp.plugins.WorkspaceCollectionSchema
import com.selfcarehero.nativeapp.plugins.WorkspaceRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * EXT-T5 (campaign amendment): v3 store lifecycle — staged activation,
 * dependency/conflict enforcement, monotonic versions, multi-generation
 * rollback, quarantine parity, orphan handling, state quotas.
 */
class ExtensionPlatformV3StoreTest {

    private fun tempStore(): ExtensionPlatformV3Store =
        ExtensionPlatformV3Store(Files.createTempDirectory("cairn_ext_v3_").toFile())

    private fun pkg(
        id: String = "org.cairn.demo",
        name: String = "Demo",
        versionCode: Int = 1,
        version: String = "1.0.0",
        dependencies: List<ExtensionDependency> = emptyList(),
        conflictsWith: List<String> = emptyList()
    ) = ExtensionPackageV3(
        pluginId = id,
        name = name,
        description = "Store test package",
        version = version,
        versionCode = versionCode,
        requestedCapabilities = listOf("cairn.storage"),
        dependencies = dependencies,
        conflictsWith = conflictsWith
    )

    private val caps = listOf("cairn.storage")

    @Test
    fun stageDoesNotActivateUntilActivateStaged() {
        val store = tempStore()
        val staged = store.stage(pkg(), caps, nowMs = 1000L)
        assertTrue(staged.isSuccess)
        assertEquals(ExtensionPlatformV3Store.STATE_STAGED, staged.getOrThrow().lifecycleState)
        assertNull("no active package before activation", store.loadPackage("org.cairn.demo"))
        assertNotNull(store.loadStagedPackage("org.cairn.demo"))

        val active = store.activateStaged("org.cairn.demo", nowMs = 2000L)
        assertTrue(active.isSuccess)
        assertEquals(ExtensionPlatformV3Store.STATE_ENABLED, active.getOrThrow().lifecycleState)
        assertTrue(active.getOrThrow().enabled)
        assertNotNull(store.loadPackage("org.cairn.demo"))
        assertNull(store.loadStagedPackage("org.cairn.demo"))
    }

    @Test
    fun downgradeBlockedAtStageEqualAndUpgradeAllowed() {
        val store = tempStore()
        assertTrue(store.installOrUpdate(pkg(versionCode = 2, version = "2.0.0"), caps, nowMs = 1000L).isSuccess)

        val down = store.stage(pkg(versionCode = 1, version = "1.0.0"), caps, nowMs = 2000L)
        assertTrue(down.isFailure)
        assertTrue(down.exceptionOrNull()?.message?.contains("VERSION_DOWNGRADE_BLOCKED") == true)

        assertTrue(store.installOrUpdate(pkg(versionCode = 2, version = "2.0.0"), caps, nowMs = 3000L).isSuccess)
        assertTrue(store.installOrUpdate(pkg(versionCode = 3, version = "3.0.0"), caps, nowMs = 4000L).isSuccess)
        assertEquals(3, store.loadInstalled("org.cairn.demo")?.versionCode)
    }

    @Test
    fun missingDependencyBlocksActivationUntilInstalled() {
        val store = tempStore()
        val main = pkg(dependencies = listOf(ExtensionDependency("org.cairn.lib", ">=1.0.0 <2.0.0")))
        assertTrue(store.stage(main, caps, nowMs = 1000L).isSuccess)

        val blocked = store.activateStaged("org.cairn.demo", nowMs = 2000L)
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()?.message?.contains("MISSING_DEPENDENCY") == true)

        assertTrue(store.installOrUpdate(pkg(id = "org.cairn.lib", name = "Lib", version = "1.4.0"), caps, nowMs = 3000L).isSuccess)
        val ok = store.activateStaged("org.cairn.demo", nowMs = 4000L)
        assertTrue("activation after dep install must succeed: ${ok.exceptionOrNull()}", ok.isSuccess)
    }

    @Test
    fun dependencyVersionMismatchAndConflictsBlockActivation() {
        val store = tempStore()
        assertTrue(store.installOrUpdate(pkg(id = "org.cairn.lib", name = "Lib", version = "2.5.0"), caps, nowMs = 1000L).isSuccess)
        assertTrue(store.installOrUpdate(pkg(id = "org.cairn.rival", name = "Rival"), caps, nowMs = 1100L).isSuccess)

        val mismatch = pkg(dependencies = listOf(ExtensionDependency("org.cairn.lib", ">=1.0.0 <2.0.0")))
        assertTrue(store.stage(mismatch, caps, nowMs = 2000L).isSuccess)
        val blocked = store.activateStaged("org.cairn.demo", nowMs = 2100L)
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()?.message?.contains("DEPENDENCY_VERSION_MISMATCH") == true)

        val conflicted = pkg(conflictsWith = listOf("org.cairn.rival"))
        assertTrue(store.stage(conflicted, caps, nowMs = 3000L).isSuccess)
        val blocked2 = store.activateStaged("org.cairn.demo", nowMs = 3100L)
        assertTrue(blocked2.isFailure)
        assertTrue(blocked2.exceptionOrNull()?.message?.contains("CONFLICT") == true)
    }

    @Test
    fun rollbackRestoresPreviousGenerationsDescending() {
        val store = tempStore()
        assertTrue(store.installOrUpdate(pkg(versionCode = 1, version = "1.0.0", name = "Demo One"), caps, nowMs = 1000L).isSuccess)
        assertTrue(store.installOrUpdate(pkg(versionCode = 2, version = "2.0.0", name = "Demo Two"), caps, nowMs = 2000L).isSuccess)
        assertTrue(store.installOrUpdate(pkg(versionCode = 3, version = "3.0.0", name = "Demo Three"), caps, nowMs = 3000L).isSuccess)
        assertEquals(3, store.loadInstalled("org.cairn.demo")?.versionCode)

        val back1 = store.rollbackToPrevious("org.cairn.demo", nowMs = 4000L)
        assertTrue(back1.isSuccess)
        assertEquals(2, back1.getOrThrow().versionCode)
        assertEquals(ExtensionPlatformV3Store.STATE_DISABLED, back1.getOrThrow().lifecycleState)
        assertFalse(back1.getOrThrow().enabled)

        val back2 = store.rollbackToPrevious("org.cairn.demo", nowMs = 5000L)
        assertTrue(back2.isSuccess)
        assertEquals(1, back2.getOrThrow().versionCode)

        val back3 = store.rollbackToPrevious("org.cairn.demo", nowMs = 6000L)
        assertTrue(back3.isFailure)
    }

    @Test
    fun quarantineAfterThresholdFailuresAndRecovery() {
        val store = tempStore()
        assertTrue(store.installOrUpdate(pkg(), caps, nowMs = 1000L).isSuccess)

        store.recordExecutionFailure("org.cairn.demo", "boom-1", nowMs = 2000L)
        store.recordExecutionFailure("org.cairn.demo", "boom-2", nowMs = 3000L)
        val after2 = store.loadInstalled("org.cairn.demo")!!
        assertEquals(2, after2.failureCount)
        assertTrue(after2.enabled)

        store.recordExecutionFailure("org.cairn.demo", "boom-3", nowMs = 4000L)
        val after3 = store.loadInstalled("org.cairn.demo")!!
        assertEquals(ExtensionPlatformV3Store.STATE_QUARANTINED, after3.lifecycleState)
        assertFalse(after3.enabled)
        assertEquals("boom-3", after3.lastError)

        assertTrue(store.setEnabled("org.cairn.demo", true, nowMs = 5000L).isFailure)

        val recovered = store.recoverQuarantined("org.cairn.demo", nowMs = 6000L)
        assertTrue(recovered.isSuccess)
        assertEquals(ExtensionPlatformV3Store.STATE_DISABLED, recovered.getOrThrow().lifecycleState)
        assertEquals(0, recovered.getOrThrow().failureCount)
    }

    @Test
    fun uninstallKeepDataLeavesOrphanThatCanBeDeleted() {
        val store = tempStore()
        assertTrue(store.installOrUpdate(pkg(), caps, nowMs = 1000L).isSuccess)
        store.saveRuntimeState(
            PluginWorkspaceRuntimeState(
                pluginId = "org.cairn.demo",
                variables = mapOf("k" to "v"),
                updatedAtEpochMs = 1500L
            )
        )
        assertTrue(store.uninstall("org.cairn.demo", keepData = true))
        assertNull(store.loadInstalled("org.cairn.demo"))
        assertNull(store.loadPackage("org.cairn.demo"))

        val orphans = store.listOrphanedData()
        assertEquals(1, orphans.size)
        assertEquals("org.cairn.demo", orphans[0].pluginId)
        assertEquals(1, orphans[0].variableCount)

        assertTrue(store.deleteOrphanedData("org.cairn.demo"))
        assertTrue(store.listOrphanedData().isEmpty())
        assertFalse(store.deleteOrphanedData("org.cairn.demo"))
    }

    @Test
    fun relinkCopiesOnlyAlignedCollectionsAndExportsOrphanJson() {
        val store = tempStore()
        val target = pkg(id = "org.cairn.target").copy(
            collections = listOf(WorkspaceCollectionSchema(id = "known", name = "Known"))
        )
        assertTrue(store.installOrUpdate(target, caps, nowMs = 1000L).isSuccess)
        val orphanId = "org.cairn.orphan"
        store.saveRuntimeState(
            PluginWorkspaceRuntimeState(
                pluginId = orphanId,
                recordsByCollection = mapOf(
                    "known" to listOf(WorkspaceRecord(id = "1", collectionId = "known")),
                    "removed" to listOf(WorkspaceRecord(id = "2", collectionId = "removed"))
                ),
                variables = mapOf("k" to "v"),
                updatedAtEpochMs = 2L
            )
        )

        val exported = store.exportOrphanedDataJson(orphanId).getOrThrow()
        assertTrue(exported.contains("removed"))
        val relinked = store.relinkOrphanedData(orphanId, target.pluginId, nowMs = 2000L).getOrThrow()
        assertEquals(setOf("known"), relinked.recordsByCollection.keys)
        assertEquals("1", relinked.recordsByCollection["known"]?.single()?.id)
        assertEquals("v", relinked.variables["k"])
        assertTrue("source orphan must remain recoverable", store.loadRuntimeState(orphanId).recordsByCollection.containsKey("removed"))
        assertTrue(store.exportOrphanedDataJson(orphanId).getOrThrow().contains("removed"))

        val secondOrphan = "org.cairn.orphan.second"
        store.saveRuntimeState(PluginWorkspaceRuntimeState(pluginId = secondOrphan, variables = mapOf("other" to "value")))
        assertTrue("existing target data must require explicit replacement", store.relinkOrphanedData(secondOrphan, target.pluginId).isFailure)
        val replaced = store.relinkOrphanedData(secondOrphan, target.pluginId, replaceExisting = true, nowMs = 3000L).getOrThrow()
        assertEquals("value", replaced.variables["other"])
        assertFalse(replaced.variables.containsKey("k"))
    }

    @Test
    fun stageAndActivateRunsValidatedStagedLifecycle() {
        val store = tempStore()
        val result = store.stageAndActivate(pkg(), caps, nowMs = 1000L)
        assertTrue("stage and activate failed: ${result.exceptionOrNull()}", result.isSuccess)
        assertEquals(ExtensionPlatformV3Store.STATE_ENABLED, result.getOrThrow().lifecycleState)
        assertTrue(store.loadPackage("org.cairn.demo") != null)
        assertNull(store.loadStagedPackage("org.cairn.demo"))
    }

    @Test
    fun oversizedRuntimeStateIsRejected() {
        val store = tempStore()
        assertTrue(store.installOrUpdate(pkg(), caps, nowMs = 1000L).isSuccess)
        val huge = "x".repeat(ExtensionPlatformV3Store.MAX_STATE_BYTES + 16)
        var threw = false
        try {
            store.saveRuntimeState(PluginWorkspaceRuntimeState(pluginId = "org.cairn.demo", variables = mapOf("big" to huge)))
        } catch (e: IllegalStateException) {
            threw = e.message?.contains("STATE_QUOTA_EXCEEDED") == true
        }
        assertTrue("oversized state must be rejected with STATE_QUOTA_EXCEEDED", threw)
    }
}
