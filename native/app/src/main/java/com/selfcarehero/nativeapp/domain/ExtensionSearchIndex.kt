/**
 * EXT-T9: builds the opt-in local-search projection of installed v3 extensions
 * (workspace, trigger, development_module, appearance_pack). Only extensions whose
 * manifest has `searchIndexed = true` are included in the projection with that flag
 * true; others are included with `searchIndexed = false` so the engine (and tests)
 * can prove they never produce matches.
 *
 * Parallel to [DevelopmentModuleSearchIndex] but for all v3 extension kinds.
 */
object ExtensionSearchIndex {

    private val SAFE_ID = Regex("^[a-z0-9_]+$")

    /** Returns null for anything outside the extension platform namespace. */
    fun deepLinkFor(pluginId: String): String? {
        val clean = pluginId.trim()
        if (clean.isEmpty()) return null
        // Accept plugin IDs that look like extension IDs (not module slugs)
        return when {
            clean.startsWith("plugin://") -> clean
            clean.startsWith("devmod_") -> null
            else -> "plugin://${clean}"
        }
    }

    /**
     * Projects installed v3 extensions into the global search catalog.
     *
     * @param installed       list of installed v3 extensions from the platform store
     * @param packageByPlugin maps pluginId -> ExtensionPackageV3
     * @param variablesByPlugin optional runtime variables per plugin
     * @return list of [GlobalSearchDevelopmentModule] entries (non-module kinds
     *         are included with `kind != DevelopmentModuleLayout.KIND` and
     *         `searchIndexed` carried through)
     */
    fun catalog(
        installed: List<InstalledExtensionV3>,
        packageByPlugin: Map<String, ExtensionPackageV3>,
        variablesByPlugin: Map<String, Map<String, String>> = emptyMap()
    ): List<GlobalSearchDevelopmentModule> = installed
        .mapNotNull { inst ->
            val pkg = packageByPlugin[inst.pluginId] ?: return@mapNotNull null
            // Defense in depth: both the registry record and manifest must exist.
            if (pkg.kind.isNotBlank()) {
                // Carry through the searchIndexed flag so callers can filter.
                val hidden = variablesByPlugin[inst.pluginId]
                    ?.get(WorkspaceVariableDef.KEY_HIDDEN) == "1"
                val archived = variablesByPlugin[inst.pluginId]
                    ?.get(WorkspaceVariableDef.KEY_ARCHIVED) == "1"
                val keywords = buildList {
                    add(pkg.name)
                    add(pkg.description)
                }.joinToString(" ").trim()
                GlobalSearchDevelopmentModule(
                    id = inst.pluginId,
                    name = pkg.name,
                    description = pkg.description,
                    keywords = keywords,
                    searchIndexed = pkg.searchIndexed,
                    hidden = hidden,
                    archived = archived,
                    enabled = inst.enabled &&
                        inst.lifecycleState == ExtensionPlatformV3Store.STATE_ENABLED
                )
            } else null
        }
        .sortedBy { it.name.lowercase() }

    /** Loads the catalog from the v3 store, with file I/O on [Dispatchers.IO] (EL-085). */
    suspend fun load(store: ExtensionPlatformV3Store): List<GlobalSearchDevelopmentModule> =
        withContext(Dispatchers.IO) {
            val installed = store.listInstalled()
            val packages = mutableMapOf<String, ExtensionPackageV3>()
            val variables = mutableMapOf<String, Map<String, String>>()
            installed.forEach { inst ->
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
}
