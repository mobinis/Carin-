package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CrossSpaceEdgeRecord
import com.selfcarehero.nativeapp.domain.CrossSpaceLinkCandidates
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DevelopmentModuleApprovals
import com.selfcarehero.nativeapp.domain.DevelopmentModuleCanonicalLinks
import com.selfcarehero.nativeapp.domain.DevelopmentModuleEvidenceBridge
import com.selfcarehero.nativeapp.domain.GrowthEvidenceSourceRef
import com.selfcarehero.nativeapp.domain.PendingDevelopmentModuleAction
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleProgress
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.launch

/** PDM-T3: dedicated landing + section destinations within one module. */
internal enum class DevelopmentModuleSection(val label: String) {
    OVERVIEW("Overview"),
    STRUCTURE("Structure"),
    LESSONS("Lessons"),
    EXERCISES("Exercises"),
    SCENARIOS("Scenarios"),
    SELF_ASSESSMENT("Self-Assessment"),
    PRACTICE("Practice"),
    PROGRESS("Progress & evidence"),
    LINKS("Links"),
    MANAGE("Manage")
}

/**
 * PDM-T3 dedicated full-screen module surface. The landing overview summarizes
 * the manifest and routes into section screens (structure, lesson/exercise/
 * scenario players, self-assessment, practice logging, progress/evidence,
 * links and module management) so a module is a composed experience rather
 * than one long dialog list. All state still lives in module-owned runtime
 * variables; canonical writes remain approval-proposed only.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DevelopmentModuleScreen(
    moduleId: String,
    controller: DevelopmentModulesController,
    appState: AppState?,
    pendingActions: List<PendingDevelopmentModuleAction>,
    onProposeAction: ((PendingDevelopmentModuleAction) -> Unit)?,
    onApproveAction: ((String) -> Unit)?,
    onRejectAction: ((String) -> Unit)?,
    onRegisterEvidence: ((List<GrowthEvidenceSourceRef>) -> Unit)?,
    onListCrossSpaceEdges: (suspend (String, String) -> List<CrossSpaceEdgeRecord>)? = null,
    onRemoveCrossSpaceEdge: ((String) -> Unit)? = null,
    onAddCrossSpaceEdge: (suspend (String, String, String, String, String) -> Boolean)? = null,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var selectedSection by remember(moduleId) { mutableStateOf(DevelopmentModuleSection.OVERVIEW) }
    var pkg by remember(moduleId) { mutableStateOf<ExtensionPackageV3?>(null) }
    var progress by remember(moduleId) { mutableStateOf<ModuleProgress?>(null) }
    var loadFailed by remember(moduleId) { mutableStateOf(false) }
    var renaming by remember(moduleId) { mutableStateOf(false) }
    var renameText by remember(moduleId) { mutableStateOf("") }
    var confirmDelete by remember(moduleId) { mutableStateOf(false) }
    var actionMessage by remember(moduleId) { mutableStateOf<String?>(null) }
    var crossSpaceEdges by remember(moduleId) { mutableStateOf<List<CrossSpaceEdgeRecord>>(emptyList()) }
    var showLinkPicker by remember(moduleId) { mutableStateOf(false) }
    var linkNote by remember(moduleId) { mutableStateOf("") }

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

    LaunchedEffect(moduleId, pendingActions.size, actionMessage) {
        crossSpaceEdges = onListCrossSpaceEdges?.invoke("dev_module", moduleId) ?: emptyList()
    }

    val entry = controller.entryById(moduleId)
    val installed = entry?.installed
    val layout = entry?.layout ?: ModuleLayout()
    val currentPkg = pkg
    val spec = currentPkg?.developmentModule
    val summary = spec?.let { DevelopmentModuleProgress.summarize(it, progress?.variables.orEmpty()) }
    val linkedRefs = if (appState != null && currentPkg != null) {
        DevelopmentModuleCanonicalLinks.resolveAll(
            pkg = currentPkg,
            variables = progress?.variables.orEmpty(),
            state = appState
        )
    } else {
        emptyList()
    }
    val linkCandidates = if (appState != null) {
        CrossSpaceLinkCandidates.fromState(appState)
    } else {
        emptyList()
    }

    val availableSections = buildList {
        val currentSpec = spec
        if (currentSpec != null) {
            if (currentSpec.subdomains.isNotEmpty() || currentSpec.skills.isNotEmpty() ||
                currentSpec.milestones.isNotEmpty() || currentSpec.prerequisites.isNotEmpty()
            ) {
                add(DevelopmentModuleSection.STRUCTURE)
            }
            if (currentSpec.lessons.isNotEmpty()) add(DevelopmentModuleSection.LESSONS)
            if (currentSpec.exercises.isNotEmpty()) add(DevelopmentModuleSection.EXERCISES)
            if (currentSpec.scenarios.isNotEmpty()) add(DevelopmentModuleSection.SCENARIOS)
            if (currentSpec.assessments.isNotEmpty()) add(DevelopmentModuleSection.SELF_ASSESSMENT)
            if (currentSpec.routines.isNotEmpty()) add(DevelopmentModuleSection.PRACTICE)
            add(DevelopmentModuleSection.PROGRESS)
        }
        if (linkedRefs.isNotEmpty() || crossSpaceEdges.isNotEmpty() ||
            onListCrossSpaceEdges != null || onRemoveCrossSpaceEdge != null ||
            onAddCrossSpaceEdge != null || appState != null
        ) {
            add(DevelopmentModuleSection.LINKS)
        }
        if (installed != null) add(DevelopmentModuleSection.MANAGE)
    }
    val shownSection = if (selectedSection == DevelopmentModuleSection.OVERVIEW ||
        selectedSection in availableSections
    ) {
        selectedSection
    } else {
        DevelopmentModuleSection.OVERVIEW
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(shownSection, moduleId) {
        scrollState.scrollTo(0)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = style.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                            text = "DEVELOPMENT MODULE",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.emberText
                        )
                        Text(
                            text = pkg?.name ?: installed?.name ?: "Development Module",
                            style = MaterialTheme.typography.titleLarge,
                            color = style.text
                        )
                        if (shownSection != DevelopmentModuleSection.OVERVIEW) {
                            Text(
                                text = shownSection.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = style.text2
                            )
                        } else {
                            Text(
                                text = pkg?.description ?: installed?.description.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    CairnSecondaryButton(onClick = onDismiss) {
                        Text("Done")
                    }
                }
                HorizontalDivider(color = style.line)

                if (shownSection != DevelopmentModuleSection.OVERVIEW) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CairnSecondaryButton(
                            onClick = { selectedSection = DevelopmentModuleSection.OVERVIEW }
                        ) {
                            Text("Back to overview")
                        }
                        Text(
                            text = shownSection.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = style.text,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .imePadding()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        when (shownSection) {
                            DevelopmentModuleSection.OVERVIEW -> {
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

                                if (spec == null) {
                                    CairnSunkenBox {
                                        Text(
                                            "This package does not include a structured developmentModule block, so only its package details are shown.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                    }
                                } else {
                                    CairnSunkenBox {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Next step",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = style.text
                                            )
                                            Text(
                                                text = DevelopmentModuleProgress.nextActionLabel(
                                                    spec,
                                                    progress?.variables.orEmpty()
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text2
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if ((summary?.lessonsTotal ?: 0) > 0) {
                                                    CairnTagBadge(
                                                        text = "Lessons ${summary?.lessonsDone ?: 0}/${summary?.lessonsTotal ?: 0}"
                                                    )
                                                }
                                                if (spec.exercises.any { it.kind == "open_reflection" }) {
                                                    CairnTagBadge(text = "Reflections ${summary?.reflectionsSaved ?: 0}")
                                                }
                                                if ((summary?.assessmentsTotal ?: 0) > 0) {
                                                    CairnTagBadge(
                                                        text = "Assessments ${summary?.assessmentsCompleted ?: 0}/${summary?.assessmentsTotal ?: 0}"
                                                    )
                                                }
                                                if (spec.routines.isNotEmpty()) {
                                                    CairnTagBadge(text = "${summary?.practiceReps ?: 0} practice reps")
                                                }
                                            }
                                        }
                                    }

                                    SectionHeading("Sections", style.text)
                                    availableSections.forEach { target ->
                                        val details = sectionSummary(
                                            target = target,
                                            spec = spec,
                                            lessonsDone = summary?.lessonsDone ?: 0,
                                            lessonsTotal = summary?.lessonsTotal ?: 0,
                                            assessmentsCompleted = summary?.assessmentsCompleted ?: 0,
                                            assessmentsTotal = summary?.assessmentsTotal ?: 0,
                                            practiceReps = summary?.practiceReps ?: 0,
                                            linkedRecords = linkedRefs.size,
                                            crossSpaceLinks = crossSpaceEdges.size
                                        )
                                        CairnSunkenBox {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = details.first,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = style.text
                                                )
                                                Text(
                                                    text = details.second,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = style.text2
                                                )
                                                CairnSecondaryButton(
                                                    onClick = { selectedSection = target },
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(details.third)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            DevelopmentModuleSection.STRUCTURE -> {
                                val currentSpec = spec
                                if (currentSpec != null) {
                                    val skillName: (String) -> String = { id ->
                                        currentSpec.skills.firstOrNull { it.id == id }?.name ?: id
                                    }
                                    val milestoneName: (String) -> String = { id ->
                                        currentSpec.milestones.firstOrNull { it.id == id }?.name ?: id
                                    }
                                    if (currentSpec.subdomains.isNotEmpty()) {
                                        SectionHeading("Subdomains", style.text)
                                        currentSpec.subdomains.forEach { sub ->
                                            CairnSunkenBox {
                                                Text(
                                                    sub.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = style.text
                                                )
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
                                    if (currentSpec.skills.isNotEmpty()) {
                                        SectionHeading("Skills", style.text)
                                        currentSpec.skills.forEach { skill ->
                                            CairnSunkenBox {
                                                Text(
                                                    skill.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = style.text
                                                )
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
                                    if (currentSpec.milestones.isNotEmpty()) {
                                        SectionHeading("Milestones", style.text)
                                        currentSpec.milestones.forEach { milestone ->
                                            CairnSunkenBox {
                                                Text(
                                                    milestone.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = style.text
                                                )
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
                                    if (currentSpec.prerequisites.isNotEmpty()) {
                                        SectionHeading("Prerequisites", style.text)
                                        CairnSunkenBox {
                                            currentSpec.prerequisites.forEach { prereq ->
                                                val label = when {
                                                    prereq.skillId != null -> skillName(prereq.skillId)
                                                    prereq.milestoneId != null -> milestoneName(prereq.milestoneId)
                                                    else -> "Unspecified prerequisite"
                                                }
                                                Text(
                                                    "• $label",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = style.text2
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            DevelopmentModuleSection.LESSONS -> {
                                val currentSpec = spec
                                if (currentSpec != null) {
                                    currentSpec.lessons.forEach { lesson ->
                                        val proposeRecall: (() -> Unit)? = if (onProposeAction != null) {
                                            {
                                                DevelopmentModuleApprovals.proposeLessonLearning(
                                                    pluginId = moduleId,
                                                    pluginName = currentSpec.name,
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
                            }

                            DevelopmentModuleSection.EXERCISES -> {
                                val currentSpec = spec
                                if (currentSpec != null) {
                                    currentSpec.exercises.forEach { exercise ->
                                        val proposeVaultCapture: ((String) -> Unit)? =
                                            if (exercise.kind == "open_reflection" && onProposeAction != null) {
                                                { text ->
                                                    DevelopmentModuleApprovals.proposeVaultCapture(
                                                        pluginId = moduleId,
                                                        pluginName = currentSpec.name,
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
                            }

                            DevelopmentModuleSection.SCENARIOS -> {
                                val currentSpec = spec
                                if (currentSpec != null) {
                                    currentSpec.scenarios.forEach { scenario ->
                                        ScenarioCard(scenario = scenario)
                                    }
                                }
                            }

                            DevelopmentModuleSection.SELF_ASSESSMENT -> {
                                val currentSpec = spec
                                if (currentSpec != null) {
                                    currentSpec.assessments.forEach { assessment ->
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
                            }

                            DevelopmentModuleSection.PRACTICE -> {
                                val currentSpec = spec
                                if (currentSpec != null) {
                                    currentSpec.routines.forEach { routine ->
                                        val proposeBlock: (() -> Unit)? = if (onProposeAction != null) {
                                            {
                                                DevelopmentModuleApprovals.proposeRoutineTimeBlock(
                                                    pluginId = moduleId,
                                                    pluginName = currentSpec.name,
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

                            DevelopmentModuleSection.PROGRESS -> {
                                val currentSpec = spec
                                val currentProgress = progress
                                if (currentSpec != null && currentProgress != null) {
                                    val currentSummary = DevelopmentModuleProgress.summarize(
                                        currentSpec,
                                        currentProgress.variables
                                    )
                                    val evidenceRefs = if (onRegisterEvidence != null) {
                                        DevelopmentModuleEvidenceBridge.proposedRefs(
                                            moduleId = moduleId,
                                            moduleName = currentSpec.name,
                                            spec = currentSpec,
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
                                                if (currentSummary.lessonsTotal > 0) {
                                                    CairnTagBadge(
                                                        text = "Lessons ${currentSummary.lessonsDone}/${currentSummary.lessonsTotal}"
                                                    )
                                                }
                                                if (currentSpec.exercises.any { it.kind == "open_reflection" }) {
                                                    CairnTagBadge(text = "Reflections ${currentSummary.reflectionsSaved}")
                                                }
                                                if (currentSummary.assessmentsTotal > 0) {
                                                    CairnTagBadge(
                                                        text = "Assessments ${currentSummary.assessmentsCompleted}/${currentSummary.assessmentsTotal}"
                                                    )
                                                }
                                                if (currentSpec.routines.isNotEmpty()) {
                                                    CairnTagBadge(text = "${currentSummary.practiceReps} practice reps")
                                                }
                                            }
                                            val tiers = DevelopmentModuleProgress.evidenceTiers(
                                                currentSpec,
                                                currentProgress.variables
                                            )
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
                                                text = if (currentSummary.hasAnyProgress) {
                                                    "Progress is saved privately in this module's state on this device."
                                                } else {
                                                    "No progress logged yet. Work through the activities — each step is saved automatically on this device."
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
                                    Text(
                                        "Lesson completion, reflections, self-ratings and practice reps are stored privately in this module's state on this device. Pausing preserves all module data.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text3
                                    )
                                } else {
                                    Text(
                                        "Loading progress…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                }
                            }

                            DevelopmentModuleSection.LINKS -> {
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
                                } else {
                                    SectionHeading("Linked records", style.text)
                                    CairnSunkenBox {
                                        Text(
                                            "No linked records yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                    }
                                }

                                if (crossSpaceEdges.isNotEmpty() || onRemoveCrossSpaceEdge != null || onAddCrossSpaceEdge != null) {
                                    SectionHeading("Cross-space links", style.text)
                                    if (crossSpaceEdges.isEmpty()) {
                                        CairnSunkenBox {
                                            Text(
                                                "No cross-space links yet. Links connect this module to Plan/Learn/Vault records by id (never by copied payload).",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text2
                                            )
                                        }
                                    } else {
                                        crossSpaceEdges.forEach { edge ->
                                            CairnSunkenBox {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            "${edge.sourceKind}:${edge.sourceId} → ${edge.targetKind}:${edge.targetId}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = style.text
                                                        )
                                                        if (edge.note.isNotBlank()) {
                                                            Text(
                                                                edge.note,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = style.text2
                                                            )
                                                        }
                                                    }
                                                    if (onRemoveCrossSpaceEdge != null) {
                                                        CairnSecondaryButton(onClick = {
                                                            onRemoveCrossSpaceEdge(edge.edgeId)
                                                            crossSpaceEdges = crossSpaceEdges.filterNot { it.edgeId == edge.edgeId }
                                                        }) {
                                                            Text("Remove")
                                                        }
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
                                                    Text(
                                                        "No linkable records found in Plan, Learn or Vault yet.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = style.text2
                                                    )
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
                                                                    crossSpaceEdges = onListCrossSpaceEdges?.invoke(
                                                                        "dev_module",
                                                                        moduleId
                                                                    ) ?: crossSpaceEdges
                                                                    linkNote = ""
                                                                    showLinkPicker = false
                                                                }
                                                            }
                                                        }) {
                                                            Text(
                                                                "${candidate.kind.label}: ${candidate.title.take(24)}",
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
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
                            }

                            DevelopmentModuleSection.MANAGE -> {
                                val currentInstalled = installed
                                if (currentInstalled != null) {
                                    val visibleIds = controller.modules.map { it.pluginId }
                                    val visibleIndex = visibleIds.indexOf(moduleId)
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
                                                renameText = currentInstalled.name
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
                                                        actionMessage = "Duplicated as a new module (${newId.removePrefix("devmod_")})."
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
                        }
                    }
                }

                if (installed != null) {
                    HorizontalDivider(color = style.line)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                }
            }
        }
    }
}

private fun sectionSummary(
    target: DevelopmentModuleSection,
    spec: com.selfcarehero.nativeapp.plugins.DevelopmentModuleSpec,
    lessonsDone: Int,
    lessonsTotal: Int,
    assessmentsCompleted: Int,
    assessmentsTotal: Int,
    practiceReps: Int,
    linkedRecords: Int,
    crossSpaceLinks: Int
): Triple<String, String, String> = when (target) {
    DevelopmentModuleSection.STRUCTURE -> Triple(
        "Structure & skills",
        "${spec.subdomains.size} subdomains · ${spec.skills.size} skills · ${spec.milestones.size} milestones",
        "Open structure"
    )
    DevelopmentModuleSection.LESSONS -> Triple(
        "Lessons",
        "$lessonsDone of $lessonsTotal complete",
        "Open lessons"
    )
    DevelopmentModuleSection.EXERCISES -> Triple(
        "Exercises",
        "${spec.exercises.size} exercise${if (spec.exercises.size == 1) "" else "s"}",
        "Open exercises"
    )
    DevelopmentModuleSection.SCENARIOS -> Triple(
        "Scenarios",
        "${spec.scenarios.size} scenario${if (spec.scenarios.size == 1) "" else "s"}",
        "Open scenarios"
    )
    DevelopmentModuleSection.SELF_ASSESSMENT -> Triple(
        "Self-Assessment",
        "$assessmentsCompleted of $assessmentsTotal completed",
        "Open self-assessment"
    )
    DevelopmentModuleSection.PRACTICE -> Triple(
        "Practice routine",
        "$practiceReps practice rep${if (practiceReps == 1) "" else "s"} logged",
        "Open practice"
    )
    DevelopmentModuleSection.PROGRESS -> Triple(
        "Progress & evidence",
        "Honest evidence tiers — mastery is never inferred",
        "Open progress & evidence"
    )
    DevelopmentModuleSection.LINKS -> Triple(
        "Links",
        "$linkedRecords linked record${if (linkedRecords == 1) "" else "s"} · $crossSpaceLinks cross-space link${if (crossSpaceLinks == 1) "" else "s"}",
        "Open links"
    )
    DevelopmentModuleSection.MANAGE -> Triple(
        "Module management",
        "Pin, hide, archive, rename, export, duplicate or delete",
        "Open manage"
    )
    DevelopmentModuleSection.OVERVIEW -> Triple("Overview", "", "Overview")
}
