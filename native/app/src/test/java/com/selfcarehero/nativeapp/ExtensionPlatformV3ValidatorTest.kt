package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.ExtensionDependency
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * EXT-T4 (campaign amendment): Extension Format v3 models + validator.
 * Covers format/id/version/capability/placement/dependency checks, scoped
 * security scan, structural caps, and strict import (duplicate keys, hash).
 */
class ExtensionPlatformV3ValidatorTest {

    private fun basePackage() = ExtensionPackageV3(
        pluginId = "org.cairn.demo-workspace",
        name = "Demo Workspace",
        description = "A minimal valid v3 extension.",
        requestedCapabilities = listOf("cairn.storage", "cairn.read.goals")
    )

    private fun locations(report: com.selfcarehero.nativeapp.plugins.PluginWorkspaceValidationReport) =
        report.issues.filter { it.severity == "error" }.map { it.location }.toSet()

    @Test
    fun minimalValidPackagePassesAndHashes() {
        val report = ExtensionPlatformV3Validator.validate(basePackage())
        assertTrue("minimal v3 package must validate: ${report.issues}", report.valid)
        assertEquals(64, report.packageSha256.length)
        assertEquals(
            ExtensionPlatformV3Validator.computePackageSha256(basePackage()),
            report.packageSha256
        )
    }

