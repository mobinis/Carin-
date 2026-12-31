package com.selfcarehero.nativeapp.domain

/**
 * PDM-T4: read-only candidate projection for the user-facing "Link a record"
 * picker. Candidates are existing canonical items across spaces; selecting
 * one only records a by-id edge in [CrossSpaceEdgeStore] and never copies or
 * modifies the canonical payload.
 */
data class CrossSpaceLinkCandidate(
    val kind: CrossSpaceTargetKind,
    val id: String,
    val title: String,
    val subtitle: String
)

object CrossSpaceLinkCandidates {

    private const val MAX_PER_KIND = 12

    fun fromState(state: AppState?): List<CrossSpaceLinkCandidate> {
        if (state == null) return emptyList()
        val out = mutableListOf<CrossSpaceLinkCandidate>()

        state.connectedTasks.orEmpty()
            .filter { it.id.isNotBlank() }
            .take(MAX_PER_KIND)
            .forEach { task ->
                out += CrossSpaceLinkCandidate(
                    kind = CrossSpaceTargetKind.TASK,
                    id = task.id,
                    title = task.title.ifBlank { "Untitled task" },
                    subtitle = if (task.status.equals("archived", ignoreCase = true)) "Archived" else task.status.replace('_', ' ')
                )
            }

        state.connectedGoals.orEmpty()
            .filter { it.id.isNotBlank() }
            .take(MAX_PER_KIND)
            .forEach { goal ->
                out += CrossSpaceLinkCandidate(
                    kind = CrossSpaceTargetKind.GOAL,
                    id = goal.id,
                    title = goal.title.ifBlank { "Untitled goal" },
                    subtitle = "${goal.progressPercent}%"
                )
            }

        state.timeBlocks.orEmpty()
            .filter { it.id.isNotBlank() }
            .take(MAX_PER_KIND)
            .forEach { block ->
                out += CrossSpaceLinkCandidate(
                    kind = CrossSpaceTargetKind.TIME_BLOCK,
                    id = block.id,
                    title = block.title.ifBlank { "Untitled time block" },
                    subtitle = if (block.completed) "Completed" else block.scheduledTime.ifBlank { "Scheduled" }
                )
            }

        state.learnedItems.orEmpty()
            .filter { it.id.isNotBlank() }
            .take(MAX_PER_KIND)
            .forEach { item ->
                out += CrossSpaceLinkCandidate(
                    kind = CrossSpaceTargetKind.LEARNED_ITEM,
                    id = item.id,
                    title = item.title.ifBlank { "Untitled note" },
                    subtitle = "Learn · ${item.masteryLevel}"
                )
            }

        state.fieldbookGuides.orEmpty()
            .filter { it.id.isNotBlank() }
            .take(MAX_PER_KIND)
            .forEach { guide ->
                out += CrossSpaceLinkCandidate(
                    kind = CrossSpaceTargetKind.FIELDBOOK_GUIDE,
                    id = guide.id,
                    title = guide.title.ifBlank { "Untitled guide" },
                    subtitle = if (guide.archived) "Archived" else "Fieldbook guide"
                )
            }

        state.curatedLibrary?.resources.orEmpty()
            .filter { it.id.isNotBlank() }
            .take(MAX_PER_KIND)
            .forEach { resource ->
                out += CrossSpaceLinkCandidate(
                    kind = CrossSpaceTargetKind.CURATED_RESOURCE,
                    id = resource.id,
                    title = resource.title.ifBlank { "Untitled resource" },
                    subtitle = if (resource.archived) "Archived" else resource.status.replace('_', ' ')
                )
            }

        return out
    }
}
