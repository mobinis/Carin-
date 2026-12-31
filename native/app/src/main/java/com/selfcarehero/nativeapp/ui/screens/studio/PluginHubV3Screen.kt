package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.CxextPlatformEngine
import com.selfcarehero.nativeapp.plugins.ExtensionPlacementRegistry
import com.selfcarehero.nativeapp.plugins.InstalledPluginWorkspaceV2
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.clearPluginV2ExportPreview
import com.selfcarehero.nativeapp.ui.refreshPluginV3
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.confirmInstallPluginV2
import com.selfcarehero.nativeapp.ui.deletePluginV2OrphanedData
import com.selfcarehero.nativeapp.ui.dismissPendingPluginV2Import
import com.selfcarehero.nativeapp.ui.exportPluginV2Json
import com.selfcarehero.nativeapp.ui.uninstallPluginV3
import com.selfcarehero.nativeapp.ui.togglePluginV3Enabled
import com.selfcarehero.nativeapp.ui.openPluginWorkspaceV3
import com.selfcarehero.nativeapp.ui.loadInstalledPluginV3IntoBuilder
import com.selfcarehero.nativeapp.ui.loadInstalledPluginV2IntoBuilder
import com.selfcarehero.nativeapp.ui.openPluginWorkspaceV2
import com.selfcarehero.nativeapp.ui.openProjectInStudio
import com.selfcarehero.nativeapp.ui.rollbackPluginV2
import com.selfcarehero.nativeapp.ui.recoverPluginV2FromQuarantine
import com.selfcarehero.nativeapp.ui.stagePluginV2DraftForReview
import com.selfcarehero.nativeapp.ui.stagePluginV2ImportJson
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.togglePluginV2Enabled
import com.selfcarehero.nativeapp.ui.uninstallPluginV2
import com.selfcarehero.nativeapp.ui.updatePluginV2BuilderDraft
import com.selfcarehero.nativeapp.ui.updatePluginV2Capabilities

private enum class PluginHubTab(val id: String, val label: String) {
    INSTALLED("installed", "Installed"),
    BUILTIN("builtin", "Built-in"),
    TEMPLATES("templates", "Templates"),
    TRIGGERS("triggers", "Triggers"),
    PERMISSIONS("permissions", "Permissions")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginHubV3Screen(
    viewModel: SanctuaryViewModel,
    onOpenRunner: (String) -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val registry by viewModel.pluginV2Registry.collectAsState()
    val v3Registry by viewModel.extensionV3Registry.collectAsState()
    val v1Registry by viewModel.pluginRegistry.collectAsState()
    val pendingImport by viewModel.pendingPluginV2Import.collectAsState()
    val exportJsonPreview by viewModel.pluginV2ExportJsonPreview.collectAsState()
    val orphanedData by viewModel.pluginV2OrphanedData.collectAsState()
    val appState by viewModel.appState.collectAsState()
    val restoreReview by viewModel.extensionRestoreReview.collectAsState()
    val clipboard = LocalClipboardManager.current

    var activeTab by rememberSaveable { mutableStateOf(PluginHubTab.INSTALLED.id) }
    var importJsonInput by rememberSaveable { mutableStateOf("") }
    var uninstallTarget by remember { mutableStateOf<InstalledPluginWorkspaceV2?>(null) }

    val cxextCount = remember(appState.cxextState) {
        CxextPlatformEngine.sanitizeState(appState.cxextState).extensions.size
    }
    LaunchedEffect(Unit) { viewModel.refreshPluginV3() }
    val offlineTemplates = remember {
        StudioBlueprintEngine.templates().filterNot { it.id == "ai_console" }
    }
    val builtinCatalog = remember { StudioBlueprintEngine.templates() }
    var detailPluginId by rememberSaveable { mutableStateOf<String?>(null) }
    val detailPlugin = remember(detailPluginId, registry) { registry.firstOrNull { it.pluginId == detailPluginId } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .imePadding()
    ) {
        // Header Bar
        val sysPal = style.categoryPalette("systems")
        Surface(
            color = style.surface,
            border = BorderStroke(1.dp, sysPal.border),
            shape = RoundedCornerShape(style.cardCorner),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnSectionTitle(
                        title = "Plugins & Builder",
                        subtitle = "${registry.count { it.enabled }} active · $cxextCount trigger extension(s) · 100% offline",
                        categoryKey = "systems",
                        icon = CairnIcons.Wrench,
                        badgeText = "Local",
                        modifier = Modifier.weight(1f)
                    )
                    CairnPrimaryButton(
                        onClick = onOpenStudio,
                        containerColor = sysPal.main,
                        contentColor = style.onEmber,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open Visual Builder")
                    }
                }
                val pluginTabs = remember(registry.size, cxextCount, builtinCatalog.size) {
                    listOf(
                        CairnDomainTabItem(PluginHubTab.INSTALLED.id, "Installed", "systems", CairnIcons.Layers, registry.size),
                        CairnDomainTabItem(PluginHubTab.BUILTIN.id, "Built-in", "you", CairnIcons.BookOpen, builtinCatalog.size),
                        CairnDomainTabItem(PluginHubTab.TEMPLATES.id, "Templates", "joy", CairnIcons.Sparkles, offlineTemplates.size),
                        CairnDomainTabItem(PluginHubTab.TRIGGERS.id, "Triggers", "learning", CairnIcons.Zap, cxextCount),
                        CairnDomainTabItem(PluginHubTab.PERMISSIONS.id, "Permissions", "rest", CairnIcons.ShieldCheck)
                    )
                }
                CairnDomainTabStrip(
                    items = pluginTabs,
                    selectedValue = activeTab,
                    onSelect = { activeTab = it }
                )
            }
        }

