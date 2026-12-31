package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DevelopmentModuleEvidenceBridge
import com.selfcarehero.nativeapp.domain.GrowthEvidenceType
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** PDM-T4: module progress maps to non-destructive Growth Evidence source refs. */
class DevelopmentModuleEvidenceBridgeTest {

    private val spec = DevelopmentModuleFactory.createPackage(
        "Public Speaking Studio",
        DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
    ).developmentModule!!

    private val moduleId = "devmod_public_speaking"
    private val moduleName = "Public Speaking Studio"
    private val today = "2026-12-31"

    @Test
    fun completedLessonsAndPracticeRepsProduceTypedRefs() {
        val vars = mapOf(
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "lesson_1" to "1",
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "lesson_2" to "0",
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "ghost" to "1",
            DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "4"
        )
        val refs = DevelopmentModuleEvidenceBridge.proposedRefs(
            moduleId = moduleId,
            moduleName = moduleName,
            spec = spec,
            variables = vars,
            todayStr = today
        )
        assertEquals(2, refs.size)
        assertEquals(2, refs.map { it.evidenceId }.toSet().size)
        assertTrue(refs.all {
            it.sourceType == DevelopmentModuleEvidenceBridge.SOURCE_TYPE &&
                it.sourceId == moduleId &&
                it.dateStr == today &&
                it.evidenceTypeId == GrowthEvidenceType.PRACTICED_ABILITY.id &&
                it.domainId.isNotBlank()
        })
        val lessonRef = refs.first { it.evidenceId.contains("_lesson_") }
        assertTrue(lessonRef.title.contains("Completed lesson:"))
        assertTrue(lessonRef.title.contains(moduleName))
        val practiceRef = refs.first { it.evidenceId.endsWith("_practice") }
        assertTrue(practiceRef.title.contains("4 practice reps"))

        val overridden = DevelopmentModuleEvidenceBridge.proposedRefs(
            moduleId = moduleId,
            moduleName = moduleName,
            spec = spec,
            variables = vars,
            todayStr = today,
            domainIdOverride = "wl_communication"
        )
        assertTrue(overridden.all { it.domainId == "wl_communication" })
    }

    @Test
    fun unassessedOrBlankInputsProduceNoRefs() {
        assertTrue(
            DevelopmentModuleEvidenceBridge.proposedRefs(
                moduleId = moduleId,
                moduleName = moduleName,
                spec = spec,
                variables = emptyMap(),
                todayStr = today
            ).isEmpty()
        )
        assertTrue(
            DevelopmentModuleEvidenceBridge.proposedRefs(
                moduleId = "  ",
                moduleName = moduleName,
                spec = spec,
                variables = mapOf(DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "5"),
                todayStr = today
            ).isEmpty()
        )
        val onlyLesson = DevelopmentModuleEvidenceBridge.proposedRefs(
            moduleId = moduleId,
            moduleName = moduleName,
            spec = spec,
            variables = mapOf(
                DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "lesson_1" to "1",
                DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "not-a-number"
            ),
            todayStr = today
        )
        assertEquals(1, onlyLesson.size)
        assertTrue(onlyLesson.single().evidenceId.contains("_lesson_"))
    }

    @Test
    fun applyRefsRoundTripsThroughGrowthEvidenceWithoutDuplicates() {
        val vars = mapOf(
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "lesson_1" to "1",
            DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "2"
        )
        val refs = DevelopmentModuleEvidenceBridge.proposedRefs(
            moduleId = moduleId,
            moduleName = moduleName,
            spec = spec,
            variables = vars,
            todayStr = today
        )
        val state = DevelopmentModuleEvidenceBridge.applyRefs(AppState(), refs)
        val ids = refs.map { it.evidenceId }.toSet()

        val linked = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(
            state = state,
            isUnlocked = true,
            todayStr = today,
            developmentModuleIds = setOf(moduleId)
        ).entriesByType.values.flatten().filter { it.id in ids }
        assertEquals(2, linked.size)
        assertTrue(linked.all { !it.isSourceMissing })
        assertTrue(linked.all { it.sourceDisplayLabel == "Development module record linked" })
        assertTrue(linked.all { it.sourceRecordType == DevelopmentModuleEvidenceBridge.SOURCE_TYPE })

        // Re-applying the same refs replaces by id rather than duplicating.
        val reapplied = DevelopmentModuleEvidenceBridge.applyRefs(state, refs)
        val afterReapply = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(
            state = reapplied,
            isUnlocked = true,
            todayStr = today,
            developmentModuleIds = setOf(moduleId)
        ).entriesByType.values.flatten().filter { it.id in ids }
        assertEquals(2, afterReapply.size)

        // Deleting the module leaves evidence readable but honestly marked unavailable.
        val afterDelete = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(
            state = state,
            isUnlocked = true,
            todayStr = today,
            developmentModuleIds = emptySet()
        ).entriesByType.values.flatten().filter { it.id in ids }
        assertEquals(2, afterDelete.size)
        assertTrue(afterDelete.all { it.isSourceMissing })
        assertFalse(afterDelete.any { it.sourceDisplayLabel.contains("linked") })
    }
}
