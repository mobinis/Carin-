package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.domain.CareRoutineCategory
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine

// === YOU SANCTUARY & STUDIO (PHASE 6) ===

fun SanctuaryViewModel.setYouAiReflectionConsent(granted: Boolean) {
    val label = if (granted) "Optional AI reflection assistance enabled" else "AI reflection assistance turned off"
    updateState(toast = label) { state ->
        YouSanctuaryStudioEngine.setAiReflectionConsent(state, granted)
    }
}

fun SanctuaryViewModel.saveYouUnderstandHypothesis(
    id: String? = null,
    title: String,
    note: String,
    domainId: String = "wl_emotional_wellbeing",
    status: String = "revisable",
    userCorrection: String = ""
) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return
    updateState(toast = "Saved self-understanding note") { state ->
        YouSanctuaryStudioEngine.addOrUpdateHypothesis(
            state = state,
            id = id,
            title = cleanTitle,
            note = note,
            domainId = domainId,
            status = status,
            userCorrection = userCorrection
        )
    }
}

fun SanctuaryViewModel.dismissYouUnderstandHypothesis(hypothesisId: String) {
    updateState(toast = "Dismissed hypothesis (original logs unchanged)") { state ->
        YouSanctuaryStudioEngine.dismissHypothesis(state, hypothesisId)
    }
}

fun SanctuaryViewModel.submitYouDiscoverCheckIn(
    focusArea: String,
    energyPattern: String,
    reflectionDepthPreference: String
) {
    updateState(toast = "Saved self-check; unedited interpretations flagged for fresh look") { state ->
        YouSanctuaryStudioEngine.submitDiscoverCheckIn(
            state = state,
            currentFocusArea = focusArea,
            energyPattern = energyPattern,
            reflectionDepthPreference = reflectionDepthPreference
        )
    }
}

fun SanctuaryViewModel.reviewYouObservation(
    observationId: String,
    status: String,
    userCorrection: String = ""
) {
    val msg = when (status) {
        "confirmed" -> "Observation confirmed"
        "dismissed" -> "Observation dismissed (source logs kept intact)"
        "corrected" -> "Saved your correction"
        else -> "Observation updated"
    }
    updateState(toast = msg) { state ->
        YouSanctuaryStudioEngine.reviewObservation(
            state = state,
            observationId = observationId,
            status = status,
            userCorrection = userCorrection
        )
    }
}

fun SanctuaryViewModel.completeYouCareRoutine(routineId: String) {
    val today = DateTimeUtils.todayStr()
    updateState(toast = "Gentle care moment recorded") { state ->
        YouSanctuaryStudioEngine.completeCareRoutine(state, routineId, today)
    }
}

fun SanctuaryViewModel.skipYouCareRoutine(routineId: String) {
    val today = DateTimeUtils.todayStr()
    updateState(toast = "Skipped gently for today — zero penalty") { state ->
        YouSanctuaryStudioEngine.skipCareRoutine(state, routineId, today)
    }
}

fun SanctuaryViewModel.toggleYouCareRoutinePause(routineId: String, paused: Boolean) {
    val msg = if (paused) "Routine paused calmly" else "Routine resumed"
    updateState(toast = msg) { state ->
        YouSanctuaryStudioEngine.pauseOrResumeCareRoutine(state, routineId, paused)
    }
}

fun SanctuaryViewModel.addYouCustomCareRoutine(
    title: String,
    category: CareRoutineCategory,
    gentleStep: String
) {
    if (title.trim().isEmpty()) return
    updateState(toast = "Added care routine '${title.trim()}'") { state ->
        YouSanctuaryStudioEngine.addCustomCareRoutine(state, title, category, gentleStep)
    }
}

