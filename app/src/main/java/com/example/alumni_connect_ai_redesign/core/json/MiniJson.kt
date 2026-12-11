package com.example.alumni_connect_ai_redesign.core.json

class MiniJsonException(message: String) : Exception(message)

/**
 * قارئ/كاتب JSON صغير بدل مكتبة جديدة (مفيش kotlinx-serialization ولا Moshi).
 *
 * القراءة بترجّع: Map / List / String / Long / Double / Boolean / null.
 * الكتابة بتقبل نفس الأنواع. الهدف إن طبقة الشبكة تفضل من غير اعتمادية جديدة،
 * ولما نقرر نضيف مكتبة بنبدّل [MiniJson] بس.
 */
object MiniJson {

    fun parse(text: String): Any? {
        val reader = Reader(text)
        reader.skipWhitespace()
        val value = reader.readValue()
        reader.skipWhitespace()
        if (!reader.atEnd()) reader.fail("trailing characters")
        return value
    }

    fun write(value: Any?): String = StringBuilder().also { append(it, value) }.toString()

    fun asObject(value: Any?): Map<String, Any?>? =
        (value as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value }

    fun asList(value: Any?): List<Any?>? = (value as? List<*>)?.map { it }

    fun asLong(value: Any?): Long? = when (value) {
        is Number -> value.toLong()
        else -> null
    }

    private fun append(out: StringBuilder, value: Any?) {
        when (value) {
            null -> out.append("null")
            is Boolean -> out.append(value.toString())
            is Number -> out.append(value.toString())
            is String -> quote(out, value)
            is Map<*, *> -> {
                out.append('{')
                var first = true
                for ((key, item) in value) {
                    if (!first) out.append(',')
                    first = false
                    quote(out, key.toString())
                    out.append(':')
                    append(out, item)
                }
                out.append('}')
            }
            is List<*> -> {
                out.append('[')
                value.forEachIndexed { index, item ->
                    if (index > 0) out.append(',')
                    append(out, item)
                }
                out.append(']')
            }
            else -> quote(out, value.toString())
        }
    }

    private fun quote(out: StringBuilder, text: String) {
        out.append('"')
        for (c in text) {
            when {
                c == '"' -> out.append("\\\"")
                c == '\\' -> out.append("\\\\")
                c == '\n' -> out.append("\\n")
                c == '\r' -> out.append("\\r")
                c == '\t' -> out.append("\\t")
                c < ' ' -> out.append("\\u%04x".format(c.code))
                else -> out.append(c)
            }
        }
        out.append('"')
    }

    private class Reader(private val s: String) {
        private var pos = 0

        fun atEnd(): Boolean = pos >= s.length

        fun fail(message: String): Nothing = throw MiniJsonException("$message at $pos")

        fun skipWhitespace() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        private fun peek(): Char {
            if (pos >= s.length) fail("unexpected end")
            return s[pos]
        }

        private fun next(): Char {
            val c = peek()
            pos++
            return c
        }

        fun readValue(): Any? {
            skipWhitespace()
            val c = peek()
            return when {
                c == '{' -> readObject()
                c == '[' -> readArray()
                c == '"' -> readString()
                c == 't' -> literal("true", true)
                c == 'f' -> literal("false", false)
                c == 'n' -> literal("null", null)
                c == '-' || c.isDigit() -> readNumber()
                else -> fail("unexpected '$c'")
            }
        }

        private fun literal(word: String, value: Any?): Any? {
            if (!s.startsWith(word, pos)) fail("bad literal")
            pos += word.length
            return value
        }

        private fun readObject(): Map<String, Any?> {
            pos++
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') fail("expected key")
                val key = readString()
                skipWhitespace()
                if (next() != ':') fail("expected ':'")
                map[key] = readValue()
                skipWhitespace()
                when (next()) {
                    ',' -> Unit
                    '}' -> return map
                    else -> fail("expected ',' or '}'")
                }
            }
        }

        private fun readArray(): List<Any?> {
            pos++
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                when (next()) {
                    ',' -> Unit
                    ']' -> return list
                    else -> fail("expected ',' or ']'")
                }
            }
        }

        private fun readString(): String {
            pos++
            val sb = StringBuilder()
            while (true) {
                val c = next()
                if (c == '"') return sb.toString()
                if (c != '\\') {
                    sb.append(c)
                    continue
                }
                when (next()) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (pos + 4 > s.length) fail("bad unicode escape")
                        val code = s.substring(pos, pos + 4).toIntOrNull(16) ?: fail("bad unicode escape")
                        pos += 4
                        sb.append(code.toChar())
                    }
                    else -> fail("bad escape")
                }
            }
        }

        private fun readNumber(): Any {
            val start = pos
            while (pos < s.length && s[pos] in "+-0123456789.eE") pos++
            val text = s.substring(start, pos)
            return try {
                if (text.any { it == '.' || it == 'e' || it == 'E' }) {
                    text.toDoubleOrNull() ?: text.toLongOrNull() ?: 0.0
                } else {
                    text.toLongOrNull() ?: text.toDoubleOrNull() ?: 0L
                }
            } catch (e: Exception) {
                0L
            }
        }
    }
}
