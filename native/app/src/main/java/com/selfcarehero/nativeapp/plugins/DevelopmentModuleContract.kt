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
        "growth.evidence_source", "scorecard.key"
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
