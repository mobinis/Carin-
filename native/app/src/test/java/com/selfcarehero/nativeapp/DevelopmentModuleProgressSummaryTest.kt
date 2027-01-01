package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleAssessment
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleAssessmentScale
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleExercise
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleProgress
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleRoutine
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PDM-T3 progress summary: counts only declared manifest activities and
 * treats unassessed/blank values as absent.
 */
class DevelopmentModuleProgressSummaryTest {

    private fun minimalSpec(
        lessons: List<DevelopmentModuleLesson> = emptyList(),
        exercises: List<DevelopmentModuleExercise> = emptyList(),
        assessments: List<DevelopmentModuleAssessment> = emptyList(),
        routines: List<DevelopmentModuleRoutine> = emptyList()
    ) = DevelopmentModuleSpec(
        name = "Test Module",
        iconName = "layers",
        accentCategory = "learning",
        landingScreenId = "landing",
        lessons = lessons,
        exercises = exercises,
        assessments = assessments,
        routines = routines
    )

    @Test
    fun showcaseSummaryCountsOnlyDeclaredActivities() {
        val spec = DevelopmentModuleFactory.createPackage(
            "Public Speaking Studio",
            DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
        ).developmentModule!!
        val openReflectionIds = spec.exercises.filter { it.kind == "open_reflection" }.map { it.id }

        val empty = DevelopmentModuleProgress.summarize(spec, emptyMap())
        assertEquals(8, empty.lessonsTotal)
        assertEquals(0, empty.lessonsDone)
        assertEquals(0, empty.reflectionsSaved)
        assertEquals(spec.assessments.size, empty.assessmentsTotal)
        assertEquals(0, empty.assessmentsCompleted)
        assertEquals(0, empty.practiceReps)
        assertFalse(empty.hasAnyProgress)
        assertEquals(0f, empty.lessonFraction, 0.0001f)

        val vars = buildMap {
            spec.lessons.forEach { put(DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + it.id, "1") }
            openReflectionIds.forEach { put(DevelopmentModuleProgress.KEY_REFLECTION_PREFIX + it, "saved reflection") }
            spec.assessments.forEach {
                put(DevelopmentModuleProgress.KEY_ASSESSMENT_PREFIX + it.id, "scale_1:4")
            }
            put(DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL, "12")
            // Unknown/stale keys must never inflate progress.
            put(DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "ghost", "1")
            put(DevelopmentModuleProgress.KEY_REFLECTION_PREFIX + "ghost", "should not count")
            put(DevelopmentModuleProgress.KEY_ASSESSMENT_PREFIX + "ghost", "scale_1:5")
        }
        val full = DevelopmentModuleProgress.summarize(spec, vars)
        assertEquals(8, full.lessonsDone)
        assertEquals(openReflectionIds.size, full.reflectionsSaved)
        assertEquals(spec.assessments.size, full.assessmentsCompleted)
        assertEquals(12, full.practiceReps)
        assertTrue(full.hasAnyProgress)
        assertEquals(1f, full.lessonFraction, 0.0001f)
    }

    @Test
    fun summaryTreatsBlankMalformedAndNegativeValuesAsAbsent() {
        val spec = minimalSpec(
            lessons = listOf(
                DevelopmentModuleLesson(id = "l1", title = "One"),
                DevelopmentModuleLesson(id = "l2", title = "Two")
            ),
            exercises = listOf(
                DevelopmentModuleExercise(id = "r1", title = "Reflect", kind = "open_reflection"),
                DevelopmentModuleExercise(id = "c1", title = "Choice", kind = "choice")
            ),
            assessments = listOf(
                DevelopmentModuleAssessment(
                    id = "a1",
                    title = "Check-in",
                    scales = listOf(DevelopmentModuleAssessmentScale(id = "s1", label = "Confidence"))
                )
            ),
            routines = listOf(DevelopmentModuleRoutine(id = "p1", title = "Practice"))
        )
        val vars = mapOf(
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "l1" to "1",
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "l2" to "0",
            DevelopmentModuleProgress.KEY_REFLECTION_PREFIX + "r1" to "   ",
            DevelopmentModuleProgress.KEY_REFLECTION_PREFIX + "c1" to "choice exercises are not reflections",
            DevelopmentModuleProgress.KEY_ASSESSMENT_PREFIX + "a1" to "",
            DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "-5",
            DevelopmentModuleProgress.KEY_PRACTICE_LOG to ""
        )
        val partial = DevelopmentModuleProgress.summarize(spec, vars)
        assertEquals(1, partial.lessonsDone)
        assertEquals(0, partial.reflectionsSaved)
        assertEquals(0, partial.assessmentsCompleted)
        assertEquals(0, partial.practiceReps)
        assertTrue(partial.hasAnyProgress)
        assertEquals(0.5f, partial.lessonFraction, 0.0001f)

        val malformed = DevelopmentModuleProgress.summarize(
            spec,
            mapOf(
                DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "not-a-number",
                DevelopmentModuleProgress.KEY_PRACTICE_LOG to "1:3;"
            )
        )
        assertEquals(0, malformed.practiceReps)
        assertTrue("a practice log entry counts as activity even if total is malformed", malformed.hasAnyProgress)
    }

