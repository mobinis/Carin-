package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.VaultResourceAiContext
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * EXT-T9: Vault saved-resource AI context is metadata-only, capped, opt-in by
 * scope grant and subject to task contract plus payload prefix validation.
 */
class VaultResourceAiContextTest {

    private fun resourceState(): AppState = AppState(
        bookResources = listOf(
            BookResourceItem(
                id = "book_1",
                title = "Atomic Habits",
                author = "James Clear",
                category = "Habits",
                description = "BOOK_DESCRIPTION_PRIVATE",
                userNotes = "BOOK_USER_NOTE_PRIVATE",
                externalUrl = "https://private.example/book",
                status = "reading"
            )
        ),
        courses = listOf(
            CourseItem(
                id = "course_1",
                title = "Public Speaking 101",
                providerOrInstructor = "Cairn Academy",
                description = "COURSE_DESCRIPTION_PRIVATE",
                notes = "COURSE_NOTES_PRIVATE",
                category = "Communication",
                status = "active",
                externalUrl = "https://private.example/course"
            )
        ),
        videoResources = listOf(
            VideoResourceItem(
                id = "video_1",
                title = "Talk like TED",
                category = "Speaking",
                description = "VIDEO_DESCRIPTION_PRIVATE",
                userNotes = "VIDEO_NOTES_PRIVATE",
                url = "https://private.example/video",
                inStudyQueue = true
            )
        )
    )

    @Test
    fun itemsAreCappedMetadataOnlyAndExcludePrivateNotesAndUrls() {
        val items = VaultResourceAiContext.items(resourceState())
        assertEquals(3, items.size)
        assertTrue(items.all { it.scope == VaultResourceAiContext.SCOPE_ID })
        assertEquals("vaultres:vault_book_book_1", items.first().id)
        val combined = items.joinToString("\n") { it.label + " " + it.text }
        assertTrue(combined.contains("Atomic Habits"))
        assertTrue(combined.contains("Topic: Habits"))
        assertTrue(combined.contains("Status: Reading"))
        assertTrue(combined.contains("Public Speaking 101"))
        assertTrue(combined.contains("Talk like TED"))
        assertFalse(combined.contains("BOOK_DESCRIPTION_PRIVATE"))
        assertFalse(combined.contains("BOOK_USER_NOTE_PRIVATE"))
        assertFalse(combined.contains("COURSE_NOTES_PRIVATE"))
        assertFalse(combined.contains("VIDEO_NOTES_PRIVATE"))
        assertFalse(combined.contains("private.example"))

        val many = AppState(
            bookResources = (1..VaultResourceAiContext.MAX_ITEMS + 3).map { index ->
                BookResourceItem(id = "b$index", title = "Book $index", category = "Cat")
            }
        )
        val capped = VaultResourceAiContext.items(many)
        assertEquals(VaultResourceAiContext.MAX_ITEMS, capped.size)
        assertEquals("vaultres:vault_book_b1", capped.first().id)
        assertFalse(capped.any { it.id == "vaultres:vault_book_b5" })
    }

    @Test
    fun scopeIsOptInAndGatedByGrantTaskAndPayloadValidation() {
        val state = resourceState()
        val item = VaultResourceAiContext.items(state).first()
        val base = AiGatewayEngine.defaultConfig()
        val scopeSpec = AiGatewayEngine.scopeById(VaultResourceAiContext.SCOPE_ID)
        assertTrue(scopeSpec != null && scopeSpec.excludedByDefault && !scopeSpec.alwaysBlocked)
        assertTrue(VaultResourceAiContext.SCOPE_ID in AiGatewayEngine.DEFAULT_EXCLUDED_SCOPES)
        assertTrue(AiGatewayEngine.contextPool(state).any { it.id == item.id })

        val noGrant = AiGatewayEngine.buildScopedPayload(
            state,
            base,
            "ResearchWithSources",
            "Suggest research steps",
            setOf(item.id)
        )
        assertTrue(noGrant.includedIds.isEmpty())
        assertTrue(VaultResourceAiContext.SCOPE_ID in noGrant.excludedCategories)

        val granted = AiGatewayEngine.withScopePermission(
            AiGatewayEngine.withTaskPermission(base, "ResearchWithSources", true),
            VaultResourceAiContext.SCOPE_ID,
            true
        )
        val payload = AiGatewayEngine.buildScopedPayload(
            state,
            granted,
            "ResearchWithSources",
            "Suggest research steps",
            setOf(item.id)
        )
        assertEquals(listOf(item.id), payload.includedIds)
        assertTrue(payload.dataToBeSentPreview.contains("VAULT_RESOURCES"))
        val sendable = granted.copy(enabled = true, credential = "key")
        assertTrue(AiGatewayEngine.canSendPayload(sendable, payload).allowed)

        val revoked = AiGatewayEngine.withScopePermission(sendable, VaultResourceAiContext.SCOPE_ID, false)
        val revokedPayload = AiGatewayEngine.buildScopedPayload(
            state,
            revoked,
            "ResearchWithSources",
            "Suggest research steps",
            setOf(item.id)
        )
        assertTrue(revokedPayload.includedIds.isEmpty())
        assertFalse(AiGatewayEngine.canSendPayload(revoked, payload).allowed)

        // Unselected still excluded even when the scope is granted.
        val unselected = AiGatewayEngine.buildScopedPayload(
            state,
            granted,
            "ResearchWithSources",
            "Suggest research steps",
            emptySet()
        )
        assertTrue(unselected.includedIds.isEmpty())

        // Task contracts that do not allow vault resources never include them.
        val planningOnly = AiGatewayEngine.withScopePermission(
            AiGatewayEngine.withTaskPermission(base, "PlanningBreakdown", true),
            VaultResourceAiContext.SCOPE_ID,
            true
        )
        val planningPayload = AiGatewayEngine.buildScopedPayload(
            state,
            planningOnly,
            "PlanningBreakdown",
            "Plan",
            setOf(item.id)
        )
        assertTrue(planningPayload.includedIds.isEmpty())
    }
}
