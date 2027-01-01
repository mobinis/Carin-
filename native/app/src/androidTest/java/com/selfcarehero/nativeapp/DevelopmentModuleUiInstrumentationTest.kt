package com.selfcarehero.nativeapp

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesCard
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesController
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * PDM-T2/PDM-T3 device instrumentation: the guided module wizard and the
 * manifest-driven module surface must work on a real Android runtime against
 * the real v3 store, including dark mode at an enlarged font scale.
 */
@RunWith(AndroidJUnit4::class)
class DevelopmentModuleUiInstrumentationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val baseDir: File by lazy {
        File(targetContext.cacheDir, "devmod_instr_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun cleanUp() {
        runCatching { baseDir.deleteRecursively() }
    }

    private fun scrollAndClick(text: String) {
        val node = composeRule.onNodeWithText(text)
        runCatching { node.performScrollTo() }
        node.performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun wizardCreatesModuleAndPersistsValidPackage() {
        val store = ExtensionPlatformV3Store(baseDir)
        val controller = DevelopmentModulesController(store)

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                DevelopmentModulesCard(controller = controller)
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Add Development Module")
                .fetchSemanticsNodes().isNotEmpty()
        }
        scrollAndClick("Add Development Module")
        // Step 0 Template -> Step 1 Identity.
        scrollAndClick("Next")
        composeRule.onNodeWithText("Module name").performTextInput("Instrumented Studio")
        composeRule.waitForIdle()
        scrollAndClick("Next")
        // Step 2 Purpose -> 3 Activities -> 4 Tracking -> 5 Privacy -> 6 Review.
        scrollAndClick("Next")
        scrollAndClick("Next")
        scrollAndClick("Next")
        scrollAndClick("Next")
        scrollAndClick("Continue")
        scrollAndClick("Create module")

        composeRule.waitUntil(timeoutMillis = 15_000L) {
            controller.modules.any { it.name == "Instrumented Studio" }
        }
        val pluginId = controller.modules.first { it.name == "Instrumented Studio" }.pluginId
        val pkg = store.loadPackage(pluginId)
        assertNotNull("created module package must be persisted", pkg)
        val report = DevelopmentModuleContract.validate(pkg!!)
        assertTrue(
            "created module must satisfy contract: ${report.issues.filter { it.severity == "error" }}",
            report.valid
        )
    }

    @Test
    fun moduleCardAndDetailRenderInDarkModeAtLargeFontScale() {
        val store = ExtensionPlatformV3Store(baseDir)
        val controller = DevelopmentModulesController(store)
        val pkg = DevelopmentModuleFactory.createPackage(
            displayName = "Dark Studio",
            templateId = DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
        )
        assertTrue(store.installOrUpdate(pkg, pkg.requestedCapabilities, pkg.placements).isSuccess)

        val baseDensity = targetContext.resources.displayMetrics.density
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(baseDensity, fontScale = 1.5f)) {
                SelfCareHeroNativeTheme(isDarkMode = true) {
                    DevelopmentModulesCard(controller = controller)
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000L) {
            controller.modules.any { it.name == "Dark Studio" }
        }
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Dark Studio").fetchSemanticsNodes().isNotEmpty()
        }
        scrollAndClick("Dark Studio")

        // Dedicated landing must compose at 150% font scale and route into the
        // progress/evidence section screen.
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("Open progress & evidence").fetchSemanticsNodes().isNotEmpty()
        }
        scrollAndClick("Open progress & evidence")
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("Evidence by tier").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Mastery 0").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun dedicatedScreensCompleteLessonExerciseAndPracticeUnderReducedMotion() {
        val store = ExtensionPlatformV3Store(baseDir)
        val controller = DevelopmentModulesController(store)
        val pkg = DevelopmentModuleFactory.createPackage(
            DevelopmentModuleFactory.BuilderConfig(
                displayName = "Screen Flow Studio",
                templateId = DevelopmentModuleFactory.TEMPLATE_SKILL_BUILDER,
                customLessons = listOf(
                    com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson(
                        id = "lesson_1",
                        title = "First lesson",
                        body = "Read this once.",
                        durationMinutes = 5
                    )
                ),
                customExercises = listOf(
                    com.selfcarehero.nativeapp.plugins.DevelopmentModuleExercise(
                        id = "exercise_1",
                        title = "Private reflection",
                        kind = "open_reflection",
                        prompt = "What did you notice?"
                    )
                ),
                customRoutines = listOf(
                    com.selfcarehero.nativeapp.plugins.DevelopmentModuleRoutine(
                        id = "routine_1",
                        title = "Daily drill",
                        cue = "Practice slowly",
                        timesPerWeek = 3,
                        durationMinutes = 10
                    )
                )
            )
        )
        assertTrue(store.installOrUpdate(pkg, pkg.requestedCapabilities, pkg.placements).isSuccess)

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false, tier4ReducedMotion = true) {
                DevelopmentModulesCard(controller = controller)
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000L) {
            controller.modules.any { it.name == "Screen Flow Studio" }
        }
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Screen Flow Studio").fetchSemanticsNodes().isNotEmpty()
        }
        scrollAndClick("Screen Flow Studio")

        // Landing renders section destinations built from the manifest.
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Open lessons").fetchSemanticsNodes().isNotEmpty()
        }
        scrollAndClick("Open lessons")
        scrollAndClick("Mark done")
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Completed").fetchSemanticsNodes().isNotEmpty()
        }

        scrollAndClick("Back to overview")
        scrollAndClick("Open exercises")
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Your reflection").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Your reflection").performTextInput("I noticed pacing matters.")
        composeRule.waitForIdle()
        scrollAndClick("Save reflection")

        scrollAndClick("Back to overview")
        scrollAndClick("Open practice")
        scrollAndClick("Log practice (+1)")
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Total reps: 1").fetchSemanticsNodes().isNotEmpty()
        }

        scrollAndClick("Back to overview")
        scrollAndClick("Open progress & evidence")
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Exposure 1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Practice 2").assertExists()
        composeRule.onNodeWithText("Mastery 0").assertExists()
    }
}
