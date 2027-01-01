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
    /** I-spec §6 acceptance vehicle: full Public Speaking Studio content. */
    const val TEMPLATE_PUBLIC_SPEAKING = "public_speaking"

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
        TemplateOption(TEMPLATE_REFLECTION_JOURNAL, "Reflection journal", "A gentle journaling structure with reflection skills.", "brain", "rest"),
        TemplateOption(TEMPLATE_PUBLIC_SPEAKING, "Public Speaking Studio", "The full acceptance module: 3 subdomains, 6 skills, 8 lessons, 4 exercises, 2 scenarios and self-assessment.", "mic", "deep-work")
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
        val activities = activitiesFor(template.id)
        val collections = if (template.id == TEMPLATE_PRACTICE_TRACKER ||
            template.id == TEMPLATE_PUBLIC_SPEAKING
        ) {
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
            prerequisites = emptyList(),
            lessons = activities.lessons,
            exercises = activities.exercises,
            scenarios = activities.scenarios,
            assessments = activities.assessments,
            routines = activities.routines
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
            requestedCapabilities = listOf(
                "cairn.storage",
                "cairn.evidence.emit",
                "cairn.write.tasks_timeblocks",
                "cairn.write.learning",
                "cairn.write.vault_notes"
            ),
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

    /**
     * PDM-T2: editable starter content for a template. The builder wizard seeds
     * its authoring state from this and passes the edited lists back through
     * [BuilderConfig.custom*] fields.
     */
    data class TemplateContent(
        val subdomains: List<DevelopmentModuleSubdomain> = emptyList(),
        val skills: List<DevelopmentModuleSkill> = emptyList(),
        val milestones: List<DevelopmentModuleMilestone> = emptyList(),
        val lessons: List<DevelopmentModuleLesson> = emptyList(),
        val exercises: List<DevelopmentModuleExercise> = emptyList(),
        val scenarios: List<DevelopmentModuleScenario> = emptyList(),
        val assessments: List<DevelopmentModuleAssessment> = emptyList(),
        val routines: List<DevelopmentModuleRoutine> = emptyList()
    )

    /** Editable defaults for [templateId] (unknown ids fall back to blank). */
    fun defaultContent(templateId: String): TemplateContent {
        val id = templateById(templateId).id
        val structure = structureFor(id)
        val activities = activitiesFor(id)
        return TemplateContent(
            subdomains = structure.subdomains,
            skills = structure.skills,
            milestones = structure.milestones,
            lessons = activities.lessons,
            exercises = activities.exercises,
            scenarios = activities.scenarios,
            assessments = activities.assessments,
            routines = activities.routines
        )
    }

    data class BuilderConfig(
        val displayName: String,
        val templateId: String = TEMPLATE_BLANK,
        val purpose: String = "",
        val focusArea: String = "",
        val includeLessons: Boolean = true,
        val includeExercises: Boolean = true,
        val includeScenarios: Boolean = true,
        val includeAssessments: Boolean = true,
        val includeRoutines: Boolean = true,
        val includePracticeLog: Boolean = true,
        val searchIndexed: Boolean = false,
        val aiAccess: Boolean = false,
        val pluginId: String? = null,
        val versionCode: Int = 1,
        /** PDM-T2 authoring overrides; null keeps the template defaults. */
        val customSkills: List<DevelopmentModuleSkill>? = null,
        val customMilestones: List<DevelopmentModuleMilestone>? = null,
        val customLessons: List<DevelopmentModuleLesson>? = null,
        val customExercises: List<DevelopmentModuleExercise>? = null,
        val customScenarios: List<DevelopmentModuleScenario>? = null,
        val customAssessments: List<DevelopmentModuleAssessment>? = null,
        val customRoutines: List<DevelopmentModuleRoutine>? = null
    )

    fun createPackage(config: BuilderConfig): ExtensionPackageV3 {
        val template = templateById(config.templateId)
        val name = config.displayName.trim().ifBlank { "My Development Module" }
        val resolvedPluginId = config.pluginId?.takeIf { it.isNotBlank() }
            ?: DevelopmentModuleContract.DEVMOD_ID_PREFIX + slugify(name)

        val templateStructure = structureFor(template.id)
        val activities = activitiesFor(template.id)
        val skills = config.customSkills ?: templateStructure.skills
        val skillIdSet = skills.map { it.id }.toSet()
        // Authoring can remove skills; keep template subdomain/milestone links
        // valid by dropping references to removed skill ids instead of leaving
        // a package that fails contract validation.
        val subdomains = templateStructure.subdomains.map { sub ->
            sub.copy(skillIds = sub.skillIds.filter { it in skillIdSet })
        }
        val milestones = (config.customMilestones ?: templateStructure.milestones).map { milestone ->
            milestone.copy(requiredSkillIds = milestone.requiredSkillIds.filter { it in skillIdSet })
        }
        val lessons = if (config.includeLessons) config.customLessons ?: activities.lessons else emptyList()
        val exercises = if (config.includeExercises) config.customExercises ?: activities.exercises else emptyList()
        val scenarios = if (config.includeScenarios) config.customScenarios ?: activities.scenarios else emptyList()
        val assessments = if (config.includeAssessments) config.customAssessments ?: activities.assessments else emptyList()
        val routines = if (config.includeRoutines) config.customRoutines ?: activities.routines else emptyList()
        val collections = if (config.includePracticeLog && (template.id == TEMPLATE_PRACTICE_TRACKER || template.id == TEMPLATE_PUBLIC_SPEAKING || routines.isNotEmpty())) {
            listOf(WorkspaceCollectionSchema(id = "practice_log", name = "Practice Log"))
        } else {
            emptyList()
        }
        val purpose = config.purpose.trim().take(160)
        val focus = config.focusArea.trim().take(80)
        val subtitle = when {
            purpose.isNotBlank() -> purpose
            focus.isNotBlank() -> "${template.blurb} Focus: $focus"
            else -> template.blurb
        }
        val description = purpose.ifBlank { "Created from the ${template.label} template." }

        val spec = DevelopmentModuleSpec(
            name = name,
            description = description,
            iconName = template.iconName,
            accentCategory = template.accentCategory,
            landingScreenId = LANDING_SCREEN_ID,
            subtitle = subtitle,
            visibility = "active",
            aiAccess = config.aiAccess,
            searchIndexed = config.searchIndexed,
            subdomains = subdomains,
            skills = skills,
            milestones = milestones,
            prerequisites = emptyList(),
            lessons = lessons,
            exercises = exercises,
            scenarios = scenarios,
            assessments = assessments,
            routines = routines
        )

        val requestedCaps = buildList {
            add("cairn.storage")
            add("cairn.evidence.emit")
            if (routines.isNotEmpty()) add("cairn.write.tasks_timeblocks")
            if (lessons.isNotEmpty()) add("cairn.write.learning")
            add("cairn.write.vault_notes")
            if (config.aiAccess) add("cairn.read.development_modules")
        }.distinct()

        val unstamped = ExtensionPackageV3(
            formatVersion = 3,
            kind = "development_module",
            pluginId = resolvedPluginId,
            name = name,
            description = description,
            version = "1.0.0",
            versionCode = config.versionCode,
            stateTier = "isolated",
            placements = listOf(PluginPlacementOption.DEDICATED_SCREEN.id),
            requestedCapabilities = requestedCaps,
            screens = listOf(
                WorkspaceScreenDef(
                    id = LANDING_SCREEN_ID,
                    title = name,
                    subtitle = subtitle,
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

        TEMPLATE_PUBLIC_SPEAKING -> Structure(
            subdomains = listOf(
                DevelopmentModuleSubdomain(
                    id = "sub_foundations",
                    name = "Foundations",
                    skillIds = listOf("skill_message", "skill_structure")
                ),
                DevelopmentModuleSubdomain(
                    id = "sub_delivery",
                    name = "Delivery",
                    skillIds = listOf("skill_vocal", "skill_body", "skill_nerves")
                ),
                DevelopmentModuleSubdomain(
                    id = "sub_practice",
                    name = "Practice & Feedback",
                    skillIds = listOf("skill_practice")
                )
            ),
            skills = listOf(
                skill("skill_message", "Craft Your Message", "Distill one idea worth sharing."),
                skill("skill_structure", "Structure & Story", "Open, organize and close a talk so it stays with people."),
                skill("skill_vocal", "Vocal Delivery", "Pace, pause, volume and emphasis."),
                skill("skill_body", "Body Language", "Eye contact, posture and open gestures."),
                skill("skill_nerves", "Nerves & Presence", "Work with adrenaline instead of against it."),
                skill("skill_practice", "Deliberate Practice", "Short loops, recordings and feedback.")
            ),
            milestones = listOf(
                DevelopmentModuleMilestone(
                    id = "milestone_first_talk",
                    name = "First Talk Ready",
                    requiredSkillIds = listOf("skill_message", "skill_structure"),
                    requiredEvidenceCount = 2
                ),
                DevelopmentModuleMilestone(
                    id = "milestone_confident_delivery",
                    name = "Confident Delivery",
                    requiredSkillIds = listOf("skill_vocal", "skill_body", "skill_nerves"),
                    requiredEvidenceCount = 4
                )
            )
        )

        else -> Structure(emptyList(), emptyList(), emptyList())
    }

    private data class Activities(
        val lessons: List<DevelopmentModuleLesson> = emptyList(),
        val exercises: List<DevelopmentModuleExercise> = emptyList(),
        val scenarios: List<DevelopmentModuleScenario> = emptyList(),
        val assessments: List<DevelopmentModuleAssessment> = emptyList(),
        val routines: List<DevelopmentModuleRoutine> = emptyList()
    )

    /**
     * I-spec §6 acceptance content for the Public Speaking Studio template.
     * Other templates ship structure only; their activity authoring arrives
     * with the full Studio builder (EXT-T8).
     */
    private fun activitiesFor(templateId: String): Activities {
        if (templateId != TEMPLATE_PUBLIC_SPEAKING) return Activities()
        return Activities(
            lessons = publicSpeakingLessons(),
            exercises = publicSpeakingExercises(),
            scenarios = publicSpeakingScenarios(),
            assessments = listOf(
                DevelopmentModuleAssessment(
                    id = "assessment_baseline",
                    title = "Speaking Confidence Baseline",
                    kind = "baseline",
                    scales = listOf(
                        DevelopmentModuleAssessmentScale("scale_clarity", "Message clarity"),
                        DevelopmentModuleAssessmentScale("scale_calm", "Calm under attention"),
                        DevelopmentModuleAssessmentScale("scale_delivery", "Vocal & body delivery")
                    )
                ),
                DevelopmentModuleAssessment(
                    id = "assessment_weekly",
                    title = "Weekly Speaking Check-in",
                    kind = "periodic",
                    scales = listOf(
                        DevelopmentModuleAssessmentScale("scale_clarity", "Message clarity"),
                        DevelopmentModuleAssessmentScale("scale_calm", "Calm under attention"),
                        DevelopmentModuleAssessmentScale("scale_delivery", "Vocal & body delivery")
                    )
                )
            ),
            routines = listOf(
                DevelopmentModuleRoutine(
                    id = "routine_weekly_practice",
                    title = "Weekly Speaking Practice",
                    cue = "After the weekly review, run one 20-minute speaking loop.",
                    timesPerWeek = 3,
                    durationMinutes = 20
                )
            )
        )
    }

    private fun publicSpeakingLessons(): List<DevelopmentModuleLesson> = listOf(
        DevelopmentModuleLesson("lesson_1", "What Makes a Talk Worth Hearing",
            "A good talk gives the listener one clear thing they can use. Before writing slides, finish the sentence: 'After this, the audience will…'. Everything that does not serve that outcome is optional.",
            durationMinutes = 8, skillId = "skill_message"),
        DevelopmentModuleLesson("lesson_2", "One Core Message",
            "Compress your idea into a single sentence of about 12 words. Test it on a friend. If they can repeat it back accurately, the message is ready; if not, simplify again.",
            durationMinutes = 10, skillId = "skill_message"),
        DevelopmentModuleLesson("lesson_3", "Open and Close That Stick",
            "Open with a concrete moment, question or surprising fact — not an apology or agenda. Close by returning to the core message and giving one specific next step.",
            durationMinutes = 12, skillId = "skill_structure"),
        DevelopmentModuleLesson("lesson_4", "Story Structure for Short Talks",
            "Use a simple arc: context, tension, discovery, change. One story beats three abstract points. Keep the story short enough that every sentence moves the arc forward.",
            durationMinutes = 12, skillId = "skill_structure"),
        DevelopmentModuleLesson("lesson_5", "Pace, Pause and Emphasis",
            "Nerves speed you up. Deliberately slow the opening minute. Pause for one full breath before and after your key line; silence signals confidence and gives listeners time.",
            durationMinutes = 9, skillId = "skill_vocal"),
        DevelopmentModuleLesson("lesson_6", "Eye Contact and Open Gesture",
            "Look at one friendly face per thought, then move to another. Let your hands rest open at waist level and gesture naturally from the shoulder. Avoid folded arms and pocket jingle.",
            durationMinutes = 8, skillId = "skill_body"),
        DevelopmentModuleLesson("lesson_7", "Working With Nerves",
            "Adrenaline is energy, not evidence of failure. Breathe out longer than you breathe in, feel your feet, and reframe symptoms as readiness. Most nervousness is invisible to the audience.",
            durationMinutes = 10, skillId = "skill_nerves"),
        DevelopmentModuleLesson("lesson_8", "Practice Loops and Feedback",
            "Practice in short loops: speak one section, record it, note one improvement, repeat. Full run-throughs build confidence; section loops build skill. Seek one specific piece of feedback, not a verdict.",
            durationMinutes = 15, skillId = "skill_practice")
    )

    private fun publicSpeakingExercises(): List<DevelopmentModuleExercise> = listOf(
        DevelopmentModuleExercise(
            id = "exercise_1",
            title = "Choose the strongest core message",
            kind = "choice",
            prompt = "Which core message is strongest for a 5-minute talk about morning routines?",
            options = listOf(
                DevelopmentModuleActivityOption("o1", "Everything about my morning from 5 AM to noon.", false),
                DevelopmentModuleActivityOption("o2", "One small morning habit that reliably lowers stress.", true),
                DevelopmentModuleActivityOption("o3", "Why mornings are better than evenings in general.", false)
            ),
            explanation = "A single, specific, useful idea fits a short talk; broad topics cannot be served well in five minutes.",
            skillId = "skill_message"
        ),
        DevelopmentModuleExercise(
            id = "exercise_2",
            title = "Use a pause on purpose",
            kind = "choice",
            prompt = "When is a pause most useful during a talk?",
            options = listOf(
                DevelopmentModuleActivityOption("o1", "Whenever you forget a line, to hide it.", false),
                DevelopmentModuleActivityOption("o2", "Just before and after the key message, to emphasize it.", true),
                DevelopmentModuleActivityOption("o3", "Only while changing slides.", false)
            ),
            explanation = "Deliberate pauses frame the important idea and give the audience time to absorb it.",
            skillId = "skill_vocal"
        ),
        DevelopmentModuleExercise(
            id = "exercise_3",
            title = "Reframe pre-talk nerves",
            kind = "choice",
            prompt = "What is the most helpful response to a racing heart before speaking?",
            options = listOf(
                DevelopmentModuleActivityOption("o1", "Rush through the opening to get it over with.", false),
                DevelopmentModuleActivityOption("o2", "Skip the talk if possible.", false),
                DevelopmentModuleActivityOption("o3", "Slow the exhale, feel the feet, and treat the energy as readiness.", true)
            ),
            explanation = "Longer exhales and grounding reduce the stress response; adrenaline itself is normal and mostly invisible.",
            skillId = "skill_nerves"
        ),
        DevelopmentModuleExercise(
            id = "exercise_4",
            title = "Plan an effective practice loop",
            kind = "choice",
            prompt = "Which practice method improves a specific section fastest?",
            options = listOf(
                DevelopmentModuleActivityOption("o1", "Rehearse the entire talk once, quickly, on the day.", false),
                DevelopmentModuleActivityOption("o2", "Repeat one section, record it, and change one thing each loop.", true),
                DevelopmentModuleActivityOption("o3", "Read the slides silently several times.", false)
            ),
            explanation = "Short recorded loops with one adjustment target the skill directly; silent reading does not train delivery.",
            skillId = "skill_practice"
        )
    )

    private fun publicSpeakingScenarios(): List<DevelopmentModuleScenario> = listOf(
        DevelopmentModuleScenario(
            id = "scenario_question",
            title = "The Unexpected Question",
            turns = listOf(
                DevelopmentModuleScenarioTurn(
                    id = "turn_1",
                    prompt = "After your talk, someone asks a detailed question you cannot answer. What do you say?",
                    options = listOf(
                        DevelopmentModuleActivityOption("q1a", "Invent a confident answer so the room trusts you.", false, "try_again"),
                        DevelopmentModuleActivityOption("q1b", "Acknowledge the limit, share what you do know, and offer to follow up.", true, "strong"),
                        DevelopmentModuleActivityOption("q1c", "Change the subject back to your slides.", false, "okay")
                    )
                )
            )
        ),
        DevelopmentModuleScenario(
            id = "scenario_blank_mind",
            title = "Going Blank Mid-Talk",
            turns = listOf(
                DevelopmentModuleScenarioTurn(
                    id = "turn_1",
                    prompt = "Mid-sentence, your mind goes blank. What is the best recovery?",
                    options = listOf(
                        DevelopmentModuleActivityOption("b1a", "Apologize repeatedly and speed through the rest.", false, "try_again"),
                        DevelopmentModuleActivityOption("b1b", "Pause, breathe, restate your last point, and continue from the outline.", true, "strong"),
                        DevelopmentModuleActivityOption("b1c", "Ask the audience if anyone remembers the next slide.", false, "okay")
                    )
                )
            )
        )
    )

    private const val LANDING_SCREEN_ID = "landing"
}
