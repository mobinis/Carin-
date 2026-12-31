package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import com.selfcarehero.nativeapp.plugins.InstalledExtensionV3
import com.selfcarehero.nativeapp.plugins.PluginWorkspacePermissionBroker
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceRuntimeState
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceValidationReport
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.ScopedCairnSnapshotForPlugin
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioProject
import com.selfcarehero.nativeapp.plugins.studio.StudioV3Compiler
import kotlinx.coroutines.launch

/** EXT-T8: pending v3 review payload. Nothing is persisted until explicit approval. */
data class PendingExtensionV3Import(
    val extensionPackage: ExtensionPackageV3,
    val report: PluginWorkspaceValidationReport,
    val warnings: List<String>,
    val existing: InstalledExtensionV3?
)

internal fun SanctuaryViewModel.refreshPluginV3Internal() {
    _extensionV3Registry.value = runCatching { extensionV3Store.listInstalled() }.getOrDefault(emptyList())
    val activeId = _activePluginV3Id.value
    if (!activeId.isNullOrBlank()) {
        val installed = _extensionV3Registry.value.firstOrNull { it.pluginId == activeId }
        val pkg = runCatching { extensionV3Store.loadPackage(activeId) }.getOrNull()
        if (installed != null && pkg != null && installed.enabled) {
            _activePluginV3Package.value = pkg
            _activePluginV3State.value = runCatching { extensionV3Store.loadRuntimeState(activeId, pkg) }.getOrNull()
        } else {
            _activePluginV3Package.value = null
            _activePluginV3State.value = null
        }
    }
}

fun SanctuaryViewModel.refreshPluginV3() {
    viewModelScope.launch(pluginIoDispatcher) { refreshPluginV3Internal() }
}

internal fun SanctuaryViewModel.refreshStudioV3DraftsInternal() {
    _studioV3Drafts.value = runCatching { studioDraftStore.list() }.getOrDefault(emptyList())
}

fun SanctuaryViewModel.refreshStudioV3Drafts() {
    viewModelScope.launch(pluginIoDispatcher) { refreshStudioV3DraftsInternal() }
}

fun SanctuaryViewModel.saveStudioV3Draft(project: StudioProject = _studioEditorState.value.project) {
    viewModelScope.launch(pluginIoDispatcher) {
        studioDraftStore.save(project).onSuccess {
            refreshStudioV3DraftsInternal()
            showToast("Saved draft '${it.name}'")
        }.onFailure { err ->
            showToast(err.message ?: "Could not save draft")
        }
    }
}

fun SanctuaryViewModel.loadStudioV3Draft(draftId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val project = studioDraftStore.load(draftId)
        if (project != null) {
            _studioEditorState.value = StudioBlueprintEngine.createInitialState(project)
            showToast("Loaded draft '${project.name}'")
        } else {
            showToast("Draft unavailable or corrupted")
        }
    }
}

fun SanctuaryViewModel.deleteStudioV3Draft(draftId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        if (studioDraftStore.delete(draftId)) {
            refreshStudioV3DraftsInternal()
            showToast("Deleted draft")
        } else {
            showToast("Draft not found")
        }
    }
}

fun SanctuaryViewModel.stageStudioV3ForReview(project: StudioProject = _studioEditorState.value.project) {
    val compiled = StudioV3Compiler.compile(project)
    val existing = _extensionV3Registry.value.firstOrNull { it.pluginId == compiled.extensionPackage.pluginId }
        ?: runCatching { extensionV3Store.loadInstalled(compiled.extensionPackage.pluginId) }.getOrNull()
    _pendingPluginV3Import.value = PendingExtensionV3Import(
        extensionPackage = compiled.extensionPackage,
        report = compiled.report,
        warnings = compiled.warnings,
        existing = existing
    )
    if (!compiled.valid) {
        val first = compiled.report.issues.firstOrNull { it.severity == "error" }
        showToast(first?.headline ?: "Fix validation errors before installing")
    }
}

