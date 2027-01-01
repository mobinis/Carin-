package com.selfcarehero.nativeapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CrossSpaceDevelopmentModule
import com.selfcarehero.nativeapp.domain.CrossSpaceEdgeRecord
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.screens.studio.CrossSpaceLinksPanel
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * PDM-T4: the reusable non-module cross-space links panel must compose,
 * exclude the source record from its picker, add an edge through the host
 * callback, render the resolved other endpoint, and remove it.
 *
 * The host callbacks are fakes backed by an in-memory list so the test stays
 * on the composable contract (the real store/VM path is covered by
 * [CrossSpaceEdgeStoreTest] and CI instrumentation).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class CrossSpaceLinksPanelRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeEdgeHost {
        val edges = mutableListOf<CrossSpaceEdgeRecord>()
        val added = mutableListOf<List<String>>()
        val removed = mutableListOf<String>()

        suspend fun list(kind: String, id: String): List<CrossSpaceEdgeRecord> =
            edges.filter {
                (it.sourceKind == kind && it.sourceId == id) ||
                    (it.targetKind == kind && it.targetId == id)
            }

        suspend fun add(
            sourceKind: String,
            sourceId: String,
            targetKind: String,
            targetId: String,
            note: String
        ): Boolean {
            added += listOf(sourceKind, sourceId, targetKind, targetId, note)
            edges += CrossSpaceEdgeRecord(
                edgeId = "xse_${edges.size + 1}",
                sourceKind = sourceKind,
                sourceId = sourceId,
                targetKind = targetKind,
                targetId = targetId,
                createdAtEpochMs = 1_700_000_000_000L + edges.size,
                note = note
            )
            return true
        }

        fun remove(edgeId: String) {
            removed += edgeId
            edges.removeAll { it.edgeId == edgeId }
        }
    }

    @Test
    fun addLinkToModuleRendersResolvedEndpointAndRemoveUpdatesList() {
        val host = FakeEdgeHost()
        val state = AppState(
            connectedTasks = listOf(
                ConnectedTask(id = "t1", title = "Self task"),
                ConnectedTask(id = "t2", title = "Other task")
            )
        )
        val modules = listOf(
            CrossSpaceDevelopmentModule(id = "m1", name = "Speak Studio", enabled = true)
        )

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                CrossSpaceLinksPanel(
                    sourceKind = "task",
                    sourceId = "t1",
                    appState = state,
                    modules = modules,
                    onListEdges = host::list,
                    onAddEdge = host::add,
                    onRemoveEdge = host::remove
                )
            }
        }

        // Empty state + picker open.
        composeRule.onNodeWithText("No links yet. Connect this record to a module or another space by id — the linked record is never copied or changed.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Add link").performClick()
        composeRule.waitForIdle()

        // The source task itself must not be offered; the other task and module are.
        composeRule.onNodeWithText("Task: Self task").assertDoesNotExist()
        composeRule.onNodeWithText("Task: Other task").assertIsDisplayed()
        composeRule.onNodeWithText("Development Module: Speak Studio").assertIsDisplayed()

        // Pick the module candidate.
        composeRule.onNodeWithText("Development Module: Speak Studio").performClick()

        AsyncTestAwait.awaitCondition(timeoutMs = 10_000L, description = "add callback invoked") {
            host.added.isNotEmpty()
        }
        composeRule.waitForIdle()

        assertEquals(listOf("task", "t1", "dev_module", "m1", ""), host.added.single())
        // The persisted edge is reloaded and shown with the resolved module title.
        composeRule.onNodeWithText("Development Module · Speak Studio").assertIsDisplayed()

        // Remove it through the panel.
        composeRule.onNodeWithText("Remove").performClick()
        composeRule.waitForIdle()

        assertTrue(host.removed.contains("xse_1"))
        AsyncTestAwait.awaitCondition(timeoutMs = 5_000L, description = "edge row removed") {
            host.edges.isEmpty()
        }
        composeRule.onNodeWithText("Development Module · Speak Studio").assertDoesNotExist()
    }

    @Test
    fun existingIncidentEdgeRendersWithoutOpeningPicker() {
        val host = FakeEdgeHost()
        host.edges += CrossSpaceEdgeRecord(
            edgeId = "xse_existing",
            sourceKind = "dev_module",
            sourceId = "m9",
            targetKind = "task",
            targetId = "t7",
            createdAtEpochMs = 1L,
            note = "Practice this before Friday"
        )
        val modules = listOf(CrossSpaceDevelopmentModule(id = "m9", name = "Interview Prep"))

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                CrossSpaceLinksPanel(
                    sourceKind = "task",
                    sourceId = "t7",
                    appState = AppState(),
                    modules = modules,
                    onListEdges = host::list,
                    onAddEdge = host::add,
                    onRemoveEdge = host::remove
                )
            }
        }

        // Flush the LaunchedEffect that loads incident edges before asserting.
        composeRule.waitForIdle()
        AsyncTestAwait.drainMainLooper()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Development Module · Interview Prep").assertIsDisplayed()
        composeRule.onNodeWithText("Practice this before Friday").assertIsDisplayed()
        // Picker is collapsed by default; its candidate action is absent.
        composeRule.onNodeWithText("Cancel add link").assertDoesNotExist()
    }
}
