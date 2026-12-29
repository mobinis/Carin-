package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.security.MessageDigest
import java.util.Locale

/**
 * EXT-T4: validator for Extension Format v3. Standalone (no delegation to the
 * V2 validator, whose capability vocabulary differs): format/id/version
 * checks, canonical capability checks via [ExtensionCapabilityRegistry],
 * placement/dependency/conflict validation, structural caps reusing the V2
 * quota numbers, a *scoped* security scan (free-text fields exempt; code-like
 * fields such as workflow expressions scanned), and SHA-256 integrity.
 */
object ExtensionPlatformV3Validator {
    const val MAX_PACKAGE_BYTES = 512 * 1024
    const val MAX_SCREENS = 12
    const val MAX_BLOCKS_PER_SCREEN = 32
    const val MAX_COLLECTIONS = 12
    const val MAX_WORKFLOWS = 24
    const val MAX_WORKFLOW_STEPS = 64
    const val MAX_BRANCH_DEPTH = 8
    const val MAX_DEPENDENCIES = 16
    const val MAX_PRIORITY = 100

    val ALLOWED_KINDS = setOf("workspace", "trigger", "development_module", "appearance_pack")
    val ALLOWED_STATE_TIERS = setOf("isolated", "vault")
    val ALLOWED_TRIGGER_TYPES = setOf(
        "button_tap", "form_submit", "screen_open", "record_saved",
        "cairn_habit_logged", "cairn_timeblock_completed", "optional_daily_schedule"
    )

