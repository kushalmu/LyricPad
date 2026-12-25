package com.example.lyricpad.util

data class LineRhymeInfo(
    val groupLabel: String?,
    val groupIndex: Int
)

object RhymeDetector {
    private val stripPunctuation = Regex("[^\\p{L}\\p{N}]")

    fun analyzeLines(lyrics: String): List<LineRhymeInfo> {
        val lines = lyrics.lines()
        val keys = lines.map { extractRhymeKey(it) }
        val keyCounts = keys.filterNotNull().groupingBy { it }.eachCount()

        val labelMap = linkedMapOf<String, Int>()
        var nextIndex = 0

        return keys.map { key ->
            if (key == null || (keyCounts[key] ?: 0) < 2) {
                LineRhymeInfo(groupLabel = null, groupIndex = -1)
            } else {
                val index = labelMap.getOrPut(key) { nextIndex++ }
                val letter = ('A' + (index % 26)).toString()
                LineRhymeInfo(groupLabel = letter, groupIndex = index)
            }
        }
    }

    internal fun extractRhymeKey(line: String): String? {
        val trimmed = line.trim()
        if (trimmed.isEmpty() || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
            return null
        }

        val lastWord = trimmed
            .split(Regex("\\s+"))
            .lastOrNull()
            ?.replace(stripPunctuation, "")
            ?.lowercase()
            .orEmpty()

        if (lastWord.length < 2) return null

        val hasDevanagari = lastWord.any { it in '\u0900'..'\u097F' }
        if (hasDevanagari) {
            return lastWord.takeLast(minOf(2, lastWord.length))
        }

        // Phonetic suffix from last stressed vowel cluster in Latin/Romanized Hindi-Urdu
        val normalized = lastWord
            .replace("ight", "ite")
            .replace("eigh", "ay")
            .replace("tion", "shun")
            .replace("ph", "f")
            .replace("ck", "k")

        val vowels = setOf('a', 'e', 'i', 'o', 'u', 'y')
        var i = normalized.lastIndex
        // Skip silent trailing 'e' when word has earlier vowels
        if (normalized.length > 3 && normalized.endsWith('e') && normalized.dropLast(1).any { it in vowels }) {
            i--
        }
        var seenVowel = false
        while (i >= 0) {
            val ch = normalized[i]
            if (ch in vowels) {
                seenVowel = true
            } else if (seenVowel) {
                return normalized.substring(i + 1)
            }
            i--
        }
        return normalized.takeLast(minOf(3, normalized.length))
    }
}
