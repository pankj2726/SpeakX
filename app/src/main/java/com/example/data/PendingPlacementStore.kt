package com.example.data

import android.content.Context
import com.example.model.CefrLevel
import com.example.model.PlacementResult

/**
 * Pure-Kotlin JSON codec for [PlacementResult] with zero dependency on Android's `org.json` stubs,
 * so both Android runtime and pure-JVM unit tests serialize and parse identically.
 */
object PendingPlacementCodec {

    fun encode(result: PlacementResult, completedAtEpochMs: Long = System.currentTimeMillis()): String {
        val weakAreasJson = result.weakAreas
            .take(5)
            .joinToString(prefix = "[", postfix = "]") { quoteJsonString(it) }
        return buildString {
            append('{')
            append("\"cefrLevel\":").append(quoteJsonString(result.cefrLevel.name)).append(',')
            append("\"listeningScore\":").append(result.listeningScore.coerceIn(0, 100)).append(',')
            append("\"readingScore\":").append(result.readingScore.coerceIn(0, 100)).append(',')
            append("\"speakingScore\":").append(result.speakingScore.coerceIn(0, 100)).append(',')
            append("\"writingScore\":").append(result.writingScore.coerceIn(0, 100)).append(',')
            append("\"weakAreas\":").append(weakAreasJson).append(',')
            append("\"summary\":").append(quoteJsonString(result.summary)).append(',')
            append("\"completedAtEpochMs\":").append(completedAtEpochMs)
            append('}')
        }
    }

    fun decode(raw: String?): PlacementResult? {
        if (raw.isNullOrBlank()) return null
        return try {
            val map = parseJsonObject(raw) ?: return null
            val cefrRaw = map["cefrLevel"] as? String ?: return null
            val weakAreas = (map["weakAreas"] as? List<*>)
                ?.mapNotNull { (it as? String)?.takeIf { s -> s.isNotBlank() } }
                ?: emptyList()
            PlacementResult(
                cefrLevel = CefrLevel.safeValueOf(cefrRaw),
                listeningScore = ((map["listeningScore"] as? Number)?.toInt() ?: 70).coerceIn(0, 100),
                readingScore = ((map["readingScore"] as? Number)?.toInt() ?: 70).coerceIn(0, 100),
                speakingScore = ((map["speakingScore"] as? Number)?.toInt() ?: 70).coerceIn(0, 100),
                writingScore = ((map["writingScore"] as? Number)?.toInt() ?: 70).coerceIn(0, 100),
                weakAreas = weakAreas,
                summary = (map["summary"] as? String).orEmpty()
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun quoteJsonString(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun parseJsonObject(input: String): Map<String, Any?>? {
        val parser = MiniJsonParser(input)
        val obj = parser.parseValue() as? Map<*, *> ?: return null
        parser.skipWhitespace()
        if (!parser.isAtEnd()) return null
        @Suppress("UNCHECKED_CAST")
        return obj as Map<String, Any?>
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                in '0'..'9', '-' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected token at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val result = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return result
            }
            while (true) {
                skipWhitespace()
                if (pos >= src.length || src[pos] != '"') {
                    throw IllegalArgumentException("Expected string key at $pos")
                }
                val key = parseString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' at $pos")
                }
                pos++
                result[key] = parseValue()
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return result
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val result = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return result
            }
            while (true) {
                result.add(parseValue())
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return result
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Bad unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            if (start == pos || (pos - start == 1 && src[start] == '-')) {
                throw IllegalArgumentException("Invalid number at $start")
            }
            return src.substring(start, pos).toLong()
        }
    }
}

/**
 * Local-only store for pre-sign-in placement results (Section 8.1).
 * Results stay on the device until the learner signs in with Google and syncs to Firestore,
 * and are cleared immediately upon sync, sign-out, or account deletion.
 */
class PendingPlacementStore(private val context: Context) {

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun save(result: PlacementResult) {
        prefs.edit()
            .putString(KEY_PENDING_RESULT, PendingPlacementCodec.encode(result))
            .apply()
    }

    fun load(): PlacementResult? = PendingPlacementCodec.decode(prefs.getString(KEY_PENDING_RESULT, null))

    fun clear() {
        prefs.edit().remove(KEY_PENDING_RESULT).apply()
    }

    companion object {
        private const val PREFS_NAME = "speakx_pending_placement"
        private const val KEY_PENDING_RESULT = "pending_placement_json"

        fun load(context: Context): PlacementResult? = PendingPlacementStore(context).load()
        fun save(context: Context, result: PlacementResult) = PendingPlacementStore(context).save(result)
        fun clear(context: Context) = PendingPlacementStore(context).clear()
    }
}
