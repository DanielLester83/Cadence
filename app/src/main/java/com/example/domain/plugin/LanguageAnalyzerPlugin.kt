package com.example.domain.plugin

data class ToneGuidance(
    val category: String,
    val softerAlternatives: List<String>,
    val coachingNote: String
)

data class ConfusingMatch(
    val reason: String,
    val matchedPhrase: String
)

enum class SentenceFlag(val badgeLabel: String) {
    RUN_ON("LONG SENTENCE"),
    CONFUSING("UNCLEAR"),
    NEGATIVE_TONE("HARSH TONE"),
    FILLER_HEAVY("FILLERS")
}

data class RephraseSuggestion(
    val title: String,
    val rewrittenText: String,
    val rationale: String
)

/**
 * Public Language Plugin API contract for Cadence.
 * Implement this interface and register via LanguagePluginRegistry.registerPlugin(...)
 * to add new languages, regional dialects, or domain-specific podcast style guides.
 */
interface LanguageAnalyzerPlugin {
    val id: String
    val displayName: String
    val localeTag: String
    val description: String
    val defaultStopWords: Set<String>
    val defaultFillers: Set<String>
    val aggressiveToneWords: Map<String, ToneGuidance>
    val synonymDictionary: Map<String, List<String>>

    fun detectConfusingPattern(sentence: String): ConfusingMatch?
    fun suggestRephrases(sentence: String, flags: Set<SentenceFlag>): List<RephraseSuggestion>
}

class LanguagePluginRegistry {
    private val plugins = linkedMapOf<String, LanguageAnalyzerPlugin>()

    init {
        registerPlugin(EnglishPodcastProPlugin())
        registerPlugin(EnglishExecutiveConcisePlugin())
    }

    fun registerPlugin(plugin: LanguageAnalyzerPlugin) {
        plugins[plugin.id] = plugin
    }

    fun getAllPlugins(): List<LanguageAnalyzerPlugin> = plugins.values.toList()

    fun getPlugin(id: String): LanguageAnalyzerPlugin =
        plugins[id] ?: plugins.values.first()
}
