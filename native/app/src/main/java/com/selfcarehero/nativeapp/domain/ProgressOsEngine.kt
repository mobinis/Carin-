package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import java.time.Instant

// ============ PROGRESS OS: 6 PROGRESS TYPES ============

// 1. Activity Progress: What you did
@Serializable
data class ActivityEvent(
    val id: String = "",
    val occurredAt: Long = Instant.now().toEpochMilli(),
    val eventType: String = "general", // 'lesson_completed' | 'practice_done' | 'task_completed' | 'journal_entry' | 'milestone' | 'goal_progress' | 'general'
    val title: String = "",
    val description: String = "",
    val domain: String = DOMAIN_LEARNING,
    val relatedConceptId: String? = null,
    val relatedGoalId: String? = null,
    val relatedProjectId: String? = null,
    val relatedLessonId: String? = null,
    val artifactUri: String? = null, // URI to recording, file, note, etc.
    val durationMinutes: Int? = null,
    val tags: List<String> = emptyList()
)

// 2. Completion Progress: What you finished
@Serializable
data class CompletionRecord(
    val id: String = "",
    val completedAt: Long = Instant.now().toEpochMilli(),
    val title: String = "",
    val description: String = "",
    val domain: String = DOMAIN_LEARNING,
    val relatedConceptId: String? = null,
    val relatedGoalId: String? = null,
    val relatedProjectId: String? = null,
    val evidenceActivityId: String? = null, // Linked activity event
    val tags: List<String> = emptyList()
)

// 3. Knowledge Progress: What you understand and remember
@Serializable
data class KnowledgeRecord(
    val conceptId: String = "",
    val masteryLevel: Int = 0, // 0-6 mastery scale (passive lesson completion caps at 2; >=4 requires demonstrated evidence)
    val learnedAt: Long = Instant.now().toEpochMilli(),
    val recallSuccessCount: Int = 0,
    val recallFailCount: Int = 0,
    val lastReviewed: Long = 0L,
    val nextReviewDue: Long = 0L,
    val reviewStrategy: String = "spaced_repetition", // 'spaced_repetition' | 'active_recall' | 'elaboration' | 'teach_back'
    val notes: String = ""
)

// 4. Skill Progress: What you can perform
@Serializable
data class SkillRecord(
    val skillId: String = "",
    val skillName: String = "",
    val competenceLevel: Int = 0, // 0=Not started, 1=Discovered, 2=Understood, 3=Practised, 4=Applied, 5=Demonstrated, 6=Maintained
    val lastPracticed: Long = 0L,
    val practiceCount: Int = 0,
    val demonstrationCount: Int = 0,
    val lastDemonstrated: Long = 0L,
    val evidenceActivityIds: List<String> = emptyList(),
    val assessmentDate: Long = 0L,
    val assessmentResult: String = "" // Description of assessment
)

// 5. Outcomes Progress: What changed in your life
@Serializable
data class OutcomeRecord(
    val id: String = "",
    val recordedAt: Long = Instant.now().toEpochMilli(),
    val title: String = "",
    val description: String = "",
    val domain: String = DOMAIN_LEARNING,
    val relatedGoalId: String? = null,
    val relatedProjectId: String? = null,
    val beforeState: String = "",
    val afterState: String = "",
    val evidence: String = "", // Description or URI
    val measuredOn: String = "", // e.g., "energy", "confidence", "productivity", "mood"
    val ratingBefore: Int = 0,
    val ratingAfter: Int = 0,
    val tags: List<String> = emptyList()
)

// 6. Consistency Progress: How regularly you engage (non-punitive)
@Serializable
data class ConsistencyRecord(
    val skillOrConceptId: String = "",
    val consistencyType: String = "daily", // 'daily' | 'weekly' | 'monthly'
    val daysEngaged: Int = 0,
    val totalDaysTracked: Int = 0,
    val streakDays: Int = 0,
    val longestStreak: Int = 0,
    val firstEngaged: Long = 0L,
    val lastEngaged: Long = 0L,
    val engagementRate: Double = 0.0, // percentage
    val lastMissingDay: Long = 0L
)

/**
 * Four distinct progress lenses required by the Learn Studio spec (CAIRN-REQ-0013 / Principle #5).
 * Completing a lesson advances [exposureCount] only — NEVER [demonstratedCount].
 */
data class FourLensProgressSummary(
    val exposureCount: Int,
    val understandingCount: Int,
    val practiceCount: Int,
    val demonstratedCount: Int,
    val hasCandidateEvidence: Boolean,
    val evidenceStatusLabel: String,
    val honestyNote: String
)

