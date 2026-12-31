package com.selfcarehero.nativeapp.plugins.studio

import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Json
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File
import java.util.Locale

@Serializable
data class StudioDraftRecord(
    val id: String,
    val name: String,
    val savedAtEpochMs: Long,
    val project: StudioProject
)

data class StudioDraftSummary(
    val id: String,
    val name: String,
    val savedAtEpochMs: Long,
    val screenCount: Int,
    val blockCount: Int
)

/**
 * EXT-T8: Studio V3 draft storage under the extension drafts area
 * (`cairn_extensions_v3/drafts/`). Drafts are local JSON, bounded in size,
 * atomically replaced, and never auto-installed.
 */
class StudioDraftStore(baseDir: File) {
    private val draftsDir = File(baseDir, "cairn_extensions_v3/drafts")
    private val lock = Any()

    companion object {
        const val MAX_DRAFT_BYTES = 128 * 1024
        const val MAX_DRAFTS = 32
    }

    private fun safeId(raw: String): String =
        raw.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9._-]+"), "_")
            .trim('_', '.', '-').take(64).ifBlank { "draft" }

    private fun fileFor(id: String): File = File(draftsDir, "${safeId(id)}.json")

    private fun writeAtomic(file: File, content: String) {
        synchronized(lock) {
            draftsDir.mkdirs()
            val tmp = File(draftsDir, "${file.name}.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun save(project: StudioProject, nowMs: Long = System.currentTimeMillis()): Result<StudioDraftSummary> = synchronized(lock) {
        val id = safeId(project.id)
        val record = StudioDraftRecord(
            id = id,
            name = project.name.trim().take(64).ifBlank { "Untitled Draft" },
            savedAtEpochMs = nowMs,
            project = project
        )
        val encoded = runCatching {
            PluginWorkspaceV2Json.strict.encodeToString(StudioDraftRecord.serializer(), record)
        }.getOrElse { err ->
            return@synchronized Result.failure(IllegalArgumentException("Draft could not be serialized: ${err.message}"))
        }
        val bytes = encoded.toByteArray(Charsets.UTF_8).size
        if (bytes > MAX_DRAFT_BYTES) {
            return@synchronized Result.failure(
                IllegalArgumentException("Draft is too large ($bytes bytes > $MAX_DRAFT_BYTES limit).")
            )
        }
        draftsDir.mkdirs()
        val existingCount = draftsDir.listFiles { f -> f.name.endsWith(".json") }?.size ?: 0
        if (!fileFor(id).exists() && existingCount >= MAX_DRAFTS) {
            return@synchronized Result.failure(
                IllegalArgumentException("Draft limit reached ($MAX_DRAFTS). Delete an old draft first.")
            )
        }
        writeAtomic(fileFor(id), encoded)
        Result.success(record.toSummary())
    }

    fun load(id: String): StudioProject? = synchronized(lock) {
        val file = fileFor(id)
        if (!file.exists()) return@synchronized null
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return@synchronized null
        if (text.toByteArray(Charsets.UTF_8).size > MAX_DRAFT_BYTES) return@synchronized null
        runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(StudioDraftRecord.serializer(), text).project
        }.getOrNull()
    }

    fun list(): List<StudioDraftSummary> = synchronized(lock) {
        if (!draftsDir.exists()) return@synchronized emptyList()
        draftsDir.listFiles { f -> f.name.endsWith(".json") && !f.name.endsWith(".tmp") }
            ?.mapNotNull { f ->
                runCatching {
                    if (f.length() > MAX_DRAFT_BYTES) return@runCatching null
                    val decoded = PluginWorkspaceV2Json.tolerant.decodeFromString(
                        StudioDraftRecord.serializer(), f.readText(Charsets.UTF_8)
                    )
                    StudioDraftRecord(
                        id = decoded.id.ifBlank { f.name.removeSuffix(".json") },
                        name = decoded.name,
                        savedAtEpochMs = decoded.savedAtEpochMs,
                        project = decoded.project
                    ).toSummary()
                }.getOrNull()
            }.orEmpty()
            .sortedByDescending { it.savedAtEpochMs }
    }

    fun delete(id: String): Boolean = synchronized(lock) {
        val file = fileFor(id)
        file.exists() && file.delete()
    }

    private fun StudioDraftRecord.toSummary(): StudioDraftSummary = StudioDraftSummary(
        id = id,
        name = name,
        savedAtEpochMs = savedAtEpochMs,
        screenCount = project.screens.size,
        blockCount = project.screens.sumOf { screen -> StudioBlueprintEngine.countNodes(screen.nodes) }
    )
}
