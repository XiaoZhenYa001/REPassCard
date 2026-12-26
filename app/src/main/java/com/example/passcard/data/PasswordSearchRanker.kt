package com.example.passcard.data

import androidx.compose.runtime.Immutable
import com.example.passcard.ui.screens.PasswordItem
import kotlin.math.abs

@Immutable
data class SearchMatch(
    val field: PasswordSearchField,
    val displayValue: String = ""
)

@Immutable
data class RankedPasswordItem(
    val item: PasswordItem,
    val score: Int,
    val match: SearchMatch? = null
)

class PasswordSearchRanker(
    private val pinyinConverter: PinyinConverter = AndroidIcuPinyinConverter
) {
    fun search(
        items: List<PasswordItem>,
        query: PasswordSearch,
        category: String? = null,
        sortOrder: PasswordSortOrder = PasswordSortOrder.UPDATED_DESC,
        limit: Int? = null
    ): List<RankedPasswordItem> {
        val normalizedQuery = query.normalized()
        val filteredByCategory = if (category == null) {
            items
        } else {
            items.filter { matchesCategoryFilter(it.category, category) }
        }
        if (normalizedQuery.keyword.isEmpty()) {
            val sorted = sortItems(filteredByCategory, sortOrder)
            val sliced = if (limit != null) sorted.take(limit) else sorted
            return sliced.map { RankedPasswordItem(item = it, score = 0, match = null) }
        }

        val tokens = normalizedQuery.keyword
            .split(WHITESPACE_REGEX)
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        val scored = ArrayList<RankedPasswordItem>(filteredByCategory.size)
        for (item in filteredByCategory) {
            val ranked = scoreItem(item, normalizedQuery, tokens)
            if (ranked != null) scored += ranked
        }
        scored.sortWith(rankedComparator(sortOrder))
        return if (limit != null && scored.size > limit) scored.subList(0, limit) else scored
    }

    private fun scoreItem(
        item: PasswordItem,
        query: PasswordSearch,
        tokens: List<String>
    ): RankedPasswordItem? {
        val fieldFilter = query.field
        val displayedAccountField = displayedAccountFieldOf(item)
        var totalScore = 0
        var allTokensInName = true
        var bestHiddenMatch: FieldMatch? = null
        var anyHiddenOnlyToken = false
        var bestOverallMatch: FieldMatch? = null

        for (rawToken in tokens) {
            val tokenLower = rawToken.lowercase()
            val matches = evaluateToken(item, rawToken, tokenLower, fieldFilter)
            if (matches.isEmpty()) return null

            var best = matches[0]
            for (i in 1 until matches.size) {
                if (matches[i].score > best.score) best = matches[i]
            }

            // Secondary fields add a bounded tie-breaking bonus when global search hits multiple fields.
            var secondaryBonus = 0
            if (fieldFilter == null && matches.size > 1) {
                var extra = 0
                for (m in matches) {
                    if (m !== best && !m.isFuzzy) {
                        extra += m.score
                    }
                }
                secondaryBonus = (extra / 10).coerceAtMost(MAX_SECONDARY_BONUS_PER_TOKEN)
            }

            totalScore += best.score + secondaryBonus
            if (matches.none { it.field == PasswordSearchField.NAME }) {
                allTokensInName = false
            }

            if (bestOverallMatch == null || best.score > bestOverallMatch.score) {
                bestOverallMatch = best
            }

            val tokenMatchedVisible = matches.any { isFieldVisibleOnCard(it.field, displayedAccountField) }
            if (!tokenMatchedVisible) {
                anyHiddenOnlyToken = true
                val bestHiddenForToken = matches
                    .filterNot { isFieldVisibleOnCard(it.field, displayedAccountField) }
                    .maxByOrNull { it.score }
                if (bestHiddenForToken != null &&
                    (bestHiddenMatch == null || bestHiddenForToken.score > bestHiddenMatch.score)
                ) {
                    bestHiddenMatch = bestHiddenForToken
                }
            }
        }

        // Multi-token cohesion bonuses: contiguous phrase match or all tokens inside Name.
        if (tokens.size > 1) {
            val phrase = query.keyword
            val phraseLower = phrase.lowercase()
            val phraseMatches = evaluateToken(item, phrase, phraseLower, fieldFilter, allowFuzzy = false)
            val bestPhrase = phraseMatches.maxByOrNull { it.score }
            if (bestPhrase != null) {
                totalScore += if (bestPhrase.field == PasswordSearchField.NAME) {
                    PHRASE_BONUS_NAME
                } else {
                    PHRASE_BONUS_OTHER
                }
            } else if (allTokensInName) {
                totalScore += SAME_NAME_MULTI_TOKEN_BONUS
            }
        }

        // Pinned items receive a modest boost to win same-tier ties without overtaking stronger matches.
        if (item.isPinned) {
            totalScore += PINNED_SEARCH_BONUS
        }

        val visibleHint = when {
            fieldFilter == PasswordSearchField.PASSWORD -> SearchMatch(PasswordSearchField.PASSWORD)
            anyHiddenOnlyToken && bestHiddenMatch != null -> toSearchMatch(bestHiddenMatch)
            bestOverallMatch != null && !isFieldVisibleOnCard(bestOverallMatch.field, displayedAccountField) ->
                toSearchMatch(bestOverallMatch)
            else -> null
        }

        return RankedPasswordItem(item = item, score = totalScore, match = visibleHint)
    }

    private fun evaluateToken(
        item: PasswordItem,
        rawToken: String,
        tokenLower: String,
        fieldFilter: PasswordSearchField?,
        allowFuzzy: Boolean = true
    ): List<FieldMatch> {
        if (fieldFilter == PasswordSearchField.PASSWORD) {
            val score = scorePassword(item.password, rawToken, tokenLower)
            return if (score > 0) {
                listOf(FieldMatch(PasswordSearchField.PASSWORD, score, displayValue = ""))
            } else {
                emptyList()
            }
        }

        val results = ArrayList<FieldMatch>(4)

        if (fieldFilter == null || fieldFilter == PasswordSearchField.NAME) {
            scoreName(item.name, tokenLower, allowFuzzy)?.let { results += it }
        }
        if (fieldFilter == null || fieldFilter == PasswordSearchField.WEBSITE) {
            scoreWebsite(item.website, tokenLower, allowFuzzy)?.let { results += it }
        }
        if (fieldFilter == null || fieldFilter == PasswordSearchField.USERNAME) {
            scoreUsername(item.username, tokenLower, allowFuzzy)?.let { results += it }
        }
        if (fieldFilter == null || fieldFilter == PasswordSearchField.EMAIL) {
            scoreEmail(item.email, tokenLower)?.let { results += it }
        }
        if (fieldFilter == null || fieldFilter == PasswordSearchField.PHONE) {
            scorePhone(item.phone, tokenLower)?.let { results += it }
        }
        if (fieldFilter == null || fieldFilter == PasswordSearchField.CATEGORY) {
            scoreCategory(item.category, tokenLower)?.let { results += it }
        }
        if (fieldFilter == null || fieldFilter == PasswordSearchField.CUSTOM) {
            scoreCustomFields(item.customFields, tokenLower)?.let { results += it }
        }
        if (fieldFilter == null || fieldFilter == PasswordSearchField.NOTE) {
            scoreNote(item.note, tokenLower)?.let { results += it }
        }

        return results
    }

    private fun scorePassword(password: String, rawToken: String, tokenLower: String): Int {
        if (password.isEmpty()) return 0
        if (password == rawToken) return 1000
        val lower = password.lowercase()
        if (lower == tokenLower) return 960
        if (lower.startsWith(tokenLower)) return 860
        if (lower.contains(tokenLower)) return 620
        return 0
    }

    private fun scoreName(name: String, q: String, allowFuzzy: Boolean): FieldMatch? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()

        var bestScore = when {
            lower == q -> 1000
            lower.startsWith(q) -> 860
            hasWordBoundaryPrefix(trimmed, q) -> 760
            lower.contains(q) -> 620
            else -> 0
        }
        var fuzzy = false

        if (bestScore < 820 && isAsciiAlphanumericQuery(q)) {
            val pinyinScore = scorePinyin(trimmed, q, exactFull = 820, prefixFull = 740, syllableBoundary = 660, exactInitials = 790, prefixInitials = 700, containsInitials = 560)
            if (pinyinScore > bestScore) {
                bestScore = pinyinScore
            }
        }

        if (bestScore < 600 && q.length >= 2 && isAsciiAlphanumericQuery(q)) {
            val acronymScore = scoreAcronym(trimmed, q, exact = 580, prefix = 540)
            if (acronymScore > bestScore) {
                bestScore = acronymScore
            }
        }

        if (bestScore == 0 && allowFuzzy && q.length >= MIN_FUZZY_TOKEN_LENGTH) {
            if (matchesFuzzyAgainstWords(trimmed, q)) {
                bestScore = 480
                fuzzy = true
            }
        }

        return if (bestScore > 0) {
            FieldMatch(PasswordSearchField.NAME, bestScore, displayValue = trimmed, isFuzzy = fuzzy)
        } else {
            null
        }
    }

    private fun scoreWebsite(website: String, q: String, allowFuzzy: Boolean): FieldMatch? {
        val trimmed = website.trim()
        if (trimmed.isEmpty()) return null
        val parsed = parseWebsite(trimmed)
        val rawLower = trimmed.lowercase()
        val cleanHost = parsed.cleanHost
        val displayHost = parsed.cleanHost.ifEmpty { trimmed }

        var bestScore = when {
            cleanHost.isNotEmpty() && (cleanHost == q || parsed.host == q) -> 880
            rawLower == q -> 860
            cleanHost.isNotEmpty() && (cleanHost.startsWith(q) || parsed.labels.firstOrNull() == q) -> 800
            parsed.labels.any { it == q } -> 750
            parsed.labels.any { it.startsWith(q) } -> 700
            cleanHost.contains(q) -> 580
            rawLower.contains(q) -> 520
            else -> 0
        }
        var fuzzy = false

        if (bestScore == 0 && q.length >= 2 && isAsciiAlphanumericQuery(q) && cleanHost.isNotEmpty()) {
            val acronymScore = scoreAcronym(cleanHost, q, exact = 460, prefix = 430)
            if (acronymScore > bestScore) bestScore = acronymScore
        }

        if (bestScore == 0 && allowFuzzy && q.length >= MIN_FUZZY_TOKEN_LENGTH && parsed.labels.isNotEmpty()) {
            val matchedLabel = parsed.labels.any { label ->
                label.length >= 3 && isWithinEditDistanceOne(q, label)
            } || (cleanHost.length >= 4 && isWithinEditDistanceOne(q, cleanHost))
            if (matchedLabel) {
                bestScore = 400
                fuzzy = true
            }
        }

        return if (bestScore > 0) {
            FieldMatch(PasswordSearchField.WEBSITE, bestScore, displayValue = displayHost, isFuzzy = fuzzy)
        } else {
            null
        }
    }

    private fun scoreUsername(username: String, q: String, allowFuzzy: Boolean): FieldMatch? {
        val trimmed = username.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()

        var bestScore = when {
            lower == q -> 840
            lower.startsWith(q) -> 720
            hasWordBoundaryPrefix(trimmed, q) -> 640
            lower.contains(q) -> 500
            else -> 0
        }
        var fuzzy = false

        if (bestScore == 0 && q.length >= 2 && isAsciiAlphanumericQuery(q)) {
            val acronymScore = scoreAcronym(trimmed, q, exact = 440, prefix = 410)
            if (acronymScore > bestScore) bestScore = acronymScore
        }

        if (bestScore == 0 && allowFuzzy && q.length >= MIN_FUZZY_TOKEN_LENGTH) {
            if (matchesFuzzyAgainstWords(trimmed, q)) {
                bestScore = 360
                fuzzy = true
            }
        }

        return if (bestScore > 0) {
            FieldMatch(PasswordSearchField.USERNAME, bestScore, displayValue = trimmed, isFuzzy = fuzzy)
        } else {
            null
        }
    }

    private fun scoreEmail(email: String, q: String): FieldMatch? {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        val atIndex = lower.indexOf('@')
        val localPart = if (atIndex >= 0) lower.substring(0, atIndex) else lower
        val domainPart = if (atIndex >= 0 && atIndex + 1 < lower.length) lower.substring(atIndex + 1) else ""

        val score = when {
            lower == q -> 840
            localPart == q -> 800
            lower.startsWith(q) -> 720
            domainPart.isNotEmpty() && (domainPart == q || domainPart.startsWith(q)) -> 680
            hasWordBoundaryPrefix(trimmed, q) -> 640
            lower.contains(q) -> 500
            else -> 0
        }
        return if (score > 0) {
            FieldMatch(PasswordSearchField.EMAIL, score, displayValue = trimmed)
        } else {
            null
        }
    }

    private fun scorePhone(phone: String, q: String): FieldMatch? {
        val trimmed = phone.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        val digitsOnly = trimmed.filter { it.isDigit() }
        val queryDigits = q.filter { it.isDigit() }
        val matchNormalizedDigits = queryDigits.length >= 3 && queryDigits.length == q.length && digitsOnly.isNotEmpty()

        val score = when {
            lower == q || (matchNormalizedDigits && digitsOnly == queryDigits) -> 840
            lower.startsWith(q) || (matchNormalizedDigits && digitsOnly.startsWith(queryDigits)) -> 720
            hasWordBoundaryPrefix(trimmed, q) -> 640
            lower.contains(q) || (matchNormalizedDigits && digitsOnly.contains(queryDigits)) -> 500
            else -> 0
        }
        return if (score > 0) {
            FieldMatch(PasswordSearchField.PHONE, score, displayValue = trimmed)
        } else {
            null
        }
    }

    private fun scoreCategory(category: String, q: String): FieldMatch? {
        val trimmed = category.trim()
        if (trimmed.isEmpty()) return null
        val aliases = PasswordCategories.aliases(trimmed).filter { it.isNotBlank() }
        if (aliases.isEmpty()) return null

        var bestScore = 0
        for (alias in aliases) {
            val lower = alias.lowercase()
            val literalScore = when {
                lower == q -> 560
                lower.startsWith(q) -> 480
                hasWordBoundaryPrefix(alias, q) -> 440
                lower.contains(q) -> 380
                else -> 0
            }
            if (literalScore > bestScore) bestScore = literalScore

            if (bestScore < 470 && isAsciiAlphanumericQuery(q)) {
                val pinyinScore = scorePinyin(alias, q, exactFull = 470, prefixFull = 420, syllableBoundary = 390, exactInitials = 450, prefixInitials = 400, containsInitials = 340)
                if (pinyinScore > bestScore) bestScore = pinyinScore
            }
        }

        return if (bestScore > 0) {
            FieldMatch(PasswordSearchField.CATEGORY, bestScore, displayValue = trimmed)
        } else {
            null
        }
    }

    private fun scoreCustomFields(customFields: List<CustomField>, q: String): FieldMatch? {
        if (customFields.isEmpty()) return null
        var bestScore = 0
        var matchedLabel = ""

        for (field in customFields) {
            val label = field.label.trim()
            val value = field.value.trim()
            val labelLower = label.lowercase()
            val valueLower = value.lowercase()

            val labelScore = when {
                labelLower.isEmpty() -> 0
                labelLower == q -> 520
                labelLower.startsWith(q) -> 450
                hasWordBoundaryPrefix(label, q) -> 410
                labelLower.contains(q) -> 350
                else -> 0
            }
            val valueScore = when {
                valueLower.isEmpty() -> 0
                valueLower == q -> 510
                valueLower.startsWith(q) -> 440
                hasWordBoundaryPrefix(value, q) -> 400
                valueLower.contains(q) -> 340
                else -> 0
            }
            val score = maxOf(labelScore, valueScore)
            if (score > bestScore) {
                bestScore = score
                // Never expose potentially sensitive custom values on the summary row; show only the label.
                matchedLabel = label
            }
        }

        return if (bestScore > 0) {
            FieldMatch(PasswordSearchField.CUSTOM, bestScore, displayValue = matchedLabel)
        } else {
            null
        }
    }

    private fun scoreNote(note: String, q: String): FieldMatch? {
        val trimmed = note.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        val matchIndex = lower.indexOf(q)
        if (matchIndex < 0) return null

        val score = when {
            lower == q -> 420
            matchIndex == 0 -> 360
            hasWordBoundaryPrefix(trimmed, q) -> 310
            else -> 240
        }
        val snippet = buildNoteSnippet(trimmed, matchIndex, q.length)
        return FieldMatch(PasswordSearchField.NOTE, score, displayValue = snippet)
    }

    private fun scorePinyin(
        text: String,
        q: String,
        exactFull: Int,
        prefixFull: Int,
        syllableBoundary: Int,
        exactInitials: Int,
        prefixInitials: Int,
        containsInitials: Int
    ): Int {
        val readings = pinyinConverter.convert(text)
        if (readings.isEmpty()) return 0
        var best = 0
        for (reading in readings) {
            val score = when {
                reading.full == q -> exactFull
                reading.initials == q -> exactInitials
                reading.full.startsWith(q) -> prefixFull
                reading.initials.startsWith(q) -> prefixInitials
                matchesAtSyllableBoundary(reading.syllables, q) -> syllableBoundary
                q.length >= 2 && reading.initials.contains(q) -> containsInitials
                else -> 0
            }
            if (score > best) best = score
        }
        return best
    }

    private fun matchesAtSyllableBoundary(syllables: List<String>, q: String): Boolean {
        if (syllables.isEmpty() || q.length < 2) return false
        for (start in syllables.indices) {
            if (!syllables[start].startsWith(q[0])) continue
            val joined = buildString {
                for (i in start until syllables.size) {
                    append(syllables[i])
                    if (length >= q.length) break
                }
            }
            if (joined.startsWith(q)) return true
        }
        return false
    }

    private fun scoreAcronym(text: String, q: String, exact: Int, prefix: Int): Int {
        val words = extractCamelAndSeparatorWords(text)
        if (words.size < 2) return 0
        val acronym = buildString(words.size) {
            words.forEach { if (it.isNotEmpty()) append(it[0]) }
        }
        return when {
            acronym == q -> exact
            acronym.startsWith(q) -> prefix
            else -> 0
        }
    }

    private fun matchesFuzzyAgainstWords(text: String, q: String): Boolean {
        val lower = text.lowercase()
        if (isWithinEditDistanceOne(q, lower)) return true
        for (word in extractSeparatorWords(text)) {
            if (word.length >= 3 && isWithinEditDistanceOne(q, word)) return true
        }
        for (word in extractCamelAndSeparatorWords(text)) {
            if (word.length >= 3 && isWithinEditDistanceOne(q, word)) return true
        }
        return false
    }

    private fun toSearchMatch(match: FieldMatch): SearchMatch = SearchMatch(
        field = match.field,
        displayValue = if (match.field == PasswordSearchField.PASSWORD) "" else match.displayValue
    )

    private fun displayedAccountFieldOf(item: PasswordItem): PasswordSearchField? = when {
        item.email.isNotBlank() -> PasswordSearchField.EMAIL
        item.username.isNotBlank() -> PasswordSearchField.USERNAME
        item.phone.isNotBlank() -> PasswordSearchField.PHONE
        else -> null
    }

    private fun isFieldVisibleOnCard(
        field: PasswordSearchField,
        displayedAccountField: PasswordSearchField?
    ): Boolean = field == PasswordSearchField.NAME || (displayedAccountField != null && field == displayedAccountField)

    private fun matchesCategoryFilter(itemCategory: String, selectedCategory: String): Boolean {
        return if (selectedCategory.isEmpty()) {
            itemCategory.trim().isEmpty()
        } else {
            PasswordCategories.matches(itemCategory, selectedCategory)
        }
    }

    private fun sortItems(items: List<PasswordItem>, sortOrder: PasswordSortOrder): List<PasswordItem> {
        return items.sortedWith(
            compareByDescending<PasswordItem> { it.isPinned }
                .then(baseSortComparator(sortOrder))
        )
    }

    private fun rankedComparator(sortOrder: PasswordSortOrder): Comparator<RankedPasswordItem> {
        val itemOrder = baseSortComparator(sortOrder)
        return Comparator { a, b ->
            val scoreCmp = b.score.compareTo(a.score)
            if (scoreCmp != 0) scoreCmp else itemOrder.compare(a.item, b.item)
        }
    }

    private fun baseSortComparator(sortOrder: PasswordSortOrder): Comparator<PasswordItem> = when (sortOrder) {
        PasswordSortOrder.NAME_ASC -> Comparator { a, b ->
            val aBlank = a.name.trim().isEmpty()
            val bBlank = b.name.trim().isEmpty()
            if (aBlank != bBlank) return@Comparator if (aBlank) 1 else -1
            val nameCmp = a.name.trim().lowercase().compareTo(b.name.trim().lowercase())
            if (nameCmp != 0) return@Comparator nameCmp
            val updatedCmp = b.updatedAt.compareTo(a.updatedAt)
            if (updatedCmp != 0) updatedCmp else a.id.compareTo(b.id)
        }
        PasswordSortOrder.CREATED_DESC -> Comparator { a, b ->
            val createdCmp = b.createdAt.compareTo(a.createdAt)
            if (createdCmp != 0) return@Comparator createdCmp
            val updatedCmp = b.updatedAt.compareTo(a.updatedAt)
            if (updatedCmp != 0) updatedCmp else a.id.compareTo(b.id)
        }
        PasswordSortOrder.UPDATED_DESC -> Comparator { a, b ->
            val updatedCmp = b.updatedAt.compareTo(a.updatedAt)
            if (updatedCmp != 0) updatedCmp else a.id.compareTo(b.id)
        }
    }

    private data class FieldMatch(
        val field: PasswordSearchField,
        val score: Int,
        val displayValue: String,
        val isFuzzy: Boolean = false
    )

    internal data class ParsedWebsite(
        val host: String,
        val cleanHost: String,
        val labels: List<String>
    )

    companion object {
        private const val MIN_FUZZY_TOKEN_LENGTH = 4
        private const val MAX_SECONDARY_BONUS_PER_TOKEN = 60
        private const val PHRASE_BONUS_NAME = 150
        private const val PHRASE_BONUS_OTHER = 80
        private const val SAME_NAME_MULTI_TOKEN_BONUS = 60
        private const val PINNED_SEARCH_BONUS = 40
        private val WHITESPACE_REGEX = Regex("\\s+")

        internal fun parseWebsite(raw: String): ParsedWebsite {
            var s = raw.trim().lowercase()
            if (s.isEmpty()) return ParsedWebsite("", "", emptyList())
            val schemeIdx = s.indexOf("://")
            if (schemeIdx >= 0) {
                s = s.substring(schemeIdx + 3)
            }
            val endIdx = s.indexOfAny(charArrayOf('/', '?', '#'))
            if (endIdx >= 0) {
                s = s.substring(0, endIdx)
            }
            val atIdx = s.lastIndexOf('@')
            if (atIdx >= 0) {
                s = s.substring(atIdx + 1)
            }
            val colonIdx = s.indexOf(':')
            if (colonIdx >= 0) {
                s = s.substring(0, colonIdx)
            }
            val host = s.trim('.')
            val cleanHost = if (host.startsWith("www.") && host.count { it == '.' } >= 2) {
                host.removePrefix("www.")
            } else {
                host
            }
            val labels = cleanHost.split('.').filter { it.isNotEmpty() }
            return ParsedWebsite(host = host, cleanHost = cleanHost, labels = labels)
        }

        internal fun isWithinEditDistanceOne(a: String, b: String): Boolean {
            val m = a.length
            val n = b.length
            if (abs(m - n) > 1) return false
            if (a == b) return true
            return when {
                m == n -> isOneSubstitutionOrTranspositionAway(a, b)
                m > n -> isOneDeletionAway(longer = a, shorter = b)
                else -> isOneDeletionAway(longer = b, shorter = a)
            }
        }

        private fun isOneSubstitutionOrTranspositionAway(a: String, b: String): Boolean {
            val len = a.length
            var i = 0
            while (i < len && a[i] == b[i]) i++
            if (i == len) return true
            // Check 1 substitution
            var subMatch = true
            for (k in i + 1 until len) {
                if (a[k] != b[k]) {
                    subMatch = false
                    break
                }
            }
            if (subMatch) return true
            // Check 1 adjacent transposition (Damerau)
            if (i + 1 < len && a[i] == b[i + 1] && a[i + 1] == b[i]) {
                for (k in i + 2 until len) {
                    if (a[k] != b[k]) return false
                }
                return true
            }
            return false
        }

        private fun isOneDeletionAway(longer: String, shorter: String): Boolean {
            var i = 0
            while (i < shorter.length && longer[i] == shorter[i]) i++
            while (i < shorter.length) {
                if (longer[i + 1] != shorter[i]) return false
                i++
            }
            return true
        }

        internal fun hasWordBoundaryPrefix(text: String, q: String): Boolean {
            if (q.isEmpty() || text.length < q.length) return false
            val lower = text.lowercase()
            for (i in text.indices) {
                if (i + q.length > lower.length) break
                val ch = text[i]
                if (!ch.isLetterOrDigit()) continue
                val prev = if (i > 0) text[i - 1] else null
                val next = if (i + 1 < text.length) text[i + 1] else null
                val isBoundary = prev == null ||
                    !prev.isLetterOrDigit() ||
                    (prev.isLowerCase() && ch.isUpperCase()) ||
                    (prev.isUpperCase() && ch.isUpperCase() && next != null && next.isLowerCase()) ||
                    (prev.isDigit() != ch.isDigit())
                if (isBoundary && lower.startsWith(q, startIndex = i)) {
                    return true
                }
            }
            return false
        }

        internal fun extractSeparatorWords(text: String): List<String> {
            val words = mutableListOf<String>()
            val current = StringBuilder()
            for (ch in text) {
                if (ch.isLetterOrDigit()) {
                    current.append(ch.lowercaseChar())
                } else if (current.isNotEmpty()) {
                    words += current.toString()
                    current.setLength(0)
                }
            }
            if (current.isNotEmpty()) words += current.toString()
            return words
        }

        internal fun extractCamelAndSeparatorWords(text: String): List<String> {
            val words = mutableListOf<String>()
            val current = StringBuilder()
            for (i in text.indices) {
                val ch = text[i]
                if (!ch.isLetterOrDigit()) {
                    if (current.isNotEmpty()) {
                        words += current.toString()
                        current.setLength(0)
                    }
                    continue
                }
                val prev = if (i > 0) text[i - 1] else null
                val next = if (i + 1 < text.length) text[i + 1] else null
                val isCamelSplit = current.isNotEmpty() && prev != null && (
                    (prev.isLowerCase() && ch.isUpperCase()) ||
                        (prev.isUpperCase() && ch.isUpperCase() && next != null && next.isLowerCase()) ||
                        (prev.isDigit() != ch.isDigit())
                    )
                if (isCamelSplit) {
                    words += current.toString()
                    current.setLength(0)
                }
                current.append(ch.lowercaseChar())
            }
            if (current.isNotEmpty()) words += current.toString()
            return words
        }

        private fun isAsciiAlphanumericQuery(q: String): Boolean =
            q.isNotEmpty() && q.all { it in 'a'..'z' || it in '0'..'9' }

        private fun buildNoteSnippet(note: String, matchIndex: Int, matchLength: Int): String {
            val singleLine = note.replace('\r', ' ').replace('\n', ' ').trim()
            if (singleLine.length <= 36) return singleLine
            val safeIndex = matchIndex.coerceIn(0, singleLine.length)
            val start = (safeIndex - 10).coerceAtLeast(0)
            val end = (safeIndex + matchLength + 18).coerceIn(start, singleLine.length)
            val prefix = if (start > 0) "…" else ""
            val suffix = if (end < singleLine.length) "…" else ""
            return prefix + singleLine.substring(start, end).trim() + suffix
        }
    }
}

