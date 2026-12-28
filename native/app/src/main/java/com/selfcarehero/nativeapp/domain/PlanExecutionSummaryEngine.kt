package com.selfcarehero.nativeapp.domain

import java.time.LocalDate

data class PlannedVsActualSummary(
    val countedBlocksCount: Int,
    val excludedChildBlocksCount: Int,
    val totalPlannedMinutes: Int,
    val totalActualMinutes: Int,
    val completedBlocksCount: Int,
    val hardAlarmBlocksCount: Int,
    val ruleDescription: String
)

data class TimelineDayColumn(
    val dateIso: String,
    val isToday: Boolean,
    val blocks: List<TimeBlockTask>,
    val plannedMinutes: Int,
    val actualMinutes: Int
)

/**
 * Pure-Kotlin Plan execution & multi-day timeline invariants (TASK-0006 / CAIRN-REQ-0011, -0012).
 *
 * - Keeps planned duration ([TimeBlockTask.estimatedDurationMinutes]) strictly separate from
 *   actual active duration ([TimeBlockTask.actualDurationMinutes] / completed state).
 * - Prevents parent/sub-block double-counting by counting only top-level blocks or child blocks
 *   whose parent range ID is not already present in the aggregated list.
 * - Zero duplicate stores and zero Room schema v5 changes.
 */
object PlanExecutionSummaryEngine {

    /**
     * Sums planned and actual active minutes without double-counting sub-blocks whose
     * parent block is already included in [blocks].
     *
     * Actual minutes are counted ONLY when a block has recorded execution evidence
     * (completed, non-blank actualStartTime/actualEndTime, or explicit outcome).
     * Planned duration is never silently copied into actual minutes.
     */
    fun summarizePlannedVsActual(blocks: List<TimeBlockTask>): PlannedVsActualSummary {
        val presentIds = blocks.mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
        val topLevel = blocks.filter { block ->
            val parentId = block.parentRangeId?.trim().orEmpty()
            parentId.isEmpty() || parentId !in presentIds
        }
        val excludedChildren = blocks.size - topLevel.size
        var plannedTotal = 0
        var actualTotal = 0
        var completedCount = 0
        var hardAlarmCount = 0

        for (block in topLevel) {
            plannedTotal += block.estimatedDurationMinutes.coerceAtLeast(0)
            if (hasRecordedExecution(block)) {
                actualTotal += block.actualDurationMinutes.coerceAtLeast(0)
            }
            if (block.completed || block.status?.lowercase() == "completed" || block.outcome?.lowercase() == "completed") {
                completedCount += 1
            }
            if (block.hardAlarmEnabled == true) {
                hardAlarmCount += 1
            }
        }

        return PlannedVsActualSummary(
            countedBlocksCount = topLevel.size,
            excludedChildBlocksCount = excludedChildren,
            totalPlannedMinutes = plannedTotal,
            totalActualMinutes = actualTotal,
            completedBlocksCount = completedCount,
            hardAlarmBlocksCount = hardAlarmCount,
            ruleDescription = "Planned minutes come from estimatedDurationMinutes; actual minutes count only blocks with recorded execution and exclude nested sub-blocks whose parent is already counted."
        )
    }

    fun hasRecordedExecution(block: TimeBlockTask): Boolean {
        return block.completed ||
            !block.actualStartTime.isNullOrBlank() ||
            !block.actualEndTime.isNullOrBlank() ||
            !block.outcome.isNullOrBlank() ||
            block.status?.lowercase() == "completed"
    }

    /**
     * Formats the canonical execution review line without dropping valid empty notes.
     * Example: "outcome=completed, actual minutes=45, notes="
     */
    fun formatCanonicalExecutionRecord(
        outcome: String?,
        actualMinutes: Int?,
        notes: String?
    ): String {
        val safeOutcome = outcome?.trim().orEmpty().ifBlank { "recorded" }
        val safeMinutes = (actualMinutes ?: 0).coerceAtLeast(0)
        val safeNotes = notes?.trim().orEmpty()
        return "outcome=$safeOutcome, actual minutes=$safeMinutes, notes=$safeNotes"
    }

    /**
     * Builds readable multi-day horizontal Timeline columns starting from [startDateIso].
     * Phones swipe horizontally across readable day cards rather than squeezing 7 days into one screen.
     */
    fun buildMultiDayColumns(
        blocks: List<TimeBlockTask>,
        startDateIso: String,
        todayIso: String = startDateIso,
        dayCount: Int = 7
    ): List<TimelineDayColumn> {
        val start = runCatching { LocalDate.parse(startDateIso) }.getOrNull() ?: return emptyList()
        val safeDays = dayCount.coerceIn(1, 14)
        val byDate = blocks
            .filter { it.inTimeline && it.status?.lowercase() !in setOf("cancelled", "retired") }
            .groupBy { it.date }
        return (0 until safeDays).map { offset ->
            val date = start.plusDays(offset.toLong()).toString()
            val dayBlocks = byDate[date].orEmpty().sortedBy { it.scheduledTime.ifBlank { "99:99" } }
            val summary = summarizePlannedVsActual(dayBlocks)
            TimelineDayColumn(
                dateIso = date,
                isToday = date == todayIso,
                blocks = dayBlocks,
                plannedMinutes = summary.totalPlannedMinutes,
                actualMinutes = summary.totalActualMinutes
            )
        }
    }

    /**
     * Detects cycles in directed roadmap/project dependency edges (node -> prerequisite/dependency).
     */
    fun hasDependencyCycle(edges: Map<String, List<String>>): Boolean {
        val state = mutableMapOf<String, Int>() // 0/absent = unvisited, 1 = visiting, 2 = visited
        fun dfs(node: String): Boolean {
            when (state[node]) {
                1 -> return true
                2 -> return false
            }
            state[node] = 1
            for (next in edges[node].orEmpty()) {
                if (dfs(next)) return true
            }
            state[node] = 2
            return false
        }
        return edges.keys.any { dfs(it) }
    }

    /**
     * Safe fallback for missing/deleted linked goal or project IDs across Room v5's 0-FK tables.
     */
    fun resolveLinkedItemLabel(linkedId: String?, knownTitlesById: Map<String, String>): String {
        val key = linkedId?.trim().orEmpty()
        if (key.isEmpty()) return "Unlinked"
        return knownTitlesById[key]?.takeIf { it.isNotBlank() } ?: "Linked item unavailable"
    }
}
