package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * Pure Kotlin domain helpers for PDF Vault (pp. 150–156):
 * - Explicit edge provenance: user-confirmed, AI-suggested, system-derived (never color-only).
 * - Persisted rejection state for dismissed AI suggestions inside `AppState.userSettings`
 *   (keeps Room schema at v5 and leaves `Models.kt` data classes untouched).
 * - Non-destructive edge deletion & canonical link health resolution ("Linked item unavailable").
 * - Focused neighborhood subgraph extraction by default with deliberate expansion & safe fallback
 *   when the focused node is deleted or archived.
 * - Single-level canonical Collection & Recent summaries without duplicating content.
 */
enum class EdgeProvenance(
    val id: String,
    val label: String,
    val description: String
) {
    USER_CONFIRMED("user_confirmed", "Confirmed", "Approved by you"),
    AI_SUGGESTED("ai_suggested", "AI suggested", "Review required"),
    SYSTEM_DERIVED("system_derived", "System derived", "From a canonical link");

    companion object {
        fun fromId(raw: String?): EdgeProvenance? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

data class CanonicalConnectionItem(
    val edgeKey: String,
    val sourceId: String,
    val sourceTitle: String,
    val targetId: String,
    val targetTitle: String,
    val relationLabel: String,
    val provenance: EdgeProvenance,
    val sourceOwnerLabel: String,
    val isBrokenLink: Boolean,
    val canRemoveDirectly: Boolean,
    val isManualHabitStack: Boolean,
    val guideIdForOpen: String? = null
)

data class ConnectionProvenanceCounts(
    val confirmed: Int = 0,
    val suggested: Int = 0,
    val systemDerived: Int = 0,
    val broken: Int = 0
) {
    val total: Int get() = confirmed + suggested + systemDerived
}

data class FocusedNeighborhoodResult(
    val centerNodeId: String?,
    val centerExists: Boolean,
    val depth: Int,
    val visibleNodeIds: Set<String>,
    val visibleEdges: List<HabitStackLink>,
    val neighborCount: Int,
    val totalActiveCount: Int,
    val isFilteredByFocus: Boolean
)

data class VaultCollectionRow(
    val id: String,
    val name: String,
    val description: String,
    val activeGuideCount: Int,
    val archivedGuideCount: Int,
    val isUnorganizedBucket: Boolean = false
)

enum class RecentVaultSourceKind(val id: String, val label: String) {
    CAPTURE("capture", "Capture"),
    FIELDBOOK("fieldbook", "Fieldbook"),
    LEARNED("learned", "Note"),
    NODE("node", "Concept")
}

data class RecentVaultItem(
    val id: String,
    val canonicalId: String,
    val title: String,
    val subtitle: String,
    val sourceKind: RecentVaultSourceKind,
    val timestampMs: Long,
    val statusLabel: String
)

object KnowledgeGraphIntegrityEngine {
    const val SETTINGS_KEY_REJECTED_EDGES = "vaultRejectedEdgeKeys"
    const val SETTINGS_KEY_EDGE_PROVENANCE = "vaultEdgeProvenance"
    const val UNAVAILABLE_LABEL = "Linked item unavailable"

    fun edgeKey(sourceId: String, targetId: String, relationLabel: String): String {
        val cleanSource = sourceId.trim()
        val cleanTarget = targetId.trim()
        val cleanLabel = relationLabel.trim().lowercase().ifBlank { "related" }
        return "$cleanSource->$cleanTarget::$cleanLabel"
    }

    fun readRejectedEdgeKeys(userSettings: JsonObject?): Set<String> {
        val raw = runCatching { userSettings?.get(SETTINGS_KEY_REJECTED_EDGES)?.jsonArray }.getOrNull()
            ?: return emptySet()
        return raw.mapNotNull { el ->
            (el as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        }.toSet()
    }

    fun writeRejectedEdgeKeys(userSettings: JsonObject?, rejectedKeys: Set<String>): JsonObject {
        val clean = rejectedKeys.map { it.trim() }.filter { it.isNotEmpty() }.sorted()
        return buildJsonObject {
            userSettings?.forEach { (k, v) ->
                if (k != SETTINGS_KEY_REJECTED_EDGES) put(k, v)
            }
            put(
                SETTINGS_KEY_REJECTED_EDGES,
                buildJsonArray { clean.forEach { add(JsonPrimitive(it)) } }
            )
        }
    }

    fun rejectEdge(userSettings: JsonObject?, key: String): JsonObject {
        val clean = key.trim()
        if (clean.isEmpty()) return userSettings ?: buildJsonObject {}
        val next = readRejectedEdgeKeys(userSettings) + clean
        return writeRejectedEdgeKeys(userSettings, next)
    }

    fun restoreRejectedEdge(userSettings: JsonObject?, key: String): JsonObject {
        val clean = key.trim()
        if (clean.isEmpty()) return userSettings ?: buildJsonObject {}
        val next = readRejectedEdgeKeys(userSettings) - clean
        return writeRejectedEdgeKeys(userSettings, next)
    }

    fun readEdgeProvenanceOverrides(userSettings: JsonObject?): Map<String, EdgeProvenance> {
        val raw = runCatching { userSettings?.get(SETTINGS_KEY_EDGE_PROVENANCE)?.jsonObject }.getOrNull()
            ?: return emptyMap()
        val out = linkedMapOf<String, EdgeProvenance>()
        raw.forEach { (k, v) ->
            val prov = EdgeProvenance.fromId((v as? JsonPrimitive)?.contentOrNull)
            if (k.isNotBlank() && prov != null) {
                out[k] = prov
            }
        }
        return out
    }

    fun writeEdgeProvenanceOverride(
        userSettings: JsonObject?,
        key: String,
        provenance: EdgeProvenance
    ): JsonObject {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return userSettings ?: buildJsonObject {}
        val merged = readEdgeProvenanceOverrides(userSettings).toMutableMap()
        merged[cleanKey] = provenance
        return buildJsonObject {
            userSettings?.forEach { (k, v) ->
                if (k != SETTINGS_KEY_EDGE_PROVENANCE) put(k, v)
            }
            put(
                SETTINGS_KEY_EDGE_PROVENANCE,
                buildJsonObject {
                    merged.entries.sortedBy { it.key }.forEach { (k, v) ->
                        put(k, JsonPrimitive(v.id))
                    }
                }
            )
        }
    }

    fun approveSuggestedEdge(userSettings: JsonObject?, key: String): JsonObject {
        val withoutReject = restoreRejectedEdge(userSettings, key)
        return writeEdgeProvenanceOverride(withoutReject, key, EdgeProvenance.USER_CONFIRMED)
    }

    fun buildCanonicalConnections(
        state: AppState,
        includeArchived: Boolean = false
    ): List<CanonicalConnectionItem> {
        val rejected = readRejectedEdgeKeys(state.userSettings)
        val overrides = readEdgeProvenanceOverrides(state.userSettings)

        val nodesById = state.nodes.associateBy { it.id }
        val guides = state.fieldbookGuides.orEmpty()
        val guidesById = guides.associateBy { it.id }
        val learnedById = state.learnedItems.orEmpty().associateBy { it.id }
        val booksById = state.bookResources.associateBy { it.id }

        val out = mutableListOf<CanonicalConnectionItem>()
        val seenKeys = mutableSetOf<String>()

        // 1. Mind Map / habit-stack links (manual user-confirmed by default; deletable without touching endpoints)
        state.habitStacks.forEach { link ->
            val src = nodesById[link.triggerHabitId]
            val dst = nodesById[link.followUpHabitId]
            val srcHidden = src != null && !includeArchived && MindMapEngine.isArchived(src)
            val dstHidden = dst != null && !includeArchived && MindMapEngine.isArchived(dst)
            if (srcHidden || dstHidden) return@forEach

            val relLabel = link.promptMessage.trim().ifBlank { "Supports" }
            val key = edgeKey(link.triggerHabitId, link.followUpHabitId, relLabel)
            if (!seenKeys.add(key)) return@forEach

            val provenance = overrides[key] ?: EdgeProvenance.USER_CONFIRMED
            if (provenance == EdgeProvenance.AI_SUGGESTED && key in rejected) return@forEach

            val broken = src == null || dst == null
            out += CanonicalConnectionItem(
                edgeKey = key,
                sourceId = link.triggerHabitId,
                sourceTitle = src?.n?.ifBlank { "Untitled concept" } ?: UNAVAILABLE_LABEL,
                targetId = link.followUpHabitId,
                targetTitle = dst?.n?.ifBlank { "Untitled concept" } ?: UNAVAILABLE_LABEL,
                relationLabel = relLabel,
                provenance = provenance,
                sourceOwnerLabel = "Knowledge Map",
                isBrokenLink = broken,
                canRemoveDirectly = true,
                isManualHabitStack = true
            )
        }

        // 2. Canonical Fieldbook backlinks/references (system-derived; never duplicate records)
        guides.forEach { guide ->
            if (!includeArchived && guide.archived) return@forEach
            val sourceTitle = guide.title.ifBlank { "Untitled guide" }

            guide.linkedGuideIds.forEach { targetId ->
                val target = guidesById[targetId]
                val key = edgeKey(guide.id, targetId, "related guide")
                if (!seenKeys.add(key)) return@forEach
                val prov = overrides[key] ?: EdgeProvenance.SYSTEM_DERIVED
                if (prov == EdgeProvenance.AI_SUGGESTED && key in rejected) return@forEach
                out += CanonicalConnectionItem(
                    edgeKey = key,
                    sourceId = guide.id,
                    sourceTitle = sourceTitle,
                    targetId = targetId,
                    targetTitle = target?.title?.ifBlank { "Untitled guide" } ?: UNAVAILABLE_LABEL,
                    relationLabel = "Related guide",
                    provenance = prov,
                    sourceOwnerLabel = "Fieldbook",
                    isBrokenLink = target == null || (!includeArchived && target.archived),
                    canRemoveDirectly = false,
                    isManualHabitStack = false,
                    guideIdForOpen = guide.id
                )
            }

            guide.linkedLearnedItemIds.forEach { learnedId ->
                val target = learnedById[learnedId]
                val key = edgeKey(guide.id, learnedId, "linked note")
                if (!seenKeys.add(key)) return@forEach
                val prov = overrides[key] ?: EdgeProvenance.SYSTEM_DERIVED
                if (prov == EdgeProvenance.AI_SUGGESTED && key in rejected) return@forEach
                out += CanonicalConnectionItem(
                    edgeKey = key,
                    sourceId = guide.id,
                    sourceTitle = sourceTitle,
                    targetId = learnedId,
                    targetTitle = target?.title?.ifBlank { "Untitled note" } ?: UNAVAILABLE_LABEL,
                    relationLabel = "Linked note",
                    provenance = prov,
                    sourceOwnerLabel = "Fieldbook → Notes",
                    isBrokenLink = target == null,
                    canRemoveDirectly = false,
                    isManualHabitStack = false,
                    guideIdForOpen = guide.id
                )
            }

            guide.linkedBookIds.forEach { bookId ->
                val target = booksById[bookId]
                val key = edgeKey(guide.id, bookId, "linked book")
                if (!seenKeys.add(key)) return@forEach
                val prov = overrides[key] ?: EdgeProvenance.SYSTEM_DERIVED
                if (prov == EdgeProvenance.AI_SUGGESTED && key in rejected) return@forEach
                out += CanonicalConnectionItem(
                    edgeKey = key,
                    sourceId = guide.id,
                    sourceTitle = sourceTitle,
                    targetId = bookId,
                    targetTitle = target?.title?.ifBlank { "Untitled book" } ?: UNAVAILABLE_LABEL,
                    relationLabel = "Linked book",
                    provenance = prov,
                    sourceOwnerLabel = "Fieldbook → Library",
                    isBrokenLink = target == null,
                    canRemoveDirectly = false,
                    isManualHabitStack = false,
                    guideIdForOpen = guide.id
                )
            }
        }

        return out
    }

    fun countByProvenance(connections: List<CanonicalConnectionItem>): ConnectionProvenanceCounts =
        ConnectionProvenanceCounts(
            confirmed = connections.count { it.provenance == EdgeProvenance.USER_CONFIRMED },
            suggested = connections.count { it.provenance == EdgeProvenance.AI_SUGGESTED },
            systemDerived = connections.count { it.provenance == EdgeProvenance.SYSTEM_DERIVED },
            broken = connections.count { it.isBrokenLink }
        )

    fun filterConnections(
        connections: List<CanonicalConnectionItem>,
        provenanceFilter: EdgeProvenance? = null,
        query: String = ""
    ): List<CanonicalConnectionItem> {
        val q = query.trim().lowercase()
        return connections.filter { item ->
            val provOk = provenanceFilter == null || item.provenance == provenanceFilter
            val queryOk = q.isEmpty() ||
                item.sourceTitle.lowercase().contains(q) ||
                item.targetTitle.lowercase().contains(q) ||
                item.relationLabel.lowercase().contains(q) ||
                item.sourceOwnerLabel.lowercase().contains(q)
            provOk && queryOk
        }
    }

    /**
     * Focused neighborhood subgraph extractor (PDF p. 155).
     * Defaults to depth=1 around the focused node, traversing both hierarchy (parent/child)
     * and manual relationship edges (`habitStacks`). If the requested center node no longer
     * exists (deleted or archived), cleanly falls back to root pillars instead of returning empty.
     */
    fun buildFocusedNeighborhood(
        nodes: List<NodeItem>,
        habitStacks: List<HabitStackLink>,
        centerNodeId: String?,
        depth: Int = 1,
        includeArchived: Boolean = false
    ): FocusedNeighborhoodResult {
        val scoped = if (includeArchived) nodes else nodes.filterNot(MindMapEngine::isArchived)
        if (scoped.isEmpty()) {
            return FocusedNeighborhoodResult(
                centerNodeId = null,
                centerExists = false,
                depth = depth.coerceAtLeast(0),
                visibleNodeIds = emptySet(),
                visibleEdges = emptyList(),
                neighborCount = 0,
                totalActiveCount = 0,
                isFilteredByFocus = false
            )
        }

        val scopedById = scoped.associateBy { it.id }
        val resolvedCenter = centerNodeId?.takeIf { it in scopedById }
        val centerExists = centerNodeId != null && centerNodeId in scopedById

        if (resolvedCenter == null) {
            val roots = scoped.filter { it.p == "0" }.map { it.id }.toSet()
            val fallbackIds = if (roots.isNotEmpty()) roots else setOf(scoped.first().id)
            val fallbackEdges = habitStacks.filter {
                it.triggerHabitId in fallbackIds && it.followUpHabitId in fallbackIds
            }
            return FocusedNeighborhoodResult(
                centerNodeId = null,
                centerExists = centerExists,
                depth = depth.coerceAtLeast(0),
                visibleNodeIds = fallbackIds,
                visibleEdges = fallbackEdges,
                neighborCount = (fallbackIds.size - 1).coerceAtLeast(0),
                totalActiveCount = scoped.size,
                isFilteredByFocus = fallbackIds.size < scoped.size
            )
        }

        val maxDepth = depth.coerceIn(0, 6)
        val adjacency = mutableMapOf<String, MutableSet<String>>()
        fun link(a: String, b: String) {
            if (a in scopedById && b in scopedById && a != b) {
                adjacency.getOrPut(a) { mutableSetOf() }.add(b)
                adjacency.getOrPut(b) { mutableSetOf() }.add(a)
            }
        }

        scoped.forEach { node ->
            if (node.p != "0" && node.p in scopedById) {
                link(node.id, node.p)
            }
        }
        habitStacks.forEach { stack ->
            link(stack.triggerHabitId, stack.followUpHabitId)
        }

        val visited = linkedSetOf(resolvedCenter)
        var frontier = setOf(resolvedCenter)
        repeat(maxDepth) {
            val nextFrontier = mutableSetOf<String>()
            frontier.forEach { current ->
                adjacency[current].orEmpty().forEach { neighbor ->
                    if (visited.add(neighbor)) {
                        nextFrontier.add(neighbor)
                    }
                }
            }
            if (nextFrontier.isEmpty()) return@repeat
            frontier = nextFrontier
        }

        val visibleEdges = habitStacks.filter {
            it.triggerHabitId in visited && it.followUpHabitId in visited
        }
        return FocusedNeighborhoodResult(
            centerNodeId = resolvedCenter,
            centerExists = true,
            depth = maxDepth,
            visibleNodeIds = visited,
            visibleEdges = visibleEdges,
            neighborCount = (visited.size - 1).coerceAtLeast(0),
            totalActiveCount = scoped.size,
            isFilteredByFocus = visited.size < scoped.size
        )
    }

    /**
     * Single-level canonical Collection summary (PDF p. 153).
     * Never invents nested folders because `FieldbookCollection` has no parentId.
     * Removing membership or deleting a collection never deletes the canonical guide.
     */
    fun buildCollectionsSummary(state: AppState): List<VaultCollectionRow> {
        val collections = state.fieldbookCollections.orEmpty()
            .sortedWith(compareBy<FieldbookCollection> { it.sortOrder }.thenBy { it.name.lowercase() })
        val guides = state.fieldbookGuides.orEmpty()
        val knownCollectionIds = collections.map { it.id }.toSet()

        val rows = collections.map { col ->
            val members = guides.filter { it.collectionId == col.id }
            VaultCollectionRow(
                id = col.id,
                name = col.name.ifBlank { "Untitled collection" },
                description = col.description.ifBlank { "Canonical guide references" },
                activeGuideCount = members.count { !it.archived },
                archivedGuideCount = members.count { it.archived }
            )
        }.toMutableList()

        val unorganized = guides.filter { it.collectionId.isNullOrBlank() || it.collectionId !in knownCollectionIds }
        if (unorganized.isNotEmpty()) {
            rows += VaultCollectionRow(
                id = "__unorganized__",
                name = "Unorganized guides",
                description = "Guides not yet assigned to a collection",
                activeGuideCount = unorganized.count { !it.archived },
                archivedGuideCount = unorganized.count { it.archived },
                isUnorganizedBucket = true
            )
        }
        return rows
    }

    /**
     * Recent canonical items across Captures, Fieldbook guides, and Things I Learned.
     * Nodes without timestamps are omitted from chronological sorting rather than inventing dates.
     */
    fun buildRecentVaultItems(state: AppState, limit: Int = 20): List<RecentVaultItem> {
        val safeLimit = limit.coerceIn(1, 100)
        val out = mutableListOf<RecentVaultItem>()

        state.captureInbox.orEmpty().forEach { cap ->
            val status = CaptureStatus.fromId(cap.status)
            if (status == CaptureStatus.TRASHED) return@forEach
            val ts = maxOf(cap.updatedAtMs, cap.createdAtMs)
            out += RecentVaultItem(
                id = "recent_cap_${cap.id}",
                canonicalId = cap.id,
                title = cap.text.replace('\n', ' ').trim().take(72).ifBlank { "Untitled capture" },
                subtitle = "Capture · ${CaptureClass.fromId(cap.kindHint).label}",
                sourceKind = RecentVaultSourceKind.CAPTURE,
                timestampMs = ts,
                statusLabel = status.label
            )
        }

        state.fieldbookGuides.orEmpty().forEach { guide ->
            val ts = maxOf(guide.updatedAtMs, guide.createdAtMs)
            out += RecentVaultItem(
                id = "recent_fb_${guide.id}",
                canonicalId = guide.id,
                title = guide.title.ifBlank { "Untitled guide" },
                subtitle = "Fieldbook · ${if (guide.archived) "Archived" else "Active"}",
                sourceKind = RecentVaultSourceKind.FIELDBOOK,
                timestampMs = ts,
                statusLabel = if (guide.pinned) "Pinned" else if (guide.archived) "Archived" else "Guide"
            )
        }

        state.learnedItems.orEmpty().forEach { note ->
            val ts = maxOf(note.updatedAt, note.createdAt)
            out += RecentVaultItem(
                id = "recent_li_${note.id}",
                canonicalId = note.id,
                title = note.title.ifBlank { "Untitled note" },
                subtitle = "Note · ${note.domain?.takeIf { it.isNotBlank() } ?: note.category?.takeIf { it.isNotBlank() } ?: "General"}",
                sourceKind = RecentVaultSourceKind.LEARNED,
                timestampMs = ts,
                statusLabel = "Note"
            )
        }

        return out
            .sortedWith(compareByDescending<RecentVaultItem> { it.timestampMs }.thenBy { it.title.lowercase() })
            .take(safeLimit)
    }
}
