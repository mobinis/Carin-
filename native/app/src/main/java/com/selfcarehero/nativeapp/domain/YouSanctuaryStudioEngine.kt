package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlin.math.max

/**
 * Pure Kotlin domain engine for Cairn's Phase 6 You Sanctuary & Studio:
 * - Overview, Understand (Discover / Reflect / Observe), Care (Garden + equal practical list/form
 *   for Body, Mind, Daily Routines, Environment), Connect (Listening, Empathy, Boundaries,
 *   Disagreement/Conflict, Public Speaking), Develop (16 wl_* + 12 dom_* + 6 PD domains bridge),
 *   Growth Evidence (multi-dimensional, zero overall score), and Single Canonical Workout Timer
 *   with monotonic pause-safe recovery across process death/recreation.
 *
 * Persistence uses AppState.userSettings keys exclusively so Room schema remains at v5.
 */

// ---------------------------------------------------------------------------
// 1. 16 wl_* + 12 dom_* + 12 *DomainConfidence + 6 PD Domains Reconciliation
// ---------------------------------------------------------------------------

data class DomainConfidenceBridgeEntry(
    val wlDomainId: String,
    val wlOrder: Int,
    val wlTitle: String,
    val wlShortTitle: String,
    val pillarGroup: String,
    val legacyDomIds: List<String>,
    val personalDevDomainIds: List<String>,
    val legacyConfidencePct: Int,
    val confidenceNote: String,
    val evidenceIndexPct: Int,
    val isSelfReportOnly: Boolean = true
)

// ---------------------------------------------------------------------------
// 2. Understand (Discover / Reflect / Observe + Hypotheses + AI Boundary)
// ---------------------------------------------------------------------------

@Serializable
data class UnderstandHypothesis(
    val id: String = "",
    val title: String = "",
    val note: String = "",
    val domainId: String = "wl_emotional_wellbeing",
    val status: String = "revisable", // "revisable" | "confirmed" | "stale_revisit_suggested" | "dismissed"
    val userCorrection: String = "",
    val updatedAtMs: Long = 0L
)

@Serializable
data class UnderstandObservationReview(
    val observationId: String = "",
    val status: String = "pending", // "pending" | "confirmed" | "dismissed" | "corrected"
    val userCorrection: String = "",
    val updatedAtMs: Long = 0L
)

@Serializable
data class UnderstandDiscoverCheckIn(
    val currentFocusArea: String = "",
    val energyPattern: String = "steady", // "low" | "steady" | "variable"
    val reflectionDepthPreference: String = "practical", // "practical" | "gentle" | "structured"
    val answerRevision: Int = 0,
    val updatedAtMs: Long = 0L
)

@Serializable
data class YouUnderstandPersistedState(
    val aiReflectionConsentGranted: Boolean = false,
    val hypotheses: List<UnderstandHypothesis> = emptyList(),
    val observationReviews: Map<String, UnderstandObservationReview> = emptyMap(),
    val discoverCheckIn: UnderstandDiscoverCheckIn = UnderstandDiscoverCheckIn()
)

data class ObservedPatternSummary(
    val id: String,
    val title: String,
    val detail: String,
    val dateWindow: String,
    val sourceCountsLabel: String,
    val uncertaintyNote: String,
    val reviewStatus: String,
    val userCorrection: String
)

data class YouUnderstandSummary(
    val aiReflectionConsentGranted: Boolean,
    val isJournalLocked: Boolean,
    val visibleJournalCount: Int?,
    val discoverCheckIn: UnderstandDiscoverCheckIn,
    val activeHypotheses: List<UnderstandHypothesis>,
    val dismissedHypothesesCount: Int,
    val observations: List<ObservedPatternSummary>
)

// ---------------------------------------------------------------------------
// 3. Care Sanctuary (Garden + Body / Mind / Daily Routines / Environment)
// ---------------------------------------------------------------------------

enum class CareRoutineCategory(val id: String, val label: String) {
    BODY("body", "Body"),
    MIND("mind", "Mind"),
    DAILY_ROUTINES("daily_routines", "Daily Routines"),
    ENVIRONMENT("environment", "Environment")
}

@Serializable
data class CareRoutineItem(
    val id: String = "",
    val title: String = "",
    val categoryId: String = CareRoutineCategory.BODY.id,
    val gentleStep: String = "",
    val isCustom: Boolean = false,
    val status: String = "active", // "active" | "completed_today" | "skipped_today" | "paused"
    val lastCompletedDate: String = "",
    val lastSkippedDate: String = "",
    val completedMomentsTotal: Int = 0,
    val linkedPlanTaskTitle: String? = null
)

@Serializable
data class YouCarePersistedState(
    val routines: List<CareRoutineItem> = emptyList(),
    val cumulativeCareMoments: Int = 0
)

data class YouCareSummary(
    val routines: List<CareRoutineItem>,
    val completedTodayCount: Int,
    val pausedCount: Int,
    val skippedTodayCount: Int,
    val gardenGrowthStage: Int,
    val gardenStageLabel: String,
    val cumulativeCareMoments: Int,
    val supportiveNotice: String
)

// ---------------------------------------------------------------------------
// 4. Connect Coaching (Listening, Empathy, Boundaries, Conflict, Public Speaking)
// ---------------------------------------------------------------------------

data class ConnectSkillGuide(
    val id: String,
    val title: String,
    val practicalCue: String,
    val samplePhrase: String,
    val domainId: String
)

data class YouConnectSummary(
    val skills: List<ConnectSkillGuide>,
    val completedCommScenarios: Int,
    val totalCommScenarios: Int,
    val activeContactsCount: Int,
    val practicedIds: List<String>
)

// ---------------------------------------------------------------------------
// 5. Growth Evidence (4 PDF Evidence Types — Zero Overall Personal Score)
// ---------------------------------------------------------------------------

enum class GrowthEvidenceType(val id: String, val label: String, val helperText: String) {
    SELF_REPORTED_GROWTH(
        "self_reported_growth",
        "Self-reported growth",
        "Confidence you chose to revise or log yourself — never treated as external proof."
    ),
    OBSERVED_PATTERN(
        "observed_pattern",
        "Observed pattern",
        "Descriptive pattern from dated check-ins or routines with explicit source counts."
    ),
    PRACTICED_ABILITY(
        "practiced_ability",
        "Practiced ability",
        "Logged exercises, scenarios, workouts, or practical reps you completed."
    ),
    DEMONSTRATED_CAPABILITY(
        "demonstrated_capability",
        "Demonstrated capability",
        "Completed domain scenario checks, milestones, or saved teach-back outcomes."
    )
}

