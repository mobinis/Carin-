package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.NativeExtensionDescriptor
import com.selfcarehero.nativeapp.plugins.NativeExtensionRegistry
import com.selfcarehero.nativeapp.plugins.registerBuiltinNativeExtensions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeExtensionRegistryTest {

    @Test
    fun registerAndFind() {
        NativeExtensionRegistry.clearForTests()
        val d = NativeExtensionDescriptor(id = "native.test", displayName = "Test", capabilities = listOf("cairn.storage"))
        NativeExtensionRegistry.register(d)
        assertTrue(NativeExtensionRegistry.isRegistered("native.test"))
        assertEquals("Test", NativeExtensionRegistry.find("native.test")?.displayName)
        assertEquals(1, NativeExtensionRegistry.size())
    }

    @Test
    fun conformsToBrokerForCanonicalCapabilities() {
        NativeExtensionRegistry.clearForTests()
        val good = NativeExtensionDescriptor(id = "native.good", displayName = "Good", capabilities = listOf("cairn.storage", "cairn.read.learning"))
        assertTrue(NativeExtensionRegistry.conformsToBroker(good))
        val bad = NativeExtensionDescriptor(id = "native.bad", displayName = "Bad", capabilities = listOf("not.a.capability"))
        assertFalse(NativeExtensionRegistry.conformsToBroker(bad))
    }

    @Test
    fun builtinLearningTrackerRegistered() {
        NativeExtensionRegistry.clearForTests()
        registerBuiltinNativeExtensions()
        assertTrue(NativeExtensionRegistry.isRegistered("native.learning_tracker"))
        assertTrue(NativeExtensionRegistry.capabilitiesFor("native.learning_tracker").contains("cairn.read.learning"))
    }

    @Test
    fun ensureInitializedRunsOnce() {
        NativeExtensionRegistry.clearForTests()
        var calls = 0
        val d = NativeExtensionDescriptor(id = "native.init", displayName = "Init", initializer = { calls++ })
        NativeExtensionRegistry.register(d)
        d.ensureInitialized()
        d.ensureInitialized()
        assertEquals(1, calls)
    }
}
