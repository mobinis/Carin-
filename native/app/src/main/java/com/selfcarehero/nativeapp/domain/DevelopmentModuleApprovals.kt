package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleRoutine

/**
 * PDM-T4: a module's *proposal* to create one canonical Cairn record. The
 * module never writes canonical state directly; the proposal sits in the
 * host's pending queue until the user explicitly approves or declines it.
 */
data class PendingDevelopmentModuleAction(
    val actionId: String,
    val pluginId: String,
    val pluginName: String,
    val actionType: String,
    val capabilityId: String,
    val title: String,
    val summary: String,
    val params: Map<String, String> = emptyMap()
)

/** Result of applying an approved proposal to canonical state. */
data class DevelopmentModuleApprovalCommit(
    val state: AppState,
    val createdId: String,
    val linkSurface: String,
    val toast: String
)

/**
 * Pure proposal builder + canonical commit engine for development modules.
 * Follows the V2 pending-action precedence (explicit approval, duration
 * coercion 5..480, namespaced ids) without touching canonical data until the
 * host calls [commit] from an approve handler.
 */
object DevelopmentModuleApprovals {
    const val ACTION_CREATE_TIME_BLOCK = "create_timeblock"
    const val ACTION_ADD_LEARNING = "add_learning"
    const val ACTION_CAPTURE_VAULT_NOTE = "create_vault_note"

    const val CAPABILITY_PLAN_WRITE = "cairn.write.tasks_timeblocks"
    const val CAPABILITY_LEARNING_WRITE = "cairn.write.learning"
    const val CAPABILITY_VAULT_WRITE = "cairn.write.vault_notes"

    const val SURFACE_TIME_BLOCK = "plan.timeblock"
    const val SURFACE_LEARNED_ITEM = "learn.resource"
    const val SURFACE_VAULT_NOTE = "vault.note"

    const val DEFAULT_TIME_BLOCK_START = "09:00"
    const val MAX_TAKEAWAY_CHARS = 600
    const val MAX_VAULT_NOTE_CHARS = 1200

    /** Deterministic id per (module, proposal type, source item) to prevent duplicate queue entries. */
    fun actionIdFor(pluginId: String, actionType: String, sourceKey: String): String =
        "devmod_${sanitize(pluginId)}_${sanitize(actionType)}_${sanitize(sourceKey)}"

    /** Runtime-state marker recording that [actionId] was approved; value is the created canonical id. */
    fun doneMarkerKey(actionId: String): String = "done_${actionId.trim()}"

    /** True when module runtime variables show [actionId] was already approved. */
    fun isActionDone(variables: Map<String, String>, actionId: String): Boolean =
        !variables[doneMarkerKey(actionId)].isNullOrBlank()

    fun proposeRoutineTimeBlock(
        pluginId: String,
        pluginName: String,
        routine: DevelopmentModuleRoutine
    ): PendingDevelopmentModuleAction? {
        val cleanId = pluginId.trim()
        val cleanName = pluginName.trim()
        val cleanRoutineId = routine.id.trim()
        if (cleanId.isEmpty() || cleanName.isEmpty() || cleanRoutineId.isEmpty()) return null
        val title = "Practice · ${routine.title.trim().ifBlank { "Module routine" }}".take(80)
        val duration = routine.durationMinutes.coerceIn(5, 480)
        val actionId = actionIdFor(cleanId, ACTION_CREATE_TIME_BLOCK, cleanRoutineId)
        return PendingDevelopmentModuleAction(
            actionId = actionId,
            pluginId = cleanId,
            pluginName = cleanName,
            actionType = ACTION_CREATE_TIME_BLOCK,
            capabilityId = CAPABILITY_PLAN_WRITE,
            title = title,
            summary = "Add a $duration-min Plan time block '$title' ($cleanName). Nothing is written until you approve.",
            params = mapOf(
                "title" to title,
                "durationMinutes" to duration.toString(),
                "routineId" to cleanRoutineId,
                "moduleName" to cleanName
            )
        )
    }

