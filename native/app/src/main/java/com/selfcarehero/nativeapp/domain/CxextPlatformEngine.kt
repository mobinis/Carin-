package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

@Serializable
data class CxextActionRule(
    val id: String,
    val triggerLabel: String,
    val op: String,
    val targetKey: String? = null,
    val valueText: String? = null,
    val delta: Int = 1
)

@Serializable
data class CxextManifest(
    val id: String,
    val name: String,
    val summary: String = "",
    val schemaVersion: Int = 1,
    val extensionVersion: String = "1.0.0",
    val minCoreApiVersion: String = "3.0.0",
    val provenance: String = "USER_CREATED",
    val templateKind: String = "tracker",
    val capabilities: List<String> = emptyList(),
    val stateKeys: List<String> = emptyList(),
    val rules: List<CxextActionRule> = emptyList()
)

@Serializable
data class CxextInstalledExtension(
    val manifest: CxextManifest,
    val grantedCapabilities: List<String> = emptyList(),
    val status: String = "ACTIVE",
    val errorCount: Int = 0,
    val lastError: String? = null,
    val numericState: Map<String, Int> = emptyMap(),
    val textState: Map<String, String> = emptyMap(),
    val logs: List<String> = emptyList(),
    val remindersSentToday: Int = 0,
    val updatedAtMs: Long = 0L
)

@Serializable
data class CxextPlatformState(
    val extensions: Map<String, CxextInstalledExtension> = emptyMap(),
    val activeExtensionId: String? = null,
    val updatedAtMs: Long = 0L
)

data class CxextPermissionDiff(
    val added: List<String>,
    val unchanged: List<String>,
    val denied: List<String>
)

data class CxextEvalOutcome(
    val ok: Boolean,
    val nextExtension: CxextInstalledExtension,
    val opsUsed: Int,
    val emittedEvidence: String? = null,
    val error: String? = null
)

object CxextPlatformEngine {
    const val MAX_NODES_PER_SCREEN = 256
    const val MAX_OPS_PER_EVAL = 2000
    const val MAX_STATE_BYTES = 2 * 1024 * 1024
    const val MAX_REMINDERS_PER_DAY = 3
    const val QUARANTINE_ERROR_THRESHOLD = 2

    val NEVER_GRANT_DENYLIST: List<String> = listOf(
        "room.raw_sql",
        "journal.read",
        "journal.write",
        "voice.raw_bytes",
        "secrets.keystore",
        "network.raw_http",
        "code.dex_load",
        "ui.webview",
        "alarm.exact_hijack"
    )

    val GRANTABLE_CAPABILITIES: Set<String> = setOf(
        "storage.extension_kv",
        "today.card_slot",
        "plan.create_task",
        "vault.append_note",
        "learn.emit_practice_evidence",
        "reminder.request_schedule",
        "ai.scoped_prompt"
    )

    private val TAGGED_VAULT_RE = Regex("^vault\\.read_tagged:[a-z0-9_-]{1,40}$")
    // Keep this set identical to the operations implemented by evaluateRule.
    // Unsupported manifest operations must fail validation/evaluation, not no-op.
    private val VALID_OPS = setOf("set_state", "increment", "append_log", "emit_evidence")

    fun isOperationSupported(op: String): Boolean = op in VALID_OPS

    fun unsupportedOperations(): Set<String> =
        setOf("set_state", "increment", "append_log", "filter_list", "aggregate", "if_else", "emit_evidence", "open_route", "propose_plan_block") - VALID_OPS

    fun validateManifestOperations(manifest: CxextManifest): List<String> = manifest.rules.mapNotNull { rule ->
        rule.op.takeUnless(::isOperationSupported)?.let { "Rule '${rule.id}' requests unsupported operation '$it'." }
    }