fun formatSearchMatchHint(match: SearchMatch, isChinese: Boolean): String {
    return when (match.field) {
        PasswordSearchField.PASSWORD -> if (isChinese) "匹配密码" else "Matched password"
        PasswordSearchField.WEBSITE -> {
            val prefix = if (isChinese) "网址" else "Website"
            if (match.displayValue.isNotBlank()) "$prefix · ${match.displayValue}" else prefix
        }
        PasswordSearchField.USERNAME -> {
            val prefix = if (isChinese) "账号" else "Account"
            if (match.displayValue.isNotBlank()) "$prefix · ${match.displayValue}" else prefix
        }
        PasswordSearchField.EMAIL -> {
            val prefix = if (isChinese) "邮箱" else "Email"
            if (match.displayValue.isNotBlank()) "$prefix · ${match.displayValue}" else prefix
        }
        PasswordSearchField.PHONE -> {
            val prefix = if (isChinese) "手机" else "Phone"
            if (match.displayValue.isNotBlank()) "$prefix · ${match.displayValue}" else prefix
        }
        PasswordSearchField.CATEGORY -> {
            val prefix = if (isChinese) "分类" else "Category"
            val label = if (match.displayValue.isNotBlank()) {
                PasswordCategories.label(match.displayValue, isChinese)
            } else ""
            if (label.isNotBlank()) "$prefix · $label" else prefix
        }
        PasswordSearchField.CUSTOM -> {
            val prefix = if (isChinese) "自定义" else "Custom"
            if (match.displayValue.isNotBlank()) "$prefix · ${match.displayValue}"
            else if (isChinese) "匹配自定义字段" else "Matched custom field"
        }
        PasswordSearchField.NOTE -> {
            val prefix = if (isChinese) "备注" else "Note"
            if (match.displayValue.isNotBlank()) "$prefix · ${match.displayValue}" else prefix
        }
        PasswordSearchField.NAME -> match.displayValue
    }
}
