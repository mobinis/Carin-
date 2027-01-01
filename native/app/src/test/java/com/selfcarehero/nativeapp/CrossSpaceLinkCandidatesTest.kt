package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CrossSpaceDevelopmentModule
import com.selfcarehero.nativeapp.domain.CrossSpaceEdgeRecord
import com.selfcarehero.nativeapp.domain.CrossSpaceLinkCandidates
import com.selfcarehero.nativeapp.domain.CrossSpaceTargetKind
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PDM-T4: the "Link a record" picker only projects existing canonical items
 * across Plan/Learn/Vault by id. Nothing is copied or mutated.
 */
class CrossSpaceLinkCandidatesTest {

    @Test
    fun projectsCandidatesFromEachSupportedSpace() {
        val state = AppState(
            connectedTasks = listOf(ConnectedTask(id = "t1", title = "Draft talk", status = "todo")),
            connectedGoals = listOf(ConnectedGoal(id = "g1", title = "Speak clearly", progressPercent = 40)),
            timeBlocks = listOf(TimeBlockTask(id = "tb1", title = "Practice block", scheduledTime = "09:00")),
            learnedItems = listOf(LearnedItem(id = "l1", title = "Rule of three", masteryLevel = "solid")),
            fieldbookGuides = listOf(FieldbookGuide(id = "fb1", title = "Story spine")),
            curatedLibrary = CuratedLibraryState(
                resources = listOf(CuratedResourceRecord(id = "cr1", title = "TED guide", status = "saved"))
            )
        )
        val candidates = CrossSpaceLinkCandidates.fromState(state)
        val kinds = candidates.map { it.kind }.toSet()
        assertTrue(CrossSpaceTargetKind.TASK in kinds)
        assertTrue(CrossSpaceTargetKind.GOAL in kinds)
        assertTrue(CrossSpaceTargetKind.TIME_BLOCK in kinds)
        assertTrue(CrossSpaceTargetKind.LEARNED_ITEM in kinds)
        assertTrue(CrossSpaceTargetKind.FIELDBOOK_GUIDE in kinds)
        assertTrue(CrossSpaceTargetKind.CURATED_RESOURCE in kinds)
        assertEquals("Draft talk", candidates.first { it.id == "t1" }.title)
        assertEquals("Speak clearly", candidates.first { it.id == "g1" }.title)
    }

    @Test
    fun nullStateAndBlankIdsAreSkipped() {
        assertTrue(CrossSpaceLinkCandidates.fromState(null).isEmpty())
        val state = AppState(
            connectedTasks = listOf(ConnectedTask(id = "", title = "Blank")),
            learnedItems = listOf(LearnedItem(id = "  ", title = "Whitespace"))
        )
        assertTrue(CrossSpaceLinkCandidates.fromState(state).isEmpty())
    }

    @Test
    fun perKindCapPreventsUnboundedPicker() {
        val state = AppState(
            connectedTasks = (1..30).map { ConnectedTask(id = "t$it", title = "Task $it") }
        )
        val tasks = CrossSpaceLinkCandidates.fromState(state).filter { it.kind == CrossSpaceTargetKind.TASK }
        assertEquals(12, tasks.size)
    }

    @Test
    fun developmentModulesProjectAsCandidatesAndHideArchivedOrHidden() {
        val modules = listOf(
            CrossSpaceDevelopmentModule(id = "m1", name = "Speak Studio", enabled = true),
            CrossSpaceDevelopmentModule(id = "m2", name = "Paused One", enabled = false),
            CrossSpaceDevelopmentModule(id = "m3", name = "Archived", archived = true),
            CrossSpaceDevelopmentModule(id = "m4", name = "Hidden", hidden = true),
            CrossSpaceDevelopmentModule(id = "  ", name = "Blank id")
        )
        val candidates = CrossSpaceLinkCandidates.fromDevelopmentModules(modules)
        assertEquals(listOf("m1", "m2"), candidates.map { it.id })
        assertEquals(CrossSpaceTargetKind.DEV_MODULE, candidates.first().kind)
        assertEquals("Development module", candidates.first { it.id == "m1" }.subtitle)
        assertEquals("Paused module", candidates.first { it.id == "m2" }.subtitle)
    }

    @Test
    fun connectedEndpointKeysCollectOtherSideInBothDirections() {
        val edges = listOf(
            CrossSpaceEdgeRecord(
                edgeId = "e1", sourceKind = "dev_module", sourceId = "m1",
                targetKind = "task", targetId = "t1", createdAtEpochMs = 1L
            ),
            CrossSpaceEdgeRecord(
                edgeId = "e2", sourceKind = "task", sourceId = "t1",
                targetKind = "task", targetId = "t2", createdAtEpochMs = 2L
            )
        )
        val keys = CrossSpaceLinkCandidates.connectedEndpointKeys("task", "t1", edges)
        assertEquals(setOf("dev_module:m1", "task:t2"), keys)
        assertTrue(CrossSpaceLinkCandidates.connectedEndpointKeys("task", "  ", edges).isEmpty())
    }

