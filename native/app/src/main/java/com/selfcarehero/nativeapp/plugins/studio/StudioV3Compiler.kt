package com.selfcarehero.nativeapp.plugins.studio

import com.selfcarehero.nativeapp.plugins.ExtensionCapabilityRegistry
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Importers
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Validator
import com.selfcarehero.nativeapp.plugins.PluginPlacementOption
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceValidationReport
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.WorkspaceVariableDef
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowStep
import java.util.Locale

/**
 * EXT-T8: deterministic Studio V3 project -> Extension Format v3 compiler.
 *
 * The builder never emits arbitrary code or legacy packages: every project
 * compiles to a declarative [ExtensionPackageV3] with canonical capabilities,
 * derived variables from input blocks, normalized workflow capability
 * requirements, and a full [ExtensionPlatformV3Validator] report. The
 * compiler drops unknown/denied capabilities with an explicit warning rather
 * than hiding them in a failed package.
 */
data class StudioCompilationV3(
    val extensionPackage: ExtensionPackageV3,
    val report: PluginWorkspaceValidationReport,
    val warnings: List<String>
) {
    val valid: Boolean get() = report.valid
}

object StudioV3Compiler {
    const val AUTHOR = "Cairn Studio V3"
    private val pluginIdRegex = Regex("^[a-z0-9][a-z0-9._-]{2,63}$")
    private val keyRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]{0,47}$")
    private val semverRegex = Regex("^\\d+\\.\\d+\\.\\d+$")

    fun sanitizePluginId(raw: String): String {
        val cleaned = raw.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9._-]+"), "_")
            .trim('_', '.', '-')
        if (pluginIdRegex.matches(cleaned)) return cleaned
        val prefixed = "studio_${cleaned.ifBlank { "workspace" }}"
        if (pluginIdRegex.matches(prefixed)) return prefixed
        return prefixed.take(64).trimEnd('.', '-', '_').let { trimmed ->
            if (pluginIdRegex.matches(trimmed)) trimmed else "studio_workspace"
        }
    }

    fun versionCodeFor(version: String): Int {
        val parts = version.trim().split(".")
        if (parts.size != 3) return 1
        val nums = parts.map { it.toIntOrNull() ?: return 1 }
        val code = nums[0].toLong().coerceAtLeast(0L) * 10_000L +
            nums[1].toLong().coerceAtLeast(0L) * 100L +
            nums[2].toLong().coerceAtLeast(0L)
        return code.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
    }

    fun compile(project: StudioProject): StudioCompilationV3 {
        val warnings = mutableListOf<String>()
        val v2 = StudioBlueprintEngine.toPluginWorkspaceV2Package(project)
        val converted = ExtensionPlatformV3Importers.convertV2(v2)
        warnings += converted.warnings

        val capabilities = linkedSetOf<String>()
        fun addCapability(raw: String) {
            val canonical = ExtensionCapabilityRegistry.canonicalIdForLegacy(raw)
            when {
                canonical == null -> warnings += "Capability '$raw' is unknown and was omitted."
                ExtensionCapabilityRegistry.isDenied(raw) || ExtensionCapabilityRegistry.isDenied(canonical) ->
                    warnings += "Capability '$raw' is blocked by Cairn safety policy and was omitted."
                else -> capabilities += canonical
            }
        }
        project.requestedCapabilities.forEach(::addCapability)
        capabilities += "cairn.storage"

        val variables = linkedMapOf<String, WorkspaceVariableDef>()
        project.variables.forEach { variable ->
            when {
                !keyRegex.matches(variable.key) ->
                    warnings += "Variable key '${variable.key}' is invalid and was omitted."
                variable.key in variables ->
                    warnings += "Duplicate variable '${variable.key}' was omitted."
                else -> variables[variable.key] = variable.copy(
                    label = variable.label.trim().take(48).ifBlank { variable.key },
                    defaultValue = variable.defaultValue.take(120)
                )
            }
        }

        val optionIds = PluginPlacementOption.entries.map { it.id }.toSet()
        val placements = project.placements.mapNotNull { raw ->
            val clean = raw.trim()
            if (clean in optionIds) clean else {
                warnings += "Placement '$raw' is not supported and was omitted."
                null
            }
        }.distinct().ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) }

        val screens = converted.extensionPackage.screens.mapIndexed { idx, screen ->
            val keyByNodeId = mutableMapOf<String, String>()
            project.screens.getOrNull(idx)?.let { projScreen ->
                collectInputVariables(projScreen.nodes, keyByNodeId, variables, warnings)
            }
            val blocks = screen.blocks.map { block ->
                val derivedKey = keyByNodeId[block.id]
                val nextKey = when {
                    derivedKey != null -> derivedKey
                    block.variableKey.isNotBlank() && !keyRegex.matches(block.variableKey) -> {
                        val safe = sanitizeKey(block.variableKey)
                        warnings += "Variable key '${block.variableKey}' was normalized to '$safe'."
                        safe
                    }
                    else -> block.variableKey
                }
                if (nextKey != block.variableKey) block.copy(variableKey = nextKey) else block
            }
            screen.copy(blocks = blocks)
        }

        val exportedByWorkflowId = project.exportedTools.associateBy { it.workflowId }
        val screenIds = screens.map { it.id }.toSet()
        val workflows = converted.extensionPackage.workflows.map { wf ->
            val exportSpec = exportedByWorkflowId[wf.id]
            val exportKind = exportSpec?.let { StudioActionKind.fromId(it.actionKind) }
            val steps = if (exportSpec != null &&
                exportKind == StudioActionKind.CREATE_TIMEBLOCK &&
                wf.steps.none { it.cairnActionType == "create_timeblock" }
            ) {
                capabilities += "cairn.write.tasks_timeblocks"
                listOf(
                    WorkspaceWorkflowStep(
                        stepId = wf.steps.firstOrNull()?.stepId ?: "st_export",
                        type = "cairn_action",
                        label = exportSpec.title,
                        cairnActionType = "create_timeblock",
                        cairnCapabilityRequired = "cairn.write.tasks_timeblocks",
                        cairnActionParams = mapOf("title" to exportSpec.target.ifBlank { wf.name })
                    )
                )
            } else {
                wf.steps.map { step -> normalizeStepCapabilities(step, capabilities) }
            }
            steps.forEach { step ->
                if (step.type == "navigate_screen" && step.targetScreenId.isNotBlank() && step.targetScreenId !in screenIds) {
                    warnings += "Workflow '${wf.name}' navigates to missing screen '${step.targetScreenId}'."
                }
            }
            wf.copy(steps = steps)
        }

        val rawVersion = project.version.trim().ifBlank { "1.0.0" }
        val name = project.name.trim().take(64).ifBlank { "Studio Workspace" }
        val pkg = ExtensionPackageV3(
            formatVersion = 3,
            kind = "workspace",
            pluginId = sanitizePluginId(project.id),
            name = name,
            description = project.summary.trim().take(160),
            author = AUTHOR,
            version = rawVersion,
            versionCode = versionCodeFor(rawVersion),
            extensionApiRange = ">=3.0.0 <4.0.0",
            minHostVersionCode = 0,
            placements = placements,
            requestedCapabilities = capabilities.toList(),
            dependencies = emptyList(),
            conflictsWith = emptyList(),
            priority = 0,
            stateTier = "isolated",
            screens = screens,
            collections = project.collections,
            variables = variables.values.toList(),
            workflows = workflows,
            developmentModule = null,
            packageSha256 = ""
        )
        val report = ExtensionPlatformV3Validator.validate(pkg)
        if (!semverRegex.matches(rawVersion)) {
            warnings += "Version '$rawVersion' should use semantic x.y.z before installing."
        }
        return StudioCompilationV3(
            extensionPackage = pkg.copy(packageSha256 = report.packageSha256),
            report = report,
            warnings = warnings.distinct()
        )
    }

    /** Adapts a v3 workspace package to the shared declarative workflow runtime model. */
    fun toRuntimePackage(pkg: ExtensionPackageV3): PluginWorkspaceV2Package = PluginWorkspaceV2Package(
        formatVersion = 2,
        pluginId = pkg.pluginId,
        name = pkg.name,
        description = pkg.description,
        author = pkg.author,
        version = pkg.version,
        versionCode = pkg.versionCode,
        placements = pkg.placements,
        requestedCapabilities = pkg.requestedCapabilities,
        screens = pkg.screens,
        collections = pkg.collections,
        variables = pkg.variables,
        workflows = pkg.workflows,
        packageSha256 = pkg.packageSha256
    )

    private fun normalizeStepCapabilities(
        step: WorkspaceWorkflowStep,
        capabilities: MutableSet<String>
    ): WorkspaceWorkflowStep {
        if (step.type != "cairn_action") return step
        val canonical = when (step.cairnActionType) {
            "log_habit" -> "cairn.write.habits_routines"
            "create_timeblock" -> "cairn.write.tasks_timeblocks"
            else -> ExtensionCapabilityRegistry.canonicalIdForLegacy(step.cairnCapabilityRequired)
        } ?: return step
        if (ExtensionCapabilityRegistry.isDenied(canonical)) return step
        capabilities += canonical
        return step.copy(cairnCapabilityRequired = canonical)
    }

    private fun collectInputVariables(
        nodes: List<StudioNode>,
        keyByNodeId: MutableMap<String, String>,
        variables: MutableMap<String, WorkspaceVariableDef>,
        warnings: MutableList<String>
    ) {
        nodes.forEach { node ->
            when (node.kind) {
                StudioNodeKind.TEXT_INPUT, StudioNodeKind.TOGGLE, StudioNodeKind.SLIDER -> {
                    val raw = node.props["stateKey"]?.trim().orEmpty().ifBlank { node.id }
                    val safe = if (keyRegex.matches(raw)) raw else sanitizeKey(raw)
                    if (safe != raw) {
                        warnings += "Variable key '$raw' on block '${node.label}' was normalized to '$safe'."
                    }
                    keyByNodeId[node.id] = safe
                    if (safe !in variables) {
                        val type = when (node.kind) {
                            StudioNodeKind.TOGGLE -> "boolean"
                            StudioNodeKind.SLIDER -> "number"
                            else -> "text"
                        }
                        val default = when (node.kind) {
                            StudioNodeKind.TOGGLE -> node.props["checked"] ?: "false"
                            StudioNodeKind.SLIDER -> node.props["value"] ?: "5"
                            else -> ""
                        }
                        variables[safe] = WorkspaceVariableDef(
                            key = safe,
                            label = node.label.trim().take(48).ifBlank { "Value" },
                            type = type,
                            defaultValue = default.take(120)
                        )
                    }
                }
                else -> Unit
            }
            if (node.children.isNotEmpty()) {
                collectInputVariables(node.children, keyByNodeId, variables, warnings)
            }
        }
    }

    private fun sanitizeKey(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_]+"), "_").trim('_').take(40)
        val candidate = if (cleaned.isEmpty()) "value" else if (cleaned.first().isDigit()) "v_$cleaned" else cleaned
        return if (keyRegex.matches(candidate)) candidate else "value"
    }
}
