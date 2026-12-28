package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

enum class HomeSectionZone {
    PROTECTED,
    ADAPTIVE
}

data class HomeSectionDefinition(
    val id: String,
    val title: String,
    val defaultTab: String,
    val zone: HomeSectionZone,
    val hideable: Boolean,
    val hideWiredInUi: Boolean = false,
    val baseRank: Int,
    val baseExplanation: String
)

data class HomeLayoutPrefs(
    val pinnedIds: List<String> = emptyList(),
    val hiddenIds: List<String> = emptyList(),
    val orderIds: List<String> = emptyList(),
    val cardSizes: Map<String, String> = emptyMap(),
    val autoArrangePaused: Boolean = false
)

data class ResolvedHomeSection(
    val definition: HomeSectionDefinition,
    val isPinned: Boolean,
    val isHidden: Boolean,
    val isCompact: Boolean,
    val explanation: String
)

/**
 * Pure, offline-first Home (Today) layout engine implementing the hybrid
 * protected + adaptive model (TASK-0005 / PDF pp. 4, 8, 18–19, 232–234).
 *
 * - Hiding a section is strictly presentation-only: it NEVER deletes or archives
 *   underlying tasks, reminders, goals, habits, notes, or learning records.
 * - Explanations NEVER expose private journal or reflection body content.
 * - `hideWiredInUi` honestly marks only the exact sections currently gated by
 *   `TodayScreen.kt` so UI controls never pretend to hide an unwired card.
 * - Persists inside `AppState.userSettings` with zero Room schema v5 changes.
 */
object HomeLayoutEngine {
    const val USER_SETTING_HOME_LAYOUT = "homeLayoutPrefsV1"
    const val SIZE_STANDARD = "standard"
    const val SIZE_COMPACT = "compact"

