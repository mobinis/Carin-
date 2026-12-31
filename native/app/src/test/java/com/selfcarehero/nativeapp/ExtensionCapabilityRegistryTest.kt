package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.CxextPlatformEngine
import com.selfcarehero.nativeapp.plugins.ExtensionCapabilityRegistry
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginCapabilityBroker
import com.selfcarehero.nativeapp.plugins.PluginManifest
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.PluginWorkspacePermissionBroker
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * EXT-T3 (campaign amendment): one canonical capability vocabulary with
 * complete mappings from the V1, V2 and Cxext legacy vocabularies, and
 * broker grant-equivalence (additive; legacy exact-id grants unchanged).
 */
class ExtensionCapabilityRegistryTest {

    @Test
    fun everyV1CapabilityMapsToCanonical() {
        PluginCapability.entries.forEach { cap ->
            val canonical = ExtensionCapabilityRegistry.canonicalIdForLegacy(cap.id)
            assertNotNull("V1 capability ${cap.id} must map", canonical)
            assertTrue("$canonical must be canonical-allowed", ExtensionCapabilityRegistry.isCanonicalAllowed(canonical!!))
        }
    }

    @Test
    fun everyV2CapabilityMapsToCanonical() {
        PluginWorkspaceCapability.entries.forEach { cap ->
            val canonical = ExtensionCapabilityRegistry.canonicalIdForLegacy(cap.id)
            assertNotNull("V2 capability ${cap.id} must map", canonical)
        }
        // plugin.storage is the one V2 id whose canonical spelling differs.
        assertEquals("cairn.storage", ExtensionCapabilityRegistry.canonicalIdForLegacy("plugin.storage"))
        assertEquals("cairn.read.goals", ExtensionCapabilityRegistry.canonicalIdForLegacy("cairn.read.goals"))
        assertEquals("cairn.write.tasks_timeblocks",
            ExtensionCapabilityRegistry.canonicalIdForLegacy("cairn.write.tasks_timeblocks"))
    }

    @Test
    fun everyCxextGrantableMapsToCanonical() {
        CxextPlatformEngine.GRANTABLE_CAPABILITIES.forEach { id ->
            assertNotNull("Cxext capability $id must map", ExtensionCapabilityRegistry.canonicalIdForLegacy(id))
        }
        assertEquals("cairn.storage", ExtensionCapabilityRegistry.canonicalIdForLegacy("storage.extension_kv"))
        assertEquals("cairn.evidence.emit", ExtensionCapabilityRegistry.canonicalIdForLegacy("learn.emit_practice_evidence"))
        assertEquals(
            "cairn.read.vault_tagged:recipes",
            ExtensionCapabilityRegistry.canonicalIdForLegacy("vault.read_tagged:recipes")
        )
        assertEquals(
            "cairn.read.vault_tagged:recipes",
            ExtensionCapabilityRegistry.canonicalIdForLegacy("cairn.read.vault_tagged:recipes")
        )
        // Invalid tag shapes do not map.
        assertEquals(null, ExtensionCapabilityRegistry.canonicalIdForLegacy("vault.read_tagged:Bad Tag!"))
        assertEquals(null, ExtensionCapabilityRegistry.canonicalIdForLegacy("vault.read_tagged:"))
    }

    @Test
    fun unknownAndDeniedIdsNeverCanonicalize() {
        assertEquals(null, ExtensionCapabilityRegistry.canonicalIdForLegacy(""))
        assertEquals(null, ExtensionCapabilityRegistry.canonicalIdForLegacy("host.alarm.set"))
        assertEquals(null, ExtensionCapabilityRegistry.canonicalIdForLegacy("cairn.read.journal"))
        assertEquals(null, ExtensionCapabilityRegistry.canonicalIdForLegacy("totally.made.up"))
        assertTrue(ExtensionCapabilityRegistry.isDenied("host.alarm.set"))
        assertTrue(ExtensionCapabilityRegistry.isDenied("journal.read"))
        assertTrue(ExtensionCapabilityRegistry.isDenied("cairn.read.journal"))
        assertTrue(ExtensionCapabilityRegistry.isDenied("room.raw_sql"))
        assertTrue(ExtensionCapabilityRegistry.isDenied("secrets.keystore"))
        assertTrue(ExtensionCapabilityRegistry.isDenied(""))
        assertFalse(ExtensionCapabilityRegistry.isDenied("cairn.storage"))
        assertFalse(ExtensionCapabilityRegistry.isDenied("plugin.storage"))
        assertFalse(ExtensionCapabilityRegistry.isDenied("cairn.read.goals"))
        // PDM-T4/EXT-T9 scoped reads are canonical and still deny-by-default without a grant.
        assertEquals(
            "cairn.read.development_modules",
            ExtensionCapabilityRegistry.canonicalIdForLegacy("cairn.read.development_modules")
        )
        assertEquals(
            "cairn.read.vault_resources",
            ExtensionCapabilityRegistry.canonicalIdForLegacy("cairn.read.vault_resources")
        )
        assertFalse(ExtensionCapabilityRegistry.grantsCover(emptySet(), "cairn.read.development_modules"))
        assertFalse(ExtensionCapabilityRegistry.grantsCover(setOf("cairn.read.learning"), "cairn.read.development_modules"))
        assertTrue(
            ExtensionCapabilityRegistry.grantsCover(
                setOf("cairn.read.development_modules"),
                "cairn.read.development_modules"
            )
        )
    }

