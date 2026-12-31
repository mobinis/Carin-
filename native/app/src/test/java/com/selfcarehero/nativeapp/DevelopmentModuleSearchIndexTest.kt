package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DevelopmentModuleSearchIndex
import com.selfcarehero.nativeapp.domain.GlobalSearchActionKind
import com.selfcarehero.nativeapp.domain.GlobalSearchEngine
import com.selfcarehero.nativeapp.domain.GlobalSearchFilterCategory
import com.selfcarehero.nativeapp.domain.GlobalSearchStatusFilter
import com.selfcarehero.nativeapp.domain.GlobalSearchWorkspaceFilter
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleLayout
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.InstalledExtensionV3
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PDM-T4/EXT-T9: opt-in search indexing for development modules. */
class DevelopmentModuleSearchIndexTest {

    private fun modulePackage(
        name: String,
        pluginId: String,
        searchIndexed: Boolean
    ): ExtensionPackageV3 {
        val base = DevelopmentModuleFactory.createPackage(
            displayName = name,
            templateId = DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING,
            pluginId = pluginId
        )
        val spec = base.developmentModule!!.copy(searchIndexed = searchIndexed)
        return base.copy(developmentModule = spec)
    }

    private fun installed(
        pkg: ExtensionPackageV3,
        kind: String = DevelopmentModuleLayout.KIND,
        enabled: Boolean = true,
        lifecycleState: String = if (enabled) ExtensionPlatformV3Store.STATE_ENABLED else ExtensionPlatformV3Store.STATE_DISABLED
    ) = InstalledExtensionV3(
        pluginId = pkg.pluginId,
        kind = kind,
        name = pkg.name,
        lifecycleState = lifecycleState,
        enabled = enabled
    )

    @Test
    fun catalogOnlyIncludesModuleKindAndCarriesOptInAndLayoutFlags() {
        val indexed = modulePackage("Public Speaking Studio", "devmod_public_speaking", searchIndexed = true)
        val unindexed = modulePackage("Quiet Notes", "devmod_quiet_notes", searchIndexed = false)
        val otherKind = indexed.copy(kind = "workspace", pluginId = "devmod_other_kind")
        val installedList = listOf(
            installed(indexed),
            installed(unindexed, enabled = false),
            installed(otherKind)
        )
        val packages = listOf(indexed, unindexed, otherKind).associateBy { it.pluginId }

        val catalog = DevelopmentModuleSearchIndex.catalog(
            installed = installedList,
            packageByPlugin = packages,
            variablesByPlugin = mapOf(
                "devmod_quiet_notes" to mapOf(
                    DevelopmentModuleLayout.KEY_HIDDEN to "1",
                    DevelopmentModuleLayout.KEY_ARCHIVED to "1"
                )
            )
        )
        assertEquals(2, catalog.size)
        val speaking = catalog.first { it.id == "devmod_public_speaking" }
        assertEquals("Public Speaking Studio", speaking.name)
        assertTrue(speaking.searchIndexed)
        assertFalse(speaking.hidden)
        assertFalse(speaking.archived)
        assertTrue(speaking.enabled)
        assertTrue(speaking.keywords.contains("Pace") || speaking.keywords.isNotBlank())

        val quiet = catalog.first { it.id == "devmod_quiet_notes" }
        assertFalse(quiet.searchIndexed)
        assertTrue(quiet.hidden)
        assertTrue(quiet.archived)
        assertFalse(quiet.enabled)
    }

