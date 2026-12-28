package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.domain.KnowledgeGraphIntegrityEngine

fun SanctuaryViewModel.rejectVaultSuggestedEdge(edgeKey: String) {
    val clean = edgeKey.trim()
    if (clean.isEmpty()) return
    updateState(toast = "Suggestion dismissed") { s ->
        s.copy(userSettings = KnowledgeGraphIntegrityEngine.rejectEdge(s.userSettings, clean))
    }
}

fun SanctuaryViewModel.approveVaultSuggestedEdge(edgeKey: String) {
    val clean = edgeKey.trim()
    if (clean.isEmpty()) return
    updateState(toast = "Connection confirmed") { s ->
        s.copy(userSettings = KnowledgeGraphIntegrityEngine.approveSuggestedEdge(s.userSettings, clean))
    }
}

fun SanctuaryViewModel.restoreVaultRejectedEdge(edgeKey: String) {
    val clean = edgeKey.trim()
    if (clean.isEmpty()) return
    updateState(toast = "Restored dismissed suggestion") { s ->
        s.copy(userSettings = KnowledgeGraphIntegrityEngine.restoreRejectedEdge(s.userSettings, clean))
    }
}
