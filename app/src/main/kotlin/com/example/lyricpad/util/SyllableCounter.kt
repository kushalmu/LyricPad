package com.example.lyricpad.util

object SyllableCounter {
    private val latinVowelGroup = Regex("[aeiouyAEIOUY]+")
    private val devanagariVowelOrMatra = Regex("[\u0905-\u0914\u093E-\u094C\u0962-\u0963\u0902\u0903]")
    private val devanagariConsonant = Regex("[\u0915-\u0939\u0958-\u095F]")

    fun countLine(line: String): Int {
        val trimmed = line.trim()
        if (trimmed.isEmpty() || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
            return 0
        }
        return trimmed
            .split(Regex("\\s+"))
            .sumOf { countWord(it) }
    }

    fun countWord(rawWord: String): Int {
        val word = rawWord.trim { !it.isLetterOrDigit() }
        if (word.isEmpty()) return 0

        val hasDevanagari = word.any { it in '\u0900'..'\u097F' }
        if (hasDevanagari) {
            val vowels = devanagariVowelOrMatra.findAll(word).count()
            val consonants = devanagariConsonant.findAll(word).count()
            val halants = word.count { it == '\u094D' }
            return maxOf(vowels, (consonants - halants).coerceAtLeast(1))
        }

        var count = latinVowelGroup.findAll(word).count()
        if (word.endsWith("e", ignoreCase = true) && count > 1 && !word.endsWith("le", ignoreCase = true)) {
            count -= 1
        }
        return count.coerceAtLeast(1)
    }
}
