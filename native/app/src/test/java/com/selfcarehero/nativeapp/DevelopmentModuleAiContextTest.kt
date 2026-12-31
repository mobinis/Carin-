package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AiDevelopmentModuleSource
import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DevelopmentModuleAiContext
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleFactory
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleProgress
import com.selfcarehero.nativeapp.plugins.ExtensionPlatformV3Store
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.file.Files

/**
 * PDM-T4/EXT-T9: AI context for development modules is opt-in at three
 * independent gates (manifest aiAccess, explicit capability grant, user scope
 * grant), capped, and never carries private module notes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DevelopmentModuleAiContextTest {

    private fun showcaseSpec() = DevelopmentModuleFactory.createPackage(
        "Public Speaking Studio",
        DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
    ).developmentModule!!

    private fun validSource(id: String) = AiDevelopmentModuleSource(
        pluginId = "devmod_$id",
        name = "Module $id",
        lessonTitles = listOf("Lesson one"),
        aiAccess = true,
        grantedToAi = true
    )

    @Test
    fun sourceProjectionExcludesPrivateNotesAndCountsDeclaredProgress() {
        val spec = showcaseSpec()
        val vars = buildMap {
            put(DevelopmentModuleProgress.KEY_LESSON_DONE_PREFIX + spec.lessons.first().id, "1")
            put(DevelopmentModuleProgress.KEY_REFLECTION_PREFIX + spec.exercises.first().id, "SECRET_PRIVATE_NOTE")
            put(DevelopmentModuleProgress.KEY_ASSESSMENT_HISTORY, "PRIVATE_ASSESSMENT_HISTORY")
        }
        val source = DevelopmentModuleAiContext.sourceFrom(
            pluginId = "devmod_public_speaking_studio",
            spec = spec,
            variables = vars,
            hidden = false,
            archived = false,
            grantedToAi = true
        )
        assertEquals(1, source.lessonsDone)
        assertEquals(spec.lessons.size, source.lessonTitles.size)
        assertEquals(spec.skills.map { it.name }, source.skillNames)
        val item = DevelopmentModuleAiContext.items(listOf(source)).single()
        assertEquals("devmod:devmod_public_speaking_studio", item.id)
        assertEquals(DevelopmentModuleAiContext.SCOPE_ID, item.scope)
        assertTrue(item.label.contains("1/${spec.lessons.size}"))
        assertTrue(item.text.contains("Module: ${spec.name}"))
        assertFalse(item.text.contains("SECRET_PRIVATE_NOTE"))
        assertFalse(item.text.contains("PRIVATE_ASSESSMENT_HISTORY"))
        assertFalse(item.label.contains("SECRET_PRIVATE_NOTE"))
    }

    @Test
    fun itemsRequireManifestOptInScopeGrantAndVisibility() {
        assertTrue(
            DevelopmentModuleAiContext.items(
                listOf(validSource("x").copy(aiAccess = false))
            ).isEmpty()
        )
        assertTrue(
            DevelopmentModuleAiContext.items(
                listOf(validSource("x").copy(grantedToAi = false))
            ).isEmpty()
        )
        assertTrue(
            DevelopmentModuleAiContext.items(
                listOf(validSource("x").copy(hidden = true))
            ).isEmpty()
        )
        assertTrue(
            DevelopmentModuleAiContext.items(
                listOf(validSource("x").copy(archived = true))
            ).isEmpty()
        )
        val many = (1..DevelopmentModuleAiContext.MAX_ITEMS + 2).map { validSource(it.toString()) }
        val items = DevelopmentModuleAiContext.items(many)
        assertEquals(DevelopmentModuleAiContext.MAX_ITEMS, items.size)
        assertEquals("devmod:devmod_1", items.first().id)
    }

    @Test
    fun scopeIsOptInAndGatedByTaskGrantAndPayloadChecks() {
        val spec = showcaseSpec().copy(aiAccess = true)
        val source = DevelopmentModuleAiContext.sourceFrom(
            pluginId = "devmod_public_speaking_studio",
            spec = spec,
            variables = emptyMap(),
            hidden = false,
            archived = false,
            grantedToAi = true
        )
        val item = DevelopmentModuleAiContext.items(listOf(source)).single()
        val base = AiGatewayEngine.defaultConfig()
        assertFalse(base.grantedScopes.contains(DevelopmentModuleAiContext.SCOPE_ID))
        val scopeSpec = AiGatewayEngine.scopeById(DevelopmentModuleAiContext.SCOPE_ID)
        assertTrue(scopeSpec != null && scopeSpec.excludedByDefault && !scopeSpec.alwaysBlocked)
        assertTrue(DevelopmentModuleAiContext.SCOPE_ID in AiGatewayEngine.DEFAULT_EXCLUDED_SCOPES)
        assertTrue(
            AiGatewayEngine.contextPool(AppState(), listOf(source)).any { it.id == item.id }
        )
        val noGrant = AiGatewayEngine.buildScopedPayload(
            AppState(),
            base,
            "TutorExplanation",
            "Explain",
            setOf(item.id),
            listOf(source)
        )
        assertTrue(noGrant.includedIds.isEmpty())
        assertTrue(DevelopmentModuleAiContext.SCOPE_ID in noGrant.excludedCategories)

        val granted = AiGatewayEngine.withScopePermission(
            AiGatewayEngine.withTaskPermission(base, "TutorExplanation", true),
            DevelopmentModuleAiContext.SCOPE_ID,
            true
        )
        val payload = AiGatewayEngine.buildScopedPayload(
            AppState(),
            granted,
            "TutorExplanation",
            "Explain",
            setOf(item.id),
            listOf(source)
        )
        assertEquals(listOf(item.id), payload.includedIds)
        assertTrue(payload.dataToBeSentPreview.contains("DEVELOPMENT_MODULES"))
        assertTrue(
            AiGatewayEngine.canSendPayload(
                granted.copy(enabled = true, credential = "key"),
                payload
            ).allowed
        )

        val revoked = AiGatewayEngine.withScopePermission(granted, DevelopmentModuleAiContext.SCOPE_ID, false)
        val revokedPayload = AiGatewayEngine.buildScopedPayload(
            AppState(),
            revoked,
            "TutorExplanation",
            "Explain",
            setOf(item.id),
            listOf(source)
        )
        assertTrue(revokedPayload.includedIds.isEmpty())
        assertFalse(
            AiGatewayEngine.canSendPayload(
                revoked.copy(enabled = true, credential = "key"),
                payload
            ).allowed
        )

        // A task contract that does not allow the scope never includes the item.
        val planningOnly = AiGatewayEngine.withScopePermission(
            AiGatewayEngine.withTaskPermission(base, "PlanningBreakdown", true),
            DevelopmentModuleAiContext.SCOPE_ID,
            true
        )
        val planningPayload = AiGatewayEngine.buildScopedPayload(
            AppState(),
            planningOnly,
            "PlanningBreakdown",
            "Plan",
            setOf(item.id),
            listOf(source)
        )
        assertTrue(planningPayload.includedIds.isEmpty())
    }

    @Test
    fun loadSourcesRequiresExplicitScopedGrant() = runBlocking {
        val dir = Files.createTempDirectory("cairn_devmod_ai_").toFile()
        val store = ExtensionPlatformV3Store(dir)
        fun optedInPackage(name: String) = DevelopmentModuleFactory.createPackage(
            name,
            DevelopmentModuleFactory.TEMPLATE_PUBLIC_SPEAKING
        ).let { pkg ->
            pkg.copy(
                requestedCapabilities = (pkg.requestedCapabilities + DevelopmentModuleAiContext.CAPABILITY_ID).distinct(),
                developmentModule = pkg.developmentModule!!.copy(aiAccess = true)
            )
        }
        val grantedPkg = optedInPackage("Granted Module")
        assertTrue(
            store.stageAndActivate(grantedPkg, grantedPkg.requestedCapabilities).isSuccess
        )
        val ungrantedPkg = optedInPackage("Ungranted Module")
        assertTrue(
            store.stageAndActivate(ungrantedPkg, listOf("cairn.storage", "cairn.evidence.emit")).isSuccess
        )
        val sources = DevelopmentModuleAiContext.loadSources(store)
        assertEquals(2, sources.size)
        val granted = sources.first { it.name == "Granted Module" }
        val ungranted = sources.first { it.name == "Ungranted Module" }
        assertTrue(granted.grantedToAi && granted.aiAccess)
        assertFalse(ungranted.grantedToAi)
        assertEquals(listOf("devmod:${granted.pluginId}"), DevelopmentModuleAiContext.items(sources).map { it.id })
    }
}
