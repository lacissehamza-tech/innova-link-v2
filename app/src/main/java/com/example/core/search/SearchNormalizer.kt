package com.example.core.search

import java.text.Normalizer
import java.util.Locale

object SearchNormalizer {

    private val ARABIC_DIACRITICS = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val LATIN_MARKS = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,24}$")
    private val HASHTAG_REGEX = Regex("#([\\p{L}\\p{N}_]{2,32})")
    private val MENTION_REGEX = Regex("@([a-zA-Z0-9_]{3,24})")
    private val SPLIT_REGEX = Regex("[^\\p{L}\\p{N}_@#]+")

    fun normalizeForSearch(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFKD)
        val noLatinMarks = LATIN_MARKS.replace(decomposed, "")
        val noArabicMarks = ARABIC_DIACRITICS.replace(noLatinMarks, "")
        val sb = StringBuilder(noArabicMarks.length)
        for (ch in noArabicMarks) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().trim()
    }

    fun normalizeUsername(raw: String): String {
        return raw.trim()
            .removePrefix("@")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_]"), "")
            .take(24)
    }

    fun isValidUsername(raw: String): Boolean {
        val clean = raw.trim().removePrefix("@").lowercase(Locale.US)
        return USERNAME_REGEX.matches(clean)
    }

    fun extractHashtags(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return HASHTAG_REGEX.findAll(text)
            .map { "#${normalizeForSearch(it.groupValues[1])}" }
            .filter { it.length >= 3 }
            .distinct()
            .take(12)
            .toList()
    }

    fun extractMentions(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return MENTION_REGEX.findAll(text)
            .map { it.groupValues[1].lowercase(Locale.US) }
            .filter { USERNAME_REGEX.matches(it) }
            .distinct()
            .take(10)
            .toList()
    }

    fun buildSearchTokens(vararg fields: String): List<String> {
        val tokens = LinkedHashSet<String>()
        fields.forEach { field ->
            val rawLower = field.trim().lowercase(Locale.US)
            if (rawLower.isBlank()) return@forEach

            // Preserve exact normalized @mentions and #hashtags
            extractMentions(field).forEach { mention ->
                tokens.add(mention)
                tokens.add("@$mention")
            }
            extractHashtags(field).forEach { tag ->
                tokens.add(tag)
                tokens.add(tag.removePrefix("#"))
            }

            val normalized = normalizeForSearch(field)
            SPLIT_REGEX.split(normalized)
                .asSequence()
                .map { it.trim() }
                .filter { it.length >= 2 }
                .forEach { word ->
                    tokens.add(word.take(40))
                    // Add prefix tokens for fast Firestore array-contains autocomplete on @usernames / words
                    val stripped = word.removePrefix("@").removePrefix("#")
                    if (stripped.length >= 3) {
                        tokens.add(stripped.take(40))
                        for (len in 3..minOf(stripped.length, 8)) {
                            tokens.add(stripped.substring(0, len))
                        }
                    }
                }
        }
        return tokens.take(60)
    }

    fun matchesQuery(query: String, vararg fields: String): Boolean {
        val cleanQuery = normalizeForSearch(query)
        if (cleanQuery.isBlank()) return true
        val queryParts = SPLIT_REGEX.split(cleanQuery).filter { it.isNotBlank() }
        if (queryParts.isEmpty()) return true
        val haystack = fields.joinToString(" ") { normalizeForSearch(it) }
        return queryParts.all { part -> haystack.contains(part) }
    }
}
