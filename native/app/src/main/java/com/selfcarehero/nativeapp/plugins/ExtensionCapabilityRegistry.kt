package com.selfcarehero.nativeapp.plugins

import com.selfcarehero.nativeapp.domain.CxextPlatformEngine

/**
 * EXT-T3 (campaign amendment): ONE canonical capability vocabulary for the
 * universal extension platform, with mechanical mappings from the three
 * legacy vocabularies (V1 `PluginCapability`, V2 `PluginWorkspaceCapability`,
 * Cxext grantable set). Legacy surfaces keep accepting/storing legacy ids;
 * brokers additionally treat canonical-equivalent grants as covering a
 * requirement (additive — no stored-format change in this task).
 *
 * Canonical ids are `cairn.*` (plus `cairn.storage`, superseding the legacy
 * `plugin.storage` spelling shared by V1/V2). Anything unmapped is denied.
 */
object ExtensionCapabilityRegistry {

    data class CanonicalCapability(
        val id: String,
        val label: String,
        val isWrite: Boolean = false,
        val riskLevel: String = "low" // low | moderate | consequential
    )

    val CANONICAL_CAPABILITIES: List<CanonicalCapability> = listOf(
        // Storage / compute primitives (legacy: plugin.storage in V1+V2, storage.extension_kv in Cxext)
        CanonicalCapability("cairn.storage", "Extension-Owned Storage"),
        CanonicalCapability("cairn.metadata", "Plugin Metadata"),
        CanonicalCapability("cairn.theme_tokens", "Theme Tokens"),
        CanonicalCapability("cairn.local_computation", "Local Computation"),
        // Host contributions
        CanonicalCapability("cairn.slot.contribute", "Contribute to Host Slots"),
        CanonicalCapability("cairn.projection.today_summary", "Today Summary Projection (counts only)"),
        CanonicalCapability("cairn.projection.timeblock_summary", "Time-Block Summary Projection (counts only)"),
        CanonicalCapability("cairn.command.queue_suggestion", "Queue User-Confirmed Suggestions", isWrite = true, riskLevel = "moderate"),
        CanonicalCapability("cairn.command.open_host_route", "Open Approved Host Routes", isWrite = true, riskLevel = "moderate"),
        // Canonical Cairn data areas (the V2 twelve, storage aside)
        CanonicalCapability("cairn.read.goals", "Read Cairn Goals"),
        CanonicalCapability("cairn.write.goals", "Write Cairn Goals", isWrite = true, riskLevel = "consequential"),
        CanonicalCapability("cairn.read.tasks_timeblocks", "Read Tasks & Time Blocks"),
        CanonicalCapability("cairn.write.tasks_timeblocks", "Write Tasks & Time Blocks", isWrite = true, riskLevel = "consequential"),
        CanonicalCapability("cairn.read.habits_routines", "Read Habits & Routines"),
        CanonicalCapability("cairn.write.habits_routines", "Write Habits & Routines", isWrite = true, riskLevel = "moderate"),
        CanonicalCapability("cairn.read.learning", "Read Learning Records"),
        CanonicalCapability("cairn.write.learning", "Write Learning Records", isWrite = true, riskLevel = "moderate"),
        CanonicalCapability("cairn.read.reminders_summary", "Read Reminders Summary"),
        CanonicalCapability("cairn.write.reminders_non_alarm", "Write Soft Reminders (non-alarm)", isWrite = true, riskLevel = "consequential"),
        CanonicalCapability("cairn.read.insights_summary", "Read Aggregate Insights"),
        // Appearance / media (V1 tier 4)
        CanonicalCapability("cairn.appearance.theme_pack", "Theme Pack"),
        CanonicalCapability("cairn.appearance.font_pack", "Font Pack"),
        CanonicalCapability("cairn.appearance.motion_pack", "Motion Pack"),
        CanonicalCapability("cairn.media.audio_pack", "Audio Pack"),
        CanonicalCapability("cairn.media.ringtone_catalog", "Ringtone Catalog Preview"),
        CanonicalCapability("cairn.appearance.watch_catalog", "Watch Catalog Preview"),
        // Cxext-only concepts, now canonical
        CanonicalCapability("cairn.write.vault_notes", "Append Vault Notes", isWrite = true, riskLevel = "moderate"),
        CanonicalCapability("cairn.evidence.emit", "Emit Practice Evidence", isWrite = true, riskLevel = "moderate"),
        CanonicalCapability("cairn.ai.scoped_prompt", "Scoped AI Prompt (gateway-gated)", isWrite = true, riskLevel = "moderate"),
        CanonicalCapability("cairn.read.vault_tagged", "Read Tag-Scoped Vault Notes"),
        // PDM-T4/EXT-T9: scoped reads for module records and vault resources (opt-in grants).
        CanonicalCapability("cairn.read.development_modules", "Read Declared Development Module Records"),
        CanonicalCapability("cairn.read.vault_resources", "Read Vault Resources (capped projection)")
    )

    val canonicalIds: Set<String> = CANONICAL_CAPABILITIES.map { it.id }.toSet()

    private val TAGGED_VAULT_CANONICAL_PREFIX = "cairn.read.vault_tagged:"

