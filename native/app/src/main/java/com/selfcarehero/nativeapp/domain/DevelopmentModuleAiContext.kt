package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleLayout
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleProgress
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSpec
import com.selfcarehero.nativeapp.plugins.ExtensionCapabilityRegistry
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Projection of declared development-module metadata for the AI gateway.
 * Private module notes (reflections, assessment values, practice logs) are
 * never part of this shape — only manifest-declared structure and counts.
 */
data class AiDevelopmentModuleSource(
    val pluginId: String,
    val name: String,
    val description: String = "",
    val subdomainNames: List<String> = emptyList(),
    val skillNames: List<String> = emptyList(),
    val lessonTitles: List<String> = emptyList(),
    val lessonsDone: Int = 0,
    val aiAccess: Boolean = false,
    val hidden: Boolean = false,
    val archived: Boolean = false,
    val grantedToAi: Boolean = false
)

/**
 * PDM-T4/EXT-T9: builds capped AI context items from development modules.
 * Requires BOTH manifest `aiAccess = true` AND an explicit per-extension grant
 * of [CAPABILITY_ID]. Hidden/archived modules are excluded. Free-text module
 * notes never enter the source projection by construction.
 */
object DevelopmentModuleAiContext {
    const val SCOPE_ID = "development_modules"
    const val CAPABILITY_ID = "cairn.read.development_modules"
    const val MAX_ITEMS = 4
    private const val MAX_ITEM_CHARS = 360

    fun sourceFrom(
        pluginId: String,
        spec: DevelopmentModuleSpec,
        variables: Map<String, String>,
        hidden: Boolean,
        archived: Boolean,
        grantedToAi: Boolean
    ): AiDevelopmentModuleSource {
        val summary = DevelopmentModuleProgress.summarize(spec, variables)
        return AiDevelopmentModuleSource(
            pluginId = pluginId.trim(),
            name = spec.name,
            description = spec.description,
            subdomainNames = spec.subdomains.map { it.name },
            skillNames = spec.skills.map { it.name },
            lessonTitles = spec.lessons.map { it.title },
            lessonsDone = summary.lessonsDone,
            aiAccess = spec.aiAccess,
            hidden = hidden,
            archived = archived,
            grantedToAi = grantedToAi
        )
    }

    /**
     * Loads eligible source projections from the v3 store. File I/O stays on
     * [Dispatchers.IO] (EL-085); unreadable modules are skipped, never crashing.
     */
    suspend fun loadSources(store: ExtensionPlatformV3Store): List<AiDevelopmentModuleSource> =
        withContext(Dispatchers.IO) {
            val installed = runCatching { store.listInstalled() }.getOrDefault(emptyList())

            // 1. Existing: development modules (kind == KIND)
            val moduleSources = installed
                .filter { it.kind == DevelopmentModuleLayout.KIND }
                .mapNotNull { inst ->
                    val pkg = runCatching { store.loadPackage(inst.pluginId) }.getOrNull()
                        ?: return@mapNotNull null
                    val spec = pkg.developmentModule ?: return@mapNotNull null
                    val vars = runCatching { store.loadRuntimeState(inst.pluginId, pkg).variables }
                        .getOrDefault(emptyMap())
                    val granted = ExtensionCapabilityRegistry.grantsCover(
                        inst.grantedCapabilities.toSet(),
                        CAPABILITY_ID
                    )
                    sourceFrom(
                        pluginId = inst.pluginId,
                        spec = spec,
                        variables = vars,
                        hidden = vars[DevelopmentModuleLayout.KEY_HIDDEN] == "1",
                        archived = vars[DevelopmentModuleLayout.KEY_ARCHIVED] == "1",
                        grantedToAi = granted
                    )
                }
                .sortedBy { it.name.lowercase() }

            // 2. EXT-T9: non-module v3 extensions with aiAccess=true
            val extensionSources = installed
                .filter { it.kind != DevelopmentModuleLayout.KIND }
                .asSequence()
                .flatMap { inst ->
                    val pkg = runCatching { store.loadPackage(inst.pluginId) }.getOrNull()
                    if (pkg == null || !pkg.aiAccess) emptyList()
                    else {
                        val vars = runCatching { store.loadRuntimeState(inst.pluginId, pkg).variables }
                            .getOrDefault(emptyMap())
                        val granted = ExtensionCapabilityRegistry.grantsCover(
                            inst.grantedCapabilities.toSet(),
                            CAPABILITY_ID
                        )
                        single {
                            sourceFrom(
                                pluginId = inst.pluginId,
                                spec = pkg.developmentModule,
                                variables = vars,
                                hidden = vars[DevelopmentModuleLayout.KEY_HIDDEN] == "1",
                                archived = vars[DevelopmentModuleLayout.KEY_ARCHIVED] == "1",
                                grantedToAi = granted
                            )
                        }
                    }
                }
                .toList()
                .sortedBy { it.name.lowercase() }

            moduleSources ++ extensionSources
        }

    fun items(sources: List<AiDevelopmentModuleSource>): List<AiGatewayContextItem> =
        sources
            .filter { it.pluginId.isNotBlank() && it.aiAccess && it.grantedToAi && !it.hidden && !it.archived }
            .sortedBy { it.name.lowercase() }
            .take(MAX_ITEMS)
            .map { source ->
                val body = listOf(
                    "Module: ${source.name.take(60)}",
                    source.description.takeIf { it.isNotBlank() }?.let { "Purpose: ${it.take(180)}" },
                    source.subdomainNames.takeIf { it.isNotEmpty() }
                        ?.let { "Subdomains: ${it.joinToString(", ").take(160)}" },
                    source.skillNames.takeIf { it.isNotEmpty() }
                        ?.let { "Skills: ${it.joinToString(", ").take(200)}" },
                    source.lessonTitles.takeIf { it.isNotEmpty() }
                        ?.let { "Lessons: ${it.joinToString("; ").take(220)}" }
                ).filterNotNull().filter { it.isNotBlank() }.joinToString(" | ")
                AiGatewayContextItem(
                    id = "devmod:${source.pluginId}",
                    scope = SCOPE_ID,
                    label = "Development module: ${source.name.take(50)} " +
                        "(${source.lessonsDone}/${source.lessonTitles.size} lessons)",
                    text = SensitiveDataSanitizer.redactSensitiveText(body).take(MAX_ITEM_CHARS)
                )
            }
}