fun SanctuaryViewModel.dismissPendingPluginV3Import() {
    _pendingPluginV3Import.value = null
}

fun SanctuaryViewModel.confirmInstallPluginV3(
    approvedCapabilities: List<String>,
    selectedPlacements: List<String>
) {
    val pending = _pendingPluginV3Import.value ?: return
    if (!pending.report.valid) {
        showToast("Fix validation errors before installing")
        return
    }
    viewModelScope.launch(pluginIoDispatcher) {
        extensionV3Store.installOrUpdate(
            pkg = pending.extensionPackage,
            approvedCapabilities = approvedCapabilities,
            selectedPlacements = selectedPlacements
        ).onSuccess { installed ->
            _pendingPluginV3Import.value = null
            refreshPluginV3Internal()
            showToast("Installed '${installed.name}' v${installed.version}")
        }.onFailure { err ->
            showToast(err.message ?: "Install failed")
        }
    }
}

fun SanctuaryViewModel.openPluginWorkspaceV3(pluginId: String, initialScreenId: String? = null) {
    _activePluginV2Id.value = null
    _activePluginV2Package.value = null
    _activePluginV2State.value = null
    _activePluginV3Id.value = pluginId
    viewModelScope.launch(pluginIoDispatcher) {
        val installed = runCatching { extensionV3Store.loadInstalled(pluginId) }.getOrNull()
        val pkg = runCatching { extensionV3Store.loadPackage(pluginId) }.getOrNull()
        if (installed == null || pkg == null) {
            _activePluginV3Package.value = null
            _activePluginV3State.value = null
            refreshPluginV3Internal()
            return@launch
        }
        var state = runCatching { extensionV3Store.loadRuntimeState(pluginId, pkg) }.getOrNull()
            ?: PluginWorkspaceRuntimeState(pluginId = pluginId)
        if (!initialScreenId.isNullOrBlank() && pkg.screens.any { it.id == initialScreenId }) {
            state = state.copy(activeScreenId = initialScreenId)
            runCatching { extensionV3Store.saveRuntimeState(state) }
        }
        if (installed.enabled && installed.lifecycleState != ExtensionPlatformV3Store.STATE_QUARANTINED) {
            state = runV3MatchingWorkflows(
                pkg = pkg,
                installed = installed,
                currentState = state,
                triggerType = "screen_open",
                triggerSourceId = state.activeScreenId
            )
        }
        _extensionV3Registry.value = runCatching { extensionV3Store.listInstalled() }.getOrDefault(emptyList())
        _activePluginV3Package.value = pkg
        _activePluginV3State.value = state
    }
}

fun SanctuaryViewModel.navigatePluginV3Screen(pluginId: String, targetScreenId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = runCatching { extensionV3Store.loadPackage(pluginId) }.getOrNull() ?: return@launch
        val installed = runCatching { extensionV3Store.loadInstalled(pluginId) }.getOrNull() ?: return@launch
        if (pkg.screens.none { it.id == targetScreenId }) return@launch
        val cur = extensionV3Store.loadRuntimeState(pluginId, pkg)
        val next = cur.copy(activeScreenId = targetScreenId, updatedAtEpochMs = System.currentTimeMillis())
        runCatching { extensionV3Store.saveRuntimeState(next) }
        val afterOpen = runV3MatchingWorkflows(pkg, installed, next, "screen_open", targetScreenId)
        _activePluginV3State.value = afterOpen
    }
}

