package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

enum class ColorGroup(val title: String) {
    SURFACES("Screen & Text"),
    ACCENTS("Highlights & Coaching"),
    REDUNDANCY("Repeated Word Glow Levels")
}

enum class AppColorRole(
    val label: String,
    val subtitle: String,
    val group: ColorGroup
) {
    BACKGROUND("Screen Background", "Main canvas behind cards", ColorGroup.SURFACES),
    SURFACE("Card Background", "Cards, teleprompter, and panels", ColorGroup.SURFACES),
    TEXT("Main Text", "Primary readable words and labels", ColorGroup.SURFACES),
    PRIMARY_ACCENT("Main Accent", "Buttons, headings, and active script line", ColorGroup.ACCENTS),
    WARNING_ACCENT("Warning & Pause", "Long sentences, pauses, and active icons", ColorGroup.ACCENTS),
    TONE_ACCENT("Filler & Tone", "Filler words and unclear phrasing", ColorGroup.ACCENTS),
    LIVE_ACCENT("Mic Ready & Pace", "Active mic status and target speed", ColorGroup.ACCENTS),
    ALERT_ACCENT("Recording & Harsh Tone", "Stop button, harsh words, and errors", ColorGroup.ACCENTS),
    REPEAT_LEVEL_1("Level 1 · Low", "1–2 repetitions baseline", ColorGroup.REDUNDANCY),
    REPEAT_LEVEL_2("Level 2 · Mild", "Early warning repeat tint", ColorGroup.REDUNDANCY),
    REPEAT_LEVEL_3("Level 3 · High", "Noticeable overuse glow", ColorGroup.REDUNDANCY),
    REPEAT_LEVEL_4("Level 4 · Very High", "Strong overuse warning", ColorGroup.REDUNDANCY),
    REPEAT_LEVEL_5("Level 5 · Max", "Peak overuse alert glow", ColorGroup.REDUNDANCY)
}

data class CustomColorOverrides(
    val backgroundArgb: Int? = null,
    val surfaceArgb: Int? = null,
    val textArgb: Int? = null,
    val primaryAccentArgb: Int? = null,
    val warningAccentArgb: Int? = null,
    val toneAccentArgb: Int? = null,
    val liveAccentArgb: Int? = null,
    val alertAccentArgb: Int? = null,
    val repeatLevel1Argb: Int? = null,
    val repeatLevel2Argb: Int? = null,
    val repeatLevel3Argb: Int? = null,
    val repeatLevel4Argb: Int? = null,
    val repeatLevel5Argb: Int? = null
) {
    fun getOverride(role: AppColorRole): Int? = when (role) {
        AppColorRole.BACKGROUND -> backgroundArgb
        AppColorRole.SURFACE -> surfaceArgb
        AppColorRole.TEXT -> textArgb
        AppColorRole.PRIMARY_ACCENT -> primaryAccentArgb
        AppColorRole.WARNING_ACCENT -> warningAccentArgb
        AppColorRole.TONE_ACCENT -> toneAccentArgb
        AppColorRole.LIVE_ACCENT -> liveAccentArgb
        AppColorRole.ALERT_ACCENT -> alertAccentArgb
        AppColorRole.REPEAT_LEVEL_1 -> repeatLevel1Argb
        AppColorRole.REPEAT_LEVEL_2 -> repeatLevel2Argb
        AppColorRole.REPEAT_LEVEL_3 -> repeatLevel3Argb
        AppColorRole.REPEAT_LEVEL_4 -> repeatLevel4Argb
        AppColorRole.REPEAT_LEVEL_5 -> repeatLevel5Argb
    }

    fun withOverride(role: AppColorRole, argb: Int?): CustomColorOverrides = when (role) {
        AppColorRole.BACKGROUND -> copy(backgroundArgb = argb)
        AppColorRole.SURFACE -> copy(surfaceArgb = argb)
        AppColorRole.TEXT -> copy(textArgb = argb)
        AppColorRole.PRIMARY_ACCENT -> copy(primaryAccentArgb = argb)
        AppColorRole.WARNING_ACCENT -> copy(warningAccentArgb = argb)
        AppColorRole.TONE_ACCENT -> copy(toneAccentArgb = argb)
        AppColorRole.LIVE_ACCENT -> copy(liveAccentArgb = argb)
        AppColorRole.ALERT_ACCENT -> copy(alertAccentArgb = argb)
        AppColorRole.REPEAT_LEVEL_1 -> copy(repeatLevel1Argb = argb)
        AppColorRole.REPEAT_LEVEL_2 -> copy(repeatLevel2Argb = argb)
        AppColorRole.REPEAT_LEVEL_3 -> copy(repeatLevel3Argb = argb)
        AppColorRole.REPEAT_LEVEL_4 -> copy(repeatLevel4Argb = argb)
        AppColorRole.REPEAT_LEVEL_5 -> copy(repeatLevel5Argb = argb)
    }

    val hasAnyOverrides: Boolean
        get() = AppColorRole.entries.any { getOverride(it) != null }
}

