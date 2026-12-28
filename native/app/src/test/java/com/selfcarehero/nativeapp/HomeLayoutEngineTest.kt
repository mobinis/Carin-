package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.HomeLayoutEngine
import com.selfcarehero.nativeapp.domain.HomeLayoutPrefs
import com.selfcarehero.nativeapp.domain.HomeSectionZone
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutEngineTest {

    @Test
    fun protectedNonHideableSectionsCannotBeHidden() {
        val prefs = HomeLayoutEngine.defaultPrefs()
        val after = HomeLayoutEngine.toggleHide(
            HomeLayoutEngine.toggleHide(prefs, "command-center"),
            "alarm-banner"
        )
        assertTrue(HomeLayoutEngine.isSectionVisible(after, "command-center"))
        assertTrue(HomeLayoutEngine.isSectionVisible(after, "alarm-banner"))
        assertTrue(HomeLayoutEngine.isSectionVisible(after, "unified-agenda"))
    }

    @Test
    fun hidingAdaptiveSectionIsPresentationOnlyAndRestorable() {
        val prefs = HomeLayoutEngine.defaultPrefs()
        val hidden = HomeLayoutEngine.toggleHide(prefs, "today-learn-you-strip")
        assertFalse(HomeLayoutEngine.isSectionVisible(hidden, "today-learn-you-strip"))
        val preview = HomeLayoutEngine.describeRestoreChanges(hidden)
        assertTrue(preview.contains("show 1 hidden card(s)"))
        val restored = HomeLayoutEngine.toggleHide(hidden, "today-learn-you-strip")
        assertTrue(HomeLayoutEngine.isSectionVisible(restored, "today-learn-you-strip"))
    }

    @Test
    fun pinnedSectionsStayBeforeUnpinnedAdaptiveSections() {
        val prefs = HomeLayoutEngine.togglePin(HomeLayoutEngine.defaultPrefs(), "today-learn-you-strip")
        val resolved = HomeLayoutEngine.resolveTabSections(
            prefs = prefs,
            tabName = "NOW",
            lowEnergyMode = true,
            openBlocksCount = 3,
            activeAlertsCount = 1,
            hasActiveBecoming = true
        )
        val pinnedAdaptiveIdx = resolved.indexOfFirst { it.definition.id == "today-learn-you-strip" }
        val unpinnedAdaptiveIdx = resolved.indexOfFirst { it.definition.id == "today-becoming-practice" }
        assertTrue(pinnedAdaptiveIdx >= 0 && unpinnedAdaptiveIdx >= 0)
        assertTrue("Pinned section must stay ahead of adaptive suggestion", pinnedAdaptiveIdx < unpinnedAdaptiveIdx)
    }

    @Test
    fun pauseAutoArrangeFreezesAdaptiveOrder() {
        val base = HomeLayoutEngine.togglePauseAutoArrange(HomeLayoutEngine.defaultPrefs())
        val normal = HomeLayoutEngine.resolveTabSections(
            prefs = base,
            tabName = "NOW",
            lowEnergyMode = false
        ).map { it.definition.id }
        val lowEnergy = HomeLayoutEngine.resolveTabSections(
            prefs = base,
            tabName = "NOW",
            lowEnergyMode = true
        ).map { it.definition.id }
        assertEquals(normal, lowEnergy)
    }

    @Test
    fun nonDragMoveSectionReordersWithinSameTabOnly() {
        val prefs = HomeLayoutEngine.defaultPrefs()
        val before = HomeLayoutEngine.resolveTabSections(prefs, "HUBS").map { it.definition.id }
        val moved = HomeLayoutEngine.moveSection(prefs, "life-toolkit-grid", -1)
        val after = HomeLayoutEngine.resolveTabSections(moved, "HUBS").map { it.definition.id }
        assertTrue(after.indexOf("life-toolkit-grid") < before.indexOf("life-toolkit-grid"))
    }

    @Test
    fun serializationRoundTripAndMalformedFallbackAreSafe() {
        val custom = HomeLayoutPrefs(
            pinnedIds = listOf("command-center", "life-toolkit-grid"),
            hiddenIds = listOf("today-learn-you-strip", "weekly-quests-strip", "alarm-banner"),
            orderIds = HomeLayoutEngine.ALL_SECTIONS.map { it.id }.reversed(),
            cardSizes = mapOf("life-toolkit-grid" to HomeLayoutEngine.SIZE_COMPACT),
            autoArrangePaused = true
        )
        val json = HomeLayoutEngine.serializePrefs(custom)
        val parsed = HomeLayoutEngine.parsePrefs(json)
        assertTrue(parsed.autoArrangePaused)
        assertTrue(HomeLayoutEngine.isCompact(parsed, "life-toolkit-grid"))
        assertFalse(parsed.hiddenIds.contains("alarm-banner"))
        assertFalse(parsed.hiddenIds.contains("weekly-quests-strip"))
        assertTrue(parsed.hiddenIds.contains("today-learn-you-strip"))

        val corrupt = buildJsonObject { put("pinnedIds", JsonPrimitive("not-an-array")) }
        val fallback = HomeLayoutEngine.parsePrefs(corrupt)
        assertEquals(HomeLayoutEngine.defaultPrefs().pinnedIds, fallback.pinnedIds)
    }

    @Test
    fun allTwentyFourSectionsInventoryAndPrivacySafeExplanations() {
        assertEquals(24, HomeLayoutEngine.ALL_SECTIONS.size)
        val protectedCount = HomeLayoutEngine.ALL_SECTIONS.count { it.zone == HomeSectionZone.PROTECTED }
        assertTrue(protectedCount >= 5)
        for (def in HomeLayoutEngine.ALL_SECTIONS) {
            val why = HomeLayoutEngine.buildPrivacySafeExplanation(
                sectionId = def.id,
                lowEnergyMode = true,
                openBlocksCount = 2,
                activeAlertsCount = 1,
                hasActiveBecoming = true
            )
            assertTrue("Missing explanation for ${def.id}", why.isNotBlank())
        }
    }
}
