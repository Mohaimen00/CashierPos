package com.example.util

import android.util.LruCache
import com.example.data.BarcodeItem
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class KeywordGroup(
    val id: String = java.util.UUID.randomUUID().toString(),
    val words: List<String>
)

enum class VisualMatchKind {
    NONE,
    VISUAL_EXACT,
    VISUAL_COLOR_VARIANT
}

data class CatalogSearchResult(
    val item: BarcodeItem,
    val fuzzyScore: Float,
    val visualSimilarity: Float? = null,
    val visualMatchKind: VisualMatchKind = VisualMatchKind.NONE
)

object FuzzySearchEngine {

    private data class NormalizedItemEntry(
        val rawName: String,
        val rawBarcode: String,
        val normName: String,
        val normBarcode: String,
        val compactBarcode: String,
        val nameWords: List<String>,
        val targetTokens: List<String>
    )

    private data class NormalizedKeywordEntry(
        val normPhrase: String,
        val tokens: List<String>
    )

    private data class NormalizedKeywordGroup(
        val id: String,
        val entries: List<NormalizedKeywordEntry>
    )

    private val normalizedItemCache = object : LruCache<Long, NormalizedItemEntry>(1024) {}
    private val highlightRangesCache = object : LruCache<String, List<IntRange>>(512) {}

    @Volatile
    private var activeNormalizedGroups: List<NormalizedKeywordGroup> = emptyList()

    @Volatile
    private var keywordGroupsVersion: Int = 0

    fun setKeywordGroups(groups: List<KeywordGroup>) {
        activeNormalizedGroups = compileKeywordGroups(groups)
        keywordGroupsVersion++
        synchronized(highlightRangesCache) {
            highlightRangesCache.evictAll()
        }
    }

    private fun compileKeywordGroups(groups: List<KeywordGroup>): List<NormalizedKeywordGroup> {
        return groups.mapNotNull { group ->
            val entries = group.words
                .map { normalizeText(it) }
                .filter { it.isNotBlank() }
                .distinct()
                .map { phrase ->
                    NormalizedKeywordEntry(
                        normPhrase = phrase,
                        tokens = phrase.split(" ").filter { it.isNotBlank() }
                    )
                }
            if (entries.size >= 2) {
                NormalizedKeywordGroup(id = group.id, entries = entries)
            } else {
                null
            }
        }
    }

    private fun getNormalizedEntry(item: BarcodeItem): NormalizedItemEntry {
        val key = item.id * 31L + item.name.hashCode().toLong() * 17L + item.barcode.hashCode().toLong()
        synchronized(normalizedItemCache) {
            val cached = normalizedItemCache.get(key)
            if (cached != null && cached.rawName == item.name && cached.rawBarcode == item.barcode) {
                return cached
            }
        }
        val normName = normalizeText(item.name)
        val normBarcode = normalizeText(item.barcode)
        val compactBarcode = normBarcode.replace(" ", "")
        val nameWords = normName.split(" ").filter { it.isNotBlank() }
        val targetTokens = if (compactBarcode.isNotBlank()) nameWords + compactBarcode else nameWords
        val entry = NormalizedItemEntry(
            rawName = item.name,
            rawBarcode = item.barcode,
            normName = normName,
            normBarcode = normBarcode,
            compactBarcode = compactBarcode,
            nameWords = nameWords,
            targetTokens = targetTokens
        )
        synchronized(normalizedItemCache) {
            normalizedItemCache.put(key, entry)
        }
        return entry
    }