    /**
     * Exact live inventory of all 24 Home (`TodayScreen.kt`) LazyColumn section keys.
     */
    val ALL_SECTIONS: List<HomeSectionDefinition> = listOf(
        HomeSectionDefinition(
            id = "alarm-banner",
            title = "Alarm Reliability Alert",
            defaultTab = "NOW",
            zone = HomeSectionZone.PROTECTED,
            hideable = false,
            hideWiredInUi = false,
            baseRank = 0,
            baseExplanation = "Protected alert: shown only when critical alarm health checks need attention."
        ),
        HomeSectionDefinition(
            id = "low-energy-banner",
            title = "Low-Energy Day Support",
            defaultTab = "NOW",
            zone = HomeSectionZone.PROTECTED,
            hideable = false,
            hideWiredInUi = false,
            baseRank = 1,
            baseExplanation = "Protected preference: active while you chose Low-Energy Mode for today."
        ),
        HomeSectionDefinition(
            id = "welcome-back-banner",
            title = "Welcome-Back Note",
            defaultTab = "NOW",
            zone = HomeSectionZone.PROTECTED,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 2,
            baseExplanation = "Shown gently when a comeback offer is waiting after a break."
        ),
        HomeSectionDefinition(
            id = "morning-sanctuary-hero",
            title = "Day Orientation & Check-In",
            defaultTab = "NOW",
            zone = HomeSectionZone.PROTECTED,
            hideable = true,
            hideWiredInUi = true,
            baseRank = 3,
            baseExplanation = "Protected orientation header for today's time of day and optional weather check-in."
        ),
        HomeSectionDefinition(
            id = "command-center",
            title = "Focus Command Center",
            defaultTab = "NOW",
            zone = HomeSectionZone.PROTECTED,
            hideable = false,
            hideWiredInUi = false,
            baseRank = 4,
            baseExplanation = "Protected core card showing your current focus, open schedule, and quick actions."
        ),
        HomeSectionDefinition(
            id = "primary-life-system",
            title = "Primary Life System",
            defaultTab = "NOW",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = true,
            baseRank = 10,
            baseExplanation = "Adaptive preview linked to your active habit or routine system in Plan."
        ),
        HomeSectionDefinition(
            id = "today-learn-you-strip",
            title = "Learn & You Shortcuts",
            defaultTab = "NOW",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = true,
            baseRank = 11,
            baseExplanation = "Quick cross-space links to resume learning or visit your You sanctuary."
        ),
        HomeSectionDefinition(
            id = "today-becoming-practice",
            title = "Single Practice Suggestion",
            defaultTab = "NOW",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 12,
            baseExplanation = "Shows at most one optional practice sized to your energy preference."
        ),
        HomeSectionDefinition(
            id = "today-becoming-post-urge",
            title = "Post-Moment Gentle Step",
            defaultTab = "NOW",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 13,
            baseExplanation = "Appears temporarily only after you finish an urge-surfing session."
        ),
        HomeSectionDefinition(
            id = "unified-agenda",
            title = "Today's Agenda & Schedule",
            defaultTab = "AGENDA",
            zone = HomeSectionZone.PROTECTED,
            hideable = false,
            hideWiredInUi = false,
            baseRank = 20,
            baseExplanation = "Protected schedule preview reading canonical time blocks and tasks from Plan."
        ),
        HomeSectionDefinition(
            id = "more-for-today",
            title = "Practices & Future Horizons",
            defaultTab = "AGENDA",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 21,
            baseExplanation = "Shows your daily practices and upcoming horizon milestones without duplicating them."
        ),
        HomeSectionDefinition(
            id = "living-cairn-stack",
            title = "Living Cairn Rituals",
            defaultTab = "PULSE",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = true,
            baseRank = 30,
            baseExplanation = "Reflects your day season and recent wins from local records only."
        ),
        HomeSectionDefinition(
            id = "warmth-pulse-card",
            title = "Warmth & Connection Pulse",
            defaultTab = "PULSE",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = true,
            baseRank = 31,
            baseExplanation = "Highlights gentle relationship check-in cues without exposing private notes."
        ),
        HomeSectionDefinition(
            id = "sdt-nourishment-pulse",
            title = "Nourishment Balance",
            defaultTab = "PULSE",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = true,
            baseRank = 32,
            baseExplanation = "Summarizes autonomy, competence, and relatedness balance from activity counts."
        ),
        HomeSectionDefinition(
            id = "fieldbook-today-cues",
            title = "Fieldbook Cues",
            defaultTab = "PULSE",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 33,
            baseExplanation = "Surfaces practical fieldbook steps saved locally for today's focus."
        ),
        HomeSectionDefinition(
            id = "life-atlas-pulse",
            title = "Life Atlas Pulse",
            defaultTab = "PULSE",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 34,
            baseExplanation = "Links outward to your canonical Life Atlas overview in You."
        ),
        HomeSectionDefinition(
            id = "weekly-quests-strip",
            title = "Optional Weekly Focus",
            defaultTab = "PULSE",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 35,
            baseExplanation = "Optional weekly targets derived locally with no punitive streak penalties."
        ),
        HomeSectionDefinition(
            id = "cross-hub-actions",
            title = "Cross-Space Actions",
            defaultTab = "HUBS",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = true,
            baseRank = 40,
            baseExplanation = "Direct shortcuts to Plan, Learn, Vault, and You workflows."
        ),
        HomeSectionDefinition(
            id = "life-toolkit-grid",
            title = "Life Toolkit",
            defaultTab = "HUBS",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 41,
            baseExplanation = "One-tap access to local reflection, decision, and grounding tools."
        ),
        HomeSectionDefinition(
            id = "quick-access",
            title = "Quick Access",
            defaultTab = "HUBS",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 42,
            baseExplanation = "Fast links to your frequently visited screens."
        ),
        HomeSectionDefinition(
            id = "whole-life-portfolio-card",
            title = "Whole-Life Domains",
            defaultTab = "HUBS",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = true,
            baseRank = 43,
            baseExplanation = "Read-only summary of your 16 canonical whole-life domains."
        ),
        HomeSectionDefinition(
            id = "plugins-launcher",
            title = "Installed Plugins",
            defaultTab = "HUBS",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 44,
            baseExplanation = "Shows enabled local plugins without running unapproved background tasks."
        ),
        HomeSectionDefinition(
            id = "today-host-plugin-slots",
            title = "Plugin Host Slots",
            defaultTab = "HUBS",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 45,
            baseExplanation = "Optional sandboxed cards contributed by enabled plugins."
        ),
        HomeSectionDefinition(
            id = "today-plugin-v2-cards",
            title = "Plugin Workspace Cards",
            defaultTab = "HUBS",
            zone = HomeSectionZone.ADAPTIVE,
            hideable = true,
            hideWiredInUi = false,
            baseRank = 46,
            baseExplanation = "Quick launchers for enabled plugin workspaces."
        )
    )

