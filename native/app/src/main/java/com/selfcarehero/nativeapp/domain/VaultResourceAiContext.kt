package com.selfcarehero.nativeapp.domain

/**
 * EXT-T9: capped AI context projection for saved Vault resources (books,
 * courses, .clx packs, videos, exploration links).
 *
 * Only bibliographic metadata — type, title, topic and status label — enters
 * the pool. User notes, book quotes, descriptions, saved URLs and journal-like
 * free text are never projected. The projection still requires the user to
 * grant the `vault_resources` scope and explicitly select each item, and the
 * task contract must allow the scope.
 */
object VaultResourceAiContext {
    const val SCOPE_ID = "vault_resources"
    const val CAPABILITY_ID = "cairn.read.vault_resources"
    const val MAX_ITEMS = 4
    private const val MAX_ITEM_CHARS = 260

    fun items(state: AppState): List<AiGatewayContextItem> =
        VaultWorkspaceEngine.savedResources(state)
            .asSequence()
            .filter { it.title.isNotBlank() }
            .take(MAX_ITEMS)
            .map { resource ->
                val body = listOf(
                    "Type: ${resource.type.id}",
                    "Title: ${resource.title.take(120)}",
                    "Topic: ${resource.topic.take(60)}",
                    "Status: ${resource.statusLabel.take(40)}"
                ).joinToString(" | ")
                AiGatewayContextItem(
                    id = "vaultres:${resource.id}",
                    scope = SCOPE_ID,
                    label = "Vault resource (${resource.type.label}): ${resource.title.take(60)}",
                    text = SensitiveDataSanitizer.redactSensitiveText(body).take(MAX_ITEM_CHARS)
                )
            }
            .toList()
}