data class CadenceColorPalette(
    val background: Color = StudioObsidian,
    val surface: Color = StudioSurface,
    val text: Color = StudioInk,
    val primaryAccent: Color = ElectricCyan,
    val warningAccent: Color = BroadcastAmber,
    val toneAccent: Color = VioletTone,
    val liveAccent: Color = EmeraldLive,
    val alertAccent: Color = CrimsonAlert,
    val repeatLevel1: Color = RedundancyCool,
    val repeatLevel2: Color = RedundancyWarm,
    val repeatLevel3: Color = RedundancyHot,
    val repeatLevel4: Color = RedundancyCritical,
    val repeatLevel5: Color = RedundancyBlazing
) {
    fun colorFor(role: AppColorRole): Color = when (role) {
        AppColorRole.BACKGROUND -> background
        AppColorRole.SURFACE -> surface
        AppColorRole.TEXT -> text
        AppColorRole.PRIMARY_ACCENT -> primaryAccent
        AppColorRole.WARNING_ACCENT -> warningAccent
        AppColorRole.TONE_ACCENT -> toneAccent
        AppColorRole.LIVE_ACCENT -> liveAccent
        AppColorRole.ALERT_ACCENT -> alertAccent
        AppColorRole.REPEAT_LEVEL_1 -> repeatLevel1
        AppColorRole.REPEAT_LEVEL_2 -> repeatLevel2
        AppColorRole.REPEAT_LEVEL_3 -> repeatLevel3
        AppColorRole.REPEAT_LEVEL_4 -> repeatLevel4
        AppColorRole.REPEAT_LEVEL_5 -> repeatLevel5
    }
}

val LocalCadenceColors = staticCompositionLocalOf { CadenceColorPalette() }

fun defaultPaletteForTheme(themeMode: StudioThemeMode): CadenceColorPalette = when (themeMode) {
    StudioThemeMode.STUDIO_DARK -> CadenceColorPalette(
        background = StudioObsidian,
        surface = StudioSurface,
        text = StudioInk,
        primaryAccent = ElectricCyan,
        warningAccent = BroadcastAmber,
        toneAccent = VioletTone,
        liveAccent = EmeraldLive,
        alertAccent = CrimsonAlert,
        repeatLevel1 = RedundancyCool,
        repeatLevel2 = RedundancyWarm,
        repeatLevel3 = RedundancyHot,
        repeatLevel4 = RedundancyCritical,
        repeatLevel5 = RedundancyBlazing
    )
    StudioThemeMode.OLED_TELEPROMPTER -> CadenceColorPalette(
        background = OledBlack,
        surface = OledSurface,
        text = OledInk,
        primaryAccent = BroadcastAmberGlow,
        warningAccent = BroadcastAmber,
        toneAccent = VioletTone,
        liveAccent = EmeraldLive,
        alertAccent = CrimsonAlert,
        repeatLevel1 = RedundancyCool,
        repeatLevel2 = RedundancyWarm,
        repeatLevel3 = RedundancyHot,
        repeatLevel4 = RedundancyCritical,
        repeatLevel5 = RedundancyBlazing
    )
    StudioThemeMode.DAYLIGHT_PAPER -> CadenceColorPalette(
        background = PaperCream,
        surface = PaperSurface,
        text = PaperInk,
        primaryAccent = ElectricCyanDeep,
        warningAccent = Color(0xFFB45309),
        toneAccent = Color(0xFF7E22CE),
        liveAccent = Color(0xFF059669),
        alertAccent = Color(0xFFDC2626),
        repeatLevel1 = Color(0xFF64748B),
        repeatLevel2 = RedundancyWarm,
        repeatLevel3 = RedundancyHot,
        repeatLevel4 = RedundancyCritical,
        repeatLevel5 = RedundancyBlazing
    )
}

