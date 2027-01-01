package com.selfcarehero.nativeapp.domain

import java.util.Locale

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

    /**
     * PDM-T4: active (non-archived, non-hidden) development modules projected
     * as link candidates so Plan/Learn/Vault records can link to a module.
     * Paused modules stay linkable and are labelled honestly.
     */
    fun fromDevelopmentModules(
        modules: List<CrossSpaceDevelopmentModule>
    ): List<CrossSpaceLinkCandidate> =
        modules
            .filter { it.id.isNotBlank() && !it.archived && !it.hidden }
            .map { module ->
                CrossSpaceLinkCandidate(
                    kind = CrossSpaceTargetKind.DEV_MODULE,
                    id = module.id,
                    title = module.name.ifBlank { "Untitled module" },
                    subtitle = if (module.enabled) "Development module" else "Paused module"
                )
            }

    /** Stable lowercase key for an endpoint pair, used for de-duplication. */
    fun endpointKey(kind: String, id: String): String =
        "${kind.trim().lowercase(Locale.US)}:${id.trim()}"

    /**
     * Keys of the "other" endpoint of every edge incident to ([kind],[id]),
     * regardless of which side stored the source. This catches both a direct
     * edge and its accidental reverse duplicate (the store's own duplicate
     * check is directional, so a reversed edge would otherwise be accepted).
     */
    fun connectedEndpointKeys(
        kind: String,
        id: String,
        edges: List<CrossSpaceEdgeRecord>
    ): Set<String> {
        val cleanKind = kind.trim().lowercase(Locale.US)
        val cleanId = id.trim()
        if (cleanId.isBlank()) return emptySet()
        val keys = mutableSetOf<String>()
        edges.forEach { edge ->
            when {
                edge.sourceKind.equals(cleanKind, ignoreCase = true) && edge.sourceId == cleanId ->
                    keys += endpointKey(edge.targetKind, edge.targetId)
                edge.targetKind.equals(cleanKind, ignoreCase = true) && edge.targetId == cleanId ->
                    keys += endpointKey(edge.sourceKind, edge.sourceId)
            }
        }
        return keys
    }

    /** The endpoint opposite ([sourceKind],[sourceId]) for an incident edge, or null. */
    fun otherEndpoint(
        edge: CrossSpaceEdgeRecord,
        sourceKind: String,
        sourceId: String
    ): Pair<String, String>? {
        val cleanKind = sourceKind.trim().lowercase(Locale.US)
        val cleanId = sourceId.trim()
        return when {
            edge.sourceKind.equals(cleanKind, ignoreCase = true) && edge.sourceId == cleanId ->
                edge.targetKind to edge.targetId
            edge.targetKind.equals(cleanKind, ignoreCase = true) && edge.targetId == cleanId ->
                edge.sourceKind to edge.sourceId
            else -> null
        }
    }

    /**
     * Candidates a record of ([sourceKind],[sourceId]) may newly link to:
     * every canonical item plus active modules, excluding the record itself and
     * any endpoint already connected in either direction.
     */
    fun forSource(
        state: AppState?,
        sourceKind: CrossSpaceTargetKind,
        sourceId: String,
        modules: List<CrossSpaceDevelopmentModule> = emptyList(),
        existingEdges: List<CrossSpaceEdgeRecord> = emptyList()
    ): List<CrossSpaceLinkCandidate> {
        val cleanId = sourceId.trim()
        if (cleanId.isBlank()) return emptyList()
        val selfKey = endpointKey(sourceKind.id, cleanId)
        val connected = connectedEndpointKeys(sourceKind.id, cleanId, existingEdges)
        return (fromState(state) + fromDevelopmentModules(modules))
            .filter { candidate ->
                val key = endpointKey(candidate.kind.id, candidate.id)
                key != selfKey && key !in connected
            }
    }

    /**
     * Best-effort endpoint title lookup (key = [endpointKey]) from the same
     * capped candidate projection the picker uses. Unknown keys are absent and
     * the UI falls back to the raw kind:id; this never throws.
     */
    fun endpointTitles(
        state: AppState?,
        modules: List<CrossSpaceDevelopmentModule> = emptyList()
    ): Map<String, String> =
        (fromState(state) + fromDevelopmentModules(modules))
            .associate { endpointKey(it.kind.id, it.id) to it.title }
}
