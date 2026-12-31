package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3

/**
 * One by-id reference declared by a development module package variable
 * (`ref_<surface>:<canonicalId>`) or recorded after an approved canonical
 * write (`link_<surface>:<canonicalId>`). Modules never own canonical payloads;
 * this is only the typed pointer the host resolves read-only.
 */
data class DevelopmentModuleCanonicalRef(
    val surface: String,
    val targetId: String,
    val variableKey: String,
    val fromRuntime: Boolean = false
)

/**
 * Read-only resolution of a [DevelopmentModuleCanonicalRef] against canonical
 * state. Missing references stay visible with an honest unavailable marker.
 */
data class DevelopmentModuleResolvedRef(
    val ref: DevelopmentModuleCanonicalRef,
    val title: String,
    val subtitle: String,
    val exists: Boolean,
    val archived: Boolean = false
) {
    val surfaceLabel: String
        get() = when (ref.surface) {
            "plan.task" -> "Plan task"
            "plan.timeblock" -> "Plan time block"
            "learn.resource" -> "Learn resource"
            "vault.note" -> "Vault note"
            "vault.tag" -> "Vault tag"
            "vault.resource" -> "Vault resource"
            "growth.evidence_source" -> "Growth evidence"
            "scorecard.key" -> "Scorecard key"
            else -> ref.surface
        }
}

/**
 * PDM-T4: canonical by-id links for development modules (Plan tasks/blocks,
 * Learn items, Vault notes/tags). Resolution is pure and never writes to the
 * canonical record; callers link through approvals or evidence refs instead.
 */
object DevelopmentModuleCanonicalLinks {
    /** Package-declared reference prefix (`ref_<surface>:<id>`). */
    const val KEY_PREFIX = "ref_"
    /** Runtime-recorded link prefix written only after user approval (`link_<surface>:<id>`). */
    const val RUNTIME_LINK_PREFIX = "link_"

    fun refsFromPackage(pkg: ExtensionPackageV3): List<DevelopmentModuleCanonicalRef> =
        parseRefs(
            keys = pkg.variables.map { it.key },
            prefix = KEY_PREFIX,
            fromRuntime = false
        )

    /**
     * Links created by an approved canonical write from this module. Stored in
     * module runtime state as `link_<surface>:<canonicalId> = "1"`, so deleting
     * the module never deletes the canonical record and the link stays
     * inspectable only while the module state exists.
     */
    fun refsFromRuntimeVariables(variables: Map<String, String>): List<DevelopmentModuleCanonicalRef> =
        parseRefs(
            keys = variables.keys,
            prefix = RUNTIME_LINK_PREFIX,
            fromRuntime = true
        )

    fun allRefsFromPackageAndRuntime(
        pkg: ExtensionPackageV3,
        variables: Map<String, String>
    ): List<DevelopmentModuleCanonicalRef> =
        (refsFromPackage(pkg) + refsFromRuntimeVariables(variables))
            .distinctBy { it.surface to it.targetId }

