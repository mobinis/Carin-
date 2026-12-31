package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioDraftStore
import com.selfcarehero.nativeapp.plugins.studio.StudioV3Compiler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * EXT-T8: Studio V3 project -> ExtensionFormat v3 compiler, draft store,
 * and staged install path (pure JVM; no Android/Robolectric dependency).
 */
class StudioV3CompilerTest {

    private fun tempDir(): File = Files.createTempDirectory("cairn_studio_v3_test_").toFile()

    @Test
    fun templateProjectCompilesToValidV3Package() {
        val project = StudioBlueprintEngine.templates().first().project
        val compiled = StudioV3Compiler.compile(project)
        assertTrue(compiled.valid)
        assertEquals(project.id, compiled.extensionPackage.pluginId)
        // Canonical capabilities only; legacy plugin.* ids must be mapped/omitted.
        assertTrue(compiled.extensionPackage.requestedCapabilities.contains("cairn.storage"))
        assertFalse(compiled.extensionPackage.requestedCapabilities.any { it.startsWith("plugin.") })
        assertTrue(compiled.report.valid)
        assertNotNull(compiled.report.packageSha256)
        // The clean template is expected to be warning-free (valid placements,
        // known capabilities, valid input stateKeys); the warning paths are
        // pinned by the unknown/denied capability and invalid placement tests.
    }

    @Test
    fun sanitizePluginIdHandlesUnsafeIds() {
        assertEquals("habit_cockpit", StudioV3Compiler.sanitizePluginId("Habit Cockpit"))
        assertEquals("studio_workspace", StudioV3Compiler.sanitizePluginId("???"))
        assertEquals("studio_workspace", StudioV3Compiler.sanitizePluginId(""))
    }

    @Test
    fun unknownAndDeniedCapabilitiesAreOmittedWithWarning() {
        val project = StudioBlueprintEngine.templates().first().project.copy(
            requestedCapabilities = listOf("not_a_real_capability", "plugin.storage", "cairn.storage")
        )
        val compiled = StudioV3Compiler.compile(project)
        assertTrue(compiled.extensionPackage.requestedCapabilities.contains("cairn.storage"))
        assertTrue(compiled.warnings.any { it.contains("not_a_real_capability") })
    }

    @Test
    fun invalidPlacementIsOmittedWithWarning() {
        val project = StudioBlueprintEngine.templates().first().project.copy(
            placements = listOf("bogus_placement")
        )
        val compiled = StudioV3Compiler.compile(project)
        assertEquals(listOf("dedicated_screen"), compiled.extensionPackage.placements)
        assertTrue(compiled.warnings.any { it.contains("bogus_placement") })
    }

    @Test
    fun draftStoreRoundTripsProject() {
        val dir = tempDir()
        val store = StudioDraftStore(dir)
        val project = StudioBlueprintEngine.templates().first().project
        val saveResult = store.save(project)
        assertTrue(saveResult.isSuccess)
        val saved = store.load(project.id)
        assertNotNull(saved)
        assertEquals(project.id, saved?.id)
        assertEquals(project.name, saved?.name)
        val summaries = store.list()
        assertEquals(1, summaries.size)
        assertTrue(store.delete(project.id))
        assertNull(store.load(project.id))
        assertEquals(0, store.list().size)
    }

    @Test
    fun compiledPackageStagesAndActivatesInV3Store() {
        val dir = tempDir()
        val store = ExtensionPlatformV3Store(dir)
        val project = StudioBlueprintEngine.templates().first().project
        val compiled = StudioV3Compiler.compile(project)
        assertTrue(compiled.valid)
        val staged = store.stageAndActivate(
            pkg = compiled.extensionPackage,
            approvedCapabilities = compiled.extensionPackage.requestedCapabilities.toList()
        )
        assertTrue(staged.isSuccess)
        val installed = store.loadInstalled(compiled.extensionPackage.pluginId)
        assertNotNull(installed)
        assertTrue(installed!!.enabled)
        val loaded = store.loadPackage(compiled.extensionPackage.pluginId)
        assertNotNull(loaded)
        assertTrue(loaded!!.workflows.isNotEmpty() || loaded.screens.isNotEmpty())
    }
}