    @Test
    fun nextActionLabelPointsAtNextIncompleteStepWithoutScores() {
        val spec = DevelopmentModuleFactory.createPackage(
            "Public Speaking Studio",
            DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
        ).developmentModule!!
        assertEquals(
            "Next lesson: ${spec.lessons.first().title}",
            DevelopmentModuleProgress.nextActionLabel(spec, emptyMap())
        )
        val allButFirst = spec.lessons.drop(1).associate {
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + it.id to "1"
        }
        assertEquals(
            "Next lesson: ${spec.lessons.first().title}",
            DevelopmentModuleProgress.nextActionLabel(spec, allButFirst)
        )
        val allLessons = spec.lessons.associate {
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + it.id to "1"
        }
        assertEquals(
            "Next: ${spec.assessments.first().title}",
            DevelopmentModuleProgress.nextActionLabel(spec, allLessons)
        )
        val allAssessed = spec.assessments.associate {
            DevelopmentModuleProgress.KEY_ASSESSMENT_PREFIX + it.id to "s1:4"
        }
        assertEquals(
            "Next: log a practice session",
            DevelopmentModuleProgress.nextActionLabel(spec, allLessons + allAssessed)
        )
        val bare = minimalSpec(lessons = listOf(DevelopmentModuleLesson(id = "l1", title = "One")))
        assertEquals(
            "Next lesson: One",
            DevelopmentModuleProgress.nextActionLabel(bare, emptyMap())
        )
        assertEquals(
            "Review module",
            DevelopmentModuleProgress.nextActionLabel(bare, mapOf(DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "l1" to "1"))
        )
    }

    @Test
    fun evidenceTiersSeparateExposurePracticeProficiencyAndNeverInferMastery() {
        val spec = minimalSpec(
            lessons = listOf(
                DevelopmentModuleLesson(id = "l1", title = "One"),
                DevelopmentModuleLesson(id = "l2", title = "Two")
            ),
            exercises = listOf(
                DevelopmentModuleExercise(id = "r1", title = "Reflect", kind = "open_reflection")
            ),
            assessments = listOf(
                DevelopmentModuleAssessment(
                    id = "a1",
                    title = "Check-in",
                    scales = listOf(DevelopmentModuleAssessmentScale(id = "s1", label = "Confidence"))
                )
            ),
            routines = listOf(DevelopmentModuleRoutine(id = "p1", title = "Practice"))
        )
        val empty = DevelopmentModuleProgress.evidenceTiers(spec, emptyMap())
        assertEquals(0, empty.exposure)
        assertEquals(0, empty.practice)
        assertEquals(0, empty.proficiency)
        assertEquals(0, empty.mastery)

        // One lesson done, one reflection saved, practice reps logged, assessment done.
        val vars = mapOf(
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "l1" to "1",
            DevelopmentModuleProgress.KEY_REFLECTION_PREFIX + "r1" to "I noticed a pattern.",
            DevelopmentModuleProgress.KEY_ASSESSMENT_PREFIX + "a1" to "s1:4",
            DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "9",
            // Stale keys must not inflate any tier.
            DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "ghost" to "1",
            DevelopmentModuleProgress.KEY_ASSESSMENT_PREFIX + "ghost" to "s1:5",
            "evidence_mastery" to "true"
        )
        val tiers = DevelopmentModuleProgress.evidenceTiers(spec, vars)
        assertEquals(1, tiers.exposure)
        assertEquals(2, tiers.practice)
        assertEquals(1, tiers.proficiency)
        assertEquals(0, tiers.mastery)

        val noRoutineSpec = minimalSpec(
            lessons = listOf(DevelopmentModuleLesson(id = "l1", title = "One"))
        )
        val logOnly = DevelopmentModuleProgress.evidenceTiers(
            noRoutineSpec,
            mapOf(
                DevelopmentModuleProgress.KEY_PRACTICE_LOG to "1:3;",
                DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "4"
            )
        )
        assertEquals(0, logOnly.practice)
        assertEquals(0, logOnly.exposure)
    }

    @Test
    fun summaryWithoutDeclaredActivitiesStaysZero() {
        val spec = minimalSpec()
        val summary = DevelopmentModuleProgress.summarize(
            spec,
            mapOf(
                DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + "ghost" to "1",
                DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL to "4"
            )
        )
        assertEquals(0, summary.lessonsTotal)
        assertEquals(0, summary.lessonsDone)
        assertEquals(0, summary.assessmentsTotal)
        assertEquals(0, summary.practiceReps)
        assertFalse(summary.hasAnyProgress)
        assertEquals(0f, summary.lessonFraction, 0.0001f)
    }
}
