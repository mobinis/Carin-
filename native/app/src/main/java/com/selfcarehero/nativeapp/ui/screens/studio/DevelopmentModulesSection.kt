package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DevelopmentModuleApprovals
import com.selfcarehero.nativeapp.domain.DevelopmentModuleCanonicalLinks
import com.selfcarehero.nativeapp.domain.DevelopmentModuleEvidenceBridge
import com.selfcarehero.nativeapp.domain.GrowthEvidenceSourceRef
import com.selfcarehero.nativeapp.domain.PendingDevelopmentModuleAction
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleActivityOption
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleAssessment
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleAssessmentScale
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleExercise
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleMilestone
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleProgress
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleRoutine
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleScenario
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleScenarioTurn
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSkill
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.plugins.InstalledExtensionV3
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Json
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * PDM-T2/T3 vertical slice controller. Owns the v3 extension store instance
 * for the Develop surface and keeps all file I/O on [Dispatchers.IO] (the app
 * runs StrictMode disk checks in debug — see EL-085). State is Compose state so
 * the section recomposes after create/pause/refresh.
 */
class DevelopmentModulesController(
    private val store: ExtensionPlatformV3Store
) {
    /**
     * Installed modules plus their module-owned layout flags (D-PDM-4: layout
     * lives in the module's namespaced runtime-state variables, not the
     * registry, so it survives pause/rename/update and stays removable with
     * the module's data).
     */
    var entries by mutableStateOf<List<DevelopmentModuleEntry>>(emptyList())
        private set

    /** Main Develop list: not hidden, not archived; pinned first, then order, then install time. */
    val visibleEntries: List<DevelopmentModuleEntry>
        get() = entries
            .filter { !it.layout.hidden && !it.layout.archived }
            .sortedWith(
                compareBy(
                    { !it.layout.pinned },
                    { it.layout.order },
                    { it.installed.installedAtEpochMs },
                    { it.installed.name.lowercase() }
                )
            )

    /** Visible modules only; existing UI/tests use this view. */
    val modules: List<InstalledExtensionV3>
        get() = visibleEntries.map { it.installed }

    val hiddenEntries: List<DevelopmentModuleEntry>
        get() = entries
            .filter { it.layout.hidden && !it.layout.archived }
            .sortedBy { it.installed.name.lowercase() }

    val archivedEntries: List<DevelopmentModuleEntry>
        get() = entries
            .filter { it.layout.archived }
            .sortedBy { it.installed.name.lowercase() }

    fun entryById(pluginId: String): DevelopmentModuleEntry? =
        entries.firstOrNull { it.installed.pluginId == pluginId }

    var loading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        internal set

    var showCreateDialog by mutableStateOf(false)
    var selectedModuleId by mutableStateOf<String?>(null)

    suspend fun refresh() {
        loading = true
        val result = withContext(Dispatchers.IO) {
            runCatching {
                store.listInstalled()
                    .filter { it.kind == KIND_DEVELOPMENT_MODULE }
                    .map { installed ->
                        DevelopmentModuleEntry(
                            installed = installed,
                            layout = readLayout(installed.pluginId)
                        )
                    }
            }
        }
        loading = false
        result
            .onSuccess {
                entries = it
                errorMessage = null
            }
            .onFailure {
                errorMessage = "Could not load development modules."
            }
    }

    private fun readLayout(pluginId: String): ModuleLayout {
        val vars = runCatching { store.loadRuntimeState(pluginId).variables }
            .getOrDefault(emptyMap())
        return ModuleLayout(
            pinned = vars[KEY_PINNED] == "1",
            hidden = vars[KEY_HIDDEN] == "1",
            archived = vars[KEY_ARCHIVED] == "1",
            order = vars[KEY_ORDER]?.toIntOrNull() ?: Int.MAX_VALUE
        )
    }

    /**
     * Collision-safe deterministic `devmod_<slug>[_n]` id. Truncates the slug
     * so the suffix keeps the id inside the 64-char validator limit.
     */
    private fun allocatePluginId(displayName: String, existingIds: Set<String>): String {
        val slug = DevelopmentModuleFactory.slugify(displayName).take(MAX_SLUG_LENGTH)
        val base = DevelopmentModuleContract.DEVMOD_ID_PREFIX + slug
        var candidate = base
        var suffix = 2
        while (candidate in existingIds) {
            val tail = "_$suffix"
            candidate = base.take(MAX_PLUGIN_ID_LENGTH - tail.length) + tail
            suffix += 1
        }
        return candidate
    }

    /**
     * Validates through [DevelopmentModuleContract] before staged install, then
     * activates via the platform lifecycle. Returns true on success.
     */
    suspend fun createModule(displayName: String, templateId: String): Boolean {
        return createModule(
            DevelopmentModuleFactory.BuilderConfig(
                displayName = displayName,
                templateId = templateId
            )
        )
    }

    suspend fun createModule(config: DevelopmentModuleFactory.BuilderConfig): Boolean {
        errorMessage = null
        val failure: String? = withContext(Dispatchers.IO) {
            try {
                val existingIds = store.listInstalled().map { it.pluginId }.toHashSet()
                val pluginId = config.pluginId ?: allocatePluginId(config.displayName, existingIds)
                val pkg = DevelopmentModuleFactory.createPackage(config.copy(pluginId = pluginId))
                val validationError = DevelopmentModuleFactory.firstValidationError(pkg)
                if (validationError != null) {
                    validationError
                } else {
                    store.installOrUpdate(
                        pkg = pkg,
                        approvedCapabilities = pkg.requestedCapabilities,
                        selectedPlacements = pkg.placements
                    ).getOrThrow()
                    null
                }
            } catch (t: Throwable) {
                t.message ?: "Could not create the module."
            }
        }
        return if (failure == null) {
            refresh()
            true
        } else {
            errorMessage = failure
            false
        }
    }

    suspend fun setPaused(pluginId: String, paused: Boolean) {
        withContext(Dispatchers.IO) {
            runCatching { store.setEnabled(pluginId, enabled = !paused) }
        }
        refresh()
    }

    private suspend fun setLayoutFlag(pluginId: String, key: String, enabled: Boolean) {
        updateVariables(pluginId) { vars -> if (enabled) vars[key] = "1" else vars.remove(key) }
    }

    suspend fun setPinned(pluginId: String, pinned: Boolean) {
        setLayoutFlag(pluginId, KEY_PINNED, pinned)
        refresh()
    }

    suspend fun setHidden(pluginId: String, hidden: Boolean) {
        setLayoutFlag(pluginId, KEY_HIDDEN, hidden)
        refresh()
    }

    /** Archiving pauses execution but keeps the module package and its progress for restore. */
    suspend fun setArchived(pluginId: String, archived: Boolean) {
        if (archived) {
            withContext(Dispatchers.IO) {
                runCatching { store.setEnabled(pluginId, enabled = false) }
            }
        }
        setLayoutFlag(pluginId, KEY_ARCHIVED, archived)
        refresh()
    }

    /** Moves a visible module one slot up or down and persists the order for all visible modules. */
    suspend fun moveModule(pluginId: String, up: Boolean): Boolean {
        val visibleIds = visibleEntries.map { it.installed.pluginId }.toMutableList()
        val index = visibleIds.indexOf(pluginId)
        if (index < 0) return false
        val swapWith = if (up) index - 1 else index + 1
        if (swapWith !in visibleIds.indices) return false
        val moved = visibleIds[index]
        visibleIds[index] = visibleIds[swapWith]
        visibleIds[swapWith] = moved
        visibleIds.forEachIndexed { position, id ->
            updateVariables(id) { vars -> vars[KEY_ORDER] = position.toString() }
        }
        refresh()
        return true
    }

    /** Renames the module in place (same pluginId, bumped versionCode, progress preserved). */
    suspend fun renameModule(pluginId: String, newName: String): Boolean {
        errorMessage = null
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) {
            errorMessage = "Module name cannot be empty."
            return false
        }
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val pkg = store.loadPackage(pluginId)
                    ?: error("This module's package file is missing.")
                val installed = store.listInstalled().firstOrNull { it.pluginId == pluginId }
                val spec = pkg.developmentModule
                val nextVersionCode = (installed?.versionCode ?: pkg.versionCode) + 1
                val renamed = pkg.copy(
                    name = trimmed,
                    screens = pkg.screens.map { screen ->
                        if (screen.id == spec?.landingScreenId) screen.copy(title = trimmed) else screen
                    },
                    developmentModule = spec?.copy(name = trimmed),
                    versionCode = nextVersionCode,
                    packageSha256 = ""
                ).let { it.copy(packageSha256 = ExtensionPlatformV3Validator.computePackageSha256(it)) }
                DevelopmentModuleFactory.firstValidationError(renamed)?.let { error(it) }
                store.installOrUpdate(
                    pkg = renamed,
                    approvedCapabilities = installed?.grantedCapabilities ?: renamed.requestedCapabilities,
                    selectedPlacements = installed?.activePlacements?.takeIf { it.isNotEmpty() } ?: renamed.placements
                ).getOrThrow()
                // installOrUpdate activates the module; preserve a paused state.
                if (installed != null && !installed.enabled) {
                    store.setEnabled(pluginId, enabled = false).getOrThrow()
                }
            }
        }
        val failure = result.exceptionOrNull()
        if (failure != null) {
            errorMessage = failure.message ?: "Could not rename the module."
            return false
        }
        refresh()
        return true
    }

    /**
     * Duplicates the module package under a fresh id with empty progress.
     * Privacy flags reset to private/off (`aiAccess = false`, `searchIndexed = false`).
     */
    suspend fun duplicateModule(pluginId: String): String? {
        errorMessage = null
        val newId: String? = withContext(Dispatchers.IO) {
            try {
                val pkg = store.loadPackage(pluginId)
                    ?: error("This module's package file is missing.")
                val installed = store.listInstalled().firstOrNull { it.pluginId == pluginId }
                val copyName = "${pkg.name.take(60)} Copy"
                val existingIds = store.listInstalled().map { it.pluginId }.toHashSet()
                val id = allocatePluginId(copyName, existingIds)
                val spec = pkg.developmentModule
                val copied = pkg.copy(
                    pluginId = id,
                    name = copyName,
                    version = "1.0.0",
                    versionCode = 1,
                    screens = pkg.screens.map { screen ->
                        if (screen.id == spec?.landingScreenId) screen.copy(title = copyName) else screen
                    },
                    developmentModule = spec?.copy(
                        name = copyName,
                        aiAccess = false,
                        searchIndexed = false
                    ),
                    packageSha256 = ""
                ).let { it.copy(packageSha256 = ExtensionPlatformV3Validator.computePackageSha256(it)) }
                DevelopmentModuleFactory.firstValidationError(copied)?.let { error(it) }
                store.installOrUpdate(
                    pkg = copied,
                    approvedCapabilities = installed?.grantedCapabilities ?: copied.requestedCapabilities,
                    selectedPlacements = copied.placements
                ).getOrThrow()
                id
            } catch (t: Throwable) {
                errorMessage = t.message ?: "Could not duplicate the module."
                null
            }
        }
        if (newId != null) refresh()
        return newId
    }

    /** Serializes the module package JSON (same format accepted by the v3 strict importer). */
    suspend fun exportModuleJson(pluginId: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val pkg = store.loadPackage(pluginId)
                    ?: error("This module's package file is missing.")
                PluginWorkspaceV2Json.strict.encodeToString(ExtensionPackageV3.serializer(), pkg)
            }.onFailure {
                errorMessage = it.message ?: "Could not export the module."
            }.getOrNull()
        }

    /**
     * Deletes the module package and its private progress. Canonical records
     * live outside the module (journal/evidence stores) and are only unlinked,
     * never deleted, by this operation.
     */
    suspend fun deleteModule(pluginId: String): Boolean {
        errorMessage = null
        val deleted = withContext(Dispatchers.IO) {
            runCatching { store.uninstall(pluginId, keepData = false) }.getOrDefault(false)
        }
        if (selectedModuleId == pluginId) selectedModuleId = null
        if (deleted) {
            refresh()
        } else {
            errorMessage = "Could not delete the module."
        }
        return deleted
    }

    suspend fun loadPackage(pluginId: String): ExtensionPackageV3? =
        withContext(Dispatchers.IO) {
            runCatching { store.loadPackage(pluginId) }.getOrNull()
        }

    /** Reads module-owned progress variables (namespaced extension state, D-PDM-4). */
    suspend fun loadProgress(pluginId: String): ModuleProgress =
        withContext(Dispatchers.IO) {
            val pkg = store.loadPackage(pluginId)
            val vars = if (pkg != null) {
                runCatching { store.loadRuntimeState(pluginId, pkg).variables }.getOrDefault(emptyMap())
            } else {
                emptyMap()
            }
            ModuleProgress(vars)
        }

    private suspend fun updateVariables(
        pluginId: String,
        block: (MutableMap<String, String>) -> Unit
    ): ModuleProgress? = withContext(Dispatchers.IO) {
        val pkg = store.loadPackage(pluginId) ?: return@withContext null
        val state = runCatching { store.loadRuntimeState(pluginId, pkg) }.getOrNull()
            ?: return@withContext null
        val vars = state.variables.toMutableMap()
        block(vars)
        runCatching {
            store.saveRuntimeState(
                state.copy(variables = vars, updatedAtEpochMs = System.currentTimeMillis())
            )
        }.getOrNull() ?: return@withContext null
        ModuleProgress(vars)
    }

    suspend fun setLessonDone(pluginId: String, lessonId: String, done: Boolean): ModuleProgress? =
        updateVariables(pluginId) { vars ->
            val key = DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + lessonId
            if (done) vars[key] = "1" else vars.remove(key)
        }

    suspend fun saveReflection(pluginId: String, exerciseId: String, text: String): ModuleProgress? =
        updateVariables(pluginId) { vars ->
            vars[DevelopmentModuleProgress.KEY_REFLECTION_PREFIX + exerciseId] = text
        }

    suspend fun saveAssessment(
        pluginId: String,
        assessmentId: String,
        values: Map<String, Int>
    ): ModuleProgress? = updateVariables(pluginId) { vars ->
        vars[DevelopmentModuleProgress.KEY_ASSESSMENT_PREFIX + assessmentId] =
            values.entries.joinToString(",") { "${it.key}:${it.value}" }
        vars[DevelopmentModuleProgress.KEY_ASSESSMENT_HISTORY] =
            vars[DevelopmentModuleProgress.KEY_ASSESSMENT_HISTORY].orEmpty() +
                "${System.currentTimeMillis()}|$assessmentId;"
    }

    suspend fun logPracticeReps(pluginId: String, reps: Int): ModuleProgress? =
        updateVariables(pluginId) { vars ->
            val total = (vars[DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL]?.toIntOrNull() ?: 0) + reps
            vars[DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL] = total.coerceAtLeast(0).toString()
            vars[DevelopmentModuleProgress.KEY_PRACTICE_LOG] =
                vars[DevelopmentModuleProgress.KEY_PRACTICE_LOG].orEmpty() +
                    "${System.currentTimeMillis()}:$reps;"
        }

    private companion object {
        const val KIND_DEVELOPMENT_MODULE = com.selfcarehero.nativeapp.plugins.DevelopmentModuleLayout.KIND
        const val KEY_PINNED = com.selfcarehero.nativeapp.plugins.DevelopmentModuleLayout.KEY_PINNED
        const val KEY_HIDDEN = com.selfcarehero.nativeapp.plugins.DevelopmentModuleLayout.KEY_HIDDEN
        const val KEY_ARCHIVED = com.selfcarehero.nativeapp.plugins.DevelopmentModuleLayout.KEY_ARCHIVED
        const val KEY_ORDER = com.selfcarehero.nativeapp.plugins.DevelopmentModuleLayout.KEY_ORDER
        const val MAX_PLUGIN_ID_LENGTH = 64
        const val MAX_SLUG_LENGTH = 48
    }
}