        // Pending permission review banner (from Visual Builder or JSON import)
        pendingImport?.let { (pkg, report, diff) ->
            Surface(
                color = style.surfaceRaised,
                border = BorderStroke(1.5.dp, style.ember),
                shape = RoundedCornerShape(style.cardCorner),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Review '${pkg.name}'", style = MaterialTheme.typography.titleSmall, color = style.text)
                        CairnTagBadge(if (report.valid) "Valid" else "Fix Errors", isEmber = !report.valid)
                    }
                    Text(
                        "Requests ${pkg.requestedCapabilities.size} capability(ies) across ${pkg.screens.size} screen(s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    if (diff.addedCapabilities.isNotEmpty()) {
                        Text("New permissions: ${diff.addedCapabilities.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = style.warn)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.confirmInstallPluginV2(pkg.requestedCapabilities, pkg.placements)
                            },
                            enabled = report.valid,
                            modifier = Modifier.weight(1f)
                        ) { Text("Approve & Install") }
                        CairnSecondaryButton(
                            onClick = { viewModel.dismissPendingPluginV2Import() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel") }
                    }
                }
            }
        }

        when (PluginHubTab.entries.firstOrNull { it.id == activeTab } ?: PluginHubTab.INSTALLED) {
            PluginHubTab.INSTALLED -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    restoreReview?.let { review ->
                        item("restore_review") {
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Restore review", style = MaterialTheme.typography.titleSmall, color = style.text)
                                        CairnTagBadge("Staged", isEmber = true)
                                    }
                                    Text(review, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    Text("Restored extensions stay disabled until you review and enable them. No extension is auto-activated.", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnSecondaryButton(onClick = { viewModel.dismissExtensionRestoreReview() }) {
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (v1Registry.isNotEmpty()) {
                        item { Text("Installed V1 Extensions", style = MaterialTheme.typography.titleSmall, color = style.text) }
                        items(v1Registry, key = { "v1_${it.pluginId}_${it.installationId}" }) { v1 ->
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(v1.displayName, style = MaterialTheme.typography.titleSmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("v${v1.activeVersion} · ${v1.lifecycleState} · V1", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                    Text("Slots: ${v1.targetSlots.joinToString(", ").ifBlank { "(none)" }}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnSecondaryButton(onClick = { onOpenRunner(v1.pluginId) }) { Text("Open") }
                                    }
                                }
                            }
                        }
                        item { Text("Installed V2 Workspaces", style = MaterialTheme.typography.titleSmall, color = style.text) }
                    }
                    if (registry.isEmpty()) {
                        item {
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("No plugins installed yet", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    Text(
                                        "Pick a ready-made template or assemble your own offline workspace in the Visual Builder.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnPrimaryButton(onClick = { activeTab = PluginHubTab.TEMPLATES.id }) {
                                            Text("Browse Templates")
                                        }
                                        CairnSecondaryButton(onClick = onOpenStudio) {
                                            Text("Open Visual Builder")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(registry, key = { it.pluginId }) { plugin ->
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { detailPluginId = plugin.pluginId }
                                                .padding(end = 8.dp)
                                        ) {
                                            Text(plugin.name, style = MaterialTheme.typography.titleSmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "v${plugin.version} · ${plugin.grantedCapabilities.size} perm · ${plugin.activePlacements.size} placement(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text3
                                            )
                                            if (plugin.quarantined) {
                                                Text(
                                                    "Quarantined after repeated failures — open details to recover",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            Text("Tap for details", style = MaterialTheme.typography.labelSmall, color = style.ember)
                                        }
                                        CairnSwitch(
                                            checked = plugin.enabled,
                                            contentDescriptionLabel = "Enable ${plugin.name}",
                                            onCheckedChange = { enabled ->
                                                viewModel.togglePluginV2Enabled(plugin.pluginId, enabled)
                                            }
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnPrimaryButton(onClick = {
                                            viewModel.openPluginWorkspaceV2(plugin.pluginId)
                                            onOpenRunner(plugin.pluginId)
                                        }) { Text("Run") }
                                        CairnSecondaryButton(onClick = { detailPluginId = plugin.pluginId }) { Text("Details") }
                                        CairnSecondaryButton(onClick = {
                                            viewModel.loadInstalledPluginV2IntoBuilder(plugin.pluginId)
                                            onOpenStudio()
                                        }) { Text("Edit in Builder") }
                                        CairnSecondaryButton(onClick = {
                                            viewModel.exportPluginV2Json(plugin.pluginId)
                                        }) { Text("Export") }
                                        if (plugin.hasRollbackSnapshot) {
                                            CairnSecondaryButton(onClick = {
                                                viewModel.rollbackPluginV2(plugin.pluginId)
                                            }) { Text("Rollback") }
                                        }
                                        CairnSecondaryButton(onClick = {
                                            uninstallTarget = plugin
                                        }) { Text("Remove") }
                                    }
                                }
                            }
                        }
                    }
                    if (v3Registry.isNotEmpty()) {
                        item { Text("V3 Extensions", style = MaterialTheme.typography.titleSmall, color = style.text) }
                        items(v3Registry, key = { "v3_${it.pluginId}" }) { v3 ->
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(v3.name, style = MaterialTheme.typography.titleSmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "v${v3.version} · ${v3.grantedCapabilities.size} perm · ${v3.activePlacements.size} placement(s) · ${v3.lifecycleState}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text3
                                            )
                                        }
                                        CairnSwitch(
                                            checked = v3.enabled,
                                            contentDescriptionLabel = "Enable ${v3.name}",
                                            onCheckedChange = { enabled -> viewModel.togglePluginV3Enabled(v3.pluginId, enabled) }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnPrimaryButton(
                                            onClick = {
                                                viewModel.openPluginWorkspaceV3(v3.pluginId)
                                                onOpenRunner(v3.pluginId)
                                            }
                                        ) { Text("Run") }
                                        CairnSecondaryButton(
                                            onClick = { viewModel.loadInstalledPluginV3IntoBuilder(v3.pluginId); onOpenStudio() }
                                        ) { Text("Edit in Builder") }
                                        CairnSecondaryButton(
                                            onClick = {
                                                viewModel.uninstallPluginV3(v3.pluginId)
                                            }
                                        ) { Text("Remove") }
                                    }
                                }
                            }
                        }
                    }
                    if (orphanedData.isNotEmpty()) {
                        item {
                            Text("Saved Data From Removed Plugins", style = MaterialTheme.typography.titleSmall, color = style.text)
                        }
                        items(orphanedData, key = { "orphan_${it.pluginId}" }) { orphan ->
                            CairnCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(orphan.pluginName, style = MaterialTheme.typography.titleSmall, color = style.text)
                                        Text("${orphan.recordCount} saved record(s)", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                    }
                                    CairnSecondaryButton(onClick = {
                                        viewModel.deletePluginV2OrphanedData(orphan.pluginId)
                                    }) { Text("Delete Data") }
                                }
                            }
                        }
                    }
                }
            }

            PluginHubTab.BUILTIN -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        CairnSunkenBox(borderColor = style.line) {
                            Text(
                                "Built-in extensions ship with Cairn. They use the same capability and lifecycle surfaces as any other extension.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                    items(builtinCatalog, key = { "builtin_${it.id}" }) { tpl ->
                        val suggestedId = tpl.project.id.lowercase(java.util.Locale.US).replace(Regex("[^a-z0-9_]+"), "_").trim('_').ifBlank { "studio_plugin" }
                        val alreadyInstalled = registry.any { it.pluginId == suggestedId }
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge(if (alreadyInstalled) "Installed" else "Built-in", isEmber = !alreadyInstalled)
                                }
                                Text(tpl.tagline, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CairnPrimaryButton(
                                        enabled = !alreadyInstalled,
                                        onClick = {
                                            val pkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(tpl.project)
                                            viewModel.updatePluginV2BuilderDraft { pkg }
                                            viewModel.stagePluginV2DraftForReview(pkg)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (alreadyInstalled) "Installed" else "Install") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            val pkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(tpl.project)
                                            viewModel.openProjectInStudio(tpl.project)
                                            viewModel.updatePluginV2BuilderDraft { pkg }
                                            onOpenStudio()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Customize") }
                                }
                            }
                        }
                    }
                }
            }

            PluginHubTab.TEMPLATES -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Offline Starter Workspaces", style = MaterialTheme.typography.titleSmall, color = style.text)
                    }
                    items(offlineTemplates, key = { it.id }) { tpl ->
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge(tpl.badge, isEmber = tpl.badge == "Popular")
                                }
                                Text(tpl.tagline, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CairnPrimaryButton(
                                        onClick = {
                                            val pkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(tpl.project)
                                            viewModel.updatePluginV2BuilderDraft { pkg }
                                            viewModel.stagePluginV2DraftForReview(pkg)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Install") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            val pkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(tpl.project)
                                            viewModel.openProjectInStudio(tpl.project)
                                            viewModel.updatePluginV2BuilderDraft { pkg }
                                            onOpenStudio()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Customize") }
                                }
                            }
                        }
                    }
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Import Local Plugin JSON", style = MaterialTheme.typography.titleSmall, color = style.text)
                                OutlinedTextField(
                                    value = importJsonInput,
                                    onValueChange = { importJsonInput = it },
                                    placeholder = { Text("Paste Plugin Platform V2 JSON...") },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp)
                                )
                                CairnSecondaryButton(onClick = {
                                    viewModel.stagePluginV2ImportJson(importJsonInput)
                                }) { Text("Validate & Review") }
                            }
                        }
                    }
                }
            }

            PluginHubTab.TRIGGERS -> {
                CxextStudioSection(appState = appState, viewModel = viewModel)
            }

            PluginHubTab.PERMISSIONS -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        CairnSunkenBox(borderColor = style.ok) {
                            Text(
                                "Private journal text, PIN/security keys, and wake-up/medicine alarms are permanently inaccessible to all plugins and .cxext triggers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                        }
                    }
                    if (v1Registry.isNotEmpty()) {
                        item { Text("Installed V1 Extensions", style = MaterialTheme.typography.titleSmall, color = style.text) }
                        items(v1Registry, key = { "v1_${it.pluginId}_${it.installationId}" }) { v1 ->
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(v1.displayName, style = MaterialTheme.typography.titleSmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("v${v1.activeVersion} · ${v1.lifecycleState} · V1", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                    Text("Slots: ${v1.targetSlots.joinToString(", ").ifBlank { "(none)" }}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnSecondaryButton(onClick = { onOpenRunner(v1.pluginId) }) { Text("Open") }
                                    }
                                }
                            }
                        }
                        item { Text("Installed V2 Workspaces", style = MaterialTheme.typography.titleSmall, color = style.text) }
                    }
                    if (registry.isEmpty()) {
                        item {
                            CairnCard {
                                Text(
                                    "Install a plugin from Templates or build one in the Visual Builder to review its offline permissions here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                    }
                    items(registry, key = { "perm_${it.pluginId}" }) { plugin ->
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(plugin.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                PluginWorkspaceCapability.entries.forEach { cap ->
                                    val isGranted = cap.id in plugin.grantedCapabilities
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(cap.label, style = MaterialTheme.typography.bodySmall, color = style.text)
                                            Text(cap.id, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text3)
                                        }
                                        CairnSwitch(
                                            checked = isGranted,
                                            contentDescriptionLabel = cap.label,
                                            onCheckedChange = { checked ->
                                                val next = if (checked) {
                                                    (plugin.grantedCapabilities + cap.id).distinct()
                                                } else {
                                                    plugin.grantedCapabilities - cap.id
                                                }
                                                viewModel.updatePluginV2Capabilities(plugin.pluginId, next)
                                            }
                                        )
                                    }
                                    HorizontalDivider(color = style.line)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        StudioV3ReviewDialog(viewModel = viewModel)

// Export JSON Preview Dialog
    exportJsonPreview?.let { jsonText ->
        Dialog(onDismissRequest = { viewModel.clearPluginV2ExportPreview() }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Exported Plugin JSON", style = MaterialTheme.typography.titleMedium, color = style.text)
                    CairnSunkenBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = jsonText.take(2400),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(jsonText))
                                viewModel.showToast("Copied plugin JSON")
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Copy JSON") }
                        CairnSecondaryButton(
                            onClick = { viewModel.clearPluginV2ExportPreview() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Close") }
                    }
                }
            }
        }
    }

    // Per-extension detail (EXT-T7: capabilities w/ revoke, budgets, diagnostics, export, retention-aware remove)
    detailPlugin?.let { plugin ->
        Dialog(onDismissRequest = { detailPluginId = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .heightIn(max = 560.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(plugin.name, style = MaterialTheme.typography.titleMedium, color = style.text)
                         CairnTagBadge(
                             when {
                                 plugin.quarantined -> "Quarantined"
                                 plugin.enabled -> "Enabled"
                                 else -> "Disabled"
                             },
                             isEmber = plugin.enabled && !plugin.quarantined
                         )
                    }
                    Text("v${plugin.version} · plugin ${plugin.pluginId}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text3)
                    HorizontalDivider(color = style.line)
                    Text("Capabilities (revoke by toggling off)", style = MaterialTheme.typography.titleSmall, color = style.text)
                    if (plugin.grantedCapabilities.isEmpty()) {
                        Text("No capabilities granted.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                    plugin.grantedCapabilities.forEach { capId ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(capId, modifier = Modifier.weight(1f).padding(end = 8.dp), style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily), color = style.text)
                            CairnSwitch(checked = true, contentDescriptionLabel = "Revoke $capId", onCheckedChange = { checked ->
                                if (!checked) {
                                    viewModel.updatePluginV2Capabilities(plugin.pluginId, plugin.grantedCapabilities - capId)
                                }
                            })
                        }
                    }
                    HorizontalDivider(color = style.line)
                    Text("Placements & budgets", style = MaterialTheme.typography.titleSmall, color = style.text)
                    val placementsText = if (plugin.activePlacements.isEmpty()) "No active placements." else plugin.activePlacements.joinToString(", ") { id ->
                        val b = ExtensionPlacementRegistry.budgetFor(id)
                        "$id (max ${b.maxActivePlugins} active · ${b.maxNodesPerPlugin} nodes)"
                    }
                    Text(placementsText, style = MaterialTheme.typography.bodySmall, color = style.text2)
                    HorizontalDivider(color = style.line)
                    Text("Diagnostics", style = MaterialTheme.typography.titleSmall, color = style.text)
                    Text(
                        "State: ${if (plugin.quarantined) "quarantined" else if (plugin.enabled) "enabled" else "disabled"} · failures: ${plugin.failureCount}/${PluginWorkspaceV2Store.QUARANTINE_FAILURE_THRESHOLD} · rollback: ${if (plugin.hasRollbackSnapshot) "available (${plugin.previousVersion ?: "prev"})" else "none"} · package: ${plugin.packageSha256.take(12)}…",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    if (plugin.lastError.isNotBlank()) {
                        Text("Last error: ${plugin.lastError}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                    if (plugin.quarantined) {
                        CairnSecondaryButton(
                            onClick = { viewModel.recoverPluginV2FromQuarantine(plugin.pluginId) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Revalidate & Recover") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnSecondaryButton(onClick = { viewModel.exportPluginV2Json(plugin.pluginId) }, modifier = Modifier.weight(1f)) { Text("Export") }
                        CairnSecondaryButton(onClick = { uninstallTarget = plugin; detailPluginId = null }, modifier = Modifier.weight(1f)) { Text("Remove") }
                    }
                    CairnSecondaryButton(onClick = { detailPluginId = null }, modifier = Modifier.fillMaxWidth()) { Text("Close") }
                }
            }
        }
    }

    // Uninstall Confirmation Dialog
    uninstallTarget?.let { target ->
        Dialog(onDismissRequest = { uninstallTarget = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .heightIn(max = 460.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Remove '${target.name}'?", style = MaterialTheme.typography.titleMedium, color = style.text)
                    Text(
                        "You can keep its saved workspace records in case you reinstall later, or erase them completely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.uninstallPluginV2(target.pluginId, keepData = true)
                            uninstallTarget = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Remove & Keep Data") }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.uninstallPluginV2(target.pluginId, keepData = false)
                            uninstallTarget = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Remove & Delete Data") }
                    CairnSecondaryButton(
                        onClick = { uninstallTarget = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cancel") }
                }
            }
        }
    }
}
