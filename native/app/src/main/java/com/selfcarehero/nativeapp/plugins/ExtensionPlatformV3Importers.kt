package com.selfcarehero.nativeapp.plugins

/**
 * EXT-T6 (campaign amendment): converters from the legacy formats into
 * Extension Format v3. Conversions are explicit and lossy-documented:
 * anything that cannot be represented in v3 is dropped with a warning in
 * [ExtensionConversionResultV3.warnings] (never silently). Converted output
 * must still pass [ExtensionPlatformV3Validator] before staged activation.
 */
data class ExtensionConversionResultV3(
    val extensionPackage: ExtensionPackageV3,
    val warnings: List<String>
)

object ExtensionPlatformV3Importers {

    private val SLOT_TO_PLACEMENT = mapOf(
        PluginSlotId.APPROVED_PLUGIN_DETAIL.id to PluginPlacementOption.DEDICATED_SCREEN.id,
        PluginSlotId.HOME_CARD.id to PluginPlacementOption.TODAY_CARD.id,
        PluginSlotId.QUICK_ACTION.id to PluginPlacementOption.QUICK_ACTION.id,
        PluginSlotId.TODAY_QUICK_ACTION.id to PluginPlacementOption.QUICK_ACTION.id
    )

    fun convertV2(pkg: PluginWorkspaceV2Package): ExtensionConversionResultV3 {
        val warnings = mutableListOf<String>()
        val (caps, capWarnings) = canonicalizeCapabilities(pkg.requestedCapabilities)
        warnings += capWarnings
        return ExtensionConversionResultV3(
            extensionPackage = ExtensionPackageV3(
                formatVersion = 3,
                kind = "workspace",
                pluginId = pkg.pluginId,
                name = pkg.name,
                description = pkg.description,
                author = pkg.author,
                version = pkg.version,
                versionCode = pkg.versionCode,
                placements = pkg.placements.ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) },
                requestedCapabilities = caps.ifEmpty { listOf("cairn.storage") },
                screens = pkg.screens,
                collections = pkg.collections,
                variables = pkg.variables,
                workflows = pkg.workflows,
                packageSha256 = ""
            ),
            warnings = warnings
        )
    }

    fun convertV1(bundle: PluginPackageBundle): ExtensionConversionResultV3 =
        convertV1(bundle.manifest, bundle.document)

    fun convertV1(manifest: PluginManifest, document: PluginDocument): ExtensionConversionResultV3 {
        val warnings = mutableListOf<String>()
        val (caps, capWarnings) = canonicalizeCapabilities(manifest.requestedCapabilities)
        warnings += capWarnings

        // Placements from V1 slots (unified slot/placement registry lands in EXT-T7).
        val placements = mutableListOf<String>()
        manifest.targetSlots.forEach { slot ->
            val mapped = SLOT_TO_PLACEMENT[slot]
            if (mapped != null) {
                if (mapped !in placements) placements += mapped
            } else {
                warnings += "Slot '$slot' has no v3 placement yet (unified registry in EXT-T7); omitted."
            }
        }
        if (placements.isEmpty()) placements += PluginPlacementOption.DEDICATED_SCREEN.id

        // Collections: declared schemas + fields merged from form nodes.
        val collectionsById = linkedMapOf<String, MutableList<WorkspaceFieldSchema>>()
        val collectionMeta = linkedMapOf<String, WorkspaceCollectionSchema>()
        document.collections.forEach { col ->
            collectionMeta[col.collectionId] = WorkspaceCollectionSchema(
                id = col.collectionId,
                name = col.title.ifBlank { col.collectionId },
                searchableFields = col.searchableFields
            )
            collectionsById[col.collectionId] = mutableListOf()
        }
        document.nodes.filter { it.type == PluginNodeType.FORM.id }.forEach { node ->
            val targetId = node.recordCollection?.trim().orEmpty()
            if (targetId.isBlank()) {
                warnings += "Form node '${node.nodeId}' has no collection; its fields were not converted."
                return@forEach
            }
            if (targetId !in collectionMeta) {
                collectionMeta[targetId] = WorkspaceCollectionSchema(id = targetId, name = targetId)
                collectionsById[targetId] = mutableListOf()
                warnings += "Form node '${node.nodeId}' references undeclared collection '$targetId'; created implicitly."
            }
            val fields = collectionsById.getValue(targetId)
            node.fields.forEach { field ->
                if (fields.none { it.key == field.fieldId }) {
                    fields += WorkspaceFieldSchema(
                        key = field.fieldId,
                        label = field.label,
                        type = mapFieldType(field.valueType, field.fieldId, warnings),
                        required = field.required,
                        placeholder = field.placeholder,
                        options = field.enumOptions,
                        maxLength = field.maxLength ?: 500
                    )
                }
            }
        }
        val collections = collectionMeta.values.map { schema ->
            schema.copy(fields = collectionsById[schema.id].orEmpty())
        }

        val variables = document.variables.map { v ->
            WorkspaceVariableDef(
                key = v.key,
                label = v.label,
                type = mapVariableType(v.type, v.key, warnings),
                defaultValue = v.defaultValue
            )
        }

        // Screens from routes; nodes grouped by routeId.
        val routes = document.routes.ifEmpty { listOf(PluginScreenRouteDef(routeId = "main", title = manifest.displayName)) }
        val routeIds = routes.map { it.routeId }.toSet()
        val nodesByRoute = mutableMapOf<String, MutableList<PluginNodeDef>>()
        document.nodes.forEach { node ->
            val target = if (node.routeId in routeIds) node.routeId else routes.first().routeId
            if (node.routeId !in routeIds) {
                warnings += "Node '${node.nodeId}' references unknown route '${node.routeId}'; placed on '${routes.first().routeId}'."
            }
            nodesByRoute.getOrPut(target) { mutableListOf() } += node
        }
        val screens = routes.map { route ->
            val blocks = nodesByRoute[route.routeId].orEmpty()
                .sortedWith(compareBy<PluginNodeDef> { it.orderIndex }.thenBy { it.nodeId })
                .mapNotNull { node -> convertNode(node, warnings) }
            WorkspaceScreenDef(
                id = route.routeId,
                title = route.title,
                subtitle = route.description,
                blocks = blocks
            )
        }

        if (document.connections.isNotEmpty()) {
            warnings += "${document.connections.size} V1 connection(s) were not converted (v3 workflows are explicit step lists)."
        }
        document.nodes.forEach { node ->
            if (node.hostCommand != null) {
                warnings += "Node '${node.nodeId}' carried a host command; host commands are not converted (re-author as a pending-action workflow)."
            }
        }
        if (document.appearancePack != null) {
            warnings += "Appearance pack data is not converted by EXT-T6; the V1 Tier-4 runtime remains the source for this package."
        }
        if (manifest.assets.isNotEmpty()) {
            warnings += "${manifest.assets.size} asset(s) were not converted (v3 packages are single-file JSON in this wave)."
        }
        if (manifest.migrations.isNotEmpty() || manifest.dataSchemaVersion != 1) {
            warnings += "V1 data migrations/schema v${manifest.dataSchemaVersion} are not converted; v3 storage starts at schema 1."
        }
        if (manifest.license.isNotBlank() && manifest.license != "MIT") {
            warnings += "License '${manifest.license}' is not carried into format v3."
        }

        val kind = if (manifest.tier >= 4 || document.appearancePack != null) "appearance_pack" else "workspace"
        return ExtensionConversionResultV3(
            extensionPackage = ExtensionPackageV3(
                formatVersion = 3,
                kind = kind,
                pluginId = manifest.pluginId,
                name = manifest.displayName,
                description = manifest.description,
                author = manifest.author.ifBlank { "Local User" },
                version = manifest.version,
                versionCode = manifest.versionCode,
                minHostVersionCode = manifest.minHostVersionCode,
                placements = placements,
                requestedCapabilities = caps.ifEmpty { listOf("cairn.storage") },
                screens = screens,
                collections = collections,
                variables = variables,
                workflows = emptyList(),
                packageSha256 = ""
            ),
            warnings = warnings.distinct()
        )
    }

    /**
     * Converts raw package entries (V1 ZIP contents or S2 graph layout) by
     * running the existing host validator/normalizer first — conversion never
     * bypasses validation. S2 packages normalize into the V1 model inside
     * [PluginPackageValidator.validateEntries].
     */
    fun convertEntriesToV3(
        entries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<ExtensionConversionResultV3> {
        val report = PluginPackageValidator.validateEntries(entries, hostProfile)
        val manifest = report.manifest
        val document = report.document
        if (!report.valid || manifest == null || document == null) {
            val first = report.issues.firstOrNull { it.severity == "error" }
            return Result.failure(
                IllegalArgumentException(first?.message ?: "Package failed host validation; conversion aborted.")
            )
        }
        return Result.success(convertV1(manifest, document))
    }

    private fun canonicalizeCapabilities(raw: List<String>): Pair<List<String>, List<String>> {
        val warnings = mutableListOf<String>()
        val out = mutableListOf<String>()
        raw.forEach { id ->
            val canonical = ExtensionCapabilityRegistry.canonicalIdForLegacy(id)
            if (canonical == null) {
                warnings += "Capability '$id' has no canonical mapping and was dropped."
            } else if (canonical !in out) {
                out += canonical
            }
        }
        return out to warnings
    }

    private fun mapFieldType(v1Type: String, fieldId: String, warnings: MutableList<String>): String =
        when (v1Type) {
            "text" -> WorkspaceFieldType.TEXT.id
            "enum" -> WorkspaceFieldType.CHOICE.id
            "boolean" -> WorkspaceFieldType.BOOLEAN.id
            "number" -> WorkspaceFieldType.NUMBER.id
            "duration_minutes" -> WorkspaceFieldType.DURATION_MINUTES.id
            "utc_timestamp" -> WorkspaceFieldType.DATE.id
            "record_list" -> {
                warnings += "Field '$fieldId' type 'record_list' approximated as relation_collection."
                WorkspaceFieldType.RELATION_COLLECTION.id
            }
            else -> {
                warnings += "Field '$fieldId' has unknown V1 type '$v1Type'; mapped to text."
                WorkspaceFieldType.TEXT.id
            }
        }

    private fun mapVariableType(v1Type: String, key: String, warnings: MutableList<String>): String =
        when (v1Type) {
            "text" -> "text"
            "number" -> "number"
            "boolean" -> "boolean"
            "enum" -> { warnings += "Variable '$key' type 'enum' approximated as text."; "text" }
            "duration_minutes" -> { warnings += "Variable '$key' type 'duration_minutes' approximated as number."; "number" }
            "utc_timestamp" -> { warnings += "Variable '$key' type 'utc_timestamp' approximated as text."; "text" }
            "record_list" -> { warnings += "Variable '$key' type 'record_list' approximated as text."; "text" }
            else -> { warnings += "Variable '$key' has unknown V1 type '$v1Type'; mapped to text."; "text" }
        }

    private fun convertNode(node: PluginNodeDef, warnings: MutableList<String>): WorkspaceBlockDef? {
        if (node.hostCommand != null) return null // warned by caller pass
        return when (node.type) {
            PluginNodeType.CARD.id -> baseBlock(node, WorkspaceBlockType.CARD.id)
            PluginNodeType.FORM.id -> baseBlock(node, WorkspaceBlockType.FORM.id)
            PluginNodeType.RECORD_LIST.id -> baseBlock(node, WorkspaceBlockType.RECORD_LIST.id)
            PluginNodeType.SEARCH_BAR.id -> baseBlock(node, WorkspaceBlockType.SEARCH_FILTER_BAR.id)
            PluginNodeType.TIMER_COUNTDOWN.id ->
                baseBlock(node, WorkspaceBlockType.TIMER.id).copy(timerMinutes = node.timerMinutes.coerceIn(1, 480))
            PluginNodeType.NAVIGATE_ROUTE.id ->
                baseBlock(node, WorkspaceBlockType.NAV_LINK.id).copy(targetScreenId = node.targetRouteId.orEmpty())
            PluginNodeType.CONTAINER.id -> {
                warnings += "Container node '${node.nodeId}' flattened (children keep screen order)."
                null
            }
            PluginNodeType.STATE_WRITE.id, PluginNodeType.DELETE_RECORD.id,
            PluginNodeType.VARIABLE_SET.id, PluginNodeType.CONFIRMATION.id,
            PluginNodeType.DISTILL_NOTE.id, PluginNodeType.WIKILINK_INDEX.id -> {
                warnings += "Workflow-style node '${node.nodeId}' (${node.type}) was not converted; re-author as a v3 workflow."
                null
            }
            else -> {
                warnings += "Unknown V1 node type '${node.type}' on node '${node.nodeId}'; skipped."
                null
            }
        }
    }

    private fun baseBlock(node: PluginNodeDef, type: String): WorkspaceBlockDef =
        WorkspaceBlockDef(
            id = node.nodeId,
            type = type,
            title = node.title,
            body = node.body,
            collectionId = node.recordCollection.orEmpty(),
            variableKey = node.targetVariable.orEmpty(),
            actionLabel = node.actionLabel,
            visibleWhen = node.visibilityCondition?.let { cond ->
                WorkspaceConditionExpr(
                    leftOperand = cond.variableKey,
                    operator = cond.operator,
                    rightOperand = cond.expectedValue
                )
            }
        )
}