    private val sectionById: Map<String, HomeSectionDefinition> = ALL_SECTIONS.associateBy { it.id }

    fun definitionFor(id: String): HomeSectionDefinition? = sectionById[id]

    fun defaultPrefs(): HomeLayoutPrefs = HomeLayoutPrefs(
        pinnedIds = listOf("alarm-banner", "command-center", "unified-agenda"),
        hiddenIds = emptyList(),
        orderIds = ALL_SECTIONS.map { it.id },
        cardSizes = emptyMap(),
        autoArrangePaused = false
    )

    fun readPrefs(state: AppState): HomeLayoutPrefs {
        val rawObj = runCatching {
            state.userSettings?.get(USER_SETTING_HOME_LAYOUT)?.jsonObject
        }.getOrNull() ?: return defaultPrefs()
        return parsePrefs(rawObj)
    }

    fun parsePrefs(obj: JsonObject?): HomeLayoutPrefs {
        if (obj == null) return defaultPrefs()
        val pinned = (obj["pinnedIds"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            ?.filter { sectionById.containsKey(it) }
            ?.distinct()
            ?: defaultPrefs().pinnedIds
        val hidden = (obj["hiddenIds"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            ?.filter { id -> sectionById[id]?.let { it.hideable && it.hideWiredInUi } == true }
            ?.distinct()
            ?: emptyList()
        val rawOrder = (obj["orderIds"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            ?.filter { sectionById.containsKey(it) }
            ?.distinct()
            ?: emptyList()
        val mergedOrder = (rawOrder + ALL_SECTIONS.map { it.id }).distinct()
        val sizes = (obj["cardSizes"] as? JsonObject)
            ?.entries
            ?.mapNotNull { (k, v) ->
                val value = (v as? JsonPrimitive)?.contentOrNull
                if (sectionById.containsKey(k) && (value == SIZE_COMPACT || value == SIZE_STANDARD)) {
                    k to value
                } else {
                    null
                }
            }
            ?.toMap()
            ?: emptyMap()
        val paused = (obj["autoArrangePaused"] as? JsonPrimitive)?.booleanOrNull ?: false
        return HomeLayoutPrefs(
            pinnedIds = pinned,
            hiddenIds = hidden,
            orderIds = mergedOrder,
            cardSizes = sizes,
            autoArrangePaused = paused
        )
    }

    fun serializePrefs(prefs: HomeLayoutPrefs): JsonObject {
        val validOrder = (prefs.orderIds.filter { sectionById.containsKey(it) } + ALL_SECTIONS.map { it.id }).distinct()
        val validHidden = prefs.hiddenIds.filter { id -> sectionById[id]?.let { it.hideable && it.hideWiredInUi } == true }.distinct()
        val validPinned = prefs.pinnedIds.filter { sectionById.containsKey(it) }.distinct()
        return buildJsonObject {
            put("pinnedIds", buildJsonArray { validPinned.forEach { add(JsonPrimitive(it)) } })
            put("hiddenIds", buildJsonArray { validHidden.forEach { add(JsonPrimitive(it)) } })
            put("orderIds", buildJsonArray { validOrder.forEach { add(JsonPrimitive(it)) } })
            put("cardSizes", buildJsonObject {
                prefs.cardSizes.forEach { (k, v) ->
                    if (sectionById.containsKey(k) && (v == SIZE_COMPACT || v == SIZE_STANDARD)) {
                        put(k, JsonPrimitive(v))
                    }
                }
            })
            put("autoArrangePaused", JsonPrimitive(prefs.autoArrangePaused))
        }
    }

    fun writePrefsIntoSettings(existing: JsonObject?, prefs: HomeLayoutPrefs): JsonObject {
        val serialized = serializePrefs(prefs)
        return buildJsonObject {
            existing?.forEach { (k, v) ->
                if (k != USER_SETTING_HOME_LAYOUT) put(k, v)
            }
            put(USER_SETTING_HOME_LAYOUT, serialized)
        }
    }

    fun isSectionVisible(prefs: HomeLayoutPrefs, sectionId: String): Boolean {
        val def = sectionById[sectionId] ?: return true
        if (!def.hideable || !def.hideWiredInUi) return true
        return sectionId !in prefs.hiddenIds
    }

    fun isCompact(prefs: HomeLayoutPrefs, sectionId: String): Boolean {
        return prefs.cardSizes[sectionId] == SIZE_COMPACT
    }

    fun togglePin(prefs: HomeLayoutPrefs, sectionId: String): HomeLayoutPrefs {
        if (!sectionById.containsKey(sectionId)) return prefs
        val nextPinned = if (sectionId in prefs.pinnedIds) {
            prefs.pinnedIds - sectionId
        } else {
            prefs.pinnedIds + sectionId
        }
        return prefs.copy(pinnedIds = nextPinned.distinct())
    }

    /**
     * Presentation-only toggle. Non-hideable protected sections and sections not
     * yet wired to hide in `TodayScreen.kt` cannot be hidden.
     */
    fun toggleHide(prefs: HomeLayoutPrefs, sectionId: String): HomeLayoutPrefs {
        val def = sectionById[sectionId] ?: return prefs
        if (!def.hideable || !def.hideWiredInUi) return prefs
        val nextHidden = if (sectionId in prefs.hiddenIds) {
            prefs.hiddenIds - sectionId
        } else {
            prefs.hiddenIds + sectionId
        }
        return prefs.copy(hiddenIds = nextHidden.distinct())
    }

    fun moveSection(prefs: HomeLayoutPrefs, sectionId: String, direction: Int): HomeLayoutPrefs {
        val def = sectionById[sectionId] ?: return prefs
        val fullOrder = (prefs.orderIds.filter { sectionById.containsKey(it) } + ALL_SECTIONS.map { it.id }).distinct().toMutableList()
        val sameTabPositions = fullOrder.indices.filter { sectionById[fullOrder[it]]?.defaultTab == def.defaultTab }
        val localIdx = sameTabPositions.indexOfFirst { fullOrder[it] == sectionId }
        if (localIdx < 0) return prefs
        val targetLocalIdx = when {
            direction < 0 -> localIdx - 1
            direction > 0 -> localIdx + 1
            else -> return prefs
        }
        if (targetLocalIdx !in sameTabPositions.indices) return prefs
        val posA = sameTabPositions[localIdx]
        val posB = sameTabPositions[targetLocalIdx]
        val tmp = fullOrder[posA]
        fullOrder[posA] = fullOrder[posB]
        fullOrder[posB] = tmp
        return prefs.copy(orderIds = fullOrder)
    }

    fun toggleCardSize(prefs: HomeLayoutPrefs, sectionId: String): HomeLayoutPrefs {
        if (!sectionById.containsKey(sectionId)) return prefs
        val next = if (prefs.cardSizes[sectionId] == SIZE_COMPACT) SIZE_STANDARD else SIZE_COMPACT
        return prefs.copy(cardSizes = prefs.cardSizes + (sectionId to next))
    }

    fun togglePauseAutoArrange(prefs: HomeLayoutPrefs): HomeLayoutPrefs {
        return prefs.copy(autoArrangePaused = !prefs.autoArrangePaused)
    }

    /**
     * Plain-language preview of what restoring recommended layout changes (PDF p. 234).
     */
    fun describeRestoreChanges(prefs: HomeLayoutPrefs): String {
        val defaults = defaultPrefs()
        val hiddenToShow = prefs.hiddenIds.size
        val customPins = (prefs.pinnedIds - defaults.pinnedIds.toSet()).size
        val unpause = prefs.autoArrangePaused
        val parts = buildList {
            if (hiddenToShow > 0) add("show $hiddenToShow hidden card(s)")
            if (customPins > 0) add("reset $customPins extra pin(s)")
            if (unpause) add("resume gentle auto-arrangement")
        }
        return if (parts.isEmpty()) {
            "Already matches the recommended Home layout."
        } else {
            "Restoring will ${parts.joinToString(", ")}. No tasks, notes, or goals are ever deleted."
        }
    }

    fun restoreRecommendedLayout(): HomeLayoutPrefs = defaultPrefs()

    /**
     * Privacy-safe explanation string for any section.
     * Deliberately accepts only aggregate flags/counts — never journal text or private notes.
     */
    fun buildPrivacySafeExplanation(
        sectionId: String,
        lowEnergyMode: Boolean = false,
        openBlocksCount: Int = 0,
        activeAlertsCount: Int = 0,
        hasActiveBecoming: Boolean = false
    ): String {
        val def = sectionById[sectionId] ?: return "Shown from your local Cairn workspace preferences."
        return when (sectionId) {
            "alarm-banner" -> if (activeAlertsCount > 0) {
                "Protected: $activeAlertsCount active alert(s) rely on healthy alarm permissions."
            } else {
                def.baseExplanation
            }
            "low-energy-banner" -> if (lowEnergyMode) {
                "Protected: Low-Energy Mode is enabled, keeping only your gentlest next steps up front."
            } else {
                def.baseExplanation
            }
            "command-center" -> if (openBlocksCount > 0) {
                "Protected core: summarizes $openBlocksCount open block(s) from Plan without duplicating them."
            } else {
                def.baseExplanation
            }
            "today-becoming-practice" -> if (hasActiveBecoming) {
                "Adaptive: one optional practice matches your active pathway and energy mode."
            } else {
                def.baseExplanation
            }
            "unified-agenda" -> "Protected schedule: $openBlocksCount open item(s) read directly from Plan."
            else -> def.baseExplanation
        }
    }

    fun resolveTabSections(
        prefs: HomeLayoutPrefs,
        tabName: String,
        lowEnergyMode: Boolean = false,
        openBlocksCount: Int = 0,
        activeAlertsCount: Int = 0,
        hasActiveBecoming: Boolean = false
    ): List<ResolvedHomeSection> {
        val fullOrder = (prefs.orderIds.filter { sectionById.containsKey(it) } + ALL_SECTIONS.map { it.id }).distinct()
        val orderIndex = fullOrder.withIndex().associate { (i, id) -> id to i }
        val candidates = ALL_SECTIONS.filter { it.defaultTab == tabName }

        val sorted = candidates.sortedWith(
            compareBy<HomeSectionDefinition> { def ->
                when {
                    !def.hideable && def.zone == HomeSectionZone.PROTECTED -> 0
                    def.id in prefs.pinnedIds -> 1
                    def.zone == HomeSectionZone.PROTECTED -> 2
                    else -> 3
                }
            }.thenBy { def ->
                if (!prefs.autoArrangePaused && def.zone == HomeSectionZone.ADAPTIVE && def.id !in prefs.pinnedIds) {
                    if (lowEnergyMode && def.id == "today-becoming-practice") -1 else 0
                } else {
                    0
                }
            }.thenBy { def ->
                orderIndex[def.id] ?: def.baseRank
            }
        )

        return sorted.map { def ->
            ResolvedHomeSection(
                definition = def,
                isPinned = def.id in prefs.pinnedIds,
                isHidden = def.hideable && def.hideWiredInUi && def.id in prefs.hiddenIds,
                isCompact = prefs.cardSizes[def.id] == SIZE_COMPACT,
                explanation = buildPrivacySafeExplanation(
                    sectionId = def.id,
                    lowEnergyMode = lowEnergyMode,
                    openBlocksCount = openBlocksCount,
                    activeAlertsCount = activeAlertsCount,
                    hasActiveBecoming = hasActiveBecoming
                )
            )
        }
    }
}
