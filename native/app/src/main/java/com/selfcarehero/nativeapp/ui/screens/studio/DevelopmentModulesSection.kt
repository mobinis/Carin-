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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleContract
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.InstalledExtensionV3
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * PDM-T2/T3 vertical slice controller. Owns the v3 extension store instance
 * for the Develop surface and keeps all file I/O on [Dispatchers.IO] (the app
 * runs StrictMode disk checks in debug — see EL-085). State is Compose state so
 * the section recomposes after create/pause/refresh.
 */
class DevelopmentModulesController(
    private val store: ExtensionPlatformV3Store
) {
    var modules by mutableStateOf<List<InstalledExtensionV3>>(emptyList())
        private set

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
                store.listInstalled().filter { it.kind == KIND_DEVELOPMENT_MODULE }
            }
        }
        loading = false
        result
            .onSuccess {
                modules = it
                errorMessage = null
            }
            .onFailure {
                errorMessage = "Could not load development modules."
            }
    }

    /**
     * Validates through [DevelopmentModuleContract] before staged install, then
     * activates via the platform lifecycle. Returns true on success.
     */
    suspend fun createModule(displayName: String, templateId: String): Boolean {
        errorMessage = null
        val failure: String? = withContext(Dispatchers.IO) {
            try {
                val baseId = DevelopmentModuleContract.DEVMOD_ID_PREFIX +
                    DevelopmentModuleFactory.slugify(displayName)
                val existingIds = store.listInstalled().map { it.pluginId }.toHashSet()
                var pluginId = baseId
                var suffix = 2
                while (pluginId in existingIds) {
                    pluginId = "${baseId}_$suffix"
                    suffix += 1
                }
                val pkg = DevelopmentModuleFactory.createPackage(displayName, templateId, pluginId)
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
            if (done) vars["lesson_done_$lessonId"] = "1" else vars.remove("lesson_done_$lessonId")
        }

    suspend fun saveReflection(pluginId: String, exerciseId: String, text: String): ModuleProgress? =
        updateVariables(pluginId) { vars -> vars["reflection_$exerciseId"] = text }

    suspend fun saveAssessment(
        pluginId: String,
        assessmentId: String,
        values: Map<String, Int>
    ): ModuleProgress? = updateVariables(pluginId) { vars ->
        vars["assessment_$assessmentId"] = values.entries.joinToString(",") { "${it.key}:${it.value}" }
        vars["assessment_history"] =
            vars["assessment_history"].orEmpty() + "${System.currentTimeMillis()}|$assessmentId;"
    }

    suspend fun logPracticeReps(pluginId: String, reps: Int): ModuleProgress? =
        updateVariables(pluginId) { vars ->
            val total = (vars["practice_reps_total"]?.toIntOrNull() ?: 0) + reps
            vars["practice_reps_total"] = total.coerceAtLeast(0).toString()
            vars["practice_log"] =
                vars["practice_log"].orEmpty() + "${System.currentTimeMillis()}:$reps;"
        }

    private companion object {
        const val KIND_DEVELOPMENT_MODULE = "development_module"
    }
}

/**
 * Progress view over the module's namespaced runtime-state variables. All
 * progress is module-owned (D-PDM-4); unassessed evidence stays absent.
 */
data class ModuleProgress(val variables: Map<String, String> = emptyMap()) {
    fun isLessonDone(lessonId: String): Boolean = variables["lesson_done_$lessonId"] == "1"
    fun reflection(exerciseId: String): String = variables["reflection_$exerciseId"].orEmpty()
    fun assessmentValues(assessmentId: String): Map<String, Int> =
        variables["assessment_$assessmentId"]
            .orEmpty()
            .split(",")
            .filter { it.contains(":") }
            .associate { entry ->
                val parts = entry.split(":", limit = 2)
                parts[0] to (parts.getOrNull(1)?.toIntOrNull() ?: 0)
            }
    val practiceReps: Int get() = variables["practice_reps_total"]?.toIntOrNull() ?: 0
}

@Composable
fun rememberDevelopmentModulesController(): DevelopmentModulesController {
    val context = LocalContext.current
    return remember {
        DevelopmentModulesController(ExtensionPlatformV3Store(context.filesDir))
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
    controller: DevelopmentModulesController? = null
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
            subtitle = "Guided skill modules that live on this device. Start from a template, open a module to review its structure, and pause or resume it anytime.",
            icon = CairnIcons.Compass,
            badgeText = if (activeController.modules.isEmpty()) null else "${activeController.modules.size}"
        )

        if (activeController.modules.isEmpty()) {
            CairnSunkenBox {
                Text(
                    text = if (activeController.loading) {
                        "Loading modules…"
                    } else {
                        "No development modules yet. Add one from a template — blank, skill builder, practice tracker, course style, or reflection journal."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        } else {
            activeController.modules.forEach { module ->
                DevelopmentModuleRow(
                    module = module,
                    onOpen = { activeController.selectedModuleId = module.pluginId },
                    onTogglePaused = {
                        scope.launch { activeController.setPaused(module.pluginId, module.enabled) }
                    }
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
            onDismiss = { activeController.selectedModuleId = null }
        )
    }
}

@Composable
private fun DevelopmentModuleRow(
    module: InstalledExtensionV3,
    onOpen: () -> Unit,
    onTogglePaused: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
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
            CairnTagBadge(text = statusLabel(module.lifecycleState))
            IconButton(onClick = onTogglePaused) {
                Icon(
                    imageVector = if (module.enabled) CairnIcons.Pause else CairnIcons.Play,
                    contentDescription = if (module.enabled) "Pause module" else "Resume module",
                    tint = style.text2
                )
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

@Composable
private fun CreateDevelopmentModuleDialog(controller: DevelopmentModulesController) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var templateId by remember { mutableStateOf(DevelopmentModuleFactory.TEMPLATE_BLANK) }
    var creating by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!creating) controller.showCreateDialog = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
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
                    text = "Choose a starting template. You can rename the module now; its structure is stored on this device and can be extended later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Module name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Start from a template",
                    style = MaterialTheme.typography.labelLarge,
                    color = style.text
                )
                DevelopmentModuleFactory.templates.forEach { template ->
                    TemplateOptionRow(
                        option = template,
                        selected = templateId == template.id,
                        onSelect = { templateId = template.id }
                    )
                }
                controller.errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.danger
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { controller.showCreateDialog = false },
                        enabled = !creating,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    CairnPrimaryButton(
                        onClick = {
                            scope.launch {
                                creating = true
                                val ok = controller.createModule(name, templateId)
                                creating = false
                                if (ok) {
                                    name = ""
                                    controller.showCreateDialog = false
                                }
                            }
                        },
                        enabled = !creating,
                        loading = creating,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (creating) "Creating…" else "Create module")
                    }
                }
            }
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
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    var pkg by remember { mutableStateOf<ExtensionPackageV3?>(null) }
    var progress by remember { mutableStateOf<ModuleProgress?>(null) }
    var loadFailed by remember { mutableStateOf(false) }

    LaunchedEffect(moduleId) {
        val loaded = controller.loadPackage(moduleId)
        if (loaded == null) {
            loadFailed = true
        } else {
            pkg = loaded
            progress = controller.loadProgress(moduleId)
        }
    }

    val installed = controller.modules.firstOrNull { it.pluginId == moduleId }
    val spec = pkg?.developmentModule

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
                            CairnTagBadge(text = "Visibility: ${spec?.visibility ?: "active"}")
                            CairnTagBadge(text = "${spec?.skills?.size ?: 0} skills")
                            CairnTagBadge(text = "${spec?.subdomains?.size ?: 0} subdomains")
                            CairnTagBadge(text = "${spec?.milestones?.size ?: 0} milestones")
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
                                    LessonCard(
                                        lesson = lesson,
                                        done = progress?.isLessonDone(lesson.id) == true,
                                        onToggleDone = {
                                            val next = progress?.isLessonDone(lesson.id) != true
                                            scope.launch {
                                                controller.setLessonDone(moduleId, lesson.id, next)
                                                    ?.let { progress = it }
                                            }
                                        }
                                    )
                                }
                            }

                            if (spec.exercises.isNotEmpty()) {
                                SectionHeading("Exercises (${spec.exercises.size})", style.text)
                                spec.exercises.forEach { exercise ->
                                    ExerciseCard(
                                        exercise = exercise,
                                        savedReflection = progress?.reflection(exercise.id).orEmpty(),
                                        onSaveReflection = { text ->
                                            scope.launch {
                                                controller.saveReflection(moduleId, exercise.id, text)
                                                    ?.let { progress = it }
                                            }
                                        }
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
                                    RoutineCard(
                                        routine = routine,
                                        totalReps = progress?.practiceReps ?: 0,
                                        onLogReps = { reps ->
                                            scope.launch {
                                                controller.logPracticeReps(moduleId, reps)
                                                    ?.let { progress = it }
                                            }
                                        }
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
