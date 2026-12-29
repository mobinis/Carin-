package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.ExtensionPlacementRegistry
import com.selfcarehero.nativeapp.plugins.PluginPlacementOption
import com.selfcarehero.nativeapp.plugins.PluginSlotBudgets
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/**
 * EXT-T7: unified V1 slot + V2 placement registry with exact V1 budget parity
 * and aggregate per-surface budgets (today_card shares home.card ceilings).
 */
class ExtensionPlacementRegistryTest {

    @Test
    fun v1BudgetNumbersArePreservedExactly() {
        PluginSlotBudgets.budgets.forEach { (slotId, expected) ->
            assertEquals("V1 budget parity for '$slotId'", expected, ExtensionPlacementRegistry.budgetFor(slotId))
            assertEquals("V1 slot '$slotId' must canonicalize to itself", slotId, ExtensionPlacementRegistry.canonicalSurfaceId(slotId))
        }
        PluginSlotId.entries.forEach { slot ->
            assertTrue("V1 slot '${slot.id}' must be registered", slot.id in ExtensionPlacementRegistry.allValidIds)
            assertEquals(slot.id, ExtensionPlacementRegistry.canonicalSurfaceId(slot.id))
        }
    }

    @Test
    fun v2PlacementKindsResolveAsAliases() {
        assertEquals(PluginSlotId.APPROVED_PLUGIN_DETAIL.id, ExtensionPlacementRegistry.canonicalSurfaceId(PluginPlacementOption.DEDICATED_SCREEN.id))
        assertEquals(PluginSlotId.HOME_CARD.id, ExtensionPlacementRegistry.canonicalSurfaceId(PluginPlacementOption.TODAY_CARD.id))
        assertEquals(PluginSlotId.QUICK_ACTION.id, ExtensionPlacementRegistry.canonicalSurfaceId(PluginPlacementOption.QUICK_ACTION.id))
        assertEquals("nav.pin", ExtensionPlacementRegistry.canonicalSurfaceId(PluginPlacementOption.NAV_PIN.id))
        assertEquals("deep.link", ExtensionPlacementRegistry.canonicalSurfaceId(PluginPlacementOption.DEEP_LINK.id))

        val todayCardBudget = ExtensionPlacementRegistry.budgetFor(PluginPlacementOption.TODAY_CARD.id)
        assertEquals(PluginSlotBudgets.forSlot(PluginSlotId.HOME_CARD.id), todayCardBudget)
        assertEquals(3, todayCardBudget.maxActivePlugins)
        assertEquals(8, todayCardBudget.maxNodesPerPlugin)
        assertEquals(3, todayCardBudget.requiresTier)

        PluginPlacementOption.entries.forEach { placement ->
            assertTrue("V2 placement '${placement.id}' must map to a surface", placement.id in ExtensionPlacementRegistry.allValidIds)
        }
    }

    @Test
    fun aggregateBudgetsShareCeilingsAcrossAliases() {
        val mixedIds = listOf(
            "home.card", "today_card", "home.card", "today_card", "today_card"
        )
        assertEquals(setOf("home.card"), ExtensionPlacementRegistry.normalizeToSurfaces(mixedIds))
        assertEquals(
            ExtensionPlacementRegistry.aggregateBudgetFor("home.card"),
            ExtensionPlacementRegistry.aggregateBudgetFor("today_card")
        )
        // Both ids map to the same surface, so aggregate active-plugin ceiling is the V1 home.card budget (3).
        val homeBudget = PluginSlotBudgets.forSlot("home.card")
        val aliasBudget = ExtensionPlacementRegistry.budgetFor("today_card")
        assertEquals(3, homeBudget.maxActivePlugins)
        assertEquals(homeBudget.maxActivePlugins, aliasBudget.maxActivePlugins)
        assertEquals(homeBudget.maxNodesPerPlugin, aliasBudget.maxNodesPerPlugin)
        // Clipping by surface never exceeds the aggregate ceiling.
        val clipped = ExtensionPlacementRegistry.clipToSurfaceBudget(mixedIds, "today_card")
        assertTrue(clipped.size <= homeBudget.maxActivePlugins)
        assertEquals(listOf("home.card"), clipped)
    }

    @Test
    fun unknownPlacementsAreRejectedWithoutSilentlyPassing() {
        val result = ExtensionPlacementRegistry.validatePlacementSet(
            listOf("home.card", "today_card", "evil.surface", "  ")
        )
        assertFalse(result.valid)
        assertEquals(listOf("evil.surface"), result.unknownIds)
        assertEquals(setOf("home.card"), result.canonicalSurfaces)
        assertNull(ExtensionPlacementRegistry.canonicalSurfaceId("evil.surface"))
        assertTrue(ExtensionPlacementRegistry.validatePlacementSet(listOf("today_card", "quick.action")).valid)
    }

    @Test
    fun revokeTakesEffectWithoutRestart() {
        val dir = Files.createTempDirectory("ext7-revoke").toFile()
        try {
            val store = com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store(dir)
            val pkg = com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates.connectedStudyWorkspace()
            store.installOrUpdate(
                pkg = pkg,
                approvedCapabilities = pkg.requestedCapabilities,
                selectedPlacements = pkg.placements,
                nowMs = 10L
            ).getOrThrow()

            val before = store.loadRegistrySafe().plugins.first { it.pluginId == pkg.pluginId }
            val storageId = before.grantedCapabilities.firstOrNull {
                com.selfcarehero.nativeapp.plugins.ExtensionCapabilityRegistry.canonicalIdForLegacy(it) == "cairn.storage"
            }
            assertTrue("template should grant storage", storageId != null)

            store.updateGrantedCapabilities(
                pluginId = pkg.pluginId,
                nextCapabilities = before.grantedCapabilities.filterNot { it == storageId },
                nowMs = 20L
            ).getOrThrow()

            val after = store.loadRegistrySafe().plugins.first { it.pluginId == pkg.pluginId }
            assertFalse(
                "revoke must take effect immediately in persisted registry",
                after.grantedCapabilities.any {
                    com.selfcarehero.nativeapp.plugins.ExtensionCapabilityRegistry.canonicalIdForLegacy(it) == "cairn.storage"
                }
            )
            assertTrue(after.updatedAtEpochMs >= 20L)
        } finally {
            dir.deleteRecursively()
        }
    }
}
