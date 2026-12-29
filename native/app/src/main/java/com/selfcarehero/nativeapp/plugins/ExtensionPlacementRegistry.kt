package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable

/**
 * EXT-T7 (D-EXT-9): one placement/slot registry merging legacy V1 slot ids
 * ([PluginSlotId]) with V2 placements ([PluginPlacementOption]). V1 slot ids
 * are canonical surface ids; V2 placement kinds are aliases onto those
 * surfaces (e.g. `today_card` -> `home.card`). Budgets are aggregate per
 * surface: aliases share the same active-plugin and node ceilings, so
 * declaring both `home.card` and `today_card` never doubles a surface budget.
 */
@Serializable
data class PlacementSurfaceSpec(
    val surfaceId: String,
    val title: String,
    val maxActivePlugins: Int,
    val maxNodesPerPlugin: Int,
    val requiresTier: Int,
    val isTier3Contribution: Boolean,
    val aliases: List<String> = emptyList()
)

data class PlacementValidationResult(
    val canonicalSurfaces: Set<String>,
    val unknownIds: List<String>,
    val valid: Boolean = unknownIds.isEmpty()
)

object ExtensionPlacementRegistry {

    /** V2 placement kind -> canonical V1 slot surface (or additive V2-only surface). */
    val v2Aliases: Map<String, String> = mapOf(
        PluginPlacementOption.DEDICATED_SCREEN.id to PluginSlotId.APPROVED_PLUGIN_DETAIL.id,
        PluginPlacementOption.TODAY_CARD.id to PluginSlotId.HOME_CARD.id,
        PluginPlacementOption.QUICK_ACTION.id to PluginSlotId.QUICK_ACTION.id,
        PluginPlacementOption.NAV_PIN.id to "nav.pin",
        PluginPlacementOption.DEEP_LINK.id to "deep.link"
    )

    val surfaces: List<PlacementSurfaceSpec> = buildList {
        PluginSlotId.entries.forEach { slot ->
            val budget = PluginSlotBudgets.forSlot(slot.id)
            add(
                PlacementSurfaceSpec(
                    surfaceId = slot.id,
                    title = slot.label,
                    maxActivePlugins = budget.maxActivePlugins,
                    maxNodesPerPlugin = budget.maxNodesPerPlugin,
                    requiresTier = budget.requiresTier,
                    isTier3Contribution = slot.isTier3Contribution,
                    aliases = v2Aliases.filterValues { it == slot.id }.keys.toList().sorted()
                )
            )
        }
        // Additive V2-only surfaces: no V1 slot equivalent, so no V1 budget is altered.
        add(
            PlacementSurfaceSpec(
                surfaceId = "nav.pin",
                title = "Navigation Pin",
                maxActivePlugins = 3,
                maxNodesPerPlugin = 4,
                requiresTier = 3,
                isTier3Contribution = true,
                aliases = listOf(PluginPlacementOption.NAV_PIN.id)
            )
        )
        add(
            PlacementSurfaceSpec(
                surfaceId = "deep.link",
                title = "Deep Link",
                maxActivePlugins = 16,
                maxNodesPerPlugin = 0,
                requiresTier = 1,
                isTier3Contribution = false,
                aliases = listOf(PluginPlacementOption.DEEP_LINK.id)
            )
        )
    }

    private val bySurfaceId: Map<String, PlacementSurfaceSpec> = surfaces.associateBy { it.surfaceId }
    private val aliasToSurface: Map<String, String> = buildMap {
        surfaces.forEach { spec ->
            put(spec.surfaceId, spec.surfaceId)
            spec.aliases.forEach { alias -> put(alias, spec.surfaceId) }
        }
    }

    val allValidIds: Set<String> = aliasToSurface.keys

    /** Resolves a canonical V1 slot id or any V2 placement alias. */
    fun canonicalSurfaceId(idOrAlias: String): String? = aliasToSurface[idOrAlias.trim()]

    fun surfaceSpec(surfaceId: String): PlacementSurfaceSpec? = bySurfaceId[surfaceId]

    /** Budget for a slot id or alias, preserving V1 `PluginSlotBudgets` numbers verbatim. */
    fun budgetFor(idOrAlias: String): SlotBudgetSpec {
        val clean = idOrAlias.trim()
        val canonical = canonicalSurfaceId(clean) ?: return PluginSlotBudgets.forSlot(clean)
        // Preserve the exact V1 budget object for V1 slots (title/values parity).
        PluginSlotBudgets.budgets[canonical]?.let { return it }
        val spec = bySurfaceId.getValue(canonical)
        return SlotBudgetSpec(canonical, spec.title, spec.maxActivePlugins, spec.maxNodesPerPlugin, spec.requiresTier)
    }

    /** Aggregate budget for one canonical surface across all of its aliases. */
    fun aggregateBudgetFor(surfaceId: String): SlotBudgetSpec =
        budgetFor(canonicalSurfaceId(surfaceId) ?: surfaceId)

    /** Maps a mixed list of V1/V2 ids to distinct canonical surfaces. */
    fun normalizeToSurfaces(ids: Collection<String>): Set<String> =
        ids.mapNotNull { canonicalSurfaceId(it) }.distinct().toSet()

    /** Clips ids to the aggregate active-plugin ceiling of [surfaceId]. */
    fun clipToSurfaceBudget(ids: Collection<String>, surfaceId: String): List<String> {
        val canonical = canonicalSurfaceId(surfaceId) ?: return emptyList()
        val budget = bySurfaceId.getValue(canonical)
        return ids.mapNotNull { canonicalSurfaceId(it) }
            .filter { it == canonical }
            .distinct()
            .take(budget.maxActivePlugins)
    }

    fun validatePlacementSet(ids: Collection<String>): PlacementValidationResult {
        val clean = ids.map { it.trim() }.filter { it.isNotBlank() }
        return PlacementValidationResult(
            canonicalSurfaces = normalizeToSurfaces(clean),
            unknownIds = clean.filter { canonicalSurfaceId(it) == null }.distinct()
        )
    }
}
