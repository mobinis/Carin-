package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Importers
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.plugins.PluginCollectionDef
import com.selfcarehero.nativeapp.plugins.PluginDocument
import com.selfcarehero.nativeapp.plugins.PluginFieldDef
import com.selfcarehero.nativeapp.plugins.PluginManifest
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginScreenRouteDef
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipInputStream

/**
 * EXT-T6 (campaign amendment): V1/S2/V2 -> v3 conversion. Conversions are
 * explicit: unrepresentable constructs become warnings, never silent drops,
 * and converted output must pass the v3 validator.
 */
class ExtensionPlatformV3ImportersTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    private fun syntheticV1(): Pair<PluginManifest, PluginDocument> {
        val manifest = PluginManifest(
            pluginId = "org.cairn.mood-log",
            displayName = "Mood Log",
            description = "Daily mood check-in",
            version = "1.2.0",
            versionCode = 3,
            targetSlots = listOf("approved.plugin.detail", "home.card", "growth.hub"),
            requestedCapabilities = listOf("plugin.metadata", "plugin.storage", "plugin.localComputation")
        )
        val document = PluginDocument(
            routes = listOf(PluginScreenRouteDef(routeId = "main", title = "Mood Log", description = "Today")),
            collections = listOf(
                PluginCollectionDef(collectionId = "moods", title = "Moods", searchableFields = listOf("note"))
            ),
            variables = listOf(
                PluginVariableDef(key = "streak", label = "Streak", type = "number", defaultValue = "0")
            ),
            nodes = listOf(
                PluginNodeDef(
                    nodeId = "n_card", type = "card", title = "How are you?",
                    body = "Pick a word for today.", orderIndex = 0
                ),
                PluginNodeDef(
                    nodeId = "n_form", type = "form", title = "Log mood",
                    recordCollection = "moods", orderIndex = 1,
                    fields = listOf(
                        PluginFieldDef(fieldId = "mood", label = "Mood", targetVariable = "note", valueType = "enum", enumOptions = listOf("calm", "low", "bright")),
                        PluginFieldDef(fieldId = "note", label = "Note", targetVariable = "note", valueType = "text")
                    )
                ),
                PluginNodeDef(
                    nodeId = "n_list", type = "record_list", title = "Recent moods",
                    recordCollection = "moods", orderIndex = 2
                ),
                PluginNodeDef(
                    nodeId = "n_timer", type = "timer_countdown", title = "Breathe",
                    timerMinutes = 3, orderIndex = 3
                ),
                PluginNodeDef(
                    nodeId = "n_write", type = "state_write", title = "Save",
                    recordCollection = "moods", orderIndex = 4
                )
            )
        )
        return manifest to document
    }

    @Test
    fun v1ConversionMapsScreensBlocksCollectionsAndCapabilities() {
        val (manifest, document) = syntheticV1()
        val result = ExtensionPlatformV3Importers.convertV1(manifest, document)
        val pkg = result.extensionPackage

        assertEquals(3, pkg.formatVersion)
        assertEquals("org.cairn.mood-log", pkg.pluginId)
        assertEquals(3, pkg.versionCode)
        assertTrue(pkg.requestedCapabilities.contains("cairn.storage"))
        assertTrue(pkg.requestedCapabilities.contains("cairn.local_computation"))
        assertTrue(pkg.placements.contains("today_card"))
        assertTrue(pkg.placements.contains("dedicated_screen"))
        // growth.hub has no v3 placement yet -> warned, omitted.
        assertTrue(result.warnings.any { it.contains("growth.hub") })

        assertEquals(1, pkg.screens.size)
        val blockTypes = pkg.screens.first().blocks.map { it.type }
        assertTrue(blockTypes.contains("card"))
        assertTrue(blockTypes.contains("form"))
        assertTrue(blockTypes.contains("record_list"))
        assertTrue(blockTypes.contains("timer"))
        assertFalse(blockTypes.contains("state_write"))
        assertTrue(result.warnings.any { it.contains("state_write") || it.contains("not converted") })

        val moods = pkg.collections.firstOrNull { it.id == "moods" }
        assertEquals(listOf("mood", "note"), moods?.fields?.map { it.key })
        assertEquals("choice", moods?.fields?.first { it.key == "mood" }?.type)

        val report = ExtensionPlatformV3Validator.validate(pkg)
        assertTrue("converted package must validate: ${report.issues}", report.valid)
    }

    @Test
    fun v2TemplateConvertsCleanly() {
        val v2 = PluginWorkspaceV2Templates.connectedStudyWorkspace()
        val result = ExtensionPlatformV3Importers.convertV2(v2)
        val pkg = result.extensionPackage
        assertEquals(3, pkg.formatVersion)
        assertEquals(v2.pluginId, pkg.pluginId)
        assertEquals(v2.screens.map { it.id }, pkg.screens.map { it.id })
        assertEquals(v2.collections.map { it.id }, pkg.collections.map { it.id })
        assertTrue(pkg.requestedCapabilities.contains("cairn.storage"))

        val report = ExtensionPlatformV3Validator.validate(pkg)
        assertTrue("converted V2 template must validate: ${report.issues}", report.valid)
    }

    @Test
    fun everyBundledSampleConvertsAndValidates() {
        val dir = File(resolveNativeAppDir(), "src/main/assets/sample_plugins")
        val files = dir.listFiles { f -> f.name.endsWith(".bloomplugin") }
        assertTrue("bundled sample directory must exist", files != null)
        assertTrue("at least one bundled sample must exist", files != null && files.isNotEmpty())
        files.orEmpty().forEach { zipFile ->
            val entries = readZipEntries(zipFile)
            val result = ExtensionPlatformV3Importers.convertEntriesToV3(entries)
            assertTrue("sample ${zipFile.name} must convert: ${result.exceptionOrNull()}", result.isSuccess)
            val pkg = result.getOrThrow().extensionPackage
            assertEquals(3, pkg.formatVersion)
            assertTrue("sample ${zipFile.name} must produce screens", pkg.screens.isNotEmpty())
            val report = ExtensionPlatformV3Validator.validate(pkg)
            assertTrue("converted sample ${zipFile.name} must validate: ${report.issues}", report.valid)
        }
    }

    private fun readZipEntries(zipFile: File): Map<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        zipFile.inputStream().use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) entries[entry.name] = zip.readBytes()
                    entry = zip.nextEntry
                }
            }
        }
        return entries
    }

    @Test
    fun invalidEntriesFailConversionWithHostValidationMessage() {
        val result = ExtensionPlatformV3Importers.convertEntriesToV3(
            mapOf("document.json" to "{}".toByteArray())
        )
        assertTrue(result.isFailure)
    }
}