data class GrowthEvidenceEntry(
    val id: String,
    val type: GrowthEvidenceType,
    val title: String,
    val domainId: String,
    val sourceRecordType: String,
    val sourceRecordId: String,
    val sourceDisplayLabel: String,
    val dateStr: String,
    val userCorrection: String,
    val isSourceMissing: Boolean
)

@Serializable
data class YouEvidencePersistedState(
    val dismissedEvidenceIds: List<String> = emptyList(),
    val userCorrectionsById: Map<String, String> = emptyMap(),
    val trackedSourceRefs: List<GrowthEvidenceSourceRef> = emptyList()
)

@Serializable
data class GrowthEvidenceSourceRef(
    val evidenceId: String = "",
    val title: String = "",
    val domainId: String = "wl_habits_systems",
    val evidenceTypeId: String = GrowthEvidenceType.PRACTICED_ABILITY.id,
    val sourceType: String = "task", // "task" | "workout" | "journal" | "goal"
    val sourceId: String = "",
    val dateStr: String = ""
)

data class YouGrowthEvidenceSummary(
    val entriesByType: Map<GrowthEvidenceType, List<GrowthEvidenceEntry>>,
    val totalVisibleCount: Int,
    val dismissedCount: Int
)

// ---------------------------------------------------------------------------
// 6. Single Canonical Workout Timer Recovery (Monotonic & Pause-Safe)
// ---------------------------------------------------------------------------

@Serializable
data class CanonicalWorkoutTimerSnapshot(
    val sessionId: String = "",
    val routineName: String = "Calisthenics Strength Session",
    val routineId: String? = null,
    val phase: String = "prep", // "prep" | "work" | "rest" | "complete"
    val phaseDurationSeconds: Int = 15,
    val remainingSecondsAtAnchor: Int = 15,
    val accumulatedWorkSeconds: Int = 0,
    val isRunning: Boolean = false,
    val runningSinceEpochMs: Long? = null,
    val prepDefaultSeconds: Int = 15,
    val restDefaultSeconds: Int = 45,
    val updatedAtMs: Long = 0L
) {
    fun computeElapsedWorkSeconds(nowMs: Long): Int {
        val activeSegment = if (isRunning && runningSinceEpochMs != null) {
            max(0L, (nowMs - runningSinceEpochMs) / 1000L).toInt()
        } else {
            0
        }
        return max(0, accumulatedWorkSeconds + activeSegment)
    }

    fun computeRemainingSeconds(nowMs: Long): Int {
        if (!isRunning || runningSinceEpochMs == null || phase == "complete") {
            return remainingSecondsAtAnchor.coerceAtLeast(0)
        }
        val elapsedSinceAnchor = max(0L, (nowMs - runningSinceEpochMs) / 1000L).toInt()
        return max(0, remainingSecondsAtAnchor - elapsedSinceAnchor)
    }
}

object YouSanctuaryStudioEngine {

    private const val KEY_UNDERSTAND = "you_understand_v1"
    private const val KEY_CARE = "you_care_v1"
    private const val KEY_CONNECT_PRACTICED = "you_connect_practiced_v1"
    private const val KEY_EVIDENCE = "you_evidence_v1"
    private const val KEY_WORKOUT_TIMER = "you_active_workout_timer_v1"

    // Exact mapping between the 16 canonical wl_* domains and all 12 legacy dom_* constants
    private val WL_TO_LEGACY_DOM_MAP: Map<String, List<String>> = mapOf(
        "wl_physical_vitality" to listOf(DOMAIN_FITNESS),
        "wl_sleep_recovery" to listOf(DOMAIN_FITNESS),
        "wl_nutrition_hydration" to listOf(DOMAIN_FITNESS),
        "wl_appearance_environment" to listOf(DOMAIN_APPEARANCE),
        "wl_posture_ergonomics" to listOf(DOMAIN_FITNESS),
        "wl_emotional_wellbeing" to listOf(DOMAIN_PSYCHOLOGY),
        "wl_communication" to listOf(DOMAIN_COMMUNICATION, DOMAIN_ENGLISH),
        "wl_relationships_family" to listOf(DOMAIN_RELATIONSHIPS),
        "wl_career_craft" to listOf(DOMAIN_CAREER),
        "wl_money_ventures" to listOf(DOMAIN_MONEY),
        "wl_knowledge_stem" to listOf(DOMAIN_LEARNING),
        "wl_digital_ai" to listOf(DOMAIN_LEARNING),
        "wl_habits_systems" to listOf(DOMAIN_LEARNING),
        "wl_creativity_content" to listOf(DOMAIN_CREATIVITY),
        "wl_practical_admin" to listOf(DOMAIN_SAFETY),
        "wl_values_purpose" to listOf(DOMAIN_IDENTITY)
    )

    private val WL_TO_PD_DOM_MAP: Map<String, List<String>> = mapOf(
        "wl_emotional_wellbeing" to listOf("dom_psych", "dom_emotion"),
        "wl_communication" to listOf("dom_comm"),
        "wl_relationships_family" to listOf("dom_social", "dom_comm"),
        "wl_knowledge_stem" to listOf("dom_critical"),
        "wl_habits_systems" to listOf("dom_habits")
    )

    val ALL_LEGACY_DOM_IDS: List<String> = listOf(
        DOMAIN_PSYCHOLOGY,
        DOMAIN_COMMUNICATION,
        DOMAIN_ENGLISH,
        DOMAIN_FITNESS,
        DOMAIN_APPEARANCE,
        DOMAIN_CREATIVITY,
        DOMAIN_SAFETY,
        DOMAIN_IDENTITY,
        DOMAIN_MONEY,
        DOMAIN_LEARNING,
        DOMAIN_CAREER,
        DOMAIN_RELATIONSHIPS
    )

