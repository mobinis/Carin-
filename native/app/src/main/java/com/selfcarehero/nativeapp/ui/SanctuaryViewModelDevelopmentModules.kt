package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DevelopmentModuleApprovalCommit
import com.selfcarehero.nativeapp.domain.DevelopmentModuleApprovals
import com.selfcarehero.nativeapp.domain.GrowthEvidenceSourceRef
import com.selfcarehero.nativeapp.domain.PendingDevelopmentModuleAction
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine
import com.selfcarehero.nativeapp.plugins.ExtensionCapabilityRegistry
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * PDM-T4: development modules propose canonical writes (Plan block, Learn
 * item, Vault capture) into a host-owned queue. Only an explicit user
 * approval commits to canonical state, and only while the module is still
 * installed, enabled, and granted the required canonical capability.
 */
private const val MAX_PENDING_DEVELOPMENT_MODULE_ACTIONS = 12

fun SanctuaryViewModel.proposeDevelopmentModuleAction(action: PendingDevelopmentModuleAction) {
    viewModelScope.launch(pluginIoDispatcher) {
        val installed = runCatching { extensionV3Store.listInstalled() }.getOrDefault(emptyList())
            .firstOrNull { it.pluginId == action.pluginId }
        var toast: String? = when {
            installed == null -> "Proposal declined: module is no longer installed"
            !installed.enabled || installed.lifecycleState == ExtensionPlatformV3Store.STATE_QUARANTINED ->
                "Proposal declined: module is paused or quarantined"
            !ExtensionCapabilityRegistry.grantsCover(installed.grantedCapabilities, action.capabilityId) ->
                "Proposal declined: module lacks ${action.capabilityId}"
            else -> null
        }
        if (toast == null) {
            val current = _pendingDevelopmentModuleActions.value
            if (current.none { it.actionId == action.actionId }) {
                if (current.size >= MAX_PENDING_DEVELOPMENT_MODULE_ACTIONS) {
                    toast = "Too many pending module proposals — review or decline one first"
                } else {
                    _pendingDevelopmentModuleActions.value = current + action
                    toast = "Proposal queued — approve it to write to Cairn"
                }
            }
        }
        val message = toast ?: return@launch
        withContext(Dispatchers.Main) { showToast(message) }
    }
}

fun SanctuaryViewModel.approveDevelopmentModuleAction(actionId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        // Atomically claim the action: concurrent approvals (double-tap) must not both commit.
        var claimed: PendingDevelopmentModuleAction? = null
        _pendingDevelopmentModuleActions.getAndUpdate { queue ->
            claimed = queue.firstOrNull { it.actionId == actionId }
            queue.filterNot { it.actionId == actionId }
        }
        val action = claimed ?: return@launch
        val installed = runCatching { extensionV3Store.listInstalled() }.getOrDefault(emptyList())
            .firstOrNull { it.pluginId == action.pluginId }
        val blockedReason = when {
            installed == null -> "Action cancelled: module is no longer installed"
            !installed.enabled || installed.lifecycleState == ExtensionPlatformV3Store.STATE_QUARANTINED ->
                "Action cancelled: module is paused or quarantined"
            !ExtensionCapabilityRegistry.grantsCover(installed.grantedCapabilities, action.capabilityId) ->
                "Action cancelled: module lacks ${action.capabilityId}"
            else -> null
        }
        if (blockedReason != null) {
            _pendingDevelopmentModuleActions.value =
                _pendingDevelopmentModuleActions.value.filterNot { it.actionId == actionId }
            withContext(Dispatchers.Main) { showToast(blockedReason) }
            return@launch
        }

        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        var approved: DevelopmentModuleApprovalCommit? = null
        val committed = updateStateLocked { state ->
            val result = DevelopmentModuleApprovals.commit(action, state, now, today)
                ?: return@updateStateLocked null
            approved = result
            result.state
        }
        val commit = approved
        if (committed == null || commit == null) {
            _pendingDevelopmentModuleActions.value =
                _pendingDevelopmentModuleActions.value.filterNot { it.actionId == actionId }
            withContext(Dispatchers.Main) { showToast("Proposal could not be applied") }
            return@launch
        }

        val runtimeVars = DevelopmentModuleApprovals.runtimeVariablesForCommit(
            action = action,
            createdId = commit.createdId,
            linkSurface = commit.linkSurface
        )
        val linkSaved = runCatching {
            val pkg = extensionV3Store.loadPackage(action.pluginId) ?: return@runCatching false
            val runtime = extensionV3Store.loadRuntimeState(action.pluginId, pkg)
            extensionV3Store.saveRuntimeState(
                runtime.copy(
                    variables = runtime.variables + runtimeVars,
                    updatedAtEpochMs = now
                )
            )
            true
        }.getOrDefault(false)

        _pendingDevelopmentModuleActions.value =
            _pendingDevelopmentModuleActions.value.filterNot { it.actionId == actionId }
        val message = if (linkSaved) {
            commit.toast
        } else {
            "${commit.toast} (Saved to Cairn; module link could not be recorded)"
        }
        withContext(Dispatchers.Main) { showToast(message) }
    }
}

fun SanctuaryViewModel.rejectDevelopmentModuleAction(actionId: String) {
    _pendingDevelopmentModuleActions.value =
        _pendingDevelopmentModuleActions.value.filterNot { it.actionId == actionId }
    showToast("Declined module proposal")
}

/**
 * PDM-T4: production caller for the Growth Evidence bridge. Adds/updates
 * typed evidence refs derived from module progress only; never runs on its
 * own and never alters module state.
 */
fun SanctuaryViewModel.registerDevelopmentModuleEvidence(refs: List<GrowthEvidenceSourceRef>) {
    if (refs.isEmpty()) return
    viewModelScope.launch(pluginIoDispatcher) {
        val committed = updateStateLocked(
            toast = "Added ${refs.size} item(s) to Growth Evidence"
        ) { state ->
            refs.fold(state) { acc, ref -> YouSanctuaryStudioEngine.registerEvidenceSourceRef(acc, ref) }
        }
        if (committed == null) {
            withContext(Dispatchers.Main) { showToast("Could not update Growth Evidence") }
        }
    }
}

suspend fun SanctuaryViewModel.listCrossSpaceEdgesFor(kind: String, id: String): List<com.selfcarehero.nativeapp.domain.CrossSpaceEdgeRecord> =
    withContext(pluginIoDispatcher) {
        runCatching { crossSpaceEdgeStore.edgesForEndpoint(kind, id) }.getOrDefault(emptyList())
    }

suspend fun SanctuaryViewModel.addCrossSpaceEdge(
    sourceKind: String,
    sourceId: String,
    targetKind: String,
    targetId: String,
    note: String = ""
): Boolean = withContext(pluginIoDispatcher) {
    val result = runCatching {
        crossSpaceEdgeStore.addEdge(
            sourceKind = sourceKind,
            sourceId = sourceId,
            targetKind = targetKind,
            targetId = targetId,
            note = note
        )
    }.getOrElse { Result.failure(it) }
    val msg = result.fold(
        onSuccess = { "Cross-space link saved" },
        onFailure = { it.message ?: "Could not save link" }
    )
    withContext(Dispatchers.Main) { showToast(msg) }
    result.isSuccess
}

fun SanctuaryViewModel.removeCrossSpaceEdge(edgeId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val ok = runCatching { crossSpaceEdgeStore.removeEdge(edgeId) }.getOrDefault(false)
        withContext(Dispatchers.Main) { showToast(if (ok) "Link removed" else "Link not found") }
    }
}
