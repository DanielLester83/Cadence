package com.example.domain.plugin

open class EnglishPodcastProPlugin : LanguageAnalyzerPlugin {
    override val id: String = "en_podcast_pro"
    override val displayName: String = "English • Podcast & Broadcast"
    override val localeTag: String = "en-US"
    override val description: String =
        "Conversational adlib rules with rich synonym coaching, filler tracking, run-on splitting, and constructive tone framing."

    override val defaultStopWords: Set<String> = setOf(
        "the", "is", "a", "an", "and", "to", "of", "in", "it", "that", "for",
        "on", "with", "as", "at", "by", "this", "be", "are", "was", "were",
        "or", "but", "from", "have", "has", "had", "not", "they", "we", "you",
        "i", "he", "she", "my", "our", "your", "their", "its", "what", "when",
        "where", "who", "which", "will", "would", "can", "could", "do", "does"
    )

    override val defaultFillers: Set<String> = setOf(
        "like", "ah", "um", "uh", "er", "basically", "actually", "literally",
        "right", "so", "honestly", "obviously", "totally", "anyway"
    )

    override val aggressiveToneWords: Map<String, ToneGuidance> = mapOf(
        "hate" to ToneGuidance("Hostile", listOf("strongly dislike", "disagree with", "challenge"), "Swap absolute dislike for specific critique."),
        "terrible" to ToneGuidance("Harsh", listOf("ineffective", "underwhelming", "flawed"), "Specify what fell short instead of a blanket label."),
        "stupid" to ToneGuidance("Aggressive", listOf("misguided", "counterproductive", "flawed"), "Critique the idea, not intelligence."),
        "idiotic" to ToneGuidance("Aggressive", listOf("untenable", "short-sighted", "unhelpful"), "Reframe toward impact rather than insult."),
        "pathetic" to ToneGuidance("Contemptuous", listOf("disappointing", "inadequate", "concerning"), "Keeps authority high without sounding dismissive."),
        "garbage" to ToneGuidance("Hostile", listOf("unusable", "low-quality", "broken"), "Concrete descriptors build listener trust."),
        "trash" to ToneGuidance("Hostile", listOf("subpar", "unreliable", "outdated"), "Avoid dismissive slang in nuanced points."),
        "worst" to ToneGuidance("Absolute", listOf("most challenging", "least effective", "weakest"), "Soften extremes unless citing data."),
        "never" to ToneGuidance("Absolutist", listOf("rarely", "seldom", "almost never"), "Absolutes invite pushback from listeners."),
        "always" to ToneGuidance("Absolutist", listOf("consistently", "frequently", "often"), "Nuanced frequency sounds more credible."),
        "destroy" to ToneGuidance("Combative", listOf("outperform", "dismantle", "replace"), "Use constructive verbs for persuasive arguments."),
        "useless" to ToneGuidance("Dismissive", listOf("unproductive", "limited", "insufficient"), "Focus on missing functionality instead."),
        "awful" to ToneGuidance("Harsh", listOf("jarring", "problematic", "frustrating"), "Describe the listener experience directly."),
        "ridiculous" to ToneGuidance("Combative", listOf("surprising", "unrealistic", "impractical"), "Maintain poise during disagreement."),
        "liar" to ToneGuidance("Accusatory", listOf("inconsistent", "misleading", "unverified"), "Focus on verifiable statements."),
        "wrong" to ToneGuidance("Blunt", listOf("inaccurate", "mistaken", "off-track"), "Invites dialogue instead of defensiveness.")
    )