fun SanctuaryViewModel.updatePluginV3SearchAndFilter(
    pluginId: String,
    query: String,
    filterField: String? = null,
    filterValue: String? = null
) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = runCatching { extensionV3Store.loadPackage(pluginId) }.getOrNull() ?: return@launch
        val cur = extensionV3Store.loadRuntimeState(pluginId, pkg)
        val nextFilters = cur.activeFilters.toMutableMap()
        if (!filterField.isNullOrBlank()) {
            if (filterValue.isNullOrBlank() || filterValue == "All") nextFilters.remove(filterField)
            else nextFilters[filterField] = filterValue
        }
        val next = cur.copy(
            activeSearchQuery = query,
            activeFilters = nextFilters,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        runCatching { extensionV3Store.saveRuntimeState(next) }
        _activePluginV3State.value = next
    }
}

fun SanctuaryViewModel.setPluginV3Variable(pluginId: String, key: String, value: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = runCatching { extensionV3Store.loadPackage(pluginId) }.getOrNull() ?: return@launch
        val cur = extensionV3Store.loadRuntimeState(pluginId, pkg)
        val next = cur.copy(
            variables = cur.variables + (key to value),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        runCatching { extensionV3Store.saveRuntimeState(next) }
        _activePluginV3State.value = next
    }
}

fun SanctuaryViewModel.submitPluginV3FormOrWorkflow(
    pluginId: String,
    workflowId: String,
    collectionId: String = "",
    formInputs: Map<String, String> = emptyMap()
) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = runCatching { extensionV3Store.loadPackage(pluginId) }.getOrNull() ?: return@launch
        val installed = runCatching { extensionV3Store.loadInstalled(pluginId) }.getOrNull() ?: return@launch
        if (!installed.enabled || installed.lifecycleState == ExtensionPlatformV3Store.STATE_QUARANTINED) {
            showToast("${installed.name} is currently disabled")
            return@launch
        }
        if (collectionId.isNotBlank()) {
            val schema = pkg.collections.firstOrNull { it.id == collectionId }
            if (schema != null) {
                val formErrs = PluginWorkspaceV2Runtime.validateRecordInputs(schema, formInputs)
                if (formErrs.isNotEmpty()) {
                    showToast(formErrs.first())
                    return@launch
                }
            }
        }
        val workflow = pkg.workflows.firstOrNull { it.id == workflowId }
        if (workflow == null) {
            showToast("Workflow not found")
            return@launch
        }
        val runtimePkg = StudioV3Compiler.toRuntimePackage(pkg)
        val curState = extensionV3Store.loadRuntimeState(pluginId, pkg)
        val res = PluginWorkspaceV2Runtime.executeWorkflow(
            pkg = runtimePkg,
            workflow = workflow,
            state = curState,
            grantedCapabilities = installed.grantedCapabilities.toSet(),
            inputs = formInputs
        )
        if (!res.ok) {
            extensionV3Store.recordExecutionFailure(pluginId, res.errorMessage ?: "Workflow failed")
            refreshPluginV3Internal()
            showToast(res.errorMessage ?: "Workflow could not complete")
            return@launch
        }
        extensionV3Store.recordExecutionSuccess(pluginId)
        runCatching { extensionV3Store.saveRuntimeState(res.nextState) }
        _activePluginV3State.value = res.nextState
        if (res.pendingHostActions.isNotEmpty()) {
            _pendingPluginV2CairnActions.value = (_pendingPluginV2CairnActions.value + res.pendingHostActions).takeLast(12)
        }
        val notice = res.messages.firstOrNull()
            ?: res.blockedPermissionNotices.firstOrNull()
            ?: if (res.pendingHostActions.isNotEmpty()) "Workflow proposed ${res.pendingHostActions.size} Cairn action(s) for review" else "Saved"
        showToast(notice)
    }
}

