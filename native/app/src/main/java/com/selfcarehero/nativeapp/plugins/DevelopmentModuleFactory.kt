package com.selfcarehero.nativeapp.plugins

/**
 * PDM-T2/T3 vertical slice (campaign `CAIRN-MMR-002`): the guided creation
 * flow's template -> valid-package step. Builds a Format-v3 package with
 * `kind == "development_module"` that passes [DevelopmentModuleContract] and
 * is hash-stamped ready for [ExtensionPlatformV3Store.installOrUpdate].
 *
 * Scope honesty: this covers the I-spec §3 template gallery's starter
 * structures (identity + subdomains/skills/milestones + one optional
 * collection). The full 8-step Studio builder (EXT-T8), activity authoring
 * (lessons/exercises/scenarios/assessments), tracking/privacy steps, and
 * edit/duplicate/archive/export lifecycle remain separate tasks.
 */
object DevelopmentModuleFactory {

    const val TEMPLATE_BLANK = "blank"
    const val TEMPLATE_SKILL_BUILDER = "skill_builder"
    const val TEMPLATE_PRACTICE_TRACKER = "practice_tracker"
    const val TEMPLATE_COURSE_STYLE = "course_style"
    const val TEMPLATE_REFLECTION_JOURNAL = "reflection_journal"

    /** Starter template descriptor (id is persisted in the package description trail only). */
    data class TemplateOption(
        val id: String,
        val label: String,
        val blurb: String,
        val iconName: String,
        val accentCategory: String
    )

    val templates: List<TemplateOption> = listOf(
        TemplateOption(TEMPLATE_BLANK, "Blank module", "Start empty and add structure later.", "layers", "systems"),
        TemplateOption(TEMPLATE_SKILL_BUILDER, "Skill builder", "One subdomain with starter skills and a first milestone.", "target", "learning"),
        TemplateOption(TEMPLATE_PRACTICE_TRACKER, "Practice tracker", "Practice cadence, skills and a practice-log collection.", "flame", "rest"),
        TemplateOption(TEMPLATE_COURSE_STYLE, "Course style", "Three subdomains, six skills and two milestones.", "book", "learning"),
        TemplateOption(TEMPLATE_REFLECTION_JOURNAL, "Reflection journal", "A gentle journaling structure with reflection skills.", "brain", "rest")
    )

    fun templateById(id: String?): TemplateOption =
        templates.firstOrNull { it.id == id } ?: templates.first()

    /** Converts a free-form name into the `devmod_<slug>` identity suffix. */
    fun slugify(name: String): String {
        val base = name.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(48)
        return base.ifBlank { "module" }
    }

    /**
     * Builds a valid, hash-stamped development module package.
     *
     * @param pluginId optional explicit id (the controller uses this to avoid
     *   collisions); defaults to `devmod_<slug>`.
     */
    fun createPackage(
        displayName: String,
        templateId: String,
        pluginId: String? = null,
        versionCode: Int = 1
    ): ExtensionPackageV3 {
        val template = templateById(templateId)
        val name = displayName.trim().ifBlank { "My Development Module" }
        val resolvedPluginId = pluginId?.takeIf { it.isNotBlank() }
            ?: DevelopmentModuleContract.DEVMOD_ID_PREFIX + slugify(name)

        val structure = structureFor(template.id)
        val collections = if (template.id == TEMPLATE_PRACTICE_TRACKER) {
            listOf(WorkspaceCollectionSchema(id = "practice_log", name = "Practice Log"))
        } else {
            emptyList()
        }

        val spec = DevelopmentModuleSpec(
            name = name,
            description = "Created from the ${template.label} template.",
            iconName = template.iconName,
            accentCategory = template.accentCategory,
            landingScreenId = LANDING_SCREEN_ID,
            subtitle = template.blurb,
            visibility = "active",
            aiAccess = false,
            searchIndexed = false,
            subdomains = structure.subdomains,
            skills = structure.skills,
            milestones = structure.milestones,
            prerequisites = emptyList()
        )

        val unstamped = ExtensionPackageV3(
            formatVersion = 3,
            kind = "development_module",
            pluginId = resolvedPluginId,
            name = name,
            description = spec.description,
            version = "1.0.0",
            versionCode = versionCode,
            stateTier = "isolated",
            placements = listOf(PluginPlacementOption.DEDICATED_SCREEN.id),
            requestedCapabilities = listOf("cairn.storage", "cairn.evidence.emit"),
            screens = listOf(
                WorkspaceScreenDef(
                    id = LANDING_SCREEN_ID,
                    title = name,
                    subtitle = template.blurb,
                    iconName = template.iconName
                )
            ),
            collections = collections,
            developmentModule = spec
        )
        return unstamped.copy(packageSha256 = ExtensionPlatformV3Validator.computePackageSha256(unstamped))
    }

    /** First blocking contract error for [pkg], or null when the module is valid. */
    fun firstValidationError(pkg: ExtensionPackageV3): String? {
        val report = DevelopmentModuleContract.validate(pkg)
        return report.issues.firstOrNull { it.severity == "error" }?.headline
    }

