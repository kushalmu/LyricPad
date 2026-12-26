package com.example.lyricpad.util

object OfflineRhymeSuggester {

    private val rhymeClusters: List<List<String>> = listOf(
        listOf("rain", "pain", "name", "same", "flame", "lane", "again", "chain", "vein", "stain"),
        listOf("night", "light", "right", "sight", "bright", "flight", "tight", "white", "quiet"),
        listOf("sky", "high", "fly", "by", "try", "lie", "sigh", "goodbye", "eye"),
        listOf("heart", "start", "part", "apart", "art", "dark", "spark"),
        listOf("time", "rhyme", "climb", "shine", "mine", "line", "fine", "design"),
        listOf("day", "way", "stay", "say", "play", "fade", "away", "grey", "pray"),
        listOf("cold", "hold", "gold", "told", "old", "soul", "alone", "stone"),
        listOf("fire", "higher", "desire", "wire", "tire"),
        listOf("dream", "seem", "stream", "gleam", "team"),
        listOf("raat", "baat", "saath", "haath", "mulakaat", "jazbaat", "barsaat"),
        listOf("dil", "mil", "manzil", "mushkil", "mehfil", "sahil"),
        listOf("shaam", "naam", "kaam", "jaam", "aaram", "paigaam", "ilzaam"),
        listOf("pyaar", "yaar", "intazaar", "bahaar", "iqraar", "bekaraar"),
        listOf("jaan", "armaan", "aasman", "daastan", "pehcHaan", "mehmaan"),
        listOf("kho", "ho", "ro", "so", "kyun", "yoon", "sukoon", "junoon")
    )

    fun suggestForLastLine(lyrics: String): Pair<String, List<String>>? {
        val lastLine = lyrics
            .lineSequence()
            .map { it.trim() }
            .lastOrNull { it.isNotEmpty() && !(it.startsWith("[") && it.endsWith("]")) }
            ?: return null

        val lastWord = lastLine
            .split(Regex("\\s+"))
            .lastOrNull()
            ?.replace(Regex("[^\\p{L}\\p{N}]"), "")
            ?.lowercase()
            .orEmpty()

        if (lastWord.length < 2) return null

        // 1. Direct cluster match
        val directCluster = rhymeClusters.firstOrNull { cluster ->
            cluster.any { it.equals(lastWord, ignoreCase = true) }
        }
        if (directCluster != null) {
            return lastWord to directCluster.filterNot { it.equals(lastWord, ignoreCase = true) }.take(7)
        }

        // 2. Phonetic suffix match across all clusters
        val key = RhymeDetector.extractRhymeKey(lastWord) ?: return null
        val phoneticMatches = rhymeClusters
            .flatten()
            .filter { word ->
                !word.equals(lastWord, ignoreCase = true) &&
                    (RhymeDetector.extractRhymeKey(word) == key || word.endsWith(key))
            }
            .distinct()
            .take(7)

        return if (phoneticMatches.isNotEmpty()) lastWord to phoneticMatches else null
    }
}