fun SanctuaryViewModel.sendCareRoutineToPlan(title: String, categoryId: String) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateState(toast = "Sent '$cleanTitle' to Plan inbox") { s ->
        val existing = s.connectedTasks.orEmpty().any {
            it.title.equals(cleanTitle, ignoreCase = true) && it.status != "done"
        }
        if (existing) {
            s
        } else {
            val task = ConnectedTask(
                id = DateTimeUtils.nextUniqueId("ct_care", now),
                title = cleanTitle,
                description = "Added gently from You -> Care ($categoryId)",
                pillar = "rest",
                priority = "medium",
                status = "todo",
                estimatedDurationMinutes = 10,
                scheduledDate = today,
                isBacklog = true,
                createdAt = now,
                updatedAt = now
            )
            s.copy(connectedTasks = listOf(task) + s.connectedTasks.orEmpty())
        }
    }
}

fun SanctuaryViewModel.recordYouConnectSkillPractice(skillId: String) {
    updateState(toast = "Logged communication practice") { state ->
        YouSanctuaryStudioEngine.recordConnectSkillPractice(state, skillId)
    }
}

fun SanctuaryViewModel.dismissYouGrowthEvidence(evidenceId: String) {
    updateState(toast = "Dismissed evidence reference (source record kept)") { state ->
        YouSanctuaryStudioEngine.dismissEvidenceReference(state, evidenceId)
    }
}

fun SanctuaryViewModel.restoreYouGrowthEvidence() {
    updateState(toast = "Restored dismissed evidence references") { state ->
        YouSanctuaryStudioEngine.restoreDismissedEvidence(state)
    }
}

fun SanctuaryViewModel.correctYouGrowthEvidence(evidenceId: String, correction: String) {
    updateState(toast = "Saved correction on evidence note") { state ->
        YouSanctuaryStudioEngine.correctEvidenceNote(state, evidenceId, correction)
    }
}

fun SanctuaryViewModel.updateYouLegacyDomainConfidence(domId: String, confidencePct: Int) {
    updateState(toast = "Updated self-reported domain confidence") { state ->
        YouSanctuaryStudioEngine.updateLegacyDomConfidence(state, domId, confidencePct)
    }
}

// === SINGLE CANONICAL WORKOUT TIMER RECOVERY ===

fun SanctuaryViewModel.startOrResumeCanonicalWorkoutTimer(
    routineName: String,
    routineId: String? = null,
    prepDefaultSeconds: Int = appState.value.workoutTimerConfig?.preparationSeconds ?: 15,
    restDefaultSeconds: Int = appState.value.workoutTimerConfig?.restSeconds ?: 45
) {
    val nowMs = System.currentTimeMillis()
    updateState { state ->
        YouSanctuaryStudioEngine.startOrResumeWorkoutTimer(
            state = state,
            routineName = routineName,
            routineId = routineId,
            prepDefaultSeconds = prepDefaultSeconds,
            restDefaultSeconds = restDefaultSeconds,
            nowMs = nowMs
        )
    }
}

fun SanctuaryViewModel.pauseCanonicalWorkoutTimer() {
    val nowMs = System.currentTimeMillis()
    updateState { state ->
        YouSanctuaryStudioEngine.pauseWorkoutTimer(state, nowMs)
    }
}

fun SanctuaryViewModel.switchCanonicalWorkoutTimerPhase(
    nextPhase: String,
    nextPhaseDurationSeconds: Int,
    keepRunning: Boolean? = null
) {
    val nowMs = System.currentTimeMillis()
    updateState { state ->
        YouSanctuaryStudioEngine.switchWorkoutTimerPhase(
            state = state,
            nextPhase = nextPhase,
            nextPhaseDurationSeconds = nextPhaseDurationSeconds,
            keepRunning = keepRunning,
            nowMs = nowMs
        )
    }
}

fun SanctuaryViewModel.adjustCanonicalWorkoutTimerRemaining(deltaSeconds: Int) {
    val nowMs = System.currentTimeMillis()
    updateState { state ->
        YouSanctuaryStudioEngine.adjustWorkoutTimerRemaining(state, deltaSeconds, nowMs)
    }
}

fun SanctuaryViewModel.clearCanonicalWorkoutTimer() {
    updateState { state ->
        YouSanctuaryStudioEngine.clearActiveWorkoutTimer(state)
    }
}