    private val pluginIdRegex = Regex("^[a-z0-9][a-z0-9._-]{2,63}$")
    private val keyRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]{0,47}$")
    private val semverRegex = Regex("^\\d+\\.\\d+\\.\\d+$")
    private val comparatorRegex = Regex("^(>=|<=|>|<|==|=|!=)(\\d+)\\.(\\d+)\\.(\\d+)$")

    private val extraCodePatterns = listOf(
        Regex("\\bDexClassLoader\\b"),
        Regex("\\bPathClassLoader\\b"),
        Regex("\\beval\\s*\\("),
        Regex("\\bFunction\\s*\\("),
        Regex("\\.(apk|dex|jar|so|sh|exe)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bimport\\s+(kotlin|java|android)\\."),
        Regex("\\bfun\\s+main\\s*\\(")
    )

    /** JSON keys whose string values are user display text (exempt from the code-pattern scan). */
    private val TEXT_KEYS = setOf(
        "name", "description", "title", "subtitle", "label", "hint", "placeholder",
        "text", "prompt", "answer", "summary", "body", "content", "notes", "options",
        "defaultValue"
    )

    fun hostApiTriple(): Triple<Int, Int, Int> =
        Triple(EXTENSION_API_MAJOR, EXTENSION_API_MINOR, EXTENSION_API_PATCH)

    fun computePackageSha256(pkg: ExtensionPackageV3): String {
        val canonical = PluginWorkspaceV2Json.strict.encodeToString(pkg.copy(packageSha256 = ""))
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(Locale.ROOT, it) }
    }

    /** True when [candidate] satisfies every comparator in [range]; blank range = any; malformed = deny. */
    fun satisfiesSemverRange(candidate: Triple<Int, Int, Int>, range: String): Boolean {
        val tokens = range.trim().split(Regex("[,\\s]+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        return tokens.all { token ->
            val match = comparatorRegex.matchEntire(token) ?: return false
            val target = Triple(
                match.groupValues[2].toIntOrNull() ?: return false,
                match.groupValues[3].toIntOrNull() ?: return false,
                match.groupValues[4].toIntOrNull() ?: return false
            )
            val cmp = when {
                candidate.first != target.first -> candidate.first.compareTo(target.first)
                candidate.second != target.second -> candidate.second.compareTo(target.second)
                else -> candidate.third.compareTo(target.third)
            }
            when (match.groupValues[1]) {
                ">=" -> cmp >= 0
                "<=" -> cmp <= 0
                ">" -> cmp > 0
                "<" -> cmp < 0
                "==", "=" -> cmp == 0
                "!=" -> cmp != 0
                else -> false
            }
        }
    }

    private fun isRangeSyntaxValid(range: String): Boolean {
        val tokens = range.trim().split(Regex("[,\\s]+")).filter { it.isNotBlank() }
        return tokens.all { comparatorRegex.matches(it) }
    }

    fun validate(pkg: ExtensionPackageV3, hostVersionCode: Int = com.selfcarehero.nativeapp.BuildConfig.VERSION_CODE): PluginWorkspaceValidationReport {
        val issues = mutableListOf<PlainLanguageValidationIssue>()
        fun err(location: String, headline: String, fixHint: String) {
            issues += PlainLanguageValidationIssue("error", location, headline, fixHint)
        }

        if (pkg.formatVersion != 3) {
            err("Format", "Unsupported extension format version ${pkg.formatVersion}.",
                "This version of Cairn supports extension format 3. Re-export the extension from Plugin Studio.")
        }
        if (pkg.kind !in ALLOWED_KINDS) {
            err("Kind", "Unknown extension kind '${pkg.kind}'.",
                "Use one of: ${ALLOWED_KINDS.joinToString(", ")}.")
        }
        if (pkg.stateTier !in ALLOWED_STATE_TIERS) {
            err("Storage", "Unknown state tier '${pkg.stateTier}'.",
                "Use 'isolated' (own files) or 'vault' (trigger extensions only).")
        } else if (pkg.stateTier == "vault" && pkg.kind != "trigger") {
            err("Storage", "Vault state tier is reserved for trigger extensions.",
                "Use stateTier 'isolated' for this kind, or change the kind to 'trigger'.")
        }
        if (!pluginIdRegex.matches(pkg.pluginId.trim())) {
            err("Identity", "Extension ID '${pkg.pluginId}' is invalid.",
                "Use 3-64 lowercase letters, numbers, dots, underscores, or hyphens (for example: my.study.workspace).")
        }
        if (pkg.name.trim().length < 2) {
            err("Identity", "Give your extension a clear name.", "Enter a name of at least 2 characters.")
        }
        if (!semverRegex.matches(pkg.version.trim()) || pkg.versionCode < 1) {
            err("Version", "Version must be semantic x.y.z with versionCode >= 1.",
                "Set version like 1.0.0 and increment versionCode on every update.")
        }
        if (pkg.extensionApiRange.isNotBlank() && !isRangeSyntaxValid(pkg.extensionApiRange)) {
            err("Version", "Extension API range '${pkg.extensionApiRange}' is malformed.",
                "Use comparators like '>=3.0.0 <4.0.0'.")
        } else if (!satisfiesSemverRange(hostApiTriple(), pkg.extensionApiRange)) {
            err("Version", "Extension targets API range '${pkg.extensionApiRange}' but this host implements ${EXTENSION_API_VERSION_TRIPLE_FALLBACK}.",
                "Update the extension or Cairn to a compatible API range.")
        }
        if (pkg.minHostVersionCode < 0 || (pkg.minHostVersionCode > 0 && hostVersionCode < pkg.minHostVersionCode)) {
            err("Version", "This extension needs host build ${pkg.minHostVersionCode} or newer (you have $hostVersionCode).",
                "Update Cairn before installing.")
        }
        if (pkg.priority !in -MAX_PRIORITY..MAX_PRIORITY) {
            err("Priority", "Priority ${pkg.priority} is outside -$MAX_PRIORITY..$MAX_PRIORITY.",
                "Keep priority within the allowed range.")
        }

        // Capabilities: must canonicalize and must not be denied by any legacy policy.
        pkg.requestedCapabilities.forEach { raw ->
            val canonical = ExtensionCapabilityRegistry.canonicalIdForLegacy(raw)
            if (canonical == null) {
                err("Capabilities", "Unknown capability '$raw'.",
                    "Request only documented canonical capabilities (ExtensionCapabilityRegistry).")
            } else if (ExtensionCapabilityRegistry.isDenied(raw) || ExtensionCapabilityRegistry.isDenied(canonical)) {
                err("Capabilities", "Capability '$raw' is blocked by Cairn safety policy.",
                    "Remove this capability; denied surfaces (journal, alarms, credentials, network, code) are permanently unavailable.")
            }
        }
        if (pkg.requestedCapabilities.size != pkg.requestedCapabilities.distinct().size) {
            err("Capabilities", "Duplicate capabilities requested.", "List each capability once.")
        }

        // Placements
        pkg.placements.forEach { placement ->
            if (PluginPlacementOption.fromId(placement) == null) {
                err("Placements", "Unknown placement '$placement'.",
                    "Use one of: ${PluginPlacementOption.entries.joinToString(", ") { it.id }}.")
            }
        }
        if (pkg.placements.isEmpty()) {
            err("Placements", "At least one placement is required.", "Add 'dedicated_screen' or another placement.")
        }

        // Dependencies & conflicts
        if (pkg.dependencies.size > MAX_DEPENDENCIES) {
            err("Dependencies", "Too many dependencies (${pkg.dependencies.size} > $MAX_DEPENDENCIES).", "Reduce declared dependencies.")
        }
        val depIds = pkg.dependencies.map { it.id.trim() }
        if (depIds.size != depIds.distinct().size) {
            err("Dependencies", "Duplicate dependency ids.", "List each dependency once.")
        }
        pkg.dependencies.forEach { dep ->
            if (!pluginIdRegex.matches(dep.id.trim())) {
                err("Dependencies", "Dependency id '${dep.id}' is invalid.", "Use the same id format as extension ids.")
            }
            if (dep.id.trim() == pkg.pluginId.trim()) {
                err("Dependencies", "An extension cannot depend on itself.", "Remove the self-dependency.")
            }
            if (dep.versionRange.isNotBlank() && !isRangeSyntaxValid(dep.versionRange)) {
                err("Dependencies", "Dependency range '${dep.versionRange}' for '${dep.id}' is malformed.",
                    "Use comparators like '>=1.0.0 <2.0.0', or leave blank for any version.")
            }
        }
        val conflictIds = pkg.conflictsWith.map { it.trim() }
        if (conflictIds.size != conflictIds.distinct().size) {
            err("Dependencies", "Duplicate conflict ids.", "List each conflict once.")
        }
        conflictIds.forEach { cid ->
            if (!pluginIdRegex.matches(cid)) {
                err("Dependencies", "Conflict id '$cid' is invalid.", "Use the same id format as extension ids.")
            }
            if (cid == pkg.pluginId.trim()) {
                err("Dependencies", "An extension cannot conflict with itself.", "Remove the self-conflict.")
            }
        }
        val selfContradiction = depIds.toSet() intersect conflictIds.toSet()
        if (selfContradiction.isNotEmpty()) {
            err("Dependencies", "Extension both requires and conflicts with: ${selfContradiction.joinToString(", ")}.",
                "Remove the contradictory declarations.")
        }

        // Structural caps + uniqueness
        if (pkg.screens.size > MAX_SCREENS) {
            err("Screens", "Too many screens (${pkg.screens.size} > $MAX_SCREENS).", "Reduce screens or split the extension.")
        }
        val screenIds = pkg.screens.map { it.id.trim() }
        if (screenIds.size != screenIds.distinct().size || screenIds.any { it.isBlank() }) {
            err("Screens", "Screen ids must be non-blank and unique.", "Give every screen a unique id.")
        }
        pkg.screens.forEach { screen ->
            if (screen.blocks.size > MAX_BLOCKS_PER_SCREEN) {
                err("Screens", "Screen '${screen.id}' has too many blocks (${screen.blocks.size} > $MAX_BLOCKS_PER_SCREEN).", "Reduce blocks on this screen.")
            }
            val blockIds = screen.blocks.map { it.id.trim() }
            if (blockIds.size != blockIds.distinct().size || blockIds.any { it.isBlank() }) {
                err("Screens", "Block ids on screen '${screen.id}' must be non-blank and unique.", "Fix block ids.")
            }
            screen.blocks.forEach { block ->
                if (WorkspaceBlockType.fromId(block.type) == null) {
                    err("Screens", "Unknown block type '${block.type}' on screen '${screen.id}'.",
                        "Use a supported host block type.")
                }
            }
        }
        if (pkg.collections.size > MAX_COLLECTIONS) {
            err("Collections", "Too many collections (${pkg.collections.size} > $MAX_COLLECTIONS).", "Reduce collections.")
        }
        val collectionIds = pkg.collections.map { it.id.trim() }
        if (collectionIds.size != collectionIds.distinct().size || collectionIds.any { it.isBlank() }) {
            err("Collections", "Collection ids must be non-blank and unique.", "Fix collection ids.")
        }
        pkg.collections.forEach { collection ->
            collection.fields.forEach { field ->
                if (WorkspaceFieldType.fromId(field.type) == null) {
                    err("Collections", "Unknown field type '${field.type}' in collection '${collection.id}'.",
                        "Use a supported host field type.")
                }
            }
        }
        if (pkg.variables.size != pkg.variables.map { it.key }.distinct().size ||
            pkg.variables.any { !keyRegex.matches(it.key) }
        ) {
            err("Variables", "Variable keys must be unique and match [a-zA-Z][a-zA-Z0-9_]{0,47}.", "Fix variable keys.")
        }
        if (pkg.workflows.size > MAX_WORKFLOWS) {
            err("Workflows", "Too many workflows (${pkg.workflows.size} > $MAX_WORKFLOWS).", "Reduce workflows.")
        }
        pkg.workflows.forEach { workflow ->
            if (workflow.triggerType !in ALLOWED_TRIGGER_TYPES) {
                err("Workflows", "Unknown trigger type '${workflow.triggerType}' in workflow '${workflow.id}'.",
                    "Use a supported in-app trigger type.")
            }
            val (count, depth) = countSteps(workflow.steps)
            if (count > MAX_WORKFLOW_STEPS) {
                err("Workflows", "Workflow '${workflow.id}' has too many steps ($count > $MAX_WORKFLOW_STEPS).", "Split the workflow.")
            }
            if (depth > MAX_BRANCH_DEPTH) {
                err("Workflows", "Workflow '${workflow.id}' nests too deeply ($depth > $MAX_BRANCH_DEPTH).", "Flatten conditional branches.")
            }
        }

        // Size + scoped security scan
        val serialized = runCatching {
            PluginWorkspaceV2Json.strict.encodeToString(pkg.copy(packageSha256 = ""))
        }.getOrElse {
            err("Package", "Extension data could not be serialized cleanly.", "Check for corrupted fields or re-export.")
            return PluginWorkspaceValidationReport(false, issues, "")
        }
        if (serialized.toByteArray(Charsets.UTF_8).size > MAX_PACKAGE_BYTES) {
            err("Package Size", "This extension is larger than the 512 KB safety limit.",
                "Reduce extra text or split very large content into separate collections.")
        }
        val scanText = collectScannableStrings(serialized)
        val allPatterns = ProtectedBoundaryRegistry.forbiddenContentPatterns + extraCodePatterns
        allPatterns.firstOrNull { it.containsMatchIn(scanText) }?.let { matched ->
            err("Security Check", "Blocked unsafe executable, script, or external URL content in a code-like field.",
                "Cairn extensions are purely declarative and offline. Remove scripts, URLs, or code patterns (${matched.pattern}). Display text fields are exempt from this scan.")
        }

        val hash = computePackageSha256(pkg)
        return PluginWorkspaceValidationReport(issues.none { it.severity == "error" }, issues, hash)
    }

    /**
     * Strict import: duplicate-key rejection, strict decode, full validation,
     * and checksum verification when the package carries one.
     */
    fun parseAndValidateImportJson(rawJson: String): Result<Pair<ExtensionPackageV3, PluginWorkspaceValidationReport>> {
        PluginJsonStrictScanner.findDuplicateKey(rawJson)?.let { dup ->
            return Result.failure(IllegalArgumentException("Duplicate JSON key '$dup' in extension package."))
        }
        val parsed = runCatching {
            PluginWorkspaceV2Json.strict.decodeFromString(ExtensionPackageV3.serializer(), rawJson)
        }.getOrElse { err ->
            return Result.failure(IllegalArgumentException("Extension package is not valid format-3 JSON: ${err.message}"))
        }
        val report = validate(parsed)
        if (!report.valid) {
            val first = report.issues.firstOrNull { it.severity == "error" }
            return Result.failure(IllegalArgumentException(first?.headline ?: "Extension failed validation."))
        }
        if (parsed.packageSha256.isNotBlank() && parsed.packageSha256 != report.packageSha256) {
            return Result.failure(IllegalArgumentException("Package checksum does not match its contents. Re-export cleanly before importing."))
        }
        return Result.success(parsed.copy(packageSha256 = report.packageSha256) to report)
    }

    private fun countSteps(steps: List<WorkspaceWorkflowStep>): Pair<Int, Int> {
        var total = 0
        var maxDepth = 0
        fun walk(list: List<WorkspaceWorkflowStep>, depth: Int) {
            if (list.isEmpty()) return
            total += list.size
            if (depth > maxDepth) maxDepth = depth
            list.forEach { step ->
                walk(step.thenSteps, depth + 1)
                walk(step.elseSteps, depth + 1)
            }
        }
        walk(steps, 1)
        return total to maxDepth
    }

    /**
     * Collects string values under non-text keys for the security scan.
     * Falls back to the full serialized text when parsing fails (fail closed).
     */
    private fun collectScannableStrings(serialized: String): String {
        val root = runCatching { PluginWorkspaceV2Json.strict.parseToJsonElement(serialized) }.getOrNull()
            ?: return serialized
        val out = StringBuilder()
        fun walk(element: JsonElement, key: String?) {
            when (element) {
                is JsonObject -> element.forEach { (k, v) -> walk(v, k) }
                is JsonArray -> element.forEach { walk(it, key) }
                is JsonPrimitive -> {
                    if (key == null || key !in TEXT_KEYS) {
                        element.contentOrNull?.let { out.append(it).append('\n') }
                    }
                }
            }
        }
        walk(root, null)
        return out.toString()
    }
}
