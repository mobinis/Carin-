package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.domain.HomeLayoutEngine
import com.selfcarehero.nativeapp.domain.HomeLayoutPrefs

private fun SanctuaryViewModel.updateHomeLayoutPrefs(
    toast: String? = null,
    transform: (HomeLayoutPrefs) -> HomeLayoutPrefs
) {
    updateState(toast = toast) { s ->
        val current = HomeLayoutEngine.readPrefs(s)
        val next = transform(current)
        if (next == current) {
            s
        } else {
            s.copy(userSettings = HomeLayoutEngine.writePrefsIntoSettings(s.userSettings, next))
        }
    }
}

fun SanctuaryViewModel.toggleHomeSectionPin(sectionId: String) {
    val label = HomeLayoutEngine.definitionFor(sectionId)?.title ?: "Section"
    updateHomeLayoutPrefs(toast = "Updated pin: $label") { prefs ->
        HomeLayoutEngine.togglePin(prefs, sectionId)
    }
}

/**
 * Presentation-only visibility toggle on Home. Never deletes underlying canonical records.
 */
fun SanctuaryViewModel.toggleHomeSectionHidden(sectionId: String) {
    val def = HomeLayoutEngine.definitionFor(sectionId) ?: return
    if (!def.hideable) return
    updateHomeLayoutPrefs(toast = "Updated Home visibility: ${def.title}") { prefs ->
        HomeLayoutEngine.toggleHide(prefs, sectionId)
    }
}

fun SanctuaryViewModel.moveHomeSection(sectionId: String, direction: Int) {
    updateHomeLayoutPrefs { prefs ->
        HomeLayoutEngine.moveSection(prefs, sectionId, direction)
    }
}

fun SanctuaryViewModel.toggleHomeSectionSize(sectionId: String) {
    updateHomeLayoutPrefs { prefs ->
        HomeLayoutEngine.toggleCardSize(prefs, sectionId)
    }
}

fun SanctuaryViewModel.togglePauseHomeAutoArrange() {
    updateHomeLayoutPrefs(toast = "Updated Home auto-arrange setting") { prefs ->
        HomeLayoutEngine.togglePauseAutoArrange(prefs)
    }
}

fun SanctuaryViewModel.restoreRecommendedHomeLayout() {
    updateHomeLayoutPrefs(toast = "Restored recommended Home layout") {
        HomeLayoutEngine.restoreRecommendedLayout()
    }
}
