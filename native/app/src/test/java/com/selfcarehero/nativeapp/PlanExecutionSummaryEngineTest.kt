package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.PlanExecutionSummaryEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanExecutionSummaryEngineTest {

    @Test
    fun plannedAndActualStayStrictlySeparatedWithoutDoubleCountingSubBlocks() {
        val blocks = listOf(
            TimeBlockTask(
                id = "parent_1",
                title = "Deep Work Block",
                date = "2026-12-28",
                scheduledTime = "09:00",
                estimatedDurationMinutes = 60,
                actualDurationMinutes = 45,
                completed = true,
                outcome = "completed"
            ),
            TimeBlockTask(
                id = "child_1",
                parentRangeId = "parent_1",
                title = "Sub-block A",
                date = "2026-12-28",
                scheduledTime = "09:00",
                estimatedDurationMinutes = 30,
                actualDurationMinutes = 30,
                completed = true
            ),
            TimeBlockTask(
                id = "unstarted_2",
                title = "Afternoon Reading",
                date = "2026-12-28",
                scheduledTime = "14:00",
                estimatedDurationMinutes = 40,
                actualDurationMinutes = 40,
                completed = false
            )
        )

        val summary = PlanExecutionSummaryEngine.summarizePlannedVsActual(blocks)
        assertEquals(2, summary.countedBlocksCount)
        assertEquals(1, summary.excludedChildBlocksCount)
        assertEquals(100, summary.totalPlannedMinutes)
        assertEquals(45, summary.totalActualMinutes)
        assertEquals(-55, summary.differenceMinutes)
        assertEquals(1, summary.completedBlocksCount)
        assertFalse(
            "User-facing ruleDescription must not leak Kotlin property names",
            summary.ruleDescription.contains("estimatedDurationMinutes")
        )
    }

    @Test
    fun canonicalExecutionRecordPreservesValidEmptyNotes() {
        val formatted = PlanExecutionSummaryEngine.formatCanonicalExecutionRecord(
            outcome = "completed",
            actualMinutes = 45,
            notes = ""
        )
        assertEquals("outcome=completed, actual minutes=45, notes=", formatted)
    }

    @Test
    fun multiDayColumnsCreateSevenReadableColumns() {
        val blocks = listOf(
            TimeBlockTask(
                id = "b1",
                title = "Morning Plan",
                date = "2026-12-28",
                scheduledTime = "08:00",
                estimatedDurationMinutes = 30
            ),
            TimeBlockTask(
                id = "b2",
                title = "Cancelled Block",
                date = "2026-12-28",
                status = "cancelled",
                estimatedDurationMinutes = 60
            ),
            TimeBlockTask(
                id = "b3",
                title = "Next Day Review",
                date = "2026-12-30",
                scheduledTime = "10:00",
                estimatedDurationMinutes = 20
            )
        )
        val cols = PlanExecutionSummaryEngine.buildMultiDayColumns(
            blocks = blocks,
            startDateIso = "2026-12-28",
            todayIso = "2026-12-28",
            dayCount = 7
        )
        assertEquals(7, cols.size)
        assertTrue(cols[0].isToday)
        assertEquals(1, cols[0].blocks.size)
        assertEquals(30, cols[0].plannedMinutes)
        assertEquals(0, cols[0].actualMinutes)
        assertEquals("2026-12-30", cols[2].dateIso)
        assertEquals(1, cols[2].blocks.size)
    }

    @Test
    fun dependencyCycleDetectionAndMissingLinkFallbackWork() {
        val cyclic = mapOf("A" to listOf("B"), "B" to listOf("C"), "C" to listOf("A"))
        val acyclic = mapOf("A" to listOf("B"), "B" to listOf("C"))
        assertTrue(PlanExecutionSummaryEngine.hasDependencyCycle(cyclic))
        assertFalse(PlanExecutionSummaryEngine.hasDependencyCycle(acyclic))
        assertEquals(
            "Linked item unavailable",
            PlanExecutionSummaryEngine.resolveLinkedItemLabel("missing-id", mapOf("g1" to "Ship Cairn"))
        )
        assertEquals(
            "Ship Cairn",
            PlanExecutionSummaryEngine.resolveLinkedItemLabel("g1", mapOf("g1" to "Ship Cairn"))
        )
    }

    @Test
    fun overlapDetectionFlagsConflictingBlocksOnly() {
        val blocks = listOf(
            TimeBlockTask(
                id = "a",
                title = "Focus",
                date = "2026-12-28",
                scheduledTime = "09:00",
                estimatedDurationMinutes = 60
            ),
            TimeBlockTask(
                id = "b",
                title = "Conflict",
                date = "2026-12-28",
                scheduledTime = "09:30",
                estimatedDurationMinutes = 30
            ),
            TimeBlockTask(
                id = "child",
                parentRangeId = "a",
                title = "Sub-block inside Focus",
                date = "2026-12-28",
                scheduledTime = "09:15",
                estimatedDurationMinutes = 15
            ),
            TimeBlockTask(
                id = "c",
                title = "Back-to-back OK",
                date = "2026-12-28",
                scheduledTime = "10:00",
                estimatedDurationMinutes = 30
            ),
            TimeBlockTask(
                id = "d",
                title = "Cancelled ignored",
                date = "2026-12-28",
                scheduledTime = "09:10",
                estimatedDurationMinutes = 40,
                status = "cancelled"
            )
        )
        val overlaps = PlanExecutionSummaryEngine.detectOverlapBlockIds(blocks)
        assertEquals(setOf("a", "b"), overlaps)

        val cols = PlanExecutionSummaryEngine.buildMultiDayColumns(
            blocks = blocks,
            startDateIso = "2026-12-28",
            todayIso = "2026-12-28",
            dayCount = 1
        )
        assertEquals(2, cols[0].overlapCount)
        assertEquals(-120, cols[0].differenceMinutes)
    }
}
