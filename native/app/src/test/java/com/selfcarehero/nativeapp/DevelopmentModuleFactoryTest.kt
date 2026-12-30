package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class DevelopmentModuleFactoryTest {

    @Test
    fun everyTemplateProducesContractValidPackage() {
        DevelopmentModuleFactory.templates.forEach { template ->
            val pkg = DevelopmentModuleFactory.createPackage(
                displayName = "Template ${template.id}",
                templateId = template.id
            )
            val report = DevelopmentModuleContract.validate(pkg)
            assertTrue("template ${template.id} must be valid: ${report.issues}", report.valid)
            assertEquals("development_module", pkg.kind)
            assertTrue(pkg.pluginId.startsWith(DevelopmentModuleContract.DEVMOD_ID_PREFIX))
            assertNotNull(pkg.developmentModule)
            assertEquals(pkg.developmentModule?.landingScreenId, pkg.screens.first().id)
        }
    }

    @Test
    fun blankTemplateIsMinimalValid() {
        val pkg = DevelopmentModuleFactory.createPackage("Blank", DevelopmentModuleFactory.TEMPLATE_BLANK)
        val report = DevelopmentModuleContract.validate(pkg)
        assertTrue(report.issues.toString(), report.valid)
        assertTrue(pkg.developmentModule?.skills?.isEmpty() == true)
        assertTrue(pkg.developmentModule?.subdomains?.isEmpty() == true)
    }

    @Test
    fun slugifyHandlesNamesAndBlanks() {
        assertEquals("public_speaking_studio", DevelopmentModuleFactory.slugify("Public Speaking Studio!"))
        assertEquals("module", DevelopmentModuleFactory.slugify("   "))
        val pkg = DevelopmentModuleFactory.createPackage("!!!", DevelopmentModuleFactory.TEMPLATE_BLANK)
        assertEquals("devmod_module", pkg.pluginId)
    }

    @Test
    fun explicitPluginIdIsHonored() {
        val pkg = DevelopmentModuleFactory.createPackage(
            displayName = "X",
            templateId = DevelopmentModuleFactory.TEMPLATE_BLANK,
            pluginId = "devmod_custom_id"
        )
        assertEquals("devmod_custom_id", pkg.pluginId)
    }

    @Test
    fun stampedPackageRoundTripsThroughStrictImport() {
        val pkg = DevelopmentModuleFactory.createPackage(
            "Public Speaking Studio",
            DevelopmentModuleFactory.TEMPLATE_COURSE_STYLE
        )
        assertTrue(pkg.packageSha256.length == 64)
        val json = PluginWorkspaceV2Json.strict.encodeToString(ExtensionPackageV3.serializer(), pkg)
        assertTrue(json.contains("\"developmentModule\""))
        val imported = ExtensionPlatformV3Validator.parseAndValidateImportJson(json)
        assertTrue("import must succeed: ${imported.exceptionOrNull()}", imported.isSuccess)
        val (parsed, report) = imported.getOrThrow()
        assertTrue(report.valid)
        assertEquals(pkg.pluginId, parsed.pluginId)
        assertEquals(pkg.developmentModule?.skills?.size, parsed.developmentModule?.skills?.size)
    }

    @Test
    fun installOrUpdateActivatesModuleAndSetEnabledPauses() {
        val store = ExtensionPlatformV3Store(Files.createTempDirectory("cairn_devmod_factory_").toFile())
        val pkg = DevelopmentModuleFactory.createPackage(
            "Practice Studio",
            DevelopmentModuleFactory.TEMPLATE_PRACTICE_TRACKER
        )
        val install = store.installOrUpdate(pkg, pkg.requestedCapabilities, pkg.placements)
        assertTrue("install must succeed: ${install.exceptionOrNull()}", install.isSuccess)

        val modules = store.listInstalled().filter { it.kind == "development_module" }
        assertEquals(1, modules.size)
        assertTrue(modules.first().enabled)
        assertEquals(ExtensionPlatformV3Store.STATE_ENABLED, modules.first().lifecycleState)

        val pause = store.setEnabled(pkg.pluginId, false)
        assertTrue(pause.isSuccess)
        val paused = store.listInstalled().first { it.pluginId == pkg.pluginId }
        assertFalse(paused.enabled)
        assertEquals(ExtensionPlatformV3Store.STATE_DISABLED, paused.lifecycleState)

        val loaded = store.loadPackage(pkg.pluginId)
        assertNotNull(loaded)
        assertEquals(1, loaded?.collections?.size)
        assertEquals("practice_log", loaded?.collections?.first()?.id)
    }

    @Test
    fun publicSpeakingShowcaseMatchesSessionI6Counts() {
        val pkg = DevelopmentModuleFactory.createPackage(
            "Public Speaking Studio",
            DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
        )
        val spec = pkg.developmentModule!!
        assertEquals(3, spec.subdomains.size)
        assertEquals(6, spec.skills.size)
        assertEquals(2, spec.milestones.size)
        assertEquals(8, spec.lessons.size)
        assertEquals(4, spec.exercises.size)
        assertEquals(2, spec.scenarios.size)
        assertEquals(2, spec.assessments.size)
        assertEquals(1, spec.routines.size)
        assertTrue(spec.exercises.all { it.kind == "choice" })
        assertTrue(spec.exercises.all { it.options.count { o -> o.correct } == 1 })
        // Every activity skill link resolves.
        val skillIds = spec.skills.map { it.id }.toSet()
        spec.lessons.forEach { assertTrue(it.skillId != null && it.skillId in skillIds) }
        spec.exercises.forEach { assertTrue(it.skillId != null && it.skillId in skillIds) }
        // Practice-log collection present for the acceptance module.
        assertTrue(pkg.collections.any { it.id == "practice_log" })
        // And the whole package still passes the full contract.
        assertTrue(DevelopmentModuleContract.validate(pkg).valid)
    }

    @Test
    fun structuredTemplatesHaveResolvableReferences() {
        listOf(
            DevelopmentModuleFactory.TEMPLATE_SKILL_BUILDER,
            DevelopmentModuleFactory.TEMPLATE_PRACTICE_TRACKER,
            DevelopmentModuleFactory.TEMPLATE_COURSE_STYLE,
            DevelopmentModuleFactory.TEMPLATE_REFLECTION_JOURNAL
        ).forEach { templateId ->
            val spec = DevelopmentModuleFactory.createPackage("T", templateId).developmentModule!!
            val skillIds = spec.skills.map { it.id }.toSet()
            spec.subdomains.forEach { sub ->
                sub.skillIds.forEach { assertTrue("$templateId/${sub.id}", it in skillIds) }
            }
            spec.milestones.forEach { m ->
                m.requiredSkillIds.forEach { assertTrue("$templateId/${m.id}", it in skillIds) }
            }
        }
    }
}
