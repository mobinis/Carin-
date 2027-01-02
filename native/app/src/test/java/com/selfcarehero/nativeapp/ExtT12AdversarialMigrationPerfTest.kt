package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.ExportedExtensionBundle
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleMilestone
import com.selfcarehero.nativeapp.plugins.DevelopmentModulePrerequisite
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSkill
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSpec
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSubdomain
import com.selfcarehero.nativeapp.plugins.ExtensionDependency
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Importers
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.plugins.PluginArchiveValidator
import com.selfcarehero.nativeapp.plugins.PluginDocument
import com.selfcarehero.nativeapp.plugins.PluginManifest
import com.selfcarehero.nativeapp.plugins.PluginScreenRouteDef
import com.selfcarehero.nativeapp.plugins.PluginSlotBudgets
import com.selfcarehero.nativeapp.plugins.PluginStorageSpec
import com.selfcarehero.nativeapp.plugins.PluginWorkspacePermissionBroker
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceRuntimeState
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Validator
import com.selfcarehero.nativeapp.plugins.WorkspaceCollectionSchema
import com.selfcarehero.nativeapp.plugins.WorkspaceScreenDef
import com.selfcarehero.nativeapp.plugins.WorkspaceVariableDef
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowDef
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowStep
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioDraftStore
import com.selfcarehero.nativeapp.plugins.studio.StudioV3Compiler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.util.Base64
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * EXT-T12 (campaign amendment): adversarial, migration & performance-gate
 * slice (pure JVM). No production behavior changes; these tests pin the
 * existing hostile-input rejection (ZIP archives, entry maps, manifests,
 * drafts, development-module content), grant/deny/revoke matrix, kill-loop
 * crash isolation (quarantine + recovery + rollback), v1/v2 -> v3 migration
 * and backup/restore bundle handling, state quotas, and 10-active-extension
 * JVM timing budgets. These JVM timing assertions are deliberately generous
 * regression guards; on-device startup/frame/render/memory/DB profiles still
 * need instrumentation measurement and are recorded honestly in TEST_GAPS.md.
 */
class ExtT12AdversarialMigrationPerfTest {

    private fun tempDir(): File = Files.createTempDirectory("cairn_ext_t12_").toFile()