    override val synonymDictionary: Map<String, List<String>> = mapOf(
        "good" to listOf("compelling", "effective", "solid", "valuable", "reliable"),
        "bad" to listOf("flawed", "weak", "counterproductive", "subpar", "problematic"),
        "great" to listOf("exceptional", "standout", "impactful", "remarkable", "vital"),
        "big" to listOf("substantial", "sweeping", "major", "ambitious", "expansive"),
        "small" to listOf("subtle", "compact", "modest", "focused", "incremental"),
        "important" to listOf("pivotal", "essential", "critical", "foundational", "decisive"),
        "interesting" to listOf("intriguing", "revealing", "thought-provoking", "noteworthy", "striking"),
        "amazing" to listOf("extraordinary", "vivid", "remarkable", "energizing", "memorable"),
        "awesome" to listOf("compelling", "remarkable", "standout", "impressive", "energizing"),
        "thing" to listOf("factor", "element", "concept", "mechanism", "aspect"),
        "things" to listOf("elements", "factors", "dynamics", "details", "priorities"),
        "stuff" to listOf("material", "topics", "details", "components", "work"),
        "really" to listOf("genuinely", "notably", "especially", "deeply", "decidedly"),
        "very" to listOf("remarkably", "highly", "exceedingly", "noticeably", "keenly"),
        "just" to listOf("simply", "merely", "precisely", "directly", "(omit)"),
        "actually" to listOf("in practice", "in fact", "frankly", "surprisingly", "(omit)"),
        "basically" to listOf("essentially", "at its core", "fundamentally", "(omit)"),
        "literally" to listOf("verbatim", "quite", "truly", "(omit)"),
        "like" to listOf("such as", "similar to", "for example", "as if", "(pause)"),
        "so" to listOf("therefore", "consequently", "as a result", "which means"),
        "think" to listOf("believe", "suspect", "argue", "observe", "estimate"),
        "feel" to listOf("sense", "notice", "recognize", "experience", "perceive"),
        "say" to listOf("state", "argue", "mention", "emphasize", "note"),
        "said" to listOf("explained", "noted", "emphasized", "pointed out", "argued"),
        "make" to listOf("craft", "produce", "establish", "shape", "generate"),
        "get" to listOf("obtain", "achieve", "receive", "capture", "earn"),
        "use" to listOf("leverage", "apply", "adopt", "employ", "rely on"),
        "show" to listOf("demonstrate", "reveal", "illustrate", "highlight", "prove"),
        "help" to listOf("empower", "support", "streamline", "guide", "accelerate"),
        "problem" to listOf("bottleneck", "obstacle", "challenge", "friction", "gap"),
        "issue" to listOf("concern", "hurdle", "complication", "tension", "defect"),
        "idea" to listOf("concept", "hypothesis", "approach", "angle", "framework"),
        "people" to listOf("listeners", "creators", "audiences", "teams", "folks"),
        "way" to listOf("approach", "method", "pathway", "strategy", "technique"),
        "time" to listOf("moment", "window", "era", "interval", "phase"),
        "lot" to listOf("abundance", "wealth", "series", "wide range", "surge"),
        "kind" to listOf("type", "style", "flavor", "category", "form"),
        "sort" to listOf("class", "variety", "manner", "breed"),
        "cool" to listOf("clever", "refreshing", "polished", "engaging", "slick"),
        "crazy" to listOf("unexpected", "dramatic", "intense", "unconventional", "bold"),
        "weird" to listOf("unusual", "peculiar", "unexpected", "unfamiliar", "quirky"),
        "hard" to listOf("demanding", "challenging", "complex", "rigorous", "steep"),
        "easy" to listOf("effortless", "accessible", "straightforward", "intuitive", "smooth"),
        "fast" to listOf("rapid", "brisk", "immediate", "agile", "nimble"),
        "slow" to listOf("gradual", "measured", "deliberate", "sluggish", "unhurried"),
        "new" to listOf("fresh", "emerging", "modern", "novel", "recent"),
        "old" to listOf("legacy", "established", "vintage", "dated", "classic"),
        "true" to listOf("accurate", "valid", "verified", "authentic", "sound"),
        "talk" to listOf("discuss", "explore", "unpack", "address", "examine"),
        "look" to listOf("appear", "seem", "inspect", "examine", "resemble"),
        "work" to listOf("operate", "function", "perform", "collaborate", "succeed"),
        "change" to listOf("shift", "transform", "evolve", "adapt", "pivot"),
        "build" to listOf("construct", "develop", "assemble", "engineer", "cultivate"),
        "create" to listOf("design", "originate", "launch", "compose", "spark"),
        "understand" to listOf("grasp", "comprehend", "unpack", "appreciate", "decode"),
        "explain" to listOf("clarify", "break down", "illustrate", "outline", "articulate"),
        "clear" to listOf("lucid", "transparent", "unambiguous", "crisp", "direct"),
        "simple" to listOf("concise", "streamlined", "uncluttered", "plain", "elegant"),
        "huge" to listOf("massive", "monumental", "immense", "far-reaching", "vast"),
        "tiny" to listOf("minute", "micro", "slight", "subtle", "minimal"),
        "um" to listOf("(silent beat)", "(breathe)", "now,"),
        "uh" to listOf("(silent beat)", "(pause)", "specifically,"),
        "ah" to listOf("(silent beat)", "indeed,", "noticeably,"),
        "right" to listOf("correct", "precisely", "(omit)"),
        "obviously" to listOf("clearly", "notably", "(omit)"),
        "honestly" to listOf("candidly", "frankly", "directly", "(omit)")
    )

