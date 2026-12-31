package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleMilestone
import com.selfcarehero.nativeapp.plugins.DevelopmentModulePrerequisite
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSkill
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSpec
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSubdomain
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.WorkspaceScreenDef
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevelopmentModuleContractTest {

    private fun baseSpec() = DevelopmentModuleSpec(
        name = "Demo Development Module",
        iconName = "layers",
        accentCategory = "primary",
        landingScreenId = "screen_main"
    )

    private fun baseModule() = ExtensionPackageV3(
        kind = "development_module",
        pluginId = "devmod_demo_module",
        name = "Demo Development Module",
        requestedCapabilities = listOf("cairn.storage", "cairn.evidence.emit"),
        screens = listOf(WorkspaceScreenDef(id = "screen_main", title = "Main")),
        developmentModule = baseSpec()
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
    fun aiAccessRequiresScopedReadCapability() {
        val noCap = DevelopmentModuleContract.validate(
            baseModule().copy(developmentModule = baseSpec().copy(aiAccess = true))
        )
        assertFalse(noCap.valid)
        assertTrue("Privacy" in locations(noCap))
        val withCap = DevelopmentModuleContract.validate(
            baseModule().copy(
                requestedCapabilities = listOf(
                    "cairn.storage",
                    "cairn.evidence.emit",
                    DevelopmentModuleContract.AI_SCOPE_CAPABILITY
                ),
                developmentModule = baseSpec().copy(aiAccess = true)
            )
        )
        assertTrue("explicit scoped grant must validate: ${withCap.issues}", withCap.valid)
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
        val tier = DevelopmentModuleContract.evidenceTier("nope")
        assertEqualsUnassessed(tier)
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

    // --- PDM-T1 completion: developmentModule block contract (I-spec §2) ---

    @Test
    fun developmentModuleBlockRequiredForDevelopmentModuleKind() {
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = null))
        assertFalse(report.valid)
        assertTrue("DevelopmentModule" in locations(report))
    }

    @Test
    fun blankRequiredSpecFieldsSurfaced() {
        val spec = baseSpec().copy(name = "", iconName = "", accentCategory = "", landingScreenId = "")
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("DevelopmentModule" in locations(report))
    }

    @Test
    fun unknownLandingScreenSurfaced() {
        val spec = baseSpec().copy(landingScreenId = "missing_screen")
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("DevelopmentModule" in locations(report))
    }

    @Test
    fun invalidVisibilitySurfaced() {
        val spec = baseSpec().copy(visibility = "sometimes")
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("DevelopmentModule" in locations(report))
    }

    @Test
    fun duplicateSkillIdSurfaced() {
        val spec = baseSpec().copy(skills = listOf(
            DevelopmentModuleSkill(id = "skill_a", name = "A"),
            DevelopmentModuleSkill(id = "skill_a", name = "B")
        ))
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Skills" in locations(report))
    }

    @Test
    fun unknownSubdomainSkillSurfaced() {
        val spec = baseSpec().copy(subdomains = listOf(
            DevelopmentModuleSubdomain(id = "sub1", name = "Sub", skillIds = listOf("skill_missing"))
        ))
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Subdomains" in locations(report))
    }

    @Test
    fun unknownMilestoneSkillSurfaced() {
        val spec = baseSpec().copy(milestones = listOf(
            DevelopmentModuleMilestone(id = "m1", name = "M", requiredSkillIds = listOf("skill_missing"))
        ))
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Milestones" in locations(report))
    }

    @Test
    fun unknownPrerequisiteTargetSurfaced() {
        val spec = baseSpec().copy(
            skills = listOf(DevelopmentModuleSkill(id = "skill_a", name = "A")),
            prerequisites = listOf(DevelopmentModulePrerequisite(skillId = "skill_missing"))
        )
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Prerequisites" in locations(report))
    }

    @Test
    fun duplicatePrerequisiteTargetSurfaced() {
        val spec = baseSpec().copy(
            skills = listOf(DevelopmentModuleSkill(id = "skill_a", name = "A")),
            prerequisites = listOf(
                DevelopmentModulePrerequisite(skillId = "skill_a"),
                DevelopmentModulePrerequisite(skillId = "skill_a")
            )
        )
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Prerequisites" in locations(report))
    }

    @Test
    fun prerequisiteEntryWithoutTargetRejected() {
        val spec = baseSpec().copy(prerequisites = listOf(DevelopmentModulePrerequisite()))
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Prerequisites" in locations(report))
    }

    @Test
    fun subdomainCapEnforced() {
        val spec = baseSpec().copy(subdomains = (1..13).map { idx ->
            DevelopmentModuleSubdomain(id = "sub$idx", name = "S$idx")
        })
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Subdomains" in locations(report))
    }

    @Test
    fun skillsCapEnforced() {
        val spec = baseSpec().copy(skills = (1..49).map { idx ->
            DevelopmentModuleSkill(id = "skill$idx", name = "S$idx")
        })
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Skills" in locations(report))
    }

    @Test
    fun milestonesCapEnforced() {
        val spec = baseSpec().copy(milestones = (1..25).map { idx ->
            DevelopmentModuleMilestone(id = "m$idx", name = "M$idx")
        })
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Milestones" in locations(report))
    }

    @Test
    fun choiceExerciseWithoutAnswerKeyRejected() {
        val spec = baseSpec().copy(exercises = listOf(
            com.selfcarehero.nativeapp.plugins.DevelopmentModuleExercise(
                id = "ex1", title = "Q", kind = "choice",
                options = listOf(
                    com.selfcarehero.nativeapp.plugins.DevelopmentModuleActivityOption("a", "A"),
                    com.selfcarehero.nativeapp.plugins.DevelopmentModuleActivityOption("b", "B")
                )
            )
        ))
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Exercises" in locations(report))
    }

    @Test
    fun unknownExerciseKindRejected() {
        val spec = baseSpec().copy(exercises = listOf(
            com.selfcarehero.nativeapp.plugins.DevelopmentModuleExercise(
                id = "ex1", title = "Q", kind = "drag_and_drop"
            )
        ))
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertFalse(report.valid)
        assertTrue("Exercises" in locations(report))
    }

    @Test
    fun structuredSpecReferencesValidate() {
        val spec = baseSpec().copy(
            subdomains = listOf(DevelopmentModuleSubdomain(id = "sub1", name = "Sub", skillIds = listOf("skill_a"))),
            skills = listOf(DevelopmentModuleSkill(id = "skill_a", name = "A")),
            milestones = listOf(DevelopmentModuleMilestone(id = "m1", name = "M", requiredSkillIds = listOf("skill_a"))),
            prerequisites = listOf(
                DevelopmentModulePrerequisite(skillId = "skill_a"),
                DevelopmentModulePrerequisite(milestoneId = "m1")
            )
        )
        val report = DevelopmentModuleContract.validate(baseModule().copy(developmentModule = spec))
        assertTrue("fully structured module must validate: ${report.issues}", report.valid)
    }

    private fun assertEqualsUnassessed(tier: DevelopmentModuleContract.EvidenceTier) {
        org.junit.Assert.assertEquals(DevelopmentModuleContract.EvidenceTier.UNASSESSED, tier)
    }
}
