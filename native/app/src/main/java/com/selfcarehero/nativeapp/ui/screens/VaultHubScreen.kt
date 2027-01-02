package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.domain.CaptureStatus
import com.selfcarehero.nativeapp.domain.CrossSpaceIntegrationEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EdgeProvenance
import com.selfcarehero.nativeapp.domain.GlobalSearchActionKind
import com.selfcarehero.nativeapp.domain.KnowledgeGraphIntegrityEngine
import com.selfcarehero.nativeapp.domain.VaultResourceStatusFilter
import com.selfcarehero.nativeapp.domain.VaultResourceType
import com.selfcarehero.nativeapp.domain.VaultReturnContext
import com.selfcarehero.nativeapp.domain.VaultSection
import com.selfcarehero.nativeapp.domain.VaultWorkspaceEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.approveVaultSuggestedEdge
import com.selfcarehero.nativeapp.ui.components.CairnBannerTone
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatusBanner
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.openCuratedResourceDetail
import com.selfcarehero.nativeapp.ui.openFieldbook
import com.selfcarehero.nativeapp.ui.openResourceCapture
import com.selfcarehero.nativeapp.ui.practiceEnglishPlaybook
import com.selfcarehero.nativeapp.ui.rejectVaultSuggestedEdge
import com.selfcarehero.nativeapp.ui.selectClxPackage
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Hybrid Vault knowledge studio organizing Cairn's personal-information spaces
 * without duplicating storage or bypassing existing PIN/biometric locks:
 * - Primary PDF p. 150 areas: Explore, Capture, Notes, Collections, Connections, Knowledge Map, Recent
 * - Preserved Cairn sections: Journal (privacy-redacted), Playbooks, Records (Life Atlas), Resources
 */
private val PRIMARY_VAULT_SECTIONS = listOf(
    VaultSection.OVERVIEW to "Explore",
    VaultSection.INBOX to "Capture",
    VaultSection.KNOWLEDGE to "Notes",
    VaultSection.COLLECTIONS to "Collections",
    VaultSection.CONNECTIONS to "Connections",
    VaultSection.STRUCTURE to "Knowledge Map",
    VaultSection.RECENT to "Recent"
)

private val MORE_VAULT_SECTIONS = listOf(
    VaultSection.JOURNAL to "Journal",
    VaultSection.PLAYBOOKS to "Playbooks",
    VaultSection.RECORDS to "Records",
    VaultSection.RESOURCES to "Resources"
)

