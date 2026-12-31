package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import java.io.File
import java.util.Locale

@Serializable
data class CrossSpaceEdgeRecord(
    val edgeId: String,
    val sourceKind: String,
    val sourceId: String,
    val targetKind: String,
    val targetId: String,
    val createdAtEpochMs: Long,
    val note: String = ""
)

@Serializable
private data class CrossSpaceEdgeStoreSnapshot(
    val version: Int = 1,
    val edges: List<CrossSpaceEdgeRecord> = emptyList()
)

/**
 * PDM-T4: bounded, atomic, file-backed store for user-created cross-space
 * edges (by-id only). Canonical records remain owned by their spaces; this
 * store only persists the declared connection. No Room schema change.
 */
class CrossSpaceEdgeStore(baseDir: File) {
    private val rootDir = File(baseDir, "cairn_cross_space_edges")
    private val file = File(rootDir, "edges.json")
    private val lock = Any()

    companion object {
        const val MAX_EDGES = 2000
        const val MAX_NOTE_CHARS = 160
    }

    private fun normalizeKind(raw: String): String? {
        val clean = raw.trim().lowercase(Locale.US)
        return CrossSpaceTargetKind.fromId(clean)?.id
    }

    private fun normalizeId(raw: String): String =
        raw.trim().take(120)

    private fun edgeId(sourceKind: String, sourceId: String, targetKind: String, targetId: String): String =
        "xse_${sourceKind}_${sourceId}_${targetKind}_${targetId}".lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_]+"), "_")
            .take(200)

    private fun readSnapshot(): CrossSpaceEdgeStoreSnapshot = synchronized(lock) {
        if (!file.exists()) return@synchronized CrossSpaceEdgeStoreSnapshot()
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
            ?: return@synchronized CrossSpaceEdgeStoreSnapshot()
        runCatching {
            SanctuaryJson.decodeFromString(CrossSpaceEdgeStoreSnapshot.serializer(), text)
        }.getOrElse { CrossSpaceEdgeStoreSnapshot() }
    }

    private fun writeAtomic(snapshot: CrossSpaceEdgeStoreSnapshot) {
        synchronized(lock) {
            rootDir.mkdirs()
            val tmp = File(rootDir, "edges.json.tmp")
            val encoded = SanctuaryJson.encodeToString(CrossSpaceEdgeStoreSnapshot.serializer(), snapshot)
            tmp.writeText(encoded, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(encoded, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun listEdges(): List<CrossSpaceEdgeRecord> = readSnapshot().edges
        .sortedByDescending { it.createdAtEpochMs }

    fun edgesForEndpoint(kind: String, id: String): List<CrossSpaceEdgeRecord> {
        val cleanKind = normalizeKind(kind) ?: return emptyList()
        val cleanId = normalizeId(id)
        if (cleanId.isBlank()) return emptyList()
        return listEdges().filter {
            (it.sourceKind == cleanKind && it.sourceId == cleanId) ||
                (it.targetKind == cleanKind && it.targetId == cleanId)
        }
    }

    /**
     * Validates and persists an edge. Fails closed on unknown kinds, missing
     * ids, self-links, duplicates, or when the target cap is reached.
     */
    fun addEdge(
        sourceKind: String,
        sourceId: String,
        targetKind: String,
        targetId: String,
        note: String = "",
        nowMs: Long = System.currentTimeMillis(),
        existingValidator: ((sourceKindId: String, sourceId: String, targetKindId: String, targetId: String, existing: List<Pair<String, String>>) -> CrossSpaceLinkValidation)? = null
    ): Result<CrossSpaceEdgeRecord> = synchronized(lock) {
        val srcKind = normalizeKind(sourceKind)
            ?: return@synchronized Result.failure(IllegalArgumentException("Unknown source kind '$sourceKind'."))
        val dstKind = normalizeKind(targetKind)
            ?: return@synchronized Result.failure(IllegalArgumentException("Unknown target kind '$targetKind'."))
        val srcId = normalizeId(sourceId)
        val dstId = normalizeId(targetId)
        if (srcId.isBlank() || dstId.isBlank()) {
            return@synchronized Result.failure(IllegalArgumentException("Both source and target IDs are required."))
        }
        if (srcKind == dstKind && srcId == dstId) {
            return@synchronized Result.failure(IllegalArgumentException("An item cannot be linked to itself."))
        }
        val snapshot = readSnapshot()
        val existingPairs = snapshot.edges.map { it.targetKind to it.targetId }
        val duplicate = snapshot.edges.any {
            it.sourceKind == srcKind && it.sourceId == srcId &&
                it.targetKind == dstKind && it.targetId == dstId
        }
        if (duplicate) {
            return@synchronized Result.failure(IllegalArgumentException("This cross-space connection already exists."))
        }
        if (snapshot.edges.size >= MAX_EDGES) {
            return@synchronized Result.failure(IllegalArgumentException("Cross-space link limit reached ($MAX_EDGES)."))
        }
        val validator = existingValidator
        if (validator != null) {
            val check = validator(srcKind, srcId, dstKind, dstId, existingPairs)
            if (!check.allowed) {
                return@synchronized Result.failure(IllegalArgumentException(check.reason))
            }
        }
        val record = CrossSpaceEdgeRecord(
            edgeId = edgeId(srcKind, srcId, dstKind, dstId),
            sourceKind = srcKind,
            sourceId = srcId,
            targetKind = dstKind,
            targetId = dstId,
            createdAtEpochMs = nowMs,
            note = note.trim().take(MAX_NOTE_CHARS)
        )
        writeAtomic(snapshot.copy(edges = snapshot.edges + record))
        Result.success(record)
    }

    fun removeEdge(edgeId: String): Boolean = synchronized(lock) {
        val clean = edgeId.trim()
        if (clean.isBlank()) return@synchronized false
        val snapshot = readSnapshot()
        val next = snapshot.edges.filterNot { it.edgeId == clean }
        if (next.size == snapshot.edges.size) return@synchronized false
        writeAtomic(snapshot.copy(edges = next))
        true
    }
}