    override fun detectConfusingPattern(sentence: String): ConfusingMatch? {
        val lower = sentence.lowercase()
        val hedgingClusters = listOf(
            "kind of sort of" to "Stacked hedging ('kind of sort of') blurs your main point.",
            "sort of kind of" to "Stacked hedging ('sort of kind of') blurs your main point.",
            "i mean like" to "Double opener ('I mean like') delays the core statement.",
            "you know what i mean" to "Rhetorical check interrupts momentum; state the conclusion directly.",
            "at the end of the day" to "Overused cliché; replace with a specific takeaway.",
            "basically actually" to "Stacked qualifiers weaken authority.",
            "literally kind of" to "Contradictory modifiers ('literally kind of') confuse listeners.",
            "not going to lie" to "Filler preamble; jump straight into your candid point."
        )
        for ((phrase, reason) in hedgingClusters) {
            if (lower.contains(phrase)) {
                return ConfusingMatch(reason = reason, matchedPhrase = phrase)
            }
        }
        val commasAndAnds = Regex("\\b(and|so|but|because)\\b").findAll(lower).count()
        if (commasAndAnds >= 4) {
            return ConfusingMatch(
                reason = "Chained $commasAndAnds conjunctions in one breath; split into two crisp statements.",
                matchedPhrase = "and / so / but"
            )
        }
        return null
    }

    override fun suggestRephrases(sentence: String, flags: Set<SentenceFlag>): List<RephraseSuggestion> {
        val suggestions = mutableListOf<RephraseSuggestion>()
        val cleanedFillers = stripFillers(sentence)

        if (SentenceFlag.FILLER_HEAVY in flags && cleanedFillers != sentence) {
            suggestions.add(
                RephraseSuggestion(
                    title = "Trim Filler Words",
                    rewrittenText = cleanedFillers,
                    rationale = "Removing crutch words sharpens vocal authority and pacing."
                )
            )
        }

        if (SentenceFlag.RUN_ON in flags) {
            val split = splitRunOnSentence(cleanedFillers)
            if (split != cleanedFillers) {
                suggestions.add(
                    RephraseSuggestion(
                        title = "Split Into Two Beats",
                        rewrittenText = split,
                        rationale = "A 0.5-second pause between clauses helps listeners absorb the point."
                    )
                )
            }
        }

        if (SentenceFlag.NEGATIVE_TONE in flags) {
            val softened = softenTone(cleanedFillers)
            suggestions.add(
                RephraseSuggestion(
                    title = "Constructive Framing",
                    rewrittenText = softened,
                    rationale = "Replacing absolute or harsh terms keeps your delivery persuasive."
                )
            )
        }

        if (SentenceFlag.CONFUSING in flags && suggestions.isEmpty()) {
            suggestions.add(
                RephraseSuggestion(
                    title = "Direct Lead",
                    rewrittenText = cleanedFillers
                        .replace(Regex("(?i)\\b(kind of|sort of|i mean)\\b"), "")
                        .replace(Regex("\\s+"), " ")
                        .trim(),
                    rationale = "Drop hedging phrases and lead with the active verb."
                )
            )
        }

        return suggestions
    }

    protected fun stripFillers(sentence: String): String {
        val pattern = Regex("(?i)\\b(um+|uh+|ah+|er+|basically|literally|honestly|obviously)\\b[, ]*")
        return sentence.replace(pattern, "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    private fun splitRunOnSentence(sentence: String): String {
        val words = sentence.split(Regex("\\s+"))
        if (words.size < 14) return sentence
        val midStart = words.size / 3
        val midEnd = (words.size * 2) / 3
        val pivotIndex = (midStart..midEnd).firstOrNull { idx ->
            words[idx].lowercase().trim(',', '.') in setOf("and", "so", "but", "because", "which")
        } ?: return sentence

        val firstPart = words.subList(0, pivotIndex).joinToString(" ").trimEnd(',')
        val secondPartWords = words.subList(pivotIndex + 1, words.size)
        val secondPart = secondPartWords.joinToString(" ")
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        return "$firstPart. $secondPart"
    }

    private fun softenTone(sentence: String): String {
        var result = sentence
        for ((badWord, guidance) in aggressiveToneWords) {
            val replacement = guidance.softerAlternatives.firstOrNull() ?: continue
            result = result.replace(Regex("(?i)\\b$badWord\\b"), replacement)
        }
        return result
    }
}

class EnglishExecutiveConcisePlugin : EnglishPodcastProPlugin() {
    override val id: String = "en_executive_concise"
    override val displayName: String = "English • Executive Concise"
    override val localeTag: String = "en-GB"
    override val description: String =
        "Stricter brevity coaching for keynotes, interviews, and tight Q&A. Flags passive hedging and softens extreme claims."

    override val defaultFillers: Set<String> = super.defaultFillers + setOf(
        "just", "really", "very", "maybe", "perhaps", "sort", "kind"
    )
}