    fun resolve(ref: DevelopmentModuleCanonicalRef, state: AppState): DevelopmentModuleResolvedRef {
        val id = ref.targetId.trim()
        if (id.isEmpty()) {
            return DevelopmentModuleResolvedRef(
                ref = ref,
                title = "${ref.surface} reference",
                subtitle = "No target id declared",
                exists = false
            )
        }
        return when (ref.surface) {
            "plan.task" -> {
                val task = state.connectedTasks.orEmpty().firstOrNull { it.id == id }
                when {
                    task == null -> missing(ref, "Plan task")
                    task.status.equals("archived", ignoreCase = true) -> DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = task.title,
                        subtitle = "Plan task · Archived",
                        exists = true,
                        archived = true
                    )
                    else -> DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = task.title,
                        subtitle = "Plan task · ${task.status.replace('_', ' ').replaceFirstChar { it.uppercase() }}",
                        exists = true
                    )
                }
            }
            "plan.timeblock" -> {
                val block = state.timeBlocks.orEmpty().firstOrNull { it.id == id }
                when {
                    block == null -> missing(ref, "Plan time block")
                    block.status.equals("retired", ignoreCase = true) ||
                        block.status.equals("cancelled", ignoreCase = true) -> DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = block.title,
                        subtitle = "Plan time block · Archived",
                        exists = true,
                        archived = true
                    )
                    else -> DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = block.title,
                        subtitle = "Plan time block · ${block.date} ${block.scheduledTime}".trim(),
                        exists = true
                    )
                }
            }
            "learn.resource" -> {
                val item = state.learnedItems.orEmpty().firstOrNull { it.id == id }
                if (item == null) {
                    missing(ref, "Learn resource")
                } else {
                    DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = item.title.ifBlank { "Untitled note" },
                        subtitle = "Learn · ${item.masteryLevel}",
                        exists = true
                    )
                }
            }
            "vault.note" -> {
                val learned = state.learnedItems.orEmpty().firstOrNull { it.id == id }
                val guide = state.fieldbookGuides.orEmpty().firstOrNull { it.id == id }
                val capture = state.captureInbox.orEmpty()
                    .firstOrNull { it.id == id && !it.status.equals("trashed", ignoreCase = true) }
                when {
                    learned != null -> DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = learned.title.ifBlank { "Untitled note" },
                        subtitle = "Vault · Thing Learned",
                        exists = true
                    )
                    guide != null -> DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = guide.title.ifBlank { "Untitled guide" },
                        subtitle = if (guide.archived) "Vault · Fieldbook guide (Archived)" else "Vault · Fieldbook guide",
                        exists = true,
                        archived = guide.archived
                    )
                    capture != null -> DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = capture.text.trim().lineSequence().firstOrNull()?.take(80).orEmpty().ifBlank { "Vault capture" },
                        subtitle = "Vault · ${capture.status.replaceFirstChar { it.uppercase() }} capture",
                        exists = true
                    )
                    else -> missing(ref, "Vault note")
                }
            }
            "vault.tag" -> {
                val tagName = state.sharedTags.firstOrNull { it.id == id || it.name.equals(id, ignoreCase = true) }?.name
                    ?: id
                val known = state.sharedTags.any { it.id == id || it.name.equals(id, ignoreCase = true) } ||
                    state.learnedItems.orEmpty().any { id in it.tags } ||
                    state.fieldbookGuides.orEmpty().any { id in it.tags || id in it.contextTags } ||
                    state.videoResources.any { id in it.tags } ||
                    state.connectedTasks.orEmpty().any { id in it.tags } ||
                    state.connectedGoals.orEmpty().any { id in it.tags }
                if (!known) {
                    missing(ref, "Vault tag")
                } else {
                    DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = tagName,
                        subtitle = "Vault tag",
                        exists = true
                    )
                }
            }
            "vault.resource" -> {
                val resource = VaultWorkspaceEngine.savedResources(state)
                    .firstOrNull { it.canonicalId == id || it.id == id }
                if (resource == null) {
                    missing(ref, "Vault resource")
                } else {
                    DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = resource.title,
                        subtitle = "Vault · ${resource.type.label} · ${resource.statusLabel}",
                        exists = true
                    )
                }
            }
            "growth.evidence_source" -> {
                val summary = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(
                    state = state,
                    isUnlocked = true,
                    todayStr = DateTimeUtils.todayStr()
                )
                val match = summary.entriesByType.values.flatten().firstOrNull { it.id == id }
                if (match == null) {
                    missing(ref, "Growth evidence")
                } else {
                    DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = match.title,
                        subtitle = "Growth evidence · ${match.type.label}",
                        exists = true
                    )
                }
            }
            "scorecard.key" -> {
                val scorecardValue = state.userSettings?.get(id)?.toString()?.trim('"')
                if (scorecardValue.isNullOrBlank()) {
                    missing(ref, "Scorecard key")
                } else {
                    DevelopmentModuleResolvedRef(
                        ref = ref,
                        title = scorecardValue.take(80),
                        subtitle = "Scorecard key · $id",
                        exists = true
                    )
                }
            }
            else -> missing(ref, ref.surface)
        }
    }

    fun resolvePackage(pkg: ExtensionPackageV3, state: AppState): List<DevelopmentModuleResolvedRef> =
        refsFromPackage(pkg).map { resolve(it, state) }

    fun resolveAll(
        pkg: ExtensionPackageV3,
        variables: Map<String, String>,
        state: AppState
    ): List<DevelopmentModuleResolvedRef> =
        allRefsFromPackageAndRuntime(pkg, variables).map { resolve(it, state) }

    /** Runtime variable key recording an approved canonical write for display/resolution. */
    fun runtimeLinkVariableKey(surface: String, canonicalId: String): String? {
        val cleanSurface = surface.trim()
        val cleanId = canonicalId.trim()
        if (cleanSurface !in DevelopmentModuleContract.ALLOWED_CANONICAL_REF_SURFACES) return null
        if (cleanId.isEmpty()) return null
        return "$RUNTIME_LINK_PREFIX$cleanSurface:$cleanId"
    }

    private fun parseRefs(
        keys: Collection<String>,
        prefix: String,
        fromRuntime: Boolean
    ): List<DevelopmentModuleCanonicalRef> = keys
        .map { it.trim() }
        .filter { it.startsWith(prefix) }
        .mapNotNull { key ->
            val body = key.removePrefix(prefix).trim()
            if (body.isEmpty()) return@mapNotNull null
            val surface = body.substringBefore(':').trim()
            val targetId = if (body.contains(':')) body.substringAfter(':').trim() else ""
            if (surface !in DevelopmentModuleContract.ALLOWED_CANONICAL_REF_SURFACES) return@mapNotNull null
            DevelopmentModuleCanonicalRef(
                surface = surface,
                targetId = targetId,
                variableKey = key,
                fromRuntime = fromRuntime
            )
        }
        .distinctBy { it.surface to it.targetId }

    private fun missing(ref: DevelopmentModuleCanonicalRef, label: String): DevelopmentModuleResolvedRef =
        DevelopmentModuleResolvedRef(
            ref = ref,
            title = "$label unavailable",
            subtitle = "Referenced id '${ref.targetId}' was not found",
            exists = false
        )
}