    private data class Structure(
        val subdomains: List<DevelopmentModuleSubdomain>,
        val skills: List<DevelopmentModuleSkill>,
        val milestones: List<DevelopmentModuleMilestone>
    )

    private fun skill(id: String, name: String, description: String = "") =
        DevelopmentModuleSkill(id = id, name = name, description = description)

    private fun structureFor(templateId: String): Structure = when (templateId) {
        TEMPLATE_SKILL_BUILDER -> Structure(
            subdomains = listOf(
                DevelopmentModuleSubdomain(
                    id = "sub_core",
                    name = "Core Skills",
                    skillIds = listOf("skill_fundamentals", "skill_guided_practice", "skill_real_world")
                )
            ),
            skills = listOf(
                skill("skill_fundamentals", "Fundamentals", "Understand the core ideas and vocabulary."),
                skill("skill_guided_practice", "Guided Practice", "Apply the basics in structured exercises."),
                skill("skill_real_world", "Real-World Application", "Use the skill in everyday situations.")
            ),
            milestones = listOf(
                DevelopmentModuleMilestone(
                    id = "milestone_first_steps",
                    name = "First Steps",
                    requiredSkillIds = listOf("skill_fundamentals"),
                    requiredEvidenceCount = 1
                )
            )
        )

        TEMPLATE_PRACTICE_TRACKER -> Structure(
            subdomains = listOf(
                DevelopmentModuleSubdomain(
                    id = "sub_practice",
                    name = "Deliberate Practice",
                    skillIds = listOf("skill_basics", "skill_drills")
                ),
                DevelopmentModuleSubdomain(
                    id = "sub_consistency",
                    name = "Consistency & Reflection",
                    skillIds = listOf("skill_consistency", "skill_reflection")
                )
            ),
            skills = listOf(
                skill("skill_basics", "Basics", "Short, correct repetitions of the core motion or idea."),
                skill("skill_drills", "Focused Drills", "Targeted exercises that isolate weak spots."),
                skill("skill_consistency", "Consistency", "A sustainable weekly cadence without streak pressure."),
                skill("skill_reflection", "Reflection", "Notice what improved and what to adjust next.")
            ),
            milestones = listOf(
                DevelopmentModuleMilestone(
                    id = "milestone_first_week",
                    name = "First Week Logged",
                    requiredSkillIds = listOf("skill_basics", "skill_drills"),
                    requiredEvidenceCount = 3
                )
            )
        )

        TEMPLATE_COURSE_STYLE -> Structure(
            subdomains = listOf(
                DevelopmentModuleSubdomain(
                    id = "sub_foundations",
                    name = "Foundations",
                    skillIds = listOf("skill_concepts", "skill_terminology")
                ),
                DevelopmentModuleSubdomain(
                    id = "sub_application",
                    name = "Application",
                    skillIds = listOf("skill_practice", "skill_problem_solving")
                ),
                DevelopmentModuleSubdomain(
                    id = "sub_mastery",
                    name = "Mastery",
                    skillIds = listOf("skill_teaching", "skill_adaptation")
                )
            ),
            skills = listOf(
                skill("skill_concepts", "Core Concepts"),
                skill("skill_terminology", "Key Terminology"),
                skill("skill_practice", "Guided Practice"),
                skill("skill_problem_solving", "Problem Solving"),
                skill("skill_teaching", "Explain It Simply"),
                skill("skill_adaptation", "Adapt to New Contexts")
            ),
            milestones = listOf(
                DevelopmentModuleMilestone(
                    id = "milestone_foundations",
                    name = "Foundations Complete",
                    requiredSkillIds = listOf("skill_concepts", "skill_terminology"),
                    requiredEvidenceCount = 2
                ),
                DevelopmentModuleMilestone(
                    id = "milestone_application",
                    name = "Application Complete",
                    requiredSkillIds = listOf("skill_practice", "skill_problem_solving"),
                    requiredEvidenceCount = 4
                )
            )
        )

        TEMPLATE_REFLECTION_JOURNAL -> Structure(
            subdomains = listOf(
                DevelopmentModuleSubdomain(
                    id = "sub_inner_work",
                    name = "Inner Work",
                    skillIds = listOf("skill_self_awareness", "skill_journaling")
                )
            ),
            skills = listOf(
                skill("skill_self_awareness", "Self-Awareness", "Name feelings, patterns and values without judgment."),
                skill("skill_journaling", "Journaling Rhythm", "A gentle, sustainable writing practice.")
            ),
            milestones = listOf(
                DevelopmentModuleMilestone(
                    id = "milestone_first_entries",
                    name = "First Entries",
                    requiredSkillIds = listOf("skill_journaling"),
                    requiredEvidenceCount = 3
                )
            )
        )

        else -> Structure(emptyList(), emptyList(), emptyList())
    }

    private const val LANDING_SCREEN_ID = "landing"
}