    /**
     * Searches [items] using strict token matching with configurable [maxTypoChars] (default = 2)
     * and bidirectional equivalence expansion across [keywordGroups]:
     * - Exact matches, prefix matches, and substring matches on barcode or item name
     * - Typo matches up to [maxTypoChars] characters (Damerau-Levenshtein distance <= effectiveMaxTypo)
     * - Keyword group synonym matches where all words in a group share the same meaning
     * Completely excludes unrelated low-relevance items from appearing at the bottom of the list.
     */
    fun search(
        items: List<BarcodeItem>,
        rawQuery: String,
        maxTypoChars: Int = 2,
        keywordGroups: List<KeywordGroup>? = null
    ): List<CatalogSearchResult> {
        val normalizedQuery = normalizeText(rawQuery)
        if (normalizedQuery.isBlank()) {
            return items.map { CatalogSearchResult(it, fuzzyScore = 1f) }
        }

        val activeGroups = if (keywordGroups != null) {
            compileKeywordGroups(keywordGroups)
        } else {
            activeNormalizedGroups
        }

        val allowedTypoLimit = maxTypoChars.coerceIn(0, 5)
        val queryCompact = normalizedQuery.replace(" ", "")
        val isPureBarcodeQuery = queryCompact.isNotEmpty() && queryCompact.all { it.isDigit() }

        val queryTokens = normalizedQuery.split(" ").filter { it.isNotBlank() }
        val scored = ArrayList<CatalogSearchResult>()

        for (item in items) {
            val entry = getNormalizedEntry(item)
            val normName = entry.normName
            val normBarcode = entry.normBarcode
            val compactBarcode = entry.compactBarcode

            // 1. Direct & partial barcode matching (preserve leading zeros literally)
            val directBarcodeScore = when {
                compactBarcode.isNotEmpty() && compactBarcode == queryCompact -> 1.0f
                compactBarcode.isNotEmpty() && compactBarcode.startsWith(queryCompact) -> 0.99f
                compactBarcode.isNotEmpty() && compactBarcode.contains(queryCompact) -> 0.95f
                normBarcode.isNotEmpty() && normBarcode.contains(normalizedQuery) -> 0.94f
                else -> 0f
            }

            // 2. Pure numeric barcode query
            var numericCandidateScore = 0f
            if (isPureBarcodeQuery) {
                val nameNumberMatch = when {
                    entry.nameWords.any { it == queryCompact } -> 0.90f
                    queryCompact.length >= 2 && normName.contains(queryCompact) -> 0.85f
                    else -> 0f
                }
                val barcodeTypoScore = if (
                    allowedTypoLimit > 0 &&
                    queryCompact.length >= 5 &&
                    compactBarcode.length >= 5 &&
                    abs(queryCompact.length - compactBarcode.length) <= allowedTypoLimit
                ) {
                    val dist = damerauLevenshteinDistance(queryCompact, compactBarcode)
                    if (dist in 1..allowedTypoLimit) {
                        (0.83f - (dist - 1) * 0.04f).coerceAtLeast(0.72f)
                    } else {
                        0f
                    }
                } else {
                    0f
                }

                numericCandidateScore = maxOf(directBarcodeScore, nameNumberMatch, barcodeTypoScore)
                if (activeGroups.isEmpty()) {
                    if (numericCandidateScore >= 0.72f) {
                        scored.add(
                            CatalogSearchResult(
                                item = item,
                                fuzzyScore = numericCandidateScore.coerceIn(0f, 1f)
                            )
                        )
                    }
                    continue
                }
            }

            // 3. Full-phrase direct match on item name
            val directNameScore = when {
                normName == normalizedQuery -> 1.0f
                normName.startsWith(normalizedQuery) -> 0.97f
                normName.contains(normalizedQuery) -> 0.91f
                else -> 0f
            }

            // 3b. Full-phrase keyword group equivalence (e.g. multi-word phrase in a group matching another phrase/word)
            val groupPhraseScore = if (activeGroups.isNotEmpty()) {
                computeGroupPhraseEquivalenceScore(
                    normalizedQuery = normalizedQuery,
                    entry = entry,
                    allowedTypoLimit = allowedTypoLimit,
                    groups = activeGroups
                )
            } else {
                0f
            }

            // 4. Strict token-by-token matching: EVERY query token must match a word in the item
            //    either directly (exact/prefix/substring/typo) or via an equivalent word in the same keyword group.
            val targetTokens = entry.targetTokens

            var allTokensMatched = queryTokens.isNotEmpty()
            var tokenScoreSum = 0f

            for (qToken in queryTokens) {
                var bestForToken = 0f
                for (tToken in targetTokens) {
                    val sim = strictTokenMatchScore(qToken, tToken, allowedTypoLimit)
                    if (sim > bestForToken) {
                        bestForToken = sim
                    }
                }
                if (activeGroups.isNotEmpty() && bestForToken < 0.98f) {
                    val groupSim = computeGroupTokenEquivalenceScore(
                        queryToken = qToken,
                        entry = entry,
                        allowedTypoLimit = allowedTypoLimit,
                        groups = activeGroups
                    )
                    if (groupSim > bestForToken) {
                        bestForToken = groupSim
                    }
                }
                if (bestForToken == 0f) {
                    allTokensMatched = false
                    break
                }
                tokenScoreSum += bestForToken
            }

            val strictMultiTokenScore = if (allTokensMatched && queryTokens.isNotEmpty()) {
                (tokenScoreSum / queryTokens.size.toFloat()) * 0.96f
            } else {
                0f
            }

            val combinedScore = maxOf(
                directBarcodeScore,
                numericCandidateScore,
                directNameScore,
                groupPhraseScore,
                strictMultiTokenScore
            )

            val threshold = if (isPureBarcodeQuery && groupPhraseScore == 0f && strictMultiTokenScore < 0.72f) {
                0.72f
            } else {
                0.68f
            }

            if (combinedScore >= threshold) {
                scored.add(
                    CatalogSearchResult(
                        item = item,
                        fuzzyScore = combinedScore.coerceIn(0f, 1f)
                    )
                )
            }
        }

        if (scored.isEmpty()) return emptyList()

        val sorted = scored.sortedWith(
            compareByDescending<CatalogSearchResult> { it.fuzzyScore }
                .thenByDescending { it.item.createdAt }
        )

        // Strict token matching already assigns 0f to unrelated words, so keep all valid matches >= 0.68f
        return sorted.filter { it.fuzzyScore >= 0.68f }
    }