    @Test
    fun otherEndpointReturnsOppositeSideOrNullForUnrelatedEdge() {
        val edge = CrossSpaceEdgeRecord(
            edgeId = "e1", sourceKind = "dev_module", sourceId = "m1",
            targetKind = "task", targetId = "t1", createdAtEpochMs = 1L
        )
        assertEquals("dev_module" to "m1", CrossSpaceLinkCandidates.otherEndpoint(edge, "task", "t1"))
        assertEquals("task" to "t1", CrossSpaceLinkCandidates.otherEndpoint(edge, "dev_module", "m1"))
        assertNull(CrossSpaceLinkCandidates.otherEndpoint(edge, "goal", "g9"))
    }

    @Test
    fun forSourceExcludesSelfAndAlreadyConnectedEndpoints() {
        val state = AppState(
            connectedTasks = listOf(
                ConnectedTask(id = "t1", title = "Self task"),
                ConnectedTask(id = "t2", title = "Connected task"),
                ConnectedTask(id = "t3", title = "Free task")
            )
        )
        val modules = listOf(CrossSpaceDevelopmentModule(id = "m1", name = "Studio"))
        // m1 -> t1 (module initiated) and t1 -> t2 (task initiated). Both must
        // make their other endpoint unavailable to a new picker on t1.
        val edges = listOf(
            CrossSpaceEdgeRecord(
                edgeId = "e1", sourceKind = "dev_module", sourceId = "m1",
                targetKind = "task", targetId = "t1", createdAtEpochMs = 1L
            ),
            CrossSpaceEdgeRecord(
                edgeId = "e2", sourceKind = "task", sourceId = "t1",
                targetKind = "task", targetId = "t2", createdAtEpochMs = 2L
            )
        )

        val candidates = CrossSpaceLinkCandidates.forSource(
            state = state,
            sourceKind = CrossSpaceTargetKind.TASK,
            sourceId = "t1",
            modules = modules,
            existingEdges = edges
        )
        val keys = candidates.map { CrossSpaceLinkCandidates.endpointKey(it.kind.id, it.id) }.toSet()

        assertTrue("self must be excluded", "task:t1" !in keys)
        assertTrue("reverse-connected module must be excluded", "dev_module:m1" !in keys)
        assertTrue("connected task must be excluded", "task:t2" !in keys)
        assertTrue("unrelated task remains linkable", "task:t3" in keys)
    }

    @Test
    fun forSourceBlankIdReturnsEmpty() {
        assertTrue(
            CrossSpaceLinkCandidates.forSource(
                state = AppState(),
                sourceKind = CrossSpaceTargetKind.TASK,
                sourceId = "   "
            ).isEmpty()
        )
    }

    @Test
    fun curatedResourceSourceExcludesItselfButKeepsOtherResourcesAndModules() {
        // PDM-T4 Vault surface: CuratedResourceDetailDialog links with
        // sourceKind=curated_resource and the raw CuratedResourceRecord.id,
        // which is the same id projected by fromState — so self must match.
        val state = AppState(
            curatedLibrary = CuratedLibraryState(
                resources = listOf(
                    CuratedResourceRecord(id = "cr1", title = "Current resource", status = "saved"),
                    CuratedResourceRecord(id = "cr2", title = "Other resource", status = "saved")
                )
            )
        )
        val modules = listOf(CrossSpaceDevelopmentModule(id = "m1", name = "Speak Studio"))

        val keys = CrossSpaceLinkCandidates.forSource(
            state = state,
            sourceKind = CrossSpaceTargetKind.CURATED_RESOURCE,
            sourceId = "cr1",
            modules = modules
        ).map { CrossSpaceLinkCandidates.endpointKey(it.kind.id, it.id) }.toSet()

        assertTrue("the open resource itself must be hidden", "curated_resource:cr1" !in keys)
        assertTrue("sibling resources remain linkable", "curated_resource:cr2" in keys)
        assertTrue("modules remain linkable", "dev_module:m1" in keys)
    }

    @Test
    fun endpointTitlesResolveKnownKeysAndOmitUnknown() {
        val titles = CrossSpaceLinkCandidates.endpointTitles(
            state = AppState(
                connectedTasks = listOf(ConnectedTask(id = "t9", title = "Ninth task"))
            ),
            modules = listOf(CrossSpaceDevelopmentModule(id = "m9", name = "Mod Nine"))
        )
        assertEquals("Ninth task", titles["task:t9"])
        assertEquals("Mod Nine", titles["dev_module:m9"])
        assertNull(titles["task:missing"])
    }
}
