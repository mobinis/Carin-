package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.CxextPlatformEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LearnedItem

private fun SanctuaryViewModel.isCxextVaultLocked(): Boolean {
    if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
        showToast("Vault is locked or unreadable — unlock before modifying extensions.")
        return true
    }
    return false
}

fun SanctuaryViewModel.selectCxextExtension(extensionId: String) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        if (!plat.extensions.containsKey(extensionId)) return@updateState s
        s.copy(cxextState = plat.copy(activeExtensionId = extensionId, updatedAtMs = nowMs))
    }
}

fun SanctuaryViewModel.installCxextTemplate(templateId: String, approvedCapabilities: Collection<String> = emptyList()) {
    if (isCxextVaultLocked()) return
    val tpl = CxextPlatformEngine.TEMPLATES.firstOrNull { it.id == templateId } ?: return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        val customId = DateTimeUtils.nextUniqueId(tpl.id, nowMs)
        val inst = CxextPlatformEngine.instantiate(
            tpl.copy(id = customId, provenance = "USER_CREATED"),
            nowMs,
            approvedCapabilities
        )
        s.copy(
            cxextState = plat.copy(
                extensions = plat.extensions + (customId to inst),
                activeExtensionId = customId,
                updatedAtMs = nowMs
            )
        )
    }
    showToast("Created '${tpl.name}' extension")
}

fun SanctuaryViewModel.runCxextRule(extensionId: String, ruleId: String) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    var message: String? = null
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        val ext = plat.extensions[extensionId] ?: return@updateState s
        val outcome = CxextPlatformEngine.evaluateRule(ext, ruleId, nowMs)
        message = when {
            !outcome.ok -> outcome.error
            outcome.emittedEvidence != null -> "Evidence: ${outcome.emittedEvidence}"
            else -> null
        }
        val withExt = s.copy(
            cxextState = plat.copy(
                extensions = plat.extensions + (extensionId to outcome.nextExtension),
                updatedAtMs = nowMs
            )
        )
        val evidence = outcome.emittedEvidence
        if (outcome.ok && !evidence.isNullOrBlank()) {
            val item = LearnedItem(
                id = DateTimeUtils.nextUniqueId("li_cxext", nowMs),
                title = ext.manifest.name,
                pillarId = "learn",
                category = "Practice evidence",
                takeaway = evidence,
                sourceType = "cxext_evidence",
                tags = listOf("cxext", ext.manifest.templateKind),
                nextReviewDate = DateTimeUtils.todayStr(),
                createdAt = nowMs,
                updatedAt = nowMs
            )
            withExt.copy(learnedItems = listOf(item) + withExt.learnedItems.orEmpty())
        } else {
            withExt
        }
    }
    message?.let { showToast(it) }
}

fun SanctuaryViewModel.resetCxextExtension(extensionId: String) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        val ext = plat.extensions[extensionId] ?: return@updateState s
        // Reset clears state/quarantine but never re-grants: existing consent stands.
        val reset = CxextPlatformEngine.instantiate(ext.manifest, nowMs, ext.grantedCapabilities)
        s.copy(
            cxextState = plat.copy(
                extensions = plat.extensions + (extensionId to reset),
                updatedAtMs = nowMs
            )
        )
    }
    showToast("Reset extension state & cleared quarantine")
}

fun SanctuaryViewModel.setCxextCapabilityGrant(extensionId: String, capability: String, granted: Boolean) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        val ext = plat.extensions[extensionId] ?: return@updateState s
        if (capability !in ext.manifest.capabilities || !CxextPlatformEngine.isCapabilityGrantable(capability)) {
            return@updateState s
        }
        val nextGrants = if (granted) {
            (ext.grantedCapabilities + capability).distinct()
        } else {
            ext.grantedCapabilities - capability
        }
        s.copy(
            cxextState = plat.copy(
                extensions = plat.extensions + (extensionId to ext.copy(
                    grantedCapabilities = nextGrants, updatedAtMs = nowMs
                )),
                updatedAtMs = nowMs
            )
        )
    }
}

fun SanctuaryViewModel.setCxextEnabled(extensionId: String, enabled: Boolean) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        val ext = plat.extensions[extensionId] ?: return@updateState s
        s.copy(
            cxextState = plat.copy(
                extensions = plat.extensions + (extensionId to ext.copy(
                    status = if (enabled) "ACTIVE" else "DISABLED",
                    errorCount = if (enabled) 0 else ext.errorCount,
                    updatedAtMs = nowMs
                )),
                updatedAtMs = nowMs
            )
        )
    }
}

fun SanctuaryViewModel.deleteCxextExtension(extensionId: String) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        if (!plat.extensions.containsKey(extensionId)) return@updateState s
        val remaining = plat.extensions - extensionId
        s.copy(
            cxextState = plat.copy(
                extensions = remaining,
                activeExtensionId = if (plat.activeExtensionId == extensionId) {
                    remaining.keys.firstOrNull()
                } else {
                    plat.activeExtensionId
                },
                updatedAtMs = nowMs
            )
        )
    }
    showToast("Extension deleted")
}
