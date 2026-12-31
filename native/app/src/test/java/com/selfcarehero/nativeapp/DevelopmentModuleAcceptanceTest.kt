package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DevelopmentModuleEvidenceBridge
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleProgress
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/**
 * Session I / PDM-T4 acceptance skeleton: the representative "Public Speaking
 * Studio" module is created through the ordinary user-created-module pipeline
 * (not a hidden fixture), records durable progress/history, bridges to Growth
 * Evidence non-destructively, exports/re-imports, and deletes only module-owned
 * data while canonical records remain readable with an honest missing source.
 *
 * Pure JVM test: the v3 store, module factory, progress, evidence bridge, and
 * controller only need java.io/Compose snapshot state, not an Android runtime.
 */
class DevelopmentModuleAcceptanceTest {

    private fun storeWithTempDir(): ExtensionPlatformV3Store {
        val dir = Files.createTempDirectory("cairn_devmod_accept_").toFile()
        return ExtensionPlatformV3Store(dir)
    }

    @Test
    fun acceptanceModuleProgressEvidenceExportReimportAndCleanDelete() = runBlocking {
        val store = storeWithTempDir()
        val controller = DevelopmentModulesController(store)
        assertTrue(
            controller.createModule(
                "Public Speaking Studio",
                DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
            )
        )
        val moduleId = controller.modules.single().pluginId
        val pkg = store.loadPackage(moduleId)!!
        val spec = pkg.developmentModule!!
        assertEquals("Public Speaking Studio", spec.name)
        assertEquals(3, spec.subdomains.size)
        assertEquals(6, spec.skills.size)
        assertEquals(8, spec.lessons.size)
        assertEquals(4, spec.exercises.size)
        assertEquals(2, spec.scenarios.size)
        assertTrue(spec.assessments.isNotEmpty())
        assertTrue(spec.routines.isNotEmpty())
        // Privacy defaults: AI off and search indexing off.
        assertFalse(spec.aiAccess)
        assertFalse(spec.searchIndexed)

        // I-spec §6: the showcase has four choice exercises (no open reflection).
        assertTrue(spec.exercises.all { it.kind == "choice" })
        assertTrue(spec.exercises.none { it.kind == "open_reflection" })

        // Progress + append-only history.
        val firstLesson = spec.lessons.first()
        controller.setLessonDone(moduleId, firstLesson.id, true)
        val choice = spec.exercises.first()
        controller.saveReflection(moduleId, choice.id, "Answer note is not a counted reflection")
        val assessment = spec.assessments.first()
        val scaleId = assessment.scales.first().id
        controller.saveAssessment(moduleId, assessment.id, mapOf(scaleId to 3))
        controller.saveAssessment(moduleId, assessment.id, mapOf(scaleId to 4))
        controller.logPracticeReps(moduleId, 3)
        controller.logPracticeReps(moduleId, 2)

        val progress = controller.loadProgress(moduleId)
        val summary = DevelopmentModuleProgress.summarize(spec, progress.variables)
        assertEquals(1, summary.lessonsDone)
        assertEquals(0, summary.reflectionsSaved)
        assertEquals(1, summary.assessmentsCompleted)
        assertEquals(5, summary.practiceReps)
        assertTrue(summary.hasAnyProgress)
        assertEquals(
            2,
            progress.variables[DevelopmentModuleProgress.KEY_ASSESSMENT_HISTORY]
                .orEmpty()
                .split(';')
                .count { it.isNotBlank() }
        )
        assertEquals(
            2,
            progress.variables[DevelopmentModuleProgress.KEY_PRACTICE_LOG]
                .orEmpty()
                .split(';')
                .count { it.isNotBlank() }
        )

        // Growth Evidence bridge: source refs appear linked while the module exists.
        val refs = DevelopmentModuleEvidenceBridge.proposedRefs(
            moduleId = moduleId,
            moduleName = spec.name,
            spec = spec,
            variables = progress.variables,
            todayStr = "2026-12-31"
        )
        assertEquals(2, refs.size)
        val stateWithEvidence = DevelopmentModuleEvidenceBridge.applyRefs(AppState(), refs)
        val evidenceIds = refs.map { it.evidenceId }.toSet()
        val linkedBefore = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(
            state = stateWithEvidence,
            isUnlocked = true,
            todayStr = "2026-12-31",
            developmentModuleIds = setOf(moduleId)
        ).entriesByType.values.flatten().filter { it.id in evidenceIds }
        assertEquals(2, linkedBefore.size)
        assertTrue(linkedBefore.none { it.isSourceMissing })

        // Export, delete module-only data, then re-import.
        val exported = controller.exportModuleJson(moduleId)
        assertTrue(exported != null)
        assertTrue(controller.deleteModule(moduleId))
        assertNull(store.loadPackage(moduleId))

        // Canonical evidence records survive deletion and are honestly marked unavailable.
        val afterDelete = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(
            state = stateWithEvidence,
            isUnlocked = true,
            todayStr = "2026-12-31",
            developmentModuleIds = emptySet()
        ).entriesByType.values.flatten().filter { it.id in evidenceIds }
        assertEquals(2, afterDelete.size)
        assertTrue(afterDelete.all { it.isSourceMissing })

        val parsed = ExtensionPlatformV3Validator.parseAndValidateImportJson(exported!!)
        assertTrue(
            "exported module must re-import cleanly: ${parsed.exceptionOrNull()}",
            parsed.isSuccess
        )
        val imported = parsed.getOrThrow().first
        val activated = store.stageAndActivate(
            pkg = imported,
            approvedCapabilities = imported.requestedCapabilities,
            selectedPlacements = imported.placements
        )
        assertTrue(
            "re-imported module must activate: ${activated.exceptionOrNull()}",
            activated.isSuccess
        )
        controller.refresh()
        assertTrue(controller.modules.any { it.pluginId == moduleId })
        // A fresh import starts without copied private progress.
        val freshSummary = DevelopmentModuleProgress.summarize(
            spec,
            controller.loadProgress(moduleId).variables
        )
        assertEquals(0, freshSummary.lessonsDone)
        assertEquals(0, freshSummary.practiceReps)
        assertFalse(freshSummary.hasAnyProgress)
    }
}
