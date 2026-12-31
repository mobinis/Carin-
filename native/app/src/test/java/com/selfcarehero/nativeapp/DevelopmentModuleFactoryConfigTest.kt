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
}
