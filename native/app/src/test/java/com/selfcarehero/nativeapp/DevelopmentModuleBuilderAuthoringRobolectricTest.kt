package com.selfcarehero.nativeapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesCard
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesController
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.file.Files

/**
 * PDM-T2 authoring slice: the builder wizard must allow adding/editing
 * structure (skills, milestones) and activity items (lessons, exercises,
 * scenarios, self-assessments, routines), and the created module must persist
 * those edits and still satisfy the development-module contract.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class DevelopmentModuleBuilderAuthoringRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private fun scrollAndClick(text: String) {
        val node = composeRule.onNodeWithText(text)
        runCatching { node.performScrollTo() }
        node.performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun wizardAuthorsStructureAndActivitiesAndPersistsValidModule() {
        val dir = Files.createTempDirectory("cairn_devmod_author_").toFile()
        val store = ExtensionPlatformV3Store(dir)
        val controller = DevelopmentModulesController(store)

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                DevelopmentModulesCard(controller = controller)
            }
        }

        scrollAndClick("Add Development Module")
        // Step 0 Template (Blank default) -> Step 1 Identity.
        scrollAndClick("Next")
        composeRule.onNodeWithText("Module name").performTextInput("Authored Module")
        composeRule.waitForIdle()
        scrollAndClick("Next")

        // Step 2 Purpose/Structure: add a skill and a milestone.
        scrollAndClick("Add skill")
        composeRule.onNodeWithText("New skill").assertIsDisplayed()
        scrollAndClick("Add milestone")
        composeRule.onNodeWithText("New milestone").assertIsDisplayed()
        scrollAndClick("Next")

        // Step 3 Activities: add one item of each type and rename the lesson.
        scrollAndClick("Add lesson")
        composeRule.onNodeWithText("New lesson").performTextReplacement("Authored Lesson")
        composeRule.waitForIdle()
        scrollAndClick("Add exercise")
        composeRule.onNodeWithText("New reflection exercise").assertIsDisplayed()
        scrollAndClick("Add scenario")
        composeRule.onNodeWithText("New scenario").assertIsDisplayed()
        scrollAndClick("Add self-assessment")
        composeRule.onNodeWithText("New self-assessment").assertIsDisplayed()
        scrollAndClick("Add practice routine")
        composeRule.onNodeWithText("New practice routine").assertIsDisplayed()
        scrollAndClick("Next")

        // Steps 4 Tracking -> 5 Privacy -> 6 Review -> 7 Create.
        scrollAndClick("Next")
        scrollAndClick("Next")
        scrollAndClick("Next")
        // Step 6's primary button is labelled "Continue", not "Next".
        scrollAndClick("Continue")
        scrollAndClick("Create module")

        AsyncTestAwait.awaitCondition(timeoutMs = 15_000L, description = "authored module persisted") {
            controller.modules.any { it.name == "Authored Module" }
        }
        val pluginId = controller.modules.first { it.name == "Authored Module" }.pluginId
        val pkg = store.loadPackage(pluginId)
        assertNotNull(pkg)
        val spec = pkg!!.developmentModule
        assertNotNull(spec)
        val report = DevelopmentModuleContract.validate(pkg)
        assertTrue(report.issues.filter { it.severity == "error" }.joinToString { it.headline }, report.valid)
        assertEquals(listOf("New skill"), spec!!.skills.map { it.name })
        assertEquals(listOf("New milestone"), spec.milestones.map { it.name })
        assertEquals(listOf("Authored Lesson"), spec.lessons.map { it.title })
        assertEquals(listOf("open_reflection"), spec.exercises.map { it.kind })
        assertEquals(listOf("New scenario"), spec.scenarios.map { it.title })
        assertEquals(listOf("New self-assessment"), spec.assessments.map { it.title })
        assertEquals(listOf("New practice routine"), spec.routines.map { it.title })
    }
}