    @Test
    fun legacyAliasesResolveBackToCanonical() {
        assertTrue(ExtensionCapabilityRegistry.legacyIdsForCanonical("cairn.storage")
            .containsAll(setOf("plugin.storage", "storage.extension_kv")))
        assertTrue(ExtensionCapabilityRegistry.legacyIdsForCanonical("cairn.slot.contribute")
            .containsAll(setOf("plugin.slot.contribute", "today.card_slot")))
        assertTrue(ExtensionCapabilityRegistry.legacyIdsForCanonical("cairn.read.goals")
            .contains("cairn.read.goals"))
        assertTrue(ExtensionCapabilityRegistry.legacyIdsForCanonical("cairn.unknown").isEmpty())
    }

    @Test
    fun grantsCoverAcrossVocabularies() {
        assertTrue(ExtensionCapabilityRegistry.grantsCover(setOf("plugin.storage"), "cairn.storage"))
        assertTrue(ExtensionCapabilityRegistry.grantsCover(setOf("cairn.storage"), "plugin.storage"))
        assertTrue(ExtensionCapabilityRegistry.grantsCover(setOf("storage.extension_kv"), "cairn.storage"))
        assertTrue(ExtensionCapabilityRegistry.grantsCover(setOf("cairn.read.goals"), "cairn.read.goals"))
        assertFalse(ExtensionCapabilityRegistry.grantsCover(setOf("cairn.read.goals"), "cairn.write.goals"))
        assertFalse(ExtensionCapabilityRegistry.grantsCover(setOf("cairn.read.journal"), "cairn.read.journal"))
        assertFalse(ExtensionCapabilityRegistry.grantsCover(emptySet(), "cairn.storage"))
    }

    @Test
    fun v1BrokerAcceptsCanonicalEquivalentGrant() {
        val manifest = PluginManifest(
            pluginId = "org.cairn.cap-test",
            displayName = "Capability Test",
            requestedCapabilities = listOf("plugin.storage")
        )
        val allowed = PluginCapabilityBroker.authorize(manifest, setOf("cairn.storage"), "plugin.storage")
        assertTrue("canonical grant must cover legacy requirement: ${allowed.reason}", allowed.allowed)

        val denied = PluginCapabilityBroker.authorize(manifest, setOf("cairn.read.goals"), "plugin.storage")
        assertFalse(denied.allowed)

        val exact = PluginCapabilityBroker.authorize(manifest, setOf("plugin.storage"), "plugin.storage")
        assertTrue(exact.allowed)
    }

    @Test
    fun v2BrokerAcceptsCanonicalEquivalentGrantAndStillDeniesJournal() {
        val pkg = PluginWorkspaceV2Package(
            pluginId = "org.cairn.cap-test-v2",
            name = "Capability Test V2",
            requestedCapabilities = listOf("plugin.storage")
        )
        assertTrue(PluginWorkspacePermissionBroker.isAuthorized(pkg, setOf("cairn.storage"), "plugin.storage"))
        assertTrue(PluginWorkspacePermissionBroker.isAuthorized(setOf("cairn.storage"), "plugin.storage").first)
        assertFalse(PluginWorkspacePermissionBroker.isAuthorized(pkg, setOf("cairn.storage"), "cairn.read.journal"))
        assertFalse(PluginWorkspacePermissionBroker.isAuthorized(setOf("cairn.read.journal"), "cairn.read.journal").first)
        assertFalse(PluginWorkspacePermissionBroker.isHardDenied("cairn.storage"))
        assertTrue(PluginWorkspacePermissionBroker.isHardDenied("cairn.read.journal"))
    }
}