// ============ PROGRESS OS ENGINE ============

object ProgressOsEngine {

    /**
     * Maximum mastery level allowed from passive lesson completion alone.
     * Higher levels (3..6) require active practice or demonstrated competence evidence.
     */
    const val MAX_PASSIVE_MASTERY_LEVEL = 2

    fun recordActivity(event: ActivityEvent): String {
        return event.id.ifBlank { java.util.UUID.randomUUID().toString() }
    }

    /**
     * Idempotently appends an activity event to an immutable history list (double-submit safe).
     */
    fun appendActivityIdempotent(
        history: List<ActivityEvent>,
        event: ActivityEvent
    ): List<ActivityEvent> {
        val safeId = recordActivity(event)
        val normalized = if (event.id.isBlank()) event.copy(id = safeId) else event
        if (history.any { it.id == normalized.id }) return history
        return history + normalized
    }

    fun recordCompletion(record: CompletionRecord): String {
        return record.id.ifBlank { java.util.UUID.randomUUID().toString() }
    }

    /**
     * Idempotently appends a completion record without overwriting prior attempts or completions.
     */
    fun appendCompletionIdempotent(
        history: List<CompletionRecord>,
        record: CompletionRecord
    ): List<CompletionRecord> {
        val safeId = recordCompletion(record)
        val normalized = if (record.id.isBlank()) record.copy(id = safeId) else record
        if (history.any { it.id == normalized.id }) return history
        return history + normalized
    }

    /**
     * Updates knowledge progress while:
     * 1. Preserving the original [KnowledgeRecord.learnedAt] timestamp across reviews.
     * 2. Preserving and accumulating recall counts when [existing] is supplied.
     * 3. Capping passive lesson-completion updates at [MAX_PASSIVE_MASTERY_LEVEL] so lesson completion != mastery.
     */
    fun updateKnowledgeProgress(
        conceptId: String,
        masteryLevel: Int,
        notes: String = "",
        nowMs: Long = Instant.now().toEpochMilli(),
        existing: KnowledgeRecord? = null,
        hasDemonstratedEvidence: Boolean = false,
        recallSucceeded: Boolean? = null
    ): KnowledgeRecord {
        val requested = masteryLevel.coerceIn(0, 6)
        val level = if (!hasDemonstratedEvidence && requested > MAX_PASSIVE_MASTERY_LEVEL) {
            MAX_PASSIVE_MASTERY_LEVEL
        } else {
            requested
        }
        val nextReviewDue = when (level) {
            in 0..1 -> nowMs + 24 * 60 * 60 * 1000L // review tomorrow
            in 2..3 -> nowMs + 3 * 24 * 60 * 60 * 1000L // review in 3 days
            in 4..5 -> nowMs + 7 * 24 * 60 * 60 * 1000L // review in 7 days
            else -> nowMs + 30 * 24 * 60 * 60 * 1000L // review in 30 days
        }
        val baseLearnedAt = existing?.learnedAt?.takeIf { it > 0L } ?: nowMs
        val prevOk = existing?.recallSuccessCount ?: 0
        val prevFail = existing?.recallFailCount ?: 0
        return KnowledgeRecord(
            conceptId = conceptId,
            masteryLevel = level,
            learnedAt = baseLearnedAt,
            recallSuccessCount = if (recallSucceeded == true) prevOk + 1 else prevOk,
            recallFailCount = if (recallSucceeded == false) prevFail + 1 else prevFail,
            lastReviewed = nowMs,
            nextReviewDue = nextReviewDue,
            reviewStrategy = existing?.reviewStrategy ?: "spaced_repetition",
            notes = notes.ifBlank { existing?.notes.orEmpty() }
        )
    }

    /**
     * Updates skill competence level. Without demonstrations, competence caps at 3 (Practised).
     */
    fun updateSkillRecord(
        skillId: String,
        skillName: String,
        competenceLevel: Int,
        practiceCount: Int = 0,
        demonstrationCount: Int = 0,
        nowMs: Long = Instant.now().toEpochMilli()
    ): SkillRecord {
        val safePractice = practiceCount.coerceAtLeast(0)
        val safeDemo = demonstrationCount.coerceAtLeast(0)
        val requested = competenceLevel.coerceIn(0, 6)
        val cappedLevel = if (safeDemo == 0 && requested > 3) 3 else requested
        return SkillRecord(
            skillId = skillId,
            skillName = skillName,
            competenceLevel = cappedLevel,
            lastPracticed = nowMs,
            practiceCount = safePractice,
            demonstrationCount = safeDemo,
            lastDemonstrated = if (safeDemo > 0) nowMs else 0L
        )
    }