    val TEMPLATES: List<CxextManifest> = listOf(
        CxextManifest(
            id = "cx.template.tracker",
            name = "Daily Focus Counter",
            summary = "Zero-code tracker for focused reps or deliberate pauses.",
            provenance = "BUILTIN",
            templateKind = "tracker",
            capabilities = listOf("storage.extension_kv", "learn.emit_practice_evidence"),
            stateKeys = listOf("reps"),
            rules = listOf(
                CxextActionRule("rule_inc", "+1 Rep", "increment", targetKey = "reps", delta = 1),
                CxextActionRule("rule_ev", "Log Evidence", "emit_evidence", valueText = "Completed focus tracker rep")
            )
        ),
        CxextManifest(
            id = "cx.template.drill_timer",
            name = "90-Second Drill Timer",
            summary = "Short timed speaking, recall, or posture reset drill.",
            provenance = "BUILTIN",
            templateKind = "drill_timer",
            capabilities = listOf("storage.extension_kv", "learn.emit_practice_evidence"),
            stateKeys = listOf("drill_count"),
            rules = listOf(
                CxextActionRule("rule_done", "Complete Drill", "increment", targetKey = "drill_count", delta = 1),
                CxextActionRule("rule_log", "Record Drill Note", "append_log", valueText = "Finished 90s timed drill")
            )
        ),
        CxextManifest(
            id = "cx.template.decision_matrix",
            name = "Two-Way Decision Check",
            summary = "Weigh reversibility, downside cap, and 72-hour test.",
            provenance = "BUILTIN",
            templateKind = "decision_matrix",
            capabilities = listOf("storage.extension_kv", "vault.append_note"),
            stateKeys = listOf("decisions_logged"),
            rules = listOf(
                CxextActionRule("rule_dm_log", "Log Check", "increment", targetKey = "decisions_logged", delta = 1)
            )
        ),
        CxextManifest(
            id = "cx.template.checklist",
            name = "Pre-Session Launch Checklist",
            summary = "Clear tabs, pick one outcome, silence distractions.",
            provenance = "BUILTIN",
            templateKind = "checklist",
            capabilities = listOf("storage.extension_kv", "plan.create_task"),
            stateKeys = listOf("launches"),
            rules = listOf(
                CxextActionRule("rule_ck_go", "Mark Launched", "increment", targetKey = "launches", delta = 1)
            )
        ),
        CxextManifest(
            id = "cx.template.habit_companion",
            name = "Evening Shutdown Companion",
            summary = "Wind down cleanly with a 1-tap note and tomorrow anchor.",
            provenance = "BUILTIN",
            templateKind = "habit_companion",
            capabilities = listOf("storage.extension_kv", "today.card_slot"),
            stateKeys = listOf("shutdowns"),
            rules = listOf(
                CxextActionRule("rule_hc_ok", "Complete Shutdown", "increment", targetKey = "shutdowns", delta = 1)
            )
        )
    )

    fun isCapabilityDenied(cap: String): Boolean {
        val norm = cap.trim().lowercase()
        return NEVER_GRANT_DENYLIST.any { norm == it || norm.startsWith("$it:") }
    }

    fun isCapabilityGrantable(cap: String): Boolean {
        val norm = cap.trim().lowercase()
        if (isCapabilityDenied(norm)) return false
        return norm in GRANTABLE_CAPABILITIES || TAGGED_VAULT_RE.matches(norm)
    }

    fun computePermissionDiff(requested: List<String>, existing: List<String>): CxextPermissionDiff {
        val denied = requested.filter { isCapabilityDenied(it) }
        val safe = requested.filter { !isCapabilityDenied(it) }
        val prev = existing.toSet()
        return CxextPermissionDiff(
            added = safe.filter { it !in prev },
            unchanged = safe.filter { it in prev },
            denied = denied
        )
    }

    fun instantiate(
        manifest: CxextManifest,
        nowMs: Long = System.currentTimeMillis()
    ): CxextInstalledExtension {
        val initialNums = manifest.stateKeys.associateWith { 0 }
        return CxextInstalledExtension(
            manifest = manifest,
            grantedCapabilities = manifest.capabilities.filter { isCapabilityGrantable(it) },
            status = "ACTIVE",
            errorCount = 0,
            numericState = initialNums,
            updatedAtMs = nowMs
        )
    }

    fun defaultState(nowMs: Long = System.currentTimeMillis()): CxextPlatformState {
        val starter = TEMPLATES.firstOrNull() ?: return CxextPlatformState(updatedAtMs = nowMs)
        return CxextPlatformState(
            extensions = mapOf(starter.id to instantiate(starter, nowMs)),
            activeExtensionId = starter.id,
            updatedAtMs = nowMs
        )
    }

