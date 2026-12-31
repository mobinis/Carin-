package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.contentOrNull
import java.io.File

/**
 * EXT-T5 (campaign amendment): Format-v3 extension store + lifecycle.
 *
 * Mirrors the proven V2 store patterns (atomic writes, registry file,
 * rollback snapshots, orphaned-data flows) with the H-spec hardening:
 * staged activation (validate -> stage -> approve -> activate), dependency
 * and conflict enforcement at activation, monotonic versionCode, three
 * generations of rollback retention, auto-quarantine after repeated runtime
 * failures, and aggregate/per-extension state quotas. Storage root:
 * `<baseDir>/cairn_extensions_v3/` (packages/, staged/, states/, rollbacks/).
 */
@Serializable
data class InstalledExtensionV3(
    val pluginId: String,
    val kind: String = "workspace",
    val name: String,
    val description: String = "",
    val version: String = "1.0.0",
    val versionCode: Int = 1,
    /** staged | enabled | disabled | quarantined */
    val lifecycleState: String = "staged",
    val enabled: Boolean = false,
    val activePlacements: List<String> = emptyList(),
    /** Canonical capability ids (ExtensionCapabilityRegistry). */
    val grantedCapabilities: List<String> = emptyList(),
    val packageSha256: String = "",
    val failureCount: Int = 0,
    val lastError: String = "",
    val stagedVersionCode: Int? = null,
    val hasRollbackSnapshot: Boolean = false,
    val installedAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class ExtensionRegistryV3(
    val schemaVersion: Int = 3,
    val extensions: List<InstalledExtensionV3> = emptyList()
)

@Serializable
data class ExtensionRollbackSnapshotV3(
    val previousPackage: ExtensionPackageV3,
    val previousGrantedCapabilities: List<String>,
    val previousState: PluginWorkspaceRuntimeState,
    val capturedAtEpochMs: Long
)

@Serializable
data class ExtensionOrphanedDataV3(
    val pluginId: String,
    val recordCount: Int,
    val variableCount: Int,
    val updatedAtEpochMs: Long
)

class ExtensionPlatformV3Store(private val baseDir: File) {

    private val rootDir = File(baseDir, "cairn_extensions_v3")
    private val packagesDir = File(rootDir, "packages")
    private val stagedDir = File(rootDir, "staged")
    private val statesDir = File(rootDir, "states")
    private val rollbacksDir = File(rootDir, "rollbacks")
    private val registryFile = File(rootDir, "registry_v3.json")
    private val storeLock = Any()

    @Volatile
    private var dirsInitialized = false

    companion object {
        const val MAX_REGISTERED_EXTENSIONS = 64
        const val MAX_ROLLBACK_GENERATIONS = 3
        const val MAX_STATE_BYTES = 2 * 1024 * 1024
        const val MAX_TOTAL_STATE_BYTES = 32 * 1024 * 1024
        const val QUARANTINE_FAILURE_THRESHOLD = 3
        const val STATE_STAGED = "staged"
        const val STATE_ENABLED = "enabled"
        const val STATE_DISABLED = "disabled"
        const val STATE_QUARANTINED = "quarantined"
    }

    internal fun ensureDirectoriesInitialized() {
        if (dirsInitialized) return
        synchronized(storeLock) {
            if (dirsInitialized) return
            rootDir.mkdirs(); packagesDir.mkdirs(); stagedDir.mkdirs(); statesDir.mkdirs(); rollbacksDir.mkdirs()
            dirsInitialized = true
        }
    }

    private fun safeFileName(id: String): String =
        id.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80).ifBlank { "extension" }

    private fun writeAtomic(file: File, content: String) {
        ensureDirectoriesInitialized()
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun loadRegistry(): ExtensionRegistryV3 {
        ensureDirectoriesInitialized()
        if (!registryFile.exists()) return ExtensionRegistryV3()
        return runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(
                ExtensionRegistryV3.serializer(), registryFile.readText(Charsets.UTF_8)
            )
        }.getOrDefault(ExtensionRegistryV3())
    }

    private fun saveRegistry(registry: ExtensionRegistryV3) {
        writeAtomic(
            registryFile,
            PluginWorkspaceV2Json.strict.encodeToString(ExtensionRegistryV3.serializer(), registry)
        )
    }

    fun listInstalled(): List<InstalledExtensionV3> = loadRegistry().extensions

    fun loadInstalled(pluginId: String): InstalledExtensionV3? =
        loadRegistry().extensions.firstOrNull { it.pluginId == pluginId }

    fun loadPackage(pluginId: String): ExtensionPackageV3? {
        ensureDirectoriesInitialized()
        val f = File(packagesDir, "${safeFileName(pluginId)}.json")
        if (!f.exists()) return null
        return runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(
                ExtensionPackageV3.serializer(), f.readText(Charsets.UTF_8)
            )
        }.getOrNull()
    }

    fun loadStagedPackage(pluginId: String): ExtensionPackageV3? {
        ensureDirectoriesInitialized()
        val f = File(stagedDir, "${safeFileName(pluginId)}.json")
        if (!f.exists()) return null
        return runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(
                ExtensionPackageV3.serializer(), f.readText(Charsets.UTF_8)
            )
        }.getOrNull()
    }

    private fun initialStateFor(pkg: ExtensionPackageV3): PluginWorkspaceRuntimeState =
        PluginWorkspaceRuntimeState(
            pluginId = pkg.pluginId,
            activeScreenId = pkg.screens.firstOrNull()?.id ?: "main",
            variables = pkg.variables.associate { it.key to it.defaultValue }
        )

    fun loadRuntimeState(pluginId: String, pkg: ExtensionPackageV3? = null): PluginWorkspaceRuntimeState {
        ensureDirectoriesInitialized()
        val f = File(statesDir, "${safeFileName(pluginId)}.json")
        if (f.exists()) {
            val loaded = runCatching {
                PluginWorkspaceV2Json.tolerant.decodeFromString(
                    PluginWorkspaceRuntimeState.serializer(), f.readText(Charsets.UTF_8)
                )
            }.getOrNull()
            if (loaded != null) return loaded
        }
        return if (pkg != null) initialStateFor(pkg) else PluginWorkspaceRuntimeState(pluginId = pluginId)
    }

    /**
     * Persists runtime state with per-extension and aggregate quotas.
     * @throws IllegalStateException with `STATE_QUOTA_EXCEEDED` when a cap would be exceeded.
     */
    fun saveRuntimeState(state: PluginWorkspaceRuntimeState) {
        val encoded = PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceRuntimeState.serializer(), state)
        val bytes = encoded.toByteArray(Charsets.UTF_8).size
        if (bytes > MAX_STATE_BYTES) {
            throw IllegalStateException(
                "STATE_QUOTA_EXCEEDED: state for '${state.pluginId}' is $bytes bytes (limit $MAX_STATE_BYTES)."
            )
        }
        synchronized(storeLock) {
            ensureDirectoriesInitialized()
            val othersBytes = statesDir.listFiles()
                ?.filter { it.name.endsWith(".json") && it.name != "${safeFileName(state.pluginId)}.json" }
                ?.sumOf { it.length() } ?: 0L
            if (othersBytes + bytes > MAX_TOTAL_STATE_BYTES) {
                throw IllegalStateException(
                    "STATE_QUOTA_EXCEEDED: aggregate extension state would exceed $MAX_TOTAL_STATE_BYTES bytes."
                )
            }
            writeAtomic(File(statesDir, "${safeFileName(state.pluginId)}.json"), encoded)
        }
    }

    private fun safeGrants(pkg: ExtensionPackageV3, approved: Collection<String>): List<String> {
        val requestedCanonical = pkg.requestedCapabilities
            .mapNotNull { ExtensionCapabilityRegistry.canonicalIdForLegacy(it) }
            .toSet()
        return approved.mapNotNull { raw ->
            val canonical = ExtensionCapabilityRegistry.canonicalIdForLegacy(raw) ?: return@mapNotNull null
            if (canonical !in requestedCanonical) return@mapNotNull null
            if (ExtensionCapabilityRegistry.isDenied(raw) || ExtensionCapabilityRegistry.isDenied(canonical)) return@mapNotNull null
            canonical
        }.distinct()
    }

    private fun safePlacements(selected: List<String>): List<String> =
        selected.filter { PluginPlacementOption.fromId(it) != null }.distinct()
            .ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) }

    /**
     * Validates and stages a package without activating it. Staging never
     * touches the active package/state of an installed extension.
     */
    fun stage(
        pkg: ExtensionPackageV3,
        approvedCapabilities: Collection<String>,
        selectedPlacements: List<String> = pkg.placements,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledExtensionV3> = synchronized(storeLock) {
        val validation = ExtensionPlatformV3Validator.validate(pkg)
        if (!validation.valid) {
            val first = validation.issues.firstOrNull { it.severity == "error" }
            return@synchronized Result.failure(IllegalArgumentException(first?.headline ?: "Extension failed validation."))
        }
        val stamped = pkg.copy(packageSha256 = validation.packageSha256)
        val reg = loadRegistry()
        val existing = reg.extensions.firstOrNull { it.pluginId == stamped.pluginId }
        if (existing != null && stamped.versionCode < existing.versionCode) {
            return@synchronized Result.failure(
                IllegalArgumentException(
                    "VERSION_DOWNGRADE_BLOCKED: installed versionCode ${existing.versionCode} is newer than incoming ${stamped.versionCode}. " +
                        "Use Rollback in Plugin Manager instead of re-importing an older package."
                )
            )
        }
        if (existing == null && reg.extensions.size >= MAX_REGISTERED_EXTENSIONS) {
            return@synchronized Result.failure(
                IllegalArgumentException("Extension limit reached ($MAX_REGISTERED_EXTENSIONS). Remove an extension before installing another.")
            )
        }
        val grants = safeGrants(stamped, approvedCapabilities)
        val placements = safePlacements(selectedPlacements)
        writeAtomic(
            File(stagedDir, "${safeFileName(stamped.pluginId)}.json"),
            PluginWorkspaceV2Json.strict.encodeToString(ExtensionPackageV3.serializer(), stamped)
        )
        saveStagedIntent(stamped.pluginId, grants, placements)
        var record: InstalledExtensionV3? = null
        val updated = if (existing != null) {
            reg.extensions.map { rec ->
                if (rec.pluginId == stamped.pluginId) {
                    // Preserve active fields; remember the staged candidate + its grants/placements sidecar via staged file only.
                    rec.copy(stagedVersionCode = stamped.versionCode, updatedAtEpochMs = nowMs).also { record = it }
                } else rec
            }
        } else {
            val created = InstalledExtensionV3(
                pluginId = stamped.pluginId,
                kind = stamped.kind,
                name = stamped.name,
                description = stamped.description,
                version = stamped.version,
                versionCode = stamped.versionCode,
                lifecycleState = STATE_STAGED,
                enabled = false,
                activePlacements = placements,
                grantedCapabilities = grants,
                packageSha256 = stamped.packageSha256,
                stagedVersionCode = stamped.versionCode,
                installedAtEpochMs = nowMs,
                updatedAtEpochMs = nowMs
            )
            record = created
            reg.extensions + created
        }
        saveRegistry(reg.copy(extensions = updated))
        // Stash approved grants/placements for activation in a sidecar record round-trip:
        // simplest durable carrier is the staged package itself plus registry fields on
        // first install; for updates we rewrite the record's grant/placement intent on activate.
        Result.success(record ?: return@synchronized Result.failure(IllegalStateException("Registry record missing after staging.")))
    }

    /** Grants/placements remembered at stage time for updates (kept in the staged record fields). */
    private data class StagedIntent(val grants: List<String>, val placements: List<String>)

    private fun stagedIntentFile(pluginId: String) = File(stagedDir, "${safeFileName(pluginId)}.intent.json")

    /**
     * Activates the staged package transactionally: re-validates, enforces
     * dependencies/conflicts, snapshots the previous active version (for
     * rollback), merges runtime state, and only then flips the registry.
     * [approvedCapabilities]/[selectedPlacements] override the staged intent
     * when non-null (Plugin Manager re-approval flows).
     */
    /** Stages a validated package, records explicit grants, then activates it transactionally. */
    fun stageAndActivate(
        pkg: ExtensionPackageV3,
        approvedCapabilities: Collection<String>,
        selectedPlacements: List<String> = pkg.placements,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledExtensionV3> {
        val staged = stage(pkg, approvedCapabilities, selectedPlacements, nowMs)
        if (staged.isFailure) return staged
        return activateStaged(
            pluginId = pkg.pluginId,
            approvedCapabilities = approvedCapabilities,
            selectedPlacements = selectedPlacements,
            nowMs = nowMs
        )
    }

    fun activateStaged(
        pluginId: String,
        approvedCapabilities: Collection<String>? = null,
        selectedPlacements: List<String>? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledExtensionV3> = synchronized(storeLock) {
        val staged = loadStagedPackage(pluginId)
            ?: return@synchronized Result.failure(IllegalArgumentException("No staged package for '$pluginId'. Stage it first."))
        val validation = ExtensionPlatformV3Validator.validate(staged)
        if (!validation.valid) {
            val first = validation.issues.firstOrNull { it.severity == "error" }
            return@synchronized Result.failure(IllegalArgumentException(first?.headline ?: "Staged package failed re-validation."))
        }
        val reg = loadRegistry()
        val existing = reg.extensions.firstOrNull { it.pluginId == pluginId }
        // Dependencies must be installed (active package present) and version-compatible.
        for (dep in staged.dependencies) {
            val depRecord = reg.extensions.firstOrNull { it.pluginId == dep.id }
            val depPkg = if (depRecord != null) loadPackage(dep.id) ?: staged.takeIf { it.pluginId == dep.id } else null
            if (depRecord == null || (depPkg == null && dep.id != pluginId)) {
                return@synchronized Result.failure(
                    IllegalArgumentException("MISSING_DEPENDENCY: '${staged.name}' requires '${dep.id}', which is not installed. Install it first.")
                )
            }
            val installedVersion = depPkg?.version ?: depRecord.version
            val triple = parseSemverTriple(installedVersion)
            if (triple == null || !ExtensionPlatformV3Validator.satisfiesSemverRange(triple, dep.versionRange)) {
                return@synchronized Result.failure(
                    IllegalArgumentException("DEPENDENCY_VERSION_MISMATCH: '${dep.id}' v$installedVersion does not satisfy '${dep.versionRange}'.")
                )
            }
        }
        for (conflictId in staged.conflictsWith) {
            if (conflictId != pluginId && reg.extensions.any { it.pluginId == conflictId }) {
                val clash = reg.extensions.first { it.pluginId == conflictId }
                return@synchronized Result.failure(
                    IllegalArgumentException("CONFLICT: '${staged.name}' conflicts with installed extension '${clash.name}' (${clash.pluginId}). Remove one of them first.")
                )
            }
        }
        val intentGrants = approvedCapabilities ?: loadStagedIntent(pluginId)?.grants ?: existing?.grantedCapabilities.orEmpty()
        val intentPlacements = selectedPlacements ?: loadStagedIntent(pluginId)?.placements ?: existing?.activePlacements.orEmpty()
        val grants = safeGrants(staged, intentGrants)
        val placements = safePlacements(intentPlacements.ifEmpty { staged.placements })

        val previousPkg = loadPackage(pluginId)
        if (previousPkg != null && existing != null) {
            captureRollbackSnapshot(previousPkg, existing.grantedCapabilities, loadRuntimeState(pluginId, previousPkg), nowMs)
        }
        writeAtomic(
            File(packagesDir, "${safeFileName(pluginId)}.json"),
            PluginWorkspaceV2Json.strict.encodeToString(ExtensionPackageV3.serializer(), staged)
        )
        val currentState = loadRuntimeState(pluginId, staged)
        val mergedVars = staged.variables.associate { it.key to it.defaultValue } + currentState.variables
        val mergedCols = staged.collections.associate { it.id to emptyList<WorkspaceRecord>() } + currentState.recordsByCollection
        saveRuntimeState(
            currentState.copy(
                activeScreenId = currentState.activeScreenId.takeIf { id -> staged.screens.any { it.id == id } }
                    ?: staged.screens.firstOrNull()?.id ?: "main",
                variables = mergedVars,
                recordsByCollection = mergedCols,
                updatedAtEpochMs = nowMs
            )
        )
        var updatedRecord: InstalledExtensionV3? = null
        val updatedList = if (existing != null) {
            reg.extensions.map { rec ->
                if (rec.pluginId == pluginId) {
                    rec.copy(
                        kind = staged.kind,
                        name = staged.name,
                        description = staged.description,
                        version = staged.version,
                        versionCode = staged.versionCode,
                        lifecycleState = STATE_ENABLED,
                        enabled = true,
                        activePlacements = placements,
                        grantedCapabilities = grants,
                        packageSha256 = staged.packageSha256,
                        failureCount = 0,
                        lastError = "",
                        stagedVersionCode = null,
                        hasRollbackSnapshot = listRollbackSnapshots(pluginId).isNotEmpty(),
                        updatedAtEpochMs = nowMs
                    ).also { updatedRecord = it }
                } else rec
            }
        } else {
            val created = InstalledExtensionV3(
                pluginId = staged.pluginId,
                kind = staged.kind,
                name = staged.name,
                description = staged.description,
                version = staged.version,
                versionCode = staged.versionCode,
                lifecycleState = STATE_ENABLED,
                enabled = true,
                activePlacements = placements,
                grantedCapabilities = grants,
                packageSha256 = staged.packageSha256,
                stagedVersionCode = null,
                installedAtEpochMs = nowMs,
                updatedAtEpochMs = nowMs
            )
            updatedRecord = created
            reg.extensions + created
        }
        saveRegistry(ExtensionRegistryV3(extensions = updatedList))
        File(stagedDir, "${safeFileName(pluginId)}.json").delete()
        stagedIntentFile(pluginId).delete()
        Result.success(updatedRecord ?: return@synchronized Result.failure(IllegalStateException("Registry record missing after activation.")))
    }

    fun installOrUpdate(
        pkg: ExtensionPackageV3,
        approvedCapabilities: Collection<String>,
        selectedPlacements: List<String> = pkg.placements,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledExtensionV3> {
        val staged = stage(pkg, approvedCapabilities, selectedPlacements, nowMs)
        if (staged.isFailure) return staged
        return activateStaged(pkg.pluginId, approvedCapabilities, selectedPlacements, nowMs)
    }

    private fun loadStagedIntent(pluginId: String): StagedIntent? {
        val f = stagedIntentFile(pluginId)
        if (!f.exists()) return null
        return runCatching {
            val obj = PluginWorkspaceV2Json.tolerant.parseToJsonElement(f.readText(Charsets.UTF_8)) as kotlinx.serialization.json.JsonObject
            val grants = (obj["grants"] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { (it as kotlinx.serialization.json.JsonPrimitive).contentOrNull }
                .orEmpty()
            val placements = (obj["placements"] as kotlinx.serialization.json.JsonArray).mapNotNull { (it as kotlinx.serialization.json.JsonPrimitive).contentOrNull }
            StagedIntent(grants, placements)
        }.getOrNull()
    }

    private fun saveStagedIntent(pluginId: String, grants: List<String>, placements: List<String>) {
        val json = kotlinx.serialization.json.buildJsonObject {
            put("grants", kotlinx.serialization.json.buildJsonArray {
                grants.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) }
            })
            put("placements", kotlinx.serialization.json.buildJsonArray {
                placements.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) }
            })
        }
        writeAtomic(stagedIntentFile(pluginId), PluginWorkspaceV2Json.strict.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), json))
    }

    fun setEnabled(pluginId: String, enabled: Boolean, nowMs: Long = System.currentTimeMillis()): Result<InstalledExtensionV3> =
        synchronized(storeLock) {
            val reg = loadRegistry()
            val rec = reg.extensions.firstOrNull { it.pluginId == pluginId }
                ?: return@synchronized Result.failure(IllegalArgumentException("Extension '$pluginId' was not found."))
            if (enabled && rec.lifecycleState == STATE_QUARANTINED) {
                return@synchronized Result.failure(IllegalArgumentException("Extension '$pluginId' is quarantined. Recover it before enabling."))
            }
            if (enabled && loadPackage(pluginId) == null) {
                return@synchronized Result.failure(IllegalArgumentException("Extension '$pluginId' has no activated package. Activate the staged package first."))
            }
            var updated: InstalledExtensionV3? = null
            saveRegistry(reg.copy(extensions = reg.extensions.map { r ->
                if (r.pluginId == pluginId) {
                    r.copy(
                        enabled = enabled,
                        lifecycleState = if (enabled) STATE_ENABLED else if (r.lifecycleState == STATE_QUARANTINED) STATE_QUARANTINED else STATE_DISABLED,
                        updatedAtEpochMs = nowMs
                    ).also { updated = it }
                } else r
            }))
            Result.success(updated ?: return@synchronized Result.failure(IllegalStateException("Registry record missing.")))
        }

    /** Records a successful workflow execution and clears the consecutive failure streak. */
    fun recordExecutionSuccess(pluginId: String, nowMs: Long = System.currentTimeMillis()): InstalledExtensionV3? =
        synchronized(storeLock) {
            val reg = loadRegistry()
            if (reg.extensions.none { it.pluginId == pluginId }) return@synchronized null
            var updated: InstalledExtensionV3? = null
            saveRegistry(reg.copy(extensions = reg.extensions.map { rec ->
                if (rec.pluginId == pluginId) {
                    val cleared = if (rec.failureCount != 0 || rec.lastError.isNotEmpty()) {
                        rec.copy(failureCount = 0, lastError = "", updatedAtEpochMs = nowMs)
                    } else rec
                    updated = cleared
                    cleared
                } else rec
            }))
            updated
        }

    /** Records a runtime failure; at the threshold the extension is quarantined (disabled). */
    fun recordExecutionFailure(pluginId: String, error: String, nowMs: Long = System.currentTimeMillis()): InstalledExtensionV3? =
        synchronized(storeLock) {
            val reg = loadRegistry()
            var updated: InstalledExtensionV3? = null
            saveRegistry(reg.copy(extensions = reg.extensions.map { rec ->
                if (rec.pluginId == pluginId) {
                    val count = rec.failureCount + 1
                    val quarantined = count >= QUARANTINE_FAILURE_THRESHOLD
                    rec.copy(
                        failureCount = count,
                        lastError = error.take(300),
                        enabled = if (quarantined) false else rec.enabled,
                        lifecycleState = if (quarantined) STATE_QUARANTINED else rec.lifecycleState,
                        updatedAtEpochMs = nowMs
                    ).also { updated = it }
                } else rec
            }))
            updated
        }

    fun recoverQuarantined(pluginId: String, nowMs: Long = System.currentTimeMillis()): Result<InstalledExtensionV3> =
        synchronized(storeLock) {
            val rec = loadInstalled(pluginId)
                ?: return@synchronized Result.failure(IllegalArgumentException("Extension '$pluginId' was not found."))
            if (rec.lifecycleState != STATE_QUARANTINED) {
                return@synchronized Result.failure(IllegalArgumentException("Extension '$pluginId' is not quarantined."))
            }
            val pkg = loadPackage(pluginId)
                ?: return@synchronized Result.failure(IllegalStateException("Quarantined package is missing; reinstall required."))
            val validation = ExtensionPlatformV3Validator.validate(pkg)
            if (!validation.valid) {
                val first = validation.issues.firstOrNull { it.severity == "error" }
                return@synchronized Result.failure(IllegalArgumentException(first?.headline ?: "Package no longer validates."))
            }
            val reg = loadRegistry()
            var updated: InstalledExtensionV3? = null
            saveRegistry(reg.copy(extensions = reg.extensions.map { r ->
                if (r.pluginId == pluginId) {
                    r.copy(lifecycleState = STATE_DISABLED, enabled = false, failureCount = 0, lastError = "", updatedAtEpochMs = nowMs)
                        .also { updated = it }
                } else r
            }))
            Result.success(updated ?: return@synchronized Result.failure(IllegalStateException("Registry record missing.")))
        }

    private fun captureRollbackSnapshot(
        previousPackage: ExtensionPackageV3,
        previousGrants: List<String>,
        previousState: PluginWorkspaceRuntimeState,
        nowMs: Long
    ) {
        ensureDirectoriesInitialized()
        val snap = ExtensionRollbackSnapshotV3(previousPackage, previousGrants, previousState, nowMs)
        val file = File(rollbacksDir, "${safeFileName(previousPackage.pluginId)}__$nowMs.json")
        writeAtomic(file, PluginWorkspaceV2Json.strict.encodeToString(ExtensionRollbackSnapshotV3.serializer(), snap))
        // Retain only the newest MAX_ROLLBACK_GENERATIONS snapshots.
        val snaps = listRollbackSnapshots(previousPackage.pluginId)
        snaps.drop(MAX_ROLLBACK_GENERATIONS).forEach { old ->
            File(rollbacksDir, "${safeFileName(previousPackage.pluginId)}__${old.capturedAtEpochMs}.json").delete()
        }
    }

    fun listRollbackSnapshots(pluginId: String): List<ExtensionRollbackSnapshotV3> {
        ensureDirectoriesInitialized()
        val prefix = "${safeFileName(pluginId)}__"
        return rollbacksDir.listFiles()
            ?.filter { it.name.startsWith(prefix) && it.name.endsWith(".json") }
            ?.mapNotNull { f ->
                runCatching {
                    PluginWorkspaceV2Json.tolerant.decodeFromString(
                        ExtensionRollbackSnapshotV3.serializer(), f.readText(Charsets.UTF_8)
                    )
                }.getOrNull()
            }.orEmpty().sortedByDescending { it.capturedAtEpochMs }
    }

    /** Restores the newest snapshot into DISABLED state (pending user review), consuming that snapshot. */
    fun rollbackToPrevious(pluginId: String, nowMs: Long = System.currentTimeMillis()): Result<InstalledExtensionV3> =
        synchronized(storeLock) {
            val snaps = listRollbackSnapshots(pluginId)
            val snap = snaps.firstOrNull()
                ?: return@synchronized Result.failure(IllegalStateException("No rollback snapshot exists for this extension."))
            writeAtomic(
                File(packagesDir, "${safeFileName(pluginId)}.json"),
                PluginWorkspaceV2Json.strict.encodeToString(ExtensionPackageV3.serializer(), snap.previousPackage)
            )
            saveRuntimeState(snap.previousState.copy(updatedAtEpochMs = nowMs))
            File(rollbacksDir, "${safeFileName(pluginId)}__${snap.capturedAtEpochMs}.json").delete()
            val reg = loadRegistry()
            var restored: InstalledExtensionV3? = null
            saveRegistry(reg.copy(extensions = reg.extensions.map { rec ->
                if (rec.pluginId == pluginId) {
                    rec.copy(
                        name = snap.previousPackage.name,
                        description = snap.previousPackage.description,
                        version = snap.previousPackage.version,
                        versionCode = snap.previousPackage.versionCode,
                        kind = snap.previousPackage.kind,
                        lifecycleState = STATE_DISABLED,
                        enabled = false,
                        grantedCapabilities = snap.previousGrantedCapabilities,
                        packageSha256 = snap.previousPackage.packageSha256,
                        failureCount = 0,
                        lastError = "",
                        stagedVersionCode = null,
                        hasRollbackSnapshot = listRollbackSnapshots(pluginId).isNotEmpty(),
                        updatedAtEpochMs = nowMs
                    ).also { restored = it }
                } else rec
            }))
            Result.success(restored ?: return@synchronized Result.failure(IllegalArgumentException("Extension '$pluginId' was not found in registry.")))
        }

    fun uninstall(pluginId: String, keepData: Boolean): Boolean = synchronized(storeLock) {
        val reg = loadRegistry()
        val existed = reg.extensions.any { it.pluginId == pluginId }
        if (existed) {
            saveRegistry(reg.copy(extensions = reg.extensions.filterNot { it.pluginId == pluginId }))
        }
        File(packagesDir, "${safeFileName(pluginId)}.json").delete()
        File(stagedDir, "${safeFileName(pluginId)}.json").delete()
        stagedIntentFile(pluginId).delete()
        rollbacksDir.listFiles()
            ?.filter { it.name.startsWith("${safeFileName(pluginId)}__") }
            ?.forEach { it.delete() }
        if (!keepData) {
            File(statesDir, "${safeFileName(pluginId)}.json").delete()
        }
        existed
    }

    fun listOrphanedData(): List<ExtensionOrphanedDataV3> {
        ensureDirectoriesInitialized()
        val registered = loadRegistry().extensions.map { safeFileName(it.pluginId) }.toSet()
        return statesDir.listFiles()
            ?.filter { it.name.endsWith(".json") && it.name.removeSuffix(".json") !in registered }
            ?.mapNotNull { f ->
                val state = runCatching {
                    PluginWorkspaceV2Json.tolerant.decodeFromString(
                        PluginWorkspaceRuntimeState.serializer(), f.readText(Charsets.UTF_8)
                    )
                }.getOrNull() ?: return@mapNotNull null
                ExtensionOrphanedDataV3(
                    pluginId = state.pluginId,
                    recordCount = state.recordsByCollection.values.sumOf { it.size },
                    variableCount = state.variables.size,
                    updatedAtEpochMs = state.updatedAtEpochMs
                )
            }.orEmpty().sortedBy { it.pluginId.lowercase() }
    }

    fun deleteOrphanedData(pluginId: String): Boolean {
        ensureDirectoriesInitialized()
        val f = File(statesDir, "${safeFileName(pluginId)}.json")
        return f.exists() && f.delete()
    }

    /**
     * EXT-T6: relink orphaned v3 runtime state to an installed extension.
     * Copies (never moves) the orphan state into the target extension's state
     * namespace after re-validating against the active package's collections.
     * Unalignable collections are dropped from the relinked state but preserved
     * in the original orphan file until the caller explicitly deletes it.
     */
    fun relinkOrphanedData(
        orphanPluginId: String,
        targetPluginId: String,
        replaceExisting: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): Result<PluginWorkspaceRuntimeState> = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val orphanFile = File(statesDir, "${safeFileName(orphanPluginId)}.json")
        if (!orphanFile.exists()) {
            return@synchronized Result.failure(IllegalArgumentException("No orphaned state found for '$orphanPluginId'."))
        }
        val orphanState = runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(PluginWorkspaceRuntimeState.serializer(), orphanFile.readText(Charsets.UTF_8))
        }.getOrElse { return@synchronized Result.failure(IllegalArgumentException("Orphaned state is unreadable.")) }
        val targetPkg = loadPackage(targetPluginId)
            ?: return@synchronized Result.failure(IllegalArgumentException("Target extension '$targetPluginId' is not installed."))
        if (orphanPluginId == targetPluginId) {
            return@synchronized Result.failure(IllegalArgumentException("Orphan and target extension must be different."))
        }
        val targetCollections = targetPkg.collections.map { it.id }.toSet()
        val aligned = orphanState.recordsByCollection.filterKeys { it in targetCollections }
        val existingTargetState = loadRuntimeState(targetPluginId, targetPkg)
        val defaultTargetVars = targetPkg.variables.associate { it.key to it.defaultValue }
        val hasPopulatedTargetState = existingTargetState.recordsByCollection.values.any { it.isNotEmpty() } ||
            existingTargetState.variables != defaultTargetVars
        if (!replaceExisting && hasPopulatedTargetState) {
            return@synchronized Result.failure(IllegalStateException("Target extension already has state. Explicitly confirm replacement before relinking."))
        }
        val relinked = PluginWorkspaceRuntimeState(
            pluginId = targetPluginId,
            recordsByCollection = if (replaceExisting) aligned else existingTargetState.recordsByCollection + aligned,
            variables = if (replaceExisting) orphanState.variables else existingTargetState.variables + orphanState.variables,
            updatedAtEpochMs = nowMs
        )
        saveRuntimeState(relinked)
        Result.success(relinked)
    }

    /** EXT-T6: export orphaned state as JSON (for unalignable-collections manual recovery). */
    fun exportOrphanedDataJson(orphanPluginId: String): Result<String> = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val orphanFile = File(statesDir, "${safeFileName(orphanPluginId)}.json")
        if (!orphanFile.exists()) {
            return@synchronized Result.failure(IllegalArgumentException("No orphaned state found for '$orphanPluginId'."))
        }
        val raw = runCatching { orphanFile.readText(Charsets.UTF_8) }.getOrElse {
            return@synchronized Result.failure(IllegalArgumentException("Orphaned state is unreadable."))
        }
        // Return canonicalized JSON (tolerant read -> strict write) so export is well-formed.
        val state = runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(PluginWorkspaceRuntimeState.serializer(), raw)
        }.getOrElse { return@synchronized Result.failure(IllegalArgumentException("Orphaned state is not valid JSON state.")) }
        Result.success(PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceRuntimeState.serializer(), state))
    }

    private fun parseSemverTriple(version: String): Triple<Int, Int, Int>? {
        val parts = version.trim().split(".")
        if (parts.size != 3) return null
        val nums = parts.mapNotNull { it.toIntOrNull() }
        if (nums.size != 3) return null
        return Triple(nums[0], nums[1], nums[2])
    }
}