    @Test
    fun formatKindAndTierAreEnforced() {
        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(formatVersion = 2)).valid)
        assertTrue("Format" in locations(ExtensionPlatformV3Validator.validate(basePackage().copy(formatVersion = 2))))

        val badKind = ExtensionPlatformV3Validator.validate(basePackage().copy(kind = "native_code"))
        assertFalse(badKind.valid)
        assertTrue("Kind" in locations(badKind))

        val vaultWorkspace = ExtensionPlatformV3Validator.validate(basePackage().copy(stateTier = "vault"))
        assertFalse(vaultWorkspace.valid)
        assertTrue("Storage" in locations(vaultWorkspace))

        val vaultTrigger = ExtensionPlatformV3Validator.validate(
            basePackage().copy(kind = "trigger", stateTier = "vault")
        )
        assertTrue("trigger+vault must be legal: ${vaultTrigger.issues}", vaultTrigger.valid)
    }

    @Test
    fun identityVersionAndApiRangeAreEnforced() {
        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(pluginId = "Bad ID!")).valid)
        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(pluginId = "ab")).valid)
        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(name = "x")).valid)
        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(version = "1.0")).valid)
        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(versionCode = 0)).valid)

        val wrongApi = ExtensionPlatformV3Validator.validate(basePackage().copy(extensionApiRange = ">=4.0.0 <5.0.0"))
        assertFalse(wrongApi.valid)
        assertTrue("Version" in locations(wrongApi))

        val malformedApi = ExtensionPlatformV3Validator.validate(basePackage().copy(extensionApiRange = "banana"))
        assertFalse(malformedApi.valid)

        val futureHost = ExtensionPlatformV3Validator.validate(
            basePackage().copy(minHostVersionCode = BuildConfig.VERSION_CODE + 1)
        )
        assertFalse(futureHost.valid)
    }

    @Test
    fun unknownDeniedAndDuplicateCapabilitiesAreRejected() {
        val unknown = ExtensionPlatformV3Validator.validate(
            basePackage().copy(requestedCapabilities = listOf("cairn.fly"))
        )
        assertFalse(unknown.valid)
        assertTrue("Capabilities" in locations(unknown))

        val journal = ExtensionPlatformV3Validator.validate(
            basePackage().copy(requestedCapabilities = listOf("cairn.read.journal"))
        )
        assertFalse(journal.valid)

        val dup = ExtensionPlatformV3Validator.validate(
            basePackage().copy(requestedCapabilities = listOf("cairn.storage", "cairn.storage"))
        )
        assertFalse(dup.valid)

        // Legacy spellings canonicalize and are accepted (mapped), not denied.
        val legacy = ExtensionPlatformV3Validator.validate(
            basePackage().copy(requestedCapabilities = listOf("plugin.storage", "today.card_slot"))
        )
        assertTrue("legacy-mappable capabilities must validate: ${legacy.issues}", legacy.valid)
    }

    @Test
    fun placementsDependenciesConflictsAndPriorityAreEnforced() {
        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(placements = listOf("everywhere"))).valid)
        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(placements = emptyList())).valid)

        val selfDep = ExtensionPlatformV3Validator.validate(
            basePackage().copy(dependencies = listOf(ExtensionDependency("org.cairn.demo-workspace")))
        )
        assertFalse(selfDep.valid)

        val contradiction = ExtensionPlatformV3Validator.validate(
            basePackage().copy(
                dependencies = listOf(ExtensionDependency("org.cairn.other", ">=1.0.0 <2.0.0")),
                conflictsWith = listOf("org.cairn.other")
            )
        )
        assertFalse(contradiction.valid)
        assertTrue("Dependencies" in locations(contradiction))

        val badRange = ExtensionPlatformV3Validator.validate(
            basePackage().copy(dependencies = listOf(ExtensionDependency("org.cairn.other", "banana")))
        )
        assertFalse(badRange.valid)

        val goodDeps = ExtensionPlatformV3Validator.validate(
            basePackage().copy(
                dependencies = listOf(ExtensionDependency("org.cairn.other", ">=1.0.0 <2.0.0")),
                conflictsWith = listOf("org.cairn.rival"),
                priority = 10
            )
        )
        assertTrue("well-formed deps/conflicts must validate: ${goodDeps.issues}", goodDeps.valid)

        assertFalse(ExtensionPlatformV3Validator.validate(basePackage().copy(priority = 10_000)).valid)
    }

    @Test
    fun securityScanIgnoresDisplayTextButBlocksCodeLikeFields() {
        // URL inside a display-text field (description/body) is user content, exempt.
        val withUrlText = basePackage().copy(
            description = "See https://developer.android.com/guide for background reading."
        )
        val textReport = ExtensionPlatformV3Validator.validate(withUrlText)
        assertTrue("URL in display text must not trip the scoped scan: ${textReport.issues}", textReport.valid)

        // Script pattern in a workflow label-adjacent code field (leftExpr) must block.
        val hostile = basePackage().copy(
            workflows = listOf(
                com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowDef(
                    id = "wf1",
                    name = "Hostile",
                    steps = listOf(
                        com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowStep(
                            stepId = "s1",
                            type = "calculate",
                            leftExpr = "eval(alert(1))"
                        )
                    )
                )
            )
        )
        val hostileReport = ExtensionPlatformV3Validator.validate(hostile)
        assertFalse(hostileReport.valid)
        assertTrue("Security Check" in locations(hostileReport))
    }

    @Test
    fun structuralCapsAndTriggerTypesAreEnforced() {
        val manyScreens = basePackage().copy(
            screens = (1..13).map { i ->
                com.selfcarehero.nativeapp.plugins.WorkspaceScreenDef(id = "s$i", title = "Screen $i")
            }
        )
        assertFalse(ExtensionPlatformV3Validator.validate(manyScreens).valid)

        val badTrigger = basePackage().copy(
            workflows = listOf(
                com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowDef(
                    id = "wf1", name = "W", triggerType = "alarm_clock"
                )
            )
        )
        val badTriggerReport = ExtensionPlatformV3Validator.validate(badTrigger)
        assertFalse(badTriggerReport.valid)
        assertTrue("Workflows" in locations(badTriggerReport))

        val dupScreens = basePackage().copy(
            screens = listOf(
                com.selfcarehero.nativeapp.plugins.WorkspaceScreenDef(id = "main", title = "A"),
                com.selfcarehero.nativeapp.plugins.WorkspaceScreenDef(id = "main", title = "B")
            )
        )
        assertFalse(ExtensionPlatformV3Validator.validate(dupScreens).valid)
    }

    @Test
    fun strictImportRejectsDuplicateKeysAndHashMismatch() {
        val pkg = basePackage()
        val stamped = pkg.copy(
            packageSha256 = ExtensionPlatformV3Validator.computePackageSha256(pkg)
        )
        val json = PluginWorkspaceV2Json.strict.encodeToString(ExtensionPackageV3.serializer(), stamped)
        val ok = ExtensionPlatformV3Validator.parseAndValidateImportJson(json)
        assertTrue("stamped package must import: ${ok.exceptionOrNull()}", ok.isSuccess)

        val tampered = json.replace("Demo Workspace", "Tampered Workspace")
        val badHash = ExtensionPlatformV3Validator.parseAndValidateImportJson(tampered)
        assertTrue(badHash.isFailure)
        assertTrue(badHash.exceptionOrNull()?.message?.contains("checksum") == true)

        val dupJson = """{"formatVersion":3,"formatVersion":3,"pluginId":"org.cairn.demo-workspace","name":"Demo Workspace"}"""
        val dup = ExtensionPlatformV3Validator.parseAndValidateImportJson(dupJson)
        assertTrue(dup.isFailure)
        assertTrue(dup.exceptionOrNull()?.message?.contains("Duplicate") == true)

        val wrongFormat = ExtensionPlatformV3Validator.parseAndValidateImportJson(
            json.replace("\"formatVersion\": 3", "\"formatVersion\": 2")
        )
        assertTrue(wrongFormat.isFailure)
    }
}
