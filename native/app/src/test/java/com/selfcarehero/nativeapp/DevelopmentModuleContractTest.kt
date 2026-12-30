package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevelopmentModuleContractTest {

    private fun baseModule() = ExtensionPackageV3(
        kind = "development_module",
        pluginId = "devmod_demo_module",
        name = "Demo Development Module",
        requestedCapabilities = listOf("cairn.storage", "cairn.evidence.emit")
    )

    private fun locations(report: com.selfcarehero.nativeapp.plugins.PluginWorkspaceValidationReport) =
        report.issues.filter { it.severity == "error" }.map { it.location }.toSet()

    @Test
    fun validMinimalModulePasses() {
        val report = DevelopmentModuleContract.validate(baseModule())
        assertTrue("minimal dev module must validate: ${report.issues}", report.valid)
    }

    @Test
    fun kindMustBeDevelopmentModule() {
        val report = DevelopmentModuleContract.validate(baseModule().copy(kind = "workspace"))
        assertFalse(report.valid)
        assertTrue("Kind" in locations(report))
    }

    @Test
    fun idMustStartWithDevmodPrefix() {
        val report = DevelopmentModuleContract.validate(baseModule().copy(pluginId = "org.cairn.demo"))
        assertFalse(report.valid)
        assertTrue("Identity" in locations(report))
    }

    @Test
    fun stateTierMustBeIsolated() {
        val report = DevelopmentModuleContract.validate(baseModule().copy(stateTier = "vault"))
        assertFalse(report.valid)
        assertTrue("Storage" in locations(report))
    }

    @Test
    fun vaultNotesRequiresEvidenceEmit() {
        val report = DevelopmentModuleContract.validate(
            baseModule().copy(requestedCapabilities = listOf("cairn.storage", "cairn.write.vault_notes"))
        )
        assertFalse(report.valid)
        assertTrue("Capabilities" in locations(report))
    }

    @Test
    fun sectionCapEnforced() {
        val pkg = baseModule().copy(collections = (1..30).map { idx ->
            com.selfcarehero.nativeapp.plugins.WorkspaceCollectionSchema(id = "s$idx", name = "S$idx")
        })
        val report = DevelopmentModuleContract.validate(pkg)
        assertFalse(report.valid)
        assertTrue("Sections" in locations(report))
    }

    @Test
    fun evidenceRefDefaultsToAssessedRejected() {
        val pkg = baseModule().copy(variables = listOf(
            com.selfcarehero.nativeapp.plugins.WorkspaceVariableDef(key = "evidence_x", label = "Evidence X", defaultValue = "true")
        ))
        val report = DevelopmentModuleContract.validate(pkg)
        assertFalse(report.valid)
        assertTrue("Evidence" in locations(report))
    }

    @Test
    fun unassessedTierDoesNotCountAsCompleted() {
        assertFalse(DevelopmentModuleContract.countsAsCompleted(DevelopmentModuleContract.EvidenceTier.UNASSESSED))
        assertFalse(DevelopmentModuleContract.countsAsCompleted(DevelopmentModuleContract.EvidenceTier.EXPOSURE))
        assertTrue(DevelopmentModuleContract.countsAsCompleted(DevelopmentModuleContract.EvidenceTier.PRACTICE))
    }

    @Test
    fun evidenceTierUnknownDefaultsToUnassessed() {
        assertEqualsUnassessed(DevelopmentModuleContract.evidenceTier("nope"))
    }

    private fun assertEqualsUnassessed(tier: DevelopmentModuleContract.EvidenceTier) {
        org.junit.Assert.assertEquals(DevelopmentModuleContract.EvidenceTier.UNASSESSED, tier)
    }

    @Test
    fun selfPrerequisiteRejected() {
        val pkg = baseModule().copy(dependencies = listOf(
            com.selfcarehero.nativeapp.plugins.ExtensionDependency(id = "devmod_demo_module")
        ))
        val report = DevelopmentModuleContract.validate(pkg)
        assertFalse(report.valid)
        assertTrue("Prerequisites" in locations(report))
    }

    @Test
    fun duplicatePrerequisiteRejected() {
        val pkg = baseModule().copy(dependencies = listOf(
            com.selfcarehero.nativeapp.plugins.ExtensionDependency(id = "devmod_other"),
            com.selfcarehero.nativeapp.plugins.ExtensionDependency(id = "devmod_other")
        ))
        val report = DevelopmentModuleContract.validate(pkg)
        assertFalse(report.valid)
    }
}
