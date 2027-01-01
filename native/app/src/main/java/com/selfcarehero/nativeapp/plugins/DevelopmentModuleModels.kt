package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable

/**
 * PDM-T1 (campaign amendment, completion): I-spec §2 `developmentModule`
 * block sub-structures. Declarative data only; contract enforcement lives in
 * [DevelopmentModuleContract]. The 14/WL/PD/legacy catalogs are untouched.
 *
 * Parameter order note: required (no-default) parameters precede defaulted
 * ones because kotlinx.serialization requires the primary constructor order.
 */
/**
 * Module-owned layout keys persisted in the module's namespaced runtime-state
 * variables (D-PDM-4). Shared by the Develop controller and read-only views
 * such as the opt-in search index so the key names cannot drift.
 */
object DevelopmentModuleLayout {
    const val KIND = "development_module"
    const val KEY_PINNED = "module_pinned"
    const val KEY_HIDDEN = "module_hidden"
    const val KEY_ARCHIVED = "module_archived"
    const val KEY_ORDER = "module_order"
    const val DEEP_LINK_PREFIX = "plugin://"
}

@Serializable
data class DevelopmentModuleSpec(
    /** Human-facing module name (required). */
    val name: String,
    /** Host icon set id (required). */
    val iconName: String,
    /** Host palette key (required). */
    val accentCategory: String,
    /** Must reference a declared screen id (required). */
    val landingScreenId: String,
    /** Optional module description. */
    val description: String = "",
    /** Optional subtitle. */
    val subtitle: String? = null,
    /** active | hidden | pinned | paused | archived (default active). */
    val visibility: String = "active",
    /** Off by default; grant only via the cairn.read.development_modules scope (PDM-T4). */
    val aiAccess: Boolean = false,
    /** Opt-in search indexing flag. */
    val searchIndexed: Boolean = false,
    /** I-spec §2 Structure: subdomains (cap 12). */
    val subdomains: List<DevelopmentModuleSubdomain> = emptyList(),
    /** I-spec §2 Structure: skills (cap 48). */
    val skills: List<DevelopmentModuleSkill> = emptyList(),
    /** I-spec §2 Structure: milestones (cap 24). */
    val milestones: List<DevelopmentModuleMilestone> = emptyList(),
    /** Prerequisite targets: a skill id or a milestone id. */
    val prerequisites: List<DevelopmentModulePrerequisite> = emptyList(),
    /** I-spec §2 Activities: lessons (cap 64). */
    val lessons: List<DevelopmentModuleLesson> = emptyList(),
    /** I-spec §2 Activities: exercises (cap 64). */
    val exercises: List<DevelopmentModuleExercise> = emptyList(),
    /** I-spec §2 Activities: branching scenarios (cap 24). */
    val scenarios: List<DevelopmentModuleScenario> = emptyList(),
    /** I-spec §2 Activities: self-assessments (cap 12). */
    val assessments: List<DevelopmentModuleAssessment> = emptyList(),
    /** I-spec §2 Activities: practice cadence templates. */
    val routines: List<DevelopmentModuleRoutine> = emptyList()
)

/** I-spec §2 Activities: a lesson with plain-text body (host block composition lands later). */
@Serializable
data class DevelopmentModuleLesson(
    val id: String,
    val title: String,
    val body: String = "",
    val durationMinutes: Int = 0,
    /** read | practice | reflect — completion rule hint. */
    val completionRule: String = "read",
    /** Optional skill this lesson builds (references [DevelopmentModuleSkill.id]). */
    val skillId: String? = null
)

/** One selectable option for choice exercises and scenario turns. */
@Serializable
data class DevelopmentModuleActivityOption(
    val id: String,
    val text: String,
    /** Answer key for graded choice exercises (host-side only; never rendered as "correct" before submit). */
    val correct: Boolean = false,
    /** Scenario quality label, e.g. "strong" | "okay" | "try_again". */
    val qualityLabel: String = ""
)

