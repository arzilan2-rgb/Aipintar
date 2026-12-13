package com.example.data.ai

import com.example.model.GradedAnswer
import com.example.model.QuestionType

/**
 * Pure Kotlin JSON serializer/deserializer for [GradedAnswer] lists so it works
 * identically on Android runtime and pure JVM unit tests without external libraries.
 */
object QuizJsonSerializer {
    fun encodeGradedAnswers(answers: List<GradedAnswer>): String {
        return answers.joinToString(prefix = "[", postfix = "]", separator = ",") { item ->
            buildString {
                append("{")
                append("\"questionNumber\":").append(item.questionNumber).append(",")
                append("\"prompt\":\"").append(escapeJson(item.prompt)).append("\",")
                append("\"type\":\"").append(escapeJson(item.type.name)).append("\",")
                append("\"userAnswerText\":\"").append(escapeJson(item.userAnswerText)).append("\",")
                append("\"selectedOptionIndex\":").append(item.selectedOptionIndex?.toString() ?: "null").append(",")
                append("\"correctOptionIndex\":").append(item.correctOptionIndex?.toString() ?: "null").append(",")
                append("\"options\":[")
                append(item.options.joinToString(",") { "\"${escapeJson(it)}\"" })
                append("],")
                append("\"isCorrect\":").append(item.isCorrect).append(",")
                append("\"scoreEarned\":").append(item.scoreEarned).append(",")
                append("\"maxScore\":").append(item.maxScore).append(",")
                append("\"feedback\":\"").append(escapeJson(item.feedback)).append("\",")
                append("\"detailedExplanation\":\"").append(escapeJson(item.detailedExplanation)).append("\"")
                append("}")
            }
        }
    }

    fun decodeGradedAnswers(jsonString: String): List<GradedAnswer> {
        if (jsonString.isBlank()) return emptyList()
        return try {
            val parsed = JsonParser(jsonString).parseArray()
            parsed.mapIndexed { idx, raw ->
                val map = raw as? Map<*, *> ?: return@mapIndexed null
                val typeName = map["type"] as? String ?: QuestionType.MULTIPLE_CHOICE.name
                val type = QuestionType.entries.firstOrNull { it.name == typeName }
                    ?: QuestionType.MULTIPLE_CHOICE
                val optionsRaw = map["options"] as? List<*> ?: emptyList<Any?>()
                GradedAnswer(
                    questionNumber = (map["questionNumber"] as? Number)?.toInt() ?: (idx + 1),
                    prompt = map["prompt"] as? String ?: "",
                    type = type,
                    userAnswerText = map["userAnswerText"] as? String ?: "",
                    selectedOptionIndex = (map["selectedOptionIndex"] as? Number)?.toInt(),
                    correctOptionIndex = (map["correctOptionIndex"] as? Number)?.toInt(),
                    options = optionsRaw.mapNotNull { it as? String },
                    isCorrect = map["isCorrect"] as? Boolean ?: false,
                    scoreEarned = (map["scoreEarned"] as? Number)?.toInt() ?: 0,
                    maxScore = (map["maxScore"] as? Number)?.toInt() ?: 100,
                    feedback = map["feedback"] as? String ?: "",
                    detailedExplanation = map["detailedExplanation"] as? String ?: ""
                )
            }.filterNotNull()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseArray(): List<Any?> {
            skipWhitespace()
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
            return list
        }

        private fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
            return map
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val ch = peek()) {
                '"' -> parseString()
                '{' -> parseObject()
                '[' -> parseArray()
                't' -> {
                    expectLiteral("true")
                    true
                }
                'f' -> {
                    expectLiteral("false")
                    false
                }
                'n' -> {
                    expectLiteral("null")
                    null
                }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$ch' at $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) break
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, (pos + 4).coerceAtMost(src.length))
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            val raw = src.substring(start, pos)
            return raw.toLongOrNull() ?: 0L
        }

        private fun expect(expected: Char) {
            skipWhitespace()
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }

        private fun expectLiteral(lit: String) {
            if (!src.startsWith(lit, pos)) {
                throw IllegalArgumentException("Expected '$lit' at $pos")
            }
            pos += lit.length
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'
    }
}
