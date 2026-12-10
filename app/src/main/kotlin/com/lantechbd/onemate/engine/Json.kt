package com.lantechbd.onemate.engine

/** A small JSON reader (objects, arrays, strings, numbers, true, false, null) so the answers of web services can be read anywhere. */
object Json {
    /** Parses [text]; gives Map, List, String, Double, Boolean or null, and null again when the text is not valid JSON. */
    fun parse(text: String): Any? = try {
        val p = Reader(text)
        val v = p.value()
        p.skip()
        if (p.i != text.length) null else v
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: IndexOutOfBoundsException) {
        null
    }

    private class Reader(val s: String) {
        var i = 0

        fun skip() { while (i < s.length && s[i].isWhitespace()) i++ }

        fun value(): Any? {
            skip()
            return when (val c = s[i]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> if (c == '-' || c.isDigit()) num() else throw IllegalArgumentException("bad character")
            }
        }

        private fun literal(word: String, v: Any?): Any? {
            if (!s.startsWith(word, i)) throw IllegalArgumentException("bad literal")
            i += word.length
            return v
        }

        private fun num(): Double {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            return s.substring(start, i).toDouble()
        }

        private fun str(): String {
            val sb = StringBuilder()
            i++
            while (true) {
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        when (val e = s[i++]) {
                            'n' -> sb.append('\n'); 't' -> sb.append('\t'); 'r' -> sb.append('\r'); 'b' -> sb.append('\b'); 'f' -> sb.append('\u000C')
                            'u' -> { sb.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }
                            else -> sb.append(e)
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun arr(): List<Any?> {
            val list = ArrayList<Any?>()
            i++
            skip()
            if (s[i] == ']') { i++; return list }
            while (true) {
                list.add(value())
                skip()
                when (s[i++]) { ',' -> continue; ']' -> return list; else -> throw IllegalArgumentException("bad array") }
            }
        }

        private fun obj(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            i++
            skip()
            if (s[i] == '}') { i++; return map }
            while (true) {
                skip()
                if (s[i] != '"') throw IllegalArgumentException("bad key")
                val k = str()
                skip()
                if (s[i++] != ':') throw IllegalArgumentException("bad colon")
                map[k] = value()
                skip()
                when (s[i++]) { ',' -> continue; '}' -> return map; else -> throw IllegalArgumentException("bad object") }
            }
        }
    }
}
