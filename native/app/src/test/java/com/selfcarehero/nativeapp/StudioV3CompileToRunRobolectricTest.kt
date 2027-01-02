package com.selfcarehero.nativeapp

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.confirmInstallPluginV3
import com.selfcarehero.nativeapp.ui.openPluginWorkspaceV3
import com.selfcarehero.nativeapp.ui.stageStudioV3ForReview
import com.selfcarehero.nativeapp.ui.submitPluginV3FormOrWorkflow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * End-to-end compile-to-run coverage for Studio V3 through the real ViewModel:
 * stage a bundled template for review, confirm the install with exactly the
 * requested capabilities/placements, open the installed workspace, then submit
 * its simplest no-input workflow and verify the runtime state is persisted with
 * no recorded execution failures.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StudioV3CompileToRunRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
        // The shared fixture does not clear the v3 extension store; do it here so
        // a previously installed template cannot leak into this test (or out of it).
        File(app.filesDir, "cairn_extensions_v3").deleteRecursively()
    }

    @After
    fun tearDown() {
        CairnTestFixtures.resetRobolectricAppStorage(app)
        File(app.filesDir, "cairn_extensions_v3").deleteRecursively()
    }

    private fun awaitLoaded(vm: SanctuaryViewModel) {
        AsyncTestAwait.awaitCondition(description = "ViewModel finishes Room hydration") {
            !vm.isStateLoading.value && vm.appState.value.nodes.isNotEmpty()
        }
    }

    @Test
    fun templateStagesInstallsOpensAndRunsSimplestWorkflow() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)

        val project = StudioBlueprintEngine.templates().first().project
        vm.stageStudioV3ForReview(project)

        val pending = AsyncTestAwait.awaitValue(
            description = "template staged for review with a valid report"
        ) {
            vm.pendingPluginV3Import.value?.takeIf { it.report.valid }
        }
        val stagedPackage = pending.extensionPackage
        val pluginId = stagedPackage.pluginId
        assertTrue(pluginId.isNotBlank())
        assertNull("clean storage must not report an existing install", pending.existing)
        assertTrue(stagedPackage.requestedCapabilities.contains("cairn.storage"))
        assertTrue(stagedPackage.placements.isNotEmpty())
        assertTrue(stagedPackage.screens.isNotEmpty())
        assertTrue(stagedPackage.workflows.isNotEmpty())

        // Pick the simplest workflow that needs no form input and cannot propose
        // host (Cairn) actions or write records: only inert step types qualify.
        val inertStepTypes = setOf("show_message", "set_variable", "calculate", "navigate_screen")
        val workflow = stagedPackage.workflows
            .filter { candidate ->
                candidate.steps.isNotEmpty() &&
                    candidate.steps.all { step -> step.type in inertStepTypes }
            }
            .minByOrNull { candidate -> candidate.steps.size }
        assertNotNull("template must expose a no-input inert workflow", workflow)
        val selectedWorkflow = checkNotNull(workflow)
        val expectedToast = selectedWorkflow.steps
            .singleOrNull { step -> step.type == "show_message" }
            ?.valueTemplate
            ?.takeIf { it.isNotBlank() }
            ?: "Saved"

        vm.confirmInstallPluginV3(
            approvedCapabilities = stagedPackage.requestedCapabilities,
            selectedPlacements = stagedPackage.placements
        )
        AsyncTestAwait.awaitCondition(
            description = "confirmed install clears pending import and enables registry entry"
        ) {
            vm.pendingPluginV3Import.value == null &&
                vm.extensionV3Registry.value.any { installed ->
                    installed.pluginId == pluginId &&
                        installed.enabled &&
                        installed.lifecycleState == "enabled" &&
                        installed.failureCount == 0
                }
        }
        val installed = vm.extensionV3Registry.value.first { it.pluginId == pluginId }
        assertEquals(stagedPackage.placements, installed.activePlacements)
        assertTrue(installed.grantedCapabilities.containsAll(stagedPackage.requestedCapabilities))
        assertEquals("", installed.lastError)

        vm.openPluginWorkspaceV3(pluginId)
        AsyncTestAwait.awaitCondition(description = "installed workspace opens with runtime state") {
            vm.activePluginV3Id.value == pluginId &&
                vm.activePluginV3Package.value?.pluginId == pluginId &&
                vm.activePluginV3State.value?.pluginId == pluginId
        }
        val activePackage = checkNotNull(vm.activePluginV3Package.value)
        val stateBeforeRun = checkNotNull(vm.activePluginV3State.value)
        assertTrue(activePackage.screens.any { screen -> screen.id == stateBeforeRun.activeScreenId })
        activePackage.variables.forEach { variable ->
            assertEquals(
                "variable ${variable.key} starts at its declared default",
                variable.defaultValue,
                stateBeforeRun.variables[variable.key]
            )
        }

        vm.submitPluginV3FormOrWorkflow(
            pluginId = pluginId,
            workflowId = selectedWorkflow.id
        )
        // The success toast is emitted only after the next runtime state has
        // been saved and published, so it is a reliable completion signal.
        AsyncTestAwait.awaitCondition(description = "workflow completes with its result toast") {
            vm.toastMessage.value == expectedToast &&
                vm.activePluginV3State.value?.pluginId == pluginId
        }

        val stateAfterRun = checkNotNull(vm.activePluginV3State.value)
        assertTrue(stateAfterRun.updatedAtEpochMs >= stateBeforeRun.updatedAtEpochMs)
        assertTrue(vm.pendingPluginV2CairnActions.value.none { it.pluginId == pluginId })

        // Persistence is checked against the store on disk, not just the
        // in-memory StateFlow (a successful submit does not refresh the registry).
        val persistedState = vm.extensionV3Store.loadRuntimeState(pluginId, activePackage)
        assertEquals(stateAfterRun, persistedState)
        val persistedInstall = vm.extensionV3Store.loadInstalled(pluginId)
        assertNotNull(persistedInstall)
        val persistedRecord = checkNotNull(persistedInstall)
        assertTrue(persistedRecord.enabled)
        assertEquals(0, persistedRecord.failureCount)
        assertEquals("", persistedRecord.lastError)
    }
}
