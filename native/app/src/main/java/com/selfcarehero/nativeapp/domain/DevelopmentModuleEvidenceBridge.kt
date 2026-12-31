package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleProgress
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleSpec

/**
 * PDM-T4: pure bridge from module-owned progress to Growth Evidence source
 * refs. It never writes canonical records itself; callers apply returned refs
 * through [YouSanctuaryStudioEngine.registerEvidenceSourceRef], which appends
 * or replaces by id only. Dismissing/removing evidence never touches the
 * module, and deleting the module leaves the evidence entry readable with an
 * honest "source unavailable" marker.
 */
object DevelopmentModuleEvidenceBridge {
    const val SOURCE_TYPE = "development_module"

    fun proposedRefs(
        moduleId: String,
        moduleName: String,
        spec: DevelopmentModuleSpec,
        variables: Map<String, String>,
        todayStr: String,
        domainIdOverride: String? = null
    ): List<GrowthEvidenceSourceRef> {
        val cleanId = moduleId.trim()
        if (cleanId.isEmpty() || moduleName.isBlank()) return emptyList()
        val domainId = domainIdOverride?.takeIf { it.isNotBlank() }
            ?: domainForAccent(spec.accentCategory)
        val safeModule = sanitize(cleanId)
        val refs = mutableListOf<GrowthEvidenceSourceRef>()

        spec.lessons.forEach { lesson ->
            if (variables[DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + lesson.id] == "1") {
                refs += GrowthEvidenceSourceRef(
                    evidenceId = "ev_devmod_${safeModule}_lesson_${sanitize(lesson.id)}",
                    title = "Completed lesson: ${lesson.title} — $moduleName",
                    domainId = domainId,
                    evidenceTypeId = GrowthEvidenceType.PRACTICED_ABILITY.id,
                    sourceType = SOURCE_TYPE,
                    sourceId = cleanId,
                    dateStr = todayStr
                )
            }
        }

        val reps = variables[DevelopmentModuleProgress.KEY_PRACTICE_REPS_TOTAL]
            ?.toIntOrNull()
            ?.coerceAtLeast(0) ?: 0
        if (reps > 0 && spec.routines.isNotEmpty()) {
            val routineTitles = spec.routines.joinToString(", ") { it.title }
            refs += GrowthEvidenceSourceRef(
                evidenceId = "ev_devmod_${safeModule}_practice",
                title = "$moduleName: $reps practice reps ($routineTitles)",
                domainId = domainId,
                evidenceTypeId = GrowthEvidenceType.PRACTICED_ABILITY.id,
                sourceType = SOURCE_TYPE,
                sourceId = cleanId,
                dateStr = todayStr
            )
        }
        return refs
    }

    /** Applies [refs] through the canonical append/replace-only engine. */
    fun applyRefs(state: AppState, refs: List<GrowthEvidenceSourceRef>): AppState =
        refs.fold(state) { acc, ref -> YouSanctuaryStudioEngine.registerEvidenceSourceRef(acc, ref) }

    private fun sanitize(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_]+"), "_").take(48).ifBlank { "item" }

    private fun domainForAccent(category: String): String = when (category.trim().lowercase()) {
        "learning" -> "wl_knowledge_stem"
        "rest" -> "wl_emotional_wellbeing"
        "deep-work" -> "wl_career_craft"
        "systems", "movement" -> "wl_habits_systems"
        else -> "wl_habits_systems"
    }
}
