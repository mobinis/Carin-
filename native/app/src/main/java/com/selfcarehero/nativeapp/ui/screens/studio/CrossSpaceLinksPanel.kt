package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CrossSpaceDevelopmentModule
import com.selfcarehero.nativeapp.domain.CrossSpaceEdgeRecord
import com.selfcarehero.nativeapp.domain.CrossSpaceLinkCandidates
import com.selfcarehero.nativeapp.domain.CrossSpaceTargetKind
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.launch

/**
 * PDM-T4: production module catalog for cross-space pickers on non-You
 * surfaces. Reuses the same v3 controller/store as the Develop card so hidden
 * and archived modules are excluded by their persisted layout flags.
 */
@Composable
fun rememberCrossSpaceModuleCatalog(): List<CrossSpaceDevelopmentModule> {
    val controller = rememberDevelopmentModulesController()
    LaunchedEffect(controller) { controller.refresh() }
    return controller.entries.map { entry ->
        CrossSpaceDevelopmentModule(
            id = entry.installed.pluginId,
            name = entry.installed.name,
            archived = entry.layout.archived,
            hidden = entry.layout.hidden,
            enabled = entry.installed.enabled
        )
    }
}

/**
 * PDM-T4: reusable by-id cross-space links section for non-module surfaces
 * (Plan task, Vault item, Learn item). It lists edges incident to
 * ([sourceKind], [sourceId]), removes them, and adds new by-id links through
 * the host callbacks (wired to SanctuaryViewModel).
 *
 * The panel owns no canonical data and never copies a linked payload; it only
 * renders and mutates the shared `cairn_cross_space_edges` store via callbacks.
 * Candidate filtering (self + already-connected endpoints, both directions)
 * and title resolution come from [CrossSpaceLinkCandidates].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrossSpaceLinksPanel(
    sourceKind: String,
    sourceId: String,
    appState: AppState?,
    modules: List<CrossSpaceDevelopmentModule>,
    onListEdges: suspend (String, String) -> List<CrossSpaceEdgeRecord>,
    onAddEdge: suspend (sourceKind: String, sourceId: String, targetKind: String, targetId: String, note: String) -> Boolean,
    onRemoveEdge: (edgeId: String) -> Unit,
    modifier: Modifier = Modifier,
    heading: String = "Cross-space links"
) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    val sourceTargetKind = CrossSpaceTargetKind.fromId(sourceKind)

    var edges by remember(sourceKind, sourceId) {
        mutableStateOf<List<CrossSpaceEdgeRecord>>(emptyList())
    }
    var showPicker by remember(sourceKind, sourceId) { mutableStateOf(false) }
    var note by remember(sourceKind, sourceId) { mutableStateOf("") }

    // onListEdges is suspend so hosts can read the file-backed store off the
    // main thread (the ViewModel helper dispatches to its IO dispatcher).
    LaunchedEffect(sourceKind, sourceId) {
        edges = runCatching { onListEdges(sourceKind, sourceId) }.getOrDefault(emptyList())
    }

    val candidates = remember(appState, modules, edges, sourceKind, sourceId) {
        val kind = CrossSpaceTargetKind.fromId(sourceKind)
        if (kind == null) {
            emptyList()
        } else {
            CrossSpaceLinkCandidates.forSource(
                state = appState,
                sourceKind = kind,
                sourceId = sourceId,
                modules = modules,
                existingEdges = edges
            )
        }
    }
    val titles = remember(appState, modules) {
        CrossSpaceLinkCandidates.endpointTitles(appState, modules)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            color = style.text
        )

        if (edges.isEmpty()) {
            CairnSunkenBox {
                Text(
                    "No links yet. Connect this record to a module or another space by id — the linked record is never copied or changed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        } else {
            edges.forEach { edge ->
                val other = CrossSpaceLinkCandidates.otherEndpoint(edge, sourceKind, sourceId)
                val endpointLabel = if (other != null) {
                    val (otherKind, otherId) = other
                    val kindLabel = CrossSpaceTargetKind.fromId(otherKind)?.label ?: otherKind
                    val title = titles[CrossSpaceLinkCandidates.endpointKey(otherKind, otherId)]
                    if (!title.isNullOrBlank()) "$kindLabel · $title"
                    else "$kindLabel · ${otherId.take(28)}"
                } else {
                    "${edge.sourceKind}:${edge.sourceId} → ${edge.targetKind}:${edge.targetId}"
                }
                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = endpointLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                            if (edge.note.isNotBlank()) {
                                Text(
                                    text = edge.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                        }
                        CairnSecondaryButton(onClick = {
                            onRemoveEdge(edge.edgeId)
                            edges = edges.filterNot { it.edgeId == edge.edgeId }
                        }) {
                            Text("Remove")
                        }
                    }
                }
            }
        }

        if (sourceTargetKind != null) {
            CairnSecondaryButton(onClick = {
                showPicker = !showPicker
                if (!showPicker) note = ""
            }) {
                Text(if (showPicker) "Cancel add link" else "Add link")
            }

            if (showPicker) {
                if (candidates.isEmpty()) {
                    CairnSunkenBox {
                        Text(
                            "No more linkable records found. Existing links and this record itself are hidden.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(160) },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        candidates.forEach { candidate ->
                            CairnSecondaryButton(onClick = {
                                scope.launch {
                                    val saved = onAddEdge(
                                        sourceKind,
                                        sourceId,
                                        candidate.kind.id,
                                        candidate.id,
                                        note.trim()
                                    )
                                    if (saved) {
                                        note = ""
                                        showPicker = false
                                        edges = runCatching {
                                            onListEdges(sourceKind, sourceId)
                                        }.getOrDefault(edges)
                                    }
                                }
                            }) {
                                Text(
                                    "${candidate.kind.label}: ${candidate.title.take(24)}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Text(
                        "Picking a record adds a by-id link only. The canonical record is never copied or changed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text3
                    )
                }
            }
        }
    }
}
