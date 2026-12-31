package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Importers
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.plugins.PluginWorkspacePermissionBroker
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Validator
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioDraftStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * EXT-T12 (campaign amendment): adversarial, migration & performance-gate
 * slice (pure JVM). No production behavior changes; these tests pin the
 * existing hostile-input rejection, permission matrix, v2->v3 migration,
 * downgrade blocking, hostile draft handling, and the 10-active-extension
 * structural profile. Device-profile timing budgets (startup/frame/memory/DB)
 * are recorded as remaining gaps (see TEST_GAPS.md) because they cannot be
 * asserted deterministically on a JVM.
 */
class ExtT12AdversarialMigrationPerfTest {

    private fun tempDir(): File = Files.createTempDirectory("cairn_ext_t12_").toFile()

    @Test
    fun malformedJsonIsRejectedByV2AndV3ImportParsers() {
        val v2Store = PluginWorkspaceV2Store(tempDir())
        val v2Result = v2Store.parseAndValidateImportJson("{ not json")
        assertTrue(v2Result.isFailure)
        val v3Result = ExtensionPlatformV3Validator.parseAndValidateImportJson("{ not json")
        assertTrue(v3Result.isFailure)
    }

    @Test
    fun permissionGrantMatrixAndRevoke() {
        // Deny by default.
        val denied = PluginWorkspacePermissionBroker.isAuthorized(
            grantedCapabilities = emptySet(),
            requiredCapability = "cairn.storage"
        )
        assertFalse(denied.first)
        // Hard-denied capabilities are always blocked.
        val hardDenied = PluginWorkspacePermissionBroker.isAuthorized(
            grantedCapabilities = setOf("host.password"),
            requiredCapability = "host.password"
        )
        assertFalse(hardDenied.first)
        // Grant authorizes.
        val allowed = PluginWorkspacePermissionBroker.isAuthorized(
            grantedCapabilities = setOf("cairn.storage"),
            requiredCapability = "cairn.storage"
        )
        assertTrue(allowed.first)
        // Revoke: a capability removed from the package's requested list no
        // longer authorizes even if a stale grant set is passed.
        val pkg = PluginWorkspaceV2Package(
            pluginId = "org.cairn.revoke",
            name = "Revoke",
            requestedCapabilities = listOf("plugin.storage")
        )
        val beforeRevoke = PluginWorkspacePermissionBroker.isAuthorized(
            pkg = pkg,
            grantedCapabilities = setOf("plugin.storage"),
            requiredCapability = "plugin.storage"
        )
        assertTrue(beforeRevoke)
        val revokedPkg = pkg.copy(requestedCapabilities = emptyList())
        val afterRevoke = PluginWorkspacePermissionBroker.isAuthorized(
            pkg = revokedPkg,
            grantedCapabilities = setOf("plugin.storage"),
            requiredCapability = "plugin.storage"
        )
        assertFalse(afterRevoke)
    }

    @Test
    fun v3StoreRejectsInvalidPackageAndDowngrade() {
        val store = ExtensionPlatformV3Store(tempDir())
        val bad = ExtensionPackageV3(
            pluginId = "Bad Id!",
            name = "Bad",
            requestedCapabilities = listOf("cairn.storage")
        )
        assertTrue(store.stageAndActivate(bad, listOf("cairn.storage")).isFailure)
        val good = ExtensionPackageV3(
            pluginId = "org.cairn.t12",
            name = "T12",
            description = "EXT-T12 fixture",
            versionCode = 10,
            requestedCapabilities = listOf("cairn.storage")
        )
        val installed = store.stageAndActivate(good, listOf("cairn.storage"))
        assertTrue(installed.isSuccess)
        val newer = good.copy(version = "2.0.0", versionCode = 20)
        assertTrue(store.stageAndActivate(newer, listOf("cairn.storage")).isSuccess)
        val older = good.copy(version = "0.5.0", versionCode = 5)
        val downgrade = store.stageAndActivate(older, listOf("cairn.storage"))
        assertTrue(downgrade.isFailure)
        assertTrue(
            downgrade.exceptionOrNull()?.message?.contains("VERSION_DOWNGRADE_BLOCKED") == true
        )
    }

    @Test
    fun v2ToV3MigrationRoundTrip() {
        val v2 = PluginWorkspaceV2Templates.connectedStudyWorkspace()
        assertTrue(PluginWorkspaceV2Validator.validate(v2).valid)
        val converted = ExtensionPlatformV3Importers.convertV2(v2)
        val report = ExtensionPlatformV3Validator.validate(converted.extensionPackage)
        assertTrue(report.valid)
        assertEquals(v2.pluginId, converted.extensionPackage.pluginId)
    }

    @Test
    fun hostileDraftJSONIsRejected() {
        val dir = tempDir()
        val store = StudioDraftStore(dir)
        val project = StudioBlueprintEngine.templates().first().project
        val saveResult = store.save(project)
        assertTrue(saveResult.isSuccess)
        val summary = saveResult.getOrThrow()
        val draftFile = File(File(dir, "cairn_extensions_v3/drafts"), summary.id + ".json")
        draftFile.writeText("not json at all")
        assertNull(store.load(summary.id))
        assertTrue(store.list().isEmpty())
    }

    @Test
    fun tenExtensionsStageAndLoad() {
        val store = ExtensionPlatformV3Store(tempDir())
        val pkgs = (1..10).map { i ->
            ExtensionPackageV3(
                pluginId = "org.cairn.multi_$i",
                name = "Multi $i",
                description = "EXT-T12 profile entry",
                requestedCapabilities = listOf("cairn.storage")
            )
        }
        val results = pkgs.map { pkg -> store.stageAndActivate(pkg, listOf("cairn.storage")) }
        assertTrue(results.all { it.isSuccess })
        val installed = store.listInstalled()
        assertEquals(10, installed.size)
        pkgs.forEach { pkg ->
            val loaded = store.loadPackage(pkg.pluginId)
            assertNotNull(loaded)
            assertTrue(loaded!!.workflows.isEmpty())
        }
    }
}
