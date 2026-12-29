package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Validator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * EXT-T2 (campaign amendment): V2 packages must declare a supported
 * formatVersion, and updates must be monotonic in versionCode (downgrades
 * only via the explicit rollback flow).
 */
class PluginWorkspaceV2HardeningTest {

    private fun tempFilesDir(): File =
        Files.createTempDirectory("cairn_plugin_v2_hardening_").toFile()

    @Test
    fun validatorRejectsUnsupportedFormatVersions() {
        val base = PluginWorkspaceV2Templates.connectedStudyWorkspace()
        assertTrue("format 2 must validate: ${PluginWorkspaceV2Validator.validate(base).issues}",
            PluginWorkspaceV2Validator.validate(base).valid)

        val v1 = PluginWorkspaceV2Validator.validate(base.copy(formatVersion = 1))
        assertFalse(v1.valid)
        assertTrue(v1.issues.any { it.location == "Format" })

        val v3 = PluginWorkspaceV2Validator.validate(base.copy(formatVersion = 3))
        assertFalse(v3.valid)
        assertTrue(v3.issues.any { it.location == "Format" })

        val v0 = PluginWorkspaceV2Validator.validate(base.copy(formatVersion = 0))
        assertFalse(v0.valid)
    }

    @Test
    fun installRejectsVersionCodeDowngradeAndAllowsEqualReinstall() {
        val store = PluginWorkspaceV2Store(tempFilesDir())
        val v2pkg = PluginWorkspaceV2Templates.connectedStudyWorkspace().copy(versionCode = 2)

        val first = store.installOrUpdate(v2pkg, approvedCapabilities = v2pkg.requestedCapabilities)
        assertTrue("initial install must succeed: ${first.exceptionOrNull()}", first.isSuccess)

        val downgrade = store.installOrUpdate(
            v2pkg.copy(versionCode = 1),
            approvedCapabilities = v2pkg.requestedCapabilities
        )
        assertTrue("downgrade must fail", downgrade.isFailure)
        assertTrue(
            "downgrade failure must name VERSION_DOWNGRADE_BLOCKED: ${downgrade.exceptionOrNull()}",
            downgrade.exceptionOrNull()?.message?.contains("VERSION_DOWNGRADE_BLOCKED") == true
        )

        val equal = store.installOrUpdate(v2pkg, approvedCapabilities = v2pkg.requestedCapabilities)
        assertTrue("equal-version reinstall must succeed: ${equal.exceptionOrNull()}", equal.isSuccess)

        val upgrade = store.installOrUpdate(
            v2pkg.copy(versionCode = 3),
            approvedCapabilities = v2pkg.requestedCapabilities
        )
        assertTrue("upgrade must succeed: ${upgrade.exceptionOrNull()}", upgrade.isSuccess)
    }
}