/** Module-owned layout flags persisted in the module's runtime-state variables. */
data class ModuleLayout(
    val pinned: Boolean = false,
    val hidden: Boolean = false,
    val archived: Boolean = false,
    val order: Int = Int.MAX_VALUE
)

data class DevelopmentModuleEntry(
    val installed: InstalledExtensionV3,
    val layout: ModuleLayout = ModuleLayout()
)

/**
 * Progress view over the module's namespaced runtime-state variables. All
 * progress is module-owned (D-PDM-4); unassessed evidence stays absent.
 */
data class ModuleProgress(val variables: Map<String, String> = emptyMap()) {
    fun isLessonDone(lessonId: String): Boolean =
        variables[DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + lessonId] == "1"
    fun reflection(exerciseId: String): String =
        variables[DevelopmentModuleProgress.KEY_REFLECTION_PREFIX + exerciseId].orEmpty()
    fun assessmentValues(assessmentId: String): Map<String, Int> =
        variables[DevelopmentModuleProgress.KEY_ASSESSMENT_PREFIX + assessmentId]
            .orEmpty()
            .split(",")
            .filter { it.contains(":") }
            .associate { entry ->
                val parts = entry.split(":", limit = 2)
                parts[0] to (parts.getOrNull(1)?.toIntOrNull() ?: 0)
            }
    val practiceReps: Int
        get() = variables[DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL]?.toIntOrNull() ?: 0
}

