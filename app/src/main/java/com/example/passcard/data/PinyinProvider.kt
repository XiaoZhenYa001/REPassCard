package com.example.passcard.data

import android.icu.text.Transliterator
import android.os.Build
import java.util.concurrent.ConcurrentHashMap

data class PinyinReading(
    val full: String,
    val initials: String,
    val syllables: List<String>
)

fun interface PinyinConverter {
    fun convert(text: String): List<PinyinReading>
}

internal fun containsHan(text: String): Boolean = text.any(::isHanChar)

internal fun isHanChar(ch: Char): Boolean =
    ch in '\u4E00'..'\u9FFF' || ch in '\u3400'..'\u4DBF' || ch in '\uF900'..'\uFAFF'

internal fun buildPinyinReadingFromLatin(latin: String): PinyinReading? {
    val syllables = extractAsciiSyllables(latin)
    if (syllables.isEmpty()) return null
    val full = syllables.joinToString(separator = "")
    val initials = buildString(syllables.size) {
        syllables.forEach { syllable ->
            if (syllable.isNotEmpty()) append(syllable[0])
        }
    }
    return PinyinReading(full = full, initials = initials, syllables = syllables)
}

private fun extractAsciiSyllables(latin: String): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    for (ch in latin) {
        if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9') {
            current.append(ch.lowercaseChar())
        } else if (current.isNotEmpty()) {
            result += current.toString()
            current.setLength(0)
        }
    }
    if (current.isNotEmpty()) result += current.toString()
    return result
}

/**
 * Uses Android's built-in ICU Han-Latin transliterator on Android 10+ (API 29+)
 * with zero third-party dependencies, and degrades gracefully on Android 9 / JVM.
 */
object AndroidIcuPinyinConverter : PinyinConverter {
    private const val MAX_CACHE_SIZE = 4096
    private const val TRANSLITERATOR_ID = "Han-Latin; NFD; [:Nonspacing Mark:] Remove; NFC"

    // Common password-vault terms where single-character ICU readings differ from everyday usage.
    private val commonPolyphoneOverrides = listOf(
        "银行" to " yin hang ",
        "央行" to " yang hang ",
        "农行" to " nong hang ",
        "工行" to " gong hang ",
        "建行" to " jian hang ",
        "中行" to " zhong hang ",
        "交行" to " jiao hang ",
        "招行" to " zhao hang ",
        "商行" to " shang hang ",
        "音乐" to " yin yue ",
        "乐队" to " yue dui ",
        "重庆" to " chong qing ",
        "重置" to " chong zhi ",
        "重装" to " chong zhuang ",
        "厦门" to " xia men ",
        "朝阳" to " chao yang ",
        "单车" to " dan che ",
        "账单" to " zhang dan ",
        "长春" to " chang chun ",
        "长沙" to " chang sha ",
        "长途" to " chang tu ",
        "会计" to " kuai ji ",
        "下载" to " xia zai "
    )

    private val lock = Any()
    private val cache = ConcurrentHashMap<String, List<PinyinReading>>()

    @Volatile
    private var transliteratorInitialized = false
    private var transliterator: Any? = null

    override fun convert(text: String): List<PinyinReading> {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || !containsHan(trimmed)) return emptyList()
        cache[trimmed]?.let { return it }

        val computed = computeReadings(trimmed)
        if (cache.size >= MAX_CACHE_SIZE) {
            cache.clear()
        }
        cache[trimmed] = computed
        return computed
    }

    internal fun applyCommonPolyphoneOverrides(text: String): String {
        var result = text
        for ((term, reading) in commonPolyphoneOverrides) {
            if (result.contains(term)) {
                result = result.replace(term, reading)
            }
        }
        return result
    }

    private fun computeReadings(text: String): List<PinyinReading> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
        val fullLatin = transliterate(applyCommonPolyphoneOverrides(text)) ?: return emptyList()
        val readings = LinkedHashSet<PinyinReading>(2)
        buildPinyinReadingFromLatin(fullLatin)?.let { readings += it }

        // For mixed ASCII + Han names (e.g. "QQ音乐"), also index the Han-only segment ("yinyue" / "yy").
        val hanOnly = extractHanOnlyWithSpaces(text)
        if (hanOnly.isNotEmpty() && hanOnly != text) {
            val hanLatin = transliterate(applyCommonPolyphoneOverrides(hanOnly))
            if (hanLatin != null) {
                buildPinyinReadingFromLatin(hanLatin)?.let { readings += it }
            }
        }
        return readings.toList()
    }

    private fun extractHanOnlyWithSpaces(text: String): String {
        val out = StringBuilder(text.length)
        var lastWasSpace = true
        for (ch in text) {
            if (isHanChar(ch)) {
                out.append(ch)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                out.append(' ')
                lastWasSpace = true
            }
        }
        return out.toString().trim()
    }

    private fun transliterate(input: String): String? = synchronized(lock) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        if (!transliteratorInitialized) {
            transliteratorInitialized = true
            transliterator = runCatching {
                Transliterator.getInstance(TRANSLITERATOR_ID)
            }.getOrNull()
        }
        val instance = transliterator as? Transliterator ?: return null
        runCatching { instance.transliterate(input) }.getOrNull()
    }
}