/**
 * I-spec §2 Activities: an exercise. [kind] ∈ choice | open_reflection |
 * numeric_entry | checklist. Reflections are never scored (PD precedent).
 */
@Serializable
data class DevelopmentModuleExercise(
    val id: String,
    val title: String,
    val kind: String,
    val prompt: String = "",
    val options: List<DevelopmentModuleActivityOption> = emptyList(),
    /** Answer for numeric_entry exercises. */
    val numericAnswer: Double? = null,
    /** Acceptable tolerance for numeric answers. */
    val numericTolerance: Double = 0.0,
    /** Items for checklist exercises. */
    val checklistItems: List<String> = emptyList(),
    /** Shown after the learner checks an answer. */
    val explanation: String = "",
    /** Optional skill this exercise assesses. */
    val skillId: String? = null
)

/** One scenario turn: prompt + learner options carrying quality labels. */
@Serializable
data class DevelopmentModuleScenarioTurn(
    val id: String,
    val prompt: String,
    val options: List<DevelopmentModuleActivityOption> = emptyList()
)

/** I-spec §2 Activities: a branching scenario (shape follows PD scenarios catalog). */
@Serializable
data class DevelopmentModuleScenario(
    val id: String,
    val title: String,
    val turns: List<DevelopmentModuleScenarioTurn> = emptyList()
)

/** One self-assessment scale (1..5 by default). */
@Serializable
data class DevelopmentModuleAssessmentScale(
    val id: String,
    val label: String,
    val min: Int = 1,
    val max: Int = 5
)

/** I-spec §2 Activities: baseline or periodic self-assessment on declared scales. */
@Serializable
data class DevelopmentModuleAssessment(
    val id: String,
    val title: String,
    /** baseline | periodic. */
    val kind: String = "periodic",
    val scales: List<DevelopmentModuleAssessmentScale> = emptyList()
)

/** I-spec §2 Activities: a practice cadence template proposed to Plan/You Care. */
@Serializable
data class DevelopmentModuleRoutine(
    val id: String,
    val title: String,
    val cue: String = "",
    val timesPerWeek: Int = 3,
    val durationMinutes: Int = 15
)

/** I-spec §2 Structure: `{id, name, skillIds[]}`. */
@Serializable
data class DevelopmentModuleSubdomain(
    val id: String,
    val name: String,
    val skillIds: List<String> = emptyList()
)

/** I-spec §2 Structure: `{id, name, description}`. */
@Serializable
data class DevelopmentModuleSkill(
    val id: String,
    val name: String,
    val description: String = ""
)

/** I-spec §2 Structure: `{id, name, requiredSkillIds[], requiredEvidenceCount}`. */
@Serializable
data class DevelopmentModuleMilestone(
    val id: String,
    val name: String,
    val requiredSkillIds: List<String> = emptyList(),
    val requiredEvidenceCount: Int = 0
)

/**
 * I-spec §2 Structure: a prerequisite entry carries exactly one target:
 * `skillId` or `milestoneId`.
 */
@Serializable
data class DevelopmentModulePrerequisite(
    val skillId: String? = null,
    val milestoneId: String? = null
)

/**
 * PDM-T3: read-only progress summary derived from the module's namespaced
 * runtime-state variables. Only activities declared in the manifest are
 * counted, so stale or unknown keys can never inflate progress.
 */
data class DevelopmentModuleProgressSummary(
    val lessonsTotal: Int = 0,
    val lessonsDone: Int = 0,
    val reflectionsSaved: Int = 0,
    val assessmentsTotal: Int = 0,
    val assessmentsCompleted: Int = 0,
    val practiceReps: Int = 0,
    val hasAnyProgress: Boolean = false
) {
    val lessonFraction: Float
        get() = if (lessonsTotal <= 0) 0f else lessonsDone.toFloat() / lessonsTotal.toFloat()
}

/**
 * PDM-T3 evidence-by-tier view: counts recorded evidence by honest tier.
 * Lessons are exposure, saved reflections/practice logs are practice,
 * completed self-assessments are proficiency, and mastery is never inferred
 * automatically from passive activity (product precedent: completion is not
 * competence). Unknown or stale variables never contribute.
 */