    fun proposeLessonLearning(
        pluginId: String,
        pluginName: String,
        lesson: DevelopmentModuleLesson
    ): PendingDevelopmentModuleAction? {
        val cleanId = pluginId.trim()
        val cleanName = pluginName.trim()
        val cleanLessonId = lesson.id.trim()
        if (cleanId.isEmpty() || cleanName.isEmpty() || cleanLessonId.isEmpty()) return null
        val title = lesson.title.trim().ifBlank { "Module lesson" }.take(120)
        val actionId = actionIdFor(cleanId, ACTION_ADD_LEARNING, cleanLessonId)
        return PendingDevelopmentModuleAction(
            actionId = actionId,
            pluginId = cleanId,
            pluginName = cleanName,
            actionType = ACTION_ADD_LEARNING,
            capabilityId = CAPABILITY_LEARNING_WRITE,
            title = title,
            summary = "Save '$title' to Learn as a Thing Learned from $cleanName. Nothing is written until you approve.",
            params = mapOf(
                "title" to title,
                "takeaway" to lesson.body.trim().take(MAX_TAKEAWAY_CHARS),
                "lessonId" to cleanLessonId,
                "moduleName" to cleanName
            )
        )
    }

    /**
     * Proposal to save a module reflection/note as a canonical Vault capture.
     * Only offered called by an explicit user action; the note text is shown
     * for approval before anything enters canonical state.
     */
    fun proposeVaultCapture(
        pluginId: String,
        pluginName: String,
        sourceId: String,
        title: String,
        text: String
    ): PendingDevelopmentModuleAction? {
        val cleanId = pluginId.trim()
        val cleanName = pluginName.trim()
        val cleanSource = sourceId.trim()
        val body = text.trim().take(MAX_VAULT_NOTE_CHARS)
        if (cleanId.isEmpty() || cleanName.isEmpty() || cleanSource.isEmpty() || body.isBlank()) return null
        val cleanTitle = title.trim().ifBlank { "Module note" }.take(120)
        val actionId = actionIdFor(cleanId, ACTION_CAPTURE_VAULT_NOTE, cleanSource)
        return PendingDevelopmentModuleAction(
            actionId = actionId,
            pluginId = cleanId,
            pluginName = cleanName,
            actionType = ACTION_CAPTURE_VAULT_NOTE,
            capabilityId = CAPABILITY_VAULT_WRITE,
            title = cleanTitle,
            summary = "Save a Vault capture '$cleanTitle' from $cleanName. Nothing is written until you approve.",
            params = mapOf(
                "title" to cleanTitle,
                "text" to body,
                "sourceId" to cleanSource,
                "moduleName" to cleanName
            )
        )
    }