    val CONNECT_SKILLS: List<ConnectSkillGuide> = listOf(
        ConnectSkillGuide(
            id = "conn_listening",
            title = "Active Listening",
            practicalCue = "Pause two seconds after someone finishes before planning your reply; reflect the core point in plain words.",
            samplePhrase = "If I'm hearing you right, your main concern is…",
            domainId = "wl_communication"
        ),
        ConnectSkillGuide(
            id = "conn_empathy",
            title = "Grounded Empathy",
            practicalCue = "Name the feeling and practical constraint without taking over or rushing to fix.",
            samplePhrase = "That sounds genuinely heavy with your week — do you want space to vent or brainstorm options?",
            domainId = "wl_relationships_family"
        ),
        ConnectSkillGuide(
            id = "conn_boundaries",
            title = "Clear Boundaries",
            practicalCue = "State what you can and cannot do clearly and warmly without over-explaining or apologizing unnecessarily.",
            samplePhrase = "I can't take that on today, though I can revisit it on Thursday.",
            domainId = "wl_communication"
        ),
        ConnectSkillGuide(
            id = "conn_conflict",
            title = "Disagreement & Conflict Repair",
            practicalCue = "Anchor on the shared goal first, describe observable behavior, and propose one testable next step.",
            samplePhrase = "We both want this shipped cleanly. When deadlines shift late, it squeezes review — can we agree on a cutoff?",
            domainId = "wl_relationships_family"
        ),
        ConnectSkillGuide(
            id = "conn_speaking",
            title = "Public Speaking & Clarity",
            practicalCue = "Open with one clear takeaway, breathe on punctuation, and keep eye contact steady for one phrase per person.",
            samplePhrase = "Here is the one decision we need today, followed by two reasons.",
            domainId = "wl_communication"
        )
    )

    private val DEFAULT_CARE_ROUTINES: List<CareRoutineItem> = listOf(
        CareRoutineItem(
            id = "care_body_water_stretch",
            title = "Water & 5-minute joint mobility",
            categoryId = CareRoutineCategory.BODY.id,
            gentleStep = "Drink a full glass of water and roll shoulders/hips gently.",
            linkedPlanTaskTitle = "Morning water & gentle mobility"
        ),
        CareRoutineItem(
            id = "care_mind_breath",
            title = "Two calm exhales & unclench jaw",
            categoryId = CareRoutineCategory.MIND.id,
            gentleStep = "Slow exhale longer than inhale; notice tension without judging.",
            linkedPlanTaskTitle = "2-minute nervous system reset"
        ),
        CareRoutineItem(
            id = "care_routine_shutdown",
            title = "Gentle evening wind-down checklist",
            categoryId = CareRoutineCategory.DAILY_ROUTINES.id,
            gentleStep = "Set clothes/keys ready and note one finished thing from today.",
            linkedPlanTaskTitle = "Evening wind-down cue"
        ),
        CareRoutineItem(
            id = "care_env_reset",
            title = "2-minute desk or room clear",
            categoryId = CareRoutineCategory.ENVIRONMENT.id,
            gentleStep = "Put away 3 stray items and open a curtain or window for fresh air.",
            linkedPlanTaskTitle = "2-minute space reset"
        )
    )

    // -----------------------------------------------------------------------
    // 1. Domain Bridge Methods
    // -----------------------------------------------------------------------

    fun readLegacyDomConfidencePct(state: AppState, domId: String): Int {
        val raw = when (domId) {
            DOMAIN_PSYCHOLOGY -> state.psychDomainConfidence
            DOMAIN_COMMUNICATION -> state.commDomainConfidence
            DOMAIN_ENGLISH -> state.englishDomainConfidence
            DOMAIN_FITNESS -> state.fitnessDomainConfidence
            DOMAIN_APPEARANCE -> state.appearanceDomainConfidence
            DOMAIN_CREATIVITY -> state.creativityDomainConfidence
            DOMAIN_SAFETY -> state.safetyDomainConfidence
            DOMAIN_IDENTITY -> state.identityDomainConfidence
            DOMAIN_MONEY -> state.moneyDomainConfidence
            DOMAIN_LEARNING -> state.learningDomainConfidence
            DOMAIN_CAREER -> state.careerDomainConfidence
            DOMAIN_RELATIONSHIPS -> state.relationshipsDomainConfidence
            else -> 0
        }
        return raw.coerceIn(0, 100)
    }

    fun updateLegacyDomConfidence(state: AppState, domId: String, confidencePct: Int): AppState {
        val clamped = confidencePct.coerceIn(0, 100)
        return when (domId) {
            DOMAIN_PSYCHOLOGY -> state.copy(psychDomainConfidence = clamped)
            DOMAIN_COMMUNICATION -> state.copy(commDomainConfidence = clamped)
            DOMAIN_ENGLISH -> state.copy(englishDomainConfidence = clamped)
            DOMAIN_FITNESS -> state.copy(fitnessDomainConfidence = clamped)
            DOMAIN_APPEARANCE -> state.copy(appearanceDomainConfidence = clamped)
            DOMAIN_CREATIVITY -> state.copy(creativityDomainConfidence = clamped)
            DOMAIN_SAFETY -> state.copy(safetyDomainConfidence = clamped)
            DOMAIN_IDENTITY -> state.copy(identityDomainConfidence = clamped)
            DOMAIN_MONEY -> state.copy(moneyDomainConfidence = clamped)
            DOMAIN_LEARNING -> state.copy(learningDomainConfidence = clamped)
            DOMAIN_CAREER -> state.copy(careerDomainConfidence = clamped)
            DOMAIN_RELATIONSHIPS -> state.copy(relationshipsDomainConfidence = clamped)
            else -> state
        }
    }

