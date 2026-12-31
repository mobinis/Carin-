package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleLayout
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.InstalledExtensionV3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * PDM-T4/EXT-T9: builds the opt-in local-search projection of installed
 * development modules. Reads only module metadata + layout flags; progress
 * notes and free-text answers are never indexed. Modules whose manifest has
 * `searchIndexed = false` are included in the projection with that flag false
 * so the engine (and tests) can prove they never produce matches.
 */
object DevelopmentModuleSearchIndex {

    private val SAFE_ID = Regex("^[a-z0-9_]+$")

    fun catalog(
        installed: List<InstalledExtensionV3>,
        packageByPlugin: Map<String, ExtensionPackageV3>,
        variablesByPlugin: Map<String, Map<String, String>> = emptyMap()
    ): List<GlobalSearchDevelopmentModule> = installed
        .filter { it.kind == DevelopmentModuleLayout.KIND }
        .mapNotNull { inst ->
            val pkg = packageByPlugin[inst.pluginId] ?: return@mapNotNull null
            // Defense in depth: both the registry record and manifest must be modules.
            if (pkg.kind != DevelopmentModuleLayout.KIND) return@mapNotNull null
            val spec = pkg.developmentModule ?: return@mapNotNull null
            val vars = variablesByPlugin[inst.pluginId].orEmpty()
            val hidden = vars[DevelopmentModuleLayout.KEY_HIDDEN] == "1"
            val archived = vars[DevelopmentModuleLayout.KEY_ARCHIVED] == "1"
            val keywords = buildList {
                add(spec.skills.joinToString(" ") { "${it.name} ${it.description}".trim() })
                add(spec.subdomains.joinToString(" ") { it.name })
                add(spec.milestones.joinToString(" ") { it.name })
            }.joinToString(" ").trim()
            GlobalSearchDevelopmentModule(
                id = inst.pluginId,
                name = spec.name,
                description = listOf(spec.subtitle.orEmpty(), spec.description)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                keywords = keywords,
                searchIndexed = spec.searchIndexed,
                hidden = hidden,
                archived = archived,
                enabled = inst.enabled &&
                    inst.lifecycleState == ExtensionPlatformV3Store.STATE_ENABLED
            )
        }
        .sortedBy { it.name.lowercase() }

    /** Loads the catalog from the v3 store, with file I/O on [Dispatchers.IO] (EL-085). */
    suspend fun load(store: ExtensionPlatformV3Store): List<GlobalSearchDevelopmentModule> =
        withContext(Dispatchers.IO) {
            val installed = store.listInstalled()
            val packages = mutableMapOf<String, ExtensionPackageV3>()
            val variables = mutableMapOf<String, Map<String, String>>()
            installed.filter { it.kind == DevelopmentModuleLayout.KIND }.forEach { inst ->
                val pkg = runCatching { store.loadPackage(inst.pluginId) }.getOrNull()
                if (pkg != null) {
                    packages[inst.pluginId] = pkg
                    runCatching { store.loadRuntimeState(inst.pluginId, pkg).variables }
                        .getOrNull()
                        ?.let { variables[inst.pluginId] = it }
                }
            }
            catalog(installed, packages, variables)
        }

    /**
     * Sanitized deep link shape `plugin://devmod_<slug>/` for opening a module.
     * Returns null for anything outside the module id namespace.
     */
    fun deepLinkFor(pluginId: String): String? {
        val clean = pluginId.trim()
        val prefix = DevelopmentModuleContract.DEVMOD_ID_PREFIX
        if (!clean.startsWith(prefix)) return null
        if (clean.removePrefix(prefix).isBlank()) return null
        if (clean.length > 64 || !SAFE_ID.matches(clean)) return null
        return "${DevelopmentModuleLayout.DEEP_LINK_PREFIX}$clean/"
    }
}