    /**
     * Applies an approved proposal to canonical [state]. Returns null for
     * unknown/incomplete actions so callers keep state untouched.
     */
    fun commit(
        action: PendingDevelopmentModuleAction,
        state: AppState,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): DevelopmentModuleApprovalCommit? {
        val moduleName = action.pluginName.trim().ifBlank { "Development module" }
        val title = action.title.trim()
        return when (action.actionType) {
            ACTION_CREATE_TIME_BLOCK -> {
                val blockTitle = title.ifBlank { "$moduleName Session" }
                val duration = (action.params["durationMinutes"]?.toIntOrNull() ?: 30).coerceIn(5, 480)
                val block = TimeBlockTask(
                    id = DateTimeUtils.nextUniqueId("tb_devmod", nowMs),
                    title = blockTitle,
                    category = "practice",
                    estimatedDurationMinutes = duration,
                    actualDurationMinutes = duration,
                    scheduledTime = DEFAULT_TIME_BLOCK_START,
                    date = todayStr,
                    completed = false,
                    inTimeline = true,
                    status = "scheduled",
                    linkedEntityType = "dev_module",
                    linkedEntityId = action.pluginId
                )
                DevelopmentModuleApprovalCommit(
                    state = state.copy(timeBlocks = state.timeBlocks.orEmpty() + block),
                    createdId = block.id,
                    linkSurface = SURFACE_TIME_BLOCK,
                    toast = "Added time block '$blockTitle' from $moduleName"
                )
            }
            ACTION_ADD_LEARNING -> {
                val itemTitle = title.ifBlank { "Study Note" }
                val item = LearnedItem(
                    id = DateTimeUtils.nextUniqueId("lrn_devmod", nowMs),
                    title = itemTitle,
                    takeaway = action.params["takeaway"].orEmpty().trim().take(MAX_TAKEAWAY_CHARS),
                    sourceTitle = moduleName,
                    sourceContext = "development_module",
                    sourceType = "development_module",
                    nextReviewDate = todayStr,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                DevelopmentModuleApprovalCommit(
                    state = state.copy(learnedItems = state.learnedItems.orEmpty() + item),
                    createdId = item.id,
                    linkSurface = SURFACE_LEARNED_ITEM,
                    toast = "Saved learning record '$itemTitle'"
                )
            }
            ACTION_CAPTURE_VAULT_NOTE -> {
                val body = action.params["text"].orEmpty().trim().take(MAX_VAULT_NOTE_CHARS)
                if (body.isBlank()) return null
                val capture = CaptureRecord(
                    id = DateTimeUtils.nextUniqueId("cap_devmod", nowMs),
                    text = body,
                    kindHint = "note",
                    status = "inbox",
                    sourceSurface = "development_module",
                    createdDateStr = todayStr,
                    createdAtMs = nowMs,
                    updatedAtMs = nowMs
                )
                DevelopmentModuleApprovalCommit(
                    state = state.copy(captureInbox = state.captureInbox.orEmpty() + capture),
                    createdId = capture.id,
                    linkSurface = SURFACE_VAULT_NOTE,
                    toast = "Captured note in Vault"
                )
            }
            else -> null
        }
    }

    /** Runtime variables to persist after [commit]: hides the action and records the link. */
    fun runtimeVariablesForCommit(
        action: PendingDevelopmentModuleAction,
        createdId: String,
        linkSurface: String
    ): Map<String, String> {
        val linkKey = DevelopmentModuleCanonicalLinks.runtimeLinkVariableKey(linkSurface, createdId)
            ?: return mapOf(doneMarkerKey(action.actionId) to createdId)
        return mapOf(
            doneMarkerKey(action.actionId) to createdId,
            linkKey to "1"
        )
    }

    /** True when this routine's Plan block proposal was already approved. */
    fun isRoutineAlreadyScheduled(
        pluginId: String,
        routine: DevelopmentModuleRoutine,
        variables: Map<String, String>
    ): Boolean {
        if (routine.id.isBlank()) return false
        val actionId = actionIdFor(pluginId.trim(), ACTION_CREATE_TIME_BLOCK, routine.id.trim())
        return isActionDone(variables, actionId)
    }

    /** True when this lesson's "Save to Recall" proposal was already approved. */
    fun isLessonAlreadySaved(
        pluginId: String,
        lesson: DevelopmentModuleLesson,
        variables: Map<String, String>
    ): Boolean {
        if (lesson.id.isBlank()) return false
        val actionId = actionIdFor(pluginId.trim(), ACTION_ADD_LEARNING, lesson.id.trim())
        return isActionDone(variables, actionId)
    }

    /** True when this module note/exercise reflection was already approved into Vault. */
    fun isNoteAlreadyCaptured(
        pluginId: String,
        sourceId: String,
        variables: Map<String, String>
    ): Boolean {
        if (sourceId.isBlank()) return false
        val actionId = actionIdFor(pluginId.trim(), ACTION_CAPTURE_VAULT_NOTE, sourceId.trim())
        return isActionDone(variables, actionId)
    }

    private fun sanitize(raw: String): String = raw.trim()
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(40)
        .ifBlank { "item" }
}