    fun recordOutcome(
        title: String,
        description: String,
        domain: String,
        relatedGoalId: String? = null,
        relatedProjectId: String? = null,
        beforeState: String = "",
        afterState: String = "",
        measuredOn: String = "general",
        ratingBefore: Int = 0,
        ratingAfter: Int = 0
    ): OutcomeRecord {
        return OutcomeRecord(
            id = java.util.UUID.randomUUID().toString(),
            title = title,
            description = description,
            domain = domain,
            relatedGoalId = relatedGoalId,
            relatedProjectId = relatedProjectId,
            beforeState = beforeState,
            afterState = afterState,
            measuredOn = measuredOn,
            ratingBefore = ratingBefore,
            ratingAfter = ratingAfter
        )
    }

    /**
     * Updates consistency tracking cleanly WITHOUT equating [streakDays] to [longestStreak].
     */
    fun updateConsistencyRecord(
        skillOrConceptId: String,
        consistencyType: String,
        lastEngaged: Long = Instant.now().toEpochMilli(),
        totalDaysTracked: Int = 1,
        daysEngaged: Int = 1,
        longestStreak: Int = 1,
        lastMissingDay: Long = 0L,
        currentStreakDays: Int? = null
    ): ConsistencyRecord {
        val safeTracked = totalDaysTracked.coerceAtLeast(0)
        val engagedDays = daysEngaged.coerceIn(0, safeTracked)
        val safeLongest = longestStreak.coerceAtLeast(0)
        val safeCurrent = (currentStreakDays ?: minOf(engagedDays, safeLongest)).coerceIn(0, safeLongest)
        val engagementRatio = if (safeTracked > 0) engagedDays.toDouble() / safeTracked else 0.0
        return ConsistencyRecord(
            skillOrConceptId = skillOrConceptId,
            consistencyType = consistencyType,
            daysEngaged = engagedDays,
            totalDaysTracked = safeTracked,
            streakDays = safeCurrent,
            longestStreak = safeLongest,
            firstEngaged = if (safeTracked > 0) lastEngaged - safeTracked * 24 * 60 * 60 * 1000L else lastEngaged,
            lastEngaged = lastEngaged,
            engagementRate = engagementRatio * 100.0,
            lastMissingDay = lastMissingDay
        )
    }

    /**
     * Builds the four distinct Learn Studio progress lenses over real canonical counts.
     * Lesson completion alone NEVER implies demonstrated mastery.
     */
    fun computeFourLensSummary(
        exposureCount: Int,
        understandingCount: Int,
        practiceCount: Int,
        demonstratedCount: Int
    ): FourLensProgressSummary {
        val safeExp = exposureCount.coerceAtLeast(0)
        val safeUnd = understandingCount.coerceAtLeast(0)
        val safePra = practiceCount.coerceAtLeast(0)
        val safeDem = demonstratedCount.coerceAtLeast(0)
        val hasCandidate = safeDem > 0
        return FourLensProgressSummary(
            exposureCount = safeExp,
            understandingCount = safeUnd,
            practiceCount = safePra,
            demonstratedCount = safeDem,
            hasCandidateEvidence = hasCandidate,
            evidenceStatusLabel = if (hasCandidate) "Candidate evidence" else "Building",
            honestyNote = if (hasCandidate) {
                "Challenge and applied results are candidate evidence only, not definitive mastery; lesson completion alone never counts as mastery."
            } else {
                "Completing lessons builds exposure and understanding — mastery requires reviewed practice and demonstrated evidence."
            }
        )
    }

    /**
     * Non-punitive summary copy aligned with Cairn Principle #5 (no shame/streak pressure).
     */
    fun getProgressSummary(
        activityCount: Int,
        completionCount: Int,
        conceptsTracked: Int,
        skillsTracked: Int,
        outcomesRecorded: Int,
        consistencyDays: Int
    ): String {
        return """
            Activity logged: $activityCount
            Lessons & steps finished: $completionCount
            Understanding & recall items: $conceptsTracked
            Skills practiced: $skillsTracked
            Outcomes noticed: $outcomesRecorded
            Days practiced recently: $consistencyDays (pace matters more than unbroken chains)
            """.trimIndent()
    }
}
