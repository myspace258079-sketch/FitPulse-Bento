package com.fitpulse.bento.data.format

internal sealed interface JsonValue {
    data class ObjectValue(val values: Map<String, JsonValue>) : JsonValue
    data class ArrayValue(val values: List<JsonValue>) : JsonValue
    data class StringValue(val value: String) : JsonValue
    data class NumberValue(val value: String) : JsonValue
    data class BooleanValue(val value: Boolean) : JsonValue
    data object NullValue : JsonValue
}

internal object JsonDocument {
    fun parse(source: String): JsonValue = Parser(source).parse()

    fun quote(value: String): String = buildString {
        append('"')
        value.forEach { character ->
            when (character) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (character < ' ') append("\\u%04x".format(character.code)) else append(character)
            }
        }
        append('"')
    }

    private class Parser(private val source: String) {
        private var position = 0

        fun parse(): JsonValue {
            require(source.isNotBlank()) { "JSON document is empty." }
            val result = parseValue(0)
            skipWhitespace()
            require(position == source.length) { "Unexpected content after JSON document." }
            return result
        }

        private fun parseValue(depth: Int): JsonValue {
            require(depth <= MAX_DEPTH) { "JSON nesting limit exceeded." }
            skipWhitespace()
            require(position < source.length) { "Unexpected end of JSON document." }
            return when (source[position]) {
                '{' -> parseObject(depth + 1)
                '[' -> parseArray(depth + 1)
                '"' -> JsonValue.StringValue(parseString())
                't' -> parseLiteral("true", JsonValue.BooleanValue(true))
                'f' -> parseLiteral("false", JsonValue.BooleanValue(false))
                'n' -> parseLiteral("null", JsonValue.NullValue)
                '-', in '0'..'9' -> parseNumber()
                else -> fail("Unexpected character")
            }
        }

        private fun parseObject(depth: Int): JsonValue.ObjectValue {
            position++
            skipWhitespace()
            val values = linkedMapOf<String, JsonValue>()
            if (consume('}')) return JsonValue.ObjectValue(values)
            while (true) {
                skipWhitespace()
                require(position < source.length && source[position] == '"') { "Expected an object key." }
                val key = parseString()
                require(!values.containsKey(key)) { "Duplicate JSON object key." }
                skipWhitespace()
                require(consume(':')) { "Expected ':' after object key." }
                values[key] = parseValue(depth)
                skipWhitespace()
                if (consume('}')) break
                require(consume(',')) { "Expected ',' between object values." }
            }
            return JsonValue.ObjectValue(values)
        }

        private fun parseArray(depth: Int): JsonValue.ArrayValue {
            position++
            skipWhitespace()
            val values = mutableListOf<JsonValue>()
            if (consume(']')) return JsonValue.ArrayValue(values)
            while (true) {
                values += parseValue(depth)
                skipWhitespace()
                if (consume(']')) break
                require(consume(',')) { "Expected ',' between array values." }
            }
            return JsonValue.ArrayValue(values)
        }

        private fun parseString(): String {
            position++
            val result = StringBuilder()
            while (position < source.length) {
                val character = source[position++]
                when {
                    character == '"' -> return result.toString()
                    character == '\\' -> {
                        require(position < source.length) { "Incomplete JSON escape." }
                        when (val escaped = source[position++]) {
                            '"', '\\', '/' -> result.append(escaped)
                            'b' -> result.append('\b')
                            'f' -> result.append('\u000C')
                            'n' -> result.append('\n')
                            'r' -> result.append('\r')
                            't' -> result.append('\t')
                            'u' -> result.append(parseUnicodeEscape())
                            else -> fail("Invalid JSON escape")
                        }
                    }
                    character < ' ' -> fail("Unescaped control character in JSON string")
                    else -> result.append(character)
                }
            }
            fail("Unterminated JSON string")
        }

        private fun parseUnicodeEscape(): Char {
            require(position + 4 <= source.length) { "Incomplete Unicode escape." }
            val code = source.substring(position, position + 4).toIntOrNull(16)
                ?: fail("Invalid Unicode escape")
            position += 4
            return code.toChar()
        }

        private fun parseNumber(): JsonValue.NumberValue {
            val start = position
            consume('-')
            if (!consume('0')) {
                require(position < source.length && source[position] in '1'..'9') { "Invalid JSON number." }
                while (position < source.length && source[position] in '0'..'9') position++
            }
            if (consume('.')) {
                require(position < source.length && source[position] in '0'..'9') { "Invalid JSON fraction." }
                while (position < source.length && source[position] in '0'..'9') position++
            }
            if (position < source.length && source[position] in "eE") {
                position++
                if (position < source.length && source[position] in "+-") position++
                require(position < source.length && source[position] in '0'..'9') { "Invalid JSON exponent." }
                while (position < source.length && source[position] in '0'..'9') position++
            }
            return JsonValue.NumberValue(source.substring(start, position))
        }

        private fun <T : JsonValue> parseLiteral(literal: String, result: T): T {
            require(source.startsWith(literal, position)) { "Invalid JSON literal." }
            position += literal.length
            return result
        }

        private fun skipWhitespace() {
            while (position < source.length && source[position] in " \t\r\n") position++
        }

        private fun consume(character: Char): Boolean {
            if (position >= source.length || source[position] != character) return false
            position++
            return true
        }

        private fun fail(message: String): Nothing =
            throw IllegalArgumentException("$message at character $position.")
    }

    private const val MAX_DEPTH = 64
}