    private fun computeGroupPhraseEquivalenceScore(
        normalizedQuery: String,
        entry: NormalizedItemEntry,
        allowedTypoLimit: Int,
        groups: List<NormalizedKeywordGroup>
    ): Float {
        var bestScore = 0f
        for (group in groups) {
            var bestQueryMatchInGroup = 0f
            for (kwEntry in group.entries) {
                val sim = strictTokenMatchScore(normalizedQuery, kwEntry.normPhrase, allowedTypoLimit)
                if (sim > bestQueryMatchInGroup) {
                    bestQueryMatchInGroup = sim
                }
            }
            if (bestQueryMatchInGroup <= 0f) continue

            for (sibling in group.entries) {
                val itemSim = matchKeywordEntryAgainstItem(sibling, entry, allowedTypoLimit)
                if (itemSim > 0f) {
                    val combined = min(bestQueryMatchInGroup, itemSim) * 0.98f
                    if (combined > bestScore) {
                        bestScore = combined
                    }
                }
            }
        }
        return bestScore
    }

    private fun computeGroupTokenEquivalenceScore(
        queryToken: String,
        entry: NormalizedItemEntry,
        allowedTypoLimit: Int,
        groups: List<NormalizedKeywordGroup>
    ): Float {
        var bestScore = 0f
        for (group in groups) {
            var bestQueryToGroup = 0f
            for (kwEntry in group.entries) {
                val phraseSim = strictTokenMatchScore(queryToken, kwEntry.normPhrase, allowedTypoLimit)
                if (phraseSim > bestQueryToGroup) {
                    bestQueryToGroup = phraseSim
                }
                for (kwToken in kwEntry.tokens) {
                    val tokSim = strictTokenMatchScore(queryToken, kwToken, allowedTypoLimit)
                    if (tokSim > bestQueryToGroup) {
                        bestQueryToGroup = tokSim
                    }
                }
            }
            if (bestQueryToGroup <= 0f) continue

            for (sibling in group.entries) {
                val itemSim = matchKeywordEntryAgainstItem(sibling, entry, allowedTypoLimit)
                if (itemSim > 0f) {
                    val combined = min(bestQueryToGroup, itemSim) * 0.98f
                    if (combined > bestScore) {
                        bestScore = combined
                    }
                }
            }
        }
        return bestScore
    }

