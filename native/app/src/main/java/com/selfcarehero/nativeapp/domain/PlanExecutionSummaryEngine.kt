package com.selfcarehero.nativeapp.domain

import java.time.LocalDate

data class PlannedVsActualSummary(
    val countedBlocksCount: Int,
    val excludedChildBlocksCount: Int,
    val totalPlannedMinutes: Int,
    val totalActualMinutes: Int,
    val differenceMinutes: Int,
    val completedBlocksCount: Int,
    val hardAlarmBlocksCount: Int,
    val ruleDescription: String
)

data class TimelineDayColumn(
    val dateIso: String,
    val isToday: Boolean,
    val blocks: List<TimeBlockTask>,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val differenceMinutes: Int,
    val overlapCount: Int
)

/**
 * Pure-Kotlin Plan execution & multi-day timeline invariants (TASK-0006 / CAIRN-REQ-0011, -0012).
 *
 * - Keeps planned duration strictly separate from actual active duration.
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
            differenceMinutes = actualTotal - plannedTotal,
            completedBlocksCount = completedCount,
            hardAlarmBlocksCount = hardAlarmCount,
            ruleDescription = "Planned minutes reflect each block's scheduled length; actual minutes count only blocks with recorded execution and exclude nested sub-blocks whose parent is already counted."
        )
    }

    fun formatSignedMinutes(minutes: Int): String = if (minutes > 0) "+${minutes}m" else "${minutes}m"

    fun hasRecordedExecution(block: TimeBlockTask): Boolean {
        return block.completed ||
            !block.actualStartTime.isNullOrBlank() ||
            !block.actualEndTime.isNullOrBlank() ||
            !block.outcome.isNullOrBlank() ||
            block.status?.lowercase() == "completed"
    }

    /**
     * Detects overlapping top-level scheduled blocks on the same day.
     * Nested sub-blocks whose parent is present in [blocks] are excluded so intentional
     * breakdowns inside a parent range are never flagged as conflicts.
     */
    fun detectOverlapBlockIds(blocks: List<TimeBlockTask>): Set<String> {
        val presentIds = blocks.mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
        data class Interval(val id: String, val startMin: Int, val endMin: Int)

        val intervals = blocks.mapNotNull { block ->
            if (block.status?.lowercase() in setOf("cancelled", "retired")) return@mapNotNull null
            val parentId = block.parentRangeId?.trim().orEmpty()
            if (parentId.isNotEmpty() && parentId in presentIds) return@mapNotNull null
            val id = block.id.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val startMin = parseClockMinutes(block.scheduledTime) ?: return@mapNotNull null
            val duration = block.estimatedDurationMinutes
            if (duration <= 0) return@mapNotNull null
            Interval(id = id, startMin = startMin, endMin = startMin + duration)
        }

        val overlapping = mutableSetOf<String>()
        for (i in intervals.indices) {
            for (j in i + 1 until intervals.size) {
                val a = intervals[i]
                val b = intervals[j]
                if (a.startMin < b.endMin && b.startMin < a.endMin) {
                    overlapping.add(a.id)
                    overlapping.add(b.id)
                }
            }
        }
        return overlapping
    }

    private fun parseClockMinutes(hhmm: String): Int? {
        val trimmed = hhmm.trim()
        val parts = trimmed.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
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
            val overlapIds = detectOverlapBlockIds(dayBlocks)
            TimelineDayColumn(
                dateIso = date,
                isToday = date == todayIso,
                blocks = dayBlocks,
                plannedMinutes = summary.totalPlannedMinutes,
                actualMinutes = summary.totalActualMinutes,
                differenceMinutes = summary.differenceMinutes,
                overlapCount = overlapIds.size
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
