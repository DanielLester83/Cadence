package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

enum class StudioThemeMode(val displayName: String) {
    STUDIO_DARK("Studio Dark"),
    OLED_TELEPROMPTER("Pure Black (OLED)"),
    DAYLIGHT_PAPER("Bright Paper")
}

@Composable
fun CadenceTheme(
    themeMode: StudioThemeMode = StudioThemeMode.STUDIO_DARK,
    customColors: CustomColorOverrides = CustomColorOverrides(),
    content: @Composable () -> Unit
) {
    val resolvedPalette = remember(themeMode, customColors) {
        resolveCadencePalette(themeMode, customColors)
    }
    val colorScheme = remember(resolvedPalette) {
        buildMaterialColorScheme(resolvedPalette)
    }

    CompositionLocalProvider(LocalCadenceColors provides resolvedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CadenceTypography,
            content = content
        )
    }
}