    fun reconcileAllDomains(state: AppState, nowMs: Long = System.currentTimeMillis()): List<DomainConfidenceBridgeEntry> {
        val portfolio = WholeLifeDomainEngine.computePortfolioSummary(state, nowMs)
        val readinessByWlId = portfolio.domains.associateBy { it.domain.id }
        val englishSelfConf = state.englishPracticeStudio?.selfBaselineConfidence.orEmpty()

        return WholeLifeDomainCatalog.DOMAINS.map { wl ->
            val legacyIds = WL_TO_LEGACY_DOM_MAP[wl.id].orEmpty()
            val confValues = legacyIds.map { readLegacyDomConfidencePct(state, it) }
            val avgConf = if (confValues.isEmpty()) 0 else confValues.sum() / confValues.size
            val extraNote = if (wl.id == "wl_communication" && englishSelfConf.isNotBlank()) {
                "Self-reported confidence (revisable; English baseline: $englishSelfConf)"
            } else {
                "Self-reported confidence (revisable, not a fixed trait)"
            }
            DomainConfidenceBridgeEntry(
                wlDomainId = wl.id,
                wlOrder = wl.order,
                wlTitle = wl.title,
                wlShortTitle = wl.shortTitle,
                pillarGroup = wl.pillarGroup,
                legacyDomIds = legacyIds,
                personalDevDomainIds = WL_TO_PD_DOM_MAP[wl.id].orEmpty(),
                legacyConfidencePct = avgConf,
                confidenceNote = extraNote,
                evidenceIndexPct = readinessByWlId[wl.id]?.evidenceIndexPct ?: 0,
                isSelfReportOnly = true
            )
        }
    }

    fun legacyDomIdsForWl(wlDomainId: String): List<String> = WL_TO_LEGACY_DOM_MAP[wlDomainId].orEmpty()

    // -----------------------------------------------------------------------
    // 2. Understand Sanctuary + AI Consent Boundary
    // -----------------------------------------------------------------------

    fun readUnderstandState(state: AppState): YouUnderstandPersistedState {
        return readJsonBlob(state.userSettings, KEY_UNDERSTAND) ?: YouUnderstandPersistedState()
    }

    fun buildUnderstandSummary(
        state: AppState,
        isUnlocked: Boolean,
        todayStr: String = DateTimeUtils.todayStr()
    ): YouUnderstandSummary {
        val persisted = readUnderstandState(state)
        val isJournalLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked
        val visibleJournalCount = if (isJournalLocked) null else state.jr.size

        // Descriptive observed pattern summaries — strict date windows & source counts; locked journal never read!
        val observations = mutableListOf<ObservedPatternSummary>()
        val fourteenDaysAgo = DateTimeUtils.addDays(todayStr, -14)
        val recentHabitLogs = state.ev.filter { it.d >= fourteenDaysAgo }
        if (recentHabitLogs.isNotEmpty()) {
            val obsId = "obs_habit_14d"
            val rev = persisted.observationReviews[obsId]
            observations += ObservedPatternSummary(
                id = obsId,
                title = "Routine check-in cadence",
                detail = "${recentHabitLogs.size} logged habit check-ins across ${recentHabitLogs.map { it.d }.distinct().size} day(s).",
                dateWindow = "Last 14 days",
                sourceCountsLabel = "${recentHabitLogs.size} check-in record(s)",
                uncertaintyNote = "Frequency only — does not measure effort, context, or mood.",
                reviewStatus = rev?.status ?: "pending",
                userCorrection = rev?.userCorrection.orEmpty()
            )
        }
        val completedBlocks = state.timeBlocks.orEmpty().filter { it.completed == true }
        if (completedBlocks.isNotEmpty()) {
            val obsId = "obs_blocks_focus"
            val rev = persisted.observationReviews[obsId]
            observations += ObservedPatternSummary(
                id = obsId,
                title = "Completed focus blocks",
                detail = "${completedBlocks.size} planned block(s) marked finished.",
                dateWindow = "Recorded schedule history",
                sourceCountsLabel = "${completedBlocks.size} time-block record(s)",
                uncertaintyNote = "Descriptive count only — incomplete blocks do not imply failure.",
                reviewStatus = rev?.status ?: "pending",
                userCorrection = rev?.userCorrection.orEmpty()
            )
        }
        if (!isJournalLocked && state.jr.isNotEmpty()) {
            val obsId = "obs_journal_mood_window"
            val rev = persisted.observationReviews[obsId]
            val recentEntries = state.jr.filter { it.d >= fourteenDaysAgo }
            if (recentEntries.isNotEmpty()) {
                observations += ObservedPatternSummary(
                    id = obsId,
                    title = "Recent reflection entries",
                    detail = "${recentEntries.size} unlocked journal note(s) logged over the past 14 days.",
                    dateWindow = "Last 14 days",
                    sourceCountsLabel = "${recentEntries.size} reflection record(s)",
                    uncertaintyNote = "Reflection remains private by default; entries stay on this device.",
                    reviewStatus = rev?.status ?: "pending",
                    userCorrection = rev?.userCorrection.orEmpty()
                )
            }
        }

        val activeHypotheses = persisted.hypotheses.filter { it.status != "dismissed" }
        val dismissedCount = persisted.hypotheses.count { it.status == "dismissed" }

        return YouUnderstandSummary(
            aiReflectionConsentGranted = persisted.aiReflectionConsentGranted,
            isJournalLocked = isJournalLocked,
            visibleJournalCount = visibleJournalCount,
            discoverCheckIn = persisted.discoverCheckIn,
            activeHypotheses = activeHypotheses,
            dismissedHypothesesCount = dismissedCount,
            observations = observations
        )
    }

    fun canProcessReflectionWithAi(state: AppState, isUnlocked: Boolean): Boolean {
        val isJournalLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked
        if (isJournalLocked) return false
        return readUnderstandState(state).aiReflectionConsentGranted
    }