    private fun zipBytes(entries: List<Pair<String, ByteArray>>): ByteArray =
        ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                entries.forEach { (name, data) ->
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(data)
                    zos.closeEntry()
                }
            }
            baos.toByteArray()
        }

    /** Raw STORED ZIP writer so hostile central-directory attributes can be crafted deterministically. */
    private fun craftRawZip(entries: List<Triple<String, ByteArray, Int>>): ByteArray {
        val out = ByteArrayOutputStream()
        val cd = ByteArrayOutputStream()
        for ((name, data, unixMode) in entries) {
            val offset = out.size()
            val crc = CRC32().apply { update(data) }.value
            val nameBytes = name.toByteArray(Charsets.UTF_8)
            val lfh = ByteBuffer.allocate(30 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            lfh.putInt(0x04034B50)
            lfh.putShort(20)
            lfh.putShort(0)
            lfh.putShort(0)
            lfh.putShort(0)
            lfh.putShort(0)
            lfh.putInt(crc.toInt())
            lfh.putInt(data.size)
            lfh.putInt(data.size)
            lfh.putShort(nameBytes.size.toShort())
            lfh.putShort(0)
            lfh.put(nameBytes)
            out.write(lfh.array())
            out.write(data)

            val cdh = ByteBuffer.allocate(46 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            cdh.putInt(0x02014B50)
            cdh.putShort(((3 shl 8) or 20).toShort())
            cdh.putShort(20)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putInt(crc.toInt())
            cdh.putInt(data.size)
            cdh.putInt(data.size)
            cdh.putShort(nameBytes.size.toShort())
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putInt(unixMode shl 16)
            cdh.putInt(offset)
            cdh.put(nameBytes)
            cd.write(cdh.array())
        }
        val cdOffset = out.size()
        val cdBytes = cd.toByteArray()
        out.write(cdBytes)
        val eocd = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN)
        eocd.putInt(0x06054B50)
        eocd.putShort(0)
        eocd.putShort(0)
        eocd.putShort(entries.size.toShort())
        eocd.putShort(entries.size.toShort())
        eocd.putInt(cdBytes.size)
        eocd.putInt(cdOffset)
        eocd.putShort(0)
        out.write(eocd.array())
        return out.toByteArray()
    }

    private fun baseDevModule(): ExtensionPackageV3 = ExtensionPackageV3(
        kind = "development_module",
        pluginId = "devmod_t12_module",
        name = "T12 Module",
        requestedCapabilities = listOf("cairn.storage", "cairn.evidence.emit"),
        screens = listOf(WorkspaceScreenDef(id = "screen_main", title = "Main")),
        developmentModule = DevelopmentModuleSpec(
            name = "T12 Module",
            iconName = "layers",
            accentCategory = "primary",
            landingScreenId = "screen_main"
        )
    )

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
        val denied = PluginWorkspacePermissionBroker.isAuthorized(emptySet(), "cairn.storage")
        assertFalse(denied.first)
        // Hard-denied capabilities are always blocked.
        val hardDenied = PluginWorkspacePermissionBroker.isAuthorized(setOf("host.password"), "host.password")
        assertFalse(hardDenied.first)
        // Grant authorizes.
        val allowed = PluginWorkspacePermissionBroker.isAuthorized(setOf("cairn.storage"), "cairn.storage")
        assertTrue(allowed.first)
        // Revoke: a capability removed from the package's requested list no
        // longer authorizes even if a stale grant set is passed.
        val pkg = PluginWorkspaceV2Package(
            pluginId = "org.cairn.revoke",
            name = "Revoke",
            requestedCapabilities = listOf("plugin.storage")
        )
        val beforeRevoke = PluginWorkspacePermissionBroker.isAuthorized(pkg, setOf("plugin.storage"), "plugin.storage")
        assertTrue(beforeRevoke)
        val revokedPkg = pkg.copy(requestedCapabilities = emptyList())
        val afterRevoke = PluginWorkspacePermissionBroker.isAuthorized(revokedPkg, setOf("plugin.storage"), "plugin.storage")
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

    // --- Hostile ZIP / archive / entry-map corpus ---

    @Test
    fun hostileZipCorpusIsRejectedByArchiveValidator() {
        val valid = zipBytes(listOf("manifest.json" to "{}".toByteArray(Charsets.UTF_8)))
        assertTrue(
            "plain zip with manifest must pass transport validation",
            PluginArchiveValidator.validateZipArchive(valid).isSuccess
        )

        val malformed = byteArrayOf(1, 2, 3)
        assertTrue(PluginArchiveValidator.validateZipArchive(malformed).isFailure)

        val cases = listOf(
            "path traversal" to zipBytes(listOf("../evil.json" to "{}".toByteArray())),
            "absolute path" to zipBytes(listOf("/etc/passwd" to "x".toByteArray())),
            "hidden path" to zipBytes(listOf(".hidden/secret.json" to "{}".toByteArray())),
            "forbidden executable artifact" to zipBytes(listOf("payload.dex" to "not-dex".toByteArray())),
            "binary magic header" to zipBytes(
                listOf(
                    "manifest.json" to byteArrayOf(
                        'M'.code.toByte(), 'Z'.code.toByte(), 0x90.toByte(), 0x00
                    )
                )
            ),
            "duplicate entry" to craftRawZip(
                listOf(
                    Triple("manifest.json", "a".toByteArray(), 0),
                    Triple("manifest.json", "b".toByteArray(), 0)
                )
            ),
            "symlink attribute" to craftRawZip(
                listOf(Triple("manifest.json", "{}".toByteArray(), 0xA1FF))
            ),
            "special FIFO attribute" to craftRawZip(
                listOf(Triple("manifest.json", "{}".toByteArray(), 0x1000))
            ),
            "zip bomb compression ratio" to zipBytes(
                listOf("manifest.json" to ByteArray(200_000) { 'a'.code.toByte() })
            )
        )
        cases.forEach { (label, zip) ->
            assertTrue(
                "hostile zip ($label) must be rejected",
                PluginArchiveValidator.validateZipArchive(zip).isFailure
            )
        }
    }

    @Test
    fun hostileEntryMapsAreRejectedByConversionValidator() {
        assertTrue(ExtensionPlatformV3Importers.convertEntriesToV3(emptyMap()).isFailure)

        val cases = listOf(
            "path traversal" to mapOf("../manifest.json" to "{}".toByteArray()),
            "hidden path" to mapOf(".secret/manifest.json" to "{}".toByteArray()),
            "forbidden artifact" to mapOf(
                "manifest.json" to "{}".toByteArray(),
                "bin/evil.so" to byteArrayOf(1, 2, 3)
            ),
            "binary magic header" to mapOf(
                "manifest.json" to "{}".toByteArray(),
                "assets/blob.json" to byteArrayOf(0x00, 'a'.code.toByte(), 's'.code.toByte(), 'm'.code.toByte())
            ),
            "duplicate case-colliding path" to mapOf(
                "manifest.json" to "{}".toByteArray(),
                "Manifest.json" to "{}".toByteArray()
            )
        )
        cases.forEach { (label, entries) ->
            val result = ExtensionPlatformV3Importers.convertEntriesToV3(entries)
            assertTrue("hostile entry map ($label) must fail conversion", result.isFailure)
        }
    }

    // --- Hostile manifest / v3 validation corpus ---

    @Test
    fun hostileManifestAndStructuralCorpusIsRejected() {
        val base = ExtensionPackageV3(
            pluginId = "org.cairn.t12.base",
            name = "T12 Base",
            requestedCapabilities = listOf("cairn.storage")
        )
        assertTrue("base fixture must validate", ExtensionPlatformV3Validator.validate(base).valid)

        val oversized = base.copy(description = "a".repeat(600_000))
        val oversizedReport = ExtensionPlatformV3Validator.validate(oversized)
        assertFalse(oversizedReport.valid)
        assertTrue(oversizedReport.issues.any { it.location == "Package Size" })

        val tooManySteps = base.copy(
            workflows = listOf(
                WorkspaceWorkflowDef(
                    id = "wf_steps",
                    name = "Steps",
                    steps = (1..70).map { idx ->
                        WorkspaceWorkflowStep(
                            stepId = "s$idx",
                            type = "set_variable",
                            targetVariable = "x",
                            valueTemplate = "1"
                        )
                    }
                )
            )
        )
        assertFalse(ExtensionPlatformV3Validator.validate(tooManySteps).valid)

        val duplicateVariables = base.copy(
            variables = listOf(
                WorkspaceVariableDef(key = "dup", label = "A"),
                WorkspaceVariableDef(key = "dup", label = "B")
            )
        )
        assertFalse(ExtensionPlatformV3Validator.validate(duplicateVariables).valid)

        val tooManyCollections = base.copy(
            collections = (1..13).map { WorkspaceCollectionSchema(id = "c$it", name = "C$it") }
        )
        assertFalse(ExtensionPlatformV3Validator.validate(tooManyCollections).valid)

        val unknownBlockType = base.copy(
            screens = listOf(
                WorkspaceScreenDef(
                    id = "main",
                    title = "Main",
                    blocks = listOf(
                        com.selfcarehero.nativeapp.plugins.WorkspaceBlockDef(
                            id = "b1",
                            type = "native_webview",
                            title = "Injected"
                        )
                    )
                )
            )
        )
        assertFalse(ExtensionPlatformV3Validator.validate(unknownBlockType).valid)

        val malformedRawJson = listOf("[]", "{", "{}", """{"pluginId":5}""", "not json")
        malformedRawJson.forEach { raw ->
            assertTrue(
                "malformed v3 raw JSON '$raw' must be rejected",
                ExtensionPlatformV3Validator.parseAndValidateImportJson(raw).isFailure
            )
        }

        val duplicateKeyJson =
            """{"formatVersion":3,"formatVersion":3,"pluginId":"org.cairn.t12.dup","name":"Dup"}"""
        assertTrue(ExtensionPlatformV3Validator.parseAndValidateImportJson(duplicateKeyJson).isFailure)
    }

    // --- Permission grant / deny / revoke matrix across V2 and V3 ---

    @Test
    fun permissionMatrixDenyGrantRevokeCoversV2BrokerAndV3Store() {
        val hardDenied = listOf(
            "shell",
            "network",
            "dex",
            "host.password",
            "cairn.read.journal",
            "cairn.security.pin"
        )
        hardDenied.forEach { cap ->
            assertTrue("'$cap' must be hard denied", PluginWorkspacePermissionBroker.isHardDenied(cap))
            assertFalse(
                "'$cap' must never authorize even with a grant",
                PluginWorkspacePermissionBroker.isAuthorized(setOf(cap), cap).first
            )
        }

        // Default deny, then grant through canonical and legacy spellings.
        assertFalse(PluginWorkspacePermissionBroker.isAuthorized(setOf("cairn.storage"), "cairn.metadata").first)
        assertTrue(PluginWorkspacePermissionBroker.isAuthorized(setOf("cairn.storage"), "cairn.storage").first)
        assertTrue(PluginWorkspacePermissionBroker.isAuthorized(setOf("plugin.storage"), "cairn.storage").first)

        // V2 package request scoping: grant for a capability the package did not request is ignored.
        val v2Pkg = PluginWorkspaceV2Package(
            pluginId = "org.cairn.t12.perm",
            name = "Perm",
            requestedCapabilities = listOf("plugin.storage")
        )
        assertTrue(
            PluginWorkspacePermissionBroker.isAuthorized(v2Pkg, setOf("cairn.storage"), "cairn.storage")
        )
        assertFalse(
            PluginWorkspacePermissionBroker.isAuthorized(v2Pkg, setOf("cairn.metadata"), "cairn.metadata")
        )

        // V3 store sanitizes grants at activation: only requested, non-denied capabilities survive.
        val v3 = ExtensionPlatformV3Store(tempDir())
        val pkg = ExtensionPackageV3(
            pluginId = "org.cairn.t12.perm.v3",
            name = "Perm V3",
            requestedCapabilities = listOf("cairn.storage", "cairn.metadata")
        )
        val installed = v3.stageAndActivate(
            pkg,
            listOf(
                "cairn.storage",
                "cairn.metadata",
                "cairn.read.journal",
                "host.password",
                "shell",
                "cairn.unknown.capability"
            )
        ).getOrThrow()
        assertEquals(setOf("cairn.storage", "cairn.metadata"), installed.grantedCapabilities.toSet())
        assertEquals(2, installed.grantedCapabilities.size)

        // Revoke flow: an update that stops requesting a capability drops the stale grant.
        val updatedPkg = pkg.copy(
            version = "2.0.0",
            versionCode = 2,
            requestedCapabilities = listOf("cairn.storage")
        )
        val updated = v3.stageAndActivate(
            updatedPkg,
            listOf("cairn.storage", "cairn.metadata")
        ).getOrThrow()
        assertEquals(listOf("cairn.storage"), updated.grantedCapabilities)
    }

    // --- Kill-loop crash isolation ---

    @Test
    fun v2KillLoopIsQuarantinedIsolatedAndRecoverable() {
        val dir = tempDir()
        val store = PluginWorkspaceV2Store(dir)
        val bad = PluginWorkspaceV2Templates.blankWorkspace(pluginId = "org.cairn.t12.crash.bad")
        val healthy = PluginWorkspaceV2Templates.blankWorkspace(pluginId = "org.cairn.t12.crash.good")
        assertTrue(store.installOrUpdate(bad, bad.requestedCapabilities).isSuccess)
        assertTrue(store.installOrUpdate(healthy, healthy.requestedCapabilities).isSuccess)

        val badState = PluginWorkspaceRuntimeState(
            pluginId = bad.pluginId,
            variables = mapOf("keep" to "42")
        )
        store.saveRuntimeState(badState)
        store.saveRuntimeState(
            PluginWorkspaceRuntimeState(pluginId = healthy.pluginId, variables = mapOf("safe" to "yes"))
        )

        // Runtime crash surfaces fail safely without mutating the caller's state.
        val missingWorkflow = PluginWorkspaceV2Runtime.executeWorkflow(
            pkg = bad,
            workflowId = "wf_does_not_exist",
            state = badState,
            grantedCapabilities = setOf("plugin.storage")
        )
        assertFalse(missingWorkflow.ok)
        assertTrue(missingWorkflow.errorMessage?.contains("not found") == true)
        assertEquals(badState.variables, missingWorkflow.nextState.variables)

        // Infinite/oversized loop shape stops at the runtime step cap instead of hanging.
        val loopPkg = bad.copy(
            workflows = listOf(
                WorkspaceWorkflowDef(
                    id = "wf_loop",
                    name = "Loop",
                    steps = (1..70).map { idx ->
                        WorkspaceWorkflowStep(
                            stepId = "cast$idx",
                            type = "set_variable",
                            targetVariable = "x",
                            valueTemplate = "1"
                        )
                    }
                )
            )
        )
        val loopResult = PluginWorkspaceV2Runtime.executeWorkflow(
            pkg = loopPkg,
            workflowId = "wf_loop",
            state = badState,
            grantedCapabilities = setOf("plugin.storage")
        )
        assertFalse(loopResult.ok)
        assertTrue(loopResult.errorMessage?.contains("64-step") == true)

        // Three consecutive kill-loop failures quarantine the bad plugin only.
        store.recordExecutionFailure(bad.pluginId, "crash-1")
        store.recordExecutionFailure(bad.pluginId, "crash-2")
        val quarantined = store.recordExecutionFailure(bad.pluginId, "crash-3")!!
        assertTrue(quarantined.quarantined)
        assertFalse(quarantined.enabled)
        assertEquals(3, quarantined.failureCount)
        assertEquals(3, store.recordExecutionFailure(bad.pluginId, "ignored")?.failureCount)
        assertTrue(store.setEnabled(bad.pluginId, true).isFailure)
        assertTrue(store.setEnabled(bad.pluginId, false).isFailure)

        // Crash isolation: user state and the healthy sibling remain untouched.
        assertEquals("42", store.loadRuntimeState(bad.pluginId, bad).variables["keep"])
        val healthyRec = store.loadRegistry().plugins.first { it.pluginId == healthy.pluginId }
        assertTrue(healthyRec.enabled)
        assertFalse(healthyRec.quarantined)
        assertEquals("yes", store.loadRuntimeState(healthy.pluginId, healthy).variables["safe"])

        // Recovery clears quarantine but stays disabled until explicit re-enable.
        val recovered = store.recoverQuarantined(bad.pluginId).getOrThrow()
        assertFalse(recovered.quarantined)
        assertFalse(recovered.enabled)
        assertEquals(0, recovered.failureCount)
        assertTrue(store.setEnabled(bad.pluginId, true).isSuccess)
        assertEquals("42", store.loadRuntimeState(bad.pluginId, bad).variables["keep"])
    }

    @Test
    fun v3KillLoopIsQuarantinedRollbackSafeAndIsolated() {
        val store = ExtensionPlatformV3Store(tempDir())
        val pkg = ExtensionPackageV3(
            pluginId = "org.cairn.t12.crash.v3",
            name = "Crash V3",
            version = "1.0.0",
            versionCode = 1,
            requestedCapabilities = listOf("cairn.storage")
        )
        val healthy = ExtensionPackageV3(
            pluginId = "org.cairn.t12.healthy.v3",
            name = "Healthy V3",
            requestedCapabilities = listOf("cairn.storage")
        )
        store.stageAndActivate(pkg, listOf("cairn.storage")).getOrThrow()
        store.stageAndActivate(healthy, listOf("cairn.storage")).getOrThrow()
        store.saveRuntimeState(
            PluginWorkspaceRuntimeState(pluginId = pkg.pluginId, variables = mapOf("kept" to "ok"))
        )
        store.saveRuntimeState(
            PluginWorkspaceRuntimeState(pluginId = healthy.pluginId, variables = mapOf("safe" to "yes"))
        )

        // Upgrade captures a rollback snapshot before the new version is activated.
        val upgraded = pkg.copy(version = "1.1.0", versionCode = 2)
        assertTrue(store.stageAndActivate(upgraded, listOf("cairn.storage")).isSuccess)
        assertEquals("ok", store.loadRuntimeState(pkg.pluginId).variables["kept"])

        val first = store.recordExecutionFailure(pkg.pluginId, "kill-1")!!
        assertEquals(1, first.failureCount)
        assertEquals(ExtensionPlatformV3Store.STATE_ENABLED, first.lifecycleState)
        store.recordExecutionFailure(pkg.pluginId, "kill-2")
        val quarantined = store.recordExecutionFailure(pkg.pluginId, "kill-3")!!
        assertEquals(ExtensionPlatformV3Store.STATE_QUARANTINED, quarantined.lifecycleState)
        assertFalse(quarantined.enabled)
        assertEquals(3, quarantined.failureCount)
        assertTrue(store.setEnabled(pkg.pluginId, true).isFailure)
        assertEquals("ok", store.loadRuntimeState(pkg.pluginId).variables["kept"])

        // Healthy sibling keeps running and can reset a failure streak with a success.
        store.recordExecutionFailure(healthy.pluginId, "transient-1")
        store.recordExecutionFailure(healthy.pluginId, "transient-2")
        store.recordExecutionSuccess(healthy.pluginId)
        val resetHealthy = store.loadInstalled(healthy.pluginId)!!
        assertEquals(0, resetHealthy.failureCount)
        assertEquals(ExtensionPlatformV3Store.STATE_ENABLED, resetHealthy.lifecycleState)
        store.recordExecutionFailure(healthy.pluginId, "transient-3")
        store.recordExecutionFailure(healthy.pluginId, "transient-4")
        val stillHealthy = store.loadInstalled(healthy.pluginId)!!
        assertFalse(stillHealthy.lifecycleState == ExtensionPlatformV3Store.STATE_QUARANTINED)
        assertTrue(stillHealthy.enabled)
        assertEquals(2, stillHealthy.failureCount)
        assertEquals("yes", store.loadRuntimeState(healthy.pluginId).variables["safe"])

        // Recover -> disabled with cleared failures; rollback restores v1 state disabled.
        val recovered = store.recoverQuarantined(pkg.pluginId).getOrThrow()
        assertEquals(ExtensionPlatformV3Store.STATE_DISABLED, recovered.lifecycleState)
        assertFalse(recovered.enabled)
        assertEquals(0, recovered.failureCount)

        val rolledBack = store.rollbackToPrevious(pkg.pluginId).getOrThrow()
        assertEquals("1.0.0", rolledBack.version)
        assertEquals(1, rolledBack.versionCode)
        assertEquals(ExtensionPlatformV3Store.STATE_DISABLED, rolledBack.lifecycleState)
        assertFalse(rolledBack.enabled)
        assertEquals("1.0.0", store.loadPackage(pkg.pluginId)!!.version)
        assertEquals("ok", store.loadRuntimeState(pkg.pluginId).variables["kept"])
        assertEquals(ExtensionPlatformV3Store.STATE_ENABLED, store.loadInstalled(healthy.pluginId)!!.lifecycleState)
    }

    // --- State quotas ---

    @Test
    fun stateQuotaEnforcesPerExtensionAndAggregateCaps() {
        val dir = tempDir()
        val store = ExtensionPlatformV3Store(dir)

        val huge = PluginWorkspaceRuntimeState(
            pluginId = "org.cairn.t12.quota",
            variables = mapOf("blob" to "x".repeat(ExtensionPlatformV3Store.MAX_STATE_BYTES + 1024))
        )
        val perExtension = runCatching { store.saveRuntimeState(huge) }.exceptionOrNull()
        assertTrue("oversized state must throw IllegalStateException", perExtension is IllegalStateException)
        assertTrue(perExtension?.message?.contains("STATE_QUOTA_EXCEEDED") == true)
        assertFalse(
            "failed per-extension save must not leave a state file behind",
            File(dir, "cairn_extensions_v3/states/org.cairn.t12.quota.json").exists()
        )

        // Simulate 32 MB of existing extension state (16 sparse 2 MB files) then attempt one tiny save.
        val statesDir = File(dir, "cairn_extensions_v3/states")
        statesDir.mkdirs()
        for (idx in 1..16) {
            val filler = File(statesDir, "filler_$idx.json")
            RandomAccessFile(filler, "rw").use { it.setLength(2L * 1024L * 1024L) }
        }
        val aggregate = runCatching {
            store.saveRuntimeState(
                PluginWorkspaceRuntimeState(pluginId = "org.cairn.t12.aggregate", variables = mapOf("a" to "b"))
            )
        }.exceptionOrNull()
        assertTrue("aggregate cap must throw IllegalStateException", aggregate is IllegalStateException)
        assertTrue(aggregate?.message?.contains("STATE_QUOTA_EXCEEDED") == true)
        assertTrue(aggregate?.message?.contains("aggregate") == true)
    }

    // --- Hostile development-module content ---

    @Test
    fun hostileDevelopmentModuleContentIsRejected() {
        val base = baseDevModule()
        val validReport = DevelopmentModuleContract.validate(base)
        assertTrue("base dev module must validate: ${validReport.issues}", validReport.valid)

        // A structured module still validates when references line up.
        val structuredSpec = base.developmentModule!!.copy(
            subdomains = listOf(
                DevelopmentModuleSubdomain(id = "sub1", name = "Sub", skillIds = listOf("skill_a"))
            ),
            skills = listOf(DevelopmentModuleSkill(id = "skill_a", name = "Skill A")),
            milestones = listOf(DevelopmentModuleMilestone(id = "m1", name = "Milestone")),
            prerequisites = listOf(DevelopmentModulePrerequisite(skillId = "skill_a"))
        )
        assertTrue(
            DevelopmentModuleContract.validate(base.copy(developmentModule = structuredSpec)).valid
        )

        val cases = listOf(
            "wrong kind" to base.copy(kind = "workspace"),
            "missing devmod prefix" to base.copy(pluginId = "org.cairn.plain_module"),
            "vault tier" to base.copy(stateTier = "vault"),
            "vault notes without evidence capability" to base.copy(
                requestedCapabilities = listOf("cairn.storage", "cairn.write.vault_notes")
            ),
            "missing developmentModule block" to base.copy(developmentModule = null),
            "self prerequisite" to base.copy(
                dependencies = listOf(ExtensionDependency(id = base.pluginId))
            ),
            "duplicate prerequisite edges" to base.copy(
                dependencies = listOf(
                    ExtensionDependency(id = "devmod_other"),
                    ExtensionDependency(id = "devmod_other")
                )
            ),
            "unknown prerequisite target" to base.copy(
                dependencies = listOf(ExtensionDependency(id = "not_a_module"))
            ),
            "fake assessed evidence default" to base.copy(
                variables = listOf(
                    WorkspaceVariableDef(key = "evidence_run", label = "Evidence", defaultValue = "completed")
                )
            ),
            "too many sections" to base.copy(
                collections = (1..25).map { WorkspaceCollectionSchema(id = "s$it", name = "S$it") }
            ),
            "too many evidence refs" to base.copy(
                variables = (1..65).map {
                    WorkspaceVariableDef(key = "evidence_$it", label = "E$it", defaultValue = "none")
                }
            ),
            "too many canonical refs" to base.copy(
                variables = (1..33).map {
                    WorkspaceVariableDef(key = "ref_plan_task_$it", label = "R$it", defaultValue = "")
                }
            ),
            "unknown canonical surface" to base.copy(
                variables = listOf(
                    WorkspaceVariableDef(key = "ref_calendar:today", label = "Bad ref", defaultValue = "")
                )
            ),
            "unknown subdomain skill" to base.copy(
                developmentModule = base.developmentModule!!.copy(
                    subdomains = listOf(
                        DevelopmentModuleSubdomain(id = "sub1", name = "Sub", skillIds = listOf("missing_skill"))
                    )
                )
            ),
            "unknown prerequisite skill" to base.copy(
                developmentModule = base.developmentModule!!.copy(
                    prerequisites = listOf(DevelopmentModulePrerequisite(skillId = "missing_skill"))
                )
            ),
            "ai access without scoped capability" to base.copy(
                developmentModule = base.developmentModule!!.copy(aiAccess = true)
            )
        )
        cases.forEach { (label, pkg) ->
            val report = DevelopmentModuleContract.validate(pkg)
            assertFalse("hostile dev module ($label) must be rejected", report.valid)
        }
    }

    // --- Migration + backup/restore matrix ---

    @Test
    fun migrationMatrixV1V2ToV3UpgradeRollbackPreservesState() {
        val manifest = PluginManifest(
            pluginId = "org.cairn.t12.v1",
            displayName = "T12 V1 Package",
            version = "1.0.0",
            versionCode = 4,
            requestedCapabilities = listOf("plugin.metadata", "plugin.storage"),
            storage = PluginStorageSpec(namespace = "org.cairn.t12.v1")
        )
        val document = PluginDocument(
            routes = listOf(PluginScreenRouteDef(routeId = "main", title = "Main"))
        )
        val v1 = ExtensionPlatformV3Importers.convertV1(manifest, document).extensionPackage
        assertEquals(3, v1.formatVersion)
        assertEquals("org.cairn.t12.v1", v1.pluginId)
        assertEquals(4, v1.versionCode)
        assertTrue(
            "converted V1 must validate: ${ExtensionPlatformV3Validator.validate(v1).issues}",
            ExtensionPlatformV3Validator.validate(v1).valid
        )

        val v2Template = PluginWorkspaceV2Templates.connectedStudyWorkspace()
        assertTrue(PluginWorkspaceV2Validator.validate(v2Template).valid)
        val convertedV2 = ExtensionPlatformV3Importers.convertV2(v2Template).extensionPackage
        assertTrue(
            "converted V2 must validate: ${ExtensionPlatformV3Validator.validate(convertedV2).issues}",
            ExtensionPlatformV3Validator.validate(convertedV2).valid
        )

        // Install migrated package, persist user state, upgrade, verify state, rollback.
        val store = ExtensionPlatformV3Store(tempDir())
        val installed = store.stageAndActivate(convertedV2, convertedV2.requestedCapabilities).getOrThrow()
        assertTrue(installed.enabled)
        val readyState = store.loadRuntimeState(convertedV2.pluginId, convertedV2)
            .copy(variables = mapOf("weekly_target_min" to "420"))
        store.saveRuntimeState(readyState)

        val upgraded = convertedV2.copy(version = "2.0.0", versionCode = 2)
        assertTrue(store.stageAndActivate(upgraded, upgraded.requestedCapabilities).isSuccess)
        assertEquals("420", store.loadRuntimeState(convertedV2.pluginId).variables["weekly_target_min"])
        assertTrue(store.loadInstalled(convertedV2.pluginId)!!.hasRollbackSnapshot)

        // Downgrade by re-importing the old versionCode is still blocked after migration.
        val downgrade = store.stageAndActivate(convertedV2, convertedV2.requestedCapabilities)
        assertTrue(downgrade.isFailure)
        assertTrue(downgrade.exceptionOrNull()?.message?.contains("VERSION_DOWNGRADE_BLOCKED") == true)

        val rolled = store.rollbackToPrevious(convertedV2.pluginId).getOrThrow()
        assertEquals("1.0.0", rolled.version)
        assertEquals(ExtensionPlatformV3Store.STATE_DISABLED, rolled.lifecycleState)
        assertFalse(rolled.enabled)
        assertEquals("420", store.loadRuntimeState(convertedV2.pluginId).variables["weekly_target_min"])
    }

    @Test
    fun backupRestoreMatrixRoundTripsV2V3AndHostileBundles() {
        val dir = tempDir()
        val v2Store = PluginWorkspaceV2Store(dir)
        val v2Pkg = PluginWorkspaceV2Templates.connectedStudyWorkspace()
        assertTrue(v2Store.installOrUpdate(v2Pkg, v2Pkg.requestedCapabilities).isSuccess)

        val v3Store = ExtensionPlatformV3Store(dir)
        val v3Pkg = ExtensionPackageV3(
            pluginId = "org.cairn.t12.backup",
            name = "T12 Backup",
            requestedCapabilities = listOf("cairn.storage")
        )
        assertTrue(v3Store.stageAndActivate(v3Pkg, listOf("cairn.storage")).isSuccess)

        val files = mapOf(
            "cairn_plugins_v2/registry_v2.json" to File(dir, "cairn_plugins_v2/registry_v2.json").readBytes(),
            "cairn_extensions_v3/registry_v3.json" to
                File(dir, "cairn_extensions_v3/registry_v3.json").readBytes(),
            "cairn_extensions_v3/packages/org.cairn.t12.backup.json" to
                File(dir, "cairn_extensions_v3/packages/org.cairn.t12.backup.json").readBytes(),
            "cairn_cross_space_edges/edges.json" to
                "{\"version\":1,\"edges\":[]}".toByteArray(Charsets.UTF_8)
        )
        val bundle = BackupEngine.collectExtensionBundle(files)
        assertTrue(bundle.included)
        assertNull(bundle.warning)
        assertEquals(files.keys, bundle.files.keys)
        val decoded = BackupEngine.decodeExtensionBundle(bundle)
        files.forEach { (path, bytes) ->
            assertTrue("round-tripped backup path '$path' must exist", decoded.containsKey(path))
            assertTrue(
                "round-tripped backup path '$path' bytes must match",
                decoded.getValue(path).contentEquals(bytes)
            )
        }

        val totalBytes = files.values.sumOf { it.size.toLong() }
        assertTrue(BackupEngine.collectExtensionBundle(files, maxBytes = totalBytes).included)
        val overBoundary = BackupEngine.collectExtensionBundle(files, maxBytes = totalBytes - 1)
        assertFalse(overBoundary.included)
        assertTrue(overBoundary.files.isEmpty())
        assertTrue(overBoundary.warning?.contains("not included") == true)

        // Hostile restore bundle: decode is all-or-nothing. Traversal or
        // invalid base64 rejects the whole bundle; nothing is silently
        // dropped so a partial restore can never report success.
        val hostileBundle = ExportedExtensionBundle(
            files = mapOf(
                "../escape.json" to Base64.getEncoder().encodeToString("{}".toByteArray()),
                "cairn_extensions_v3/bad.json" to "%%%not-base64%%%",
                "cairn_plugins_v2/valid.json" to
                    Base64.getEncoder().encodeToString("{\"ok\":true}".toByteArray()),
                "/leading/slash.json" to Base64.getEncoder().encodeToString("{}".toByteArray())
            ),
            included = true
        )
        assertTrue(runCatching { BackupEngine.decodeExtensionBundle(hostileBundle) }.isFailure)
        val badBase64Only = ExportedExtensionBundle(
            files = mapOf("cairn_extensions_v3/bad.json" to "%%%not-base64%%%"),
            included = true
        )
        assertTrue(runCatching { BackupEngine.decodeExtensionBundle(badBase64Only) }.isFailure)
    }

    // --- Hostile Studio drafts ---

    @Test
    fun hostileDraftCorpusRejectsOversizeAndContainmentEscapes() {
        val dir = tempDir()
        val store = StudioDraftStore(dir)
        val project = StudioBlueprintEngine.templates().first().project

        val tooBig = store.save(project.copy(name = "x".repeat(200_000)))
        assertTrue("oversized draft must be rejected", tooBig.isFailure)
        assertTrue(tooBig.exceptionOrNull()?.message?.contains("too large") == true)

        val traversal = store.save(project.copy(id = "../../evil"))
        assertTrue(traversal.isSuccess)
        val summary = traversal.getOrThrow()
        assertFalse(summary.id.contains(".."))
        assertFalse(summary.id.contains("/"))
        assertNotNull(store.load(summary.id))
        assertFalse(
            "escaped draft file must not exist outside the drafts directory",
            File(dir, "evil.json").exists()
        )
        assertFalse(File(dir, "cairn_extensions_v3/evil.json").exists())

        val draftsDir = File(dir, "cairn_extensions_v3/drafts")
        draftsDir.mkdirs()
        File(draftsDir, "huge.json").writeText("x".repeat(StudioDraftStore.MAX_DRAFT_BYTES + 128))
        File(draftsDir, "corrupt.json").writeText("not json at all")
        assertNull(store.load("huge"))
        assertNull(store.load("corrupt"))
        assertTrue(store.list().none { it.id == "huge" || it.id == "corrupt" })
    }

    // --- 10-active-extension performance & budget profile (JVM regression gates) ---

    @Test
    fun tenActiveExtensionPerformanceBudgetsAndSlotCeilings() {
        val dir = tempDir()
        val store = ExtensionPlatformV3Store(dir)
        val pkgs = (1..10).map { idx ->
            ExtensionPackageV3(
                pluginId = "org.cairn.t12.perf_$idx",
                name = "Perf $idx",
                description = "EXT-T12 10 active extension profile",
                requestedCapabilities = listOf("cairn.storage"),
                screens = listOf(WorkspaceScreenDef(id = "main", title = "Main")),
                variables = listOf(
                    WorkspaceVariableDef(key = "count", label = "Count", defaultValue = "0")
                ),
                workflows = listOf(
                    WorkspaceWorkflowDef(
                        id = "wf_bump",
                        name = "Bump",
                        triggerType = "button_tap",
                        steps = listOf(
                            WorkspaceWorkflowStep(
                                stepId = "s1",
                                type = "calculate",
                                calcOp = "add",
                                targetVariable = "count",
                                leftExpr = "count",
                                rightExpr = "1"
                            )
                        )
                    )
                )
            )
        }

        val validateStart = System.nanoTime()
        pkgs.forEach { pkg ->
            val report = ExtensionPlatformV3Validator.validate(pkg)
            assertTrue("perf package must validate: ${report.issues}", report.valid)
        }
        val validateMs = (System.nanoTime() - validateStart) / 1_000_000L
        assertTrue("10-extension validation exceeded budget (${validateMs}ms)", validateMs < 5_000L)

        val installStart = System.nanoTime()
        pkgs.forEach { pkg ->
            val installed = store.stageAndActivate(pkg, listOf("cairn.storage"))
            assertTrue("perf extension must install: ${installed.exceptionOrNull()}", installed.isSuccess)
        }
        val installMs = (System.nanoTime() - installStart) / 1_000_000L
        assertEquals(10, store.listInstalled().size)
        assertTrue("10-extension stage/activate exceeded budget (${installMs}ms)", installMs < 15_000L)

        val saveStart = System.nanoTime()
        pkgs.forEachIndexed { idx, pkg ->
            store.saveRuntimeState(
                PluginWorkspaceRuntimeState(
                    pluginId = pkg.pluginId,
                    activeScreenId = "main",
                    variables = mapOf("count" to (idx + 1).toString())
                )
            )
        }
        val saveMs = (System.nanoTime() - saveStart) / 1_000_000L
        assertTrue("10-extension state save exceeded budget (${saveMs}ms)", saveMs < 10_000L)

        val loadStart = System.nanoTime()
        pkgs.forEachIndexed { idx, pkg ->
            val loaded = store.loadRuntimeState(pkg.pluginId, pkg)
            assertEquals((idx + 1).toString(), loaded.variables["count"])
            assertNotNull(store.loadPackage(pkg.pluginId))
        }
        val loadMs = (System.nanoTime() - loadStart) / 1_000_000L
        assertTrue("10-extension package/state load exceeded budget (${loadMs}ms)", loadMs < 10_000L)

        // Workflow execution loop over the V3 package compiled to the shared runtime.
        val runtimePkg = StudioV3Compiler.toRuntimePackage(pkgs.first())
        val state = store.loadRuntimeState(pkgs.first().pluginId)
        val execStart = System.nanoTime()
        repeat(50) {
            val result = PluginWorkspaceV2Runtime.executeWorkflow(
                pkg = runtimePkg,
                workflowId = "wf_bump",
                state = state,
                grantedCapabilities = setOf("cairn.storage"),
                nowMs = 1_000L
            )
            assertTrue("perf workflow execution must succeed", result.ok)
            assertEquals("2", result.nextState.variables["count"])
        }
        val execMs = (System.nanoTime() - execStart) / 1_000_000L
        assertTrue("50 workflow executions exceeded budget (${execMs}ms)", execMs < 5_000L)

        // Slot budgets stay pinned while 10 extensions are active (budget clipping ceiling).
        val home = PluginSlotBudgets.forSlot("home.card")
        assertEquals(3, home.maxActivePlugins)
        assertEquals(8, home.maxNodesPerPlugin)
        assertEquals(16, PluginSlotBudgets.forSlot("approved.plugin.detail").maxActivePlugins)
        assertEquals(2, PluginSlotBudgets.forSlot("time_block.companion").maxActivePlugins)
        assertEquals(5, PluginSlotBudgets.forSlot("search.provider").maxActivePlugins)
        assertEquals("unknown.slot", PluginSlotBudgets.forSlot("unknown.slot").slotId)
    }
}
