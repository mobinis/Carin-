package com.selfcarehero.nativeapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DevelopmentModuleApprovals
import com.selfcarehero.nativeapp.domain.DevelopmentModuleCanonicalLinks
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesCard
import com.selfcarehero.nativeapp.ui.screens.studio.DevelopmentModulesController
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun controllerLifecycleActionsPersistAcrossRecreate() = runBlocking {
        val store = storeWithTempDir()
        val controller = DevelopmentModulesController(store)
        assertTrue(controller.createModule("Alpha Module", DevelopmentModuleFactory.TEMPLATE_SKILL_BUILDER))
        assertTrue(controller.createModule("Beta Module", DevelopmentModuleFactory.TEMPLATE_SKILL_BUILDER))
        val alphaId = controller.modules.first { it.name == "Alpha Module" }.pluginId
        val betaId = controller.modules.first { it.name == "Beta Module" }.pluginId

        // Reorder: move the second visible module up and verify persistence.
        val visibleBefore = controller.visibleEntries.map { it.installed.pluginId }
        val second = visibleBefore[1]
        assertTrue(controller.moveModule(second, up = true))
        assertEquals(second, controller.modules.first().pluginId)

        controller.setPinned(alphaId, true)
        assertEquals(alphaId, controller.modules.first().pluginId)

        controller.setHidden(alphaId, true)
        assertTrue(controller.modules.none { it.pluginId == alphaId })
        assertTrue(controller.hiddenEntries.any { it.installed.pluginId == alphaId })

        // Fresh controller over the same store: layout flags survive recreate.
        val recreated = DevelopmentModulesController(store)
        recreated.refresh()
        assertTrue(recreated.hiddenEntries.any { it.installed.pluginId == alphaId })
        assertTrue(recreated.modules.none { it.pluginId == alphaId })
        assertTrue(recreated.modules.any { it.pluginId == betaId })

        recreated.setHidden(alphaId, false)
        assertTrue(recreated.modules.any { it.pluginId == alphaId })

        recreated.setArchived(alphaId, true)
        assertTrue(recreated.modules.none { it.pluginId == alphaId })
        assertTrue(recreated.archivedEntries.any { it.installed.pluginId == alphaId })
        assertFalse(store.listInstalled().first { it.pluginId == alphaId }.enabled)

        val afterArchive = DevelopmentModulesController(store)
        afterArchive.refresh()
        assertTrue(afterArchive.archivedEntries.any { it.installed.pluginId == alphaId })

        afterArchive.setArchived(alphaId, false)
        assertTrue(afterArchive.archivedEntries.none { it.installed.pluginId == alphaId })
        assertTrue(afterArchive.modules.any { it.pluginId == alphaId })
        // Restore keeps the paused state until the user resumes explicitly.
        assertFalse(store.listInstalled().first { it.pluginId == alphaId }.enabled)
        afterArchive.setPaused(alphaId, false)
        assertTrue(store.listInstalled().first { it.pluginId == alphaId }.enabled)
    }

    @Test
    fun pendingApprovalsAndLinkedRecordsRenderInCardAndDetailDialog() {
        val store = storeWithTempDir()
        val controller = DevelopmentModulesController(store)
        val pkg = DevelopmentModuleFactory.createPackage(
            "Linked Studio",
            DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
        )
        val install = store.installOrUpdate(pkg, pkg.requestedCapabilities, pkg.placements)
        assertTrue(install.isSuccess)
        val linkKey = DevelopmentModuleCanonicalLinks.runtimeLinkVariableKey("learn.resource", "lrn_1")!!
        val runtime = store.loadRuntimeState(pkg.pluginId, pkg)
        store.saveRuntimeState(
            runtime.copy(
                variables = runtime.variables + mapOf(
                    linkKey to "1",
                    "lesson_done_lesson_1" to "1"
                )
            )
        )
        val proposal = DevelopmentModuleApprovals.proposeRoutineTimeBlock(
            pluginId = pkg.pluginId,
            pluginName = pkg.name,
            routine = pkg.developmentModule!!.routines.first()
        )!!
        var approvedId: String? = null
        var registeredEvidenceCount = 0
        val appState = AppState(learnedItems = listOf(LearnedItem(id = "lrn_1", title = "Rule of three")))

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                DevelopmentModulesCard(
                    controller = controller,
                    appState = appState,
                    pendingActions = listOf(proposal),
                    onApproveAction = { approvedId = it },
                    onRejectAction = {},
                    onRegisterEvidence = { registeredEvidenceCount = it.size }
                )
            }
        }

        AsyncTestAwait.awaitCondition(timeoutMs = 15_000L, description = "card lists installed module") {
            controller.modules.any { it.name == "Linked Studio" }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pending approvals (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Approve").assertIsDisplayed().performClick()
        assertEquals(proposal.actionId, approvedId)

        composeRule.onNodeWithText("Linked Studio").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("Open links").fetchSemanticsNodes().isNotEmpty()
        }
        // Dedicated landing routes into a Links section screen.
        composeRule.onNodeWithText("Open links").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("Linked records").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Linked records").assertIsDisplayed()
        composeRule.onNodeWithText("Rule of three").assertIsDisplayed()

        // Back to the overview, then into the progress/evidence section.
        composeRule.onNodeWithText("Back to overview").performClick()
        composeRule.onNodeWithText("Open progress & evidence").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("Evidence by tier").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Evidence by tier").assertExists()
        composeRule.onNodeWithText("Exposure 1").assertExists()
        composeRule.onNodeWithText("Mastery 0").assertExists()
        composeRule.onNodeWithText("Sync to Growth Evidence").performScrollTo().performClick()
        assertTrue("evidence bridge callback must receive typed refs", registeredEvidenceCount > 0)
    }

    @Test
    fun controllerRenameDuplicateExportAndDeleteScopedToModule() = runBlocking {
        val store = storeWithTempDir()
        val controller = DevelopmentModulesController(store)
        assertTrue(controller.createModule("Original Studio", DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING))
        val originalId = controller.modules.single().pluginId
        assertTrue(controller.setLessonDone(originalId, "lesson_1", true)?.isLessonDone("lesson_1") == true)

        assertTrue(controller.renameModule(originalId, "Renamed Studio"))
        val renamedPkg = store.loadPackage(originalId)!!
        assertEquals("Renamed Studio", renamedPkg.name)
        assertEquals("Renamed Studio", renamedPkg.developmentModule!!.name)
        assertTrue(DevelopmentModuleContract.validate(renamedPkg).valid)
        // Progress survives the in-place rename (rollback snapshot + state merge).
        assertTrue(controller.loadProgress(originalId).isLessonDone("lesson_1"))

        val copyId = controller.duplicateModule(originalId)
        assertNotNull(copyId)
        assertTrue(copyId!!.startsWith(DevelopmentModuleContract.DEVMOD_ID_PREFIX))
        assertTrue(copyId != originalId)
        val copiedPkg = store.loadPackage(copyId)!!
        assertTrue(copiedPkg.name.contains("Copy"))
        assertFalse(copiedPkg.developmentModule!!.aiAccess)
        assertFalse(copiedPkg.developmentModule!!.searchIndexed)
        assertTrue(DevelopmentModuleContract.validate(copiedPkg).valid)
        // Duplicate starts fresh: no copied lesson completion.
        assertFalse(controller.loadProgress(copyId).isLessonDone("lesson_1"))

        val exported = controller.exportModuleJson(originalId)
        assertNotNull(exported)
        val importResult = ExtensionPlatformV3Validator.parseAndValidateImportJson(exported!!)
        assertTrue("exported JSON must pass strict import: ${importResult.exceptionOrNull()}", importResult.isSuccess)
        assertEquals(originalId, importResult.getOrThrow().first.pluginId)

        assertTrue(controller.createModule("Keep Module", DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING))
        val keepId = controller.modules.first { it.name == "Keep Module" }.pluginId
        controller.setLessonDone(keepId, "lesson_1", true)

        assertTrue(controller.deleteModule(originalId))
        assertNull(store.loadPackage(originalId))
        assertNull(controller.entryById(originalId))
        // Deleting one module leaves other module data intact; canonical records are external and untouched.
        assertNotNull(store.loadPackage(keepId))
        assertTrue(controller.loadProgress(keepId).isLessonDone("lesson_1"))
        assertEquals(2, controller.entries.size)
    }
}
