package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.YouSection
import com.selfcarehero.nativeapp.domain.YouWorkspaceEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addYouCustomCareRoutine
import com.selfcarehero.nativeapp.ui.approveDevelopmentModuleAction
import com.selfcarehero.nativeapp.ui.proposeDevelopmentModuleAction
import com.selfcarehero.nativeapp.ui.registerDevelopmentModuleEvidence
import com.selfcarehero.nativeapp.ui.rejectDevelopmentModuleAction
import com.selfcarehero.nativeapp.ui.adjustCanonicalWorkoutTimerRemaining
import com.selfcarehero.nativeapp.ui.addCrossSpaceEdge
import com.selfcarehero.nativeapp.ui.listCrossSpaceEdgesFor
import com.selfcarehero.nativeapp.ui.removeCrossSpaceEdge
import com.selfcarehero.nativeapp.ui.clearCanonicalWorkoutTimer
import com.selfcarehero.nativeapp.ui.completeYouCareRoutine
import com.selfcarehero.nativeapp.ui.components.CairnBannerTone
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatusBanner
import com.selfcarehero.nativeapp.ui.correctYouGrowthEvidence
import com.selfcarehero.nativeapp.ui.dismissYouGrowthEvidence
import com.selfcarehero.nativeapp.ui.dismissYouUnderstandHypothesis
import com.selfcarehero.nativeapp.ui.openEnglishStudio
import com.selfcarehero.nativeapp.ui.openLearningEcosystem
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.pauseCanonicalWorkoutTimer
import com.selfcarehero.nativeapp.ui.recordYouConnectSkillPractice
import com.selfcarehero.nativeapp.ui.restoreYouGrowthEvidence
import com.selfcarehero.nativeapp.ui.reviewYouObservation
import com.selfcarehero.nativeapp.ui.saveWorkoutSession
import com.selfcarehero.nativeapp.ui.saveYouUnderstandHypothesis
import com.selfcarehero.nativeapp.ui.sendCareRoutineToPlan
import com.selfcarehero.nativeapp.ui.setYouAiReflectionConsent
import com.selfcarehero.nativeapp.ui.skipYouCareRoutine
import com.selfcarehero.nativeapp.ui.startOrResumeCanonicalWorkoutTimer
import com.selfcarehero.nativeapp.ui.submitYouDiscoverCheckIn
import com.selfcarehero.nativeapp.ui.switchCanonicalWorkoutTimerPhase
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.toggleYouCareRoutinePause
import com.selfcarehero.nativeapp.ui.updateYouLegacyDomainConfidence

/**
 * Reconstructed You Sanctuary & Studio organizing Overview, Understand, Care, Connect,
 * Develop, and Growth Evidence alongside Profile, Money, Body, and Application Settings.
 */