    @Test
    fun unindexedOrHiddenModulesNeverAppearInSearchResults() {
        val indexed = modulePackage("Public Speaking Studio", "devmod_public_speaking", searchIndexed = true)
        val hidden = modulePackage("Public Speaking Hidden", "devmod_speaking_hidden", searchIndexed = true)
        val unindexed = modulePackage("Public Speaking Unindexed", "devmod_speaking_unindexed", searchIndexed = false)
        val catalog = DevelopmentModuleSearchIndex.catalog(
            installed = listOf(installed(indexed), installed(hidden), installed(unindexed)),
            packageByPlugin = listOf(indexed, hidden, unindexed).associateBy { it.pluginId },
            variablesByPlugin = mapOf(
                "devmod_speaking_hidden" to mapOf(DevelopmentModuleLayout.KEY_HIDDEN to "1")
            )
        )

        val response = GlobalSearchEngine.search(
            state = AppState(),
            query = "Public Speaking",
            developmentModules = catalog
        )
        val moduleResults = response.results.filter { it.actionKind == GlobalSearchActionKind.OPEN_DEV_MODULE }
        assertEquals(1, moduleResults.size)
        val only = moduleResults.single()
        assertEquals("devmod_public_speaking", only.targetId)
        assertEquals("Development Module", only.typeLabel)
        assertEquals(GlobalSearchFilterCategory.LEARNING, only.category)
        assertEquals("You", only.workspaceOwner)
        assertEquals("Active", only.badge)

        val youSpace = GlobalSearchEngine.searchWithFilters(
            state = AppState(),
            query = "Public Speaking",
            selectedWorkspace = GlobalSearchWorkspaceFilter.YOU,
            developmentModules = catalog
        )
        assertEquals(
            1,
            youSpace.results.count { it.actionKind == GlobalSearchActionKind.OPEN_DEV_MODULE }
        )

        val withoutCatalog = GlobalSearchEngine.search(
            state = AppState(),
            query = "Public Speaking"
        )
        assertTrue(withoutCatalog.results.none { it.actionKind == GlobalSearchActionKind.OPEN_DEV_MODULE })
    }

    @Test
    fun pausedArchivedAndSearchableKeywordsUseHonestBadgesAndStatusFilters() {
        val paused = modulePackage("Paused Practice", "devmod_paused_practice", searchIndexed = true)
        val archived = modulePackage("Archived Practice", "devmod_archived_practice", searchIndexed = true)
        val catalog = DevelopmentModuleSearchIndex.catalog(
            installed = listOf(
                installed(paused, enabled = false),
                installed(archived, enabled = false)
            ),
            packageByPlugin = listOf(paused, archived).associateBy { it.pluginId },
            variablesByPlugin = mapOf(
                "devmod_archived_practice" to mapOf(DevelopmentModuleLayout.KEY_ARCHIVED to "1")
            )
        )

        val activeSearch = GlobalSearchEngine.search(
            state = AppState(),
            query = "Practice",
            developmentModules = catalog
        )
        val activeModules = activeSearch.results.filter { it.actionKind == GlobalSearchActionKind.OPEN_DEV_MODULE }
        assertEquals(1, activeModules.size)
        assertEquals("devmod_paused_practice", activeModules.single().targetId)
        assertEquals("Paused", activeModules.single().badge)

        val archivedSearch = GlobalSearchEngine.searchWithFilters(
            state = AppState(),
            query = "Practice",
            selectedStatus = GlobalSearchStatusFilter.ARCHIVED,
            developmentModules = catalog
        )
        val archivedModules = archivedSearch.results.filter { it.actionKind == GlobalSearchActionKind.OPEN_DEV_MODULE }
        assertEquals(1, archivedModules.size)
        assertEquals("devmod_archived_practice", archivedModules.single().targetId)
        assertEquals("Archived", archivedModules.single().badge)
        assertEquals("archived", archivedModules.single().statusBucket)

        // Skill/subdomain keywords are searchable, but free-text progress is never in the projection.
        val keywordSearch = GlobalSearchEngine.search(
            state = AppState(),
            query = "Pace",
            developmentModules = catalog
        )
        assertTrue(keywordSearch.results.any { it.actionKind == GlobalSearchActionKind.OPEN_DEV_MODULE })
    }

    @Test
    fun deepLinkShapeIsSanitizedToTheDevmodNamespace() {
        val link = DevelopmentModuleSearchIndex.deepLinkFor("devmod_public_speaking")
        assertEquals("plugin://devmod_public_speaking/", link)
        assertNotNull(link)
        val parsed = PluginWorkspaceV2Runtime.parseDeepLink(link!!)
        assertEquals("devmod_public_speaking", parsed?.first)
        assertNull(parsed?.second)

        assertNull(DevelopmentModuleSearchIndex.deepLinkFor("other_plugin"))
        assertNull(DevelopmentModuleSearchIndex.deepLinkFor("devmod_Bad-Id"))
        assertNull(DevelopmentModuleSearchIndex.deepLinkFor("devmod_../escape"))
        assertNull(DevelopmentModuleSearchIndex.deepLinkFor("devmod_"))
        assertNull(DevelopmentModuleSearchIndex.deepLinkFor("devmod_" + "a".repeat(60)))
        assertNotNull(DevelopmentModuleSearchIndex.deepLinkFor("devmod_ok_123"))
    }
}