data class DevelopmentModuleEvidenceTiers(
    val exposure: Int = 0,
    val practice: Int = 0,
    val proficiency: Int = 0,
    val mastery: Int = 0
)

object DevelopmentModuleProgress {
    const val KEY_LESSON_DONE_PREFIX = "lesson_done_"
    const val KEY_REFLECTION_PREFIX = "reflection_"
    const val KEY_ASSESSMENT_PREFIX = "assessment_"
    const val KEY_ASSESSMENT_HISTORY = "assessment_history"
    const val KEY_PRACTICE_REPS_TOTAL = "practice_reps_total"
    const val KEY_PRACTICE_LOG = "practice_log"

    fun summarize(
        spec: DevelopmentModuleSpec,
        variables: Map<String, String>
    ): DevelopmentModuleProgressSummary {
        val lessonsDone = spec.lessons.count {
            variables[KEY_LESSON_DONE_PREFIX + it.id] == "1"
        }.coerceAtMost(spec.lessons.size)
        val reflectionsSaved = spec.exercises.count { exercise ->
            exercise.kind == "open_reflection" &&
                !variables[KEY_REFLECTION_PREFIX + exercise.id].isNullOrBlank()
        }
        val assessmentsCompleted = spec.assessments.count { assessment ->
            val raw = variables[KEY_ASSESSMENT_PREFIX + assessment.id].orEmpty()
            raw.isNotBlank() && assessment.scales.isNotEmpty()
        }
        val hasRoutines = spec.routines.isNotEmpty()
        val reps = if (hasRoutines) {
            variables[KEY_PRACTICE_REPS_TOTAL]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        } else {
            0
        }
        val hasPracticeLog = hasRoutines && !variables[KEY_PRACTICE_LOG].isNullOrBlank()
        val hasAny = lessonsDone > 0 || reflectionsSaved > 0 ||
            assessmentsCompleted > 0 || reps > 0 || hasPracticeLog
        return DevelopmentModuleProgressSummary(
            lessonsTotal = spec.lessons.size,
            lessonsDone = lessonsDone,
            reflectionsSaved = reflectionsSaved,
            assessmentsTotal = spec.assessments.size,
            assessmentsCompleted = assessmentsCompleted,
            practiceReps = reps,
            hasAnyProgress = hasAny
        )
    }

    /** PDM-T3: evidence recorded so far grouped by tier (mastery stays 0). */
    fun evidenceTiers(
        spec: DevelopmentModuleSpec,
        variables: Map<String, String>
    ): DevelopmentModuleEvidenceTiers {
        val summary = summarize(spec, variables)
        val hasRoutines = spec.routines.isNotEmpty()
        val hasPracticeLog = hasRoutines && !variables[KEY_PRACTICE_LOG].isNullOrBlank()
        val practiceEvidence = summary.reflectionsSaved +
            if (summary.practiceReps > 0 || hasPracticeLog) 1 else 0
        return DevelopmentModuleEvidenceTiers(
            exposure = summary.lessonsDone,
            practice = practiceEvidence,
            proficiency = summary.assessmentsCompleted,
            mastery = 0
        )
    }

    /**
     * Single concrete next step for projections (Home pin card). Inactivity is
     * never framed as failure and no invented score is produced.
     */
    fun nextActionLabel(spec: DevelopmentModuleSpec, variables: Map<String, String>): String {
        val nextLesson = spec.lessons.firstOrNull {
            variables[KEY_LESSON_DONE_PREFIX + it.id] != "1"
        }
        if (nextLesson != null) return "Next lesson: ${nextLesson.title}"
        val nextAssessment = spec.assessments.firstOrNull {
            variables[KEY_ASSESSMENT_PREFIX + it.id].isNullOrBlank()
        }
        if (nextAssessment != null) return "Next: ${nextAssessment.title}"
        if (spec.routines.isNotEmpty()) return "Next: log a practice session"
        return "Review module"
    }
}
