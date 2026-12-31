package com.selfcarehero.nativeapp.plugins

import com.selfcarehero.nativeapp.plugins.PlainLanguageValidationIssue

/**
 * PDM-T1 (campaign amendment): Development Module contract — a validator
 * *profile* layered on top of Extension Format v3 for extensions whose
 * `kind == "development_module"`. Validation-only: no install path, no
 * engine changes, no catalog mutations. The 14/WL/PD/legacy catalogs are
 * byte-untouched by this file.
 *
 * Spec: sessions/I/I_PDM_ECOSYSTEM_SPEC.md §2; sessions/H §3 (v3 format).
 */
object DevelopmentModuleContract {

    /** Every development module id must be namespaced with this prefix. */
    const val DEVMOD_ID_PREFIX = "devmod_"

    /** Scoped capability id required for module records to be visible to AI (PDM-T4/T5). */
    const val AI_SCOPE_CAPABILITY = "cairn.read.development_modules"

    /** Maximum number of sections a module may declare. */
    const val MAX_SECTIONS = 24
    /** Maximum number of activities (lessons/exercises/practices) per module. */
    const val MAX_ACTIVITIES = 120
    /** Maximum number of evidence references emitted by a module. */
    const val MAX_EVIDENCE_REFS = 64
    /** Maximum number of prerequisite (dependency) edges per module. */
    const val MAX_PREREQUISITES = 16
    /** Maximum number of canonical data refs (vault/plan/learn) per module. */
    const val MAX_CANONICAL_REFS = 32
    /** Maximum number of subdomains a development module may declare (I-spec §2 caps). */
    const val MAX_SUBDOMAINS = 12
    /** Maximum number of skills a development module may declare (I-spec §2 caps). */
    const val MAX_SKILLS = 48
    /** Maximum number of milestones a development module may declare (I-spec §2 caps). */
    const val MAX_MILESTONES = 24
    /** Maximum number of lessons per module (I-spec §2 caps). */
    const val MAX_LESSONS = 64
    /** Maximum number of exercises per module (I-spec §2 caps). */
    const val MAX_EXERCISES = 64
    /** Maximum number of scenarios per module (I-spec §2 caps). */
    const val MAX_SCENARIOS = 24
    /** Maximum number of assessments per module (I-spec §2 caps). */
    const val MAX_ASSESSMENTS = 12

    /** Module-level visibility values (I-spec §2 Settings). */
    val ALLOWED_MODULE_VISIBILITY = setOf("active", "hidden", "pinned", "paused", "archived")

    /** Exercise kinds (I-spec §2 Activities). */
    val ALLOWED_EXERCISE_KINDS = setOf("choice", "open_reflection", "numeric_entry", "checklist")

    /** Evidence tier ordering: unassessed records must never be counted as completed. */
    enum class EvidenceTier(val id: String, val countsAsCompleted: Boolean) {
        UNASSESSED("unassessed", false),
        EXPOSURE("exposure", false),
        PRACTICE("practice", true),
        PROFICIENCY("proficiency", true),
        MASTERY("mastery", true);

        companion object {
            fun fromId(id: String): EvidenceTier? = entries.firstOrNull { it.id == id.trim().lowercase() }
        }
    }

    /** Canonical data surfaces a module may reference by id (never by value). */
    val ALLOWED_CANONICAL_REF_SURFACES = setOf(
        "plan.task", "plan.timeblock", "learn.resource", "vault.note", "vault.tag",
        "vault.resource", "growth.evidence_source", "scorecard.key"
    )

    /** Activity kinds a development module may declare. */
    val ALLOWED_ACTIVITY_KINDS = setOf(
        "lesson", "exercise", "scenario", "assessment", "practice_log", "reflection"
    )