@Composable
fun VaultHubScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val journalHomeSummary by viewModel.journalHomeSummary.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()

    var todayStr by rememberSaveable { mutableStateOf(DateTimeUtils.todayStr()) }
    var activeSectionId by rememberSaveable { mutableStateOf(VaultSection.OVERVIEW.id) }
    var inboxStatusId by rememberSaveable { mutableStateOf(CaptureStatus.INBOX.id) }
    var resourceTypeId by rememberSaveable { mutableStateOf(VaultResourceType.ALL.id) }
    var resourceQuery by rememberSaveable { mutableStateOf("") }
    var resourceTopic by rememberSaveable { mutableStateOf<String?>(null) }
    var resourceStatusId by rememberSaveable { mutableStateOf(VaultResourceStatusFilter.ALL.id) }
    var playbookCategoryId by rememberSaveable { mutableStateOf("all") }
    var expandedPlaybookId by rememberSaveable { mutableStateOf<String?>(null) }
    var connectionProvenanceFilterId by rememberSaveable { mutableStateOf<String?>(null) }
    var connectionQuery by rememberSaveable { mutableStateOf("") }
    var mapFocusedNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var mapShowFullNetwork by rememberSaveable { mutableStateOf(false) }
    var mapDepth by rememberSaveable { mutableStateOf(1) }
    var mapListQuery by rememberSaveable { mutableStateOf("") }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val freshToday = DateTimeUtils.todayStr()
        if (freshToday != todayStr) {
            todayStr = freshToday
        }
    }

    val activeSection = VaultSection.entries.firstOrNull { it.id == activeSectionId } ?: VaultSection.OVERVIEW
    val inboxStatus = CaptureStatus.entries.firstOrNull { it.id == inboxStatusId } ?: CaptureStatus.INBOX
    val connectionProvenanceFilter = EdgeProvenance.fromId(connectionProvenanceFilterId)
    val vaultSectionRequest by viewModel.vaultSectionRequest.collectAsState()
    val pendingReturnContext by viewModel.vaultReturnContext.collectAsState()
    LaunchedEffect(vaultSectionRequest, pendingReturnContext) {
        val requested = vaultSectionRequest
        if (requested != null) {
            if (VaultSection.entries.any { it.id == requested }) activeSectionId = requested
            viewModel.consumeVaultSectionRequest()
        } else if (pendingReturnContext != null) {
            val restored = viewModel.consumeVaultReturnContext()
            if (restored != null) {
                if (VaultSection.entries.any { it.id == restored.sectionId }) {
                    activeSectionId = restored.sectionId
                }
                mapFocusedNodeId = restored.focusedNodeId
                mapShowFullNetwork = restored.showFullNetwork
                mapDepth = restored.neighborhoodDepth
                mapListQuery = restored.mapQuery
                connectionQuery = restored.connectionQuery
                connectionProvenanceFilterId = restored.connectionProvenanceId
                resourceQuery = restored.resourceQuery
            }
        }
    }
    val resourceType = VaultResourceType.entries.firstOrNull { it.id == resourceTypeId } ?: VaultResourceType.ALL
    val resourceStatus = VaultResourceStatusFilter.entries.firstOrNull { it.id == resourceStatusId }
        ?: VaultResourceStatusFilter.ALL

    // Extra defense-in-depth: apply FLAG_SECURE when viewing the Journal privacy section while App Lock is on
    ScreenSecurityEffect(secure = appState.pinLockEnabled && activeSection == VaultSection.JOURNAL)

    val snapshot = remember(appState, journalHomeSummary, isUnlocked, prefs.biometricUnlockEnabled, todayStr) {
        VaultWorkspaceEngine.buildSnapshot(
            state = appState,
            journalHomeSummary = journalHomeSummary,
            isUnlocked = isUnlocked,
            biometricPrefsEnabled = prefs.biometricUnlockEnabled,
            todayStr = todayStr
        )
    }
    val collections = remember(appState.fieldbookCollections, appState.fieldbookGuides) {
        KnowledgeGraphIntegrityEngine.buildCollectionsSummary(appState)
    }
    val connections = remember(appState.nodes, appState.habitStacks, appState.fieldbookGuides, appState.learnedItems, appState.bookResources, appState.userSettings) {
        KnowledgeGraphIntegrityEngine.buildCanonicalConnections(appState, includeArchived = false)
    }
    val rejectedEdgeCount = remember(appState.userSettings) {
        KnowledgeGraphIntegrityEngine.readRejectedEdgeKeys(appState.userSettings).size
    }
    val recentItems = remember(appState.captureInbox, appState.fieldbookGuides, appState.learnedItems) {
        KnowledgeGraphIntegrityEngine.buildRecentVaultItems(appState)
    }
    val structureFocusId = remember(appState.nodes, mapFocusedNodeId) {
        val activeNodes = appState.nodes.filter { it.isArchived != true }
        mapFocusedNodeId?.takeIf { id -> activeNodes.any { it.id == id } }
            ?: activeNodes.firstOrNull { it.p == "0" }?.id
            ?: activeNodes.firstOrNull()?.id
    }
    val crossSpaceLinks = remember(appState, structureFocusId, activeSection) {
        if (activeSection != VaultSection.STRUCTURE || structureFocusId.isNullOrBlank()) {
            emptyList()
        } else {
            CrossSpaceIntegrationEngine.findCrossSpaceLinkedItemsForVaultNode(appState, structureFocusId)
        }
    }

    if (isStateLoading && !snapshot.hasAnyKnowledgeContent && !snapshot.hasAnyRecordsContent && !snapshot.hasAnyStructureContent && !snapshot.hasAnyInboxContent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            CairnStatusBanner(
                title = "Loading your vault",
                message = "Checking privacy state, notes, records, and saved resources…",
                tone = CairnBannerTone.LOADING
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!stateLoadError.isNullOrBlank()) {
            item(key = "vault_load_error") {
                CairnStatusBanner(
                    title = "Couldn't finish loading state",
                    message = stateLoadError.orEmpty(),
                    tone = CairnBannerTone.DANGER,
                    action = {
                        CairnSecondaryButton(onClick = { viewModel.retryLoadState() }) {
                            Text("Retry Load")
                        }
                    }
                )
            }
        }

        item(key = "vault_header_sections") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notes, records & resources",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = style.text2,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (snapshot.privacy.pinLockEnabled) {
                            if (snapshot.privacy.isUnlocked) "Unlocked" else "Locked"
                        } else {
                            "Local-first"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = style.text3
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(PRIMARY_VAULT_SECTIONS, key = { it.first.id }) { (section, displayLabel) ->
                        val label = if (section == VaultSection.INBOX && snapshot.inbox.counts.inbox > 0) {
                            "$displayLabel (${snapshot.inbox.counts.inbox})"
                        } else {
                            displayLabel
                        }
                        CairnSelectChip(
                            label = label,
                            selected = activeSection == section,
                            onClick = { activeSectionId = section.id },
                            isEmberHighlight = activeSection == section
                        )
                    }
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "vault_more_label") {
                        Text(
                            text = "More:",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    }
                    items(MORE_VAULT_SECTIONS, key = { "more_${it.first.id}" }) { (section, displayLabel) ->
                        CairnSelectChip(
                            label = displayLabel,
                            selected = activeSection == section,
                            onClick = { activeSectionId = section.id },
                            isEmberHighlight = activeSection == section
                        )
                    }
                }
            }
        }

        when (activeSection) {
            VaultSection.OVERVIEW -> vaultOverviewSection(
                snapshot = snapshot,
                onSelectSection = { activeSectionId = it.id },
                onOpenFieldbook = { guideId -> viewModel.openFieldbook(guideId) },
                onOpenCapture = { viewModel.setQuickAddOpen(true) },
                onLockNow = { viewModel.lockSession() },
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth
            )

            VaultSection.INBOX -> vaultInboxSection(
                snapshot = snapshot,
                selectedStatus = inboxStatus,
                onSelectStatus = { inboxStatusId = it.id },
                onOpenCapture = { viewModel.setQuickAddOpen(true) },
                onConvertToTask = { viewModel.convertCaptureToTask(it) },
                onConvertToGoal = { viewModel.convertCaptureToGoal(it) },
                onConvertToNote = { viewModel.convertCaptureToCanonical(it) },
                onArchive = { viewModel.archiveCapture(it) },
                onTrash = { viewModel.trashCapture(it) },
                onRestore = { viewModel.restoreCapture(it) },
                onDeletePermanently = { viewModel.deleteCapturePermanently(it) }
            )

            VaultSection.JOURNAL -> vaultJournalSection(
                snapshot = snapshot,
                onLockNow = { viewModel.lockSession() },
                onNavigate = onNavigate
            )

            VaultSection.KNOWLEDGE -> vaultKnowledgeSection(
                snapshot = snapshot,
                onOpenFieldbook = { guideId -> viewModel.openFieldbook(guideId) },
                onNavigateGrowth = onNavigateGrowth
            )

            VaultSection.COLLECTIONS -> vaultCollectionsSection(
                collections = collections,
                onOpenFieldbook = { guideId -> viewModel.openFieldbook(guideId) }
            )

            VaultSection.CONNECTIONS -> vaultConnectionsSection(
                connections = connections,
                selectedProvenance = connectionProvenanceFilter,
                onSelectProvenance = { connectionProvenanceFilterId = it?.id },
                query = connectionQuery,
                onQueryChange = { connectionQuery = it },
                rejectedCount = rejectedEdgeCount,
                onRemoveManualEdge = { sourceId, targetId ->
                    viewModel.removeMindMapRelationship(sourceId, targetId)
                },
                onApproveSuggestedEdge = { edgeKey -> viewModel.approveVaultSuggestedEdge(edgeKey) },
                onRejectSuggestedEdge = { edgeKey -> viewModel.rejectVaultSuggestedEdge(edgeKey) },
                onOpenFieldbook = { guideId -> viewModel.openFieldbook(guideId) },
                onOpenKnowledgeMap = { activeSectionId = VaultSection.STRUCTURE.id }
            )

            VaultSection.RECENT -> vaultRecentSection(
                items = recentItems,
                onOpenCaptureInbox = { activeSectionId = VaultSection.INBOX.id },
                onOpenFieldbook = { guideId -> viewModel.openFieldbook(guideId) },
                onNavigateGrowth = onNavigateGrowth
            )

            VaultSection.PLAYBOOKS -> vaultPlaybooksSection(
                completedPlaybookIds = appState.englishPracticeStudio?.completedPlaybookIds.orEmpty(),
                selectedCategoryId = playbookCategoryId,
                onSelectCategory = { playbookCategoryId = it },
                expandedGuideId = expandedPlaybookId,
                onToggleGuideExpanded = { id -> expandedPlaybookId = id },
                onPracticePlaybook = { id, saveToRecall ->
                    viewModel.practiceEnglishPlaybook(id, saveToRecall = saveToRecall)
                }
            )

            VaultSection.RECORDS -> vaultRecordsSection(
                snapshot = snapshot,
                onNavigateGrowth = onNavigateGrowth
            )

            VaultSection.STRUCTURE -> vaultStructureSection(
                snapshot = snapshot,
                onNavigateGrowth = { hub ->
                    viewModel.saveVaultReturnContext(
                        VaultReturnContext(
                            sectionId = activeSectionId,
                            focusedNodeId = structureFocusId,
                            showFullNetwork = mapShowFullNetwork,
                            neighborhoodDepth = mapDepth,
                            mapQuery = mapListQuery,
                            connectionQuery = connectionQuery,
                            connectionProvenanceId = connectionProvenanceFilterId,
                            resourceQuery = resourceQuery
                        )
                    )
                    if (hub == GrowthHub.MINDMAP) {
                        viewModel.requestMindMapFocus(structureFocusId)
                    }
                    onNavigateGrowth(hub)
                },
                nodes = appState.nodes,
                habitStacks = appState.habitStacks,
                focusedNodeId = mapFocusedNodeId,
                onFocusNode = {
                    mapFocusedNodeId = it
                    mapDepth = 1
                },
                showFullNetwork = mapShowFullNetwork,
                onToggleFullNetwork = { mapShowFullNetwork = it },
                neighborhoodDepth = mapDepth,
                onExpandDepth = { mapDepth = (mapDepth + 1).coerceAtMost(6) },
                listQuery = mapListQuery,
                onListQueryChange = { mapListQuery = it },
                onOpenConnections = { activeSectionId = VaultSection.CONNECTIONS.id },
                crossSpaceLinks = crossSpaceLinks,
                onOpenLinkedDestination = { dest ->
                    viewModel.saveVaultReturnContext(
                        VaultReturnContext(
                            sectionId = activeSectionId,
                            focusedNodeId = structureFocusId,
                            showFullNetwork = mapShowFullNetwork,
                            neighborhoodDepth = mapDepth,
                            mapQuery = mapListQuery,
                            connectionQuery = connectionQuery,
                            connectionProvenanceId = connectionProvenanceFilterId,
                            resourceQuery = resourceQuery
                        )
                    )
                    when (dest.actionKind) {
                        GlobalSearchActionKind.OPEN_PLAN_TASKS -> {
                            viewModel.requestPlanSection("tasks")
                            onNavigate(SanctuaryRoute.PLAN)
                        }
                        GlobalSearchActionKind.OPEN_TIME_BLOCK -> onNavigate(SanctuaryRoute.TIME_BLOCK)
                        GlobalSearchActionKind.OPEN_PLAN_INITIATIVES -> onNavigateGrowth(GrowthHub.ROADMAP)
                        GlobalSearchActionKind.OPEN_PLAN_GOALS -> {
                            viewModel.requestPlanSection("goals")
                            onNavigate(SanctuaryRoute.PLAN)
                        }
                        GlobalSearchActionKind.OPEN_THINGS_LEARNED -> onNavigateGrowth(GrowthHub.THINGS_LEARNED)
                        GlobalSearchActionKind.OPEN_VAULT_RESOURCES -> {
                            if (dest.secondaryId == "curated_resource") {
                                viewModel.openCuratedResourceDetail(dest.targetId)
                            } else {
                                activeSectionId = VaultSection.RESOURCES.id
                            }
                        }
                        else -> onNavigateGrowth(GrowthHub.MINDMAP)
                    }
                }
            )

            VaultSection.RESOURCES -> vaultResourcesSection(
                snapshot = snapshot,
                selectedType = resourceType,
                onSelectType = { resourceTypeId = it.id },
                resourceQuery = resourceQuery,
                onResourceQueryChange = { resourceQuery = it },
                selectedTopic = resourceTopic,
                onSelectTopic = { resourceTopic = it },
                selectedStatus = resourceStatus,
                onSelectStatus = { resourceStatusId = it.id },
                onOpenClxPackage = { pkgId -> viewModel.selectClxPackage(pkgId) },
                onNavigateGrowth = onNavigateGrowth,
                onOpenResourceCapture = { viewModel.openResourceCapture() },
                curatedLibrary = appState.curatedLibrary,
                viewModel = viewModel
            )
        }
    }
}
