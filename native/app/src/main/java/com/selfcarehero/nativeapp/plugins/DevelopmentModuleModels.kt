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
