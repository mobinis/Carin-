package com.selfcarehero.nativeapp.plugins

/**
 * EXT-T13 (campaign amendment): build-time native extension registry.
 *
 * Host-internal modules register capabilities through the SAME broker as
 * declarative extensions (ExtensionCapabilityRegistry), so native extensions
 * appear in the Hub as "Built-in" with an identical permission surface. No
 * runtime code loading: the registry is compile-time data, and descriptors are
 * registered at process start via [register]. A native extension is lazily
 * initialized on first capability call.
 *
 * Spec: sessions/H §1.3B; sessions/I §6 (CrossSpace DEV_MODULE resolver).
 */
data class NativeExtensionDescriptor(
    val id: String,
    val displayName: String,
    /** Canonical capability ids this native extension provides/exercises. */
    val capabilities: List<String> = emptyList(),
    /** Lazy initializer; invoked at most once, on first capability use. */
    val initializer: () -> Unit = {},
    /** True when the descriptor has been initialized. */
    var initialized: Boolean = false
) {
    fun ensureInitialized() {
        if (!initialized) {
            runCatching { initializer() }
            initialized = true
        }
    }
}

object NativeExtensionRegistry {

    private val descriptors = linkedMapOf<String, NativeExtensionDescriptor>()

    /** Register a native extension descriptor (idempotent by id). */
    fun register(descriptor: NativeExtensionDescriptor) {
        if (descriptor.id.isBlank()) return
        descriptors[descriptor.id] = descriptor
    }

    /** All registered native extensions, in registration order. */
    fun all(): List<NativeExtensionDescriptor> = descriptors.values.toList()

    /** Lookup by id. */
    fun find(id: String): NativeExtensionDescriptor? = descriptors[id.trim()]

    /** Capability list for [id], or empty when unknown. */
    fun capabilitiesFor(id: String): List<String> = find(id)?.capabilities ?: emptyList()

    /** True when [id] is registered. */
    fun isRegistered(id: String): Boolean = descriptors.containsKey(id.trim())

    /** Number of registered native extensions. */
    fun size(): Int = descriptors.size

    /** Clears the registry (test-only convenience). */
    fun clearForTests() { descriptors.clear() }

    /**
     * Conformance check: every capability advertised by [descriptor] must be
     * a recognized canonical capability (ExtensionCapabilityRegistry), so
     * native extensions face the same broker gate as declarative ones.
     */
    fun conformsToBroker(descriptor: NativeExtensionDescriptor): Boolean =
        descriptor.capabilities.all { ExtensionCapabilityRegistry.isCanonicalAllowed(it) }

    /**
     * Proof-of-concept built-in: one host capability converted to the native
     * extension registry shape. Behavior is identical to the direct call path;
     * the descriptor only exposes the capability through the broker.
     */
    val BUILTIN_LEARNING_TRACKER: NativeExtensionDescriptor = NativeExtensionDescriptor(
        id = "native.learning_tracker",
        displayName = "Built-in Learning Tracker",
        capabilities = listOf("cairn.read.learning", "cairn.write.learning"),
        initializer = { /* no-op: direct call path retained */ }
    )
}

/** Registers the proof-of-concept built-in at process start. */
fun registerBuiltinNativeExtensions() {
    if (!NativeExtensionRegistry.isRegistered(NativeExtensionRegistry.BUILTIN_LEARNING_TRACKER.id)) {
        NativeExtensionRegistry.register(NativeExtensionRegistry.BUILTIN_LEARNING_TRACKER)
    }
}