@Composable
fun rememberDevelopmentModulesController(): DevelopmentModulesController {
    val context = LocalContext.current
    return remember {
        // Derive the CE files directory from ApplicationInfo.dataDir instead of
        // calling Context.filesDir, whose first resolution performs a
        // File.exists() disk stat on the main thread (StrictMode DiskReadViolation).
        val filesDir = File(context.applicationInfo.dataDir, "files")
        DevelopmentModulesController(ExtensionPlatformV3Store(filesDir))
    }
}

/**
 * You → Develop → Development Modules card. Added as a single LazyColumn item
 * at the end of `youDevelopmentSection`; all pre-existing Develop rows remain
 * untouched above it.
 */
@Composable
fun DevelopmentModulesCard(
    modifier: Modifier = Modifier,
    /** Test/preview injection point; production callers leave this null. */
    controller: DevelopmentModulesController? = null,
    /** Canonical state used to resolve module by-id links read-only. */
    appState: AppState? = null,
    /** Host-owned pending canonical-write proposals from modules. */
    pendingActions: List<PendingDevelopmentModuleAction> = emptyList(),
    onProposeAction: ((PendingDevelopmentModuleAction) -> Unit)? = null,
    onApproveAction: ((String) -> Unit)? = null,
    onRejectAction: ((String) -> Unit)? = null,
    onRegisterEvidence: ((List<GrowthEvidenceSourceRef>) -> Unit)? = null,
    onListCrossSpaceEdges: (suspend (String, String) -> List<com.selfcarehero.nativeapp.domain.CrossSpaceEdgeRecord>)? = null,
    onRemoveCrossSpaceEdge: ((String) -> Unit)? = null,
    onAddCrossSpaceEdge: (suspend (String, String, String, String, String) -> Boolean)? = null
) {
    val rememberedController = rememberDevelopmentModulesController()
    val activeController = controller ?: rememberedController
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(activeController) {
        activeController.refresh()
    }

    CairnCard(modifier = modifier) {
        CairnSectionTitle(
            title = "Development Modules",
            subtitle = "Guided skill modules that live on this device. Start from a template, open a module to work through its activities, and pin, reorder, hide, archive or pause it anytime.",
            icon = CairnIcons.Compass,
            badgeText = if (activeController.entries.isEmpty()) null else "${activeController.entries.size}"
        )

        if (pendingActions.isNotEmpty()) {
            DevelopmentModulePendingActionsPanel(
                actions = pendingActions,
                onApprove = onApproveAction,
                onReject = onRejectAction
            )
        }

        val visibleEntries = activeController.visibleEntries
        if (visibleEntries.isEmpty()) {
            CairnSunkenBox {
                Text(
                    text = if (activeController.loading) {
                        "Loading modules…"
                    } else if (activeController.entries.isEmpty()) {
                        "No development modules yet. Add one from a template — blank, skill builder, practice tracker, course style, reflection journal, or Public Speaking Studio."
                    } else {
                        "All modules are hidden or archived. Open one below to unhide or restore it."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        } else {
            visibleEntries.forEach { entry ->
                val module = entry.installed
                DevelopmentModuleRow(
                    module = module,
                    pinned = entry.layout.pinned,
                    onOpen = { activeController.selectedModuleId = module.pluginId },
                    onTogglePaused = {
                        scope.launch { activeController.setPaused(module.pluginId, module.enabled) }
                    }
                )
            }
        }

        val hiddenEntries = activeController.hiddenEntries
        if (hiddenEntries.isNotEmpty()) {
            Text(
                text = "Hidden (${hiddenEntries.size})",
                style = MaterialTheme.typography.titleSmall,
                color = style.text2
            )
            hiddenEntries.forEach { entry ->
                val module = entry.installed
                DevelopmentModuleRow(
                    module = module,
                    tagText = "Hidden",
                    onOpen = { activeController.selectedModuleId = module.pluginId },
                    onTogglePaused = {
                        scope.launch { activeController.setPaused(module.pluginId, module.enabled) }
                    }
                )
            }
        }

        val archivedEntries = activeController.archivedEntries
        if (archivedEntries.isNotEmpty()) {
            Text(
                text = "Archived (${archivedEntries.size})",
                style = MaterialTheme.typography.titleSmall,
                color = style.text2
            )
            archivedEntries.forEach { entry ->
                val module = entry.installed
                DevelopmentModuleRow(
                    module = module,
                    tagText = "Archived",
                    onOpen = { activeController.selectedModuleId = module.pluginId },
                    onTogglePaused = null
                )
            }
        }

        activeController.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = style.danger
            )
        }

        CairnPrimaryButton(
            onClick = {
                activeController.errorMessage = null
                activeController.showCreateDialog = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Add Development Module")
        }
    }

    if (activeController.showCreateDialog) {
        CreateDevelopmentModuleDialog(controller = activeController)
    }
    activeController.selectedModuleId?.let { moduleId ->
        DevelopmentModuleDetailDialog(
            moduleId = moduleId,
            controller = activeController,
            appState = appState,
            pendingActions = pendingActions.filter { it.pluginId == moduleId },
            onProposeAction = onProposeAction,
            onApproveAction = onApproveAction,
            onRejectAction = onRejectAction,
            onRegisterEvidence = onRegisterEvidence,
            onListCrossSpaceEdges = onListCrossSpaceEdges,
            onRemoveCrossSpaceEdge = onRemoveCrossSpaceEdge,
            onAddCrossSpaceEdge = onAddCrossSpaceEdge,
            onDismiss = { activeController.selectedModuleId = null }
        )
    }
}

@Composable
private fun DevelopmentModulePendingActionsPanel(
    actions: List<PendingDevelopmentModuleAction>,
    onApprove: ((String) -> Unit)?,
    onReject: ((String) -> Unit)?
) {
    if (actions.isEmpty()) return
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Pending approvals (${actions.size})",
            style = MaterialTheme.typography.titleSmall,
            color = style.text
        )
        Text(
            text = "A module proposed these canonical Cairn records. Nothing is written until you approve; declining leaves Cairn unchanged.",
            style = MaterialTheme.typography.labelSmall,
            color = style.text2
        )
        actions.forEach { action ->
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = style.warnSoft,
                border = BorderStroke(1.dp, style.warn),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = action.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = style.text
                    )
                    Text(
                        text = action.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onApprove != null) {
                            CairnPrimaryButton(
                                onClick = { onApprove(action.actionId) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Approve") }
                        }
                        if (onReject != null) {
                            CairnSecondaryButton(
                                onClick = { onReject(action.actionId) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Decline") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevelopmentModuleRow(
    module: InstalledExtensionV3,
    onOpen: () -> Unit,
    onTogglePaused: (() -> Unit)?,
    pinned: Boolean = false,
    tagText: String? = null
) {
    val style = LocalSanctuaryStyle.current
    val badgeText = tagText
        ?: if (pinned) "Pinned · ${statusLabel(module.lifecycleState)}" else statusLabel(module.lifecycleState)
    CairnSunkenBox(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                CairnIcons.Layers,
                contentDescription = null,
                tint = style.emberText,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = module.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = module.description.ifBlank { statusLabel(module.lifecycleState) },
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnTagBadge(text = badgeText)
            if (onTogglePaused != null) {
                IconButton(onClick = onTogglePaused) {
                    Icon(
                        imageVector = if (module.enabled) CairnIcons.Pause else CairnIcons.Play,
                        contentDescription = if (module.enabled) "Pause module" else "Resume module",
                        tint = style.text2
                    )
                }
            }
            Icon(
                CairnIcons.ChevronRight,
                contentDescription = "Open module",
                tint = style.text3,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Deterministic unique id for a newly authored item (`prefix_1`, `prefix_2`, ...). */
private fun nextAuthoringId(prefix: String, used: Collection<String>): String {
    val usedSet = used.toSet()
    var n = 1
    while ("${prefix}_$n" in usedSet) n += 1
    return "${prefix}_$n"
}

@Composable
private fun AuthoringItemEditor(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { onChange(it.take(80)) },
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        CairnSecondaryButton(onClick = onRemove) {
            Text("Remove")
        }
    }
}

@Composable
private fun CreateDevelopmentModuleDialog(controller: DevelopmentModulesController) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var focusArea by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var templateId by remember { mutableStateOf(DevelopmentModuleFactory.TEMPLATE_BLANK) }
    var includeLessons by remember { mutableStateOf(true) }
    var includeExercises by remember { mutableStateOf(true) }
    var includeScenarios by remember { mutableStateOf(true) }
    var includeAssessments by remember { mutableStateOf(true) }
    var includeRoutines by remember { mutableStateOf(true) }
    var includePracticeLog by remember { mutableStateOf(true) }
    var searchIndexed by remember { mutableStateOf(false) }
    var aiAccess by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }

    // PDM-T2 authoring: seed editable structure/activities from the selected
    // template; switching template resets edits back to that template's content.
    val templateDefaults = remember(templateId) { DevelopmentModuleFactory.defaultContent(templateId) }
    var skills by remember(templateId) { mutableStateOf(templateDefaults.skills) }
    var milestones by remember(templateId) { mutableStateOf(templateDefaults.milestones) }
    var lessons by remember(templateId) { mutableStateOf(templateDefaults.lessons) }
    var exercises by remember(templateId) { mutableStateOf(templateDefaults.exercises) }
    var scenarios by remember(templateId) { mutableStateOf(templateDefaults.scenarios) }
    var assessments by remember(templateId) { mutableStateOf(templateDefaults.assessments) }
    var routines by remember(templateId) { mutableStateOf(templateDefaults.routines) }

    val totalSteps = 8
    val stepLabels = listOf(
        "Template", "Identity", "Purpose", "Activities", "Tracking", "Privacy & AI", "Review", "Create"
    )

    fun config() = DevelopmentModuleFactory.BuilderConfig(
        displayName = name.trim(),
        templateId = templateId,
        purpose = purpose.trim(),
        focusArea = focusArea.trim(),
        includeLessons = includeLessons,
        includeExercises = includeExercises,
        includeScenarios = includeScenarios,
        includeAssessments = includeAssessments,
        includeRoutines = includeRoutines,
        includePracticeLog = includePracticeLog,
        searchIndexed = searchIndexed,
        aiAccess = aiAccess,
        customSkills = skills,
        customMilestones = milestones,
        customLessons = lessons,
        customExercises = exercises,
        customScenarios = scenarios,
        customAssessments = assessments,
        customRoutines = routines
    )

    Dialog(
        onDismissRequest = { if (!creating) controller.showCreateDialog = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "New Development Module",
                    style = MaterialTheme.typography.titleLarge,
                    color = style.text
                )
                Text(
                    text = "Step ${step + 1} of $totalSteps · ${stepLabels[step]}",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.emberText
                )
                CairnProgressTrack(
                    progress = ((step + 1).toFloat() / totalSteps.toFloat()),
                    indicatorColor = style.ember
                )

                when (step) {
                    0 -> {
                        Text("Choose a starting template. You can shape it in the next steps.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        DevelopmentModuleFactory.templates.forEach { template ->
                            TemplateOptionRow(
                                option = template,
                                selected = templateId == template.id,
                                onSelect = { templateId = template.id }
                            )
                        }
                    }
                    1 -> {
                        Text("Name the module and the skill area you want to grow.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Module name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = focusArea, onValueChange = { focusArea = it.take(80) }, label = { Text("Focus area (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), supportingText = { Text("Example: presentations, interview confidence, storytelling") })
                    }
                    2 -> {
                        Text("Describe the purpose. This stays on-device and is shown on the module landing.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        OutlinedTextField(value = purpose, onValueChange = { purpose = it.take(160) }, label = { Text("Purpose (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Text("Shape the structure. Add or remove skills and milestones; template links to removed skills are dropped automatically.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        Text("Skills (${skills.size})", style = MaterialTheme.typography.titleSmall, color = style.text)
                        skills.forEachIndexed { index, skill ->
                            AuthoringItemEditor(
                                value = skill.name,
                                label = "Skill name",
                                onChange = { newName ->
                                    skills = skills.mapIndexed { i, s -> if (i == index) s.copy(name = newName) else s }
                                },
                                onRemove = { skills = skills.filterIndexed { i, _ -> i != index } }
                            )
                        }
                        CairnSecondaryButton(onClick = {
                            skills = skills + DevelopmentModuleSkill(
                                id = nextAuthoringId("skill_custom", skills.map { it.id }),
                                name = "New skill"
                            )
                        }) { Text("Add skill") }
                        Text("Milestones (${milestones.size})", style = MaterialTheme.typography.titleSmall, color = style.text)
                        milestones.forEachIndexed { index, milestone ->
                            AuthoringItemEditor(
                                value = milestone.name,
                                label = "Milestone name",
                                onChange = { newName ->
                                    milestones = milestones.mapIndexed { i, m -> if (i == index) m.copy(name = newName) else m }
                                },
                                onRemove = { milestones = milestones.filterIndexed { i, _ -> i != index } }
                            )
                        }
                        CairnSecondaryButton(onClick = {
                            milestones = milestones + DevelopmentModuleMilestone(
                                id = nextAuthoringId("milestone_custom", milestones.map { it.id }),
                                name = "New milestone"
                            )
                        }) { Text("Add milestone") }
                        val previewSpec = DevelopmentModuleFactory.createPackage(config().copy(pluginId = "devmod_preview")).developmentModule
                        if (previewSpec != null) {
                            CairnSunkenBox {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Module structure", style = MaterialTheme.typography.labelLarge, color = style.text)
                                    Text("${previewSpec.subdomains.size} subdomains · ${previewSpec.skills.size} skills · ${previewSpec.milestones.size} milestones", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                }
                            }
                        }
                    }
                    3 -> {
                        Text("Choose which activity types to include and shape the starter items. You can keep the template defaults.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        ModuleToggleRow("Lessons", "Reading/teaching blocks with completion.", includeLessons) { includeLessons = it }
                        if (includeLessons) {
                            Text("Lessons (${lessons.size})", style = MaterialTheme.typography.titleSmall, color = style.text)
                            lessons.forEachIndexed { index, lesson ->
                                AuthoringItemEditor(
                                    value = lesson.title,
                                    label = "Lesson title",
                                    onChange = { newTitle ->
                                        lessons = lessons.mapIndexed { i, l -> if (i == index) l.copy(title = newTitle) else l }
                                    },
                                    onRemove = { lessons = lessons.filterIndexed { i, _ -> i != index } }
                                )
                            }
                            CairnSecondaryButton(onClick = {
                                lessons = lessons + DevelopmentModuleLesson(
                                    id = nextAuthoringId("lesson_custom", lessons.map { it.id }),
                                    title = "New lesson"
                                )
                            }) { Text("Add lesson") }
                        }
                        ModuleToggleRow("Exercises", "Practice prompts and checks.", includeExercises) { includeExercises = it }
                        if (includeExercises) {
                            Text("Exercises (${exercises.size})", style = MaterialTheme.typography.titleSmall, color = style.text)
                            exercises.forEachIndexed { index, exercise ->
                                AuthoringItemEditor(
                                    value = exercise.title,
                                    label = "Exercise title",
                                    onChange = { newTitle ->
                                        exercises = exercises.mapIndexed { i, e -> if (i == index) e.copy(title = newTitle) else e }
                                    },
                                    onRemove = { exercises = exercises.filterIndexed { i, _ -> i != index } }
                                )
                            }
                            CairnSecondaryButton(onClick = {
                                exercises = exercises + DevelopmentModuleExercise(
                                    id = nextAuthoringId("exercise_custom", exercises.map { it.id }),
                                    title = "New reflection exercise",
                                    kind = "open_reflection",
                                    prompt = "What did you notice?"
                                )
                            }) { Text("Add exercise") }
                        }
                        ModuleToggleRow("Scenarios", "Situational choices and feedback.", includeScenarios) { includeScenarios = it }
                        if (includeScenarios) {
                            Text("Scenarios (${scenarios.size})", style = MaterialTheme.typography.titleSmall, color = style.text)
                            scenarios.forEachIndexed { index, scenario ->
                                AuthoringItemEditor(
                                    value = scenario.title,
                                    label = "Scenario title",
                                    onChange = { newTitle ->
                                        scenarios = scenarios.mapIndexed { i, s -> if (i == index) s.copy(title = newTitle) else s }
                                    },
                                    onRemove = { scenarios = scenarios.filterIndexed { i, _ -> i != index } }
                                )
                            }
                            CairnSecondaryButton(onClick = {
                                scenarios = scenarios + DevelopmentModuleScenario(
                                    id = nextAuthoringId("scenario_custom", scenarios.map { it.id }),
                                    title = "New scenario",
                                    turns = listOf(
                                        DevelopmentModuleScenarioTurn(
                                            id = "turn_1",
                                            prompt = "What would you do next?",
                                            options = listOf(
                                                DevelopmentModuleActivityOption(
                                                    id = "option_1",
                                                    text = "Pause and respond calmly",
                                                    qualityLabel = "strong"
                                                ),
                                                DevelopmentModuleActivityOption(
                                                    id = "option_2",
                                                    text = "Try a different approach",
                                                    qualityLabel = "okay"
                                                )
                                            )
                                        )
                                    )
                                )
                            }) { Text("Add scenario") }
                        }
                        ModuleToggleRow("Self-assessments", "Reflective rating/check-in items.", includeAssessments) { includeAssessments = it }
                        if (includeAssessments) {
                            Text("Self-assessments (${assessments.size})", style = MaterialTheme.typography.titleSmall, color = style.text)
                            assessments.forEachIndexed { index, assessment ->
                                AuthoringItemEditor(
                                    value = assessment.title,
                                    label = "Assessment title",
                                    onChange = { newTitle ->
                                        assessments = assessments.mapIndexed { i, a -> if (i == index) a.copy(title = newTitle) else a }
                                    },
                                    onRemove = { assessments = assessments.filterIndexed { i, _ -> i != index } }
                                )
                            }
                            CairnSecondaryButton(onClick = {
                                assessments = assessments + DevelopmentModuleAssessment(
                                    id = nextAuthoringId("assessment_custom", assessments.map { it.id }),
                                    title = "New self-assessment",
                                    kind = "periodic",
                                    scales = listOf(
                                        DevelopmentModuleAssessmentScale(id = "scale_1", label = "Confidence")
                                    )
                                )
                            }) { Text("Add self-assessment") }
                        }
                        ModuleToggleRow("Practice routines", "Repeatable routines you can schedule.", includeRoutines) { includeRoutines = it }
                        if (includeRoutines) {
                            Text("Practice routines (${routines.size})", style = MaterialTheme.typography.titleSmall, color = style.text)
                            routines.forEachIndexed { index, routine ->
                                AuthoringItemEditor(
                                    value = routine.title,
                                    label = "Routine title",
                                    onChange = { newTitle ->
                                        routines = routines.mapIndexed { i, r -> if (i == index) r.copy(title = newTitle) else r }
                                    },
                                    onRemove = { routines = routines.filterIndexed { i, _ -> i != index } }
                                )
                            }
                            CairnSecondaryButton(onClick = {
                                routines = routines + DevelopmentModuleRoutine(
                                    id = nextAuthoringId("routine_custom", routines.map { it.id }),
                                    title = "New practice routine"
                                )
                            }) { Text("Add practice routine") }
                        }
                    }
                    4 -> {
                        Text("Tracking is private and local. No streak pressure or fake scores.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        ModuleToggleRow("Practice log", "Keep a local practice log collection for this module.", includePracticeLog) { includePracticeLog = it }
                        CairnSunkenBox {
                            Text("Evidence is recorded only from explicit actions (done lesson, saved reflection, logged practice, approved capture).", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                    }
                    5 -> {
                        Text("Privacy defaults are safe. Nothing is shared and AI access is off unless you enable it.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        ModuleToggleRow("Search indexed (opt-in)", "Allow this module's name/structure to appear in local search.", searchIndexed) { searchIndexed = it }
                        ModuleToggleRow("AI access (off by default)", "Allow AI to read this module's declared structure/progress only when you grant scope. No private journal/credentials.", aiAccess) { aiAccess = it }
                        CairnSunkenBox {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Stored privately on this device.", style = MaterialTheme.typography.labelLarge, color = style.text)
                                Text("Pausing, hiding or archiving keeps progress. Deleting removes only the module and its private progress.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                            }
                        }
                    }
                    6 -> {
                        val preview = remember(name, templateId, purpose, focusArea, includeLessons, includeExercises, includeScenarios, includeAssessments, includeRoutines, includePracticeLog, searchIndexed, aiAccess, skills, milestones, lessons, exercises, scenarios, assessments, routines) {
                            DevelopmentModuleFactory.createPackage(config().copy(pluginId = "devmod_preview"))
                        }
                        val spec = preview.developmentModule
                        Text("Review the manifest before creating.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        CairnSunkenBox {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(preview.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                Text("Template: ${DevelopmentModuleFactory.templateById(templateId).label}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                if (spec != null) {
                                    Text("${spec.subdomains.size} subdomains · ${spec.skills.size} skills · ${spec.milestones.size} milestones", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    Text("${spec.lessons.size} lessons · ${spec.exercises.size} exercises · ${spec.scenarios.size} scenarios · ${spec.assessments.size} self-assessments · ${spec.routines.size} routines", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                }
                                Text("Search indexed: ${if (searchIndexed) "yes" else "no"} · AI access: ${if (aiAccess) "off until granted" else "off"}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                Text("Capabilities: ${preview.requestedCapabilities.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = style.text3)
                            }
                        }
                        val previewError = DevelopmentModuleFactory.firstValidationError(preview)
                        if (previewError != null) {
                            Text(previewError, style = MaterialTheme.typography.bodySmall, color = style.danger)
                        }
                    }
                    7 -> {
                        val preview = DevelopmentModuleFactory.createPackage(config().copy(pluginId = "devmod_preview"))
                        val previewError = DevelopmentModuleFactory.firstValidationError(preview)
                        Text("Ready to create this module on-device. It will be validated and staged before activation.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        CairnSunkenBox {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(preview.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                Text("The module is private, local-first, and removable. Canonical Cairn records are never deleted by module removal.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                            }
                        }
                        if (previewError != null) {
                            Text(previewError, style = MaterialTheme.typography.bodySmall, color = style.danger)
                        }
                        controller.errorMessage?.let { message ->
                            Text(message, style = MaterialTheme.typography.bodySmall, color = style.danger)
                        }
                    }
                }

                controller.errorMessage?.takeIf { step != 7 }?.let { message ->
                    Text(message, style = MaterialTheme.typography.bodySmall, color = style.danger)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CairnSecondaryButton(
                        onClick = {
                            if (step == 0) controller.showCreateDialog = false else { controller.errorMessage = null; step -= 1 }
                        },
                        enabled = !creating,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (step == 0) "Cancel" else "Back") }

                    if (step < 7) {
                        CairnPrimaryButton(
                            onClick = { controller.errorMessage = null; step += 1 },
                            enabled = !creating && (step != 1 || name.isNotBlank()),
                            modifier = Modifier.weight(1f)
                        ) { Text(if (step == 6) "Continue" else "Next") }
                    } else {
                        val previewError = DevelopmentModuleFactory.firstValidationError(DevelopmentModuleFactory.createPackage(config().copy(pluginId = "devmod_preview")))
                        CairnPrimaryButton(
                            onClick = {
                                scope.launch {
                                    creating = true
                                    val ok = controller.createModule(config())
                                    creating = false
                                    if (ok) {
                                        controller.showCreateDialog = false
                                    }
                                }
                            },
                            enabled = !creating && name.isNotBlank() && previewError == null,
                            loading = creating,
                            modifier = Modifier.weight(1f)
                        ) { Text(if (creating) "Creating…" else "Create module") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = style.text)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = style.text2)
            }
            CairnSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun TemplateOptionRow(
    option: DevelopmentModuleFactory.TemplateOption,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onSelect),
        borderColor = if (selected) style.ember else style.line
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = style.text
                )
                Text(
                    text = option.blurb,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DevelopmentModuleDetailDialog(
    moduleId: String,
    controller: DevelopmentModulesController,
    appState: AppState?,
    pendingActions: List<PendingDevelopmentModuleAction>,
    onProposeAction: ((PendingDevelopmentModuleAction) -> Unit)?,
    onApproveAction: ((String) -> Unit)?,
    onRejectAction: ((String) -> Unit)?,
    onRegisterEvidence: ((List<GrowthEvidenceSourceRef>) -> Unit)?,
    onListCrossSpaceEdges: (suspend (String, String) -> List<com.selfcarehero.nativeapp.domain.CrossSpaceEdgeRecord>)? = null,
    onRemoveCrossSpaceEdge: ((String) -> Unit)? = null,
    onAddCrossSpaceEdge: (suspend (String, String, String, String, String) -> Boolean)? = null,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var pkg by remember { mutableStateOf<ExtensionPackageV3?>(null) }
    var progress by remember { mutableStateOf<ModuleProgress?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(moduleId) {
        val loaded = controller.loadPackage(moduleId)
        if (loaded == null) {
            loadFailed = true
        } else {
            pkg = loaded
            progress = controller.loadProgress(moduleId)
        }
    }

    LaunchedEffect(pendingActions.map { it.actionId }) {
        if (pkg != null) {
            progress = controller.loadProgress(moduleId)
        }
    }

    val entry = controller.entryById(moduleId)
    val installed = entry?.installed
    val layout = entry?.layout ?: ModuleLayout()
    val currentPkg = pkg
    val spec = currentPkg?.developmentModule
    val linkedRefs = if (appState != null && currentPkg != null) {
        DevelopmentModuleCanonicalLinks.resolveAll(
            pkg = currentPkg,
            variables = progress?.variables.orEmpty(),
            state = appState
        )
    } else {
        emptyList()
    }
    var crossSpaceEdges by remember { mutableStateOf<List<com.selfcarehero.nativeapp.domain.CrossSpaceEdgeRecord>>(emptyList()) }
    var showLinkPicker by remember { mutableStateOf(false) }
    var linkNote by remember { mutableStateOf("") }
    val linkCandidates = if (appState != null) {
        com.selfcarehero.nativeapp.domain.CrossSpaceLinkCandidates.fromState(appState)
    } else {
        emptyList()
    }
    LaunchedEffect(moduleId, pendingActions.size, actionMessage) {
        crossSpaceEdges = onListCrossSpaceEdges?.invoke("dev_module", moduleId) ?: emptyList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            shape = RoundedCornerShape(20.dp),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        CairnIcons.Compass,
                        contentDescription = null,
                        tint = style.emberText,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = pkg?.name ?: installed?.name ?: "Development Module",
                            style = MaterialTheme.typography.titleLarge,
                            color = style.text
                        )
                        Text(
                            text = pkg?.description ?: installed?.description.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HorizontalDivider(color = style.line)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (loadFailed) {
                        CairnSunkenBox {
                            Text(
                                "This module's package file is missing. Its registry entry can be removed from Plugin Manager.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.danger
                            )
                        }
                    } else if (pkg == null) {
                        Text(
                            "Loading module…",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnTagBadge(text = statusLabel(installed?.lifecycleState))
                            if (layout.pinned) CairnTagBadge(text = "Pinned")
                            if (layout.hidden) CairnTagBadge(text = "Hidden")
                            if (layout.archived) CairnTagBadge(text = "Archived")
                            CairnTagBadge(text = "Visibility: ${spec?.visibility ?: "active"}")
                            CairnTagBadge(text = "${spec?.skills?.size ?: 0} skills")
                            CairnTagBadge(text = "${spec?.subdomains?.size ?: 0} subdomains")
                            CairnTagBadge(text = "${spec?.milestones?.size ?: 0} milestones")
                        }

                        if (pendingActions.isNotEmpty()) {
                            DevelopmentModulePendingActionsPanel(
                                actions = pendingActions,
                                onApprove = onApproveAction,
                                onReject = onRejectAction
                            )
                        }

                        if (linkedRefs.isNotEmpty()) {
                            SectionHeading("Linked records", style.text)
                            linkedRefs.forEach { linked ->
                                CairnSunkenBox {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = linked.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (linked.exists) style.text else style.text3,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = linked.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text2,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        CairnTagBadge(
                                            text = when {
                                                !linked.exists -> "Unavailable"
                                                linked.archived -> "Archived"
                                                linked.ref.fromRuntime -> "Linked"
                                                else -> "Referenced"
                                            }
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Links point to canonical Cairn records by id — deleting this module never deletes them.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3
                            )
                        }

                        if (spec == null) {
                            CairnSunkenBox {
                                Text(
                                    "This package does not include a structured developmentModule block, so only its package details are shown.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        } else {
                            val skillName: (String) -> String = { id ->
                                spec.skills.firstOrNull { it.id == id }?.name ?: id
                            }
                            val milestoneName: (String) -> String = { id ->
                                spec.milestones.firstOrNull { it.id == id }?.name ?: id
                            }

                            progress?.let { currentProgress ->
                                val summary = DevelopmentModuleProgress.summarize(spec, currentProgress.variables)
                                val evidenceRefs = if (onRegisterEvidence != null) {
                                    DevelopmentModuleEvidenceBridge.proposedRefs(
                                        moduleId = moduleId,
                                        moduleName = spec.name,
                                        spec = spec,
                                        variables = currentProgress.variables,
                                        todayStr = DateTimeUtils.todayStr()
                                    )
                                } else {
                                    emptyList()
                                }
                                CairnSunkenBox {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Progress",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = style.text
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (summary.lessonsTotal > 0) {
                                                CairnTagBadge(text = "Lessons ${summary.lessonsDone}/${summary.lessonsTotal}")
                                            }
                                            if (spec.exercises.any { it.kind == "open_reflection" }) {
                                                CairnTagBadge(text = "Reflections ${summary.reflectionsSaved}")
                                            }
                                            if (summary.assessmentsTotal > 0) {
                                                CairnTagBadge(
                                                    text = "Assessments ${summary.assessmentsCompleted}/${summary.assessmentsTotal}"
                                                )
                                            }
                                            if (spec.routines.isNotEmpty()) {
                                                CairnTagBadge(text = "${summary.practiceReps} practice reps")
                                            }
                                        }
                                        val tiers = DevelopmentModuleProgress.evidenceTiers(spec, currentProgress.variables)
                                        Text(
                                            text = "Evidence by tier",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = style.text
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CairnTagBadge(text = "Exposure ${tiers.exposure}")
                                            CairnTagBadge(text = "Practice ${tiers.practice}")
                                            CairnTagBadge(text = "Proficiency ${tiers.proficiency}")
                                            CairnTagBadge(text = "Mastery ${tiers.mastery}")
                                        }
                                        Text(
                                            text = "Lessons count as exposure; saved reflections and practice count as practice; completed self-assessments count as proficiency. Mastery is never inferred automatically from passive activity.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text3
                                        )
                                        Text(
                                            text = if (summary.hasAnyProgress) {
                                                "Progress is saved privately in this module's state on this device."
                                            } else {
                                                "No progress logged yet. Work through the activities below — each step is saved automatically on this device."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                        if (onRegisterEvidence != null && evidenceRefs.isNotEmpty()) {
                                            CairnSecondaryButton(
                                                onClick = {
                                                    onRegisterEvidence(evidenceRefs)
                                                    actionMessage = "Synced ${evidenceRefs.size} progress item(s) to Growth Evidence."
                                                }
                                            ) {
                                                Text("Sync to Growth Evidence")
                                            }
                                            Text(
                                                text = "Creates typed Growth Evidence references from completed lessons and logged practice. Module notes stay private.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text3
                                            )
                                        }
                                    }
                                }
                            }

                            if (crossSpaceEdges.isNotEmpty() || onRemoveCrossSpaceEdge != null || onAddCrossSpaceEdge != null) {
                                    SectionHeading("Cross-space links", style.text)
                                    if (crossSpaceEdges.isEmpty()) {
                                        CairnSunkenBox {
                                            Text("No cross-space links yet. Links connect this module to Plan/Learn/Vault records by id (never by copied payload).", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                        }
                                    } else {
                                        crossSpaceEdges.forEach { edge ->
                                            CairnSunkenBox {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text("${edge.sourceKind}:${edge.sourceId} → ${edge.targetKind}:${edge.targetId}", style = MaterialTheme.typography.bodySmall, color = style.text)
                                                        if (edge.note.isNotBlank()) Text(edge.note, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                                    }
                                                    if (onRemoveCrossSpaceEdge != null) {
                                                        CairnSecondaryButton(onClick = {
                                                            onRemoveCrossSpaceEdge(edge.edgeId)
                                                            crossSpaceEdges = crossSpaceEdges.filterNot { it.edgeId == edge.edgeId }
                                                        }) { Text("Remove") }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (onAddCrossSpaceEdge != null) {
                                        CairnSecondaryButton(onClick = {
                                            showLinkPicker = !showLinkPicker
                                            if (!showLinkPicker) linkNote = ""
                                        }) {
                                            Text(if (showLinkPicker) "Cancel add link" else "Add link")
                                        }
                                        if (showLinkPicker) {
                                            if (linkCandidates.isEmpty()) {
                                                CairnSunkenBox {
                                                    Text("No linkable records found in Plan, Learn or Vault yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                                }
                                            } else {
                                                OutlinedTextField(
                                                    value = linkNote,
                                                    onValueChange = { linkNote = it.take(160) },
                                                    label = { Text("Note (optional)") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    linkCandidates.forEach { candidate ->
                                                        CairnSecondaryButton(onClick = {
                                                            scope.launch {
                                                                val saved = onAddCrossSpaceEdge(
                                                                    "dev_module",
                                                                    moduleId,
                                                                    candidate.kind.id,
                                                                    candidate.id,
                                                                    linkNote.trim()
                                                                )
                                                                if (saved) {
                                                                    crossSpaceEdges = onListCrossSpaceEdges?.invoke("dev_module", moduleId) ?: crossSpaceEdges
                                                                    linkNote = ""
                                                                    showLinkPicker = false
                                                                }
                                                            }
                                                        }) {
                                                            Text("${candidate.kind.label}: ${candidate.title.take(24)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                    }
                                                }
                                                Text(
                                                    "Picking a record adds a by-id link only. The canonical record is never copied or changed.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.text3
                                                )
                                            }
                                        }
                                    }
                            }

                            if (spec.subdomains.isNotEmpty()) {
                                SectionHeading("Structure", style.text)
                                spec.subdomains.forEach { sub ->
                                    CairnSunkenBox {
                                        Text(sub.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                        if (sub.skillIds.isEmpty()) {
                                            Text(
                                                "No skills listed in this subdomain yet.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text3
                                            )
                                        } else {
                                            sub.skillIds.forEach { skillId ->
                                                Text(
                                                    "• ${skillName(skillId)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = style.text2
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (spec.skills.isNotEmpty()) {
                                SectionHeading("Skills", style.text)
                                spec.skills.forEach { skill ->
                                    CairnSunkenBox {
                                        Text(skill.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                        if (skill.description.isNotBlank()) {
                                            Text(
                                                skill.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text2
                                            )
                                        }
                                    }
                                }
                            }

                            if (spec.milestones.isNotEmpty()) {
                                SectionHeading("Milestones", style.text)
                                spec.milestones.forEach { milestone ->
                                    CairnSunkenBox {
                                        Text(milestone.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                        if (milestone.requiredSkillIds.isNotEmpty()) {
                                            Text(
                                                "Requires: ${milestone.requiredSkillIds.joinToString(", ") { skillName(it) }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text2
                                            )
                                        }
                                        Text(
                                            "Evidence needed: ${milestone.requiredEvidenceCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text3
                                        )
                                    }
                                }
                            }

                            if (spec.prerequisites.isNotEmpty()) {
                                SectionHeading("Prerequisites", style.text)
                                CairnSunkenBox {
                                    spec.prerequisites.forEach { prereq ->
                                        val label = when {
                                            prereq.skillId != null -> skillName(prereq.skillId)
                                            prereq.milestoneId != null -> milestoneName(prereq.milestoneId)
                                            else -> "Unspecified prerequisite"
                                        }
                                        Text("• $label", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                }
                            }

                            if (spec.lessons.isNotEmpty()) {
                                SectionHeading("Lessons (${spec.lessons.size})", style.text)
                                spec.lessons.forEach { lesson ->
                                    val proposeRecall: (() -> Unit)? = if (onProposeAction != null) {
                                        {
                                            DevelopmentModuleApprovals.proposeLessonLearning(
                                                pluginId = moduleId,
                                                pluginName = spec.name,
                                                lesson = lesson
                                            )?.let(onProposeAction)
                                        }
                                    } else {
                                        null
                                    }
                                    LessonCard(
                                        lesson = lesson,
                                        done = progress?.isLessonDone(lesson.id) == true,
                                        onToggleDone = {
                                            val next = progress?.isLessonDone(lesson.id) != true
                                            scope.launch {
                                                controller.setLessonDone(moduleId, lesson.id, next)
                                                    ?.let { progress = it }
                                            }
                                        },
                                        onSaveToRecall = proposeRecall,
                                        savedToRecall = DevelopmentModuleApprovals.isLessonAlreadySaved(
                                            pluginId = moduleId,
                                            lesson = lesson,
                                            variables = progress?.variables.orEmpty()
                                        )
                                    )
                                }
                            }

                            if (spec.exercises.isNotEmpty()) {
                                SectionHeading("Exercises (${spec.exercises.size})", style.text)
                                spec.exercises.forEach { exercise ->
                                    val proposeVaultCapture: ((String) -> Unit)? =
                                        if (exercise.kind == "open_reflection" && onProposeAction != null) {
                                            { text ->
                                                DevelopmentModuleApprovals.proposeVaultCapture(
                                                    pluginId = moduleId,
                                                    pluginName = spec.name,
                                                    sourceId = exercise.id,
                                                    title = exercise.title,
                                                    text = text
                                                )?.let(onProposeAction)
                                            }
                                        } else {
                                            null
                                        }
                                    ExerciseCard(
                                        exercise = exercise,
                                        savedReflection = progress?.reflection(exercise.id).orEmpty(),
                                        onSaveReflection = { text ->
                                            scope.launch {
                                                controller.saveReflection(moduleId, exercise.id, text)
                                                    ?.let { progress = it }
                                            }
                                        },
                                        onProposeVaultCapture = proposeVaultCapture,
                                        savedToVault = DevelopmentModuleApprovals.isNoteAlreadyCaptured(
                                            pluginId = moduleId,
                                            sourceId = exercise.id,
                                            variables = progress?.variables.orEmpty()
                                        )
                                    )
                                }
                            }

                            if (spec.scenarios.isNotEmpty()) {
                                SectionHeading("Scenarios", style.text)
                                spec.scenarios.forEach { scenario ->
                                    ScenarioCard(scenario = scenario)
                                }
                            }

                            if (spec.assessments.isNotEmpty()) {
                                SectionHeading("Self-Assessment", style.text)
                                spec.assessments.forEach { assessment ->
                                    AssessmentCard(
                                        assessment = assessment,
                                        savedValues = progress?.assessmentValues(assessment.id).orEmpty(),
                                        onSave = { values ->
                                            scope.launch {
                                                controller.saveAssessment(moduleId, assessment.id, values)
                                                    ?.let { progress = it }
                                            }
                                        }
                                    )
                                }
                            }

                            if (spec.routines.isNotEmpty()) {
                                SectionHeading("Practice Routine", style.text)
                                spec.routines.forEach { routine ->
                                    val proposeBlock: (() -> Unit)? = if (onProposeAction != null) {
                                        {
                                            DevelopmentModuleApprovals.proposeRoutineTimeBlock(
                                                pluginId = moduleId,
                                                pluginName = spec.name,
                                                routine = routine
                                            )?.let(onProposeAction)
                                        }
                                    } else {
                                        null
                                    }
                                    RoutineCard(
                                        routine = routine,
                                        totalReps = progress?.practiceReps ?: 0,
                                        onLogReps = { reps ->
                                            scope.launch {
                                                controller.logPracticeReps(moduleId, reps)
                                                    ?.let { progress = it }
                                            }
                                        },
                                        onProposeTimeBlock = proposeBlock,
                                        scheduledToPlan = DevelopmentModuleApprovals.isRoutineAlreadyScheduled(
                                            pluginId = moduleId,
                                            routine = routine,
                                            variables = progress?.variables.orEmpty()
                                        )
                                    )
                                }
                            }
                        }

                        Text(
                            "Lesson completion, reflections, self-ratings and practice reps are stored privately in this module's state on this device. Pausing preserves all module data.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                    }
                }

                if (installed != null) {
                    val visibleIds = controller.modules.map { it.pluginId }
                    val visibleIndex = visibleIds.indexOf(moduleId)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeading("Manage module", style.text)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (visibleIndex >= 0) {
                                CairnSecondaryButton(
                                    onClick = { scope.launch { controller.moveModule(moduleId, up = true) } },
                                    enabled = visibleIndex > 0
                                ) {
                                    Text("Move up")
                                }
                                CairnSecondaryButton(
                                    onClick = { scope.launch { controller.moveModule(moduleId, up = false) } },
                                    enabled = visibleIndex < visibleIds.lastIndex
                                ) {
                                    Text("Move down")
                                }
                            }
                            CairnSecondaryButton(
                                onClick = { scope.launch { controller.setPinned(moduleId, !layout.pinned) } }
                            ) {
                                Text(if (layout.pinned) "Unpin" else "Pin")
                            }
                            if (!layout.archived) {
                                CairnSecondaryButton(
                                    onClick = { scope.launch { controller.setHidden(moduleId, !layout.hidden) } }
                                ) {
                                    Text(if (layout.hidden) "Unhide" else "Hide")
                                }
                                CairnSecondaryButton(
                                    onClick = { scope.launch { controller.setArchived(moduleId, true) } }
                                ) {
                                    Text("Archive")
                                }
                            } else {
                                CairnSecondaryButton(
                                    onClick = { scope.launch { controller.setArchived(moduleId, false) } }
                                ) {
                                    Text("Restore")
                                }
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    renaming = !renaming
                                    renameText = installed.name
                                }
                            ) {
                                Text(if (renaming) "Cancel rename" else "Rename")
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    scope.launch {
                                        val json = controller.exportModuleJson(moduleId)
                                        if (json != null) {
                                            clipboard.setText(AnnotatedString(json))
                                            actionMessage = "Module package JSON copied to clipboard."
                                        }
                                    }
                                }
                            ) {
                                Text("Export JSON")
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    scope.launch {
                                        val newId = controller.duplicateModule(moduleId)
                                        if (newId != null) {
                                            actionMessage = "Duplicated as a new module (${newId.removePrefix(DevelopmentModuleContract.DEVMOD_ID_PREFIX)})."
                                        }
                                    }
                                }
                            ) {
                                Text("Duplicate")
                            }
                            CairnSecondaryButton(onClick = { confirmDelete = true }) {
                                Text("Delete")
                            }
                        }
                        if (renaming) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = renameText,
                                    onValueChange = { renameText = it },
                                    label = { Text("Module name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnPrimaryButton(
                                    onClick = {
                                        scope.launch {
                                            val ok = controller.renameModule(moduleId, renameText)
                                            if (ok) {
                                                pkg = controller.loadPackage(moduleId)
                                                renaming = false
                                                actionMessage = "Module renamed."
                                            }
                                        }
                                    }
                                ) {
                                    Text("Save")
                                }
                            }
                        }
                        if (confirmDelete) {
                            CairnSunkenBox {
                                Text(
                                    text = "Delete this module? Its structure and private progress on this device will be removed. Canonical records it references in your journal stay untouched — only the module link is removed. This cannot be undone.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CairnSecondaryButton(
                                        onClick = { confirmDelete = false },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Cancel")
                                    }
                                    CairnPrimaryButton(
                                        onClick = {
                                            scope.launch {
                                                val ok = controller.deleteModule(moduleId)
                                                if (ok) {
                                                    confirmDelete = false
                                                    onDismiss()
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Delete module")
                                    }
                                }
                            }
                        }
                        actionMessage?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.ok
                            )
                        }
                        controller.errorMessage?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.danger
                            )
                        }
                    }
                }

                HorizontalDivider(color = style.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (installed != null) {
                        CairnSecondaryButton(
                            onClick = {
                                scope.launch {
                                    controller.setPaused(moduleId, installed.enabled)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (installed.enabled) "Pause module" else "Resume module")
                        }
                    }
                    CairnPrimaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

private data class PinnedModuleHomeSummary(
    val pluginId: String,
    val name: String,
    val spec: com.selfcarehero.nativeapp.plugins.DevelopmentModuleSpec,
    val progress: ModuleProgress
)

/**
 * Home `home.card` projection summary for pinned modules: counts and one next
 * action only, never notes or invented scores. Renders nothing when no module
 * is pinned (inactive modules stay invisible on Today).
 */
@Composable
fun DevelopmentModuleHomePinCard(
    modifier: Modifier = Modifier,
    /** Test/preview injection point; production callers leave this null. */
    controller: DevelopmentModulesController? = null,
    onOpenModule: (String) -> Unit = {}
) {
    val rememberedController = rememberDevelopmentModulesController()
    val activeController = controller ?: rememberedController
    val style = LocalSanctuaryStyle.current
    var loaded by remember { mutableStateOf(false) }
    var summaries by remember { mutableStateOf<List<PinnedModuleHomeSummary>>(emptyList()) }

    LaunchedEffect(activeController) {
        activeController.refresh()
        val pinned = activeController.visibleEntries.filter { it.layout.pinned }
        summaries = pinned.mapNotNull { entry ->
            val pkg = activeController.loadPackage(entry.installed.pluginId) ?: return@mapNotNull null
            val spec = pkg.developmentModule ?: return@mapNotNull null
            PinnedModuleHomeSummary(
                pluginId = entry.installed.pluginId,
                name = spec.name,
                spec = spec,
                progress = activeController.loadProgress(entry.installed.pluginId)
            )
        }
        loaded = true
    }

    if (!loaded || summaries.isEmpty()) return

    CairnCard(modifier = modifier.fillMaxWidth()) {
        CairnSectionTitle(
            title = "Pinned Development Modules",
            subtitle = "A quick look at what you chose to keep close. No streaks or scores — pick up whenever you like.",
            icon = CairnIcons.Target,
            badgeText = "${summaries.size}"
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            summaries.forEach { item ->
                val summary = DevelopmentModuleProgress.summarize(item.spec, item.progress.variables)
                val nextLabel = DevelopmentModuleProgress.nextActionLabel(item.spec, item.progress.variables)
                CairnSunkenBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onOpenModule(item.pluginId) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = style.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (summary.lessonsTotal > 0) {
                                CairnTagBadge(text = "Lessons ${summary.lessonsDone}/${summary.lessonsTotal}")
                            }
                        }
                        Text(
                            text = nextLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = color
    )
}

private fun statusLabel(state: String?): String = when (state) {
    ExtensionPlatformV3Store.STATE_ENABLED -> "Active"
    ExtensionPlatformV3Store.STATE_DISABLED -> "Paused"
    ExtensionPlatformV3Store.STATE_STAGED -> "Staged"
    ExtensionPlatformV3Store.STATE_QUARANTINED -> "Quarantined"
    else -> state?.replaceFirstChar { it.uppercase() } ?: "Unknown"
}
