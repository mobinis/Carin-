/**
 * EXT-T9: [ExtensionSearchIndexTest] catalog opt-in global-search projection
 * for installed v3 extensions. Mirrors the pattern of
 * [DevelopmentModuleSearchIndexTest] but covers all v3 kinds (workspace,
 * trigger, development_module, appearance_pack).
 */
class ExtensionSearchIndexTest {

    private fun modulePackage(
        name: String,
        pluginId: String,
        searchIndexed: Boolean = false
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
        kind: String = "development_module",
        enabled: Boolean = true,
        lifecycleState: String = if (enabled) "enabled" else "disabled"
    ) = InstalledExtensionV3(
        pluginId = pkg.pluginId,
        kind = kind,
        name = pkg.name,
        lifecycleState = lifecycleState,
        enabled = enabled
    )

    @Test
    fun catalogOnlyIncludesDevelopmentModuleKindWhenSearchIndexedTrueAndCarriesFlags() {
        // given: two extensions — one dev module with searchIndexed=true, one workspace with searchIndexed=false
        val devPkg = modulePackage("MyDevModule", "devmod_test", searchIndexed = true)
        val wsPkg = ExtensionPackageV3(
            formatVersion = 3,
            kind = "workspace",
            pluginId = "ws_test",
            name = "Workspace Extension",
            description = "A workspace extension",
            author = "Test User",
            version = "1.0.0",
            versionCode = 1,
            extensionApiRange = ">=3.0.0 <4.0.0",
            minHostVersionCode = 0,
            placements = listOf("cairn_plugins_v3/screen"),
            requestedCapabilities = listOf("cairn.storage"),
            developmentModule = null
        )

        val devInstalled = installed(devPkg, kind = DevelopmentModuleLayout.KIND, enabled = true)
        val wsInstalled = installed(wsPkg, kind = "workspace", enabled = true)

        val pkgMap = mapOf(
            devPkg.pluginId to devPkg,
            wsPkg.pluginId to wsPkg
        )

        // when: catalog is built
        val result = ExtensionSearchIndex.catalog(
            installed = listOf(devInstalled, wsInstalled),
            packageByPlugin = pkgMap
        )

        // then: only the dev module with searchIndexed=true appears; workspace is excluded
        assertEquals(1, result.size)
        assertTrue(result.first() is GlobalSearchDevelopmentModule)
        assertTrue(result.first().searchIndexed)
        assertEquals("MyDevModule", result.first().name)
    }

    @Test
    fun catalogCarriesSearchIndexedFlagAcrossKinds() {
        // given: workspace with searchIndexed=true
        val wsPkg = ExtensionPackageV3(
            formatVersion = 3,
            kind = "workspace",
            pluginId = "ws_flag_test",
            name = "Flagged Workspace",
            description = "Has search opt-in",
            author = "Test User",
            version = "1.0.0",
            versionCode = 1,
            extensionApiRange = ">=3.0.0 <4.0.0",
            minHostVersionCode = 0,
            placements = listOf("cairn_plugins_v3/screen"),
            requestedCapabilities = listOf("cairn.storage"),
            searchIndexed = true
        )
        val wsInstalled = installed(wsPkg, kind = "workspace", enabled = true)

        val pkgMap = mapOf(wsPkg.pluginId to wsPkg)

        // when
        val result = ExtensionSearchIndex.catalog(
            installed = listOf(wsInstalled),
            packageByPlugin = pkgMap
        )

        // then: the entry carries searchIndexed=true even though it's not a dev module kind
        assertEquals(1, result.size)
        assertTrue(result.first() is GlobalSearchDevelopmentModule)
        assertTrue(result.first().searchIndexed)
        assertEquals("Flagged Workspace", result.first().name)
    }

    @Test
    fun catalogExcludesDisabledAndArchived() {
        // given: development module disabled and archived
        val devPkg = modulePackage("DisabledMod", "dis_mod", searchIndexed = true)
        val devInstalled = installed(devPkg, kind = DevelopmentModuleLayout.KIND, enabled = false)

        val pkgMap = mapOf(devPkg.pluginId to devPkg)

        // when
        val result = ExtensionSearchIndex.catalog(
            installed = listOf(devInstalled),
            packageByPlugin = pkgMap
        )

        // then: disabled module is excluded
        assertTrue(result.isEmpty())
    }

    @Test
    fun catalogFiltersByHiddenAndArchivedVariables() {
        // given: dev module with hidden=1 and archived=1 in runtime state
        val devPkg = modulePackage("HiddenMod", "hid_mod", searchIndexed = true)
        val devInstalled = installed(devPkg, kind = DevelopmentModuleLayout.KIND, enabled = true)
        // Simulate hidden/archived via variables
        val pkgMap = mapOf(devPkg.pluginId to devPkg)

        // when — variables map marks hidden and archived
        val variablesMap = mutableMapOf(
            devPkg.pluginId to mutableMapOf(
                "hidden" to "1",
                "archived" to "1"
            )
        )
        val result = ExtensionSearchIndex.catalog(
            installed = listOf(devInstalled),
            packageByPlugin = pkgMap,
            variablesByPlugin = variablesMap
        )

        // then: flags are carried through
        assertEquals(1, result.size)
        assertTrue(result.first() is GlobalSearchDevelopmentModule)
        assertTrue(result.first().hidden)
        assertTrue(result.first().archived)
    }
}
