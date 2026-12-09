package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.CustomColorOverrides
import com.example.ui.theme.StudioThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cadence_settings")

data class StudioSettings(
    val themeMode: StudioThemeMode = StudioThemeMode.STUDIO_DARK,
    val customColors: CustomColorOverrides = CustomColorOverrides(),
    val teleprompterFontSizeSp: Float = 24f,
    val lineHeightMultiplier: Float = 1.45f,
    val mirrorHorizontal: Boolean = false,
    val mirrorVertical: Boolean = false,
    val rotate180: Boolean = false,
    val wordCountdownTarget: Int = 250,
    val longPauseThresholdSec: Float = 2.5f,
    val runOnWordThreshold: Int = 22,
    val activePluginId: String = "en_podcast_pro",
    val showExtendedMetrics: Boolean = true,
    val highlightAggressiveTone: Boolean = true,
    val highlightRunOnSentences: Boolean = true,
    val hasCompletedTutorial: Boolean = false,
    val isLoaded: Boolean = false
)

class AppearancePreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_BACKGROUND = intPreferencesKey("color_background")
        val COLOR_SURFACE = intPreferencesKey("color_surface")
        val COLOR_TEXT = intPreferencesKey("color_text")
        val COLOR_PRIMARY_ACCENT = intPreferencesKey("color_primary_accent")
        val COLOR_WARNING_ACCENT = intPreferencesKey("color_warning_accent")
        val COLOR_TONE_ACCENT = intPreferencesKey("color_tone_accent")
        val COLOR_LIVE_ACCENT = intPreferencesKey("color_live_accent")
        val COLOR_ALERT_ACCENT = intPreferencesKey("color_alert_accent")
        val COLOR_REPEAT_1 = intPreferencesKey("color_repeat_1")
        val COLOR_REPEAT_2 = intPreferencesKey("color_repeat_2")
        val COLOR_REPEAT_3 = intPreferencesKey("color_repeat_3")
        val COLOR_REPEAT_4 = intPreferencesKey("color_repeat_4")
        val COLOR_REPEAT_5 = intPreferencesKey("color_repeat_5")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_HEIGHT = floatPreferencesKey("line_height")
        val MIRROR_H = booleanPreferencesKey("mirror_h")
        val MIRROR_V = booleanPreferencesKey("mirror_v")
        val ROTATE_180 = booleanPreferencesKey("rotate_180")
        val COUNTDOWN_TARGET = intPreferencesKey("countdown_target")
        val PAUSE_THRESHOLD = floatPreferencesKey("pause_threshold")
        val RUN_ON_THRESHOLD = intPreferencesKey("run_on_threshold")
        val ACTIVE_PLUGIN = stringPreferencesKey("active_plugin")
        val SHOW_EXTENDED_METRICS = booleanPreferencesKey("show_extended_metrics")
        val HIGHLIGHT_TONE = booleanPreferencesKey("highlight_tone")
        val HIGHLIGHT_RUN_ON = booleanPreferencesKey("highlight_run_on")
        val HAS_COMPLETED_TUTORIAL = booleanPreferencesKey("has_completed_tutorial")
    }

    val settingsFlow: Flow<StudioSettings> = context.dataStore.data.map { prefs ->
        mapPreferences(prefs, loaded = true)
    }

    suspend fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        context.dataStore.edit { prefs ->
            val current = mapPreferences(prefs, loaded = true)
            val next = transform(current)
            prefs[Keys.THEME_MODE] = next.themeMode.name
            writeOptionalInt(prefs, Keys.COLOR_BACKGROUND, next.customColors.backgroundArgb)
            writeOptionalInt(prefs, Keys.COLOR_SURFACE, next.customColors.surfaceArgb)
            writeOptionalInt(prefs, Keys.COLOR_TEXT, next.customColors.textArgb)
            writeOptionalInt(prefs, Keys.COLOR_PRIMARY_ACCENT, next.customColors.primaryAccentArgb)
            writeOptionalInt(prefs, Keys.COLOR_WARNING_ACCENT, next.customColors.warningAccentArgb)
            writeOptionalInt(prefs, Keys.COLOR_TONE_ACCENT, next.customColors.toneAccentArgb)
            writeOptionalInt(prefs, Keys.COLOR_LIVE_ACCENT, next.customColors.liveAccentArgb)
            writeOptionalInt(prefs, Keys.COLOR_ALERT_ACCENT, next.customColors.alertAccentArgb)
            writeOptionalInt(prefs, Keys.COLOR_REPEAT_1, next.customColors.repeatLevel1Argb)
            writeOptionalInt(prefs, Keys.COLOR_REPEAT_2, next.customColors.repeatLevel2Argb)
            writeOptionalInt(prefs, Keys.COLOR_REPEAT_3, next.customColors.repeatLevel3Argb)
            writeOptionalInt(prefs, Keys.COLOR_REPEAT_4, next.customColors.repeatLevel4Argb)
            writeOptionalInt(prefs, Keys.COLOR_REPEAT_5, next.customColors.repeatLevel5Argb)
            prefs[Keys.FONT_SIZE_SP] = next.teleprompterFontSizeSp
            prefs[Keys.LINE_HEIGHT] = next.lineHeightMultiplier
            prefs[Keys.MIRROR_H] = next.mirrorHorizontal
            prefs[Keys.MIRROR_V] = next.mirrorVertical
            prefs[Keys.ROTATE_180] = next.rotate180
            prefs[Keys.COUNTDOWN_TARGET] = next.wordCountdownTarget
            prefs[Keys.PAUSE_THRESHOLD] = next.longPauseThresholdSec
            prefs[Keys.RUN_ON_THRESHOLD] = next.runOnWordThreshold
            prefs[Keys.ACTIVE_PLUGIN] = next.activePluginId
            prefs[Keys.SHOW_EXTENDED_METRICS] = next.showExtendedMetrics
            prefs[Keys.HIGHLIGHT_TONE] = next.highlightAggressiveTone
            prefs[Keys.HIGHLIGHT_RUN_ON] = next.highlightRunOnSentences
            prefs[Keys.HAS_COMPLETED_TUTORIAL] = next.hasCompletedTutorial
        }
    }

    private fun writeOptionalInt(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        key: Preferences.Key<Int>,
        value: Int?
    ) {
        if (value == null) prefs.remove(key) else prefs[key] = value
    }

    private fun mapPreferences(prefs: Preferences, loaded: Boolean): StudioSettings {
        return StudioSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { StudioThemeMode.valueOf(it) }.getOrNull() }
                ?: StudioThemeMode.STUDIO_DARK,
            customColors = CustomColorOverrides(
                backgroundArgb = prefs[Keys.COLOR_BACKGROUND],
                surfaceArgb = prefs[Keys.COLOR_SURFACE],
                textArgb = prefs[Keys.COLOR_TEXT],
                primaryAccentArgb = prefs[Keys.COLOR_PRIMARY_ACCENT],
                warningAccentArgb = prefs[Keys.COLOR_WARNING_ACCENT],
                toneAccentArgb = prefs[Keys.COLOR_TONE_ACCENT],
                liveAccentArgb = prefs[Keys.COLOR_LIVE_ACCENT],
                alertAccentArgb = prefs[Keys.COLOR_ALERT_ACCENT],
                repeatLevel1Argb = prefs[Keys.COLOR_REPEAT_1],
                repeatLevel2Argb = prefs[Keys.COLOR_REPEAT_2],
                repeatLevel3Argb = prefs[Keys.COLOR_REPEAT_3],
                repeatLevel4Argb = prefs[Keys.COLOR_REPEAT_4],
                repeatLevel5Argb = prefs[Keys.COLOR_REPEAT_5]
            ),
            teleprompterFontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 24f,
            lineHeightMultiplier = prefs[Keys.LINE_HEIGHT] ?: 1.45f,
            mirrorHorizontal = prefs[Keys.MIRROR_H] ?: false,
            mirrorVertical = prefs[Keys.MIRROR_V] ?: false,
            rotate180 = prefs[Keys.ROTATE_180] ?: false,
            wordCountdownTarget = prefs[Keys.COUNTDOWN_TARGET] ?: 250,
            longPauseThresholdSec = prefs[Keys.PAUSE_THRESHOLD] ?: 2.5f,
            runOnWordThreshold = prefs[Keys.RUN_ON_THRESHOLD] ?: 22,
            activePluginId = prefs[Keys.ACTIVE_PLUGIN] ?: "en_podcast_pro",
            showExtendedMetrics = prefs[Keys.SHOW_EXTENDED_METRICS] ?: true,
            highlightAggressiveTone = prefs[Keys.HIGHLIGHT_TONE] ?: true,
            highlightRunOnSentences = prefs[Keys.HIGHLIGHT_RUN_ON] ?: true,
            hasCompletedTutorial = prefs[Keys.HAS_COMPLETED_TUTORIAL] ?: false,
            isLoaded = loaded
        )
    }
}