    fun evaluateRule(
        ext: CxextInstalledExtension,
        ruleId: String,
        nowMs: Long = System.currentTimeMillis(),
        simulatedError: String? = null
    ): CxextEvalOutcome {
        if (ext.status != "ACTIVE") {
            return CxextEvalOutcome(
                ok = false,
                nextExtension = ext,
                opsUsed = 0,
                error = if (ext.status == "QUARANTINED") {
                    "Extension quarantined after repeated errors. Reset to recover."
                } else {
                    "Extension is not active (status: ${ext.status})."
                }
            )
        }
        val rule = ext.manifest.rules.firstOrNull { it.id == ruleId }
        if (simulatedError != null || rule == null || (rule != null && !isOperationSupported(rule.op))) {
            val count = ext.errorCount + 1
            val msg = simulatedError ?: if (rule == null) {
                "Invalid or missing rule: $ruleId"
            } else if (!isOperationSupported(rule.op)) {
                "Unsupported operation '${rule.op}'. This operation is not available in this Cairn version."
            } else {
                "Rule execution failed."
            }
            return CxextEvalOutcome(
                ok = false,
                opsUsed = 1,
                error = msg,
                nextExtension = ext.copy(
                    errorCount = count,
                    lastError = msg,
                    status = if (count >= QUARANTINE_ERROR_THRESHOLD) "QUARANTINED" else ext.status,
                    updatedAtMs = nowMs
                )
            )
        }
        val nums = ext.numericState.toMutableMap()
        val texts = ext.textState.toMutableMap()
        val logs = ext.logs.toMutableList()
        var evidence: String? = null
        when (rule.op) {
            "increment" -> {
                val key = rule.targetKey ?: "count"
                nums[key] = ((nums[key] ?: 0).toLong() + rule.delta.toLong()).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
            }
            "set_state" -> {
                val key = rule.targetKey ?: "note"
                texts[key] = rule.valueText.orEmpty().take(200)
            }
            "append_log" -> logs += (rule.valueText ?: rule.triggerLabel).take(200)
            "emit_evidence" -> {
                if ("learn.emit_practice_evidence" !in ext.grantedCapabilities) {
                    val count = ext.errorCount + 1
                    return CxextEvalOutcome(
                        ok = false,
                        opsUsed = 1,
                        error = "Missing capability: learn.emit_practice_evidence",
                        nextExtension = ext.copy(
                            errorCount = count,
                            lastError = "Missing capability: learn.emit_practice_evidence",
                            status = if (count >= QUARANTINE_ERROR_THRESHOLD) "QUARANTINED" else ext.status,
                            updatedAtMs = nowMs
                        )
                    )
                }
                evidence = rule.valueText ?: "${ext.manifest.name}: practiced"
                logs += "Evidence: $evidence"
            }
        }
        return CxextEvalOutcome(
            ok = true,
            opsUsed = 2,
            emittedEvidence = evidence,
            nextExtension = ext.copy(
                numericState = nums,
                textState = texts,
                logs = logs.takeLast(40),
                errorCount = 0,
                lastError = null,
                updatedAtMs = nowMs
            )
        )
    }

    fun sanitizeState(state: CxextPlatformState?): CxextPlatformState {
        if (state == null) return defaultState()
        // An empty map is a legitimate user state (all extensions removed); never resurrect
        // the starter extension. Grants are re-derived from the manifest so an imported or
        // tampered grant list cannot exceed what was requested and is grantable.
        val safeExts = state.extensions
            .filterValues { ext -> ext.manifest.capabilities.none { isCapabilityDenied(it) } }
            .mapValues { (_, ext) ->
                ext.copy(
                    grantedCapabilities = ext.grantedCapabilities.filter { granted ->
                        granted in ext.manifest.capabilities && isCapabilityGrantable(granted)
                    }
                )
            }
        val active = if (state.activeExtensionId != null && safeExts.containsKey(state.activeExtensionId)) {
            state.activeExtensionId
        } else {
            safeExts.keys.firstOrNull()
        }
        return state.copy(extensions = safeExts, activeExtensionId = active)
    }
}