private fun SanctuaryViewModel.runV3MatchingWorkflows(
    pkg: ExtensionPackageV3,
    installed: InstalledExtensionV3,
    currentState: PluginWorkspaceRuntimeState,
    triggerType: String,
    triggerSourceId: String
): PluginWorkspaceRuntimeState {
    if (!installed.enabled || installed.lifecycleState == ExtensionPlatformV3Store.STATE_QUARANTINED) return currentState
    val runtimePkg = StudioV3Compiler.toRuntimePackage(pkg)
    var state = currentState
    runtimePkg.workflows
        .filter { it.triggerType == triggerType && (it.triggerSourceId.isBlank() || it.triggerSourceId == triggerSourceId) }
        .forEach { wf ->
            val latest = runCatching { extensionV3Store.loadInstalled(pkg.pluginId) }.getOrNull()
            if (latest == null || !latest.enabled || latest.lifecycleState == ExtensionPlatformV3Store.STATE_QUARANTINED) return@forEach
            val res = PluginWorkspaceV2Runtime.executeWorkflow(
                pkg = runtimePkg,
                workflow = wf,
                state = state,
                grantedCapabilities = latest.grantedCapabilities.toSet()
            )
            if (res.ok) {
                extensionV3Store.recordExecutionSuccess(pkg.pluginId)
                state = res.nextState
                if (res.pendingHostActions.isNotEmpty()) {
                    _pendingPluginV2CairnActions.value = (_pendingPluginV2CairnActions.value + res.pendingHostActions).takeLast(12)
                }
            } else {
                extensionV3Store.recordExecutionFailure(pkg.pluginId, res.errorMessage ?: "Workflow failed")
            }
        }
    if (state != currentState) {
        runCatching { extensionV3Store.saveRuntimeState(state) }
    }
    return state
}

fun SanctuaryViewModel.loadInstalledPluginV3IntoBuilder(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = runCatching { extensionV3Store.loadPackage(pluginId) }.getOrNull()
        if (pkg != null) {
            val project = StudioBlueprintEngine.fromPluginWorkspaceV2Package(StudioV3Compiler.toRuntimePackage(pkg))
            _studioEditorState.value = StudioBlueprintEngine.createInitialState(project)
            showToast("Editing '${pkg.name}' in Studio V3")
        } else {
            showToast("Could not load extension '$pluginId'")
        }
    }
}

fun SanctuaryViewModel.togglePluginV3Enabled(pluginId: String, enabled: Boolean) {
    viewModelScope.launch(pluginIoDispatcher) {
        extensionV3Store.setEnabled(pluginId, enabled).onSuccess {
            refreshPluginV3Internal()
            showToast(if (enabled) "${it.name} enabled" else "${it.name} disabled")
        }.onFailure { err ->
            showToast(err.message ?: "Unable to update extension status")
        }
    }
}

fun SanctuaryViewModel.rollbackPluginV3(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        extensionV3Store.rollbackToPrevious(pluginId).onSuccess {
            refreshPluginV3Internal()
            showToast("Rolled back ${it.name} to v${it.version}")
        }.onFailure { err ->
            showToast(err.message ?: "No rollback version available")
        }
    }
}

fun SanctuaryViewModel.uninstallPluginV3(pluginId: String, keepData: Boolean = false) {
    viewModelScope.launch(pluginIoDispatcher) {
        val removed = extensionV3Store.uninstall(pluginId, keepData)
        if (_activePluginV3Id.value == pluginId) {
            _activePluginV3Id.value = null
            _activePluginV3Package.value = null
            _activePluginV3State.value = null
        }
        refreshPluginV3Internal()
        showToast(if (removed) "Removed extension" else "Extension not found")
    }
}

fun SanctuaryViewModel.scopedCairnSnapshotForPluginV3(pluginId: String): ScopedCairnSnapshotForPlugin {
    val installed = _extensionV3Registry.value.firstOrNull { it.pluginId == pluginId }
        ?: return ScopedCairnSnapshotForPlugin()
    val pkg = _activePluginV3Package.value?.takeIf { it.pluginId == pluginId }
    return PluginWorkspacePermissionBroker.buildScopedCairnSnapshot(
        appState = appState.value,
        pkg = pkg?.let { StudioV3Compiler.toRuntimePackage(it) },
        grantedCapabilities = installed.grantedCapabilities.toSet()
    )
}
