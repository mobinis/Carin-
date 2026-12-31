package com.selfcarehero.nativeapp.domain

import java.time.LocalDate
import java.util.Locale

/**
 * Pure Kotlin Phase 7 Cross-Space Integration Engine (TASK-0010 / PDF §§3.3–3.6, §§6.1–6.7, §7, §7.1, §10.3).
 *
 * Guarantees:
 * - Zero Android framework dependencies (fast deterministic JVM unit tests).
 * - Zero shadow databases or cloned records: every cross-space check reads canonical IDs directly from `AppState`
 *   and live journal companion state.
 * - Explicit typed cross-space reference validation before link creation (compulsory because Room v5 has 0 SQL FKs).
 * - Non-destructive edge deletion and target archival/deletion handling ("Linked item unavailable" / "Archived").
 * - Source-owned notification redaction (lock-screen & private reflection lock) and parent/sub-block alert dedup.
 * - Universal Create idempotency & canonical workspace routing.
 * - Vault cross-space exploration return context (`VaultReturnContext`) preserving section, focused node, depth & filters.
 */
enum class SpaceOwner(
    val id: String,
    val label: String
) {
    HOME("home", "Home"),
    PLAN("plan", "Plan"),
    LEARN("learn", "Learn"),
    VAULT("vault", "Vault"),
    YOU("you", "You");

    companion object {
        fun fromId(raw: String?): SpaceOwner? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class CrossSpaceTargetKind(
    val id: String,
    val owner: SpaceOwner,
    val label: String
) {
    TASK("task", SpaceOwner.PLAN, "Task"),
    TIME_BLOCK("time_block", SpaceOwner.PLAN, "Time Block"),
    GOAL("goal", SpaceOwner.YOU, "Goal"),
    ROADMAP_PROJECT("roadmap_project", SpaceOwner.PLAN, "Project"),
    LIFE_SYSTEM("life_system", SpaceOwner.PLAN, "Life System"),
    LEARN_PATH_DOMAIN("learn_domain", SpaceOwner.LEARN, "Learning Path"),
    LEARN_LESSON("learn_lesson", SpaceOwner.LEARN, "Lesson"),
    LEARNED_ITEM("learned_item", SpaceOwner.VAULT, "Thing Learned"),
    FIELDBOOK_GUIDE("fieldbook", SpaceOwner.VAULT, "Fieldbook Guide"),
    CURATED_RESOURCE("curated_resource", SpaceOwner.VAULT, "Vault Resource"),
    RESEARCH_PACK("research_pack", SpaceOwner.VAULT, "Research Pack"),
    BOOK_RESOURCE("book", SpaceOwner.LEARN, "Book"),
    MIND_MAP_NODE("node", SpaceOwner.VAULT, "Knowledge Map Node"),
    JOURNAL_ENTRY("journal", SpaceOwner.YOU, "Reflection"),
    CARE_ROUTINE("care_routine", SpaceOwner.YOU, "Care Routine"),
    GROWTH_EVIDENCE("growth_evidence", SpaceOwner.YOU, "Growth Evidence"),
    /** PDM-T4: user-created development module linked by id from other spaces. */
    DEV_MODULE("dev_module", SpaceOwner.YOU, "Development Module");

    companion object {
        fun fromId(raw: String?): CrossSpaceTargetKind? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class CrossSpaceRefResolutionStatus {
    VALID,
    ARCHIVED_READABLE,
    MISSING_UNAVAILABLE,
    PRIVACY_RESTRICTED
}

data class CrossSpaceTargetResolution(
    val kind: CrossSpaceTargetKind,
    val targetId: String,
    val status: CrossSpaceRefResolutionStatus,
    val displayTitle: String,
    val statusBadge: String?,
    val owner: SpaceOwner
) {
    val existsInStore: Boolean
        get() = status == CrossSpaceRefResolutionStatus.VALID ||
            status == CrossSpaceRefResolutionStatus.ARCHIVED_READABLE ||
            status == CrossSpaceRefResolutionStatus.PRIVACY_RESTRICTED
}

data class CrossSpaceLinkValidation(
    val allowed: Boolean,
    val reason: String
)

/**
 * Read-only projection of an installed development module used by the
 * cross-space resolver. Modules stay owned by the extension store; this is
 * only the shape the resolver needs for by-id references.
 */
data class CrossSpaceDevelopmentModule(
    val id: String,
    val name: String,
    val archived: Boolean = false,
    val hidden: Boolean = false,
    val enabled: Boolean = true
)

data class VaultLinkedDestination(
    val id: String,
    val kind: CrossSpaceTargetKind,
    val owner: SpaceOwner,
    val title: String,
    val subtitle: String,
    val actionKind: GlobalSearchActionKind,
    val targetId: String,
    val secondaryId: String? = null,
    val isArchived: Boolean = false
)

data class VaultReturnContext(
    val sectionId: String = VaultSection.OVERVIEW.id,
    val focusedNodeId: String? = null,
    val showFullNetwork: Boolean = false,
    val neighborhoodDepth: Int = 1,
    val mapQuery: String = "",
    val connectionQuery: String = "",
    val connectionProvenanceId: String? = null,
    val resourceQuery: String = ""
)

data class UniversalCreateRoutePlan(
    val canonicalKind: String,
    val canonicalOwner: SpaceOwner,
    val ownerSurfaceLabel: String,
    val dedupKey: String
)

data class OfflineConflictCheckResult(
    val hasConflict: Boolean,
    val recordId: String,
    val recordType: String,
    val localBaseUpdatedAtMs: Long,
    val remoteUpdatedAtMs: Long,
    val summary: String
)

object CrossSpaceIntegrationEngine {

    private val SENSITIVE_NOTIFICATION_CATEGORIES = setOf(
        "journal",
        "reflect",
        "reflection",
        "urge",
        "urge_surfing",
        "private_reflection",
        "weekly_review"
    )

    fun inferWorkspaceOwner(actionKind: GlobalSearchActionKind): SpaceOwner = when (actionKind) {
        GlobalSearchActionKind.OPEN_PLAN_TASKS,
        GlobalSearchActionKind.OPEN_TIME_BLOCK,
        GlobalSearchActionKind.OPEN_PLAN_GOALS,
        GlobalSearchActionKind.OPEN_PLAN_INITIATIVES,
        GlobalSearchActionKind.OPEN_SYSTEMS,
        GlobalSearchActionKind.QUICK_ADD_TASK -> SpaceOwner.PLAN

        GlobalSearchActionKind.OPEN_PD_DOMAIN,
        GlobalSearchActionKind.OPEN_PD_LESSON,
        GlobalSearchActionKind.OPEN_PD_SCENARIO,
        GlobalSearchActionKind.OPEN_ENGLISH_LESSON,
        GlobalSearchActionKind.OPEN_MONEY_LESSON,
        GlobalSearchActionKind.OPEN_WHOLE_LIFE_DOMAIN,
        GlobalSearchActionKind.OPEN_CLX_PACKAGE,
        GlobalSearchActionKind.OPEN_LIBRARY,
        GlobalSearchActionKind.OPEN_EXPLORATION -> SpaceOwner.LEARN

        GlobalSearchActionKind.OPEN_MINDMAP,
        GlobalSearchActionKind.OPEN_FIELDBOOK,
        GlobalSearchActionKind.OPEN_THINGS_LEARNED,
        GlobalSearchActionKind.OPEN_LIFE_ATLAS,
        GlobalSearchActionKind.OPEN_RESOURCE_CAPTURE,
        GlobalSearchActionKind.OPEN_VAULT_RESOURCES,
        GlobalSearchActionKind.OPEN_VAULT_INBOX -> SpaceOwner.VAULT

        GlobalSearchActionKind.OPEN_MONEY_TAB,
        GlobalSearchActionKind.OPEN_MONEY_VENTURE,
        GlobalSearchActionKind.OPEN_REFLECT,
        GlobalSearchActionKind.OPEN_YOU_CARE,
        GlobalSearchActionKind.OPEN_DEV_MODULE -> SpaceOwner.YOU
    }

    /**
     * Resolves any typed cross-space reference safely across Room v5's 0-FK canonical stores.
     * Respects App Lock journal privacy, marks archived targets honestly without crashing,
     * and returns `MISSING_UNAVAILABLE` if the target was deleted or never existed.
     */
    fun resolveReference(
        state: AppState,
        kind: CrossSpaceTargetKind,
        targetId: String,
        journalRecords: List<JournalHubRecord> = emptyList(),
        isUnlocked: Boolean = false,
        developmentModules: List<CrossSpaceDevelopmentModule> = emptyList()
    ): CrossSpaceTargetResolution {
        val cleanId = targetId.trim()
        if (cleanId.isEmpty()) {
            return CrossSpaceTargetResolution(
                kind = kind,
                targetId = targetId,
                status = CrossSpaceRefResolutionStatus.MISSING_UNAVAILABLE,
                displayTitle = "Linked ${kind.label.lowercase(Locale.ROOT)} unavailable",
                statusBadge = "Unavailable",
                owner = kind.owner
            )
        }

        return when (kind) {
            CrossSpaceTargetKind.TASK -> {
                val task = state.connectedTasks.orEmpty().firstOrNull { it.id == cleanId }
                if (task == null) missing(kind, cleanId)
                else if (task.status.equals("archived", ignoreCase = true)) {
                    archived(kind, cleanId, task.title)
                } else {
                    valid(kind, cleanId, task.title, task.status.replace('_', ' ').replaceFirstChar { it.uppercase() })
                }
            }
            CrossSpaceTargetKind.TIME_BLOCK -> {
                val tb = state.timeBlocks.orEmpty().firstOrNull { it.id == cleanId }
                    ?: TimeBlockingEngine.syncTimeBlockingFromAppState(state).tasks.firstOrNull { it.id == cleanId }
                if (tb == null) missing(kind, cleanId)
                else if (tb.status.equals("retired", ignoreCase = true) || tb.status.equals("cancelled", ignoreCase = true)) {
                    archived(kind, cleanId, tb.title)
                } else {
                    valid(kind, cleanId, tb.title, if (tb.completed) "Completed" else tb.scheduledTime.ifBlank { "Scheduled" })
                }
            }
            CrossSpaceTargetKind.GOAL -> {
                val goal = state.connectedGoals.orEmpty().firstOrNull { it.id == cleanId }
                val rg = state.roadmapGoals.firstOrNull { it.id == cleanId }
                when {
                    goal != null && goal.status.equals("archived", ignoreCase = true) -> archived(kind, cleanId, goal.title)
                    goal != null -> valid(kind, cleanId, goal.title, "${goal.progressPercent}%")
                    rg != null && rg.status.equals("archived", ignoreCase = true) -> archived(kind, cleanId, rg.title)
                    rg != null -> valid(kind, cleanId, rg.title, rg.status.replaceFirstChar { it.uppercase() })
                    else -> missing(kind, cleanId)
                }
            }
            CrossSpaceTargetKind.ROADMAP_PROJECT -> {
                val rg = state.roadmapGoals.firstOrNull { it.id == cleanId }
                when {
                    rg == null -> missing(kind, cleanId)
                    rg.status.equals("archived", ignoreCase = true) -> archived(kind, cleanId, rg.title)
                    else -> valid(kind, cleanId, rg.title, rg.status.replaceFirstChar { it.uppercase() })
                }
            }
            CrossSpaceTargetKind.LIFE_SYSTEM -> {
                val sys = state.systems.orEmpty().firstOrNull { it.id == cleanId }
                when {
                    sys == null -> missing(kind, cleanId)
                    sys.status.equals("archived", ignoreCase = true) -> archived(kind, cleanId, sys.name)
                    else -> valid(kind, cleanId, sys.name, sys.status.replaceFirstChar { it.uppercase() })
                }
            }
            CrossSpaceTargetKind.LEARN_PATH_DOMAIN -> {
                val pd = PersonalDevelopmentCurriculumCatalog.domainById(cleanId)
                val wl = WholeLifeDomainCatalog.DOMAINS.firstOrNull { it.id == cleanId }
                when {
                    pd != null -> valid(kind, cleanId, pd.title, "Path")
                    wl != null -> valid(kind, cleanId, wl.title, "Domain")
                    else -> missing(kind, cleanId)
                }
            }
            CrossSpaceTargetKind.LEARN_LESSON -> {
                val pdLesson = PersonalDevelopmentCurriculumCatalog.lessonById(cleanId)
                val engLesson = EnglishFlagshipCurriculumCatalog.orderedLessons().firstOrNull { it.id == cleanId }
                val moneyLesson = MoneyPillarCurriculumCatalog.lessons.firstOrNull { it.id == cleanId }
                when {
                    pdLesson != null -> valid(kind, cleanId, pdLesson.title, "Lesson")
                    engLesson != null -> valid(kind, cleanId, engLesson.title, "English")
                    moneyLesson != null -> valid(kind, cleanId, moneyLesson.title, "Money")
                    else -> missing(kind, cleanId)
                }
            }
            CrossSpaceTargetKind.LEARNED_ITEM -> {
                val item = state.learnedItems.orEmpty().firstOrNull { it.id == cleanId }
                if (item == null) missing(kind, cleanId) else valid(kind, cleanId, item.title, item.masteryLevel)
            }
            CrossSpaceTargetKind.FIELDBOOK_GUIDE -> {
                val guide = state.fieldbookGuides.orEmpty().firstOrNull { it.id == cleanId }
                when {
                    guide == null -> missing(kind, cleanId)
                    guide.archived -> archived(kind, cleanId, guide.title)
                    else -> valid(kind, cleanId, guide.title, if (guide.pinned) "Pinned" else "Guide")
                }
            }
            CrossSpaceTargetKind.CURATED_RESOURCE -> {
                val res = state.curatedLibrary?.resources.orEmpty().firstOrNull { it.id == cleanId }
                when {
                    res == null -> missing(kind, cleanId)
                    res.archived -> archived(kind, cleanId, res.title)
                    else -> valid(kind, cleanId, res.title, res.status.replace('_', ' '))
                }
            }
            CrossSpaceTargetKind.RESEARCH_PACK -> {
                val pack = state.curatedLibrary?.researchPacks.orEmpty().firstOrNull { it.id == cleanId }
                when {
                    pack == null -> missing(kind, cleanId)
                    pack.archived -> archived(kind, cleanId, pack.title)
                    else -> valid(kind, cleanId, pack.title, "${pack.references.size} refs")
                }
            }
            CrossSpaceTargetKind.BOOK_RESOURCE -> {
                val book = state.bookResources.firstOrNull { it.id == cleanId }
                if (book == null) missing(kind, cleanId) else valid(kind, cleanId, book.title, book.status)
            }
            CrossSpaceTargetKind.MIND_MAP_NODE -> {
                val node = state.nodes.firstOrNull { it.id == cleanId }
                when {
                    node == null -> missing(kind, cleanId)
                    MindMapEngine.isArchived(node) -> archived(kind, cleanId, node.n)
                    else -> valid(kind, cleanId, node.n, node.nature)
                }
            }
            CrossSpaceTargetKind.JOURNAL_ENTRY -> {
                val isJournalLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked
                val rawEntry = state.jr.firstOrNull { it.id == cleanId }
                val rec = journalRecords.firstOrNull { it.entry.id == cleanId }
                val isDeleted = rec?.metadata?.deletedAtMs != null
                when {
                    rawEntry == null && rec == null -> missing(kind, cleanId)
                    isDeleted -> missing(kind, cleanId)
                    isJournalLocked -> CrossSpaceTargetResolution(
                        kind = kind,
                        targetId = cleanId,
                        status = CrossSpaceRefResolutionStatus.PRIVACY_RESTRICTED,
                        displayTitle = "Private reflection (locked)",
                        statusBadge = "Locked",
                        owner = SpaceOwner.YOU
                    )
                    rec?.metadata?.archived == true -> archived(kind, cleanId, rec.metadata.title.ifBlank { "Reflection (${rec.entry.d})" })
                    else -> {
                        val safeTitle = rec?.metadata?.title?.trim()?.takeIf { it.isNotBlank() }
                            ?: "Reflection · ${rawEntry?.d ?: rec?.entry?.d.orEmpty()}"
                        valid(kind, cleanId, safeTitle, "Private")
                    }
                }
            }
            CrossSpaceTargetKind.CARE_ROUTINE -> {
                val routines = YouSanctuaryStudioEngine.readCareState(state).routines
                val routine = routines.firstOrNull { it.id == cleanId }
                if (routine == null) missing(kind, cleanId)
                else valid(kind, cleanId, routine.title, routine.status.replace('_', ' '))
            }
            CrossSpaceTargetKind.GROWTH_EVIDENCE -> {
                val summary = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(
                    state = state,
                    isUnlocked = isUnlocked
                )
                val match = summary.entriesByType.values.flatten()
                    .firstOrNull { it.id == cleanId }
                if (match == null) missing(kind, cleanId) else valid(kind, cleanId, match.title, match.type.label)
            }
            CrossSpaceTargetKind.DEV_MODULE -> {
                val module = developmentModules.firstOrNull { it.id == cleanId }
                when {
                    module == null -> missing(kind, cleanId)
                    module.archived -> archived(kind, cleanId, module.name)
                    module.hidden -> valid(kind, cleanId, module.name, "Hidden")
                    else -> valid(kind, cleanId, module.name, if (module.enabled) "Active" else "Paused")
                }
            }
        }
    }

    private fun valid(kind: CrossSpaceTargetKind, id: String, title: String, badge: String?): CrossSpaceTargetResolution =
        CrossSpaceTargetResolution(
            kind = kind,
            targetId = id,
            status = CrossSpaceRefResolutionStatus.VALID,
            displayTitle = title.ifBlank { kind.label },
            statusBadge = badge?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
            owner = kind.owner
        )

    private fun archived(kind: CrossSpaceTargetKind, id: String, title: String): CrossSpaceTargetResolution =
        CrossSpaceTargetResolution(
            kind = kind,
            targetId = id,
            status = CrossSpaceRefResolutionStatus.ARCHIVED_READABLE,
            displayTitle = title.ifBlank { kind.label },
            statusBadge = "Archived",
            owner = kind.owner
        )

    private fun missing(kind: CrossSpaceTargetKind, id: String): CrossSpaceTargetResolution =
        CrossSpaceTargetResolution(
            kind = kind,
            targetId = id,
            status = CrossSpaceRefResolutionStatus.MISSING_UNAVAILABLE,
            displayTitle = "Linked ${kind.label.lowercase(Locale.ROOT)} unavailable",
            statusBadge = "Unavailable",
            owner = kind.owner
        )

    /**
     * Validates a cross-space relationship before creating it (`PDF §7.1`):
     * - Prevents self-links
     * - Rejects unknown target types
     * - Verifies both endpoints exist in canonical AppState
     * - Prevents duplicate edges
     */
    fun validateCrossSpaceLinkCreation(
        state: AppState,
        sourceKind: CrossSpaceTargetKind,
        sourceId: String,
        targetKindRaw: String,
        targetId: String,
        existingLinks: List<Pair<String, String>> = emptyList(),
        journalRecords: List<JournalHubRecord> = emptyList(),
        isUnlocked: Boolean = false,
        developmentModules: List<CrossSpaceDevelopmentModule> = emptyList()
    ): CrossSpaceLinkValidation {
        val cleanSourceId = sourceId.trim()
        val cleanTargetId = targetId.trim()
        if (cleanSourceId.isEmpty() || cleanTargetId.isEmpty()) {
            return CrossSpaceLinkValidation(false, "Both source and target IDs are required.")
        }
        val targetKind = CrossSpaceTargetKind.fromId(targetKindRaw)
            ?: return CrossSpaceLinkValidation(false, "Unknown cross-space target type '$targetKindRaw'.")

        if (sourceKind == targetKind && cleanSourceId == cleanTargetId) {
            return CrossSpaceLinkValidation(false, "An item cannot be linked to itself.")
        }

        val srcRes = resolveReference(
            state = state,
            kind = sourceKind,
            targetId = cleanSourceId,
            journalRecords = journalRecords,
            isUnlocked = isUnlocked,
            developmentModules = developmentModules
        )
        if (!srcRes.existsInStore) {
            return CrossSpaceLinkValidation(false, "Source ${sourceKind.label.lowercase(Locale.ROOT)} does not exist.")
        }

        val dstRes = resolveReference(
            state = state,
            kind = targetKind,
            targetId = cleanTargetId,
            journalRecords = journalRecords,
            isUnlocked = isUnlocked,
            developmentModules = developmentModules
        )
        if (!dstRes.existsInStore) {
            return CrossSpaceLinkValidation(false, "Target ${targetKind.label.lowercase(Locale.ROOT)} '$cleanTargetId' does not exist.")
        }

        val duplicateExists = existingLinks.any { (type, id) ->
            type.equals(targetKind.id, ignoreCase = true) && id.trim() == cleanTargetId
        }
        if (duplicateExists) {
            return CrossSpaceLinkValidation(false, "This cross-space connection already exists.")
        }

        return CrossSpaceLinkValidation(true, "Valid cross-space link")
    }

    /**
     * Collects canonical Plan / Learn / You items connected to a focused Vault Knowledge Map node
     * so Journey 6.7 (`Vault -> linked Learn/Plan/You record -> Back`) is directly navigable.
     */
    fun findCrossSpaceLinkedItemsForVaultNode(
        state: AppState,
        nodeId: String
    ): List<VaultLinkedDestination> {
        val cleanId = nodeId.trim()
        if (cleanId.isEmpty()) return emptyList()
        val out = mutableListOf<VaultLinkedDestination>()
        val seenKeys = mutableSetOf<String>()

        state.connectedTasks.orEmpty()
            .filter { it.skillId == cleanId }
            .forEach { task ->
                if (seenKeys.add("task:${task.id}")) {
                    out += VaultLinkedDestination(
                        id = "vlink_task_${task.id}",
                        kind = CrossSpaceTargetKind.TASK,
                        owner = SpaceOwner.PLAN,
                        title = task.title,
                        subtitle = "Plan · Task (${task.status.replace('_', ' ')})",
                        actionKind = GlobalSearchActionKind.OPEN_PLAN_TASKS,
                        targetId = task.id
                    )
                }
            }

        state.timeBlocks.orEmpty()
            .filter { it.linkedEntityId == cleanId || it.linkedSystemId == cleanId }
            .forEach { block ->
                if (seenKeys.add("tb:${block.id}")) {
                    out += VaultLinkedDestination(
                        id = "vlink_tb_${block.id}",
                        kind = CrossSpaceTargetKind.TIME_BLOCK,
                        owner = SpaceOwner.PLAN,
                        title = block.title,
                        subtitle = "Plan · Time Block (${block.date} ${block.scheduledTime})",
                        actionKind = GlobalSearchActionKind.OPEN_TIME_BLOCK,
                        targetId = block.id,
                        secondaryId = block.date
                    )
                }
            }

        state.roadmapGoals
            .filter { it.linkedSkillId == cleanId }
            .forEach { rg ->
                if (seenKeys.add("rg:${rg.id}")) {
                    out += VaultLinkedDestination(
                        id = "vlink_rg_${rg.id}",
                        kind = CrossSpaceTargetKind.ROADMAP_PROJECT,
                        owner = SpaceOwner.PLAN,
                        title = rg.title,
                        subtitle = "Plan · Project (${rg.status})",
                        actionKind = GlobalSearchActionKind.OPEN_PLAN_INITIATIVES,
                        targetId = rg.id,
                        isArchived = rg.status == "archived"
                    )
                }
            }

        state.connectedGoals.orEmpty()
            .filter { it.skillIds.contains(cleanId) }
            .forEach { goal ->
                if (seenKeys.add("goal:${goal.id}")) {
                    out += VaultLinkedDestination(
                        id = "vlink_goal_${goal.id}",
                        kind = CrossSpaceTargetKind.GOAL,
                        owner = SpaceOwner.YOU,
                        title = goal.title,
                        subtitle = "You / Plan · Goal (${goal.progressPercent}%)",
                        actionKind = GlobalSearchActionKind.OPEN_PLAN_GOALS,
                        targetId = goal.id,
                        isArchived = goal.status == "archived"
                    )
                }
            }

        val guideLinkedLearnedIds = state.fieldbookGuides.orEmpty()
            .filter { cleanId in it.linkedSkillIds }
            .flatMap { it.linkedLearnedItemIds }
            .toSet()
        state.learnedItems.orEmpty()
            .filter { learned ->
                learned.id in guideLinkedLearnedIds ||
                    learned.domain == cleanId ||
                    cleanId in learned.tags
            }
            .forEach { learned ->
                if (seenKeys.add("learned:${learned.id}")) {
                    out += VaultLinkedDestination(
                        id = "vlink_learned_${learned.id}",
                        kind = CrossSpaceTargetKind.LEARNED_ITEM,
                        owner = SpaceOwner.LEARN,
                        title = learned.title,
                        subtitle = "Learn / Vault · Thing Learned (${learned.masteryLevel})",
                        actionKind = GlobalSearchActionKind.OPEN_THINGS_LEARNED,
                        targetId = learned.id
                    )
                }
            }

        state.curatedLibrary?.resources.orEmpty()
            .filter { res -> res.linkedEntities.any { it.id == cleanId } }
            .forEach { res ->
                if (seenKeys.add("res:${res.id}")) {
                    out += VaultLinkedDestination(
                        id = "vlink_res_${res.id}",
                        kind = CrossSpaceTargetKind.CURATED_RESOURCE,
                        owner = SpaceOwner.VAULT,
                        title = res.title,
                        subtitle = if (res.archived) "Vault · Archived resource" else "Vault · Saved resource (${res.kind})",
                        actionKind = GlobalSearchActionKind.OPEN_VAULT_RESOURCES,
                        targetId = res.id,
                        secondaryId = "curated_resource",
                        isArchived = res.archived
                    )
                }
            }

        return out
    }

    /**
     * Resolves canonical ownership & deterministic deduplication key for Universal Create (`PDF §3.3`).
     */
    fun planUniversalCreate(
        kind: String,
        title: String,
        categoryOrPillar: String,
        startTime: String,
        dateStr: String
    ): UniversalCreateRoutePlan {
        val cleanKind = kind.trim().lowercase(Locale.ROOT)
        val owner = when (cleanKind) {
            "task", "timeblock", "project", "roadmap" -> SpaceOwner.PLAN
            "learning", "skill" -> SpaceOwner.LEARN
            "inbox", "exploration" -> SpaceOwner.VAULT
            "journal", "goal", "experience", "habit", "reminder" -> SpaceOwner.YOU
            else -> SpaceOwner.VAULT
        }
        val surface = when (cleanKind) {
            "inbox" -> "Vault · Inbox"
            "task" -> "Plan · Tasks"
            "timeblock" -> "Plan · Timeline"
            "project", "roadmap" -> "Plan · Projects"
            "goal" -> "You / Plan · Goals"
            "learning" -> "Learn · Notes"
            "skill", "habit" -> "You · Habits & Skills"
            "journal" -> "You · Reflect"
            "experience" -> "You · Care"
            "reminder" -> "Plan / You · Reminders"
            else -> "${owner.label} · Records"
        }
        val key = listOf(
            cleanKind,
            title.trim().lowercase(Locale.ROOT),
            categoryOrPillar.trim().lowercase(Locale.ROOT),
            startTime.trim(),
            dateStr.trim()
        ).joinToString("|")
        return UniversalCreateRoutePlan(
            canonicalKind = cleanKind,
            canonicalOwner = owner,
            ownerSurfaceLabel = surface,
            dedupKey = key
        )
    }

    fun shouldSuppressDuplicateQuickAdd(
        lastKey: String?,
        lastSubmittedAtMs: Long,
        newKey: String,
        nowMs: Long,
        windowMs: Long = 2_500L
    ): Boolean {
        if (lastKey.isNullOrBlank() || lastSubmittedAtMs <= 0L) return false
        return lastKey == newKey && (nowMs - lastSubmittedAtMs) in 0L..windowMs
    }

    /**
     * Enforces lock-screen and private-reflection redaction on triggered notifications & ongoing alarms (`PDF §3.5`, `§10.3`).
     */
    fun redactNotificationContent(
        title: String,
        message: String,
        sourceType: String,
        category: String,
        pinLockEnabled: Boolean,
        lockJournal: Boolean,
        lockUrges: Boolean,
        isPublicLockScreenSurface: Boolean
    ): Pair<String, String> {
        val normCat = category.trim().lowercase(Locale.ROOT)
        val normSource = sourceType.trim().lowercase(Locale.ROOT)
        val isPrivateContent = normCat in SENSITIVE_NOTIFICATION_CATEGORIES ||
            normSource in SENSITIVE_NOTIFICATION_CATEGORIES

        if (isPublicLockScreenSurface) {
            return "Cairn · Scheduled Reminder" to "Unlock to view details."
        }
        if (isPrivateContent && pinLockEnabled && (lockJournal || lockUrges)) {
            val label = if (normCat.contains("urge") || normSource.contains("urge")) "Support check-in" else "Private reflection prompt"
            return "Cairn · $label" to "Content hidden while App Lock privacy is enabled."
        }
        return title.ifBlank { "Cairn" } to message.ifBlank { "Scheduled check-in." }
    }

    /**
     * Deduplicates simultaneous parent & child sub-block triggers at the same epoch minute
     * so triggering a parent block and its nested sub-block together emits zero duplicate alerts,
     * while preserving distinct sub-block reminders at distinct times.
     */
    fun deduplicateScheduledAlarms(
        alarms: List<ScheduledAlarmInstance>,
        timeBlocks: List<TimeBlockTask>
    ): List<ScheduledAlarmInstance> {
        if (alarms.size <= 1) return alarms
        val blockById = timeBlocks.associateBy { it.id }
        val kept = mutableListOf<ScheduledAlarmInstance>()

        // Index time-block alarms by block ID + minute bucket
        val parentIdsWithSameMinuteAlarm = mutableSetOf<Pair<String, Long>>()
        alarms.forEach { alarm ->
            if (alarm.sourceType == "time_block") {
                val tb = blockById[alarm.sourceId]
                val isTopLevel = tb?.parentRangeId.isNullOrBlank()
                if (isTopLevel) {
                    parentIdsWithSameMinuteAlarm += (alarm.sourceId to (alarm.triggerAtEpochMs / 60_000L))
                }
            }
        }

        val seenExactKeys = HashSet<String>()
        for (alarm in alarms.sortedBy { it.triggerAtEpochMs }) {
            if (!seenExactKeys.add(alarm.uniqueKey)) continue
            if (alarm.sourceType == "time_block") {
                val tb = blockById[alarm.sourceId]
                val parentId = tb?.parentRangeId?.trim().orEmpty()
                if (parentId.isNotEmpty()) {
                    val minuteBucket = alarm.triggerAtEpochMs / 60_000L
                    if ((parentId to minuteBucket) in parentIdsWithSameMinuteAlarm) {
                        // Suppress duplicate simultaneous sub-block notification alongside parent block
                        continue
                    }
                }
            }
            kept += alarm
        }
        return kept
    }

    /**
     * Detects offline edit vs newer remote/companion snapshot conflicts cleanly without silent overwrites (`TASK-0010` Edge Case).
     */
    fun detectOfflineRecordConflict(
        recordId: String,
        recordType: String,
        localBaseUpdatedAtMs: Long,
        localEditedUpdatedAtMs: Long,
        remoteUpdatedAtMs: Long
    ): OfflineConflictCheckResult {
        val hasConflict = remoteUpdatedAtMs > localBaseUpdatedAtMs && localEditedUpdatedAtMs > localBaseUpdatedAtMs
        val summary = if (hasConflict) {
            "Offline edit conflict on $recordType '$recordId': local change and newer update both exist (review before overwriting)."
        } else {
            "No conflict detected."
        }
        return OfflineConflictCheckResult(
            hasConflict = hasConflict,
            recordId = recordId,
            recordType = recordType,
            localBaseUpdatedAtMs = localBaseUpdatedAtMs,
            remoteUpdatedAtMs = remoteUpdatedAtMs,
            summary = summary
        )
    }

    fun isDateInFilter(dateIso: String?, filter: GlobalSearchDateFilter, todayIso: String): Boolean {
        if (filter == GlobalSearchDateFilter.ALL) return true
        val clean = dateIso?.trim()?.takeIf { it.isNotBlank() } ?: return false
        val target = runCatching { LocalDate.parse(clean) }.getOrNull() ?: return false
        val today = runCatching { LocalDate.parse(todayIso) }.getOrNull() ?: return false
        return when (filter) {
            GlobalSearchDateFilter.ALL -> true
            GlobalSearchDateFilter.TODAY -> target == today
            GlobalSearchDateFilter.THIS_WEEK -> !target.isBefore(today) && !target.isAfter(today.plusDays(6))
            GlobalSearchDateFilter.OVERDUE -> target.isBefore(today)
        }
    }
}
