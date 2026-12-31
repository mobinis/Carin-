package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable

/**
 * EXT-T4 (campaign amendment): Extension Format v3 — the canonical universal
 * extension package. Evolved from the V2 Workspace model (screens,
 * collections, variables, workflows reused verbatim) plus the platform
 * fields V2 lacked: kind, state tier, dependency/conflict declarations,
 * priority, and a validated formatVersion. See
 * `sessions/H/H_UNIVERSAL_EXTENSION_PLATFORM_SPEC.md` §3.
 */
@Serializable
data class ExtensionDependency(
    val id: String,
    /** Comparator range over semver `x.y.z`, e.g. `>=1.0.0 <2.0.0`. Blank means any version. */
    val versionRange: String = ""
)

@Serializable
data class ExtensionPackageV3(
    val formatVersion: Int = 3,
    /** workspace | trigger | development_module | appearance_pack (PDM profile lands in PDM-T1). */
    /** Off by default; set to true to opt-in to global search and AI context projection. */
    val searchIndexed: Boolean = false,
    /** Off by default; set to true to opt-in to AI gateway assistance (development module parity). */
    val aiAccess: Boolean = false,
    val kind: String = "workspace",
    val pluginId: String,
    val name: String,
    val description: String = "",
    val author: String = "Local User",
    val version: String = "1.0.0",
    val versionCode: Int = 1,
    /** Extension-API semver range this package targets, e.g. `>=3.0.0 <4.0.0`. */
    val extensionApiRange: String = ">=3.0.0 <4.0.0",
    /** Minimum host versionCode (BuildConfig.VERSION_CODE at runtime). 0 = any. */
    val minHostVersionCode: Int = 0,
    val placements: List<String> = listOf(PluginPlacementOption.DEDICATED_SCREEN.id),
    /** Canonical capability ids preferred; legacy ids accepted via ExtensionCapabilityRegistry mapping. */
    val requestedCapabilities: List<String> = listOf("cairn.storage"),
    val dependencies: List<ExtensionDependency> = emptyList(),
    val conflictsWith: List<String> = emptyList(),
    /** Slot-contention tie-breaker (higher wins); budget clipping remains the fallback. */
    val priority: Int = 0,
    /** isolated (namespaced files) | vault (in-vault state; trigger kind only). */
    val stateTier: String = "isolated",
    val screens: List<WorkspaceScreenDef> = emptyList(),
    val collections: List<WorkspaceCollectionSchema> = emptyList(),
    val variables: List<WorkspaceVariableDef> = emptyList(),
    val workflows: List<WorkspaceWorkflowDef> = emptyList(),
    /** I-spec §2: declared `developmentModule` block for kind == "development_module". */
    val developmentModule: DevelopmentModuleSpec? = null,
    val packageSha256: String = ""
)

/** Host extension-API version implemented by this build (semver major.minor.patch). */
const val EXTENSION_API_MAJOR = 3
const val EXTENSION_API_MINOR = 0
const val EXTENSION_API_PATCH = 0
const val EXTENSION_API_VERSION_TRIPLE_FALLBACK = "3.0.0"