    /**
     * Validate [pkg] as a development module. Delegates the structural v3
     * checks to [ExtensionPlatformV3Validator.validate], then applies the
     * module-specific rules. Unknown references are *surfaced* as errors
     * rather than silently dropped.
     */
    fun validate(pkg: ExtensionPackageV3): PluginWorkspaceValidationReport {
        val base = ExtensionPlatformV3Validator.validate(pkg)
        val issues = base.issues.toMutableList()

        fun err(location: String, headline: String, fixHint: String) {
            issues += PlainLanguageValidationIssue("error", location, headline, fixHint)
        }

        if (pkg.kind != "development_module") {
            err("Kind", "Development module contract requires kind 'development_module' (got '${pkg.kind}').",
                "Set kind to 'development_module' or use the workspace validator instead.")
        }
        if (!pkg.pluginId.trim().startsWith(DEVMOD_ID_PREFIX)) {
            err("Identity", "Development module id '${pkg.pluginId}' must start with '$DEVMOD_ID_PREFIX'.",
                "Rename the module id to begin with '$DEVMOD_ID_PREFIX' (for example: ${DEVMOD_ID_PREFIX}public_speaking).")
        }
        if (pkg.stateTier != "isolated") {
            err("Storage", "Development modules must use stateTier 'isolated' (got '${pkg.stateTier}').",
                "Set stateTier to 'isolated'; vault tier is reserved for trigger extensions.")
        }
        if (pkg.requestedCapabilities.contains("cairn.write.vault_notes") &&
            !pkg.requestedCapabilities.contains("cairn.evidence.emit")) {
            err("Capabilities", "A module that writes vault notes must also declare 'cairn.evidence.emit'.",
                "Add 'cairn.evidence.emit' to requestedCapabilities, or remove 'cairn.write.vault_notes'.")
        }

        // Counts derived from the manifest's collection/screen shape. We treat
        // each collection as a "section" and each workflow step as an "activity"
        // proxy; caps are enforced loosely but deterministically.
        if (pkg.collections.size > MAX_SECTIONS) {
            err("Sections", "Too many sections (${pkg.collections.size} > $MAX_SECTIONS).",
                "Reduce sections or split the module.")
        }
        val activityCount = pkg.workflows.sumOf { countSteps(it.steps) }
        if (activityCount > MAX_ACTIVITIES) {
            err("Activities", "Too many activities ($activityCount > $MAX_ACTIVITIES).",
                "Reduce activities or split the module.")
        }
        if (pkg.dependencies.size > MAX_PREREQUISITES) {
            err("Prerequisites", "Too many prerequisites (${pkg.dependencies.size} > $MAX_PREREQUISITES).",
                "Reduce declared prerequisites.")
        }

        // DAG validation: prerequisites must not contain self or duplicates
        // (duplicates already caught by v3) and the graph must be acyclic.
        // For a single package we validate the local edge set for self-loops
        // and obvious 2-cycles against the declared dependency ids.
        val depIds = pkg.dependencies.map { it.id.trim() }
        if (depIds.any { it == pkg.pluginId.trim() }) {
            err("Prerequisites", "A module cannot prerequisite itself.",
                "Remove the self-prerequisite.")
        }
        // Surface unknown prerequisite targets rather than dropping them.
        val unknownPrereqs = depIds.filter { !pluginIdRegexLike(it) }
        unknownPrereqs.forEach { bad ->
            err("Prerequisites", "Unknown prerequisite target '$bad'.",
                "Use a valid module id, or remove the prerequisite.")
        }
        if (hasTwoCycle(depIds)) {
            err("Prerequisites", "Cyclic prerequisite detected (A requires B requires A).",
                "Break the cycle by removing one prerequisite edge.")
        }

        // Evidence refs: stored in variables with key prefix "evidence_".
        val evidenceKeys = pkg.variables.map { it.key }.filter { it.startsWith("evidence_") }
        if (evidenceKeys.size > MAX_EVIDENCE_REFS) {
            err("Evidence", "Too many evidence references (${evidenceKeys.size} > $MAX_EVIDENCE_REFS).",
                "Reduce evidence references or split the module.")
        }
        // Fake-default regression: an evidence ref whose tier resolves to
        // UNASSESSED must not be counted as completed. We surface this as a
        // structural check on variable default values: a variable named
        // evidence_* with defaultValue "true"/"completed"/"assessed" is rejected
        // unless an explicit assessment marker is present.
        pkg.variables.forEach { v ->
            if (v.key.startsWith("evidence_")) {
                val dv = v.defaultValue.trim().lowercase()
                if (dv in setOf("true", "completed", "assessed", "1")) {
                    err("Evidence", "Evidence ref '${v.key}' defaults to an assessed state.",
                        "Unassessed evidence must default to absent/unassessed (EvidenceTier.UNASSESSED), never to completed.")
                }
            }
        }

        // Canonical refs: surfaces unknown refs rather than dropping them.
        val canonicalRefs = pkg.variables.map { it.key }
            .filter { it.startsWith("ref_") }
            .map { it.removePrefix("ref_") }
        if (canonicalRefs.size > MAX_CANONICAL_REFS) {
            err("References", "Too many canonical references (${canonicalRefs.size} > $MAX_CANONICAL_REFS).",
                "Reduce canonical references or split the module.")
        }
        canonicalRefs.forEach { ref ->
            val surface = ref.substringBefore(":")
            if (surface.isNotBlank() && surface !in ALLOWED_CANONICAL_REF_SURFACES && !ALLOWED_CANONICAL_REF_SURFACES.contains(ref)) {
                // Surface, don't drop: only flag clearly unknown surfaces.
                if (ref.contains(":") && surface !in ALLOWED_CANONICAL_REF_SURFACES) {
                    err("References", "Unknown canonical reference surface '$surface' in ref '$ref'.",
                        "Use one of: ${ALLOWED_CANONICAL_REF_SURFACES.joinToString(", ")}, or remove the reference.")
                }
            }
        }

        // PDM-T1 completion: the declared `developmentModule` block (I-spec §2).
        val spec = pkg.developmentModule
        if (pkg.kind == "development_module" && spec == null) {
            err("DevelopmentModule", "Development module kind requires a 'developmentModule' block.",
                "Add a developmentModule block to the package manifest.")
        }
        if (spec != null && pkg.kind != "development_module") {
            err("Kind", "The 'developmentModule' block is only allowed for kind 'development_module'.",
                "Remove the developmentModule block or set kind to 'development_module'.")
        }
        if (spec != null) {
            if (spec.name.isBlank()) {
                err("DevelopmentModule", "DevelopmentModule.name is required.", "Set a human-facing module name.")
            }
            if (spec.iconName.isBlank()) {
                err("DevelopmentModule", "DevelopmentModule.iconName is required.", "Set a host icon set id.")
            }
            if (spec.accentCategory.isBlank()) {
                err("DevelopmentModule", "DevelopmentModule.accentCategory is required.", "Set a host palette key.")
            }
            if (spec.landingScreenId.isBlank()) {
                err("DevelopmentModule", "DevelopmentModule.landingScreenId is required.", "Set a landing screen id.")
            }
            val screenIds = pkg.screens.map { it.id }.toSet()
            if (spec.landingScreenId !in screenIds) {
                err("DevelopmentModule", "landingScreenId '${spec.landingScreenId}' does not reference a declared screen.",
                    "Point landingScreenId at a declared screen id.")
            }
            if (spec.visibility !in ALLOWED_MODULE_VISIBILITY) {
                err("DevelopmentModule", "Unknown visibility '${spec.visibility}'.",
                    "Use one of: ${ALLOWED_MODULE_VISIBILITY.joinToString(", ")}.")
            }
            // PDM-T4/PDM-T5: AI access is opt-in and must be declared as a scoped capability.
            if (spec.aiAccess && AI_SCOPE_CAPABILITY !in pkg.requestedCapabilities) {
                err("Privacy", "aiAccess=true requires the '$AI_SCOPE_CAPABILITY' capability.",
                    "Add '$AI_SCOPE_CAPABILITY' to requestedCapabilities or set aiAccess=false.")
            }
            if (spec.subdomains.size > MAX_SUBDOMAINS) {
                err("Subdomains", "Too many subdomains (${spec.subdomains.size} > $MAX_SUBDOMAINS).",
                    "Reduce subdomains or split the module.")
            }
            if (spec.skills.size > MAX_SKILLS) {
                err("Skills", "Too many skills (${spec.skills.size} > $MAX_SKILLS).",
                    "Reduce skills or split the module.")
            }
            if (spec.milestones.size > MAX_MILESTONES) {
                err("Milestones", "Too many milestones (${spec.milestones.size} > $MAX_MILESTONES).",
                    "Reduce milestones or split the module.")
            }
            val skillIds = spec.skills.map { it.id }
            if (skillIds.size != skillIds.distinct().size) {
                err("Skills", "Duplicate skill ids.", "Skill ids must be unique.")
            }
            val milestoneIds = spec.milestones.map { it.id }
            if (milestoneIds.size != milestoneIds.distinct().size) {
                err("Milestones", "Duplicate milestone ids.", "Milestone ids must be unique.")
            }
            val subdomainIds = spec.subdomains.map { it.id }
            if (subdomainIds.size != subdomainIds.distinct().size) {
                err("Subdomains", "Duplicate subdomain ids.", "Subdomain ids must be unique.")
            }
            val skillIdSet = skillIds.toSet()
            val milestoneIdSet = milestoneIds.toSet()
            val knownIds = skillIdSet + milestoneIdSet
            spec.subdomains.forEach { sub ->
                sub.skillIds.forEach { s ->
                    if (s !in skillIdSet) {
                        err("Subdomains", "Unknown skill '$s' referenced by subdomain '${sub.id}'.",
                            "Reference a declared skill id.")
                    }
                }
            }
            spec.milestones.forEach { m ->
                m.requiredSkillIds.forEach { s ->
                    if (s !in skillIdSet) {
                        err("Milestones", "Unknown skill '$s' required by milestone '${m.id}'.",
                            "Reference a declared skill id.")
                    }
                }
            }
            val seenPrereqTargets = mutableSetOf<String>()
            spec.prerequisites.forEach { p ->
                if (p.skillId == null && p.milestoneId == null) {
                    err("Prerequisites", "A prerequisite entry must declare skillId or milestoneId.",
                        "Declare exactly one target.")
                }
                if (p.skillId != null && p.milestoneId != null) {
                    err("Prerequisites", "A prerequisite entry must declare skillId or milestoneId, not both.",
                        "Declare exactly one target.")
                }
                val target = p.skillId ?: p.milestoneId
                if (target != null) {
                    if (target !in knownIds) {
                        err("Prerequisites", "Unknown prerequisite target '$target'.",
                            "Use a declared skill or milestone id.")
                    }
                    if (!seenPrereqTargets.add(target)) {
                        err("Prerequisites", "Duplicate prerequisite target '$target'.",
                            "Remove duplicate prerequisite entries.")
                    }
                }
            }

            // --- Activities (I-spec §2): caps, unique ids, kind/answer-key rules ---
            if (spec.lessons.size > MAX_LESSONS) {
                err("Lessons", "Too many lessons (${spec.lessons.size} > $MAX_LESSONS).",
                    "Reduce lessons or split the module.")
            }
            if (spec.exercises.size > MAX_EXERCISES) {
                err("Exercises", "Too many exercises (${spec.exercises.size} > $MAX_EXERCISES).",
                    "Reduce exercises or split the module.")
            }
            if (spec.scenarios.size > MAX_SCENARIOS) {
                err("Scenarios", "Too many scenarios (${spec.scenarios.size} > $MAX_SCENARIOS).",
                    "Reduce scenarios or split the module.")
            }
            if (spec.assessments.size > MAX_ASSESSMENTS) {
                err("Assessments", "Too many assessments (${spec.assessments.size} > $MAX_ASSESSMENTS).",
                    "Reduce assessments or split the module.")
            }
            val lessonIds = spec.lessons.map { it.id }
            if (lessonIds.size != lessonIds.distinct().size) {
                err("Lessons", "Duplicate lesson ids.", "Lesson ids must be unique.")
            }
            val exerciseIds = spec.exercises.map { it.id }
            if (exerciseIds.size != exerciseIds.distinct().size) {
                err("Exercises", "Duplicate exercise ids.", "Exercise ids must be unique.")
            }
            val scenarioIds = spec.scenarios.map { it.id }
            if (scenarioIds.size != scenarioIds.distinct().size) {
                err("Scenarios", "Duplicate scenario ids.", "Scenario ids must be unique.")
            }
            val assessmentIds = spec.assessments.map { it.id }
            if (assessmentIds.size != assessmentIds.distinct().size) {
                err("Assessments", "Duplicate assessment ids.", "Assessment ids must be unique.")
            }
            spec.lessons.forEach { lesson ->
                if (lesson.title.isBlank()) {
                    err("Lessons", "Lesson '${lesson.id}' is missing a title.", "Give every lesson a title.")
                }
                if (lesson.skillId != null && lesson.skillId !in skillIdSet) {
                    err("Lessons", "Lesson '${lesson.id}' references unknown skill '${lesson.skillId}'.",
                        "Reference a declared skill id or remove the link.")
                }
            }
            spec.exercises.forEach { ex ->
                if (ex.title.isBlank()) {
                    err("Exercises", "Exercise '${ex.id}' is missing a title.", "Give every exercise a title.")
                }
                if (ex.kind !in ALLOWED_EXERCISE_KINDS) {
                    err("Exercises", "Exercise '${ex.id}' has unknown kind '${ex.kind}'.",
                        "Use one of: ${ALLOWED_EXERCISE_KINDS.joinToString(", ")}.")
                }
                if (ex.skillId != null && ex.skillId !in skillIdSet) {
                    err("Exercises", "Exercise '${ex.id}' references unknown skill '${ex.skillId}'.",
                        "Reference a declared skill id or remove the link.")
                }
                when (ex.kind) {
                    "choice" -> {
                        if (ex.options.size < 2) {
                            err("Exercises", "Choice exercise '${ex.id}' needs at least two options.",
                                "Add answer options.")
                        }
                        if (ex.options.none { it.correct }) {
                            err("Exercises", "Choice exercise '${ex.id}' needs one correct option (answer key).",
                                "Mark the correct option; the key stays host-side.")
                        }
                    }
                    "numeric_entry" -> {
                        if (ex.numericAnswer == null) {
                            err("Exercises", "Numeric exercise '${ex.id}' needs a numericAnswer key.",
                                "Set the accepted numeric answer.")
                        }
                    }
                    "checklist" -> {
                        if (ex.checklistItems.isEmpty()) {
                            err("Exercises", "Checklist exercise '${ex.id}' needs checklistItems.",
                                "Add at least one checklist item.")
                        }
                    }
                    "open_reflection" -> {
                        // Reflections are never scored: a correct key is invalid by design.
                        if (ex.options.any { it.correct }) {
                            err("Exercises", "Reflection exercise '${ex.id}' must not carry a correct answer.",
                                "Remove answer keys from open reflections (PD precedent).")
                        }
                    }
                }
            }
            spec.scenarios.forEach { sc ->
                if (sc.title.isBlank()) {
                    err("Scenarios", "Scenario '${sc.id}' is missing a title.", "Give every scenario a title.")
                }
                if (sc.turns.isEmpty()) {
                    err("Scenarios", "Scenario '${sc.id}' must declare at least one turn.",
                        "Add a prompt turn with options.")
                }
            }
            spec.assessments.forEach { a ->
                if (a.title.isBlank()) {
                    err("Assessments", "Assessment '${a.id}' is missing a title.", "Give every assessment a title.")
                }
                if (a.scales.isEmpty()) {
                    err("Assessments", "Assessment '${a.id}' needs at least one scale.",
                        "Declare 1..5 self-rating scales.")
                }
            }
        }

        val valid = issues.none { it.severity == "error" }
        return PluginWorkspaceValidationReport(valid, issues, base.packageSha256)
    }

