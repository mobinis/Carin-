package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CrossSpaceLinkCandidates
import com.selfcarehero.nativeapp.domain.CrossSpaceTargetKind
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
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
}
