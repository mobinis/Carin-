package com.selfcarehero.nativeapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CrossSpaceDevelopmentModule
import com.selfcarehero.nativeapp.domain.CrossSpaceEdgeStore
import com.selfcarehero.nativeapp.ui.screens.studio.CrossSpaceLinksPanel
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * PDM-T4 device instrumentation for the cross-space add-link flow.
 *
 * Unlike the JVM/Robolectric coverage, this drives the real Compose panel on
 * an Android runtime against the real file-backed [CrossSpaceEdgeStore]
 * (atomic JSON under `cairn_cross_space_edges/`), verifying add -> persist ->
 * resolved label -> remove end to end. The module catalog is injected directly
 * (no extension store/controller), keeping the test focused and hermetic.
 */
@RunWith(AndroidJUnit4::class)
class CrossSpaceLinksInstrumentationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val baseDir: File by lazy {
        File(targetContext.cacheDir, "xse_instr_${System.nanoTime()}").apply { mkdirs() }
    }

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun cleanUp() {
        ioScope.cancel()
        runCatching { baseDir.deleteRecursively() }
    }

    @Test
    fun addLinkToModulePersistsToRealStoreAndRemoveDeletesIt() {
        val store = CrossSpaceEdgeStore(baseDir)
        val appState = AppState(
            connectedTasks = listOf(ConnectedTask(id = "it1", title = "Instrumented Task"))
        )
        val modules = listOf(
            CrossSpaceDevelopmentModule(id = "im1", name = "Instrumented Module", enabled = true)
        )

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                CrossSpaceLinksPanel(
                    sourceKind = "goal",
                    sourceId = "g_instr",
                    appState = appState,
                    modules = modules,
                    onListEdges = { kind, id ->
                        val edges = withContext(Dispatchers.IO) { store.edgesForEndpoint(kind, id) }
                        // Resume on Main before the panel writes Compose state:
                        // under the compose test frame clock the IO continuation
                        // can otherwise recompose on a DefaultDispatcher worker
                        // and trip CalledFromWrongThreadException (API 35).
                        withContext(Dispatchers.Main) { edges }
                    },
                    onAddEdge = { sourceKind, sourceId, targetKind, targetId, note ->
                        val saved = withContext(Dispatchers.IO) {
                            store.addEdge(
                                sourceKind = sourceKind,
                                sourceId = sourceId,
                                targetKind = targetKind,
                                targetId = targetId,
                                note = note
                            ).isSuccess
                        }
                        withContext(Dispatchers.Main) { saved }
                    },
                    onRemoveEdge = { edgeId ->
                        // Mirror the production VM helper: disk writes happen
                        // on IO, never on the main thread.
                        ioScope.launch { store.removeEdge(edgeId) }
                    }
                )
            }
        }

        // Open the picker and choose the module candidate.
        composeRule.onNodeWithText("Add link").assertIsDisplayed()
        composeRule.onNodeWithText("Add link").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Development Module: Instrumented Module")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Development Module: Instrumented Module").performClick()

        // The panel reloads from the real store and shows the resolved endpoint.
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Development Module · Instrumented Module")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // The edge was actually persisted to disk with the right endpoints.
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            store.listEdges().size == 1
        }
        val persisted = store.listEdges().single()
        assertEquals("goal", persisted.sourceKind)
        assertEquals("g_instr", persisted.sourceId)
        assertEquals("dev_module", persisted.targetKind)
        assertEquals("im1", persisted.targetId)
        assertTrue(File(baseDir, "cairn_cross_space_edges/edges.json").exists())

        // Remove through the UI and confirm the store file reflects deletion.
        composeRule.onNodeWithText("Remove").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            store.listEdges().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Development Module · Instrumented Module")
                .fetchSemanticsNodes().isEmpty()
        }
    }
}