    /** V1 legacy id -> canonical id. Complete over `PluginCapability.entries`. */
    val v1ToCanonical: Map<String, String> = mapOf(
        "plugin.metadata" to "cairn.metadata",
        "plugin.storage" to "cairn.storage",
        "plugin.themeTokens" to "cairn.theme_tokens",
        "plugin.localComputation" to "cairn.local_computation",
        "plugin.slot.contribute" to "cairn.slot.contribute",
        "plugin.projection.todaySummary" to "cairn.projection.today_summary",
        "plugin.projection.timeBlockSummary" to "cairn.projection.timeblock_summary",
        "plugin.command.queueSuggestion" to "cairn.command.queue_suggestion",
        "plugin.command.openHostRoute" to "cairn.command.open_host_route",
        "plugin.appearance.themePack" to "cairn.appearance.theme_pack",
        "plugin.appearance.fontPack" to "cairn.appearance.font_pack",
        "plugin.appearance.motionPack" to "cairn.appearance.motion_pack",
        "plugin.media.audioPack" to "cairn.media.audio_pack",
        "plugin.media.ringtoneCatalog" to "cairn.media.ringtone_catalog",
        "plugin.appearance.watchCatalog" to "cairn.appearance.watch_catalog"
    )

    /** Cxext legacy id -> canonical id (tagged-vault pattern handled separately). */
    val cxextToCanonical: Map<String, String> = mapOf(
        "storage.extension_kv" to "cairn.storage",
        "today.card_slot" to "cairn.slot.contribute",
        "plan.create_task" to "cairn.write.tasks_timeblocks",
        "vault.append_note" to "cairn.write.vault_notes",
        "learn.emit_practice_evidence" to "cairn.evidence.emit",
        "reminder.request_schedule" to "cairn.write.reminders_non_alarm",
        "ai.scoped_prompt" to "cairn.ai.scoped_prompt"
    )

    private val TAGGED_VAULT_LEGACY_REGEX = Regex("^vault\\.read_tagged:([a-z0-9_-]{1,40})$")
    private val TAGGED_VAULT_CANONICAL_REGEX = Regex("^cairn\\.read\\.vault_tagged:([a-z0-9_-]{1,40})$")

    /**
     * Canonical form of any legacy or canonical capability id, or null when the
     * id is unknown to every vocabulary (deny-by-default). The tagged-vault
     * pattern preserves its `:tag` suffix in canonical form.
     */
    fun canonicalIdForLegacy(rawId: String): String? {
        val clean = rawId.trim()
        if (clean.isBlank()) return null
        if (clean in canonicalIds) return clean
        TAGGED_VAULT_CANONICAL_REGEX.matchEntire(clean)?.let { return clean }
        v1ToCanonical[clean]?.let { return it }
        cxextToCanonical[clean]?.let { return it }
        TAGGED_VAULT_LEGACY_REGEX.matchEntire(clean)?.let { match ->
            return TAGGED_VAULT_CANONICAL_PREFIX + match.groupValues[1]
        }
        // V2 ids other than plugin.storage are already canonical cairn.* ids.
        if (PluginWorkspaceCapability.fromId(clean) != null) return clean
        return null
    }

    fun isCanonicalAllowed(rawId: String): Boolean = canonicalIdForLegacy(rawId) != null

    /** All legacy spellings that canonicalize to [canonicalId] (for UI/migration display). */
    fun legacyIdsForCanonical(canonicalId: String): Set<String> {
        val canonical = canonicalIdForLegacy(canonicalId) ?: return emptySet()
        val out = mutableSetOf<String>()
        v1ToCanonical.filterValues { it == canonical }.keys.forEach { out += it }
        cxextToCanonical.filterValues { it == canonical }.keys.forEach { out += it }
        if (PluginWorkspaceCapability.fromId(canonical) != null) out += canonical
        if (canonical == "cairn.storage") out += "plugin.storage"
        return out
    }

    /**
     * True when [required] is denied by ANY legacy policy: V1 explicit denylist
     * (with its allowed-id exemption), Cxext never-grant list, or the V2
     * hard-denied prefixes — unless the id is a recognized canonical capability.
     */
    fun isDenied(rawId: String): Boolean {
        val clean = rawId.trim()
        if (clean.isBlank()) return true
        if (CapabilityRegistry.isExplicitlyDenied(clean)) return true
        if (clean in CxextPlatformEngine.NEVER_GRANT_DENYLIST) return true
        if (isCanonicalAllowed(clean)) return false
        val lowered = clean.lowercase()
        return PluginWorkspacePermissionBroker.hardDeniedCapabilityPrefixes.any { prefix ->
            lowered == prefix || lowered.startsWith(prefix) || lowered.contains(prefix)
        }
    }

    /**
     * Grant-equivalence check used by legacy brokers: a requirement is covered
     * when the exact id is granted, or when any granted id canonicalizes to the
     * same canonical capability as the requirement.
     */
    fun grantsCover(grantedCapabilities: Collection<String>, requiredCapability: String): Boolean {
        // Denied capabilities are never covered, even by an exact-id grant
        // (defense in depth; brokers also check denial before calling this).
        if (isDenied(requiredCapability)) return false
        if (requiredCapability in grantedCapabilities) return true
        val requiredCanonical = canonicalIdForLegacy(requiredCapability) ?: return false
        return grantedCapabilities.any { canonicalIdForLegacy(it) == requiredCanonical }
    }

    /** Canonicalizes a grant set (unknown ids retained verbatim so deny-by-default still applies downstream). */
    fun canonicalizeGrants(grantedCapabilities: Collection<String>): Set<String> =
        grantedCapabilities.map { canonicalIdForLegacy(it) ?: it.trim() }.toSet()
}
