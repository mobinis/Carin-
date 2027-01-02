package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CxextPlatformEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.deleteCxextExtension
import com.selfcarehero.nativeapp.ui.installCxextTemplate
import com.selfcarehero.nativeapp.ui.setCxextCapabilityGrant
import com.selfcarehero.nativeapp.ui.setCxextEnabled
import com.selfcarehero.nativeapp.ui.resetCxextExtension
import com.selfcarehero.nativeapp.ui.runCxextRule
import com.selfcarehero.nativeapp.ui.selectCxextExtension
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CxextStudioSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val platform = remember(appState.cxextState) {
        CxextPlatformEngine.sanitizeState(appState.cxextState)
    }
    val installed = remember(platform.extensions) { platform.extensions.values.toList() }
    val activeExt = platform.activeExtensionId?.let { platform.extensions[it] } ?: installed.firstOrNull()
    var pendingTemplate by remember { mutableStateOf<com.selfcarehero.nativeapp.domain.CxextManifest?>(null) }

    pendingTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { pendingTemplate = null },
            title = { Text("Install ${tpl.name}?") },
            text = {
                Text(
                    if (tpl.capabilities.isEmpty()) {
                        "This extension requests no capabilities."
                    } else {
                        "It requests these capabilities:\n" +
                            tpl.capabilities.joinToString("\n") { "• $it" } +
                            "\n\nNothing is granted unless you approve."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.installCxextTemplate(tpl.id, tpl.capabilities)
                    pendingTemplate = null
                }) { Text("Approve & install") }
            },
            dismissButton = {
                TextButton(onClick = { pendingTemplate = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = ".cxext Declarative Studio & Sandbox",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Bounded non-Turing AST runtime · Max ${CxextPlatformEngine.MAX_NODES_PER_SCREEN} nodes/screen · Auto-quarantine after ${CxextPlatformEngine.QUARANTINE_ERROR_THRESHOLD} errors.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CxextPlatformEngine.TEMPLATES.forEach { tpl ->
                            CairnSecondaryButton(
                                onClick = { pendingTemplate = tpl },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("+ ${tpl.name}") }
                        }
                    }
                    CairnSunkenBox {
                        Text(
                            text = "Never-Grant Denylist: ${CxextPlatformEngine.NEVER_GRANT_DENYLIST.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.danger
                        )
                    }
                }
            }
        }

        items(installed, key = { it.manifest.id }) { ext ->
            val selected = ext.manifest.id == activeExt?.manifest?.id
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ext.manifest.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "${ext.manifest.provenance} · ${ext.status} · Granted: " +
                                    ext.grantedCapabilities.ifEmpty { listOf("none") }.joinToString(", "),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = if (ext.status == "QUARANTINED") style.danger else style.text3
                            )
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.selectCxextExtension(ext.manifest.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(if (selected) "Selected" else "Inspect") }
                    }
                    if (ext.numericState.isNotEmpty()) {
                        CairnSunkenBox {
                            Text(
                                text = ext.numericState.entries.joinToString(" · ") { "${it.key}: ${it.value}" },
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                color = style.text
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ext.manifest.rules.forEach { r ->
                            CairnPrimaryButton(
                                onClick = { viewModel.runCxextRule(ext.manifest.id, r.id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(r.triggerLabel) }
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.resetCxextExtension(ext.manifest.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Reset") }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ext.manifest.capabilities.forEach { cap ->
                            val granted = cap in ext.grantedCapabilities
                            CairnSecondaryButton(
                                onClick = { viewModel.setCxextCapabilityGrant(ext.manifest.id, cap, !granted) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(if (granted) "Revoke $cap" else "Grant $cap") }
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.setCxextEnabled(ext.manifest.id, ext.status != "ACTIVE") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(if (ext.status == "ACTIVE") "Disable" else "Enable") }
                        CairnSecondaryButton(
                            onClick = { viewModel.deleteCxextExtension(ext.manifest.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Delete") }
                    }
                }
            }
        }
    }
}