@Composable
fun YouHubScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val journalHomeSummary by viewModel.journalHomeSummary.collectAsState()
    val pendingDevelopmentModuleActions by viewModel.pendingDevelopmentModuleActions.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()

    var todayStr by rememberSaveable { mutableStateOf(DateTimeUtils.todayStr()) }
    var activeSectionId by rememberSaveable { mutableStateOf(YouSection.OVERVIEW.id) }
    var templateFeedback by rememberSaveable { mutableStateOf<String?>(null) }
    var showCareWorkoutPlayer by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val freshToday = DateTimeUtils.todayStr()
        if (freshToday != todayStr) {
            todayStr = freshToday
        }
    }

    val activeSection = YouSection.entries.firstOrNull { it.id == activeSectionId } ?: YouSection.OVERVIEW
    val youSectionRequest by viewModel.youSectionRequest.collectAsState()
    LaunchedEffect(youSectionRequest) {
        val requested = youSectionRequest ?: return@LaunchedEffect
        val matched = YouSection.entries.firstOrNull { it.id.equals(requested, ignoreCase = true) }
        if (matched != null) {
            activeSectionId = matched.id
        }
        viewModel.consumeYouSectionRequest()
    }

    val snapshot = remember(
        appState,
        prefs,
        isUnlocked,
        todayStr
    ) {
        YouWorkspaceEngine.buildSnapshot(
            state = appState,
            userName = prefs.userName,
            stylePreset = prefs.stylePreset,
            isDarkModePref = prefs.isDarkMode,
            lowEnergyPref = prefs.lowEnergyMode,
            mvdPref = prefs.mvdModeEnabled,
            quietHoursStart = prefs.quietHoursStart,
            quietHoursEnd = prefs.quietHoursEnd,
            allowHardAlarms = prefs.allowHardAlarms,
            biometricPrefsEnabled = prefs.biometricUnlockEnabled,
            isUnlocked = isUnlocked,
            todayStr = todayStr
        )
    }

    if (isStateLoading && appState.nodes.isEmpty() && appState.connectedGoals.isNullOrEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            CairnStatusBanner(
                title = "Loading your profile",
                message = "Reading preferences, domains, body practices, and money summaries…",
                tone = CairnBannerTone.LOADING
            )
        }
        return
    }

    val primaryPdfSections = remember { YouSection.entries.filter { it.isPrimaryPdfArea } }
    val secondaryYouSections = remember { YouSection.entries.filterNot { it.isPrimaryPdfArea } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!stateLoadError.isNullOrBlank()) {
            item(key = "you_load_error") {
                CairnStatusBanner(
                    title = "Couldn't finish loading state",
                    message = stateLoadError.orEmpty(),
                    tone = CairnBannerTone.DANGER,
                    action = {
                        CairnSecondaryButton(onClick = { viewModel.retryLoadState() }) {
                            Text("Retry Load")
                        }
                    }
                )
            }
        }

        item(key = "you_header_sections") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profile, domains & money",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = style.text2,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = snapshot.profile.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = style.text3
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(primaryPdfSections, key = { it.id }) { section ->
                        CairnSelectChip(
                            label = section.label,
                            selected = activeSection == section,
                            onClick = { activeSectionId = section.id },
                            isEmberHighlight = activeSection == section
                        )
                    }
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(secondaryYouSections, key = { it.id }) { section ->
                        CairnSelectChip(
                            label = section.label,
                            selected = activeSection == section,
                            onClick = { activeSectionId = section.id },
                            isEmberHighlight = activeSection == section
                        )
                    }
                }
            }
        }

        when (activeSection) {
            YouSection.OVERVIEW -> youOverviewSection(
                snapshot = snapshot,
                journalSummary = journalHomeSummary,
                isJournalLocked = appState.pinLockEnabled && appState.lockJournal && !isUnlocked,
                isReviewsLocked = appState.pinLockEnabled && (appState.lockReviews == true) && !isUnlocked,
                onLockNow = { viewModel.lockSession() },
                onSelectSection = { activeSectionId = it.id },
                onOpenMoneyTab = { tab -> viewModel.openMoneyPillar(tab = tab) },
                onOpenPersonalDev = { viewModel.openLearningEcosystem(mode = "domains") },
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth
            )

            YouSection.UNDERSTAND -> youUnderstandSection(
                snapshot = snapshot,
                onSetAiReflectionConsent = { viewModel.setYouAiReflectionConsent(it) },
                onSaveHypothesis = { id, title, note, correction ->
                    viewModel.saveYouUnderstandHypothesis(
                        id = id,
                        title = title,
                        note = note,
                        status = if (id != null) "confirmed" else "revisable",
                        userCorrection = correction
                    )
                },
                onDismissHypothesis = { viewModel.dismissYouUnderstandHypothesis(it) },
                onSubmitDiscoverCheckIn = { focus, energy, depth ->
                    viewModel.submitYouDiscoverCheckIn(focus, energy, depth)
                },
                onReviewObservation = { obsId, status, correction ->
                    viewModel.reviewYouObservation(obsId, status, correction)
                },
                onOpenReflect = { onNavigate(SanctuaryRoute.REFLECT) },
                onOpenAiSettings = { onNavigate(SanctuaryRoute.SETTINGS) }
            )

            YouSection.CARE -> youCareSection(
                snapshot = snapshot,
                onCompleteRoutine = { viewModel.completeYouCareRoutine(it) },
                onSkipRoutine = { viewModel.skipYouCareRoutine(it) },
                onTogglePauseRoutine = { id, paused -> viewModel.toggleYouCareRoutinePause(id, paused) },
                onAddCustomRoutine = { title, cat, step -> viewModel.addYouCustomCareRoutine(title, cat, step) },
                onSendToPlan = { title, catId -> viewModel.sendCareRoutineToPlan(title, catId) },
                onLaunchWorkoutTimer = { showCareWorkoutPlayer = true },
                onNavigateGrowth = onNavigateGrowth
            )

            YouSection.CONNECT -> youConnectSection(
                snapshot = snapshot,
                onRecordPractice = { viewModel.recordYouConnectSkillPractice(it) },
                onOpenCommScenarios = { viewModel.openLearningEcosystem(mode = "scenarios") },
                onOpenEnglishStudio = { viewModel.openEnglishStudio() },
                onOpenRelationships = { onNavigateGrowth(GrowthHub.LIFE_ATLAS) }
            )

            YouSection.GROWTH_EVIDENCE -> youGrowthEvidenceSection(
                snapshot = snapshot,
                onDismissEvidence = { viewModel.dismissYouGrowthEvidence(it) },
                onRestoreDismissed = { viewModel.restoreYouGrowthEvidence() },
                onCorrectEvidence = { id, note -> viewModel.correctYouGrowthEvidence(id, note) }
            )

            YouSection.PROFILE -> youProfileSection(
                snapshot = snapshot,
                journalSummary = journalHomeSummary,
                isJournalLocked = appState.pinLockEnabled && appState.lockJournal && !isUnlocked,
                isReviewsLocked = appState.pinLockEnabled && (appState.lockReviews == true) && !isUnlocked,
                onLockNow = { viewModel.lockSession() },
                templateFeedback = templateFeedback,
                onAddFaithTemplate = {
                    var added = 0
                    viewModel.updateState(rescheduleAlarms = true) { s ->
                        val (next, count) = YouWorkspaceEngine.applyOptionalFaithTemplate(s)
                        added = count
                        next
                    }
                    templateFeedback = if (added > 0) {
                        "Added Faith & Prayer template ($added item(s)). Existing items were preserved."
                    } else {
                        "Faith & Prayer template is already present — no duplicates added."
                    }
                },
                onAddMedTemplate = {
                    var added = 0
                    viewModel.updateState(rescheduleAlarms = true) { s ->
                        val (next, count) = YouWorkspaceEngine.applyOptionalMedicationTemplate(s)
                        added = count
                        next
                    }
                    templateFeedback = if (added > 0) {
                        "Added Medication Reminder template ($added item(s)). Existing items were preserved."
                    } else {
                        "Medication Reminder template is already present — no duplicates added."
                    }
                },
                onOpenPersonalDev = { viewModel.openLearningEcosystem(mode = "domains") },
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth
            )

            YouSection.DEVELOPMENT -> youDevelopmentSection(
                snapshot = snapshot,
                onOpenPersonalDev = { viewModel.openLearningEcosystem(mode = "domains") },
                onOpenMoneyTab = { tab -> viewModel.openMoneyPillar(tab = tab) },
                onUpdateLegacyDomainConfidence = { domId, pct ->
                    viewModel.updateYouLegacyDomainConfidence(domId, pct)
                },
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth,
                appState = appState,
                pendingModuleActions = pendingDevelopmentModuleActions,
                onProposeModuleAction = { viewModel.proposeDevelopmentModuleAction(it) },
                onApproveModuleAction = { viewModel.approveDevelopmentModuleAction(it) },
                onRejectModuleAction = { viewModel.rejectDevelopmentModuleAction(it) },
                onRegisterModuleEvidence = { viewModel.registerDevelopmentModuleEvidence(it) },
                onListCrossSpaceEdges = { kind, id -> viewModel.listCrossSpaceEdgesFor(kind, id) },
                onRemoveCrossSpaceEdge = { edgeId -> viewModel.removeCrossSpaceEdge(edgeId) },
                onAddCrossSpaceEdge = { sourceKind, sourceId, targetKind, targetId, note ->
                    viewModel.addCrossSpaceEdge(sourceKind, sourceId, targetKind, targetId, note)
                }
            )

            YouSection.MONEY -> youMoneySection(
                snapshot = snapshot,
                onOpenMoneyTab = { tab -> viewModel.openMoneyPillar(tab = tab) }
            )

            YouSection.BODY -> youBodySection(
                snapshot = snapshot,
                onNavigateGrowth = onNavigateGrowth
            )

            YouSection.SETTINGS -> youSettingsSection(
                snapshot = snapshot,
                onLockNow = { viewModel.lockSession() },
                onNavigate = onNavigate
            )
        }
    }

    if (showCareWorkoutPlayer) {
        WorkoutPlayerDialog(
            template = appState.workoutTemplates.firstOrNull(),
            exerciseLibrary = appState.exerciseLibrary,
            prepDefault = appState.workoutTimerConfig?.preparationSeconds ?: 15,
            restDefault = appState.workoutTimerConfig?.restSeconds ?: 45,
            persistedTimer = snapshot.activeWorkoutTimer,
            onTimerStartOrResume = { name, id ->
                viewModel.startOrResumeCanonicalWorkoutTimer(name, id)
            },
            onTimerPause = { viewModel.pauseCanonicalWorkoutTimer() },
            onTimerSwitchPhase = { nextPhase, nextDur, keepRunning ->
                viewModel.switchCanonicalWorkoutTimerPhase(nextPhase, nextDur, keepRunning)
            },
            onTimerAdjustRemaining = { delta ->
                viewModel.adjustCanonicalWorkoutTimerRemaining(delta)
            },
            onTimerClear = { viewModel.clearCanonicalWorkoutTimer() },
            onDismiss = { showCareWorkoutPlayer = false },
            onSaveSession = { name, mins, logs, notes, overallRpe ->
                viewModel.clearCanonicalWorkoutTimer()
                viewModel.saveWorkoutSession(
                    routineName = name,
                    durationMinutes = mins,
                    exercises = logs,
                    notes = notes,
                    overallRpe = overallRpe,
                    routineId = appState.workoutTemplates.firstOrNull()?.id
                )
                showCareWorkoutPlayer = false
            }
        )
    }
}