fun resolveCadencePalette(
    themeMode: StudioThemeMode,
    overrides: CustomColorOverrides
): CadenceColorPalette {
    val base = defaultPaletteForTheme(themeMode)
    return CadenceColorPalette(
        background = overrides.backgroundArgb?.let(::Color) ?: base.background,
        surface = overrides.surfaceArgb?.let(::Color) ?: base.surface,
        text = overrides.textArgb?.let(::Color) ?: base.text,
        primaryAccent = overrides.primaryAccentArgb?.let(::Color) ?: base.primaryAccent,
        warningAccent = overrides.warningAccentArgb?.let(::Color) ?: base.warningAccent,
        toneAccent = overrides.toneAccentArgb?.let(::Color) ?: base.toneAccent,
        liveAccent = overrides.liveAccentArgb?.let(::Color) ?: base.liveAccent,
        alertAccent = overrides.alertAccentArgb?.let(::Color) ?: base.alertAccent,
        repeatLevel1 = overrides.repeatLevel1Argb?.let(::Color) ?: base.repeatLevel1,
        repeatLevel2 = overrides.repeatLevel2Argb?.let(::Color) ?: base.repeatLevel2,
        repeatLevel3 = overrides.repeatLevel3Argb?.let(::Color) ?: base.repeatLevel3,
        repeatLevel4 = overrides.repeatLevel4Argb?.let(::Color) ?: base.repeatLevel4,
        repeatLevel5 = overrides.repeatLevel5Argb?.let(::Color) ?: base.repeatLevel5
    )
}

fun buildMaterialColorScheme(palette: CadenceColorPalette): ColorScheme {
    val isLight = palette.background.luminance() > 0.45f
    val onPrimary = contrastingInk(palette.primaryAccent)
    val onSecondary = contrastingInk(palette.warningAccent)
    val onTertiary = contrastingInk(palette.toneAccent)
    val onError = contrastingInk(palette.alertAccent)

    val surfaceVariant = lerp(palette.surface, palette.text, if (isLight) 0.06f else 0.09f)
    val onSurfaceVariant = lerp(palette.text, palette.surface, 0.36f)
    val outline = lerp(palette.surface, palette.text, 0.22f)

    val primaryContainer = lerp(palette.surface, palette.primaryAccent, if (isLight) 0.16f else 0.24f)
    val onPrimaryContainer = if (isLight) lerp(palette.primaryAccent, Color.Black, 0.45f) else lerp(palette.primaryAccent, Color.White, 0.65f)
    val secondaryContainer = lerp(palette.surface, palette.warningAccent, if (isLight) 0.18f else 0.24f)
    val onSecondaryContainer = if (isLight) lerp(palette.warningAccent, Color.Black, 0.45f) else lerp(palette.warningAccent, Color.White, 0.65f)
    val errorContainer = lerp(palette.surface, palette.alertAccent, if (isLight) 0.16f else 0.26f)
    val onErrorContainer = if (isLight) lerp(palette.alertAccent, Color.Black, 0.45f) else lerp(palette.alertAccent, Color.White, 0.65f)

    return if (isLight) {
        lightColorScheme(
            primary = palette.primaryAccent,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = palette.warningAccent,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = palette.toneAccent,
            onTertiary = onTertiary,
            error = palette.alertAccent,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline
        )
    } else {
        darkColorScheme(
            primary = palette.primaryAccent,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = palette.warningAccent,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = palette.toneAccent,
            onTertiary = onTertiary,
            error = palette.alertAccent,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline
        )
    }
}

fun contrastingInk(background: Color): Color =
    if (background.luminance() > 0.48f) Color(0xFF0B0F17) else Color.White

fun Color.toHexString(): String =
    String.format("#%06X", 0xFFFFFF and this.toArgb())