    fun setAiReflectionConsent(state: AppState, granted: Boolean): AppState {
        val current = readUnderstandState(state)
        val next = current.copy(aiReflectionConsentGranted = granted)
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_UNDERSTAND, next))
    }

    fun addOrUpdateHypothesis(
        state: AppState,
        id: String? = null,
        title: String,
        note: String,
        domainId: String = "wl_emotional_wellbeing",
        status: String = "revisable",
        userCorrection: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return state
        val current = readUnderstandState(state)
        val targetId = id?.takeIf { it.isNotBlank() } ?: DateTimeUtils.nextUniqueId("hyp", nowMs)
        val updatedItem = UnderstandHypothesis(
            id = targetId,
            title = cleanTitle.take(120),
            note = note.trim().take(500),
            domainId = domainId,
            status = status,
            userCorrection = userCorrection.trim().take(500),
            updatedAtMs = nowMs
        )
        val exists = current.hypotheses.any { it.id == targetId }
        val nextList = if (exists) {
            current.hypotheses.map { if (it.id == targetId) updatedItem else it }
        } else {
            listOf(updatedItem) + current.hypotheses
        }
        val next = current.copy(hypotheses = nextList)
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_UNDERSTAND, next))
    }

    fun dismissHypothesis(state: AppState, hypothesisId: String, nowMs: Long = System.currentTimeMillis()): AppState {
        val current = readUnderstandState(state)
        val nextList = current.hypotheses.map {
            if (it.id == hypothesisId) it.copy(status = "dismissed", updatedAtMs = nowMs) else it
        }
        return state.copy(
            userSettings = writeJsonBlob(state.userSettings, KEY_UNDERSTAND, current.copy(hypotheses = nextList))
        )
    }

    /**
     * When user updates Discover check-in answers, mark unedited hypotheses as stale so the app
     * invites a fresh look without erasing or overwriting any manual user corrections.
     */
    fun submitDiscoverCheckIn(
        state: AppState,
        currentFocusArea: String,
        energyPattern: String,
        reflectionDepthPreference: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val current = readUnderstandState(state)
        val nextCheckIn = UnderstandDiscoverCheckIn(
            currentFocusArea = currentFocusArea.trim().take(120),
            energyPattern = energyPattern.ifBlank { "steady" },
            reflectionDepthPreference = reflectionDepthPreference.ifBlank { "practical" },
            answerRevision = current.discoverCheckIn.answerRevision + 1,
            updatedAtMs = nowMs
        )
        val refreshedHypotheses = current.hypotheses.map { h ->
            if (h.status != "dismissed" && h.userCorrection.isBlank()) {
                h.copy(status = "stale_revisit_suggested", updatedAtMs = nowMs)
            } else {
                h
            }
        }
        val next = current.copy(
            discoverCheckIn = nextCheckIn,
            hypotheses = refreshedHypotheses
        )
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_UNDERSTAND, next))
    }

    fun reviewObservation(
        state: AppState,
        observationId: String,
        status: String,
        userCorrection: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val current = readUnderstandState(state)
        val cleanStatus = if (status in setOf("pending", "confirmed", "dismissed", "corrected")) status else "pending"
        val rev = UnderstandObservationReview(
            observationId = observationId,
            status = cleanStatus,
            userCorrection = userCorrection.trim().take(400),
            updatedAtMs = nowMs
        )
        val next = current.copy(observationReviews = current.observationReviews + (observationId to rev))
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_UNDERSTAND, next))
    }

    // -----------------------------------------------------------------------
    // 3. Care Sanctuary & Compassionate Routines (Zero Punishment)
    // -----------------------------------------------------------------------

    fun readCareState(state: AppState): YouCarePersistedState {
        val stored = readJsonBlob<YouCarePersistedState>(state.userSettings, KEY_CARE)
        val routines = if (stored == null || stored.routines.isEmpty()) {
            DEFAULT_CARE_ROUTINES
        } else {
            stored.routines
        }
        return YouCarePersistedState(
            routines = routines,
            cumulativeCareMoments = max(0, stored?.cumulativeCareMoments ?: 0)
        )
    }

    fun buildCareSummary(state: AppState, todayStr: String = DateTimeUtils.todayStr()): YouCareSummary {
        val care = readCareState(state)
        val normalized = care.routines.map { item ->
            when {
                item.status == "paused" -> item
                item.lastCompletedDate == todayStr -> item.copy(status = "completed_today")
                item.lastSkippedDate == todayStr -> item.copy(status = "skipped_today")
                else -> item.copy(status = "active")
            }
        }
        val completedToday = normalized.count { it.status == "completed_today" }
        val pausedCount = normalized.count { it.status == "paused" }
        val skippedToday = normalized.count { it.status == "skipped_today" }
        val moments = max(care.cumulativeCareMoments, normalized.sumOf { it.completedMomentsTotal })
        val stage = when {
            moments >= 20 -> 4
            moments >= 10 -> 3
            moments >= 3 -> 2
            moments >= 1 -> 1
            else -> 0
        }
        val stageLabel = when (stage) {
            0 -> "Quiet soil — begin gently anytime"
            1 -> "First sprouts ($moments care moments)"
            2 -> "Warm sunlit corner ($moments care moments)"
            3 -> "Flourishing garden ($moments care moments)"
            else -> "Rooted garden ($moments care moments)"
        }
        val supportiveNotice = when {
            pausedCount > 0 && skippedToday == 0 ->
                "Paused routines wait calmly with zero penalty. Resume whenever capacity returns."
            skippedToday > 0 ->
                "Skipped gently for today — your garden never wilts or resets on skipped days."
            completedToday > 0 ->
                "Thank you for tending $completedToday gentle care step(s) today."
            else ->
                "Small care moments count equally in the garden or simple list view."
        }
        return YouCareSummary(
            routines = normalized,
            completedTodayCount = completedToday,
            pausedCount = pausedCount,
            skippedTodayCount = skippedToday,
            gardenGrowthStage = stage,
            gardenStageLabel = stageLabel,
            cumulativeCareMoments = moments,
            supportiveNotice = supportiveNotice
        )
    }

    fun completeCareRoutine(state: AppState, routineId: String, todayStr: String = DateTimeUtils.todayStr()): AppState {
        val current = readCareState(state)
        var incremented = false
        val updated = current.routines.map { r ->
            if (r.id == routineId) {
                val alreadyDoneToday = r.lastCompletedDate == todayStr
                if (!alreadyDoneToday) incremented = true
                r.copy(
                    status = "completed_today",
                    lastCompletedDate = todayStr,
                    lastSkippedDate = if (r.lastSkippedDate == todayStr) "" else r.lastSkippedDate,
                    completedMomentsTotal = if (alreadyDoneToday) r.completedMomentsTotal else r.completedMomentsTotal + 1
                )
            } else r
        }
        val next = YouCarePersistedState(
            routines = updated,
            cumulativeCareMoments = current.cumulativeCareMoments + if (incremented) 1 else 0
        )
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_CARE, next))
    }

    /**
     * Compassionate skip: NEVER subtracts coins, XP, or cumulativeCareMoments, and never adds
     * any negative multiplier.
     */
    fun skipCareRoutine(state: AppState, routineId: String, todayStr: String = DateTimeUtils.todayStr()): AppState {
        val current = readCareState(state)
        val updated = current.routines.map { r ->
            if (r.id == routineId) {
                r.copy(
                    status = "skipped_today",
                    lastSkippedDate = todayStr
                )
            } else r
        }
        val next = current.copy(routines = updated)
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_CARE, next))
    }

    fun pauseOrResumeCareRoutine(state: AppState, routineId: String, paused: Boolean): AppState {
        val current = readCareState(state)
        val updated = current.routines.map { r ->
            if (r.id == routineId) {
                r.copy(status = if (paused) "paused" else "active")
            } else r
        }
        val next = current.copy(routines = updated)
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_CARE, next))
    }

    fun addCustomCareRoutine(
        state: AppState,
        title: String,
        category: CareRoutineCategory,
        gentleStep: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return state
        val current = readCareState(state)
        val newItem = CareRoutineItem(
            id = DateTimeUtils.nextUniqueId("care_custom", nowMs),
            title = cleanTitle.take(90),
            categoryId = category.id,
            gentleStep = gentleStep.trim().ifBlank { "Gentle step at your own pace." }.take(200),
            isCustom = true,
            status = "active",
            linkedPlanTaskTitle = cleanTitle.take(90)
        )
        val next = current.copy(routines = current.routines + newItem)
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_CARE, next))
    }

    // -----------------------------------------------------------------------
    // 4. Connect Coaching
    // -----------------------------------------------------------------------

    fun buildConnectSummary(state: AppState): YouConnectSummary {
        val commScenarios = PersonalDevelopmentScenariosCatalog.SCENARIOS.filter {
            it.domainId == "dom_comm" || it.domainId == "dom_social"
        }
        val scenarioProgress = state.learningEcosystem?.scenarioProgressById.orEmpty()
        val completedComm = commScenarios.count { spec ->
            scenarioProgress[spec.id]?.completed == true
        }
        val practicedRaw = readJsonBlob<List<String>>(state.userSettings, KEY_CONNECT_PRACTICED).orEmpty()
        return YouConnectSummary(
            skills = CONNECT_SKILLS,
            completedCommScenarios = completedComm,
            totalCommScenarios = commScenarios.size,
            activeContactsCount = state.relationshipContacts.size,
            practicedIds = practicedRaw
        )
    }

    fun recordConnectSkillPractice(state: AppState, skillId: String): AppState {
        val clean = skillId.trim()
        if (clean.isEmpty()) return state
        val existing = readJsonBlob<List<String>>(state.userSettings, KEY_CONNECT_PRACTICED).orEmpty()
        val next = (existing + clean).distinct()
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_CONNECT_PRACTICED, next))
    }

    // -----------------------------------------------------------------------
    // 5. Growth Evidence (Zero Single Score — Multi-Dimensional & Non-Destructive)
    // -----------------------------------------------------------------------

    fun readEvidenceState(state: AppState): YouEvidencePersistedState {
        return readJsonBlob(state.userSettings, KEY_EVIDENCE) ?: YouEvidencePersistedState()
    }

    fun buildGrowthEvidenceSummary(
        state: AppState,
        isUnlocked: Boolean,
        todayStr: String = DateTimeUtils.todayStr(),
        developmentModuleIds: Set<String> = emptySet()
    ): YouGrowthEvidenceSummary {
        val persisted = readEvidenceState(state)
        val dismissed = persisted.dismissedEvidenceIds.toSet()
        val corrections = persisted.userCorrectionsById
        val isJournalLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked

        val items = mutableListOf<GrowthEvidenceEntry>()

        // Type 1: Self-reported growth (never conflated with demonstrated ability)
        reconcileAllDomains(state).filter { it.legacyConfidencePct > 0 }.forEach { domBridge ->
            val id = "ev_self_${domBridge.wlDomainId}"
            if (id !in dismissed) {
                items += GrowthEvidenceEntry(
                    id = id,
                    type = GrowthEvidenceType.SELF_REPORTED_GROWTH,
                    title = "${domBridge.wlShortTitle} confidence: ${domBridge.legacyConfidencePct}% (self-reported)",
                    domainId = domBridge.wlDomainId,
                    sourceRecordType = "self_report",
                    sourceRecordId = domBridge.wlDomainId,
                    sourceDisplayLabel = "Self-report slider (${domBridge.wlTitle})",
                    dateStr = todayStr,
                    userCorrection = corrections[id].orEmpty(),
                    isSourceMissing = false
                )
            }
        }

        // Type 2: Observed pattern (strictly unlocked / date-bounded)
        buildUnderstandSummary(state, isUnlocked, todayStr).observations
            .filter { it.reviewStatus != "dismissed" }
            .forEach { obs ->
                val id = "ev_obs_${obs.id}"
                if (id !in dismissed) {
                    items += GrowthEvidenceEntry(
                        id = id,
                        type = GrowthEvidenceType.OBSERVED_PATTERN,
                        title = obs.title,
                        domainId = "wl_habits_systems",
                        sourceRecordType = "observation",
                        sourceRecordId = obs.id,
                        sourceDisplayLabel = "${obs.dateWindow} · ${obs.sourceCountsLabel}",
                        dateStr = todayStr,
                        userCorrection = corrections[id].orEmpty().ifBlank { obs.userCorrection },
                        isSourceMissing = false
                    )
                }
            }

        // Type 3: Practiced ability (workouts, practical whole-life action logs, learning scenarios)
        state.workoutSessions.take(8).forEach { ws ->
            val id = "ev_prac_ws_${ws.id}"
            if (id !in dismissed) {
                items += GrowthEvidenceEntry(
                    id = id,
                    type = GrowthEvidenceType.PRACTICED_ABILITY,
                    title = "Workout: ${ws.routineName} (${ws.durationMinutes}m)",
                    domainId = "wl_physical_vitality",
                    sourceRecordType = "workout",
                    sourceRecordId = ws.id,
                    sourceDisplayLabel = "${ws.date} · ${ws.totalVolumeReps} reps",
                    dateStr = ws.date,
                    userCorrection = corrections[id].orEmpty(),
                    isSourceMissing = false
                )
            }
        }
        state.wholeLifeProgress?.practicalActionLogs.orEmpty().takeLast(8).forEach { log ->
            val id = "ev_prac_wl_${log.id}"
            if (id !in dismissed) {
                items += GrowthEvidenceEntry(
                    id = id,
                    type = GrowthEvidenceType.PRACTICED_ABILITY,
                    title = log.note.ifBlank { "Practical rep in ${log.domainId}" },
                    domainId = log.domainId.ifBlank { "wl_habits_systems" },
                    sourceRecordType = "whole_life_log",
                    sourceRecordId = log.id,
                    sourceDisplayLabel = log.dateStr.ifBlank { todayStr },
                    dateStr = log.dateStr,
                    userCorrection = corrections[id].orEmpty(),
                    isSourceMissing = false
                )
            }
        }

        // Type 4: Demonstrated capability (completed domain exercises & completed goals)
        state.wholeLifeProgress?.completedExerciseIds.orEmpty().forEach { exId ->
            val spec = WholeLifeDomainCatalog.DOMAINS.firstOrNull { it.exercise.id == exId }
            val id = "ev_demo_ex_$exId"
            if (id !in dismissed) {
                items += GrowthEvidenceEntry(
                    id = id,
                    type = GrowthEvidenceType.DEMONSTRATED_CAPABILITY,
                    title = spec?.let { "Passed scenario check: ${it.title}" } ?: "Completed check ($exId)",
                    domainId = spec?.id ?: "wl_knowledge_stem",
                    sourceRecordType = "exercise",
                    sourceRecordId = exId,
                    sourceDisplayLabel = spec?.shortTitle ?: "Domain Check",
                    dateStr = todayStr,
                    userCorrection = corrections[id].orEmpty(),
                    isSourceMissing = spec == null
                )
            }
        }
        state.roadmapGoals.filter { it.status == "completed" }.forEach { goal ->
            val id = "ev_demo_goal_${goal.id}"
            if (id !in dismissed) {
                items += GrowthEvidenceEntry(
                    id = id,
                    type = GrowthEvidenceType.DEMONSTRATED_CAPABILITY,
                    title = "Completed goal: ${goal.title}",
                    domainId = goal.domainId ?: "wl_habits_systems",
                    sourceRecordType = "goal",
                    sourceRecordId = goal.id,
                    sourceDisplayLabel = "Roadmap goal completed",
                    dateStr = todayStr,
                    userCorrection = corrections[id].orEmpty(),
                    isSourceMissing = false
                )
            }
        }

        // Explicitly tracked source refs — gracefully handle deleted or archived linked source records!
        persisted.trackedSourceRefs.forEach { ref ->
            if (ref.evidenceId in dismissed) return@forEach
            val type = GrowthEvidenceType.entries.firstOrNull { it.id == ref.evidenceTypeId }
                ?: GrowthEvidenceType.PRACTICED_ABILITY
            val exists = when (ref.sourceType) {
                "task" -> state.connectedTasks.orEmpty().any { it.id == ref.sourceId } ||
                    state.timeBlocks.orEmpty().any { it.id == ref.sourceId }
                "workout" -> state.workoutSessions.any { it.id == ref.sourceId }
                "journal" -> if (isJournalLocked) true else state.jr.any { it.id == ref.sourceId }
                "goal" -> state.roadmapGoals.any { it.id == ref.sourceId && it.status != "archived" } ||
                    state.connectedGoals.orEmpty().any { it.id == ref.sourceId && it.status != "archived" }
                "development_module" -> ref.sourceId in developmentModuleIds
                else -> false
            }
            val sourceLabel = when {
                ref.sourceType == "journal" && isJournalLocked -> "Private journal source (locked)"
                ref.sourceType == "development_module" && exists -> "Development module record linked"
                exists -> "${ref.sourceType.replaceFirstChar { it.uppercase() }} record linked"
                else -> "Source record unavailable (deleted or archived)"
            }
            items += GrowthEvidenceEntry(
                id = ref.evidenceId,
                type = type,
                title = ref.title,
                domainId = ref.domainId,
                sourceRecordType = ref.sourceType,
                sourceRecordId = ref.sourceId,
                sourceDisplayLabel = sourceLabel,
                dateStr = ref.dateStr,
                userCorrection = corrections[ref.evidenceId].orEmpty(),
                isSourceMissing = !exists && !(ref.sourceType == "journal" && isJournalLocked)
            )
        }

        val grouped = GrowthEvidenceType.entries.associateWith { t ->
            items.filter { it.type == t }
        }
        return YouGrowthEvidenceSummary(
            entriesByType = grouped,
            totalVisibleCount = items.size,
            dismissedCount = dismissed.size
        )
    }

    fun registerEvidenceSourceRef(state: AppState, ref: GrowthEvidenceSourceRef): AppState {
        if (ref.evidenceId.isBlank() || ref.title.isBlank()) return state
        val current = readEvidenceState(state)
        val filtered = current.trackedSourceRefs.filterNot { it.evidenceId == ref.evidenceId }
        val next = current.copy(trackedSourceRefs = filtered + ref)
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_EVIDENCE, next))
    }

    /**
     * Dismisses only the Growth Evidence reference without modifying or deleting the underlying
     * journal entry, workout session, roadmap goal, or task record.
     */
    fun dismissEvidenceReference(state: AppState, evidenceId: String): AppState {
        val clean = evidenceId.trim()
        if (clean.isEmpty()) return state
        val current = readEvidenceState(state)
        val next = current.copy(dismissedEvidenceIds = (current.dismissedEvidenceIds + clean).distinct())
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_EVIDENCE, next))
    }

    fun restoreDismissedEvidence(state: AppState): AppState {
        val current = readEvidenceState(state)
        val next = current.copy(dismissedEvidenceIds = emptyList())
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_EVIDENCE, next))
    }

    fun correctEvidenceNote(state: AppState, evidenceId: String, correction: String): AppState {
        val cleanId = evidenceId.trim()
        if (cleanId.isEmpty()) return state
        val current = readEvidenceState(state)
        val next = current.copy(
            userCorrectionsById = current.userCorrectionsById + (cleanId to correction.trim().take(300))
        )
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_EVIDENCE, next))
    }

    // -----------------------------------------------------------------------
    // 6. Single Canonical Workout Timer Recovery (Monotonic & Pause-Safe)
    // -----------------------------------------------------------------------

    fun readActiveWorkoutTimer(state: AppState): CanonicalWorkoutTimerSnapshot? {
        return readJsonBlob<CanonicalWorkoutTimerSnapshot>(state.userSettings, KEY_WORKOUT_TIMER)
    }

    fun startOrResumeWorkoutTimer(
        state: AppState,
        routineName: String,
        routineId: String? = null,
        prepDefaultSeconds: Int = state.workoutTimerConfig?.preparationSeconds ?: 15,
        restDefaultSeconds: Int = state.workoutTimerConfig?.restSeconds ?: 45,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val existing = readActiveWorkoutTimer(state)
        val prep = prepDefaultSeconds.coerceIn(5, 60)
        val rest = restDefaultSeconds.coerceIn(10, 180)
        val nextSnapshot = if (existing == null || existing.phase == "complete") {
            CanonicalWorkoutTimerSnapshot(
                sessionId = DateTimeUtils.nextUniqueId("wt", nowMs),
                routineName = routineName.ifBlank { "Calisthenics Strength Session" },
                routineId = routineId,
                phase = "prep",
                phaseDurationSeconds = prep,
                remainingSecondsAtAnchor = prep,
                accumulatedWorkSeconds = 0,
                isRunning = true,
                runningSinceEpochMs = nowMs,
                prepDefaultSeconds = prep,
                restDefaultSeconds = rest,
                updatedAtMs = nowMs
            )
        } else if (existing.isRunning) {
            existing
        } else {
            existing.copy(
                routineName = routineName.ifBlank { existing.routineName },
                isRunning = true,
                runningSinceEpochMs = nowMs,
                updatedAtMs = nowMs
            )
        }
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_WORKOUT_TIMER, nextSnapshot))
    }

    fun pauseWorkoutTimer(
        state: AppState,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val existing = readActiveWorkoutTimer(state) ?: return state
        if (!existing.isRunning) return state
        val frozenElapsed = existing.computeElapsedWorkSeconds(nowMs)
        val frozenRemaining = existing.computeRemainingSeconds(nowMs)
        val nextSnapshot = existing.copy(
            accumulatedWorkSeconds = frozenElapsed,
            remainingSecondsAtAnchor = frozenRemaining,
            isRunning = false,
            runningSinceEpochMs = null,
            updatedAtMs = nowMs
        )
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_WORKOUT_TIMER, nextSnapshot))
    }

    fun switchWorkoutTimerPhase(
        state: AppState,
        nextPhase: String,
        nextPhaseDurationSeconds: Int,
        keepRunning: Boolean? = null,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val existing = readActiveWorkoutTimer(state) ?: CanonicalWorkoutTimerSnapshot(
            sessionId = DateTimeUtils.nextUniqueId("wt", nowMs),
            prepDefaultSeconds = state.workoutTimerConfig?.preparationSeconds ?: 15,
            restDefaultSeconds = state.workoutTimerConfig?.restSeconds ?: 45
        )
        val frozenElapsed = existing.computeElapsedWorkSeconds(nowMs)
        val runState = keepRunning ?: existing.isRunning
        val cleanPhase = if (nextPhase in setOf("prep", "work", "rest", "complete")) nextPhase else "work"
        val cleanDur = nextPhaseDurationSeconds.coerceIn(1, 3600)
        val nextSnapshot = existing.copy(
            phase = cleanPhase,
            phaseDurationSeconds = cleanDur,
            remainingSecondsAtAnchor = cleanDur,
            accumulatedWorkSeconds = frozenElapsed,
            isRunning = runState && cleanPhase != "complete",
            runningSinceEpochMs = if (runState && cleanPhase != "complete") nowMs else null,
            updatedAtMs = nowMs
        )
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_WORKOUT_TIMER, nextSnapshot))
    }

    fun adjustWorkoutTimerRemaining(
        state: AppState,
        deltaSeconds: Int,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val existing = readActiveWorkoutTimer(state) ?: return state
        val frozenElapsed = existing.computeElapsedWorkSeconds(nowMs)
        val currentRemaining = existing.computeRemainingSeconds(nowMs)
        val adjusted = (currentRemaining + deltaSeconds).coerceIn(3, 3600)
        val nextSnapshot = existing.copy(
            remainingSecondsAtAnchor = adjusted,
            accumulatedWorkSeconds = frozenElapsed,
            runningSinceEpochMs = if (existing.isRunning) nowMs else null,
            updatedAtMs = nowMs
        )
        return state.copy(userSettings = writeJsonBlob(state.userSettings, KEY_WORKOUT_TIMER, nextSnapshot))
    }

    fun clearActiveWorkoutTimer(state: AppState): AppState {
        if (state.userSettings?.containsKey(KEY_WORKOUT_TIMER) != true) return state
        val cleaned = buildJsonObject {
            state.userSettings.forEach { (k, v) ->
                if (k != KEY_WORKOUT_TIMER) put(k, v)
            }
        }
        return state.copy(userSettings = cleaned)
    }

    // -----------------------------------------------------------------------
    // Internal Safe JSON Helpers (Never fail/crash on partial or legacy prefs)
    // -----------------------------------------------------------------------

    private inline fun <reified T> readJsonBlob(userSettings: JsonObject?, key: String): T? {
        val rawEl: JsonElement = userSettings?.get(key) ?: return null
        val jsonText = when {
            rawEl is JsonPrimitive && rawEl.isString -> rawEl.contentOrNull
            rawEl is JsonObject -> rawEl.toString()
            else -> rawEl.toString()
        } ?: return null
        return runCatching { SanctuaryJson.decodeFromString<T>(jsonText) }.getOrNull()
    }

    private inline fun <reified T> writeJsonBlob(
        userSettings: JsonObject?,
        key: String,
        value: T
    ): JsonObject {
        val encoded = runCatching { SanctuaryJson.encodeToString(value) }.getOrNull() ?: return (userSettings ?: buildJsonObject {})
        return buildJsonObject {
            userSettings?.forEach { (k, v) ->
                if (k != key) put(k, v)
            }
            put(key, JsonPrimitive(encoded))
        }
    }
}
