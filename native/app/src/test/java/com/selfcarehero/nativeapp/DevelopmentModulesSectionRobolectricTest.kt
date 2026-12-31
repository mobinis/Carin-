package com.selfcarehero.nativeapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesCard
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesController
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import kotlinx.coroutines.runBlocking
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
 * PDM-T2/T3 slice UI coverage: the Develop card must compose against a real
 * v3 store (Robolectric files), list an installed module, and pause/resume it.
 * Creation/persistence logic is also covered directly through the controller.
 * The create/detail Dialog flows are covered by CI instrumentation/Visual QA.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class DevelopmentModulesSectionRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private fun storeWithTempDir(): ExtensionPlatformV3Store {
        val dir = Files.createTempDirectory("cairn_devmod_ui_").toFile()
        return ExtensionPlatformV3Store(dir)
    }

    @Test
    fun cardShowsInstalledModuleAndPauseToggles() {
        val store = storeWithTempDir()
        val controller = DevelopmentModulesController(store)
        val pkg = DevelopmentModuleFactory.createPackage(
            "Visible Module",
            DevelopmentModuleFactory.TEMPLATE_SKILL_BUILDER
        )
        val install = store.installOrUpdate(pkg, pkg.requestedCapabilities, pkg.placements)
        assertTrue(install.isSuccess)

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                DevelopmentModulesCard(controller = controller)
            }
        }

        // Wait on plain controller state (looper-draining) before semantics,
        // because refresh() performs real file I/O on Dispatchers.IO.
        AsyncTestAwait.awaitCondition(timeoutMs = 15_000L, description = "card lists installed module") {
            controller.modules.any { it.name == "Visible Module" }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Visible Module").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pause module").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Pause module").performClick()

        // Wait on the UI-facing controller state, not just the store: the store
        // write completes before setPaused's refresh() reassigns modules, so a
        // store-only condition races the recomposition that swaps the label.
        AsyncTestAwait.awaitCondition(timeoutMs = 15_000L, description = "controller state shows module paused") {
            controller.modules.firstOrNull { it.pluginId == pkg.pluginId }?.enabled == false
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Resume module").assertIsDisplayed()
    }

    @Test
    fun controllerCreateModuleValidatesAndPersists() = runBlocking {
        val store = storeWithTempDir()
        val controller = DevelopmentModulesController(store)

        val ok = controller.createModule(
            "Robo Practice Module",
            DevelopmentModuleFactory.TEMPLATE_PRACTICE_TRACKER
        )
        assertTrue("createModule must succeed", ok)
        assertEquals(1, controller.modules.size)

        val pluginId = controller.modules.first().pluginId
        val loaded = store.loadPackage(pluginId)
        assertNotNull(loaded)
        val pkg = loaded!!
        val report = DevelopmentModuleContract.validate(pkg)
        assertTrue("persisted module must satisfy contract: ${report.issues}", report.valid)
        assertEquals(1, pkg.collections.size)
        assertEquals("practice_log", pkg.collections.first().id)
    }

    @Test
    fun controllerCreatesPublicSpeakingShowcaseWithActivities() = runBlocking {
        val store = storeWithTempDir()
        val controller = DevelopmentModulesController(store)

        val ok = controller.createModule(
            "Public Speaking Studio",
            DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
        )
        assertTrue("showcase createModule must succeed", ok)
        val pluginId = controller.modules.single().pluginId
        val pkg = store.loadPackage(pluginId)!!
        val spec = pkg.developmentModule!!
        assertEquals(8, spec.lessons.size)
        assertEquals(4, spec.exercises.size)
        assertEquals(2, spec.scenarios.size)

        // Progress persistence round-trips through module state.
        val progress = controller.setLessonDone(pluginId, "lesson_1", true)
        assertTrue(progress?.isLessonDone("lesson_1") == true)
        val reloaded = controller.loadProgress(pluginId)
        assertTrue(reloaded.isLessonDone("lesson_1"))
        val afterReps = controller.logPracticeReps(pluginId, 3)
        assertEquals(3, afterReps?.practiceReps)
    }
}