    private fun matchKeywordEntryAgainstItem(
        kwEntry: NormalizedKeywordEntry,
        itemEntry: NormalizedItemEntry,
        allowedTypoLimit: Int
    ): Float {
        val phrase = kwEntry.normPhrase
        if (phrase.isEmpty()) return 0f
        if (itemEntry.normName == phrase || itemEntry.compactBarcode == phrase) return 1.0f
        if (itemEntry.normName.startsWith(phrase)) return 0.97f
        if (phrase.length >= 2 && itemEntry.normName.contains(phrase)) return 0.94f

        if (kwEntry.tokens.isEmpty()) return 0f
        var sum = 0f
        for (kwToken in kwEntry.tokens) {
            var bestTok = 0f
            for (targetToken in itemEntry.targetTokens) {
                val sim = strictTokenMatchScore(kwToken, targetToken, allowedTypoLimit)
                if (sim > bestTok) {
                    bestTok = sim
                }
            }
            if (bestTok == 0f) return 0f
            sum += bestTok
        }
        return sum / kwEntry.tokens.size.toFloat()
    }

    /**
     * Computes the maximum safe typo character count for a given [queryToken] length
     * up to the user-configured [maxTypoChars].
     */
    private fun effectiveAllowedTypos(queryTokenLength: Int, maxTypoChars: Int): Int {
        if (maxTypoChars <= 0 || queryTokenLength <= 2) return 0
        if (queryTokenLength == 3) return min(1, maxTypoChars)
        return min(maxTypoChars, queryTokenLength - 2)
    }

    /**
     * Returns a non-zero score ONLY if [queryToken] matches [targetToken] via:
     * 1) Exact match (1.0)
     * 2) Prefix match (0.93 - 0.99)
     * 3) Substring match (0.86 - 0.93)
     * 4) Close typo within [maxTypoChars] edits (0.72 - 0.81)
     * Returns 0f for all unrelated words so they never pollute search results.
     */
    private fun strictTokenMatchScore(
        queryToken: String,
        targetToken: String,
        maxTypoChars: Int
    ): Float {
        if (queryToken.isEmpty() || targetToken.isEmpty()) return 0f
        if (queryToken == targetToken) return 1.0f

        if (targetToken.startsWith(queryToken)) {
            val ratio = queryToken.length.toFloat() / targetToken.length.toFloat()
            return 0.93f + 0.06f * ratio
        }

        if (targetToken.contains(queryToken)) {
            if (queryToken.length == 1) return 0f
            val ratio = queryToken.length.toFloat() / targetToken.length.toFloat()
            return 0.86f + 0.06f * ratio
        }

        val allowedEdits = effectiveAllowedTypos(queryToken.length, maxTypoChars)
        if (allowedEdits > 0 && targetToken.length >= 3) {
            if (abs(queryToken.length - targetToken.length) <= allowedEdits) {
                val dist = damerauLevenshteinDistance(queryToken, targetToken)
                if (dist in 1..allowedEdits) {
                    // For 2+ edits on 4-char words, ensure at least 2 characters overlap in order
                    if (dist >= 2 && queryToken.length <= 4 && commonCharacterCount(queryToken, targetToken) < 2) {
                        return 0f
                    }
                    return (0.81f - (dist - 1) * 0.04f).coerceAtLeast(0.71f)
                }
            }
            // Also check typo against the prefix of a longer word
            if (targetToken.length > queryToken.length) {
                val prefix = targetToken.take(queryToken.length)
                val dist = damerauLevenshteinDistance(queryToken, prefix)
                if (dist in 1..allowedEdits) {
                    if (dist >= 2 && queryToken.length <= 4 && commonCharacterCount(queryToken, prefix) < 2) {
                        return 0f
                    }
                    return (0.78f - (dist - 1) * 0.04f).coerceAtLeast(0.70f)
                }
            }
        }

        return 0f
    }