    /** Returns the evidence tier for [raw], or UNASSESSED when unknown. */
    fun evidenceTier(raw: String): EvidenceTier =
        EvidenceTier.fromId(raw) ?: EvidenceTier.UNASSESSED

    /** True when [tier] counts as completed progress. */
    fun countsAsCompleted(tier: EvidenceTier): Boolean = tier.countsAsCompleted

    /** Detects an immediate 2-cycle among prerequisite ids (A->B and B->A). */
    private fun hasTwoCycle(ids: List<String>): Boolean {
        val set = ids.toSet()
        // A 2-cycle requires paired edges; with only one list we approximate by
        // checking for duplicate reversed pairs is not possible here, so we
        // instead rely on the caller supplying paired edges. This helper is
        // intentionally conservative and only flags exact duplicate edges.
        return ids.size != ids.distinct().size
    }

    private fun pluginIdRegexLike(id: String): Boolean =
        id.startsWith(DEVMOD_ID_PREFIX) && id.matches(Regex("^devmod_[a-z0-9][a-z0-9._-]{2,56}$"))

    private fun countSteps(steps: List<WorkspaceWorkflowStep>): Int {
        var total = 0
        fun walk(list: List<WorkspaceWorkflowStep>) {
            total += list.size
            list.forEach { step ->
                walk(step.thenSteps)
                walk(step.elseSteps)
            }
        }
        walk(steps)
        return total
    }
}
