package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.plugins.PluginPlacementOption
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.confirmInstallPluginV3
import com.selfcarehero.nativeapp.ui.deleteStudioV3Draft
import com.selfcarehero.nativeapp.ui.dismissPendingPluginV3Import
import com.selfcarehero.nativeapp.ui.loadStudioV3Draft
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * EXT-T8: full v3 validation/review dialog. Nothing is installed until the
 * user explicitly approves the selected capabilities and placements.
 */
@Composable
fun StudioV3ReviewDialog(viewModel: SanctuaryViewModel) {
    val style = LocalSanctuaryStyle.current
    val pending by viewModel.pendingPluginV3Import.collectAsState()
    val item = pending ?: return

    var selectedCaps by remember(item.extensionPackage.pluginId, item.extensionPackage.versionCode) {
        mutableStateOf(item.extensionPackage.requestedCapabilities.toSet())
    }
    var selectedPlacements by remember(item.extensionPackage.pluginId, item.extensionPackage.versionCode) {
        mutableStateOf(item.extensionPackage.placements.toSet())
    }

    val pkg = item.extensionPackage
    Dialog(onDismissRequest = { viewModel.dismissPendingPluginV3Import() }) {
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, style.line)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Review & Install V3", style = MaterialTheme.typography.titleMedium, color = style.text)
                        Text(pkg.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                        Text(
                            "${pkg.pluginId} · v${pkg.version} (${pkg.versionCode})",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                    }
                    CairnTagBadge(if (item.report.valid) "Valid" else "Fix Errors", isEmber = !item.report.valid)
                }

                if (item.existing != null) {
                    CairnTagBadge("Update from v${item.existing.version}", isEmber = true)
                }

                Text(
                    "${pkg.screens.size} screen(s) · ${pkg.workflows.size} workflow(s) · " +
                        "${pkg.collections.size} collection(s) · ${pkg.variables.size} variable(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                if (item.report.issues.isNotEmpty()) {
                    HorizontalDivider(color = style.line)
                    Text("Validation report", style = MaterialTheme.typography.titleSmall, color = style.text)
                    item.report.issues.forEach { issue ->
                        val isError = issue.severity == "error"
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${if (isError) "ERROR" else "WARN"} · ${issue.location}: ${issue.headline}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isError) MaterialTheme.colorScheme.error else style.warn
                            )
                            if (issue.fixHint.isNotBlank()) {
                                Text(issue.fixHint, style = MaterialTheme.typography.labelSmall, color = style.text2)
                            }
                        }
                    }
                }

                if (item.warnings.isNotEmpty()) {
                    HorizontalDivider(color = style.line)
                    Text("Compiler notes", style = MaterialTheme.typography.titleSmall, color = style.text)
                    item.warnings.distinct().take(12).forEach { warning ->
                        Text("• $warning", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                }

                HorizontalDivider(color = style.line)
                Text("Capabilities (deny any you do not want to grant)", style = MaterialTheme.typography.titleSmall, color = style.text)
                if (pkg.requestedCapabilities.isEmpty()) {
                    Text("No special capabilities requested; isolated storage only.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                pkg.requestedCapabilities.forEach { cap ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            cap,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                        CairnSwitch(
                            checked = cap in selectedCaps,
                            contentDescriptionLabel = "Grant $cap",
                            onCheckedChange = { checked ->
                                selectedCaps = if (checked) selectedCaps + cap else selectedCaps - cap
                            }
                        )
                    }
                }

                HorizontalDivider(color = style.line)
                Text("Placements", style = MaterialTheme.typography.titleSmall, color = style.text)
                pkg.placements.forEach { placementId ->
                    val label = PluginPlacementOption.entries.firstOrNull { it.id == placementId }?.label ?: placementId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(label, style = MaterialTheme.typography.bodySmall, color = style.text)
                            Text(placementId, style = MaterialTheme.typography.labelSmall, color = style.text3)
                        }
                        CairnSwitch(
                            checked = placementId in selectedPlacements,
                            contentDescriptionLabel = "Enable placement $label",
                            onCheckedChange = { checked ->
                                selectedPlacements = if (checked) selectedPlacements + placementId
                                else selectedPlacements - placementId
                            }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.confirmInstallPluginV3(
                                approvedCapabilities = selectedCaps.toList(),
                                selectedPlacements = selectedPlacements.toList()
                            )
                        },
                        enabled = item.report.valid,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(if (item.existing != null) "Approve & Update" else "Approve & Install") }
                    CairnSecondaryButton(
                        onClick = { viewModel.dismissPendingPluginV3Import() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Cancel") }
                }
            }
        }
    }
}

/** EXT-T8: saved Studio V3 drafts browser. Drafts never auto-install. */
@Composable
fun StudioV3DraftsDialog(
    viewModel: SanctuaryViewModel,
    onDismiss: () -> Unit,
    onOpenDraft: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val drafts by viewModel.studioV3Drafts.collectAsState()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, style.line)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Studio Drafts", style = MaterialTheme.typography.titleMedium, color = style.text)
                if (drafts.isEmpty()) {
                    Text(
                        "No saved drafts yet. Use “Save Draft” in the builder to keep a local copy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                drafts.forEach { draft ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(draft.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                        Text(
                            "${draft.screenCount} screen(s) · ${draft.blockCount} block(s) · ${draft.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnPrimaryButton(
                                onClick = {
                                    viewModel.loadStudioV3Draft(draft.id)
                                    onOpenDraft()
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Open") }
                            CairnSecondaryButton(
                                onClick = { viewModel.deleteStudioV3Draft(draft.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Delete") }
                        }
                        HorizontalDivider(color = style.line)
                    }
                }
                CairnSecondaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Close") }
            }
        }
    }
}
