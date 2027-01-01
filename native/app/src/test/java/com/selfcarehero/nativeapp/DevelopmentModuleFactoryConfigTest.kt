package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevelopmentModuleFactoryConfigTest {

    @Test
    fun configBuilderProducesValidPackageAndRespectsActivityToggles() {
        val pkg = DevelopmentModuleFactory.createPackage(
            DevelopmentModuleFactory.BuilderConfig(
                displayName = "My Speaking",
                templateId = DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING,
                purpose = "Practice talks",
                focusArea = "presentations",
                includeLessons = true,
                includeExercises = false,
                includeScenarios = true,
                includeAssessments = false,
                includeRoutines = true,
                includePracticeLog = true,
                searchIndexed = false,
                aiAccess = false
            )
        )
        val report = DevelopmentModuleContract.validate(pkg)
        assertTrue(report.issues.filter { it.severity == "error" }.joinToString { it.headline }, report.valid)
        val spec = pkg.developmentModule!!
        assertTrue(spec.lessons.isNotEmpty())
        assertTrue(spec.exercises.isEmpty())
        assertTrue(spec.scenarios.isNotEmpty())
        assertTrue(spec.assessments.isEmpty())
        assertTrue(spec.routines.isNotEmpty())
        assertFalse(spec.aiAccess)
        assertFalse(spec.searchIndexed)
        assertEquals("Practice talks", spec.description)
    }

    @Test
    fun aiAccessConfigAddsScopedReadCapability() {
        val pkg = DevelopmentModuleFactory.createPackage(
            DevelopmentModuleFactory.BuilderConfig(
                displayName = "AI Module",
                templateId = DevelopmentModuleFactory.TEMPLATE_SKILL_BUILDER,
                aiAccess = true
            )
        )
        assertTrue(pkg.requestedCapabilities.contains("cairn.read.development_modules"))
        val report = DevelopmentModuleContract.validate(pkg)
        assertTrue(report.valid)
    }

    @Test
    fun defaultContentExposesTemplateSeedsAndAuthoringOverridesFilterRemovedSkillLinks() {
        assertEquals(8, DevelopmentModuleFactory.defaultContent(DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING).lessons.size)
        assertTrue(DevelopmentModuleFactory.defaultContent(DevelopmentModuleFactory.TEMPLATE_BLANK).lessons.isEmpty())

        val skill = com.selfcarehero.nativeapp.plugins.DevelopmentModuleSkill(
            id = "skill_custom_1",
            name = "Custom Skill"
        )
        val milestone = com.selfcarehero.nativeapp.plugins.DevelopmentModuleMilestone(
            id = "milestone_custom_1",
            name = "Custom Milestone",
            requiredSkillIds = listOf("skill_fundamentals", "skill_custom_1"),
            requiredEvidenceCount = 2
        )
        val pkg = DevelopmentModuleFactory.createPackage(
            DevelopmentModuleFactory.BuilderConfig(
                displayName = "Authored Module",
                templateId = DevelopmentModuleFactory.TEMPLATE_SKILL_BUILDER,
                customSkills = listOf(skill),
                customMilestones = listOf(milestone),
                customLessons = listOf(
                    com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson(
                        id = "lesson_custom_1",
                        title = "Authored Lesson"
                    )
                )
            )
        )
        val report = DevelopmentModuleContract.validate(pkg)
        assertTrue(report.issues.filter { it.severity == "error" }.joinToString { it.headline }, report.valid)
        val spec = pkg.developmentModule!!
        assertEquals(listOf("skill_custom_1"), spec.skills.map { it.id })
        assertEquals(listOf("skill_custom_1"), spec.milestones.single().requiredSkillIds)
        assertTrue("removed skills must be filtered from template subdomains", spec.subdomains.all { it.skillIds.isEmpty() })
        assertEquals(listOf("lesson_custom_1"), spec.lessons.map { it.id })
    }

    @Test
    fun customAuthoredActivityItemsProduceValidContractPackage() {
        val defaults = DevelopmentModuleFactory.defaultContent(DevelopmentModuleFactory.TEMPLATE_BLANK)
        val pkg = DevelopmentModuleFactory.createPackage(
            DevelopmentModuleFactory.BuilderConfig(
                displayName = "Authored Activities",
                templateId = DevelopmentModuleFactory.TEMPLATE_BLANK,
                customLessons = defaults.lessons + com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson(
                    id = "lesson_custom_1",
                    title = "My lesson"
                ),
                customExercises = defaults.exercises + com.selfcarehero.nativeapp.plugins.DevelopmentModuleExercise(
                    id = "exercise_custom_1",
                    title = "My reflection",
                    kind = "open_reflection",
                    prompt = "What did you notice?"
                ),
                customScenarios = defaults.scenarios + com.selfcarehero.nativeapp.plugins.DevelopmentModuleScenario(
                    id = "scenario_custom_1",
                    title = "My scenario",
                    turns = listOf(
                        com.selfcarehero.nativeapp.plugins.DevelopmentModuleScenarioTurn(
                            id = "turn_1",
                            prompt = "What would you do next?",
                            options = listOf(
                                com.selfcarehero.nativeapp.plugins.DevelopmentModuleActivityOption(
                                    id = "option_1",
                                    text = "Pause and respond calmly",
                                    qualityLabel = "strong"
                                ),
                                com.selfcarehero.nativeapp.plugins.DevelopmentModuleActivityOption(
                                    id = "option_2",
                                    text = "Try a different approach",
                                    qualityLabel = "okay"
                                )
                            )
                        )
                    )
                ),
                customAssessments = defaults.assessments + com.selfcarehero.nativeapp.plugins.DevelopmentModuleAssessment(
                    id = "assessment_custom_1",
                    title = "My self-assessment",
                    kind = "periodic",
                    scales = listOf(
                        com.selfcarehero.nativeapp.plugins.DevelopmentModuleAssessmentScale(
                            id = "scale_1",
                            label = "Confidence"
                        )
                    )
                ),
                customRoutines = defaults.routines + com.selfcarehero.nativeapp.plugins.DevelopmentModuleRoutine(
                    id = "routine_custom_1",
                    title = "My routine"
                )
            )
        )
        val report = DevelopmentModuleContract.validate(pkg)
        assertTrue(report.issues.filter { it.severity == "error" }.joinToString { it.headline }, report.valid)
        val spec = pkg.developmentModule!!
        assertEquals(listOf("lesson_custom_1"), spec.lessons.map { it.id })
        assertEquals(listOf("exercise_custom_1"), spec.exercises.map { it.id })
        assertEquals(listOf("scenario_custom_1"), spec.scenarios.map { it.id })
        assertEquals(listOf("assessment_custom_1"), spec.assessments.map { it.id })
        assertEquals(listOf("routine_custom_1"), spec.routines.map { it.id })
    }

    @Test
    fun disabledActivityToggleOverridesCustomItemsWithEmptyList() {
        val pkg = DevelopmentModuleFactory.createPackage(
            DevelopmentModuleFactory.BuilderConfig(
                displayName = "Toggle Off",
                templateId = DevelopmentModuleFactory.TEMPLATE_BLANK,
                includeLessons = false,
                customLessons = listOf(
                    com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson(
                        id = "lesson_custom_1",
                        title = "Hidden lesson"
                    )
                )
            )
        )
        assertTrue(DevelopmentModuleContract.validate(pkg).valid)
        assertTrue(pkg.developmentModule!!.lessons.isEmpty())
    }
}