    private fun commonCharacterCount(a: String, b: String): Int {
        var count = 0
        val used = BooleanArray(b.length)
        for (ch in a) {
            for (j in b.indices) {
                if (!used[j] && b[j] == ch) {
                    used[j] = true
                    count++
                    break
                }
            }
        }
        return count
    }

    /**
     * Finds the character index ranges `[start, endExclusive)` in [originalText] that match [rawQuery],
     * accounting for Arabic character normalization (`أ/إ/آ -> ا`, `ة -> ه`, `ى -> ي`, diacritics),
     * Arabic-Indic digits (`٠-٩ -> 0-9`), typo matches up to [maxTypoChars], and equivalent words from
     * active keyword groups.
     */
    fun findHighlightRanges(
        originalText: String,
        rawQuery: String,
        maxTypoChars: Int = 2,
        keywordGroups: List<KeywordGroup>? = null
    ): List<IntRange> {
        if (originalText.isBlank() || rawQuery.isBlank()) return emptyList()
        val normalizedQuery = normalizeText(rawQuery)
        if (normalizedQuery.isBlank()) return emptyList()

        val activeGroups = if (keywordGroups != null) {
            compileKeywordGroups(keywordGroups)
        } else {
            activeNormalizedGroups
        }

        val allowedTypoLimit = maxTypoChars.coerceIn(0, 5)
        val cacheKey = "${keywordGroupsVersion}|${keywordGroups?.hashCode() ?: 0}|${allowedTypoLimit}|${normalizedQuery}|${originalText}"
        synchronized(highlightRangesCache) {
            highlightRangesCache.get(cacheKey)?.let { return it }
        }

        val normBuilder = StringBuilder(originalText.length)
        val normToOrigStart = IntArray(originalText.length)
        val normToOrigEndExclusive = IntArray(originalText.length)
        var normLen = 0
        var lastWasSpace = true

        for (origIdx in originalText.indices) {
            val ch = originalText[origIdx].lowercaseChar()
            if (ch in '\u064B'..'\u065F' || ch == '\u0670' || ch == '\u0640') {
                if (normLen > 0) {
                    normToOrigEndExclusive[normLen - 1] = origIdx + 1
                }
                continue
            }

            val mapped: Char = when (ch) {
                '٠', '۰' -> '0'
                '١', '۱' -> '1'
                '٢', '۲' -> '2'
                '٣', '۳' -> '3'
                '٤', '۴' -> '4'
                '٥', '۵' -> '5'
                '٦', '۶' -> '6'
                '٧', '۷' -> '7'
                '٨', '۸' -> '8'
                '٩', '۹' -> '9'
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة' -> 'ه'
                'ى', 'ئ' -> 'ي'
                'ؤ' -> 'و'
                else -> if (ch.isLetterOrDigit()) ch else ' '
            }

            if (mapped == ' ') {
                if (!lastWasSpace) {
                    normBuilder.append(' ')
                    normToOrigStart[normLen] = origIdx
                    normToOrigEndExclusive[normLen] = origIdx + 1
                    normLen++
                    lastWasSpace = true
                }
            } else {
                normBuilder.append(mapped)
                normToOrigStart[normLen] = origIdx
                normToOrigEndExclusive[normLen] = origIdx + 1
                normLen++
                lastWasSpace = false
            }
        }

        if (normLen == 0) {
            synchronized(highlightRangesCache) {
                highlightRangesCache.put(cacheKey, emptyList())
            }
            return emptyList()
        }
        val normText = normBuilder.toString()
        val rawRanges = mutableListOf<IntRange>()

        val queryTokens = normalizedQuery.split(" ").filter { it.isNotBlank() }

        // 1. Highlight full normalizedQuery substring matches first
        addSubstringOccurrences(
            normText = normText,
            needle = normalizedQuery,
            normToOrigStart = normToOrigStart,
            normToOrigEndExclusive = normToOrigEndExclusive,
            outRanges = rawRanges
        )

        // Collect all tokens to highlight: direct query tokens + any equivalent tokens/phrases from matched keyword groups
        val candidateTokensToHighlight = LinkedHashSet<String>()
        candidateTokensToHighlight.addAll(queryTokens)

        if (activeGroups.isNotEmpty()) {
            for (group in activeGroups) {
                var groupMatchedByQuery = false
                for (kwEntry in group.entries) {
                    if (strictTokenMatchScore(normalizedQuery, kwEntry.normPhrase, allowedTypoLimit) > 0f) {
                        groupMatchedByQuery = true
                        break
                    }
                    for (qToken in queryTokens) {
                        if (strictTokenMatchScore(qToken, kwEntry.normPhrase, allowedTypoLimit) > 0f ||
                            kwEntry.tokens.any { kwTok -> strictTokenMatchScore(qToken, kwTok, allowedTypoLimit) > 0f }
                        ) {
                            groupMatchedByQuery = true
                            break
                        }
                    }
                    if (groupMatchedByQuery) break
                }

                if (groupMatchedByQuery) {
                    for (sibling in group.entries) {
                        addSubstringOccurrences(
                            normText = normText,
                            needle = sibling.normPhrase,
                            normToOrigStart = normToOrigStart,
                            normToOrigEndExclusive = normToOrigEndExclusive,
                            outRanges = rawRanges
                        )
                        candidateTokensToHighlight.addAll(sibling.tokens)
                    }
                }
            }
        }

        // 2. Highlight each candidate token (substring or typo word match)
        for (qToken in candidateTokensToHighlight) {
            val beforeCount = rawRanges.size
            addSubstringOccurrences(
                normText = normText,
                needle = qToken,
                normToOrigStart = normToOrigStart,
                normToOrigEndExclusive = normToOrigEndExclusive,
                outRanges = rawRanges
            )

            val allowedEdits = effectiveAllowedTypos(qToken.length, allowedTypoLimit)
            if (rawRanges.size == beforeCount && allowedEdits > 0) {
                var wordStart = 0
                while (wordStart < normText.length) {
                    while (wordStart < normText.length && normText[wordStart] == ' ') wordStart++
                    if (wordStart >= normText.length) break
                    var wordEnd = wordStart
                    while (wordEnd < normText.length && normText[wordEnd] != ' ') wordEnd++
                    val word = normText.substring(wordStart, wordEnd)
                    if (word.length >= 3) {
                        if (abs(qToken.length - word.length) <= allowedEdits &&
                            damerauLevenshteinDistance(qToken, word) in 1..allowedEdits
                        ) {
                            val origStart = normToOrigStart[wordStart]
                            val origEndExcl = normToOrigEndExclusive[wordEnd - 1]
                            rawRanges.add(origStart until origEndExcl)
                        } else if (word.length > qToken.length &&
                            damerauLevenshteinDistance(qToken, word.take(qToken.length)) in 1..allowedEdits
                        ) {
                            val origStart = normToOrigStart[wordStart]
                            val origEndExcl = normToOrigEndExclusive[wordStart + qToken.length - 1]
                            rawRanges.add(origStart until origEndExcl)
                        }
                    }
                    wordStart = wordEnd
                }
            }
        }

        if (rawRanges.isEmpty()) {
            synchronized(highlightRangesCache) {
                highlightRangesCache.put(cacheKey, emptyList())
            }
            return emptyList()
        }

        val sortedRanges = rawRanges.sortedBy { it.first }
        val merged = mutableListOf<IntRange>()
        var current = sortedRanges.first()
        for (i in 1 until sortedRanges.size) {
            val next = sortedRanges[i]
            if (next.first <= current.last + 1) {
                current = current.first..max(current.last, next.last)
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        synchronized(highlightRangesCache) {
            highlightRangesCache.put(cacheKey, merged)
        }
        return merged
    }

    private fun addSubstringOccurrences(
        normText: String,
        needle: String,
        normToOrigStart: IntArray,
        normToOrigEndExclusive: IntArray,
        outRanges: MutableList<IntRange>
    ) {
        if (needle.isEmpty()) return
        var searchIdx = 0
        while (searchIdx <= normText.length - needle.length) {
            val foundIdx = normText.indexOf(needle, startIndex = searchIdx)
            if (foundIdx == -1) break
            if (needle.length > 1 || foundIdx == 0 || normText[foundIdx - 1] == ' ') {
                val endNormIdx = foundIdx + needle.length - 1
                val origStart = normToOrigStart[foundIdx]
                val origEndExcl = normToOrigEndExclusive[endNormIdx]
                outRanges.add(origStart until origEndExcl)
            }
            searchIdx = foundIdx + 1
        }
    }

    fun normalizeText(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (i in input.indices) {
            val ch = input[i].lowercaseChar()
            val mapped: Char = when (ch) {
                '٠', '۰' -> '0'
                '١', '۱' -> '1'
                '٢', '۲' -> '2'
                '٣', '۳' -> '3'
                '٤', '۴' -> '4'
                '٥', '۵' -> '5'
                '٦', '۶' -> '6'
                '٧', '۷' -> '7'
                '٨', '۸' -> '8'
                '٩', '۹' -> '9'
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة' -> 'ه'
                'ى', 'ئ' -> 'ي'
                'ؤ' -> 'و'
                in '\u064B'..'\u065F', '\u0670', '\u0640' -> continue
                else -> if (ch.isLetterOrDigit()) ch else ' '
            }
            if (mapped == ' ') {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(mapped)
                lastWasSpace = false
            }
        }
        val len = sb.length
        if (len > 0 && sb[len - 1] == ' ') {
            sb.setLength(len - 1)
        }
        return sb.toString()
    }

    private val distanceRowsThreadLocal = object : ThreadLocal<Array<IntArray>>() {
        override fun initialValue(): Array<IntArray> = arrayOf(
            IntArray(128),
            IntArray(128),
            IntArray(128)
        )
    }

    fun damerauLevenshteinDistance(s1: String, s2: String): Int {
        val len1 = s1.length
        val len2 = s2.length
        if (len1 == 0) return len2
        if (len2 == 0) return len1

        val requiredSize = len2 + 1
        val buffers = distanceRowsThreadLocal.get() ?: arrayOf(
            IntArray(max(requiredSize, 128)),
            IntArray(max(requiredSize, 128)),
            IntArray(max(requiredSize, 128))
        ).also { distanceRowsThreadLocal.set(it) }
        if (buffers[0].size < requiredSize) {
            val newCap = max(requiredSize, 128)
            buffers[0] = IntArray(newCap)
            buffers[1] = IntArray(newCap)
            buffers[2] = IntArray(newCap)
        }

        var prevPrevRow = buffers[0]
        var prevRow = buffers[1]
        var currRow = buffers[2]

        for (j in 0..len2) {
            prevRow[j] = j
        }

        for (i in 1..len1) {
            currRow[0] = i
            val c1 = s1[i - 1]
            for (j in 1..len2) {
                val c2 = s2[j - 1]
                val cost = if (c1 == c2) 0 else 1
                var best = minOf(
                    prevRow[j] + 1,
                    currRow[j - 1] + 1,
                    prevRow[j - 1] + cost
                )
                if (i > 1 && j > 1 && c1 == s2[j - 2] && s1[i - 2] == c2) {
                    best = min(best, prevPrevRow[j - 2] + cost)
                }
                currRow[j] = best
            }
            val tmp = prevPrevRow
            prevPrevRow = prevRow
            prevRow = currRow
            currRow = tmp
        }
        return prevRow[len2]
    }
}
