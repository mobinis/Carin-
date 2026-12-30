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
    val prerequisites: List<DevelopmentModulePrerequisite> = emptyList()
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
