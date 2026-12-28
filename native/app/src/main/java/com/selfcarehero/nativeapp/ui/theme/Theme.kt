package com.selfcarehero.nativeapp.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.plugins.PluginFontPack
import com.selfcarehero.nativeapp.plugins.PluginThemePack

@Composable
fun SelfCareHeroNativeTheme(
    isDarkMode: Boolean = isSystemInDarkTheme(),
    themeSettings: ThemePersonalizationSettings? = null,
    presetOverride: String? = null,
    tier4ThemePack: PluginThemePack? = null,
    tier4FontPack: PluginFontPack? = null,
    tier4FontScale: Float? = null,
    tier4ReducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val style = buildStyleConfig(
        settings = themeSettings,
        presetOverride = presetOverride,
        isDark = isDarkMode,
        tier4ThemePack = tier4ThemePack,
        tier4FontPack = tier4FontPack,
        tier4FontScale = tier4FontScale,
        tier4ReducedMotion = tier4ReducedMotion
    )
    val colorScheme = buildColorSchemeForPreset(style, isDarkMode)
    val typography = buildTypographyForPreset(style.fontFamilyPreset, style.fontScaleFactor)
    val shapes = buildShapesForPreset(style.borderRadiusFactor)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDarkMode
                    isAppearanceLightNavigationBars = !isDarkMode
                }
            }
        }
    }

    ProvideSanctuaryStyle(style) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
